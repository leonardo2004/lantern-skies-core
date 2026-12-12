package caminhos.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Texture locations and the two tinted draws the menu needs. */
final class Art {
    static final ResourceLocation BACKGROUND = menu("background");
    static final ResourceLocation LOGO = menu("logo");
    static final ResourceLocation GLOW = menu("glow");

    private Art() {
    }

    private static ResourceLocation menu(String name) {
        return ResourceLocation.fromNamespaceAndPath("caminhos", "textures/gui/menu/" + name + ".png");
    }

    static void tint(int rgb, float alpha) {
        RenderSystem.setShaderColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    static void untint() {
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
    }

    /** A soft round light centred on (x, y). */
    static void glow(GuiGraphics graphics, float x, float y, float size, int rgb, float alpha) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(770, 1); // additive: source alpha, one
        tint(rgb, alpha);
        graphics.pose().pushPose();
        graphics.pose().translate(x - size / 2F, y - size / 2F, 0F);
        graphics.pose().scale(size / 64F, size / 64F, 1F);
        graphics.blit(GLOW, 0, 0, 0, 0, 64, 64, 64, 64);
        graphics.pose().popPose();
        untint();
        RenderSystem.defaultBlendFunc();
    }
}
