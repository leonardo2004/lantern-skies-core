package caminhos;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Parts that tie the mods of the pack together. The Skybound Core joins Create's precision mechanism and Oritech's flux
 * gate; Create: Lantern Skies asks for it in everything that leaves the planet. Its recipe is in data.py.
 */
public final class Parts {
    private static final DeferredRegister.Items ITENS = DeferredRegister.createItems("caminhos");
    public static final DeferredItem<Item> SKYBOUND_CORE = ITENS.registerItem("skybound_core", Item::new, new Item.Properties().rarity(Rarity.RARE));
    /** What lies on the belt between two steps of the assembly. */
    public static final DeferredItem<Item> INCOMPLETE_SKYBOUND_CORE =
            ITENS.registerItem("incomplete_skybound_core", Item::new, new Item.Properties().stacksTo(1));

    private Parts() {
    }

    public static void registrar(IEventBus bus) {
        ITENS.register(bus);
        bus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey().location().toString().equals("minecraft:ingredients")) {
                e.accept(SKYBOUND_CORE);
            }
        });
    }
}
