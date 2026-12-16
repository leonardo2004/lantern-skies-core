package caminhos;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The optional "Lantern Skies: Create Style" resource packs (AE2, Tinkers, Oritech) are ordinary files in resourcepacks/, so the
 * game lists them like any other pack and the player can switch them off. This class only switches each one ON the first time
 * it is found; after that the player's choice is respected. Client only.
 */
final class StylePacks {
    private static final String[] NAMES = {"ae2", "tinkers", "oritech"};

    private StylePacks() {
    }

    private static boolean done;

    static void register(IEventBus bus) {
        // the game reads the pack selection before mods load, so the switch is made live, once, when loading has finished
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> {
            Minecraft mc = Minecraft.getInstance();
            if (!done && mc.getOverlay() == null && mc.screen != null) {
                done = true;
                switchOnOnce(mc);
            }
        });
    }

    private static void switchOnOnce(Minecraft mc) {
        Path marker = FMLPaths.CONFIGDIR.get().resolve("lantern-skies-style-packs.txt");
        Map<String, String> handled = new LinkedHashMap<>();
        try {
            if (Files.isRegularFile(marker)) {
                for (String line : Files.readAllLines(marker, StandardCharsets.UTF_8)) {
                    int eq = line.indexOf('=');
                    if (eq > 0) {
                        handled.put(line.substring(0, eq), line.substring(eq + 1));
                    }
                }
            }
        } catch (IOException ignored) {
            // unreadable marker: treated as first run
        }
        var repository = mc.getResourcePackRepository();
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        boolean changed = false;
        for (String name : NAMES) {
            String file = find(mc.getResourcePackDirectory(), name);
            if (file == null) {
                continue;
            }
            String id = "file/" + file;
            if (!repository.isAvailable(id)) {
                continue;
            }
            String before = handled.get(name);
            if (before == null) {
                // first time this pack is seen: switch it on
                if (!selected.contains(id)) {
                    selected.add(id);
                }
            } else if (!before.equals(file) && selected.remove("file/" + before)) {
                // a new version of a pack the player had on: keep it on
                selected.add(id);
            }
            if (!file.equals(before)) {
                handled.put(name, file);
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        repository.setSelected(selected);
        mc.options.updateResourcePacks(repository); // saves options.txt and reloads the packs
        try {
            List<String> lines = new ArrayList<>();
            handled.forEach((k, v) -> lines.add(k + "=" + v));
            Files.write(marker, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // cannot remember: the packs would be switched on again next time, which is harmless
        }
    }

    /** the newest file named lantern-skies-NAME-style*.zip, or null */
    private static String find(Path folder, String name) {
        try (var list = Files.list(folder)) {
            return list.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
                    .filter(n -> n.startsWith("lantern-skies-" + name + "-style") && n.endsWith(".zip"))
                    .max(String::compareTo).orElse(null);
        } catch (IOException e) {
            return null;
        }
    }
}
