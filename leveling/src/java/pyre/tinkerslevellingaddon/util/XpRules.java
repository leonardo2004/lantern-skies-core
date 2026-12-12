package pyre.tinkerslevellingaddon.util;

import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** How much experience one action is worth: rarer ores and tougher enemies teach a tool more. */
public final class XpRules {
    private static final int MOB_CAP = 80;

    private XpRules() {
    }

    /** Experience for breaking a block: 1 for ordinary blocks, more for ores the rarer they are. */
    public static int mining(BlockState state) {
        if (state.is(Tags.Blocks.ORES) || state.is(Tags.Blocks.ORE_RATES_SINGULAR)) {
            return ore(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        }
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.equals("ancient_debris") ? 20 : 1;
    }

    private static int ore(String path) {
        String[][] table = {
                {"debris", "20"}, {"diamond", "10"}, {"emerald", "8"}, {"titanium", "8"}, {"zinc", "4"}, {"gold", "5"},
                {"lapis", "4"}, {"redstone", "3"}, {"quartz", "3"}, {"iron", "3"}, {"copper", "2"}, {"coal", "2"},
        };
        for (String[] row : table) {
            if (path.contains(row[0])) {
                return Integer.parseInt(row[1]);
            }
        }
        return 4; // an ore we do not know: worth a little more than the common ones
    }

    /** Experience for killing an enemy: 2/5 of its health (an iron golem is worth 40), between 1 and {@value MOB_CAP}. */
    public static int fight(@Nullable LivingEntity target) {
        if (target == null) {
            return 1;
        }
        return Math.max(1, Math.min(MOB_CAP, Math.round(target.getMaxHealth() / 2.5F)));
    }
}
