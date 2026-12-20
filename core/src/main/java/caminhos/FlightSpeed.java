package caminhos;

import io.github.vidarrcrib.createlanterns.ring.FlightLimits;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class FlightSpeed {
    /** What a rocket really carries a gliding player to in vanilla, in blocks a second. */
    public static final double VANILLA_ROCKET = 33.5;

    /** The motion after a jetpack's push, without the part that takes the player sideways past the limit. Never brakes. */
    public static Vec3 jetpack(Player player, Vec3 before, Vec3 after) {
        double speed = after.horizontalDistance();
        double most = Math.max(Config.vooJetpack() / 20.0, before.horizontalDistance());
        if (speed <= most || FlightLimits.weightless(player.level(), player.getY())) {
            return after;
        }
        return new Vec3(after.x * most / speed, after.y, after.z * most / speed);
    }

    private FlightSpeed() {
    }
}
