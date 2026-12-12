package caminhos.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cosmonautics rates a rocket fuel by its fluid name: kerosene 1.4x thrust per unit and 0.5x burn rate,
 * diesel 1.2x and 0.7x, gasoline 1.1x and 0.8x, everything else (lava) 1x. Blazing blood from Modern Foundry is
 * given a rating just above kerosene, so it lasts longer than lava. Lives in its own mixin config, which is not
 * required, so the pack still starts if Cosmonautics changes.
 */
@Mixin(targets = "dev.devce.rocketnautics.content.blocks.RocketThrusterBlockEntity", remap = false)
public abstract class CosmosFuelMixin {
    @Shadow private FluidTank fuelTank;
    @Shadow private float currentIspMultiplier;
    @Shadow private float currentEfficiencyMultiplier;

    @Inject(method = "updateFuelProperties", at = @At("TAIL"))
    private void caminhos$sangueDeBlaze(CallbackInfo info) {
        FluidStack fluid = fuelTank.getFluid();
        if (fluid.isEmpty()) return;
        String id = BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString();
        if (id.equals("modernfoundry:blazing_blood")) {
            currentIspMultiplier = 1.5F;
            currentEfficiencyMultiplier = 0.45F;
        }
    }
}
