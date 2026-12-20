package caminhos.mixin;

import caminhos.FlightSpeed;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Cosmonautics' jetpack reaches about 78 blocks a second while sprinting in air (more with an elytra). Space is left alone. */
@Mixin(targets = "dev.devce.rocketnautics.content.items.JetpackItem", remap = false)
public abstract class CosmosJetpackMixin {
    @Redirect(method = "applyJetpackPhysics", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private static void caminhos$limita(Player player, Vec3 motion) {
        player.setDeltaMovement(FlightSpeed.jetpack(player, player.getDeltaMovement(), motion));
    }
}
