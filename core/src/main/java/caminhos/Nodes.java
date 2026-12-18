package caminhos;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Oritech resource nodes for the metals Oritech has none of. They are plain bedrock-like blocks, like Oritech's own:
 * the Deep Drill takes any block of the tag oritech:resource_nodes that has an oritech:deep_drill recipe, and the
 * worldgen is Oritech's own resource_node feature, configured in data/caminhos/worldgen: groups of ores that belong
 * together (zinc and lead, lithium and titanium, thorium and uranium, cinnabar and mithril in the overworld; quartz, gold
 * and cobalt, and very rarely ancient debris, on the Nether's bedrock floor).
 */
public final class Nodes {
    private static final String ID = "caminhos";
    public static final String[] METAIS = {"zinc", "lead", "titanium", "lithium", "thorium", "mithril", "cobalt", "cinnabar", "quartz",
            "ancient_debris"};
    private static final DeferredRegister.Blocks BLOCOS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITENS = DeferredRegister.createItems(ID);
    public static final Map<String, DeferredItem<BlockItem>> ITEMS = new LinkedHashMap<>();
    /** Cobalt ore in blackstone, for the boulders over the Nether cobalt nodes: Modern Foundry's cobalt ore in all but looks. */
    public static final DeferredBlock<Block> BLACKSTONE_COBALT_ORE = BLOCOS.register("blackstone_cobalt_ore",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BLACKSTONE).strength(10f, 3f)));
    public static final DeferredItem<BlockItem> BLACKSTONE_COBALT_ORE_ITEM = ITENS.register("blackstone_cobalt_ore",
            () -> new BlockItem(BLACKSTONE_COBALT_ORE.get(), new Item.Properties()));

    static {
        for (String metal : METAIS) {
            DeferredBlock<Block> bloco = BLOCOS.register("resource_node_" + metal,
                    () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK)));
            ITEMS.put(metal, ITENS.register("resource_node_" + metal, () -> new BlockItem(bloco.get(), new Item.Properties())));
        }
    }

    public static void registrar(IEventBus bus) {
        BLOCOS.register(bus);
        ITENS.register(bus);
        bus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey().location().toString().equals("minecraft:natural_blocks")) {
                ITEMS.values().forEach(e::accept);
                e.accept(BLACKSTONE_COBALT_ORE_ITEM);
            }
        });
    }

    private Nodes() {}
}
