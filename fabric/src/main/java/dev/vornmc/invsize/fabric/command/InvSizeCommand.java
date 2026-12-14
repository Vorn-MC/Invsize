package dev.vornmc.invsize.fabric.command;

import dev.vornmc.invsize.shared.InvSizeCore;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.vornmc.invsize.core.WarningLevel;
import dev.vornmc.invsize.fabric.InvSizeFabric;
import dev.vornmc.invsize.fabric.api.InventorySizeApi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class InvSizeCommand {

    private InvSizeCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("invsize")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("get")
                        .executes(context -> get(context, context.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(context -> get(context, EntityArgument.getPlayer(context, "target")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("rows", IntegerArgumentType.integer(0, 64))
                                        .executes(InvSizeCommand::set))))
                .then(Commands.literal("add")
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("rows", IntegerArgumentType.integer(-64, 64))
                                        .executes(InvSizeCommand::add))))
                .then(Commands.literal("flag")
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("flag", StringArgumentType.word())
                                        .executes(context -> flag(context, true))
                                        .then(Commands.argument("value", BoolArgumentType.bool())
                                                .executes(context -> flag(context,
                                                        BoolArgumentType.getBool(context, "value")))))))
                .then(Commands.literal("info").executes(InvSizeCommand::info))
                .then(Commands.literal("reload").executes(InvSizeCommand::reload)));
    }

    private static int get(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        int rows = InventorySizeApi.rows(target);
        WarningLevel warning = InvSizeCore.warning(InvSizeFabric.SERVICE, rows);
        context.getSource().sendSuccess(() -> Component.literal(target.getGameProfile().getName()
                + ": " + rows + " rows (" + (rows * 9 + 9) + " slots), warning=" + warning), false);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        int rows = IntegerArgumentType.getInteger(context, "rows");
        int max = InvSizeFabric.CONFIG.maxRows();
        if (rows > max) {
            context.getSource().sendFailure(Component.literal(
                    "maxRows is " + max + "; set to " + max + " instead"));
            rows = max;
        }
        InventorySizeApi.setRows(target, rows);
        context.getSource().sendSuccess(() -> Component.literal("Set " + target.getGameProfile().getName()
                + " to " + InventorySizeApi.rows(target) + " rows"), true);
        return 1;
    }

    private static int add(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        int delta = IntegerArgumentType.getInteger(context, "rows");
        int granted;
        if (delta >= 0) {
            granted = InventorySizeApi.addRows(target, delta);
        } else {
            InventorySizeApi.setRows(target, InventorySizeApi.rows(target) + delta);
            granted = delta;
        }
        int applied = granted;
        context.getSource().sendSuccess(() -> Component.literal("Changed " + target.getGameProfile().getName()
                + " by " + applied + " rows, now " + InventorySizeApi.rows(target)), true);
        return 1;
    }

    private static int flag(CommandContext<CommandSourceStack> context, boolean value) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        String flag = StringArgumentType.getString(context, "flag");
        if (value) {
            InventorySizeApi.grantFlag(target, flag);
        } else {
            InventorySizeApi.revokeFlag(target, flag);
        }
        context.getSource().sendSuccess(() -> Component.literal(
                (value ? "Set flag " : "Cleared flag ") + flag + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        var config = InvSizeFabric.CONFIG;
        context.getSource().sendSuccess(() -> Component.literal(
                "mode=" + config.mode()
                        + " baseRows=" + config.baseRows()
                        + " maxRows=" + config.maxRows()
                        + " warnRows=" + config.warnRows()
                        + " loudWarnRows=" + config.loudWarnRows()
                        + " shrinkPolicy=" + config.shrinkPolicy()
                        + " rules=" + InvSizeCore.rules(InvSizeFabric.SERVICE).rules().size()), false);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        InvSizeFabric.loadConfig();
        InvSizeFabric.rebuildService();
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            InvSizeFabric.refresh(player, true);
        }
        context.getSource().sendSuccess(() -> Component.literal("Inventory Size config reloaded"), true);
        return 1;
    }
}
