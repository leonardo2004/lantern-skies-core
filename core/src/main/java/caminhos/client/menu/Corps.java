package caminhos.client.menu;

import io.github.vidarrcrib.createlanterns.registry.GLRegistries;
import io.github.vidarrcrib.createlanterns.spectrum.Spectrum;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The nine lantern corps of the emotional spectrum, in spectrum order. Names come from Create: Lanterns. */
enum Corps {
    RED("red", 0xE83E3A),
    ORANGE("orange", 0xFF8620),
    YELLOW("yellow", 0xFFD63A),
    GREEN("green", 0x3EDE68),
    BLUE("blue", 0x48ACFF),
    INDIGO("indigo", 0x706CE8),
    VIOLET("violet", 0xEC60CC),
    WHITE("white", 0xECF4FF),
    BLACK("black", 0x8474A8);

    final String id;
    final int rgb;

    Corps(String id, int rgb) {
        this.id = id;
        this.rgb = rgb;
    }

    @Nullable
    static Corps byId(String id) {
        for (Corps corps : values()) {
            if (corps.id.equals(id)) return corps;
        }
        return null;
    }

    /** The 16x16 ring icon shipped by Create: Lanterns (the green ring uses the unprefixed file). */
    ResourceLocation ringIcon() {
        String prefix = this == GREEN ? "" : id + "_";
        return ResourceLocation.fromNamespaceAndPath("createlanterns", "textures/item/" + prefix + "power_ring_icon.png");
    }

    @Nullable
    Spectrum spectrum() {
        try {
            return GLRegistries.byName(id);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    Component corpsName() {
        return Component.translatable("spectrum.createlanterns." + id + ".corps");
    }

    Component emotion() {
        return Component.translatable("spectrum.createlanterns." + id + ".power");
    }

    /** The corps colour lifted towards white so it stays readable as text. */
    int textColour() {
        int r = (rgb >> 16 & 255), g = (rgb >> 8 & 255), b = (rgb & 255);
        return 0xFF000000 | (r + (255 - r) * 2 / 5) << 16 | (g + (255 - g) * 2 / 5) << 8 | (b + (255 - b) * 2 / 5);
    }
}
