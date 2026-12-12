package caminhos;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.ConfigValue<List<? extends String>> CARGAS;
    static final ModConfigSpec.BooleanValue EXIGE_ACESO;
    static final ModConfigSpec.DoubleValue RAIO;

    static final ModConfigSpec.BooleanValue LANTERNAS_LIVRES;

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
        SPEC = b.build();
    }
}
