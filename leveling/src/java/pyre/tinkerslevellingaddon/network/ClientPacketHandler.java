package pyre.tinkerslevellingaddon.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import pyre.tinkerslevellingaddon.config.Config;
import pyre.tinkerslevellingaddon.util.ModUtil;

public class ClientPacketHandler {
    public static void handleLevelUpMessage(int level, Component toolName) {
        if (Config.enableLevelUpMessage.get()) {
            // a line of its own for the levels that have one, the generic line for the rest
            String own = ModUtil.getTranslationKey("message", "level_up." + level);
            Component message = Language.getInstance().has(own)
                    ? Component.translatable(own, toolName)
                    : ModUtil.makeTranslation("message", "level_up.generic", toolName, level);
            Minecraft.getInstance().gui.getChat().addMessage(message);
        }
        Config.LevelUpSound sound = Config.levelUpSound.get();
        if (sound != Config.LevelUpSound.NONE) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.getSoundEvent(), 1.0F));
        }
    }
}
