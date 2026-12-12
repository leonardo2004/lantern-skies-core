package caminhos.mixin;

import modernmods.modernfoundry.library.recipe.TinkerRecipeTypes;
import modernmods.modernfoundry.library.recipe.modifiers.adding.AbstractModifierRecipe;
import modernmods.modernfoundry.library.recipe.modifiers.adding.IncrementalModifierRecipe;
import modernmods.modernfoundry.library.recipe.modifiers.adding.ModifierRecipe;
import modernmods.modernfoundry.library.recipe.tinkerstation.ITinkerStationContainer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * "One slot per upgrade" gives a modifier one recipe for level 1 (takes the slot) and others for later levels (free),
 * often with the same items. The station picks a recipe by its items alone, so a recipe whose levels do not fit the
 * tool steps aside when another recipe for the same modifier takes these items at the tool's level. With no such
 * recipe it stays, to explain why it cannot be applied.
 */
@Mixin(value = {ModifierRecipe.class, IncrementalModifierRecipe.class}, remap = false)
public abstract class SplitModifierRecipeMixin {
    @Inject(method = "matches(Lmodernmods/modernfoundry/library/recipe/tinkerstation/ITinkerStationContainer;Lnet/minecraft/world/level/Level;)Z",
            at = @At("RETURN"), cancellable = true)
    private void lanternskies$onlyMyLevels(ITinkerStationContainer inv, Level world, CallbackInfoReturnable<Boolean> cir) {
        AbstractModifierRecipe recipe = (AbstractModifierRecipe) (Object) this;
        if (!cir.getReturnValueZ() || lanternskies$fits(recipe, inv)) {
            return;
        }
        for (var holder : world.getRecipeManager().getAllRecipesFor(TinkerRecipeTypes.TINKER_STATION.get())) {
            // a recipe that fits returns from its own matches() above, so this does not recurse
            if (holder.value() != recipe && holder.value() instanceof AbstractModifierRecipe other
                    && other.getDisplayResult().getId().equals(recipe.getDisplayResult().getId())
                    && lanternskies$fits(other, inv) && other.matches(inv, world)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }

    private static boolean lanternskies$fits(AbstractModifierRecipe recipe, ITinkerStationContainer inv) {
        var entry = inv.getTinkerable().getUpgrades().getEntry(recipe.getDisplayResult().getId());
        // a half-filled incremental level is still the level being worked on
        boolean filling = recipe instanceof IncrementalModifierRecipe && entry.getAmount(0) > 0;
        return recipe.getLevel().test(filling ? entry.getLevel() : entry.getLevel() + 1);
    }
}
