package caminhos.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.ref.WeakReference;

/**
 * Iron's Spells looks through all curio slots of the viewer for its invisibility ring each time the client asks if an
 * entity is visible: for every entity, name tag and radar dot, on every frame. The answer is about the viewer, so it is
 * the same for all of them. Keep the last one for the rest of the tick. Client only; the server always looks.
 */
@Mixin(targets = "io.redspace.ironsspellbooks.item.curios.CurioBaseItem", remap = false)
public abstract class IronsCurioCacheMixin {
    @Unique private WeakReference<LivingEntity> caminhos$quem;
    @Unique private int caminhos$tick;
    @Unique private boolean caminhos$usa;

    @Unique
    private static boolean caminhos$naTela(LivingEntity entity) {
        return entity != null && entity.level().isClientSide && net.minecraft.client.Minecraft.getInstance().isSameThread();
    }

    @Inject(method = "isEquippedBy", at = @At("HEAD"), cancellable = true)
    private void caminhos$lembra(LivingEntity entity, CallbackInfoReturnable<Boolean> info) {
        if (caminhos$naTela(entity) && caminhos$quem != null && caminhos$quem.get() == entity
                && caminhos$tick == entity.tickCount) {
            info.setReturnValue(caminhos$usa);
        }
    }

    @Inject(method = "isEquippedBy", at = @At("RETURN"))
    private void caminhos$guarda(LivingEntity entity, CallbackInfoReturnable<Boolean> info) {
        if (caminhos$naTela(entity)) {
            if (caminhos$quem == null || caminhos$quem.get() != entity) {
                caminhos$quem = new WeakReference<>(entity);
            }
            caminhos$tick = entity.tickCount;
            caminhos$usa = info.getReturnValueZ();
        }
    }
}
