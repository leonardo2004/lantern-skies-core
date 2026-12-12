package caminhos;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod("caminhos")
public final class Caminhos {
    public Caminhos(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        Metais.registrar(bus);
        Aquecedor.registrar(bus);
        // "Lantern Skies: Create Style": AE2 (Create Energistics, MIT), Tinkers and Oritech in Create's look; always on
        bus.addListener(net.neoforged.neoforge.event.AddPackFindersEvent.class, e -> e.addPackFinders(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("caminhos", "resourcepacks/create_style"),
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                net.minecraft.network.chat.Component.literal("Lantern Skies: Create Style"),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                net.minecraft.server.packs.repository.Pack.Position.TOP));
        bus.addListener(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey().location().toString().equals("minecraft:functional_blocks")) {
                e.accept(Aquecedor.ITEM.get());
                e.accept(Aquecedor.ITEM_QUEIMADO.get());
                e.accept(Aquecedor.BOBINA.get());
                e.accept(Aquecedor.BOBINA_ARDENTE.get());
            }
        });
        if (ModList.get().isLoaded("thaumaturge")) {
            NexusVis.registrar();
        }
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, Aneis::tick);
        Slots.registrar();
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, Slots::tick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open.class, Slots::aberto);
        // HIGHEST: before anything else reads the crafted tool
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false,
                net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent.class, Slots::fabricado);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp.class, Reparo::coletar);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.XpChange.class, Reparo::ganhar);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent.class,
                e -> Aneis.esquecer(e.getEntity().getUUID()));
    }
}
