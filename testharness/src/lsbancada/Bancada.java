package lsbancada;

import modernmods.modernfoundry.library.modifiers.ModifierId;
import modernmods.modernfoundry.library.recipe.TinkerRecipeTypes;
import modernmods.modernfoundry.library.recipe.modifiers.adding.AbstractModifierRecipe;
import modernmods.modernfoundry.library.recipe.modifiers.adding.IncrementalModifierRecipe;
import modernmods.modernfoundry.library.tools.SlotType;
import modernmods.modernfoundry.library.tools.nbt.ToolStack;
import modernmods.modernfoundry.tables.block.entity.table.TinkerStationBlockEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Test only, never shipped: /lsbancada runs every split modifier through a real Tinkers anvil. */
@Mod("lsbancada")
public class Bancada {
    public Bancada() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(
                Commands.literal("lsbancada").executes(c -> { testar(c.getSource()); return 1; })));
    }

    static void say(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        System.out.println(t);
    }

    static void testar(CommandSourceStack s) {
        ServerLevel level = s.getLevel();
        var pos = new BlockPos(0, 200, 0);
        level.setChunkForced(0, 0, true);
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("modernfoundry:tinkers_anvil")).defaultBlockState());
        var be = (TinkerStationBlockEntity) level.getBlockEntity(pos);
        var player = FakePlayerFactory.getMinecraft(level);
        var manager = level.getServer().getRecipeManager();
        int ok = 0, falhas = 0, pulados = 0;
        for (var h : manager.getAllRecipesFor(TinkerRecipeTypes.TINKER_STATION.get())) {
            var id = h.id().toString();
            if (!id.endsWith("_more")) continue;
            var base = manager.byKey(ResourceLocation.parse(id.substring(0, id.length() - 5))).orElse(null);
            // the orb/mana/vis pairs keep the plain id for level 1, like the Tinkers ones
            if (base == null || !(base.value() instanceof AbstractModifierRecipe rb) || !(h.value() instanceof AbstractModifierRecipe rm)) {
                say(s, "BANCADA sem par " + id);
                pulados++;
                continue;
            }
            var ferramentas = rb.getToolWithoutModifier().stream().map(Bancada::comSlots).toList();
            if (ferramentas.isEmpty() || rb.getInputCount() == 0) {
                say(s, "BANCADA pulado " + id);
                pulados++;
                continue;
            }
            ModifierId mod = rb.getDisplayResult().getId();
            String r1 = "?", r2 = "-";
            ItemStack depois = ItemStack.EMPTY;
            ItemStack usada = ferramentas.get(0);
            for (var ferramenta : ferramentas) {
                depois = tentar(be, player, ferramenta.copyWithCount(1), rb);
                r1 = resultado(be, depois, mod);
                if (r1.startsWith("nivel")) {
                    usada = ferramenta;
                    break;
                }
            }
            String extra = "";
            if (!depois.isEmpty()) {
                // the whole point of the split: later levels need no free slot
                var atual = semSlots(depois.copyWithCount(1));
                var saida = tentar(be, player, atual, rm);
                r2 = resultado(be, saida, mod);
                int nivel = 2, max = rm.getLevel().max();
                while (!saida.isEmpty() && nivel < Math.min(max, 20)) {
                    saida = tentar(be, player, saida.copyWithCount(1), rm);
                    if (!saida.isEmpty()) nivel++;
                }
                if (r2.equals("nivel 2")) {
                    if (max <= 20 && nivel != max) extra += " | PAROU no " + nivel + " de " + max;
                    else if (max <= 20) extra += " | no teto: " + resultado(be, tentar(be, player, saida.copyWithCount(1), rm), mod);
                }
                if (rm instanceof IncrementalModifierRecipe) {
                    // one item: level 1 half filled must go on with the first recipe, level 2 half filled with the second
                    var meio = parcial(be, player, usada.copyWithCount(1), rb);
                    var cheio = meio.isEmpty() ? meio : tentar(be, player, meio.copyWithCount(1), rb);
                    var meio2 = parcial(be, player, depois.copyWithCount(1), rm);
                    var cheio2 = meio2.isEmpty() ? meio2 : tentar(be, player, meio2.copyWithCount(1), rm);
                    String p1 = resultado(be, cheio, mod), p2 = resultado(be, cheio2, mod);
                    if (!p1.equals("nivel 1") || !p2.equals("nivel 2")) extra += " | PARCIAL " + p1 + " / " + p2;
                }
            }
            String r0 = resultado(be, tentar(be, player, semSlots(usada.copyWithCount(1)), rb), mod);
            boolean certo = r1.equals("nivel 1") && r2.equals("nivel 2") && r0.contains("slot")
                    && !extra.contains("PAROU") && !extra.contains("PARCIAL");
            if (certo) ok++;
            else falhas++;
            say(s, "BANCADA " + (certo ? "ok " : "FALHA ") + id.substring(0, id.length() - 5)
                    + " | 0->1 " + r1 + " | 1->2 " + r2 + " | sem slot " + r0 + extra);
        }
        int outrasOk = 0, outrasFalhas = 0;
        for (var h : manager.getAllRecipesFor(TinkerRecipeTypes.TINKER_STATION.get())) {
            if (!(h.value() instanceof AbstractModifierRecipe r) || h.id().getPath().endsWith("_more")
                    || manager.byKey(h.id().withSuffix("_more")).isPresent() || r.getInputCount() == 0) continue;
            String erro = "sem ferramenta";
            for (var ferramenta : r.getToolWithoutModifier().stream().map(Bancada::comSlots).toList()) {
                var saida = tentar(be, player, ferramenta.copyWithCount(1), r);
                erro = saida.isEmpty() ? resultado(be, saida, r.getDisplayResult().getId()) : null;
                if (erro == null) break;
            }
            if (erro == null) outrasOk++;
            else {
                outrasFalhas++;
                say(s, "BANCADA outra " + h.id() + " | " + erro);
            }
        }
        say(s, "BANCADA OUTRAS ok " + outrasOk + " falhas " + outrasFalhas);
        for (int i = 0; i < be.getContainerSize(); i++) be.setItem(i, ItemStack.EMPTY);
        level.removeBlock(pos, false);
        say(s, "BANCADA TOTAL ok " + ok + " falhas " + falhas + " pulados " + pulados);
    }

    static ItemStack tentar(TinkerStationBlockEntity be, ServerPlayer player, ItemStack ferramenta, AbstractModifierRecipe receita) {
        for (int i = 0; i < be.getContainerSize(); i++) be.setItem(i, ItemStack.EMPTY);
        be.setItem(0, ferramenta);
        for (int i = 0; i < receita.getInputCount() && i + 1 < be.getContainerSize(); i++) {
            var itens = receita.getDisplayItems(i);
            if (itens.isEmpty()) continue;
            var pilha = itens.get(0).copy();
            if (receita instanceof IncrementalModifierRecipe) pilha.setCount(pilha.getMaxStackSize());
            be.setItem(i + 1, pilha);
        }
        return be.calcResult(player).copy();
    }

    /** the recipe viewer's demo tools have no free slots */
    static ItemStack comSlots(ItemStack original) {
        var pilha = original.copyWithCount(1);
        var tool = ToolStack.from(pilha);
        for (var tipo : SlotType.getAllSlotTypes()) tool.getPersistentData().addSlots(tipo, 5);
        return tool.updateStack(pilha);
    }

    static ItemStack semSlots(ItemStack pilha) {
        var tool = ToolStack.from(pilha);
        for (var tipo : SlotType.getAllSlotTypes()) {
            int livres = tool.getFreeSlots(tipo);
            if (livres > 0) tool.getPersistentData().addSlots(tipo, -livres);
        }
        return tool.updateStack(pilha);
    }

    /** a single item of an incremental recipe: leaves the level half filled */
    static ItemStack parcial(TinkerStationBlockEntity be, ServerPlayer player, ItemStack ferramenta, AbstractModifierRecipe receita) {
        tentar(be, player, ferramenta, receita);
        var um = be.getItem(1).copyWithCount(1);
        be.setItem(1, um);
        return be.calcResult(player).copy();
    }

    static String resultado(TinkerStationBlockEntity be, ItemStack saida, ModifierId mod) {
        if (saida.isEmpty()) return be.getCurrentError() == null ? "nada" : "erro: " + be.getCurrentError().getString()
                + (be.getLastRecipe() instanceof AbstractModifierRecipe a && !a.getDisplayResult().getId().equals(mod) ? " [" + a.getId() + "]" : "");
        var usada = be.getLastRecipe() instanceof AbstractModifierRecipe a ? a : null;
        if (usada != null && !usada.getDisplayResult().getId().equals(mod)) return "OUTRA " + usada.getId();
        return "nivel " + ToolStack.from(saida).getUpgrades().getLevel(mod);
    }
}
