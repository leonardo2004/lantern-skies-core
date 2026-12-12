package caminhos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import modernmods.modernfoundry.library.modifiers.ModifierId;
import modernmods.modernfoundry.library.tools.item.IModifiable;
import modernmods.modernfoundry.library.tools.nbt.ToolStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * Mending as a Tinkers modifier. Vanilla only looks for Mending in the item's stored enchantments when an experience orb
 * is picked up (EnchantmentHelper.getRandomItemWith reads the ENCHANTMENTS component), so the enchantment a modifier
 * adds is never seen there. Here the orb's experience repairs a damaged piece with the modifier before it reaches the
 * player, at vanilla's rate: 2 durability per point.
 */
final class Repair {
    private static final ModifierId MENDING = new ModifierId(ResourceLocation.fromNamespaceAndPath("caminhos", "mending"));
    /** players picking up an orb this tick: only orb experience mends, like vanilla */
    private static final Map<UUID, Integer> COLETANDO = new ConcurrentHashMap<>();

    private Repair() {}

    static void coletar(PlayerXpEvent.PickupXp event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            COLETANDO.put(player.getUUID(), player.tickCount);
        }
    }

    static void ganhar(PlayerXpEvent.XpChange event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) {
            return;
        }
        Integer tick = COLETANDO.remove(player.getUUID());
        if (tick == null || tick != player.tickCount) {
            return;
        }
        List<ItemStack> candidatos = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof IModifiable && stack.isDamaged()
                    && ToolStack.from(stack).getModifierLevel(MENDING) > 0) {
                candidatos.add(stack);
            }
        }
        if (candidatos.isEmpty()) {
            return;
        }
        ItemStack stack = candidatos.get(player.getRandom().nextInt(candidatos.size()));
        int reparo = Math.min(event.getAmount() * 2, stack.getDamageValue());
        stack.setDamageValue(stack.getDamageValue() - reparo);
        event.setAmount(event.getAmount() - (reparo + 1) / 2);
    }
}
