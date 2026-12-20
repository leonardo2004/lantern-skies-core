package caminhos.mixin;

import caminhos.Config;
import caminhos.FlightSpeed;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Rockets carry an elytra at 33.5 blocks a second, faster than most Create Aeronautics planes. Scale both numbers of the
 * push, so it feels the same and only settles at a lower speed. Covers every elytra, as they all use this rocket.
 */
@Mixin(FireworkRocketEntity.class)
public abstract class ElytraRocketMixin {
    @ModifyConstant(method = "tick", constant = {@Constant(doubleValue = 1.5), @Constant(doubleValue = 0.1)})
    private double caminhos$devagar(double value) {
        return value * Config.vooElytra() / FlightSpeed.VANILLA_ROCKET;
    }
}
