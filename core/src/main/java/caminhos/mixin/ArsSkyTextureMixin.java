package caminhos.mixin;

import caminhos.client.SkyweaveUse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ars Nouveau draws the sky, the clouds and the rain a second time on every frame, into a hidden texture the size of
 * the window. Only its Sky Block shows that texture. Skip it unless a Sky Block was drawn in the last two seconds, the
 * same path the mod takes with disable_skyweave = true. The first call always runs, so the texture exists.
 */
@Mixin(targets = "com.hollingsworth.arsnouveau.client.SkyTextureHandler", remap = false)
public abstract class ArsSkyTextureMixin {
    @Unique private static boolean caminhos$criada;

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private static void caminhos$soComSkyBlock(CallbackInfo info) {
        if (caminhos$criada && !SkyweaveUse.recent()) {
            info.cancel();
        }
    }

    @Inject(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/pipeline/TextureTarget;bindWrite(Z)V"))
    private static void caminhos$existe(CallbackInfo info) {
        caminhos$criada = true;
    }
}
