package caminhos.client.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * "Ore Processing" in EMI, after GregTech's page of the same name: one tree per metal, from the raw ore down every way
 * the pack turns it into ingots, with each step's yield. The tree runs down a spine of item forms (raw ore, cluster,
 * crushed ore, clump, gem, dust); steps that skip forms run down lanes on either side, and every form's own way to
 * ingots sits on the right. Forms come from tags, so a step only shows when the metal has both of its forms. Every slot
 * is a normal EMI slot: click it for that item's or that machine's real recipes.
 */
@EmiEntrypoint
public final class OreProcessing implements EmiPlugin {
    static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(ResourceLocation.parse("caminhos:ore_processing"),
            EmiStack.of(net.minecraft.world.item.Items.IRON_ORE)) {  // an ore block, as on GregTech's page
        @Override
        public Component getName() {
            return Component.translatable("emi.category.caminhos.ore_processing");
        }
    };
    static final String[] METAIS = {"iron", "copper", "gold", "zinc", "lead", "tin", "silver", "nickel", "platinum", "osmium",
            "aluminum", "uranium", "cobalt", "titanium", "lithium", "thorium", "mithril"};
    static final String[] MAQUINAS = {"minecraft:furnace", "oritech:pulverizer_block", "oritech:fragment_forge_block",
            "oritech:refinery_block", "oritech:centrifuge_block", "oritech:atomic_forge_block", "create:crushing_wheel",
            "create:mechanical_mixer", "thaumaturge:crucible"};

    @Override
    public void register(EmiRegistry registro) {
        registro.addCategory(CATEGORY);
        // keep EMI's item list clear of the Core's quest book button beside the inventory
        registro.addExclusionArea(net.minecraft.client.gui.screens.inventory.InventoryScreen.class, (tela, saida) ->
                saida.accept(new dev.emi.emi.api.widget.Bounds(tela.getGuiLeft() + tela.getXSize() + 2, tela.getGuiTop() + 4, 20, 20)));
        for (String m : MAQUINAS) {
            Item item = item(m);
            if (item != Items.AIR) {
                registro.addWorkstation(CATEGORY, EmiStack.of(item));
            }
        }
        for (String metal : METAIS) {
            if (cheia(tag("c:raw_materials/" + metal)) && cheia(tag("c:ingots/" + metal))) {
                boolean misturador = registro.getRecipeManager().byKey(ResourceLocation.parse("caminhos:oritech_mixing/" + metal + "_gem")).isPresent();
                registro.addRecipe(new Arvore(metal, misturador));
            }
        }
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }

