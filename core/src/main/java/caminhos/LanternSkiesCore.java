package caminhos;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod("caminhos")
public final class LanternSkiesCore {
    public LanternSkiesCore(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        Metals.registrar(bus);
        Heater.registrar(bus);
        // "Lantern Skies: Create Style": AE2 (Create Energistics, MIT), Tinkers and Oritech in Create's look; always on
        bus.addListener(net.neoforged.neoforge.event.AddPackFindersEvent.class, e -> e.addPackFinders(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("caminhos", "resourcepacks/create_style"),
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                net.minecraft.network.chat.Component.literal("Lantern Skies: Create Style"),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN, true,
                net.minecraft.server.packs.repository.Pack.Position.TOP));
        // Optional separate pack with the recoloured Applied Energistics 2 art (CC BY-NC-SA, so it is not bundled here):
        // if resourcepacks/lantern-skies-ae2-style.zip exists, it is always on. Nothing happens when it is absent.
        bus.addListener(net.neoforged.neoforge.event.AddPackFindersEvent.class, e -> {
            if (e.getPackType() != net.minecraft.server.packs.PackType.CLIENT_RESOURCES) {
                return;
            }
            java.nio.file.Path zip = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("resourcepacks/lantern-skies-ae2-style.zip");
            if (!java.nio.file.Files.isRegularFile(zip)) {
                return;
            }
            e.addRepositorySource(adder -> {
                var info = new net.minecraft.server.packs.PackLocationInfo("caminhos_ae2_style",
                        net.minecraft.network.chat.Component.literal("Lantern Skies: AE2 Create Style"),
                        net.minecraft.server.packs.repository.PackSource.BUILT_IN, java.util.Optional.empty());
                var pack = net.minecraft.server.packs.repository.Pack.readMetaAndCreate(info,
                        new net.minecraft.server.packs.FilePackResources.FileResourcesSupplier(zip),
                        net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                        new net.minecraft.server.packs.PackSelectionConfig(true, net.minecraft.server.packs.repository.Pack.Position.TOP, false));
                if (pack != null) {
                    adder.accept(pack);
                }
            });
        });
        bus.addListener(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey().location().toString().equals("minecraft:functional_blocks")) {
                e.accept(Heater.ITEM.get());
                e.accept(Heater.ITEM_QUEIMADO.get());
                e.accept(Heater.BOBINA.get());
                e.accept(Heater.BOBINA_ARDENTE.get());
            }
        });
        if (ModList.get().isLoaded("thaumaturge")) {
            NexusVis.registrar();
        }
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, Rings::tick);
        Slots.registrar();
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, Slots::tick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open.class, Slots::aberto);
        // HIGHEST: before anything else reads the crafted tool
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false,
                net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent.class, Slots::fabricado);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp.class, Repair::coletar);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.XpChange.class, Repair::ganhar);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent.class,
                e -> Rings.esquecer(e.getEntity().getUUID()));
    }
}
