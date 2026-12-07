package net.blay09.mods.littlejoys.command;

import com.mojang.brigadier.CommandDispatcher;
import net.blay09.mods.balm.commands.BalmCommands;
import net.blay09.mods.littlejoys.LittleJoys;
import net.blay09.mods.littlejoys.blessing.BlessingManager;
import net.blay09.mods.littlejoys.blessing.Blessings;
import net.blay09.mods.littlejoys.handler.*;
import net.blay09.mods.littlejoys.registry.ModDynamicRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permissions;

public class LittleJoysCommand {

    private static final Identifier PERMISSION_LITTLEJOYS_DIGSPOT = LittleJoys.id("command.littlejoys.digspot");
    private static final Identifier PERMISSION_LITTLEJOYS_FISHINGSPOT = LittleJoys.id("command.littlejoys.fishingspot");
    private static final Identifier PERMISSION_LITTLEJOYS_GOLDRUSH = LittleJoys.id("command.littlejoys.goldrush");
    private static final Identifier PERMISSION_LITTLEJOYS_DROPRUSH = LittleJoys.id("command.littlejoys.droprush");
    private static final Identifier PERMISSION_LITTLEJOYS_FALLENSTAR = LittleJoys.id("command.littlejoys.fallenstar");
    private static final Identifier PERMISSION_LITTLEJOYS_BLESSING = LittleJoys.id("command.littlejoys.blessing");

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        BalmCommands.registerPermission(PERMISSION_LITTLEJOYS_DIGSPOT, Permissions.COMMANDS_GAMEMASTER);
        BalmCommands.registerPermission(PERMISSION_LITTLEJOYS_FISHINGSPOT, Permissions.COMMANDS_GAMEMASTER);
        BalmCommands.registerPermission(PERMISSION_LITTLEJOYS_GOLDRUSH, Permissions.COMMANDS_GAMEMASTER);
        BalmCommands.registerPermission(PERMISSION_LITTLEJOYS_DROPRUSH, Permissions.COMMANDS_GAMEMASTER);
        BalmCommands.registerPermission(PERMISSION_LITTLEJOYS_FALLENSTAR, Permissions.COMMANDS_GAMEMASTER);
        BalmCommands.registerPermission(PERMISSION_LITTLEJOYS_BLESSING, Permissions.COMMANDS_GAMEMASTER);

