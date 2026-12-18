package caminhos.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Method;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Two ways into the FTB Quests book: a key (the apostrophe by default, one of the few keys the pack leaves free; FTB
 * Quests' own key is unbound) and a book button on the right edge of the survival inventory. FTB Quests is called by
 * reflection, so the Core does not need it to build or run.
 */
public final class QuestShortcuts {
    private static final KeyMapping TECLA = new KeyMapping("key.caminhos.quests", InputConstants.Type.KEYSYM,
            39 /* GLFW_KEY_APOSTROPHE */, "key.categories.misc");
    private static Method abrir;

    public static void registrar(IEventBus bus) {
        if (!ModList.get().isLoaded("ftbquests")) {
            return;
        }
        bus.addListener(RegisterKeyMappingsEvent.class, e -> e.register(TECLA));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> {
            while (TECLA.consumeClick()) {
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().screen == null) {
                    abrirLivro();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, QuestShortcuts::botao);
    }

    private static void botao(ScreenEvent.Init.Post e) {
        if (e.getScreen() instanceof InventoryScreen tela) {
            e.addListener(new BotaoLivro(tela));
        }
    }

    static void abrirLivro() {
        try {
            if (abrir == null) {
                abrir = Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile").getMethod("openGui");
            }
            abrir.invoke(null);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // FTB Quests changed: the key and the button just do nothing
        }
    }

    /** Follows the inventory's left edge, which moves when the recipe book opens. */
    private static final class BotaoLivro extends Button {
        private final AbstractContainerScreen<?> tela;
        private final ItemStack icone;

        BotaoLivro(AbstractContainerScreen<?> tela) {
            super(tela.getGuiLeft() + tela.getXSize() + 2, tela.getGuiTop() + 4, 20, 20, Component.empty(),
                    b -> abrirLivro(), DEFAULT_NARRATION);
            this.tela = tela;
            var livro = BuiltInRegistries.ITEM.get(ResourceLocation.parse("ftbquests:book"));
            this.icone = new ItemStack(livro == Items.AIR ? Items.BOOK : livro);
            setTooltip(Tooltip.create(Component.translatable("key.caminhos.quests")));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            setX(tela.getGuiLeft() + tela.getXSize() + 2);
            setY(tela.getGuiTop() + 4);
            super.renderWidget(g, mouseX, mouseY, partial);
            g.renderItem(icone, getX() + 2, getY() + 2);
        }
    }

    private QuestShortcuts() {}
}
