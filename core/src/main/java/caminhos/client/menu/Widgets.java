package caminhos.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Flat menu widgets, drawn in code: a dim glass fill and a one-pixel edge that takes the ring colour. */
final class Widgets {
    private Widgets() {
    }

    static class Flat extends Button {
        private final IntSupplier accent;

        Flat(int x, int y, int width, int height, Component label, IntSupplier accent, OnPress press) {
            super(x, y, width, height, label, press, DEFAULT_NARRATION);
            this.accent = accent;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean lit = active && isHoveredOrFocused();
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), lit ? 0xB0141A30 : 0x78060914);
            graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), lit ? 0xE6000000 | accent.getAsInt() : 0x30DCE6FF);
            drawContent(graphics, lit);
        }

        protected void drawContent(GuiGraphics graphics, boolean lit) {
            int colour = !active ? 0xFF676D82 : lit ? 0xFFFFFFFF : 0xFFD6DBEA;
            graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                    getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, colour);
        }
    }

    /** Small square button showing an item. */
    static final class Icon extends Flat {
        private final ItemStack icon;

        Icon(int x, int y, int size, Component label, ItemStack icon, IntSupplier accent, OnPress press) {
            super(x, y, size, size, label, accent, press);
            this.icon = icon;
        }

        @Override
        protected void drawContent(GuiGraphics graphics, boolean lit) {
            graphics.pose().pushPose();
            graphics.pose().translate(getX() + getWidth() / 2F, getY() + getHeight() / 2F, 0F);
            graphics.pose().scale(0.75F, 0.75F, 1F);
            graphics.renderFakeItem(icon, -8, -8);
            graphics.pose().popPose();
        }
    }

    /** One ring of the row: dim until hovered, glowing and underlined while worn. */
    static final class RingSlot extends Button {
        static final int SIZE = 18;
        private final Corps corps;
        private final BooleanSupplier selected;

        RingSlot(int x, int y, Corps corps, BooleanSupplier selected, OnPress press) {
            super(x, y, SIZE, SIZE, Component.empty().append(corps.corpsName()).append(" - ").append(corps.emotion()),
                    press, DEFAULT_NARRATION);
            this.corps = corps;
            this.selected = selected;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean on = selected.getAsBoolean();
            boolean lit = isHoveredOrFocused();
            if (on || lit) {
                Art.glow(graphics, getX() + SIZE / 2F, getY() + SIZE / 2F, on ? 34F : 24F, corps.rgb, on ? 0.65F : 0.35F);
            }
            RenderSystem.enableBlend();
            graphics.setColor(1F, 1F, 1F, on || lit ? 1F : 0.62F);
            graphics.blit(corps.ringIcon(), getX() + 1, getY() + (lit ? 0 : 1), 0, 0, 16, 16, 16, 16);
            graphics.setColor(1F, 1F, 1F, 1F);
            if (on) {
                int edge = 0xFF000000 | corps.rgb;
                graphics.fill(getX() + 3, getY() + SIZE, getX() + SIZE - 3, getY() + SIZE + 1, edge);
            }
        }
    }
}
