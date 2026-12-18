package caminhos.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cosmonautics redraws the 64x64 plasma texture of its sun on the CPU every game tick, with domain-warped noise
 * for each pixel, and does it before checking whether the custom sky is on. A client profile showed it taking
 * 13% of the render thread. Redraw it every 10 ticks instead: the sun still moves, at 2 frames a second.
 */
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
public abstract class CosmosSkyPlasmaMixin {
    @Shadow public static ResourceLocation STAR_PLASMA_TEXTURE_ID;

    private static final int CAMINHOS_INTERVALO = 10;

    @Inject(method = "ensureStarPlasmaTexture", at = @At("HEAD"), cancellable = true)
    private static void caminhos$menosPlasma(CallbackInfo info) {
        Minecraft mc = Minecraft.getInstance();
        if (STAR_PLASMA_TEXTURE_ID != null && mc.level != null && mc.level.getGameTime() % CAMINHOS_INTERVALO != 0) {
            info.cancel();
        }
    }
}
