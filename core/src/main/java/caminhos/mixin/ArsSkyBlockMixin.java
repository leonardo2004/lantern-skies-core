package caminhos.mixin;

import caminhos.client.SkyweaveUse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells ArsSkyTextureMixin that a Sky Block is on screen. */
@Mixin(targets = "com.hollingsworth.arsnouveau.client.renderer.tile.SkyBlockRenderer", remap = false)
public abstract class ArsSkyBlockMixin {
    @Inject(method = "render(Lcom/hollingsworth/arsnouveau/common/block/tile/SkyBlockTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"))
    private void caminhos$visivel(CallbackInfo info) {
        SkyweaveUse.mark();
    }
}
