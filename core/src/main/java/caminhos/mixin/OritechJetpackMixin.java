package caminhos.mixin;

import caminhos.FlightSpeed;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Oritech's jetpacks push with no top speed: a fuelled Boosted Elytra passed 100 blocks a second. */
@Mixin(targets = {
        "rearth.oritech.item.tools.armor.JetpackItem",
        "rearth.oritech.item.tools.armor.JetpackElytraItem",
        "rearth.oritech.item.tools.armor.JetpackExoArmorItem",
        "rearth.oritech.item.tools.armor.JetpackExoElytraItem"}, remap = false)
public abstract class OritechJetpackMixin {
    @WrapOperation(method = "inventoryTick", at = @At(value = "INVOKE", target =
            "tickJetpack(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;)V"))
    private void caminhos$limita(@org.spongepowered.asm.mixin.injection.Coerce Object item, ItemStack stack, Entity entity, Level level, Operation<Void> tick) {
        Vec3 before = entity.getDeltaMovement();
        tick.call(item, stack, entity, level);
        if (entity instanceof Player player && player.getDeltaMovement() != before) {
            player.setDeltaMovement(FlightSpeed.jetpack(player, before, player.getDeltaMovement()));
        }
    }
}
