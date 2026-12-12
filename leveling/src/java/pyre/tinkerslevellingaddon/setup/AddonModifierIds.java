package pyre.tinkerslevellingaddon.setup;

import pyre.tinkerslevellingaddon.TinkersLevellingAddon;
import modernmods.modernfoundry.library.modifiers.ModifierId;

public final class AddonModifierIds {

    public static final ModifierId IMPROVABLE = create("improvable");

    public static ModifierId create(String name) {
        return new ModifierId(TinkersLevellingAddon.MOD_ID, name);
    }

    private AddonModifierIds() {
        // hide constructor
    }
}
