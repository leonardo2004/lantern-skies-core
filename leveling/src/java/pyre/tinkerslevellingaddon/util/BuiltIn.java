package pyre.tinkerslevellingaddon.util;

import modernmods.modernfoundry.common.TinkerTags;
import modernmods.modernfoundry.library.modifiers.ModifierId;
import modernmods.modernfoundry.library.tools.nbt.ToolStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Improvable comes built into every tool, armor and shield with durability: no recipe and no slot. */
public final class BuiltIn {
    public static final ModifierId IMPROVABLE = new ModifierId("tinkerslevellingaddon", "improvable");

    private BuiltIn() {
    }

    @SuppressWarnings("deprecation")
    public static boolean accepts(Item item) {
        return item.builtInRegistryHolder().is(TinkerTags.Items.DURABILITY);
    }

    /** Rebuilds tools made before Improvable was built in. */
    public static void update(ItemStack stack) {
        if (stack.isEmpty() || !accepts(stack.getItem()) || !ToolStack.isInitialized(stack)) {
            return;
        }
        ToolStack tool = ToolStack.from(stack);
        if (tool.getModifierLevel(IMPROVABLE) == 0) {
            tool.rebuildStats();
        }
    }
}
