package caminhos.mixin;

import caminhos.Config;
import io.github.vidarrcrib.createlanterns.central.CentralBattery;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * With planets from another mod present (Create Cosmonautics), the Central Battery of Create: Lanterns only
 * recharges lanterns on specific worlds. This option allows it everywhere. Rings were never restricted.
 */
@Mixin(value = CentralBattery.class, remap = false)
public abstract class RecargaLanternasMixin {
    @Inject(method = "rechargesLanterns", at = @At("HEAD"), cancellable = true)
    private static void caminhos$emQualquerLugar(Level nivel, CentralBattery.Light luz, CallbackInfoReturnable<Boolean> retorno) {
        if (Config.recargaLivre()) retorno.setReturnValue(true);
    }
}
