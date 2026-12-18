package caminhos;

import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Every player gets, once, an Akashic Tome that already holds the pack's starting books (the quest book, Modern
 * Foundry's Materials and You and Ars Nouveau's Tattered Tome), in place of the loose books those mods hand out (turned
 * off in their configs). Given by a /give command so the Core does not need Akashic Tome to build.
 *
 * Akashic Tome finds a stored book by the akashictome:defined_mod component its attachment recipe puts on it, so every
 * book the Core stores gets one (its mod id). Tomes given before that was done (Core 2.7.0 test builds) are repaired at
 * login.
 */
public final class StartingTome {
    private static final String MARCA = "caminhos_starting_tome";
    private static final List<String> LIVROS = List.of("ftbquests:book", "modernfoundry:materials_and_you", "ars_nouveau:worn_notebook");

    public static void registrar() {
        if (ModList.get().isLoaded("akashictome")) {
            NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, StartingTome::entrou);
        }
    }

    private static void entrou(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer jogador)) {
            return;
        }
        consertar(jogador);
        var dados = jogador.getPersistentData();
        if (dados.getBoolean(MARCA)) {
            return;
        }
        dados.putBoolean(MARCA, true);
        String conteudo = LIVROS.stream()
                .filter(id -> BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)))
                .map(id -> "{id:\"" + id + "\",count:1,components:{\"akashictome:defined_mod\":\"" + id.split(":")[0] + "\"}}")
                .collect(Collectors.joining(","));
        var servidor = jogador.getServer();
        servidor.getCommands().performPrefixedCommand(servidor.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                "give " + jogador.getGameProfile().getName() + " akashictome:tome[akashictome:tool_content=[" + conteudo + "]]");
    }

    /** Gives every book stored in the player's tomes without akashictome:defined_mod its mod id, as attaching would. */
    private static void consertar(ServerPlayer jogador) {
        var tipo = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("akashictome:tool_content"));
        var tome = BuiltInRegistries.ITEM.get(ResourceLocation.parse("akashictome:tome"));
        if (tipo == null || tipo.codec() == null) {
            return;
        }
        var ops = jogador.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var inv = jogador.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var pilha = inv.getItem(i);
            if (pilha.is(tome) && pilha.has(tipo)) {
                consertarPilha(pilha, tipo, ops);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void consertarPilha(net.minecraft.world.item.ItemStack pilha, net.minecraft.core.component.DataComponentType<T> tipo,
                                           com.mojang.serialization.DynamicOps<net.minecraft.nbt.Tag> ops) {
        var codec = tipo.codec();
        var tag = codec.encodeStart(ops, pilha.get(tipo)).result().orElse(null);
        if (!(tag instanceof net.minecraft.nbt.ListTag lista)) {
            return;
        }
        boolean mudou = false;
        for (var item : lista) {
            if (item instanceof net.minecraft.nbt.CompoundTag livro) {
                var comps = livro.getCompound("components");
                if (!comps.contains("akashictome:defined_mod")) {
                    comps.putString("akashictome:defined_mod", ResourceLocation.parse(livro.getString("id")).getNamespace());
                    livro.put("components", comps);
                    mudou = true;
                }
            }
        }
        if (mudou) {
            codec.parse(ops, lista).result().ifPresent(v -> pilha.set(tipo, v));
        }
    }

    private StartingTome() {}
}
