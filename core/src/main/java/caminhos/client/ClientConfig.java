package caminhos.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue CUSTOM_MENU;
    private static final ModConfigSpec.ConfigValue<String> MIRROR_RING;
    private static final ModConfigSpec.ConfigValue<String> PACK_VERSION;
    private static final ModConfigSpec.BooleanValue SPLASH;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("main_menu");
        CUSTOM_MENU = builder.comment("Show the Create: Lantern Skies main menu instead of the vanilla one.")
                .define("enabled", true);
        MIRROR_RING = builder.comment("Ring worn by your reflection on the main menu: red, orange, yellow, green, blue,",
                        "indigo, violet, white, black, or none. The menu saves your last choice here.")
                .define("mirrorRing", "green");
        PACK_VERSION = builder.comment("Modpack version printed in the corner of the main menu.")
                .define("packVersion", "1.0.0");
        SPLASH = builder.comment("Show a Minecraft-style splash line next to the title.")
                .define("splash", false);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    public static boolean customMenu() {
        return !SPEC.isLoaded() || CUSTOM_MENU.get();
    }

    public static String mirrorRing() {
        return SPEC.isLoaded() ? MIRROR_RING.get() : "green";
    }

    public static void saveMirrorRing(String ring) {
        if (SPEC.isLoaded() && !MIRROR_RING.get().equals(ring)) {
            MIRROR_RING.set(ring);
            MIRROR_RING.save();
        }
    }

    public static boolean splash() {
        return SPEC.isLoaded() && SPLASH.get();
    }

    public static String packVersion() {
        return SPEC.isLoaded() ? PACK_VERSION.get() : "1.0.0";
    }
}
