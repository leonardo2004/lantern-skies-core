package caminhos;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.ConfigValue<List<? extends String>> CARGAS;
    static final ModConfigSpec.BooleanValue EXIGE_ACESO;
    static final ModConfigSpec.DoubleValue RAIO;

    static final ModConfigSpec.BooleanValue LANTERNAS_LIVRES;

    static final ModConfigSpec.DoubleValue VOO_ELYTRA;
    static final ModConfigSpec.DoubleValue VOO_JETPACK;
    static final ModConfigSpec.DoubleValue MOTOR_CHEIO;
    static final ModConfigSpec.DoubleValue MOTOR_ZERO;

    /** How much of its thrust an engine that burns fuel in air keeps at this height of the Overworld, from 1 to 0. */
    public static double ar(double y) {
        double cheio = SPEC.isLoaded() ? MOTOR_CHEIO.get() : MOTOR_CHEIO.getDefault();
        double zero = SPEC.isLoaded() ? MOTOR_ZERO.get() : MOTOR_ZERO.getDefault();
        return y <= cheio ? 1 : y >= zero ? 0 : (zero - y) / (zero - cheio);
    }

    /** Blocks a second. */
    public static double vooElytra() {
        return SPEC.isLoaded() ? VOO_ELYTRA.get() : VOO_ELYTRA.getDefault();
    }

    /** Blocks a second. */
    public static double vooJetpack() {
        return SPEC.isLoaded() ? VOO_JETPACK.get() : VOO_JETPACK.getDefault();
    }

    public static boolean recargaLivre() {
        return !SPEC.isLoaded() || LANTERNAS_LIVRES.get();
    }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("carga_entre_aneis");
        CARGAS = b.comment("source>target=percentage of the target ring's capacity restored per second")
                .defineListAllowEmpty("cargas", List.of("blue>green=0.5", "indigo>violet=0.15", "violet>indigo=0.15"),
                        () -> "blue>green=0.5", o -> o instanceof String s && s.matches("[a-z]+>[a-z]+=[0-9.]+"));
        EXIGE_ACESO = b.comment("Between your own two rings, only charge while the ring is lit. Another player's ring always has to be lit.")
                .define("exigeAnelAceso", false);
        RAIO = b.comment("Distance in blocks at which another player's ring can charge yours. 0 turns it off.")
                .defineInRange("raio", 16.0, 0.0, 64.0);
        b.pop();
        b.push("bateria_central");
        LANTERNAS_LIVRES = b.comment("Lets the Central Battery recharge lanterns in any dimension, even with planet mods installed.")
                .define("recargaDeLanternasEmQualquerLugar", true);
        b.pop();
        b.push("voo");
        VOO_ELYTRA = b.comment("Speed a firework rocket carries an elytra to, in blocks a second. Vanilla is 33.5.",
                        "The default keeps personal flight slower than Create Aeronautics planes.")
                .defineInRange("fogueteElytra", 25.0, 5.0, 100.0);
        VOO_JETPACK = b.comment("Fastest the Oritech and Cosmonautics jetpacks push a player sideways, in blocks a second, gliding or not.",
                        "Diving still goes faster, and nothing changes where there is no gravity.")
                .defineInRange("jetpack", 25.0, 5.0, 200.0);
        MOTOR_CHEIO = b.comment("Create Propulsion's fuel thrusters breathe air: in the Overworld they keep full thrust up to this height...")
                .defineInRange("motorCheioAte", 2000.0, -64.0, 100000.0);
        MOTOR_ZERO = b.comment("...and none is left at this one. Space starts at 20000, so leaving the planet takes a rocket.",
                        "Ion and creative thrusters don't change. Set it above 20000 to let fuel thrusters reach space.")
                .defineInRange("motorParaEm", 4000.0, -64.0, 100000.0);
        b.pop();
        SPEC = b.build();
    }
}
