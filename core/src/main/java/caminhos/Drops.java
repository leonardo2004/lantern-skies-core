package caminhos;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Mobs never drop a whole ore, raw ore, ingot or gem: each one becomes 1-3 nuggets of the same material (the c: tags say
 * which material an item is, and c:nuggets/&lt;material&gt; which nugget to give). Spawner farms (Apot Spawner kills
 * virtually, as a player) stay a side source of metals, not the main one. Diamond and emerald get nuggets of their own.
 * The modifier is data/caminhos/loot_modifiers/mob_nuggets.json, so a datapack can change min/max or turn it off.
 */
public final class Drops {
    private static final String ID = "caminhos";
    private static final DeferredRegister.Items ITENS = DeferredRegister.createItems(ID);
    public static final DeferredItem<Item> DIAMOND_NUGGET = ITENS.registerSimpleItem("diamond_nugget");
    public static final DeferredItem<Item> EMERALD_NUGGET = ITENS.registerSimpleItem("emerald_nugget");
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> MODIFICADORES =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);

    static {
        MODIFICADORES.register("mob_nuggets", () -> MobNuggets.CODEC);
    }

    /** Material forms that turn into nuggets, in the order they are looked up. */
    private static final String[] FORMAS = {"raw_materials/", "ores/", "ingots/", "gems/"};
    private static final TagKey<Item> PEPITAS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets"));
    private static final Map<Item, Optional<Item>> CACHE = new ConcurrentHashMap<>();

    public static void registrar(IEventBus bus) {
        ITENS.register(bus);
        MODIFICADORES.register(bus);
        bus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey().location().toString().equals("minecraft:ingredients")) {
                e.accept(DIAMOND_NUGGET);
                e.accept(EMERALD_NUGGET);
            }
        });
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, e -> CACHE.clear());
    }

    /** The nugget a mob drops instead of this item, or empty to keep the item. */
    static Optional<Item> pepita(Item item) {
        return CACHE.computeIfAbsent(item, Drops::procurar);
    }

    private static Optional<Item> procurar(Item item) {
        Holder.Reference<Item> holder = item.builtInRegistryHolder();
        if (holder.is(PEPITAS)) {
            return Optional.empty();
        }
        String dono = holder.key().location().getNamespace();
        var tags = holder.tags().toList();
        for (String forma : FORMAS) {
            for (TagKey<Item> tag : tags) {
                ResourceLocation local = tag.location();
                if (!local.getNamespace().equals("c") || !local.getPath().startsWith(forma)) {
                    continue;
                }
                String material = local.getPath().substring(forma.length());
                if (material.isEmpty() || material.contains("/")) {
                    continue;
                }
                Optional<HolderSet.Named<Item>> pepitas = BuiltInRegistries.ITEM.getTag(
                        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets/" + material)));
                if (pepitas.isEmpty() || pepitas.get().size() == 0) {
                    continue;
                }
                return Optional.of(escolher(pepitas.get(), dono));
            }
        }
        return Optional.empty();
    }

    /** The nugget of the mod that made the drop (already the unified one), then vanilla's, then the first by id. */
    private static Item escolher(HolderSet.Named<Item> pepitas, String dono) {
        Item melhor = null;
        int nota = -1;
        String melhorId = null;
        for (Holder<Item> h : pepitas) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(h.value());
            int n = id.getNamespace().equals(dono) ? 2 : id.getNamespace().equals("minecraft") ? 1 : 0;
            if (n > nota || (n == nota && id.toString().compareTo(melhorId) < 0)) {
                melhor = h.value();
                nota = n;
                melhorId = id.toString();
            }
        }
        return melhor;
    }

    public static final class MobNuggets extends LootModifier {
        public static final MapCodec<MobNuggets> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i)
                .and(Codec.INT.fieldOf("min").forGetter(m -> m.min))
                .and(Codec.INT.fieldOf("max").forGetter(m -> m.max))
                .apply(i, MobNuggets::new));
        private final int min;
        private final int max;

        public MobNuggets(LootItemCondition[] condicoes, int min, int max) {
            super(condicoes);
            this.min = Math.max(0, min);
            this.max = Math.max(this.min, max);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext contexto) {
            if (!contexto.getQueriedLootTableId().getPath().startsWith("entities/")) {
                return loot;
            }
            ObjectArrayList<ItemStack> saida = new ObjectArrayList<>(loot.size());
            for (ItemStack pilha : loot) {
                Optional<Item> pepita = pilha.isEmpty() ? Optional.empty() : pepita(pilha.getItem());
                if (pepita.isEmpty()) {
                    saida.add(pilha);
                    continue;
                }
                int total = 0;
                for (int k = 0; k < pilha.getCount(); k++) {
                    total += min + contexto.getRandom().nextInt(max - min + 1);
                }
                int limite = pepita.get().getDefaultMaxStackSize();
                while (total > 0) {
                    int n = Math.min(total, limite);
                    saida.add(new ItemStack(pepita.get(), n));
                    total -= n;
                }
            }
            return saida;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }

    private Drops() {}
}