    static boolean cheia(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).map(s -> s.size() > 0).orElse(false);
    }

    /**
     * One metal's tree, lying on its side: the forms run left to right along the spine (ore, raw ore, cluster, crushed
     * ore, clump, gem, dust), steps that skip forms run along lanes above it, and each form's own way to ingots hangs
     * below it. Coordinates are pixels from the recipe's top left; slots are 18 wide, machine icons 16.
     */
    static final class Arvore implements EmiRecipe {
        private static final int COR = 0xFF3C3C3C;
        private static final int S = 90;                                   // top of the spine's forms
        private static final int MINERIO = 0, BRUTO = 30, CLUSTER = 74, TRITURADO = 118, AGLOMERADO = 162, GEMA = 206, POEIRA = 250;
        private static final int LARGURA = POEIRA + 18, ALTURA = S + 58;
        private final String metal;
        private final boolean misturador;
        private final TagKey<Item> minerio, bruto, cluster, triturado, aglomerado, gema, poeira, lingote;
        private final boolean temMinerio, temCluster, temTriturado, temAglomerado, temGema, temPoeira;

        Arvore(String metal, boolean misturador) {
            this.metal = metal;
            this.misturador = misturador;
            minerio = tag("c:ores/" + metal);
            bruto = tag("c:raw_materials/" + metal);
            cluster = tag("thaumaturge:clusters/" + metal);
            triturado = tag("create:crushed_raw_materials/" + metal);
            aglomerado = tag("oritech:clumps/" + metal);
            gema = tag("oritech:gems/" + metal);
            poeira = tag("c:dusts/" + metal);
            lingote = tag("c:ingots/" + metal);
            temMinerio = cheia(minerio);
            temCluster = cheia(cluster);
            temTriturado = cheia(triturado);
            temAglomerado = cheia(aglomerado);
            temGema = temAglomerado && cheia(gema);
            temPoeira = cheia(poeira);
        }

        @Override public EmiRecipeCategory getCategory() { return CATEGORY; }
        @Override public ResourceLocation getId() { return ResourceLocation.parse("caminhos:/ore_processing/" + metal); }
        @Override public int getDisplayWidth() { return LARGURA; }
        @Override public int getDisplayHeight() { return ALTURA; }
        @Override public boolean supportsRecipeTree() { return false; }

        @Override
        public List<EmiIngredient> getInputs() {
            List<EmiIngredient> l = new ArrayList<>(List.of(EmiIngredient.of(bruto)));
            if (temMinerio) l.add(EmiIngredient.of(minerio));
            return l;
        }

        @Override
        public List<EmiStack> getOutputs() {
            List<EmiStack> l = new ArrayList<>();
            for (var t : List.of(lingote, cluster, triturado, aglomerado, gema, poeira)) {
                if (cheia(t)) l.addAll(EmiIngredient.of(t).getEmiStacks());
            }
            return l;
        }

        private List<int[]> linhas = new ArrayList<>();      // x1, y1, x2, y2 (axis-aligned), drawn under every slot
        private final List<Object[]> rotulos = new ArrayList<>();

        private void linha(int x1, int y1, int x2, int y2) {
            linhas.add(new int[]{Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2) + 1, Math.max(y1, y2) + 1});
        }

        private void maquina(WidgetHolder w, String id, int x, int y, String rotulo, String dica) {
            w.addSlot(EmiStack.of(item(id)), x - 1, y - 1).drawBack(false)
                    .appendTooltip(Component.translatable("emi.caminhos.ore." + dica).withStyle(net.minecraft.ChatFormatting.GRAY));
            rotulos.add(new Object[]{x + 17, y + 11, rotulo});
        }

        /** Along the spine, from one form to the next, the machine on the line. */
        private void degrau(WidgetHolder w, int de, int para, String maq, String rotulo, String dica) {
            linha(de + 18, S + 9, para, S + 9);
            maquina(w, maq, (de + 18 + para) / 2 - 8, S + 1, rotulo, dica);
        }

        /** Lane number "fileira" above the spine (1 is the lowest): up from a form, across, down into a later form. */
        private void faixa(int de, int saida, int para, int entrada, int fileira) {
            int y = S - 10 - 17 * (fileira - 1);
            linha(de + saida, S - 1, de + saida, y);
            linha(de + saida, y, para + entrada, y);
            linha(para + entrada, y, para + entrada, S - 1);
        }

        private static int fileiraY(int fileira) {
            return S - 10 - 17 * (fileira - 1) - 8;
        }

        /** A form's own way to ingots, hanging below it. */
        private void saida(WidgetHolder w, int x, String maq, String rotulo, String dica) {
            linha(x + 9, S + 18, x + 9, S + 40);
            maquina(w, maq, x + 1, S + 21, rotulo, dica);
            w.addSlot(EmiIngredient.of(lingote), x, S + 40).recipeContext(this);
        }

        @Override
        public void addWidgets(WidgetHolder w) {
            List<int[]> minhas = new ArrayList<>();
            linhas = minhas;
            rotulos.clear();
            // widgets draw in the order they are added: the lines first, read when drawn, so filled in below
            w.addDrawable(0, 0, LARGURA, ALTURA, (GuiGraphics g, int mx, int my, float d) -> {
                for (int[] l : minhas) g.fill(l[0], l[1], l[2], l[3], COR);
            });
            if (temMinerio) linha(MINERIO + 18, S + 9, BRUTO, S + 9);
            saida(w, BRUTO, "minecraft:furnace", "1", "furnace");
            if (temCluster) saida(w, CLUSTER, "minecraft:furnace", "2", "cluster_furnace");
            if (temTriturado) saida(w, TRITURADO, "minecraft:furnace", "1", "crushed_furnace");
            if (temAglomerado) saida(w, AGLOMERADO, "minecraft:furnace", "1", "clump_furnace");
            if (temGema && misturador) saida(w, GEMA, "create:mechanical_mixer", "1.5", "gem_mixer");
            if (temPoeira) saida(w, POEIRA, "minecraft:furnace", "1", "dust_furnace");
            if (temCluster) degrau(w, BRUTO, CLUSTER, "thaumaturge:crucible", "1", "crucible");
            if (temCluster && temTriturado) degrau(w, CLUSTER, TRITURADO, "create:crushing_wheel", "2.5", "cluster_crushing");
            if (temTriturado && temAglomerado) degrau(w, TRITURADO, AGLOMERADO, "oritech:fragment_forge_block", "1.67", "crushed_grinder");
            if (temGema) degrau(w, AGLOMERADO, GEMA, "oritech:centrifuge_block", "1-3", "centrifuge");
            if (temGema && temPoeira) degrau(w, GEMA, POEIRA, "oritech:atomic_forge_block", "2", "atomic_forge");
            if (temCluster && temAglomerado) {
                faixa(CLUSTER, 9, AGLOMERADO, 4, 1);
                maquina(w, "oritech:fragment_forge_block", 96, fileiraY(1), "2.67", "cluster_grinder");
            }
            if (temTriturado && temGema) {
                faixa(TRITURADO, 14, GEMA, 9, 2);
                maquina(w, "oritech:centrifuge_block", 140, fileiraY(2), "1-3", "crushed_centrifuge");
            }
            if (temTriturado) {
                faixa(BRUTO, 14, TRITURADO, 4, 3);
                maquina(w, "create:crushing_wheel", 60, fileiraY(3), "1", "crushing");
            }
            if (temAglomerado) {
                faixa(BRUTO, 9, AGLOMERADO, 9, 4);
                maquina(w, "oritech:fragment_forge_block", 70, fileiraY(4), "1.33", "grinder");
                maquina(w, "oritech:refinery_block", 110, fileiraY(4), "2", "refinery");
            }
            if (temPoeira) {
                faixa(BRUTO, 4, POEIRA, 9, 5);
                maquina(w, "oritech:pulverizer_block", 150, fileiraY(5), "1.33", "pulverizer");
            }
            if (temMinerio) w.addSlot(EmiIngredient.of(minerio), MINERIO, S);
            w.addSlot(EmiIngredient.of(bruto), BRUTO, S);
            if (temCluster) w.addSlot(EmiIngredient.of(cluster), CLUSTER, S);
            if (temTriturado) w.addSlot(EmiIngredient.of(triturado), TRITURADO, S);
            if (temAglomerado) w.addSlot(EmiIngredient.of(aglomerado), AGLOMERADO, S);
            if (temGema) w.addSlot(EmiIngredient.of(gema), GEMA, S);
            if (temPoeira) w.addSlot(EmiIngredient.of(poeira), POEIRA, S);
            List<Object[]> textos = List.copyOf(rotulos);
            w.addDrawable(0, 0, LARGURA, ALTURA, (GuiGraphics g, int mx, int my, float d) -> {
                var fonte = Minecraft.getInstance().font;
                for (Object[] r : textos) {
                    String s = (String) r[2];
                    g.pose().pushPose();
                    g.pose().translate((int) r[0], (int) r[1], 300);
                    g.pose().scale(0.6f, 0.6f, 1);
                    g.drawString(fonte, s, -fonte.width(s), 0, 0xFFFFFF55, true);
                    g.pose().popPose();
                }
            });
        }
    }
}
