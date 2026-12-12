package caminhos.client.menu;

import caminhos.client.ClientConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ModListScreen;
import org.slf4j.LoggerFactory;

/**
 * The Create: Lantern Skies main menu: a quiet starry sky, the title, four flat buttons, the player's own
 * skin wearing a lantern corps suit and a row of the nine rings to switch between them.
 */
public final class LanternTitleScreen extends Screen {
    private static final int SKY_W = 1920, SKY_H = 1080;
    private static final int LOGO_W = 1712, LOGO_H = 580;

    private static final int BUTTON_W = 160, BUTTON_H = 18, BUTTON_GAP = 4, ICON_SIZE = 18;
    private static final int COLUMN_H = 4 * BUTTON_H + 4 * BUTTON_GAP + ICON_SIZE;
    private static final int RING_STEP = 24, RING_ROW_W = 8 * RING_STEP + Widgets.RingSlot.SIZE;
    private static final int FIGURE_W = 56, FIGURE_H = COLUMN_H;
    private static final int DEFAULT_ACCENT = 0xE8C480;

    private static boolean introPlayed;

    private final MirrorFigure figure = new MirrorFigure();
    private final StarField stars = new StarField();
    private final long openedAt = Util.getMillis();
    private final boolean intro;

    private long ringChangedAt = Util.getMillis();
    @Nullable
    private Corps ring = Corps.byId(ClientConfig.mirrorRing());
    @Nullable
    private String splash;

    private int columnX, columnY, figureX, ringX, ringY;
    private float logoX, logoY, logoW, logoH;

