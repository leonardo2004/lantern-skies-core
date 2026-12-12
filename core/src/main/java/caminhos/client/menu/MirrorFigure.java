package caminhos.client.menu;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.vidarrcrib.createlanterns.client.render.RingRenderer;
import io.github.vidarrcrib.createlanterns.client.render.SuitVisuals;
import io.github.vidarrcrib.createlanterns.ring.SuitStyle;
import io.github.vidarrcrib.createlanterns.spectrum.Spectrum;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Draws the player's own skin in a GUI, without a world, wearing a lantern corps suit and ring.
 * The suit and ring are drawn by Create: Lanterns itself. If that renderer changes in a later version,
 * the mirror falls back to the plain skin instead of crashing the menu.
 */
final class MirrorFigure {
    private static final Logger LOGGER = LoggerFactory.getLogger("caminhos");
    private static final int FULL_BRIGHT = 15728880;
    /** Ticks Create: Lanterns takes to form a whole suit. */
    static final float FORM_TICKS = 30F;

    private PlayerModel<AbstractClientPlayer> wide;
    private PlayerModel<AbstractClientPlayer> slim;
    private Supplier<PlayerSkin> skins;
    private boolean suitUnavailable;

    /**
     * @param feetY     screen y of the soles
     * @param scale     GUI pixels per block
     * @param yaw       body turn in degrees, 0 faces the viewer
     * @param sinceRing ticks since the current ring was put on
     */
    void draw(GuiGraphics graphics, float x, float feetY, float scale, float yaw, float headYaw, float headPitch,
              float time, @Nullable Corps corps, float sinceRing) {
        Minecraft minecraft = Minecraft.getInstance();
        if (skins == null) skins = minecraft.getSkinManager().lookupInsecure(minecraft.getGameProfile());
        PlayerSkin skin = skins.get();
        boolean isSlim = skin.model() == PlayerSkin.Model.SLIM;
        PlayerModel<AbstractClientPlayer> model = model(minecraft, isSlim);
        boolean ringLeft = minecraft.options.mainHand().get() == HumanoidArm.LEFT;

        pose(model, time, headYaw - yaw, headPitch, ringLeft, corps == null ? 1F : Mth.clamp(sinceRing / FORM_TICKS, 0F, 1F));

        PoseStack stack = graphics.pose();
        stack.pushPose();
        stack.translate(x, feetY, 220F);
        stack.scale(scale, scale, -scale);
        stack.mulPose(Axis.YP.rotationDegrees(yaw));
        stack.translate(0F, -1.501F, 0F);
        graphics.flush();
        Lighting.setupForEntityInInventory();
        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        try {
            Spectrum spectrum = corps == null || suitUnavailable ? null : corps.spectrum();
            if (spectrum == null) {
                drawSkin(minecraft.options, stack, buffers, model, skin);
            } else {
                try {
                    drawSuited(minecraft.options, stack, buffers, model, skin, spectrum, isSlim, ringLeft, sinceRing);
                } catch (RuntimeException | LinkageError e) {
                    suitUnavailable = true;
                    LOGGER.warn("The main menu cannot draw the lantern suit with this version of Create: Lanterns", e);
                }
            }
        } finally {
            graphics.flush();
            Lighting.setupFor3DItems();
            stack.popPose();
        }
    }

    private static void drawSkin(Options options, PoseStack stack, MultiBufferSource buffers,
                                 PlayerModel<AbstractClientPlayer> model, PlayerSkin skin) {
        outerLayers(model, options);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(skin.texture()));
        model.renderToBuffer(stack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }

    private static void drawSuited(Options options, PoseStack stack, MultiBufferSource buffers,
                                   PlayerModel<AbstractClientPlayer> model, PlayerSkin skin, Spectrum spectrum,
                                   boolean isSlim, boolean ringLeft, float sinceRing) {
        RingRenderer.setWorldPass(false);
        boolean forming = sinceRing < FORM_TICKS;
        float progress = Mth.clamp(sinceRing / FORM_TICKS, 0F, 1F);
        float head = forming ? Mth.clamp((progress - 0.3F) / 0.3F, 0F, 1F) : 1F;
        int parts = SuitVisuals.Part.values().length;
        SuitVisuals.Look look = SuitVisuals.lookAt(forming ? sinceRing : FORM_TICKS, true, ringLeft,
                new SuitVisuals.Look(new float[parts], new float[parts], new float[parts]));
        boolean masked = SuitVisuals.masked(spectrum, SuitStyle.V4, isSlim);
        SuitVisuals.Side hatSide = forming ? SuitVisuals.hatSide(false, masked) : null;

        outerLayers(model, options);
        if (look != null) SuitVisuals.coverSkin(model, look, hatSide == null && masked);
        boolean hatShown = model.hat.visible;
        if (hatSide != null) model.hat.visible = false;

        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(skin.texture()));
        model.renderToBuffer(stack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        if (hatSide != null && hatShown) {
            SuitVisuals.drawSweptHat(stack, consumer, model.hat, head, hatSide, FULL_BRIGHT);
        }
        float glow = forming ? 1F : 0.55F;
        if (look != null) {
            SuitVisuals.Worn worn = new SuitVisuals.Worn(spectrum, SuitStyle.V4, ringLeft, spectrum.palette().primary(), glow, false);
            SuitVisuals.drawSweep(stack, buffers, worn, look, model, isSlim, FULL_BRIGHT, SuitVisuals.Side.FORMED, head, null);
        }
        ModelPart arm = ringLeft ? model.leftArm : model.rightArm;
        float lift = look != null && SuitVisuals.ringCovered(look, ringLeft) ? 0.57F : 0F;
        Matrix4f fit = RingRenderer.onArm(isSlim, ringLeft, 0, lift, new Matrix4f());
        stack.pushPose();
        arm.translateAndRotate(stack);
        RingRenderer.renderRing(stack, buffers, FULL_BRIGHT, fit, glow, spectrum, true);
        stack.popPose();
    }

    private static void outerLayers(PlayerModel<AbstractClientPlayer> model, Options options) {
        model.setAllVisible(true);
        model.hat.visible = options.isModelPartEnabled(PlayerModelPart.HAT);
        model.jacket.visible = options.isModelPartEnabled(PlayerModelPart.JACKET);
        model.leftSleeve.visible = options.isModelPartEnabled(PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible = options.isModelPartEnabled(PlayerModelPart.RIGHT_SLEEVE);
        model.leftPants.visible = options.isModelPartEnabled(PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible = options.isModelPartEnabled(PlayerModelPart.RIGHT_PANTS_LEG);
    }

    /** Idle breathing, the head following the mouse, and the ring hand raised while the suit forms. */
    private static void pose(PlayerModel<AbstractClientPlayer> model, float time, float headYaw, float headPitch,
                             boolean ringLeft, float formed) {
        float breath = Mth.sin(time * 1.6F);
        model.young = false;
        model.head.yRot = Mth.clamp(headYaw, -45F, 45F) * Mth.DEG_TO_RAD;
        model.head.xRot = Mth.clamp(headPitch, -25F, 25F) * Mth.DEG_TO_RAD;
        model.rightArm.xRot = breath * 0.03F;
        model.leftArm.xRot = -breath * 0.03F;
        model.rightArm.zRot = 0.06F + breath * 0.025F;
        model.leftArm.zRot = -0.06F - breath * 0.025F;
        model.rightArm.yRot = 0F;
        model.leftArm.yRot = 0F;
        model.rightLeg.xRot = 0F;
        model.leftLeg.xRot = 0F;
        float raise = Mth.sin(formed * Mth.PI);
        ModelPart ringArm = ringLeft ? model.leftArm : model.rightArm;
        ringArm.xRot -= raise * 1.35F;
        ringArm.yRot += raise * (ringLeft ? 0.35F : -0.35F);
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    private PlayerModel<AbstractClientPlayer> model(Minecraft minecraft, boolean isSlim) {
        if (isSlim) {
            if (slim == null) slim = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
            return slim;
        }
        if (wide == null) wide = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        return wide;
    }
}
