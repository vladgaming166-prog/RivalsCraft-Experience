package com.rivalscraft.experience.match;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.rivalscraft.experience.inventory.LoadoutManager;
import com.rivalscraft.experience.inventory.PrimaryChoice;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class MatchCommands {
    private MatchCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rivalscraft")
                .then(Commands.literal("match")
                        .then(Commands.literal("start")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player1", EntityArgument.player())
                                        .then(Commands.argument("player2", EntityArgument.player())
                                                .executes(ctx -> {
                                                    ServerPlayer a = EntityArgument.getPlayer(ctx, "player1");
                                                    ServerPlayer b = EntityArgument.getPlayer(ctx, "player2");
                                                    if (!MatchManager.start(a, b)) {
                                                        ctx.getSource().sendFailure(Component.literal("Could not start match."));
                                                        return 0;
                                                    }
                                                    return 1;
                                                }))))
                        .then(Commands.literal("end")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    MatchManager.end(ctx.getSource().getServer(), true);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.rivalscraft.match.ended"), true);
                                    return 1;
                                }))
                        .then(Commands.literal("leave")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    MatchManager.handleDisconnect(player);
                                    return 1;
                                })))
                .then(Commands.literal("primary")
                        .then(Commands.argument("weapon", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    b.suggest("assault");
                                    b.suggest("sniper");
                                    return b.buildFuture();
                                })
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String weapon = StringArgumentType.getString(ctx, "weapon");
                                    PrimaryChoice choice = PrimaryChoice.from(weapon);
                                    LoadoutManager.setPrimary(player, choice);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Primary set to " + choice.kind().id()), false);
                                    return 1;
                                })))
                .then(Commands.literal("join")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            LoadoutManager.stashAndEnter(player);
                            ctx.getSource().sendSuccess(() -> Component.literal("Entered RivalsCraft loadout (practice). Use /rivalscraft match start for a scored 1v1."), false);
                            return 1;
                        }))
                .then(Commands.literal("practice")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (LoadoutManager.isInMatch(player)) {
                                LoadoutManager.restoreAndLeave(player);
                                ctx.getSource().sendSuccess(() -> Component.literal("Left RivalsCraft practice."), false);
                            } else {
                                LoadoutManager.stashAndEnter(player);
                                ctx.getSource().sendSuccess(() -> Component.literal("Entered RivalsCraft practice loadout."), false);
                            }
                            return 1;
                        }))
        );
    }
}