    public LanternTitleScreen() {
        super(Component.translatable("caminhos.menu.title"));
        this.intro = !introPlayed;
        introPlayed = true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private void layout() {
        float maxLogoW = Math.min(width * 0.70F, 460F);
        float maxLogoH = Math.max(36F, height * 0.38F);
        logoW = Math.min(maxLogoW, maxLogoH * LOGO_W / LOGO_H);
        // draw the title one to one when the window is close to that size, so its edges stay crisp
        double oneToOne = LOGO_W / minecraft.getWindow().getGuiScale();
        if (Math.abs(oneToOne - logoW) < logoW * 0.07 && oneToOne <= width - 8) logoW = (float) oneToOne;
        logoH = logoW * LOGO_H / LOGO_W;
        logoX = (width - logoW) / 2F;

        // title, buttons and ring row (with its caption) share the free height
        int content = Math.round(logoH) + 12 + COLUMN_H + 8 + Widgets.RingSlot.SIZE + 12;
        int free = Math.max(0, height - content - 14);
        logoY = 4 + free * 0.40F;
        columnY = Math.round(logoY + logoH) + 12 + Math.round(free * 0.18F);
        columnX = (width - BUTTON_W) / 2;
        ringY = Math.min(columnY + COLUMN_H + 8 + Math.min(18, Math.round(free * 0.2F)), height - 36);
        ringX = (width - RING_ROW_W) / 2;
        figureX = columnX - 20 - FIGURE_W;
    }

    private boolean showFigure() {
        return figureX >= 10;
    }

    private int accent() {
        return ring == null ? DEFAULT_ACCENT : ring.textColour() & 0xFFFFFF;
    }

    @Override
    protected void init() {
        layout();
        if (splash == null) splash = ClientConfig.splash() ? pickSplash() : "";

        int step = BUTTON_H + BUTTON_GAP;
        flat(columnY, Component.translatable("caminhos.menu.play"), b -> minecraft.setScreen(new SelectWorldScreen(this)));
        flat(columnY + step, Component.translatable("menu.multiplayer"), b -> minecraft.setScreen(
                minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)))
                .active = minecraft.allowsMultiplayer();
        flat(columnY + step * 2, Component.translatable("menu.options"),
                b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        flat(columnY + step * 3, Component.translatable("caminhos.menu.quit"), b -> minecraft.stop());
        iconRow(columnY + step * 4);

        for (Corps corps : Corps.values()) {
            Widgets.RingSlot slot = new Widgets.RingSlot(ringX + corps.ordinal() * RING_STEP, ringY, corps,
                    () -> ring == corps, b -> choose(corps));
            slot.setTooltip(Tooltip.create(Component.empty()
                    .append(corps.corpsName().copy().withColor(corps.textColour() & 0xFFFFFF))
                    .append("\n").append(corps.emotion())
                    .append("\n").append(Component.translatable("caminhos.menu.ring_hint").withColor(0x9A9A9A))));
            addRenderableWidget(slot);
        }

        Component copyright = Component.literal("Copyright Mojang AB. Do not distribute!");
        int copyrightW = font.width(copyright);
        addRenderableWidget(new PlainTextButton(width - copyrightW - 2, height - 10, copyrightW, 10, copyright,
                b -> minecraft.setScreen(new CreditsAndAttributionScreen(this)), font));
    }

    private Widgets.Flat flat(int y, Component label, Button.OnPress press) {
        return addRenderableWidget(new Widgets.Flat(columnX, y, BUTTON_W, BUTTON_H, label, this::accent, press));
    }

    /** Small square buttons under the column: Create settings, skin and mod list. */
    private void iconRow(int y) {
        boolean withCreate = createMenu() != null;
        int count = withCreate ? 3 : 2;
        int x = (width - (count * ICON_SIZE + (count - 1) * BUTTON_GAP)) / 2;
        if (withCreate) {
            icon(x, y, item("create", "goggles", Items.SPYGLASS), "caminhos.menu.create",
                    b -> minecraft.setScreen(createMenu()));
            x += ICON_SIZE + BUTTON_GAP;
        }
        icon(x, y, new ItemStack(Items.ARMOR_STAND), "options.skinCustomisation",
                b -> minecraft.setScreen(new SkinCustomizationScreen(this, minecraft.options)));
        x += ICON_SIZE + BUTTON_GAP;
        icon(x, y, new ItemStack(Items.BOOKSHELF), "fml.menu.mods", b -> minecraft.setScreen(new ModListScreen(this)));
    }

    private void icon(int x, int y, ItemStack stack, String key, Button.OnPress press) {
        Component label = Component.translatable(key);
        Widgets.Icon button = new Widgets.Icon(x, y, ICON_SIZE, label, stack, this::accent, press);
        button.setTooltip(Tooltip.create(label));
        addRenderableWidget(button);
    }

    private static ItemStack item(String namespace, String path, Item fallback) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .orElse(fallback));
    }

    /** Create's own config menu, looked up by name so this screen still works without it. */
    @Nullable
    private Screen createMenu() {
        if (!ModList.get().isLoaded("create")) return null;
        try {
            return (Screen) Class.forName("com.simibubi.create.infrastructure.gui.CreateMainMenuScreen")
                    .getConstructor(Screen.class).newInstance(this);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    private String pickSplash() {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath("caminhos", "texts/splashes.txt");
        try (BufferedReader reader = minecraft.getResourceManager().openAsReader(file)) {
            List<String> lines = reader.lines().map(String::trim).filter(s -> !s.isEmpty()).toList();
            return lines.isEmpty() ? "" : lines.get(new Random().nextInt(lines.size()));
        } catch (IOException e) {
            LoggerFactory.getLogger("caminhos").warn("No splash texts", e);
            return "";
        }
    }

    private void cycle(int by) {
        Corps[] all = Corps.values();
        int count = all.length + 1; // the extra step is "no ring"
        int now = ring == null ? all.length : ring.ordinal();
        int next = Math.floorMod(now + by, count);
        wear(next == all.length ? null : all[next]);
    }

    /** A click on a ring puts it on, or takes it off if it is the one being worn. */
    private void choose(Corps corps) {
        wear(ring == corps ? null : corps);
    }

    private void wear(@Nullable Corps corps) {
        ring = corps;
        ringChangedAt = Util.getMillis();
        ClientConfig.saveMirrorRing(corps == null ? "none" : corps.id);
        playRingSound(corps);
    }

    private void playRingSound(@Nullable Corps corps) {
        ResourceLocation sound = ResourceLocation.fromNamespaceAndPath("createlanterns",
                corps == null ? "ring.remove" : "ring.activate");
        BuiltInRegistries.SOUND_EVENT.getOptional(sound).ifPresentOrElse(
                event -> minecraft.getSoundManager().play(SimpleSoundInstance.forUI(event, 1.0F, 0.6F)),
                () -> minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARMOR_EQUIP_GOLD.value(), 1.0F)));
    }

    private boolean overFigure(double mouseX, double mouseY) {
        return showFigure() && mouseX >= figureX && mouseX < figureX + FIGURE_W && mouseY >= columnY && mouseY < columnY + FIGURE_H;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && overFigure(mouseX, mouseY)) {
            cycle(button == 0 ? 1 : -1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        boolean overRings = mouseX >= ringX && mouseX < ringX + RING_ROW_W && mouseY >= ringY && mouseY < ringY + Widgets.RingSlot.SIZE;
        if ((overFigure(mouseX, mouseY) || overRings) && scrollY != 0) {
            cycle(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ------------------------------------------------------------------ drawing

    /** Replaces the panorama and blur: everything behind the widgets is painted here. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float time = (now % 3_600_000L) / 1000F;

        sky(graphics, mouseX, mouseY);
        stars.draw(graphics, width, height, time);
        if (columnGlow()) Art.glow(graphics, width / 2F, columnY + COLUMN_H / 2F, 330F, ring.rgb, 0.20F);
        if (showFigure()) {
            panel(graphics, time);
            figure(graphics, mouseX, mouseY, time, (now - ringChangedAt) / 50F);
        }
    }

    private void sky(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, width, height, 0xFF070A18);
        float scale = Math.max(width / (float) SKY_W, height / (float) SKY_H) * 1.012F;
        float offsetX = (width - SKY_W * scale) / 2F - (mouseX / (float) Math.max(1, width) - 0.5F) * width * 0.008F;
        float offsetY = (height - SKY_H * scale) / 2F - (mouseY / (float) Math.max(1, height) - 0.5F) * height * 0.008F;
        minecraft.getTextureManager().getTexture(Art.BACKGROUND).setFilter(true, false);
        graphics.pose().pushPose();
        graphics.pose().translate(offsetX, offsetY, 0F);
        graphics.pose().scale(scale, scale, 1F);
        RenderSystem.enableBlend();
        graphics.blit(Art.BACKGROUND, 0, 0, 0, 0, SKY_W, SKY_H, SKY_W, SKY_H);
        graphics.pose().popPose();
    }

    private boolean columnGlow() {
        return ring != null;
    }

    private static int blend(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    /** The mirror: a riveted steel frame around a window that fills with the colour of the ring. */
    private void panel(GuiGraphics graphics, float time) {
        int x0 = figureX - 6, x1 = figureX + FIGURE_W + 6, y0 = columnY - 4, y1 = columnY + FIGURE_H + 2;
        int colour = accent();
        float pulse = 0.88F + 0.12F * Mth.sin(time * 1.7F);
        if (ring != null) Art.glow(graphics, (x0 + x1) / 2F, (y0 + y1) / 2F, 250F, ring.rgb, 0.40F * pulse);
        graphics.fill(x0 - 3, y0 - 3, x1 + 3, y1 + 3, 0xFF141A26);
        graphics.fill(x0 - 2, y0 - 2, x1 + 2, y1 + 2, 0xFF5A6678);
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF2C3544);
        graphics.fillGradient(x0, y0, x1, y1, blend(0x080C1A, colour, 0.10F), blend(0x080C1A, colour, ring == null ? 0.10F : 0.55F));
        graphics.enableScissor(x0, y0, x1, y1);
        if (ring != null) {
            Art.glow(graphics, (x0 + x1) / 2F, y1 - 40F, 190F, ring.rgb, 0.95F * pulse);
            Art.glow(graphics, (x0 + x1) / 2F, y1 - 40F, 90F, 0xFFFFFF, 0.28F * pulse);
        }
        graphics.disableScissor();
        graphics.fill(x0 + 6, y1 - 9, x1 - 6, y1 - 8, 0xB0000000 | colour);
        for (int[] corner : new int[][]{{x0 - 2, y0 - 2}, {x1, y0 - 2}, {x0 - 2, y1}, {x1, y1}}) {
            graphics.fill(corner[0], corner[1], corner[0] + 2, corner[1] + 2, 0xFFD2DAE6);
        }
    }

    private void figure(GuiGraphics graphics, int mouseX, int mouseY, float time, float sinceRing) {
        int centre = figureX + FIGURE_W / 2;
        float feet = columnY + FIGURE_H - 4F;
        // the figure is drawn with its Z axis mirrored, so a positive turn goes to the viewer's left: negate to follow the mouse
        float lookX = -(float) Math.atan((mouseX - centre) / 70.0) * 22F;
        float headX = -(float) Math.atan((mouseX - centre) / 40.0) * 30F;
        float headY = (float) Math.atan((mouseY - (feet - 84F)) / 50.0) * 18F;
        figure.draw(graphics, centre, feet, 48F, lookX, headX, headY, time, ring, sinceRing);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float time = (Util.getMillis() % 3_600_000L) / 1000F;

        minecraft.getTextureManager().getTexture(Art.LOGO).setFilter(true, false);
        graphics.pose().pushPose();
        graphics.pose().translate(logoX, logoY, 10F);
        graphics.pose().scale(logoW / LOGO_W, logoH / LOGO_H, 1F);
        RenderSystem.enableBlend();
        graphics.blit(Art.LOGO, 0, 0, 0, 0, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
        graphics.pose().popPose();
        splashText(graphics, time);

        Component caption = ring == null ? Component.translatable("caminhos.menu.no_ring")
                : Component.empty().append(ring.corpsName()).append("  -  ").append(ring.emotion());
        int captionY = ringY + Widgets.RingSlot.SIZE + 4;
        if (captionY + 8 <= height - 11) {
            graphics.drawCenteredString(font, caption, width / 2, captionY, ring == null ? 0xFF8E94AC : ring.textColour());
        }
        footer(graphics);

        if (intro) {
            float fade = 1F - Mth.clamp((Util.getMillis() - openedAt) / 900F, 0F, 1F);
            if (fade > 0.01F) {
                graphics.pose().pushPose();
                graphics.pose().translate(0F, 0F, 600F);
                graphics.fill(0, 0, width, height, (int) (fade * 255F) << 24);
                graphics.pose().popPose();
            }
        }
    }

    private void splashText(GuiGraphics graphics, float time) {
        if (splash == null || splash.isEmpty() || minecraft.options.hideSplashTexts().get()) return;
        float pulse = 1.2F - Math.abs(Mth.sin(time * Mth.TWO_PI)) * 0.05F;
        pulse = pulse * 100F / (font.width(splash) + 36F);
        graphics.pose().pushPose();
        graphics.pose().translate(Math.min(logoX + logoW * 0.90F, width - 62F), logoY + logoH * 0.92F, 400F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(-16F));
        graphics.pose().scale(pulse, pulse, 1F);
        graphics.drawCenteredString(font, splash, 0, -8, 0xFFFFE94D);
        graphics.pose().popPose();
    }

    /** One quiet line in the corner; on narrow windows it gives way to the copyright notice. */
    private void footer(GuiGraphics graphics) {
        String full = "Lantern Skies " + ClientConfig.packVersion() + "  -  Minecraft "
                + SharedConstants.getCurrentVersion().getName();
        String brief = "Lantern Skies " + ClientConfig.packVersion();
        int room = width - font.width("Copyright Mojang AB. Do not distribute!") - 12;
        String text = font.width(full) <= room ? full : font.width(brief) <= room ? brief : "";
        graphics.drawString(font, text, 3, height - 10, 0xFF7C829C);
    }

    @Override
    public Component getNarrationMessage() {
        return Component.translatable("caminhos.menu.title");
    }
}
