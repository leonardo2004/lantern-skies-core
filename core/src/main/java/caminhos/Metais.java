package caminhos;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;

/**
 * Molten forms of the extra Modern Foundry metals (the list lives in data/caminhos/metais.json, written by dados.py,
 * next to the melting, casting and material recipes). One grey texture pair is tinted with each metal's colour.
 */
public final class Metais {
    private static final String ID = "caminhos";
    private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(ID, "fluid/molten_still");
    private static final ResourceLocation FLOWING = ResourceLocation.fromNamespaceAndPath(ID, "fluid/molten_flowing");

    private static final DeferredRegister<FluidType> TIPOS = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Fluid> FLUIDOS = DeferredRegister.create(Registries.FLUID, ID);
    private static final DeferredRegister.Blocks BLOCOS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITENS = DeferredRegister.createItems(ID);

    /** Holders of one metal, filled while registering (the fluid properties point back at each other). */
    private static final class Metal {
        DeferredHolder<FluidType, FluidType> tipo;
        DeferredHolder<Fluid, BaseFlowingFluid.Source> fonte;
        DeferredHolder<Fluid, BaseFlowingFluid.Flowing> fluindo;
        DeferredHolder<Block, LiquidBlock> bloco;
        DeferredHolder<Item, BucketItem> balde;
    }

    private static final List<Metal> REGISTRADOS = new ArrayList<>();

    public static void registrar(IEventBus bus) {
        JsonArray lista;
        try (var in = Metais.class.getResourceAsStream("/data/caminhos/metais.json")) {
            lista = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
        } catch (Exception e) {
            throw new IllegalStateException("data/caminhos/metais.json is missing from the jar", e);
        }
        for (JsonElement el : lista) {
            JsonObject m = el.getAsJsonObject();
            registrarMetal("molten_" + m.get("name").getAsString(), (int) Long.parseLong(m.get("color").getAsString(), 16),
                    m.get("temperature").getAsInt());
        }
        TIPOS.register(bus);
        FLUIDOS.register(bus);
        BLOCOS.register(bus);
        ITENS.register(bus);
    }

    private static void registrarMetal(String nome, int cor, int temperatura) {
        Metal metal = new Metal();
        metal.tipo = TIPOS.register(nome, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid_type.caminhos." + nome).temperature(temperatura + 300).lightLevel(15).density(3000)
                .viscosity(6000).canSwim(false).canDrown(false).pathType(PathType.LAVA).adjacentPathType(null)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override public ResourceLocation getStillTexture() { return STILL; }
                    @Override public ResourceLocation getFlowingTexture() { return FLOWING; }
                    @Override public int getTintColor() { return cor; }
                });
            }
        });
        Supplier<BaseFlowingFluid.Properties> propriedades = () -> new BaseFlowingFluid.Properties(metal.tipo, metal.fonte, metal.fluindo)
                .block(metal.bloco).bucket(metal.balde).tickRate(30).levelDecreasePerBlock(2);
        metal.fonte = FLUIDOS.register(nome, () -> new BaseFlowingFluid.Source(propriedades.get()));
        metal.fluindo = FLUIDOS.register("flowing_" + nome, () -> new BaseFlowingFluid.Flowing(propriedades.get()));
        metal.bloco = BLOCOS.register(nome, () -> new LiquidBlock(metal.fonte.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA)));
        metal.balde = ITENS.register(nome + "_bucket", () -> new BucketItem(metal.fonte.get(),
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        REGISTRADOS.add(metal);
    }

    private Metais() {}
}
