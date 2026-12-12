package caminhos;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import modernmods.modernfoundry.library.modifiers.ModifierEntry;
import modernmods.modernfoundry.library.modifiers.ModifierId;
import modernmods.modernfoundry.library.tools.SlotType;
import modernmods.modernfoundry.library.tools.item.IModifiable;
import modernmods.modernfoundry.library.tools.nbt.ToolDataNBT;
import modernmods.modernfoundry.library.tools.nbt.ToolStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Since 2.5.0 upgrade and defense modifiers take their slot at level 1 only. Tools modified before that paid one slot
 * per level: the slots of every level past the first come back, once. Old tools are caught in the player's inventory,
 * in any container the player opens, and at the table when they are modified. Tools made after 2.5.0 are marked when
 * they leave the table, so a quick second modification can never be refunded.
 * The modifiers that used to cost per level are listed by dados.py in caminhos_reembolso_slots.json.
 */
final class Slots {
    private static final ResourceLocation FEITO = ResourceLocation.fromNamespaceAndPath("caminhos", "slots_por_modifier");
    private static final Map<ModifierId, SlotType> REEMBOLSO = new HashMap<>();

    private Slots() {}

    static void registrar() {
        try (var in = Slots.class.getResourceAsStream("/caminhos_reembolso_slots.json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            json.entrySet().forEach(e -> REEMBOLSO.put(new ModifierId(ResourceLocation.parse(e.getKey())),
                    SlotType.getOrCreate(e.getValue().getAsString())));
        } catch (Exception e) {
            throw new IllegalStateException("caminhos_reembolso_slots.json", e);
        }
    }

    static void tick(PlayerTickEvent.Post event) {
        // spread over the 40 ticks by entity id, so a full server doesn't scan every inventory on the same tick
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % 40 != 0) {
            return;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            migrar(inv.getItem(i));
        }
    }

    static void aberto(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer) {
            for (Slot slot : event.getContainer().slots) {
                migrar(slot.getItem());
            }
        }
    }

    /**
     * Fired by the Tinker Station, the Modifier Worktable and crafting while the input is still in place. An unmarked
     * input of the same item is an old tool: the result gets the refund of the levels the input had (the levels added
     * now were already paid by the new rules). No such input: a brand new tool, only marked.
     */
    static void fabricado(PlayerEvent.ItemCraftedEvent event) {
        ItemStack resultado = event.getCrafting();
        if (!(event.getEntity() instanceof ServerPlayer) || resultado.isEmpty() || !(resultado.getItem() instanceof IModifiable)) {
            return;
        }
        ToolDataNBT dados = ToolStack.from(resultado).getPersistentData();
        if (dados.getBoolean(FEITO)) {
            return;
        }
        Container entradas = event.getInventory();
        for (int i = 0; i < entradas.getContainerSize(); i++) {
            ItemStack entrada = entradas.getItem(i);
            if (entrada != resultado && entrada.is(resultado.getItem())) {
                ToolStack antiga = ToolStack.from(entrada);
                if (!antiga.getPersistentData().getBoolean(FEITO)) {
                    reembolsar(antiga, dados);
                }
                break;
            }
        }
        dados.putBoolean(FEITO, true);
    }

    /** Refunds once; tools made after 2.5.0 are only marked. */
    static void migrar(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IModifiable) || marcado(stack)) {
            return;
        }
        ToolStack tool = ToolStack.from(stack);
        ToolDataNBT dados = tool.getPersistentData();
        if (dados.getBoolean(FEITO)) {
            return;
        }
        reembolsar(tool, dados);
        dados.putBoolean(FEITO, true);
    }

    private static final String CHAVE_FEITO = FEITO.toString();

    /**
     * Already migrated? Reads the mark straight from the stack's custom data: ToolStack.from copies the whole tool tag,
     * which every tool in every inventory would pay every two seconds for nothing once it's done.
     */
    @SuppressWarnings("deprecation")
    private static boolean marcado(ItemStack stack) {
        net.minecraft.world.item.component.CustomData dados = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return dados != null && dados.getUnsafe().getCompound("tic_persistent").getBoolean(CHAVE_FEITO);
    }

    /** adds to {@code dados} the slots that the levels past the first of {@code niveis} paid under the old rules */
    private static void reembolsar(ToolStack niveis, ToolDataNBT dados) {
        for (ModifierEntry entrada : niveis.getUpgrades()) {
            SlotType tipo = REEMBOLSO.get(entrada.getId());
            if (tipo != null && entrada.getLevel() > 1) {
                dados.addSlots(tipo, entrada.getLevel() - 1);
            }
        }
    }
}
