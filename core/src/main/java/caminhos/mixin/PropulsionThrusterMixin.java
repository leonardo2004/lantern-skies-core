package caminhos.mixin;

import caminhos.Config;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create Propulsion's fuel thrusters cost iron and copper and pushed just as hard at any height, so they reached space
 * long before a rocket. In the Overworld they now lose their thrust high up, as a jet engine does.
 */
@Mixin(targets = "dev.propulsionteam.propulsionsimulated.content.thruster.AbstractThrusterBlockEntity", remap = false)
public abstract class PropulsionThrusterMixin {
    @Shadow
    public abstract boolean isIon();

    @ModifyReturnValue(method = "calculateAtmosphericFactor", at = @At("RETURN"))
    private double caminhos$semAr(double factor) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.dimension() != Level.OVERWORLD || isIon() || self.getClass().getSimpleName().startsWith("Creative")) {
            return factor;
        }
        return factor * Config.ar(Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(self.getBlockPos())).y);
    }
}
