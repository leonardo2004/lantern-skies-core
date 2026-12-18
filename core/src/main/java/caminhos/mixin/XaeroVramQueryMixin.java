package caminhos.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Xaero's World Map asks the graphics driver for its free video memory on every frame, a synchronous OpenGL query
 * on the render thread, only to decide how many map textures to keep. Once a second is enough. Lives in its own
 * mixin config, which is not required, so the pack still starts without the world map.
 */
@Mixin(targets = "xaero.map.MapLimiter", remap = false)
public abstract class XaeroVramQueryMixin {
    @Unique private long caminhos$ultimaConsulta;

    @Inject(method = "updateAvailableVRAM", at = @At("HEAD"), cancellable = true)
    private void caminhos$consultarMenos(CallbackInfo info) {
        long agora = System.nanoTime();
        if (caminhos$ultimaConsulta != 0 && agora - caminhos$ultimaConsulta < 1_000_000_000L) {
            info.cancel();
            return;
        }
        caminhos$ultimaConsulta = agora;
    }
}
