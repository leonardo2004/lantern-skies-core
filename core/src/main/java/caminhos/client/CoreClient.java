package caminhos.client;

import caminhos.client.menu.LanternTitleScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client entry point. NeoForge never loads this class on a dedicated server. */
@Mod(value = "caminhos", dist = Dist.CLIENT)
public final class CoreClient {
    public CoreClient(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, ScreenEvent.Opening.class, CoreClient::swapTitleScreen);
        QuestShortcuts.registrar(bus);
    }

    /** Only the plain vanilla title screen is replaced; screens that other mods substitute are left alone. */
    private static void swapTitleScreen(ScreenEvent.Opening event) {
        Screen next = event.getNewScreen();
        if (next != null && next.getClass() == TitleScreen.class && ClientConfig.customMenu()) {
            event.setNewScreen(new LanternTitleScreen());
        }
    }
}