        dispatcher.register(Commands.literal("littlejoys")
                .then(Commands.literal("blessing")
                        // TODO .requires(BalmCommands.requirePermission(PERMISSION_LITTLEJOYS_BLESSING))
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("blessing", ResourceArgument.resource(Blessings.REGISTRY_KEY))
                                        .executes(context -> {
                                            final var player = EntityArgument.getPlayer(context, "player");
                                            final var blessing = ResourceArgument.getResource(context, "blessing", Blessings.REGISTRY_KEY);
                                            BlessingManager.applyBlessing(player, blessing.value());
                                            context.getSource().sendSuccess(() -> Component.translatable("commands.littlejoys.blessing.success",
                                                    Component.literal("[")
                                                            .append(Component.translatable(blessing.value().effect().unwrapKey().orElseThrow().identifier().toLanguageKey("effect")))
                                                            .append("]")
                                                            .withStyle(ChatFormatting.BOLD),
                                                    player.getDisplayName()), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("fallenstar")
                        // TODO .requires(BalmCommands.requirePermission(PERMISSION_LITTLEJOYS_FALLENSTAR))
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .executes(context -> {
                            final var level = context.getSource().getLevel();
                            final var player = context.getSource().getPlayerOrException();
                            return FallenStarHandler.startFallingStar(level, player) ? 1 : 0;
                        })
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> {
                                    final var player = EntityArgument.getPlayer(context, "player");
                                    return FallenStarHandler.startFallingStar(player.level(), player) ? 1 : 0;
                                }))
                        .then(Commands.argument("position", BlockPosArgument.blockPos())
                                .executes(context -> {
                                    final var level = context.getSource().getLevel();
                                    final var pos = BlockPosArgument.getBlockPos(context, "position");
                                    FallenStarHandler.startFallingStar(level, pos);
                                    return 1;
                                })))
                .then(Commands.literal("digspot")
                        // TODO .requires(BalmCommands.requirePermission(PERMISSION_LITTLEJOYS_DIGSPOT))
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("position", BlockPosArgument.blockPos())
                                .executes(context -> {
                                    final var level = context.getSource().getLevel();
                                    final var player = context.getSource().getPlayerOrException();
                                    final var pos = BlockPosArgument.getBlockPos(context, "position");
                                    return DigSpotHandler.createDigSpot(level, pos, player) ? 1 : 0;
                                })
                                .then(Commands.argument("event", ResourceArgument.resource(ModDynamicRegistries.DIG_SPOT))
                                        .executes(context -> {
                                            final var level = context.getSource().getLevel();
                                            final var pos = BlockPosArgument.getBlockPos(context, "position");
                                            final var event = ResourceArgument.getResource(context, "event", ModDynamicRegistries.DIG_SPOT);
                                            DigSpotHandler.createDigSpot(level, pos, event);
                                            return 1;
                                        }))))
                .then(Commands.literal("fishingspot")
                        // TODO .requires(BalmCommands.requirePermission(PERMISSION_LITTLEJOYS_FISHINGSPOT))
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("position", BlockPosArgument.blockPos())
                                .executes(context -> {
                                    final var level = context.getSource().getLevel();
                                    final var player = context.getSource().getPlayerOrException();
                                    final var pos = BlockPosArgument.getBlockPos(context, "position");
                                    return FishingSpotHandler.createFishingSpot(level, pos, player) ? 1 : 0;
                                })
                                .then(Commands.argument("event", ResourceArgument.resource(ModDynamicRegistries.FISHING_SPOT))
                                        .executes(context -> {
                                            final var level = context.getSource().getLevel();
                                            final var pos = BlockPosArgument.getBlockPos(context, "position");
                                            final var event = ResourceArgument.getResource(context, "event", ModDynamicRegistries.FISHING_SPOT);
                                            FishingSpotHandler.createFishingSpot(level, pos, event);
                                            return 1;
                                        }))))
                .then(Commands.literal("goldrush")
                        // TODO .requires(BalmCommands.requirePermission(PERMISSION_LITTLEJOYS_GOLDRUSH))
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("position", BlockPosArgument.blockPos())
                                .executes(context -> {
                                    final var level = context.getSource().getLevel();
                                    final var player = context.getSource().getPlayerOrException();
                                    final var pos = BlockPosArgument.getBlockPos(context, "position");
                                    GoldRushHandler.startGoldRush(level, pos, level.getBlockState(pos), player);
                                    return 1;
                                })
                                .then(Commands.argument("event", ResourceArgument.resource(ModDynamicRegistries.GOLD_RUSH))
                                        .executes(context -> {
                                            final var level = context.getSource().getLevel();
                                            final var player = context.getSource().getPlayerOrException();
                                            final var pos = BlockPosArgument.getBlockPos(context, "position");
                                            final var event = ResourceArgument.getResource(context, "event", ModDynamicRegistries.GOLD_RUSH);
                                            GoldRushHandler.startGoldRush(level, pos, level.getBlockState(pos), player, event);
                                            return 1;
                                        }))))
                .then(Commands.literal("droprush")
                        // TODO .requires(BalmCommands.requirePermission(PERMISSION_LITTLEJOYS_DROPRUSH))
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("position", BlockPosArgument.blockPos())
                                .executes(context -> {
                                    final var level = context.getSource().getLevel();
                                    final var player = context.getSource().getPlayerOrException();
                                    final var pos = BlockPosArgument.getBlockPos(context, "position");
                                    DropRushHandler.startDropRush(level, pos, level.getBlockState(pos), player);
                                    return 0;
                                }).then(Commands.argument("event", ResourceArgument.resource(ModDynamicRegistries.DROP_RUSH))
                                        .executes(context -> {
                                            final var level = context.getSource().getLevel();
                                            final var player = context.getSource().getPlayerOrException();
                                            final var pos = BlockPosArgument.getBlockPos(context, "position");
                                            final var event = ResourceArgument.getResource(context, "event", ModDynamicRegistries.DROP_RUSH);
                                            DropRushHandler.startDropRush(level, pos, player, event);
                                            return 1;
                                        }))))
        );
    }
}
