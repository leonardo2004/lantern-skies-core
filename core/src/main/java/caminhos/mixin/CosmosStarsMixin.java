package caminhos.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cosmonautics works out the twinkle of every star on every frame and only then multiplies it by the brightness of the
 * sky, which is zero by day. With zero brightness it draws nothing, so skip the loop and leave the same render state.
 */
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
public abstract class CosmosStarsMixin {
    @Inject(method = "renderSpaceStars", at = @At("HEAD"), cancellable = true)
    private static void caminhos$deDia(PoseStack pose, float brightness, Camera camera, float time, CallbackInfo info) {
        if (brightness <= 0.0F) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            info.cancel();
        }
    }
}
