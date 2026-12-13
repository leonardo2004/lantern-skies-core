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
        // Optional "Lantern Skies: Create Style" resource packs (AE2, Tinkers, Oritech), kept out of this MIT jar because their art has
        // other licences. Each one found as resourcepacks/lantern-skies-<name>-style.zip is always on; absent ones do nothing.
        bus.addListener(net.neoforged.neoforge.event.AddPackFindersEvent.class, e -> {
            if (e.getPackType() != net.minecraft.server.packs.PackType.CLIENT_RESOURCES) {
                return;
            }
            for (String nome : new String[] {"ae2", "tinkers", "oritech"}) {
                // the file keeps the name it was uploaded with, so it may carry a version: lantern-skies-<name>-style-1.0.0.zip
                java.nio.file.Path zip = null;
                try (var lista = java.nio.file.Files.list(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("resourcepacks"))) {
                    zip = lista.filter(f -> {
                        String n = f.getFileName().toString();
                        return n.startsWith("lantern-skies-" + nome + "-style") && n.endsWith(".zip") && java.nio.file.Files.isRegularFile(f);
                    }).max(java.util.Comparator.comparing(f -> f.getFileName().toString())).orElse(null);
                } catch (java.io.IOException ignored) {
                    // no resourcepacks folder: nothing to load
                }
                if (zip == null) {
                    continue;
                }
                final java.nio.file.Path arquivo = zip;
                e.addRepositorySource(adder -> {
                    var info = new net.minecraft.server.packs.PackLocationInfo("caminhos_" + nome + "_style",
                            net.minecraft.network.chat.Component.literal("Lantern Skies: " + nome.toUpperCase().charAt(0) + nome.substring(1) + " Create Style"),
                            net.minecraft.server.packs.repository.PackSource.BUILT_IN, java.util.Optional.empty());
                    var pack = net.minecraft.server.packs.repository.Pack.readMetaAndCreate(info,
                            new net.minecraft.server.packs.FilePackResources.FileResourcesSupplier(arquivo),
                            net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                            new net.minecraft.server.packs.PackSelectionConfig(true, net.minecraft.server.packs.repository.Pack.Position.TOP, false));
                    if (pack != null) {
                        adder.accept(pack);
                    }
                });
            }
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
