package caminhos;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import modernmods.modernfoundry.smeltery.block.component.SearedBlock;
import modernmods.modernfoundry.smeltery.block.entity.component.SmelteryComponentBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Electric smeltery heater: a smeltery/foundry tank block that turns Forge Energy (Oritech cables, Create: New Age...)
 * into "electric heat", a fluid that only exists inside it. The smeltery reads its tanks for fuel, finds the heat and
 * burns it through the melting_fuel recipes written by dados.py. How hot depends on the heating coil inside it (never
 * used up): a heating coil gives 1000 degrees, a blazing heating coil 1500 (as blazing blood). No coil, no heat.
 */
public final class Aquecedor {
    private static final String ID = "caminhos";
    /** Forge Energy behind each millibucket of heat. The fuel recipe burns 10 mB per 100 ticks: 200 FE/t. */
    public static final int FE_POR_MB = 2000;
    public static final int CAPACIDADE = 100_000;
    public static final int ENTRADA = 2_000;

    private static final DeferredRegister<FluidType> TIPOS = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Fluid> FLUIDOS = DeferredRegister.create(Registries.FLUID, ID);
    private static final DeferredRegister.Blocks BLOCOS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITENS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> TIPOS_BE = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);

    private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(ID, "fluid/molten_still");
    private static final ResourceLocation FLOWING = ResourceLocation.fromNamespaceAndPath(ID, "fluid/molten_flowing");

    public static final DeferredHolder<FluidType, FluidType> TIPO_CALOR = TIPOS.register("electric_heat", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid_type.caminhos.electric_heat").temperature(1500).lightLevel(15)) {
        @Override
        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return STILL; }
                @Override public ResourceLocation getFlowingTexture() { return FLOWING; }
                @Override public int getTintColor() { return 0xFFFF8A2A; }
            });
        }
    });
    public static final DeferredHolder<FluidType, FluidType> TIPO_CALOR_BRANDO = TIPOS.register("mild_electric_heat", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid_type.caminhos.mild_electric_heat").temperature(1000).lightLevel(12)) {
        @Override
        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return STILL; }
                @Override public ResourceLocation getFlowingTexture() { return FLOWING; }
                @Override public int getTintColor() { return 0xFFD9542A; }
            });
        }
    });
    private static DeferredHolder<Fluid, BaseFlowingFluid.Source> calorBrando;
    private static DeferredHolder<Fluid, BaseFlowingFluid.Flowing> calorBrandoFluindo;
    /** Heating coils: what goes inside the heater and sets how hot it runs. 1 = 1000 degrees, 2 = 1500. */
    public static final DeferredHolder<Item, Item> BOBINA = ITENS.register("heating_coil", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> BOBINA_ARDENTE = ITENS.register("blazing_heating_coil",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant()));

    static int tier(ItemStack bobina) {
        return bobina.is(BOBINA_ARDENTE.get()) ? 2 : bobina.is(BOBINA.get()) ? 1 : 0;
    }

    private static DeferredHolder<Fluid, BaseFlowingFluid.Source> calor;
    private static DeferredHolder<Fluid, BaseFlowingFluid.Flowing> calorFluindo;

    public static final DeferredBlock<Bloco> BLOCO = BLOCOS.register("electric_heater",
            () -> new Bloco(BlockBehaviour.Properties.ofFullCopy(Blocks.NETHER_BRICKS).strength(3.0F, 9.0F).lightLevel(s -> 7)));
    public static final DeferredHolder<Item, BlockItem> ITEM = ITENS.register("electric_heater", () -> new BlockItem(BLOCO.get(), new Item.Properties()));
    /** Scorched twin for the foundry, which only takes scorched blocks in its walls. Same block entity. */
    public static final DeferredBlock<Bloco> BLOCO_QUEIMADO = BLOCOS.register("scorched_electric_heater",
            () -> new Bloco(BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_BASALT).strength(3.0F, 9.0F).lightLevel(s -> 7)));
    public static final DeferredHolder<Item, BlockItem> ITEM_QUEIMADO = ITENS.register("scorched_electric_heater",
            () -> new BlockItem(BLOCO_QUEIMADO.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Entidade>> TIPO_BE = TIPOS_BE.register("electric_heater",
            () -> BlockEntityType.Builder.of(Entidade::new, BLOCO.get(), BLOCO_QUEIMADO.get()).build(null));

    public static void registrar(IEventBus bus) {
        java.util.function.Supplier<BaseFlowingFluid.Properties> props = () -> new BaseFlowingFluid.Properties(TIPO_CALOR, calor, calorFluindo);
        calor = FLUIDOS.register("electric_heat", () -> new BaseFlowingFluid.Source(props.get()));
        calorFluindo = FLUIDOS.register("flowing_electric_heat", () -> new BaseFlowingFluid.Flowing(props.get()));
        java.util.function.Supplier<BaseFlowingFluid.Properties> brando = () -> new BaseFlowingFluid.Properties(TIPO_CALOR_BRANDO, calorBrando, calorBrandoFluindo);
        calorBrando = FLUIDOS.register("mild_electric_heat", () -> new BaseFlowingFluid.Source(brando.get()));
        calorBrandoFluindo = FLUIDOS.register("flowing_mild_electric_heat", () -> new BaseFlowingFluid.Flowing(brando.get()));
        TIPOS.register(bus);
        FLUIDOS.register(bus);
        BLOCOS.register(bus);
        ITENS.register(bus);
        TIPOS_BE.register(bus);
        bus.addListener(RegisterCapabilitiesEvent.class, Aquecedor::capacidades);
    }

    private static void capacidades(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, TIPO_BE.get(), (be, lado) -> be.energia);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, TIPO_BE.get(), (be, lado) -> be.tanque);
    }

    /** A seared block, so the smeltery and the foundry take it in their walls and keep track of it. */
    public static final class Bloco extends SearedBlock {
        public Bloco(Properties properties) {
            super(properties, true);
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Entidade(pos, state);
        }

        /** A coil in hand goes in (swapping out the one inside, if any). */
        @Override
        protected ItemInteractionResult useItemOn(ItemStack mao, BlockState estado, Level nivel, BlockPos pos, Player jogador,
                                                  InteractionHand lado, BlockHitResult hit) {
            if (tier(mao) == 0 || !(nivel.getBlockEntity(pos) instanceof Entidade be)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!nivel.isClientSide) {
                ItemStack antiga = be.bobina;
                be.trocarBobina(mao.split(1));
                if (!antiga.isEmpty() && !jogador.addItem(antiga)) {
                    jogador.drop(antiga, false);
                }
                be.avisar(jogador);
            }
            return ItemInteractionResult.sidedSuccess(nivel.isClientSide);
        }

        /** Sneak with an empty hand to take the coil out; without sneaking, tells which coil is inside. */
        @Override
        protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jogador, BlockHitResult hit) {
            if (!(nivel.getBlockEntity(pos) instanceof Entidade be)) {
                return InteractionResult.PASS;
            }
            if (!nivel.isClientSide) {
                if (jogador.isShiftKeyDown() && !be.bobina.isEmpty()) {
                    ItemStack fora = be.bobina;
                    be.trocarBobina(ItemStack.EMPTY);
                    if (!jogador.addItem(fora)) {
                        jogador.drop(fora, false);
                    }
                }
                be.avisar(jogador);
            }
            return InteractionResult.sidedSuccess(nivel.isClientSide);
        }

        @Override
        public void onRemove(BlockState antigo, Level nivel, BlockPos pos, BlockState novo, boolean movendo) {
            if (!antigo.is(novo.getBlock()) && nivel.getBlockEntity(pos) instanceof Entidade be && !be.bobina.isEmpty()) {
                Containers.dropItemStack(nivel, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.bobina);
                be.bobina = ItemStack.EMPTY;
            }
            super.onRemove(antigo, nivel, pos, novo, movendo);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide || type != TIPO_BE.get() ? null : (l, p, s, be) -> ((Entidade) be).tick();
        }
    }

    public static final class Entidade extends SmelteryComponentBlockEntity {
        private final Bateria energia = new Bateria();
        private ItemStack bobina = ItemStack.EMPTY;

        /** The heat fluid the coil inside makes, or null without one. */
        @Nullable
        private Fluid calorAtual() {
            return switch (tier(bobina)) {
                case 2 -> calor.get();
                case 1 -> calorBrando.get();
                default -> null;
            };
        }

        void trocarBobina(ItemStack nova) {
            bobina = nova;
            ultimoEnviado = -2;  // resend: the fuel the smeltery sees changed
            setChangedFast();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        void avisar(Player jogador) {
            jogador.displayClientMessage(switch (tier(bobina)) {
                case 2 -> Component.translatable("caminhos.aquecedor.bobina", bobina.getHoverName(), 1500);
                case 1 -> Component.translatable("caminhos.aquecedor.bobina", bobina.getHoverName(), 1000);
                default -> Component.translatable("caminhos.aquecedor.sem_bobina");
            }, true);
        }
        private int ultimoEnviado = -1;
        private int relogio;

        /** Fuel tank seen by the smeltery: the stored energy, shown as heat. It can only be drained. */
        private final IFluidHandler tanque = new IFluidHandler() {
            @Override public int getTanks() { return 1; }

            @Override
            public FluidStack getFluidInTank(int tank) {
                Fluid fluido = calorAtual();
                int mb = energia.getEnergyStored() / FE_POR_MB;
                return mb <= 0 || fluido == null ? FluidStack.EMPTY : new FluidStack(fluido, mb);
            }

            @Override public int getTankCapacity(int tank) { return CAPACIDADE / FE_POR_MB; }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
            @Override public int fill(FluidStack resource, FluidAction action) { return 0; }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                Fluid fluido = calorAtual();
                return fluido != null && resource.is(fluido) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                Fluid fluido = calorAtual();
                int mb = Math.min(maxDrain, energia.getEnergyStored() / FE_POR_MB);
                if (mb <= 0 || fluido == null) {
                    return FluidStack.EMPTY;
                }
                if (action.execute()) {
                    energia.definir(energia.getEnergyStored() - mb * FE_POR_MB);
                }
                return new FluidStack(fluido, mb);
            }
        };

        public Entidade(BlockPos pos, BlockState state) {
            super(TIPO_BE.get(), pos, state);
        }

        /** Receives energy from any side; the smeltery takes it back out as heat. */
        private final class Bateria extends EnergyStorage {
            Bateria() {
                super(CAPACIDADE, ENTRADA, 0);
            }

            @Override
            public int receiveEnergy(int amount, boolean simulate) {
                int aceito = super.receiveEnergy(amount, simulate);
                if (aceito > 0 && !simulate) {
                    setChangedFast();
                }
                return aceito;
            }

            void definir(int valor) {
                energy = Math.max(0, Math.min(capacity, valor));
                setChangedFast();
            }
        }

        /** Sends the stored heat to clients now and then, so the smeltery screen shows the fuel. */
        void tick() {
            if ((++relogio + worldPosition.hashCode()) % 20 == 0 && level != null) {
                int mb = energia.getEnergyStored() / FE_POR_MB;
                if (mb != ultimoEnviado) {
                    ultimoEnviado = mb;
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        @Override
        protected boolean shouldSyncOnUpdate() {
            return true;
        }

        @Override
        protected void saveSynced(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveSynced(tag, registries);
            tag.put("energy", energia.serializeNBT(registries));
            if (!bobina.isEmpty()) {
                tag.put("coil", bobina.save(registries));
            }
        }

        @Override
        public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            if (tag.contains("energy")) {
                energia.deserializeNBT(registries, tag.get("energy"));
            }
            bobina = tag.contains("coil") ? ItemStack.parseOptional(registries, tag.getCompound("coil")) : ItemStack.EMPTY;
        }

        @Override
        public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("energy", energia.serializeNBT(registries));
            if (!bobina.isEmpty()) {
                tag.put("coil", bobina.save(registries));
            }
        }
    }

    private Aquecedor() {}
}
