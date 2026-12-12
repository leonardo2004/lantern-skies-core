package pyre.tinkerslevellingaddon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import javax.annotation.Nullable;
import pyre.tinkerslevellingaddon.config.Config;
import pyre.tinkerslevellingaddon.util.BuiltIn;
import pyre.tinkerslevellingaddon.util.XpRules;
import pyre.tinkerslevellingaddon.setup.AddonModifierIds;
import pyre.tinkerslevellingaddon.util.ModUtil;
import pyre.tinkerslevellingaddon.util.ToolLevellingUtil;
import modernmods.hilt.data.loadable.record.RecordLoadable;
import modernmods.hilt.data.loadable.record.SingletonLoader;
import modernmods.modernfoundry.library.modifiers.Modifier;
import modernmods.modernfoundry.library.modifiers.ModifierEntry;
import modernmods.modernfoundry.library.modifiers.ModifierHooks;
import modernmods.modernfoundry.library.modifiers.fluid.FluidEffectContext;
import modernmods.modernfoundry.library.modifiers.fluid.FluidEffectManager;
import modernmods.modernfoundry.library.modifiers.fluid.FluidEffects;
import modernmods.modernfoundry.library.modifiers.hook.armor.ArmorWalkModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.armor.ElytraFlightModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.armor.OnAttackedModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.build.ConditionalStatModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.build.ModifierRemovalHook;
import modernmods.modernfoundry.library.modifiers.hook.build.ToolStatsModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.build.VolatileDataModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.behavior.ProcessLootModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.combat.MeleeHitModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.interaction.BlockInteractionModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.interaction.EntityInteractionModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.interaction.InteractionSource;
import modernmods.modernfoundry.library.modifiers.hook.interaction.InventoryTickModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.interaction.UsingToolModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.mining.BlockBreakModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.ranged.LauncherHitModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.special.BlockTransformModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.special.PlantHarvestModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.special.ShearsModifierHook;
import modernmods.modernfoundry.library.modifiers.hook.special.sling.SlingLaunchModifierHook;
import modernmods.modernfoundry.library.modifiers.modules.ModifierModule;
import modernmods.modernfoundry.library.modifiers.modules.armor.ArmorWalkRadiusModule;
import modernmods.modernfoundry.library.modifiers.modules.armor.CoverGroundWalkerModule;
import modernmods.modernfoundry.library.modifiers.modules.armor.ReplaceBlockWalkerModule;
import modernmods.modernfoundry.library.modifiers.modules.armor.ToolActionWalkerTransformModule;
import modernmods.modernfoundry.library.module.HookProvider;
import modernmods.modernfoundry.library.module.ModuleHook;
import modernmods.modernfoundry.library.recipe.entitymelting.EntityMeltingRecipe;
import modernmods.modernfoundry.library.recipe.entitymelting.EntityMeltingRecipeCache;
import modernmods.modernfoundry.library.tools.SlotType;
import modernmods.modernfoundry.library.tools.context.EquipmentContext;
import modernmods.modernfoundry.library.tools.context.ToolAttackContext;
import modernmods.modernfoundry.library.tools.context.ToolHarvestContext;
import modernmods.modernfoundry.library.tools.definition.module.ToolHooks;
import modernmods.modernfoundry.library.tools.definition.module.aoe.AreaOfEffectIterator;
import modernmods.modernfoundry.library.tools.definition.module.aoe.CircleAOEIterator;
import modernmods.modernfoundry.library.tools.definition.module.weapon.CircleWeaponAttack;
import modernmods.modernfoundry.library.tools.definition.module.weapon.MeleeHitToolHook;
import modernmods.modernfoundry.library.tools.definition.module.weapon.SweepWeaponAttack;
import modernmods.modernfoundry.library.tools.item.IModifiable;
import modernmods.modernfoundry.library.tools.helper.ModifierUtil;
import modernmods.modernfoundry.library.tools.nbt.*;
import modernmods.modernfoundry.library.tools.stat.FloatToolStat;
import modernmods.modernfoundry.library.tools.stat.ModifierStatsBuilder;
import modernmods.modernfoundry.library.tools.stat.ToolStats;
import modernmods.modernfoundry.library.utils.MutableUseOnContext;
import modernmods.modernfoundry.library.utils.Util;
import modernmods.modernfoundry.smeltery.block.entity.module.EntityMeltingModule;
import modernmods.modernfoundry.tools.TinkerModifiers;
import modernmods.modernfoundry.tools.data.ModifierIds;
import modernmods.modernfoundry.tools.entity.CustomFireball;
import modernmods.modernfoundry.tools.entity.FluidEffectProjectile;
import modernmods.modernfoundry.tools.modules.MeltingModule;
import modernmods.modernfoundry.tools.modules.combat.SpillingModule;
import modernmods.modernfoundry.tools.modules.interaction.BucketModule;
import modernmods.modernfoundry.tools.modules.interaction.SplashingModule;
import modernmods.modernfoundry.tools.modules.armor.FireWalkerModule;
import modernmods.modernfoundry.tools.modules.armor.GlowWalkerModule;
import modernmods.modernfoundry.common.TinkerTags;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

import static pyre.tinkerslevellingaddon.util.ToolLevellingUtil.addExperience;
import static pyre.tinkerslevellingaddon.util.ToolLevellingUtil.processPendingLevelUp;
import static pyre.tinkerslevellingaddon.util.ToolUtil.*;
import static pyre.tinkerslevellingaddon.util.WorldUtil.*;
import static modernmods.modernfoundry.library.tools.capability.fluid.ToolTankHelper.TANK_HELPER;

