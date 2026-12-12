package caminhos;

import io.github.vidarrcrib.createlanterns.ring.RingItem;
import io.github.vidarrcrib.createlanterns.ring.RingService;
import io.github.vidarrcrib.createlanterns.ring.RingState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Charge sharing between friendly ring colours, plus the advancements the quest book checks. Runs once a second. */
final class Rings {
    private static final Set<UUID> CARREGANDO = new HashSet<>();

    static void esquecer(UUID id) {
        CARREGANDO.remove(id);
    }

    static String cor(ItemStack anel) {
        if (anel.isEmpty()) return null;
        var s = RingItem.spectrum(anel);
        return s == null ? null : s.name();
    }

    private static List<String> cores(RingState estado) {
        List<String> lista = new ArrayList<>(2);
        String a = cor(estado.ring());
        if (a != null) lista.add(a);
        if (estado.wearsTwo()) {
            String b = cor(estado.other());
            if (b != null) lista.add(b);
        }
        return lista;
    }

    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jogador) || (jogador.tickCount + jogador.getId()) % 20 != 0) return;
        if (!jogador.isAlive() || jogador.isSpectator()) return;
        RingState estado = RingService.worn(jogador);
        if (estado == null) {
            CARREGANDO.remove(jogador.getUUID());
            return;
        }
        List<String> minhas = cores(estado);
        if (!minhas.isEmpty()) conceder(jogador, "anel");
        for (String c : minhas) conceder(jogador, "cor_" + c);

        float recebido = 0;
        String origemUsada = null, destinoUsado = null;
        for (Carga carga : cargas()) {
            String origem = carga.origem(), destino = carga.destino();
            if (!minhas.contains(destino)) continue;
            float taxa = carga.taxa();
            boolean propria = minhas.contains(origem) && (!Config.EXIGE_ACESO.get() || estado.power().isOn());
            if (!propria && !perto(jogador, origem)) continue;
            ItemStack alvo = destino.equals(cor(estado.ring())) ? estado.ring() : estado.other();
            float entrou = estado.chargeRingsOf(s -> s == alvo, RingItem.capacity(alvo) * taxa);
            if (entrou > 0.001f) {
                recebido += entrou;
                origemUsada = origem;
                destinoUsado = destino;
            }
        }
        if (recebido > 0) {
            estado.syncStoredCharge();
            RingService.sync(jogador, estado);
            if (CARREGANDO.add(jogador.getUUID())) {
                jogador.displayClientMessage(Component.translatable("caminhos.carregando",
                        Component.translatable("caminhos.cor." + origemUsada),
                        Component.translatable("caminhos.cor." + destinoUsado)), true);
            }
        } else {
            CARREGANDO.remove(jogador.getUUID());
        }
    }

    /** "source>target=percent", parsed once per config value instead of every second for every ring bearer */
    private record Carga(String origem, String destino, float taxa) {}
    private static List<? extends String> cargasLidas;
    private static List<Carga> cargas = List.of();

    private static List<Carga> cargas() {
        List<? extends String> regras = Config.CARGAS.get();
        if (regras != cargasLidas) {
            List<Carga> novas = new ArrayList<>();
            for (String regra : regras) {
                int seta = regra.indexOf('>'), igual = regra.indexOf('=');
                if (seta < 1 || igual < seta) continue;
                try {
                    novas.add(new Carga(regra.substring(0, seta), regra.substring(seta + 1, igual), Float.parseFloat(regra.substring(igual + 1)) / 100f));
                } catch (NumberFormatException ignorada) {
                }
            }
            cargas = List.copyOf(novas);
            cargasLidas = regras;
        }
        return cargas;
    }

    private static final java.util.Map<String, ResourceLocation> CONQUISTAS = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean perto(ServerPlayer jogador, String cor) {
        double raio = Config.RAIO.get();
        if (raio <= 0) return false;
        for (ServerPlayer outro : jogador.serverLevel().players()) {
            if (outro == jogador || !outro.isAlive() || outro.isSpectator() || outro.distanceToSqr(jogador) > raio * raio) continue;
            RingState e = RingService.worn(outro);
            if (e != null && e.power().isOn() && cores(e).contains(cor)) return true;
        }
        return false;
    }

    private static void conceder(ServerPlayer jogador, String nome) {
        AdvancementHolder conquista = jogador.server.getAdvancements().get(CONQUISTAS.computeIfAbsent(nome, n -> ResourceLocation.fromNamespaceAndPath("caminhos", n)));
        if (conquista == null) return;
        AdvancementProgress progresso = jogador.getAdvancements().getOrStartProgress(conquista);
        if (progresso.isDone()) return;
        List<String> faltam = new ArrayList<>();
        progresso.getRemainingCriteria().forEach(faltam::add);
        faltam.forEach(c -> jogador.getAdvancements().award(conquista, c));
    }
}
