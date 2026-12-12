package caminhos.mixin;

import modernmods.modernfoundry.library.tools.nbt.ModifierNBT;
import modernmods.modernfoundry.library.tools.nbt.ToolStack;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pyre.tinkerslevellingaddon.util.BuiltIn;

/** Adds Improvable to the tool's traits, in the first step of the modifier list. */
@Mixin(value = ToolStack.class, remap = false)
public abstract class ImprovableBuiltInMixin {
    @Shadow @Final private Item item;

    @Shadow public abstract ModifierNBT getUpgrades();

    @Redirect(method = "rebuildStats", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lmodernmods/modernfoundry/library/tools/nbt/ModifierNBT$Builder;build()Lmodernmods/modernfoundry/library/tools/nbt/ModifierNBT;"))
    private ModifierNBT lanternskies$addImprovable(ModifierNBT.Builder builder) {
        if (BuiltIn.accepts(item) && getUpgrades().getLevel(BuiltIn.IMPROVABLE) == 0) {
            builder.add(BuiltIn.IMPROVABLE, 1);
        }
        return builder.build();
    }
}
