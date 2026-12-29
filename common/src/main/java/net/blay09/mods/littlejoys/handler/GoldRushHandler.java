package net.blay09.mods.littlejoys.handler;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.BreakBlockEvent;
import net.blay09.mods.balm.api.event.TickPhase;
import net.blay09.mods.balm.api.event.TickType;
import net.blay09.mods.littlejoys.LittleJoysConfig;
import net.blay09.mods.littlejoys.api.event.GoldRushBlockBreakDrops;
import net.blay09.mods.littlejoys.api.event.GoldRushEnded;
import net.blay09.mods.littlejoys.api.event.GoldRushStarting;
import net.blay09.mods.littlejoys.network.protocol.ClientboundGoldRushPacket;
import net.blay09.mods.littlejoys.recipe.GoldRushRecipe;
import net.blay09.mods.littlejoys.recipe.ModRecipeTypes;
import net.blay09.mods.littlejoys.recipe.condition.EventContextImpl;
import net.blay09.mods.littlejoys.stats.ModStats;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GoldRushHandler {
    private static final RandomSource random = RandomSource.create();

    private static final Table<ResourceKey<Level>, BlockPos, GoldRushInstance> activeGoldRushes = HashBasedTable.create();

    public static void initialize() {
        Balm.getEvents().onEvent(BreakBlockEvent.class, event -> {
            if (event.getPlayer().getAbilities().instabuild) {
                return;
            }

            if (Balm.getHooks().isFakePlayer(event.getPlayer())) {
                return;
            }

            if (EnchantmentHelper.hasSilkTouch(event.getPlayer().getMainHandItem())) {
                return;
            }

            final var level = event.getLevel();
            final var player = event.getPlayer();
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return;
            }

            var activeGoldRush = activeGoldRushes.get(level.dimension(), event.getPos());
            if (activeGoldRush == null) {
                activeGoldRush = rollForGoldRush(serverLevel, event.getPos(), event.getState(), serverPlayer).orElse(null);
            }
            if (activeGoldRush != null) {
                if (activeGoldRush.getDropCooldownTicks() <= 0) {
                    final var pos = activeGoldRush.getPos();
                    final var state = level.getBlockState(pos);
                    final List<ItemStack> drops;
                    final var lootTableId = activeGoldRush.getLootTable();
                    if (lootTableId != BuiltInLootTables.EMPTY && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
                        final var lootParams = new LootParams.Builder(serverLevel)
                                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                                .withParameter(LootContextParams.THIS_ENTITY, serverPlayer)
                                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos))
                                .withParameter(LootContextParams.BLOCK_STATE, state)
                                .create(LootContextParamSets.BLOCK);
                        final var lootTable = serverLevel.getServer().getLootData().getLootTable(lootTableId);
                        drops = lootTable.getRandomItems(lootParams);
                    } else {
                        drops = new ArrayList<>();
                    }

                    final var dropsEvent = new GoldRushBlockBreakDrops(serverLevel, pos, state, serverPlayer, drops);
                    Balm.getEvents().fireEvent(dropsEvent);
                    if (!dropsEvent.isCanceled()) {
                        drops.forEach(itemStack -> Block.popResource(level, pos, itemStack));
                    }
                    activeGoldRush.setDropCooldownTicks(activeGoldRush.getTicksPerDrop());
                }
                event.setCanceled(true);
            }
        });

        Balm.getEvents().onTickEvent(TickType.ServerLevel, TickPhase.Start, level -> {
            final var rushes = activeGoldRushes.row(level.dimension());
            if (rushes.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
                return;
            }

            final var expired = new ArrayList<GoldRushInstance>();
            for (final var goldRush : rushes.values()) {
                goldRush.setTicksPassed(goldRush.getTicksPassed() + 1);
                goldRush.setDropCooldownTicks(goldRush.getDropCooldownTicks() - 1);
                if (goldRush.getTicksPassed() >= goldRush.getMaxTicks()) {
                    expired.add(goldRush);
                }
            }

            for (final var goldRush : expired) {
                if (rushes.remove(goldRush.getPos(), goldRush)) {
                    if (level.getBlockState(goldRush.getPos()).equals(goldRush.getInitialState())) {
                        level.destroyBlock(goldRush.getPos(), true, goldRush.getPlayer());
                    }
                    notifyGoldRushEnded(serverLevel, goldRush);
                }
            }
        });
    }

    private static void notifyGoldRushEnded(ServerLevel level, GoldRushInstance goldRush) {
        Balm.getNetworking().sendToAll(level.getServer(), new ClientboundGoldRushPacket(goldRush.getPos(), false));
        Balm.getEvents().fireEvent(new GoldRushEnded(level, goldRush.getPos(), goldRush.getInitialState(), goldRush.getPlayer()));
    }

    public static Optional<GoldRushInstance> rollForGoldRush(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return rollRecipe(level, pos, state, player, false).flatMap(recipe -> startGoldRush(level, pos, state, player, recipe));
    }

    public static boolean isInGoldRush(ServerLevel level, BlockPos pos) {
        return activeGoldRushes.contains(level.dimension(), pos);
    }

    public static Optional<GoldRushInstance> startGoldRush(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return rollRecipe(level, pos, state, player, true).flatMap(recipe -> startGoldRush(level, pos, state, player, recipe));
    }

    public static Optional<GoldRushInstance> startGoldRush(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, GoldRushRecipe recipe) {
        final var started = new GoldRushStarting(level, pos, state, player);
        Balm.getEvents().fireEvent(started);
        if (started.isCanceled()) {
            return Optional.empty();
        }

        final var previous = activeGoldRushes.remove(level.dimension(), pos);
        if (previous != null) {
            notifyGoldRushEnded(level, previous);
        }

        final var activeGoldRush = new GoldRushInstance(pos,
                state,
                recipe.lootTable(),
                (int) Math.floor(20 * recipe.seconds()),
                recipe.maxDropsPerSecond() == -1 ? 0 : (int) Math.floor(20 / recipe.maxDropsPerSecond()),
                player);
        Balm.getNetworking().sendToTracking(level, pos, new ClientboundGoldRushPacket(pos, true));
        player.awardStat(ModStats.goldRushesTriggered);
        activeGoldRushes.put(level.dimension(), pos, activeGoldRush);
        return Optional.of(activeGoldRush);
    }

    private static Optional<GoldRushRecipe> rollRecipe(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, boolean force) {
        final var recipeManager = level.getRecipeManager();
        final var recipes = recipeManager.getAllRecipesFor(ModRecipeTypes.goldRushRecipeType);
        final var candidates = new ArrayList<GoldRushRecipe>();
        final var baseChance = LittleJoysConfig.getActive().goldRush.baseChance;
        final var roll = random.nextFloat();
        for (final var recipe : recipes) {
            if (isValidRecipeFor(recipe, level, pos, state, player) && (force || roll <= baseChance * recipe.chanceMultiplier())) {
                candidates.add(recipe);
            }
        }
        return WeightedRandom.getRandomItem(random, candidates);
    }

    private static boolean isValidRecipeFor(GoldRushRecipe recipe, ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        final var context = new EventContextImpl(level, pos, state, player);
        return recipe.eventCondition().test(context);
    }
}
