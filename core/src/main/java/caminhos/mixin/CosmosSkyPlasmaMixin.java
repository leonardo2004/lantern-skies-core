package caminhos.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

/**
 * Cosmonautics redraws the 64x64 plasma texture of its sun on the render thread every game tick, with domain-warped
 * noise for each pixel, and does it before checking whether the sun is visible. Nearly all the cost is the noise, a pure
 * function of three numbers, so it is computed on Minecraft's background threads every 10 ticks; the original method
 * then runs once, reading the finished values, and uploads the texture.
 *
 * The first redraw runs untouched and records the points the mod samples. Only z changes with time, and the first point
 * sits at z = time, so the others are stored relative to it. If anything doesn't match, the original noise is used.
 */
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
public abstract class CosmosSkyPlasmaMixin {
    @Shadow public static ResourceLocation STAR_PLASMA_TEXTURE_ID;

    @Unique private static final int CAMINHOS_INTERVALO = 10;
    /** x, y, z of each sample, in the order the mod asks for them; complete once caminhos$ruido is set */
    @Unique private static DoubleArrayList caminhos$pontos = new DoubleArrayList();
    @Unique private static Operation<Double> caminhos$ruido;
    @Unique private static CompletableFuture<double[]> caminhos$pedido;
    @Unique private static long caminhos$tickDoPedido = Long.MIN_VALUE;
    @Unique private static double[] caminhos$prontos;
    @Unique private static int caminhos$proximo;

    @Inject(method = "ensureStarPlasmaTexture", at = @At("HEAD"), cancellable = true)
    private static void caminhos$ruidoEmOutraThread(CallbackInfo info) {
        caminhos$prontos = null;
        caminhos$proximo = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (STAR_PLASMA_TEXTURE_ID == null || caminhos$ruido == null) {
            if (caminhos$ruido == null) {
                caminhos$pontos.clear();
            }
            return;
        }
        if (caminhos$pedido != null) {
            if (!caminhos$pedido.isDone()) {
                info.cancel();
                return;
            }
            if (!caminhos$pedido.isCompletedExceptionally()) {
                caminhos$prontos = caminhos$pedido.join();
            }
            caminhos$pedido = null;
            return;
        }
        long tick = mc.level.getGameTime();
        if (tick % CAMINHOS_INTERVALO == 0 && tick != caminhos$tickDoPedido) {
            caminhos$tickDoPedido = tick;
            double tempo = (double) (tick % 10000L) * 0.05;
            double[] pontos = caminhos$pontos.toDoubleArray();
            Operation<Double> ruido = caminhos$ruido;
            caminhos$pedido = CompletableFuture.supplyAsync(() -> {
                double[] valores = new double[pontos.length / 3];
                for (int i = 0; i < valores.length; i++) {
                    valores[i] = ruido.call(pontos[3 * i], pontos[3 * i + 1], pontos[3 * i + 2] + tempo);
                }
                return valores;
            }, Util.backgroundExecutor());
        }
        info.cancel();
    }

    @WrapOperation(method = "ensureStarPlasmaTexture", at = @At(value = "INVOKE",
            target = "Ldev/devce/rocketnautics/client/SkyHandler$StarNoise;warpedNoise(DDD)D"))
    private static double caminhos$usaPronto(double x, double y, double z, Operation<Double> original) {
        int i = caminhos$proximo++;
        if (caminhos$prontos != null && i < caminhos$prontos.length) {
            return caminhos$prontos[i];
        }
        if (caminhos$ruido == null) {
            caminhos$pontos.add(x);
            caminhos$pontos.add(y);
            caminhos$pontos.add(z);
            if (i == 4095) {
                double tempo = caminhos$pontos.getDouble(2);
                for (int k = 2; k < caminhos$pontos.size(); k += 3) {
                    caminhos$pontos.set(k, caminhos$pontos.getDouble(k) - tempo);
                }
                caminhos$ruido = original;
            }
        }
        return original.call(x, y, z);
    }
}