@EventBusSubscriber(modid = TinkersLevellingAddon.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public enum ImprovableModule implements ModifierModule, PlantHarvestModifierHook, ShearsModifierHook,
        BlockBreakModifierHook, BlockTransformModifierHook, ProjectileLaunchModifierHook, OnAttackedModifierHook,
        MeleeHitModifierHook, LauncherHitModifierHook, ElytraFlightModifierHook, ArmorWalkModifierHook,
        UsingToolModifierHook, InventoryTickModifierHook, EntityInteractionModifierHook,
        BlockInteractionModifierHook, SlingLaunchModifierHook, ProcessLootModifierHook, ModifierRemovalHook,
        VolatileDataModifierHook, ToolStatsModifierHook {
    INSTANCE;

    private static final List<ModuleHook<?>> DEFAULT_HOOKS =
            HookProvider.<ImprovableModule>defaultHooks(ModifierHooks.PLANT_HARVEST, ModifierHooks.SHEAR_ENTITY,
                    ModifierHooks.ENTITY_INTERACT, ModifierHooks.BLOCK_TRANSFORM, ModifierHooks.BLOCK_BREAK,
                    ModifierHooks.BLOCK_INTERACT, ModifierHooks.ON_ATTACKED, ModifierHooks.MELEE_HIT,
                    ModifierHooks.LAUNCHER_HIT, ModifierHooks.PROJECTILE_LAUNCH, ModifierHooks.ELYTRA_FLIGHT,
                    ModifierHooks.BOOT_WALK, ModifierHooks.SLING_LAUNCH, ModifierHooks.TOOL_USING,
                    ModifierHooks.INVENTORY_TICK, ModifierHooks.PROCESS_LOOT, ModifierHooks.VOLATILE_DATA,
                    ModifierHooks.TOOL_STATS, ModifierHooks.REMOVE);

    public static final RecordLoadable<ImprovableModule> LOADER = new SingletonLoader<>(INSTANCE);

    public static final TextColor IMPROVABLE_MODIFIER_COLOR = TextColor.fromRgb(9337340);

    public static final ResourceLocation EXPERIENCE_KEY = ModUtil.getResource("experience");
    public static final ResourceLocation LEVEL_KEY = ModUtil.getResource("level");
    public static final ResourceLocation SLOT_HISTORY_KEY = ModUtil.getResource("slot_history");
    public static final ResourceLocation STAT_HISTORY_KEY = ModUtil.getResource("stat_history");
    public static final ResourceLocation PENDING_LEVEL_UP_KEY = ModUtil.getResource("pending_level_up");

    private static final Random RANDOM = new Random();

    @Override
    public RecordLoadable<? extends ModifierModule> getLoader() {
        return LOADER;
    }

    @Override
    public List<ModuleHook<?>> getDefaultHooks() {
        return DEFAULT_HOOKS;
    }

    @Override
    public Integer getPriority() {
        return 300;
    }

    @Override
    public Component onRemoved(IToolStackView tool, Modifier modifier) {
        tool.getPersistentData().remove(EXPERIENCE_KEY);
        tool.getPersistentData().remove(LEVEL_KEY);
        tool.getPersistentData().remove(SLOT_HISTORY_KEY);
        tool.getPersistentData().remove(STAT_HISTORY_KEY);
        tool.getPersistentData().remove(PENDING_LEVEL_UP_KEY);
        return null;
    }

    @Override
    public void addVolatileData(IToolContext context, ModifierEntry modifier, ToolDataNBT volatileData) {
        if (ToolLevellingUtil.isSlotsLevellingEnabled(context)) {
            List<SlotType> slots =
                    ToolLevellingUtil.parseSlotsHistory(context.getPersistentData().getString(SLOT_HISTORY_KEY));
            for (SlotType slot : slots) {
                volatileData.addSlots(slot, 1);
            }
        }
    }

    @Override
    public void addToolStats(IToolContext context, ModifierEntry modifier, ModifierStatsBuilder builder) {
        if (ToolLevellingUtil.isStatsLevellingEnabled(context)) {
            List<FloatToolStat> stats =
                    ToolLevellingUtil.parseStatsHistory(context.getPersistentData().getString(STAT_HISTORY_KEY));
            for (FloatToolStat stat : stats) {
                stat.add(builder, ToolLevellingUtil.getStatValue(context, stat));
            }
        }
    }

    /** Combat experience is paid when the enemy dies, by its health, so a stronger weapon earns no more. */
    @SubscribeEvent
    static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (!Config.enableAttackingXp.get() || !(source.getEntity() instanceof ServerPlayer player)
                || victim == player || victim instanceof ArmorStand || player.isAlliedTo(victim)
                || (victim instanceof Player && !Config.enablePvp.get())
                || (victim instanceof TamableAnimal pet && pet.isOwnedBy(player))) {
            return;
        }
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            weapon = player.getMainHandItem();
        }
        if (!hasImprovable(weapon)) {
            return;
        }
        ToolStack tool = ToolStack.from(weapon);
        if (!tool.isBroken()) {
            addExperience(tool, XpRules.fight(victim) + Config.bonusAttackingXp.get());
        }
    }

    /**
     * Virtual kills (ApotSpawner Nexus): the spawner puts its stored tool in a fake player's hand and fires the drops
     * event for a mob that never died. Real kills already paid in onKill, so a victim still alive marks a virtual one.
     */
    @SubscribeEvent
    static void onVirtualKill(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!Config.enableAttackingXp.get() || !(event.getSource().getEntity() instanceof FakePlayer player)
                || victim.isDeadOrDying()) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!hasImprovable(weapon)) {
            return;
        }
        ToolStack tool = ToolStack.from(weapon);
        if (!tool.isBroken()) {
            addExperience(tool, XpRules.fight(victim) + Config.bonusAttackingXp.get());
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (ItemStack itemStack : player.getInventory().armor) {
            tickStack(player, itemStack);
        }
        for (ItemStack itemStack : player.getInventory().items) {
            tickStack(player, itemStack);
        }
        for (ItemStack itemStack : player.getInventory().offhand) {
            tickStack(player, itemStack);
        }
    }

    private static final String IMPROVABLE_ID = BuiltIn.IMPROVABLE.toString();
    private static final String PENDING_ID = PENDING_LEVEL_UP_KEY.toString();

    /**
     * Lantern Skies: this runs every tick for every stack of every player. The work below (ToolStack.from,
     * getModifierLevel) copies the whole tool tag each time, so first look at the stack's own tag without copying it
     * and only go on when there's something to do: a tool still missing Improvable, or a level up waiting to be shown.
     */
    @SuppressWarnings("deprecation")
    private static void tickStack(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof modernmods.modernfoundry.library.tools.item.IModifiable)) {
            return;
        }
        net.minecraft.world.item.component.CustomData data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return;
        }
        net.minecraft.nbt.CompoundTag tag = data.getUnsafe();
        if (!tag.contains(ToolStack.TAG_STATS, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            return;  // not initialised: BuiltIn.update skips these too
        }
        boolean improvable = false;
        net.minecraft.nbt.ListTag modifiers = tag.getList(ToolStack.TAG_MODIFIERS, net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < modifiers.size(); i++) {
            net.minecraft.nbt.CompoundTag entry = modifiers.getCompound(i);
            if (IMPROVABLE_ID.equals(entry.getString(ModifierEntry.TAG_MODIFIER))) {
                improvable = entry.getInt(ModifierEntry.TAG_LEVEL) > 0;
                break;
            }
        }
        if (!improvable) {
            // only tools with durability get it built in (BuiltIn.accepts checks); no Improvable, no pending level up
            BuiltIn.update(stack);
        } else if (tag.getCompound(ToolStack.TAG_PERSISTENT_MOD_DATA).contains(PENDING_ID)) {
            processPendingLevelUp(player, stack);
        }
    }

    @Override
    public void afterBlockBreak(IToolStackView tool, ModifierEntry modifier, ToolHarvestContext context) {
        if (Config.enableMiningXp.get() && context.isEffective()) {
            addExperience(tool, XpRules.mining(context.getState()) + Config.bonusMiningXp.get());
        }
    }

    @Override
    public void afterHarvest(IToolStackView tool, ModifierEntry modifier, UseOnContext context, ServerLevel world,
                             BlockState state, BlockPos pos) {
        if (Config.enableHarvestingXp.get()) {
            addExperience(tool, 1 + Config.bonusHarvestingXp.get());
        }
    }

    @Override
    public void afterShearEntity(IToolStackView tool, ModifierEntry modifier, Player player, Entity entity,
                                 boolean isTarget) {
        if (Config.enableShearingXp.get()) {
            addExperience(tool, 1 + Config.bonusShearingXp.get());
        }
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        if (!(context.getPlayerAttacker() instanceof ServerPlayer player)) {
            return;
        }
        if (Config.enableSpillingXp.get() && damageDealt > 0 && context.isFullyCharged()) {
            handleSpilling(tool, tool.getModifier(ModifierIds.spilling), context.getAttacker(),
                    context.getPlayerAttacker(), context.getTarget(), context.getLivingTarget(), context.getProjectile());
        }
        if (Config.enableMeltingXp.get() && damageDealt > 0 &&
                tool.getModifier(TinkerModifiers.melting.getId()) != ModifierEntry.EMPTY) {
            handleTargetMelting(tool, context.getLivingTarget());
        }
    }

    @Override
    public void onLauncherHitEntity(IToolStackView tool, ModifierEntry modifier, Projectile projectile,
                                    LivingEntity attacker, Entity target, @Nullable LivingEntity livingTarget,
                                    float damageDealt) {
        if (!(attacker instanceof ServerPlayer player)) {
            return;
        }
        if (Config.enableSpillingXp.get() && damageDealt > 0) {
            handleSpilling(tool, tool.getModifier(ModifierIds.spilling), attacker, ModifierUtil.asPlayer(attacker),
                    target, livingTarget, projectile);
        }
        if (Config.enableMeltingXp.get() && damageDealt > 0 &&
                tool.getModifier(TinkerModifiers.melting.getId()) != ModifierEntry.EMPTY) {
            handleTargetMelting(tool, livingTarget);
        }
    }

    @Override
    public void onLauncherHitBlock(IToolStackView tool, ModifierEntry modifier, Projectile projectile,
                                   LivingEntity owner, BlockPos target) {
        if (!tool.isBroken() && owner instanceof ServerPlayer && Config.enableGrapplingXp.get() &&
                projectile instanceof FishingHook) {
            addExperience(tool, 1 + Config.bonusGrapplingXp.get());
        }
    }

    @SubscribeEvent
    static void onItemFished(ItemFishedEvent event) {
        if (Config.enableFishingXp.get() && event.getEntity() instanceof ServerPlayer player) {
            ItemStack stack = player.getMainHandItem();
            if (!stack.canPerformAction(ItemAbilities.FISHING_ROD_CAST)) {
                stack = player.getOffhandItem();
                if (!stack.canPerformAction(ItemAbilities.FISHING_ROD_CAST)) {
                    return;
                }
            }
            if (hasImprovable(stack)) {
                addExperience(ToolStack.from(stack), 1 + Config.bonusFishingXp.get());
            }
        }
    }

    @Override
    public void onAttacked(IToolStackView tool, ModifierEntry modifier, EquipmentContext context, EquipmentSlot slotType,
                           DamageSource source, float amount, boolean isDirectDamage) {
        if (!Config.enableTakingDamageXp.get() || slotType.getType() != Type.HUMANOID_ARMOR || !isDirectDamage ||
                !(context.getEntity() instanceof ServerPlayer player) || player.invulnerableTime > 10 ||
                !isValidDamageSource(source, player)) {
            return;
        }
        float damageBlocked = getDamageBlockedAmount(player, source, amount);
        if (amount <= damageBlocked) {
            return;
        }
        int xp = (Config.damageTaken.get() ? Math.round(amount - damageBlocked) : 1) + Config.bonusTakingDamageXp.get()
                + getThornsBonus(tool);
        addExperience(tool, xp);
    }

    @Override
    public void onProjectileLaunch(IToolStackView tool, ModifierEntry modifier, LivingEntity shooter,
                                   Projectile projectile, @Nullable AbstractArrow arrow, ModDataNBT persistentData,
                                   boolean primary) {
        if (!(shooter instanceof ServerPlayer) || projectile instanceof FishingHook) {
            //we can get tool context when fishing/grappling, so we do not reward xp on launching fishing hook
            return;
        }
        //no way to get tool context when the arrow lands, so reward xp on launch instead
        if (Config.enableShootingXp.get() && arrow != null) {
            addExperience(tool, 1 + Config.bonusShootingXp.get());
        }
        if (Config.enableSpittingXp.get() && projectile instanceof FluidEffectProjectile) {
            addExperience(tool, 1 + Config.bonusSpittingXp.get());
        }
        if (Config.enableSlimeballXp.get() && projectile instanceof CustomFireball) {
            addExperience(tool, 1 + Config.bonusSlimeballXp.get());
        }
    }

    @Override
    public void afterTransformBlock(IToolStackView tool, ModifierEntry modifier, UseOnContext context,
                                    BlockState state, BlockPos pos, ItemAbility action) {
        if (Config.enableStrippingXp.get() && action.equals(ItemAbilities.AXE_STRIP)) {
            addExperience(tool, 1 + Config.bonusStrippingXp.get());
        } else if (Config.enableScrappingXp.get() && action.equals(ItemAbilities.AXE_SCRAPE)) {
            addExperience(tool, 1 + Config.bonusScrappingXp.get());
        } else if (Config.enableWaxingOffXp.get() && action.equals(ItemAbilities.AXE_WAX_OFF)) {
            addExperience(tool, 1 + Config.bonusWaxingOffXp.get());
        } else if (Config.enableTillingXp.get() && action.equals(ItemAbilities.HOE_TILL)) {
            addExperience(tool, 1 + Config.bonusTillingXp.get());
        } else if (Config.enablePathMakingXp.get() && action.equals(ItemAbilities.SHOVEL_FLATTEN)) {
            addExperience(tool, 1 + Config.bonusPathMakingXp.get());
        }
    }

    @Override
    public boolean elytraFlightTick(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int flightTicks) {
        if (!Config.enableFlyingXp.get()) {
            return false;
        }
        if (flightTicks > 0 && (flightTicks % Config.flyingTime.get()) == 0) {
            addExperience(tool, 1 + Config.bonusFlyingXp.get());
        }
        return false;
    }

    @SubscribeEvent
    static void onBlock(LivingShieldBlockEvent event) {
        if (!Config.enableBlockingDamageXp.get()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        ItemStack activeStack = entity.getUseItem();
        if (!hasImprovable(activeStack) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        ToolStack tool = ToolStack.from(activeStack);
        float blockAngle = ConditionalStatModifierHook.getModifiedStat(tool, player, ToolStats.BLOCK_ANGLE) / 2;
        if (!tool.isBroken() && canBlock(player, event.getDamageSource().getSourcePosition(), blockAngle)) {
            int xp = (int) ((Config.damageBlocked.get() ? Math.min(event.getBlockedDamage(),
                    tool.getStats().get(ToolStats.BLOCK_AMOUNT)) : 1) + Config.bonusBlockingDamageXp.get());
            addExperience(tool, xp);
        }
    }

    @Override
    public void onWalk(IToolStackView tool, ModifierEntry modifier, LivingEntity living, BlockPos prevPos,
                       BlockPos newPos) {
        if (!(living instanceof ServerPlayer player) || !player.onGround() || tool.isBroken()) {
            return;
        }
        int xp = 0;
        for (ModifierEntry entry : tool.getModifierList()) {
            ArmorWalkModifierHook hook = entry.getHook(ModifierHooks.BOOT_WALK);
            if (hook instanceof ToolActionWalkerTransformModule toolAction) {
                if (Config.enablePlowingXp.get() && entry.getId().equals(ModifierIds.tilling)) {
                    xp = 1 + Config.bonusPlowingXp.get();
                }
                if (Config.enablePathMakerXp.get() && entry.getId().equals(ModifierIds.pathing)) {
                    xp = 1 + Config.bonusPathMakerXp.get();
                }
                if (xp > 0) {
                    handleWalkerTransform(tool, player, entry, toolAction, xp);
                }
                return;
            }
            if (hook instanceof CoverGroundWalkerModule coverGround) {
                if (Config.enableSnowdriftXp.get() && entry.getId().equals(ModifierIds.snowdrift)) {
                    xp = 1 + Config.bonusSnowdriftXp.get();
                    handleWalkerCoverGround(tool, player, entry, coverGround, xp);
                    return;
                }
            }
            if (hook instanceof ReplaceBlockWalkerModule replaceBlock) {
                if (Config.enableFrostWalkerXp.get() && entry.getId().equals(ModifierIds.frostWalker)) {
                    xp = 1 + Config.bonusFrostWalkerXp.get();
                    handleWalkerReplaceBlock(tool, player, entry, replaceBlock, xp);
                    return;
                }
            }
            if (hook instanceof FireWalkerModule fireWalker) {
                if (Config.enableFlamewakeXp.get() && entry.getId().equals(ModifierIds.flamewake)) {
                    xp = 1 + Config.bonusFlamewakeXp.get();
                    handleWalkerFire(tool, player, entry, fireWalker, xp);
                    return;
                }
            }
            if (hook instanceof GlowWalkerModule glowWalker) {
                if (Config.enableGlowingXp.get() && entry.getId().equals(ModifierIds.glowing)) {
                    xp = 1 + Config.bonusGlowingXp.get();
                    handleWalkerGlowing(tool, player, entry, glowWalker, xp);
                    return;
                }
            }
        }
    }

    @Override
    public void afterSlingLaunch(IToolStackView tool, ModifierEntry modifier, LivingEntity holder, LivingEntity target,
                                 ModifierEntry slingSource, float force, float multiplier, Vec3 angle) {
        if (!(holder instanceof ServerPlayer)) {
            return;
        }

        if (Config.enableWarpingXp.get() && ModifierIds.warping.equals(slingSource.getId())) {
            addExperience(tool, 1 + Config.bonusWarpingXp.get());
        } else if (Config.enableFlingingXp.get() && ModifierIds.flinging.equals(slingSource.getId())) {
            addExperience(tool, 1 + Config.bonusFlingingXp.get());
        } else if (Config.enableSpringingXp.get() && ModifierIds.springing.equals(slingSource.getId())) {
            addExperience(tool, 1 + Config.bonusSpringingXp.get());
        } else if (Config.enableBonkingXp.get() && ModifierIds.bonking.equals(slingSource.getId())) {
            addExperience(tool, 1 + Config.bonusBonkingXp.get());
        }
    }

    //use beforeEntityUse because afterEntityUse consumes interaction and do not update tool data
    @Override
    public InteractionResult beforeEntityUse(IToolStackView tool, ModifierEntry modifier, Player player, Entity target,
                                             InteractionHand hand, InteractionSource source) {
        if (tool.isBroken() || !(player instanceof ServerPlayer)) {
            return InteractionResult.PASS;
        }
        if (Config.enableFirestarterXp.get() && tool.getModifier(ModifierIds.firestarter) != ModifierEntry.EMPTY
                && tool.getHook(ToolHooks.INTERACTION).canInteract(tool, ModifierIds.firestarter, source)
                && target instanceof Creeper creeper && !creeper.isIgnited()) {
            addExperience(tool, 1 + Config.bonusFirestarterXp.get());
        }
        ModifierEntry splashing = tool.getModifier(ModifierIds.splashing);
        if (Config.enableSplashingXp.get() && splashing != ModifierEntry.EMPTY
                && tool.getHook(ToolHooks.INTERACTION).canInteract(tool, ModifierIds.splashing, source)) {
            handleEntitySplashing(tool, player, target, splashing);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult beforeBlockUse(IToolStackView tool, ModifierEntry modifier, UseOnContext context,
                                            InteractionSource source) {
        if (tool.isBroken() || context.getLevel().isClientSide || !(context.getPlayer() instanceof ServerPlayer)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().getBlockState(context.getClickedPos()).is(BlockTags.CANDLE_CAKES)) {
            return afterBlockUse(tool, modifier, context, source);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult afterBlockUse(IToolStackView tool, ModifierEntry modifier, UseOnContext context,
                                           InteractionSource source) {
        if (tool.isBroken() || context.getLevel().isClientSide || !(context.getPlayer() instanceof ServerPlayer)) {
            return InteractionResult.PASS;
        }
        if (Config.enableGlowingXp.get() && tool.getModifier(ModifierIds.glowing) != ModifierEntry.EMPTY
                && tool.getHook(ToolHooks.INTERACTION).canInteract(tool, ModifierIds.glowing, source)) {
            handleGlowing(tool, context);
        }
        if (Config.enableFirestarterXp.get() && tool.getModifier(ModifierIds.firestarter) != ModifierEntry.EMPTY
                && tool.getHook(ToolHooks.INTERACTION).canInteract(tool, ModifierIds.firestarter, source)) {
            handleFirestarter(tool, context);
        }
        ModifierEntry splashing = tool.getModifier(ModifierIds.splashing);
        if (Config.enableSplashingXp.get() && splashing != ModifierEntry.EMPTY
                && tool.getHook(ToolHooks.INTERACTION).canInteract(tool, ModifierIds.splashing, source)) {
            handleBlockSplashing(tool, context, splashing);
        }
        ModifierEntry bucketing = tool.getModifier(ModifierIds.bucketing);
        if (Config.enableBucketingXp.get() && bucketing != ModifierEntry.EMPTY
                && tool.getHook(ToolHooks.INTERACTION).canInteract(tool, ModifierIds.bucketing, source)) {
            handleBucketing(tool, context, bucketing);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onUsingTick(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int useDuration,
                            int timeLeft, ModifierEntry activeModifier) {
        if (tool.isBroken() || timeLeft < 0 || !(entity instanceof ServerPlayer player)) {
            return;
        }

        if (Config.enableBrushingXp.get() && ModifierIds.brushing.equals(activeModifier.getId())) {
            handleBrushing(tool, entity, timeLeft, player, activeModifier);
        }
        ModifierEntry slurping = tool.getModifier(ModifierIds.slurping);
        if (Config.enableSlurpingXp.get() && slurping != ModifierEntry.EMPTY && slurping.equals(activeModifier)) {
            handleToolSlurping(tool, useDuration - timeLeft, player, slurping);
        }
    }

    @Override
    public void beforeReleaseUsing(IToolStackView tool, ModifierEntry modifier, LivingEntity entity, int useDuration,
                                   int timeLeft, ModifierEntry activeModifier) {
        if (tool.isBroken() || timeLeft < 0 || !(entity instanceof ServerPlayer player)) {
            return;
        }
        ModifierEntry slurping = tool.getModifier(ModifierIds.slurping);
        if (Config.enableSlurpingXp.get() && slurping != ModifierEntry.EMPTY && slurping.equals(activeModifier)) {
            handleToolSlurping(tool, useDuration - timeLeft, player, slurping);
        }
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world, LivingEntity holder,
                                int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (tool.isBroken() || !(holder instanceof ServerPlayer player)) {
            return;
        }
        ModifierEntry slurping = tool.getModifier(ModifierIds.slurping);
        if (Config.enableSlurpingXp.get() && slurping != ModifierEntry.EMPTY && isCorrectSlot) {
            handleArmorSlurping(tool, player, slurping);
        }
    }

    @Override
    public void processLoot(IToolStackView tool, ModifierEntry modifier, List<ItemStack> generatedLoot,
                            LootContext context) {
        ModifierEntry melting = tool.getModifier(TinkerModifiers.melting.getId());
        if (Config.enableMeltingXp.get() && melting != ModifierEntry.EMPTY) {
            handleLootMelting(tool, generatedLoot, context, melting);
        }
    }

    private int getThornsBonus(IToolStackView tool) {
        int thornsLevel = tool.getModifierLevel(ModifierIds.thorns);
        if (!Config.enableThornsXp.get() || thornsLevel == 0) {
            return 0;
        }
        return RANDOM.nextFloat() < (thornsLevel * 0.15f) ? 1 + RANDOM.nextInt(Config.bonusThornsXp.get() + 1) : 0;
    }

    private void handleWalkerTransform(IToolStackView tool, ServerPlayer player, ModifierEntry entry,
                                       ToolActionWalkerTransformModule module, int xp) {
        //code based on ArmorWalkRadiusModule.onWalk and ToolActionWalkerTransformModule.walkOn
        if (!module.condition().matches(tool, entry)) {
            return;
        }
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        handleWalker(tool, player, entry, module, pos -> {
            if (player.level().getBlockState(pos).canBeReplaced()) {
                mutable.set(pos.getX(), pos.getY() - 1, pos.getZ());
                MutableUseOnContext context = module.getContext(tool, entry, player, pos, mutable);
                context.setOffsetPos(mutable);
                BlockState original = player.level().getBlockState(mutable);
                BlockState transformed = original.getToolModifiedState(context, module.action(), true);
                if (transformed != null) {
                    addExperience(tool, xp);
                }
            }
            return false;
        });
    }

    private void handleWalkerCoverGround(IToolStackView tool, ServerPlayer player, ModifierEntry entry,
                                       CoverGroundWalkerModule module, int xp) {
        //code based on ArmorWalkRadiusModule.onWalk and CoverGroundWalkerModule.walkOn
        if (!module.condition().matches(tool, entry)) {
            return;
        }
        Level world = player.level();
        handleWalker(tool, player, entry, module, pos -> {
            if (world.isEmptyBlock(pos) && module.state().canSurvive(world, pos)) {
                addExperience(tool, xp);
            }
            return false;
        });
    }

    private void handleWalkerReplaceBlock(IToolStackView tool, ServerPlayer player, ModifierEntry entry,
                                          ReplaceBlockWalkerModule module, int xp) {
        //code based on ArmorWalkRadiusModule.onWalk and ReplaceBlockWalkerModule.onWalk
        if (!module.tool().matches(tool)) {
            return;
        }
        Level world = player.level();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        handleWalker(tool, player, entry, module, pos -> {
            mutable.set(pos.getX(), pos.getY() - 1, pos.getZ());
            //cannot access replacements, hardcoded frost walker
            BlockState state = Blocks.FROSTED_ICE.defaultBlockState();
            if (world.getBlockState(mutable).is(Blocks.WATER) && state.canSurvive(world, mutable) &&
                    world.isUnobstructed(state, mutable, CollisionContext.empty()) &&
                    !EventHooks.onBlockPlace(player, BlockSnapshot.create(world.dimension(), world, mutable), Direction.UP)) {
                addExperience(tool, xp);
            }
            return false;
        });
    }

    private void handleWalkerFire(IToolStackView tool, ServerPlayer player, ModifierEntry entry, FireWalkerModule module,
                                  int xp) {
        //code based on ArmorWalkRadiusModule.onWalk and FireWalkerModule.walkOn
        handleWalker(tool, player, entry, module, pos -> {
            if (BaseFireBlock.canBePlacedAt(player.level(), pos, player.getDirection())) {
                addExperience(tool, xp);
            }
            return false;
        });
    }

    private void handleWalkerGlowing(IToolStackView tool, ServerPlayer player, ModifierEntry entry,
                                            GlowWalkerModule module, int xp) {
        //code based on ArmorWalkRadiusModule.onWalk and GlowWalkerModule.walkOn
        Level world = player.level();
        handleWalker(tool, player, entry, module, pos -> {
            if (world.isEmptyBlock(pos) && world.getBrightness(LightLayer.BLOCK, pos) < module.minLight()) {
                if (canPlaceGlow(world, pos, Direction.DOWN)) {
                    addExperience(tool, xp);
                    return true;
                }
            }
            return false;
        });
    }

    private void handleWalker(IToolStackView tool, ServerPlayer player, ModifierEntry entry,
                              ArmorWalkRadiusModule<?> module, Function<BlockPos, Boolean> walkOn) {
        float trueRadius = getWalkerTrueRadius(tool, entry, module);
        int radius = Mth.floor(trueRadius);
        Vec3 posVec = player.position();
        BlockPos center = BlockPos.containing(posVec.x, posVec.y + 0.5, posVec.z);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            if (pos.closerToCenterThan(player.position(), trueRadius)) {
                boolean doBreak = walkOn.apply(pos);
                if (doBreak) {
                    return;
                }
            }
        }
    }

    private void handleGlowing(IToolStackView tool, UseOnContext context) {
        Direction face = context.getClickedFace();
        BlockPos pos = context.getClickedPos().relative(face);
        if (canPlaceGlow(context.getLevel(), pos, face.getOpposite())) {
            addExperience(tool, 1 + Config.bonusGlowingXp.get());
        }
    }

    private static void handleFirestarter(IToolStackView tool, UseOnContext context) {
        //code based on PlaceFireModule::afterBlockUse
        Level world = context.getLevel();
        UseOnContext targetContext = context;
        BlockPos pos = context.getClickedPos();
        Direction sideHit = context.getClickedFace();
        BlockState state = world.getBlockState(pos);

        boolean targetingFire = false;
        if (state.is(BlockTags.FIRE)) {
            pos = pos.relative(sideHit.getOpposite());
            targetContext = Util.offset(context, pos);
            targetingFire = true;
        }

        int range = tool.getVolatileData().getInt(IModifiable.EXPANDED);
        Iterable<BlockPos> targets = Collections.emptyList();
        if (range > 0) {
            targets = CircleAOEIterator.calculate(tool, targetContext, 1 + range,
                    true, AreaOfEffectIterator.AOEMatchType.TRANSFORM);
        }

        Direction horizontalFacing = context.getHorizontalDirection();
        if (!targetingFire && canIgnite(world, pos, state, sideHit, horizontalFacing)) {
            addExperience(tool, 1 + Config.bonusFirestarterXp.get());
            return;
        }
        for (BlockPos target : targets) {
            if (canIgnite(world, target, world.getBlockState(target), sideHit, horizontalFacing)) {
                addExperience(tool, 1 + Config.bonusFirestarterXp.get());
            }
        }
    }
    private void handleBrushing(IToolStackView tool, LivingEntity entity, int timeLeft, ServerPlayer player, ModifierEntry activeModifier) {
        //code based on BrushModule.onUsingTick
        HitResult hit = calculateHitResult(entity);
        if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult blockHit) {
            if ((activeModifier.getHook(ModifierHooks.GENERAL_INTERACT).getUseDuration(tool, activeModifier) - timeLeft + 1) % 10 == 5) {
                Level level = entity.level();
                BlockState state = level.getBlockState(blockHit.getBlockPos());
                InteractionHand hand = entity.getUsedItemHand();

                // we can only check if block is brushable
                if (isBrushable(blockHit, level)) {
                    addExperience(tool, 1 + Config.bonusBrushingXp.get());
                }

                // brush AOE blocks
                UseOnContext context = new UseOnContext(player, hand, blockHit);
                for (BlockPos extraPos : tool.getDefinition().getHook(ToolHooks.AOE_ITERATOR)
                        .getBlocks(tool, context, state, AreaOfEffectIterator.AOEMatchType.TRANSFORM)) {
                    if (isBrushable(Util.offset(blockHit, extraPos), level)) {
                        addExperience(tool, 1 + Config.bonusBrushingXp.get());
                    }
                }
            }
        }
    }

    private void handleSpilling(IToolStackView tool, ModifierEntry spilling, LivingEntity attacker,
                                Player playerAttacker, Entity target, LivingEntity livingTarget,
                                Projectile projectile) {
        if (spilling == ModifierEntry.EMPTY) {
            return;
        }

        MeleeHitModifierHook hook = spilling.getModifier().getHook(ModifierHooks.MELEE_HIT);
        if (hook instanceof SpillingModule spillingModule && spillingModule.condition().matches(tool, spilling)) {
            FluidStack fluid = TANK_HELPER.getFluid(tool);
            if (!fluid.isEmpty()) {
                FluidEffects recipe = FluidEffectManager.INSTANCE.find(fluid.getFluid());
                if (recipe.hasEntityEffects()) {
                    int consumed = recipe.applyToEntity(fluid, spillingModule.level().compute(spilling.getEffectiveLevel()),
                            FluidEffectContext.builder(attacker.level())
                                    .user(attacker, playerAttacker)
                                    .projectile(projectile)
                                    .target(target, livingTarget),
                            IFluidHandler.FluidAction.SIMULATE);
                    if (consumed > 0) {
                        addExperience(tool, 1 + Config.bonusSpillingXp.get());
                    }
                }
            }
        }
    }

    private void handleEntitySplashing(IToolStackView tool, Player player, Entity target, ModifierEntry splashing) {
        //code based on SplashingModule.beforeEntityUse
        EntityInteractionModifierHook hook = splashing.getModifier().getHook(ModifierHooks.ENTITY_INTERACT);
        if (!(hook instanceof SplashingModule splashingModule)) {
            return;
        }

        FluidStack fluid = TANK_HELPER.getFluid(tool);
        if (!fluid.isEmpty()) {
            FluidEffects recipe = FluidEffectManager.INSTANCE.find(fluid.getFluid());
            if (recipe.hasEntityEffects()) {
                Level world = player.level();
                float level = splashingModule.strength().compute(splashing);
                int consumed = recipe.applyToEntity(fluid, level, FluidEffectContext.builder(world).user(player).target(target), IFluidHandler.FluidAction.SIMULATE);
                if (consumed > 0) {
                    addExperience(tool, 1 + Config.bonusSplashingXp.get());
                    fluid.shrink(consumed);
                }
                // AoE
                if (!fluid.isEmpty()) {
                    float range = 1 + tool.getVolatileData().getInt(IModifiable.EXPANDED);
                    float rangeSq = range * range;
                    for (Entity aoeTarget : world.getEntitiesOfClass(Entity.class, target.getBoundingBox().inflate(range, 0.25, range))) {
                        if (aoeTarget != player && aoeTarget != target && !(aoeTarget instanceof ArmorStand stand && stand.isMarker()) &&
                                target.distanceToSqr(aoeTarget) < rangeSq && (Config.enablePvp.get() || !(aoeTarget instanceof Player))) {
                            consumed = recipe.applyToEntity(fluid, level, FluidEffectContext.builder(world).user(player).target(aoeTarget), IFluidHandler.FluidAction.SIMULATE);
                            if (consumed > 0) {
                                addExperience(tool, 1 + Config.bonusSplashingXp.get());
                                fluid.shrink(consumed);
                                if (fluid.isEmpty()) {
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void handleBlockSplashing(IToolStackView tool, UseOnContext context, ModifierEntry splashing) {
        //code based on SplashingModule.afterBlockUse
        EntityInteractionModifierHook hook = splashing.getModifier().getHook(ModifierHooks.ENTITY_INTERACT);
        if (!(hook instanceof SplashingModule splashingModule)) {
            return;
        }

        FluidStack fluid = TANK_HELPER.getFluid(tool);
        if (!fluid.isEmpty()) {
            FluidEffects recipe = FluidEffectManager.INSTANCE.find(fluid.getFluid());
            if (recipe.hasBlockEffects()) {
                Level world = context.getLevel();
                Player player = context.getPlayer();

                float level = splashingModule.strength().compute(splashing);
                BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
                        context.getClickedPos(), context.isInside()
                );
                BlockState state = world.getBlockState(hit.getBlockPos());
                int consumed = recipe.applyToBlock(fluid, level,
                        FluidEffectContext.builder(world)
                                .user(player)
                                .block(hit),
                        IFluidHandler.FluidAction.EXECUTE);
                if (consumed > 0) {
                    addExperience(tool, 1 + Config.bonusSplashingXp.get());
                    fluid.shrink(consumed);
                }

                // AoE
                if (!fluid.isEmpty()) {
                    for (BlockPos offset : tool.getHook(ToolHooks.AOE_ITERATOR)
                            .getBlocks(tool, context, state, AreaOfEffectIterator.AOEMatchType.TRANSFORM)) {
                        BlockHitResult offsetHit = Util.offset(hit, offset);
                        consumed = recipe.applyToBlock(fluid, level,
                                FluidEffectContext.builder(world)
                                        .user(player)
                                        .block(offsetHit),
                                IFluidHandler.FluidAction.EXECUTE);
                        if (consumed > 0) {
                            addExperience(tool, 1 + Config.bonusSplashingXp.get());
                            fluid.shrink(consumed);
                            if (fluid.isEmpty()) {
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private void handleToolSlurping(IToolStackView tool, int useTime, ServerPlayer player,
                                    ModifierEntry slurping) {
        int duration = slurping.getHook(ModifierHooks.GENERAL_INTERACT).getUseDuration(tool, slurping);
        if (useTime == duration) {
            if (canSlurp(tool, player, slurping)) {
                addExperience(tool, 1 + Config.bonusSlurpingXp.get());
            }
        }
    }

    private void handleArmorSlurping(IToolStackView tool, ServerPlayer player, ModifierEntry slurping) {
        if (tool.hasTag(TinkerTags.Items.WORN_ARMOR)) {
            int finishTime = tool.getPersistentData().getInt(ModifierIds.slurping);
            if (finishTime > 0 && finishTime - player.tickCount < 0) {
                if (canSlurp(tool, player, slurping)) {
                    addExperience(tool, 1 + Config.bonusSlurpingXp.get());
                }
            }
        }
    }

    private static void handleTargetMelting(IToolStackView tool, LivingEntity target) {
        if (target == null) {
            return;
        }
        EntityMeltingRecipe recipe = EntityMeltingRecipeCache.findRecipe(target.level().getRecipeManager(), target.getType());
        FluidStack output;
        if (recipe != null) {
            output = recipe.getOutput(target);
        } else {
            output = EntityMeltingModule.getDefaultFluid();
        }
        FluidStack fluid = TANK_HELPER.getFluid(tool);
        if (fluid.isEmpty() || fluid.isFluidEqual(output)) {
            addExperience(tool, 1 + Config.bonusMeltingXp.get());
        }
    }

    private void handleLootMelting(IToolStackView tool, List<ItemStack> generatedLoot, LootContext context, ModifierEntry melting) {
        FluidStack current = TANK_HELPER.getFluid(tool);
        int capacity = TANK_HELPER.getCapacity(tool);
        if (current.getAmount() >= capacity) {
            return;
        }

        boolean forceMelt = tool.getVolatileData().getBoolean(MeltingModule.FORCE_MELTING);
        if (forceMelt && context.hasParam(LootContextParams.BLOCK_STATE)) {
            BlockState state = context.getParam(LootContextParams.BLOCK_STATE);
            forceMelt = tool.getHook(ToolHooks.IS_EFFECTIVE).isToolEffective(tool, state);
        }

        Level world = context.getLevel();
        for (ItemStack stack : generatedLoot) {
            FluidStack output = getMeltItemResult(melting, stack, world);
            if (!output.isEmpty() && (current.isEmpty() || current.isFluidEqual(output))) {
                if (forceMelt) {
                    addExperience(tool, 1 + Config.bonusMeltingXp.get());
                } else {
                    int maxCopies = Math.min((capacity - current.getAmount()) / output.getAmount(), stack.getCount());
                    if (maxCopies <= 0) {
                        continue;
                    }
                    addExperience(tool, 1 + Config.bonusMeltingXp.get());
                }
            } else if (forceMelt) {
                addExperience(tool, 1 + Config.bonusMeltingXp.get());
            }
        }
    }

    private void handleBucketing(IToolStackView tool, UseOnContext context, ModifierEntry bucketing) {
        BlockInteractionModifierHook hook = bucketing.getModifier().getHook(ModifierHooks.BLOCK_INTERACT);
        BucketModule bucketModule;
        if (hook instanceof BucketModule bucketModule1) {
            bucketModule = bucketModule1;
        } else if (hook instanceof BlockInteractionModifierHook.FirstMerger merger) {
            bucketModule = merger.modules().stream()
                    .filter(BucketModule.class::isInstance)
                    .map(BucketModule.class::cast)
                    .findFirst().orElse(null);
            if (bucketModule == null) {
                return;
            }
        } else {
            return;
        }

        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return;
        }
        FluidStack fluidStack = TANK_HELPER.getFluid(tool);
        if (fluidStack.getAmount() < FluidType.BUCKET_VOLUME) {
            return;
        }
        Fluid fluid = fluidStack.getFluid();
        if (!bucketModule.fluids().matches(fluid) || !(fluid instanceof FlowingFluid)) {
            return;
        }

        if (canPlaceBucketFluid(context, player, fluidStack)) {
            addExperience(tool, 1 + Config.bonusBucketingXp.get());
        }
    }
}
