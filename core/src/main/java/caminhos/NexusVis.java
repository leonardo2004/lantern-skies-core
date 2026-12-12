package caminhos;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Thaumaturge drops vis orbs (one per primal aspect) from every mob whose death drops fire. ApotSpawner Nexus kills
 * mobs virtually, by the thousand, next to the spawner, where no player picks the orbs up: they pile up and stall the
 * server. During a virtual kill the orbs never enter the world; their vis goes as essentia into a jar, reservoir or any
 * essentia container touching the spawner (the Nexus "tank"), and whatever does not fit is lost.
 * Only loaded when Thaumaturge is present.
 */
public final class NexusVis {
    /** How far from the spawner the Nexus may place its virtual mob (spawn range 4, plus margin). */
    private static final int ALCANCE = 6;

    @Nullable private static ServerLevel nivel;
    @Nullable private static BlockPos spawner;
    private static boolean ativo;
    private static boolean avisado;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    public static void registrar() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, LivingDropsEvent.class, NexusVis::inicio);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, LivingDropsEvent.class, e -> fim());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, EntityJoinLevelEvent.class, NexusVis::orbe);
    }

    /** A virtual kill: a fake player killed a mob that is not in the world. */
    private static void inicio(LivingDropsEvent event) {
        LivingEntity vitima = event.getEntity();
        if (!(vitima.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof FakePlayer)
                || vitima.isAddedToLevel()) {
            return;
        }
        ativo = true;
        nivel = level;
        spawner = spawnerPerto(level, vitima.blockPosition());
        if (spawner == null && !avisado) {
            avisado = true;
            LOG.info("Nexus vis: no spawner found within {} blocks of a virtual kill at {}; its vis is discarded", ALCANCE, vitima.blockPosition());
        }
    }

    private static void fim() {
        ativo = false;
        nivel = null;
        spawner = null;
    }

    private static void orbe(EntityJoinLevelEvent event) {
        if (!ativo || !(event.getEntity() instanceof EntityAspectOrb orbe)) {
            return;
        }
        event.setCanceled(true);
        if (nivel != null && spawner != null) {
            guardar(nivel, spawner, orbe.getAspect(), orbe.getValue());
        }
    }

    /** Puts the vis into the essentia containers on the six sides of the spawner, in turn. */
    private static void guardar(ServerLevel level, BlockPos pos, ResourceKey<IAspect> aspecto, int quantidade) {
        if (aspecto == null || quantidade <= 0) {
            return;
        }
        Holder<IAspect> holder = level.registryAccess().registry(aspecto.registryKey()).flatMap(r -> r.getHolder(aspecto)).orElse(null);
        if (holder == null) {
            return;
        }
        int restante = quantidade;
        for (Direction lado : Direction.values()) {
            // through the face touching the spawner, as a tube would: an Essentia Reservoir takes it from any side,
            // a Warded Jar only through its lid (so a jar under the spawner)
            IEssentiaConduit tanque = level.getCapability(EssentiaCapabilities.CONDUIT, pos.relative(lado), lado.getOpposite());
            if (tanque != null) {
                restante -= tanque.insert(holder, restante, lado.getOpposite(), false);
                if (restante <= 0) {
                    return;
                }
            }
        }
    }

    /** The nearest spawner within reach, looked up among the loaded block entities instead of block by block. */
    @Nullable
    private static BlockPos spawnerPerto(ServerLevel level, BlockPos centro) {
        BlockPos melhor = null;
        double melhorDist = (double) ALCANCE * ALCANCE * 3;
        for (int cx = (centro.getX() - ALCANCE) >> 4; cx <= (centro.getX() + ALCANCE) >> 4; cx++) {
            for (int cz = (centro.getZ() - ALCANCE) >> 4; cz <= (centro.getZ() + ALCANCE) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof SpawnerBlockEntity) {
                        double d = be.getBlockPos().distSqr(centro);
                        if (d <= melhorDist) {
                            melhorDist = d;
                            melhor = be.getBlockPos();
                        }
                    }
                }
            }
        }
        return melhor;
    }

    private NexusVis() {}
}
