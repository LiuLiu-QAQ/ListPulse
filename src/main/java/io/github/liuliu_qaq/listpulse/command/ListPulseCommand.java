package io.github.liuliu_qaq.listpulse.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.liuliu_qaq.listpulse.ListPulseMod;
import io.github.liuliu_qaq.listpulse.admin.ListPulseAdminStore;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardDisplayService;
import io.github.liuliu_qaq.listpulse.leaderboard.ListPulseLeaderboardSettings;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardSavedData;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardService;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardType;
import io.github.liuliu_qaq.listpulse.metrics.ServerMetrics;
import io.github.liuliu_qaq.listpulse.ping.PingService;
import io.github.liuliu_qaq.listpulse.player.ListPulsePlayerStore;
import io.github.liuliu_qaq.listpulse.tab.TabFooterFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class ListPulseCommand {
    private ListPulseCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("listpulse")
                .executes(context -> publicMenu(context.getSource()))
                .then(Commands.literal("status")
                        .executes(context -> status(context.getSource())))
                .then(Commands.literal("menu")
                        .executes(context -> publicMenu(context.getSource()))
                        .then(Commands.literal("close")
                                .executes(context -> closeMenu(context.getSource()))))
                .then(Commands.literal("admin:menu")
                        .requires(ListPulseCommand::isAdmin)
                        .executes(context -> adminMenu(context.getSource())))
                .then(Commands.literal("admin:addwhitelist")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(context -> addWhitelist(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player")
                                ))))
                .then(Commands.literal("admin:removewhitelist")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(context -> removeWhitelist(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player")
                                ))))
                .then(Commands.literal("admin:reset")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("board", StringArgumentType.word())
                                        .executes(context -> resetPlayerBoard(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "player"),
                                                StringArgumentType.getString(context, "board")
                                        )))))
                .then(Commands.literal("admin:resetall")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(context -> resetPlayerAll(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player")
                                ))))
                .then(Commands.literal("admin:resetboard")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.argument("board", StringArgumentType.word())
                                .executes(context -> resetBoard(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "board")
                                ))))
                .then(Commands.literal("admin:totem")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.literal("on")
                                .executes(context -> totem(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> totem(context.getSource(), false))))
                .then(Commands.literal("board")
                        .then(Commands.literal("on")
                                .executes(context -> board(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> board(context.getSource(), false))))
                .then(Commands.literal("view")
                        .then(Commands.argument("board", StringArgumentType.word())
                                .executes(context -> view(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "board")
                                ))))
                .then(Commands.literal("ranks")
                        .then(Commands.literal("on")
                                .executes(context -> ranks(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> ranks(context.getSource(), false))))
                .then(Commands.literal("footer")
                        .then(Commands.literal("on")
                                .executes(context -> footer(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> footer(context.getSource(), false))))
                .then(Commands.literal("ping")
                        .then(Commands.literal("on")
                                .executes(context -> ping(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> ping(context.getSource(), false))))
                .then(Commands.literal("reload")
                        .requires(ListPulseCommand::isAdmin)
                        .executes(context -> reload(context.getSource())))
        );
    }

    private static int status(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        ServerMetrics metrics = ServerMetrics.capture(server);
        ServerPlayer player = source.getPlayer();
        int ping = player == null ? 0 : player.latency;
        String text = TabFooterFormatter.format(
                ListPulseConfig.footerFormat,
                metrics,
                ping,
                false
        );
        source.sendSuccess(() -> Component.literal(text), false);

        if (player != null) {
            ListPulsePlayerStore.Preferences preferences = ListPulsePlayerStore.get(player);
            source.sendSuccess(
                    () -> Component.literal(
                                    "个人设置: 页脚=" + enabled(preferences.footerEnabled())
                                            + " | 榜单=" + titleFor(LeaderboardService.selected(player))
                                            + " | 排名=" + enabled(LeaderboardService.showRanks(player))
                                            + " | 显示=" + enabled(LeaderboardService.visible(player))
                                            + " | 主动Ping=" + enabled(preferences.activePingEnabled())
                            )
                            .withStyle(ChatFormatting.GRAY),
                    false
            );
        }
        return 1;
    }

    private static int publicMenu(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("ListPulse 个人菜单只能由玩家打开"));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal("ListPulse 个人菜单").withStyle(ChatFormatting.GOLD),
                false
        );
        source.sendSuccess(
                () -> Component.literal("玩家: " + player.getScoreboardName()).withStyle(ChatFormatting.GRAY),
                false
        );
        sendPersonalSettings(source, player);
        sendBoardButtons(source);

        MutableComponent actions = Component.empty()
                .append(button("状态", "/listpulse status", "查看当前指标"))
                .append(Component.literal(" "));
        if (isAdmin(source)) {
            actions.append(button("管理员菜单", "/listpulse admin:menu", "打开管理控制台"))
                    .append(Component.literal(" "));
        }
        actions.append(button("关闭", "/listpulse menu close", "关闭菜单"));
        source.sendSuccess(() -> actions, false);
        return 1;
    }

    private static int adminMenu(CommandSourceStack source) {
        if (!isAdmin(source)) {
            source.sendFailure(Component.literal("ListPulse 管理菜单无权限"));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal("ListPulse 管理菜单").withStyle(ChatFormatting.GOLD),
                false
        );
        ServerPlayer player = source.getPlayer();
        if (player != null) {
            sendPersonalSettings(source, player);
            sendBoardButtons(source);
        }

        MutableComponent actions = Component.empty()
                .append(button("状态", "/listpulse status", "查看当前指标"))
                .append(Component.literal(" "))
                .append(button("重载全局配置", "/listpulse reload", "重新读取公共配置，个人设置不受影响"));
        if (source.hasPermission(2)) {
            actions.append(Component.literal(" "))
                    .append(suggestButton("添加管理员", "/listpulse admin:addwhitelist ", "输入要加入白名单的玩家名"));
        }
        actions.append(Component.literal(" "))
                .append(button(
                        "图腾计入死亡: " + enabled(ListPulseConfig.includeTotemDeaths),
                        ListPulseConfig.includeTotemDeaths ? "/listpulse admin:totem off" : "/listpulse admin:totem on",
                        "切换图腾触发是否计入死亡榜"
                ))
                .append(Component.literal(" "))
                .append(suggestButton("重置玩家单项", "/listpulse admin:reset ", "格式: 玩家名 榜单ID"))
                .append(Component.literal(" "))
                .append(suggestButton("重置玩家全部", "/listpulse admin:resetall ", "输入玩家名"))
                .append(Component.literal(" "))
                .append(suggestButton("重置全服单项", "/listpulse admin:resetboard ", "输入榜单ID"));
        actions.append(Component.literal(" "))
                .append(button("个人菜单", "/listpulse menu", "打开个人设置"))
                .append(Component.literal(" "))
                .append(button("关闭", "/listpulse menu close", "关闭菜单"));
        source.sendSuccess(() -> actions, false);
        return 1;
    }

    private static void sendPersonalSettings(CommandSourceStack source, ServerPlayer player) {
        ListPulsePlayerStore.Preferences preferences = ListPulsePlayerStore.get(player);
        source.sendSuccess(
                () -> Component.empty()
                        .append(toggleButton("页脚", preferences.footerEnabled(),
                                "/listpulse footer on", "/listpulse footer off"))
                        .append(Component.literal("  "))
                        .append(toggleButton("榜单", LeaderboardService.visible(player),
                                "/listpulse board on", "/listpulse board off")),
                false
        );
        source.sendSuccess(
                () -> Component.empty()
                        .append(toggleButton("排名数字", LeaderboardService.showRanks(player),
                                "/listpulse ranks on", "/listpulse ranks off"))
                        .append(Component.literal("  "))
                        .append(toggleButton("主动Ping", preferences.activePingEnabled(),
                                "/listpulse ping on", "/listpulse ping off"))
                        .append(Component.literal("  "))
                        .append(Component.literal("修改后立即写入个人配置").withStyle(ChatFormatting.DARK_GRAY)),
                false
        );
    }

    private static void sendBoardButtons(CommandSourceStack source) {
        MutableComponent line = Component.empty();
        String totalTitle = ListPulseLeaderboardSettings.totalTitle();
        line.append(button(totalTitle, "/listpulse view total", "打开" + totalTitle));
        for (LeaderboardType type : LeaderboardType.playerBoards()) {
            line.append(Component.literal(" "))
                    .append(button(type.title(), "/listpulse view " + type.id(), "切换到 " + type.title()));
        }
        source.sendSuccess(() -> line, false);
    }

    private static Component toggleButton(String label, boolean enabled, String onCommand, String offCommand) {
        return Component.empty()
                .append(button(label + ": 开", onCommand, "开启 " + label))
                .append(Component.literal(" "))
                .append(button(label + ": 关", offCommand, "关闭 " + label))
                .append(Component.literal(" 当前: " + enabled(enabled)).withStyle(ChatFormatting.GRAY));
    }

    private static boolean isAdmin(CommandSourceStack source) {
        return source.hasPermission(2) || ListPulseAdminStore.isAdmin(source.getTextName());
    }

    private static int addWhitelist(CommandSourceStack source, String playerName) {
        boolean added = ListPulseAdminStore.add(playerName);
        source.sendSuccess(
                () -> Component.literal(added
                                ? "已将 " + playerName + " 加入 ListPulse 管理员名单"
                                : playerName + " 已在 ListPulse 管理员名单中")
                        .withStyle(added ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                true
        );
        return 1;
    }

    private static int removeWhitelist(CommandSourceStack source, String playerName) {
        boolean removed = ListPulseAdminStore.remove(playerName);
        source.sendSuccess(
                () -> Component.literal(removed
                                ? "已将 " + playerName + " 移出 ListPulse 管理员名单"
                                : playerName + " 不在 ListPulse 管理员名单中")
                        .withStyle(removed ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                true
        );
        return 1;
    }

    private static int closeMenu(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("ListPulse 菜单已关闭").withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int board(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }

        LeaderboardService.setVisible(player, enabled);
        LeaderboardDisplayService.refresh(player);
        source.sendSuccess(
                () -> Component.literal("你的 ListPulse 榜单" + (enabled ? "已开启" : "已关闭"))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                false
        );
        return 1;
    }

    private static int view(CommandSourceStack source, String boardId) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }
        LeaderboardType type = LeaderboardType.byId(boardId);
        if (!type.id().equalsIgnoreCase(boardId)) {
            source.sendFailure(Component.literal("未知榜单: " + boardId));
            return 0;
        }
        LeaderboardService.setSelected(player, type);
        LeaderboardDisplayService.refresh(player);
        source.sendSuccess(
                () -> Component.literal("已切换到 " + titleFor(type)).withStyle(type.color()),
                false
        );
        return 1;
    }

    private static int totem(CommandSourceStack source, boolean enabled) {
        ListPulseConfig.setIncludeTotemDeaths(enabled);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal("图腾触发" + (enabled ? "已计入" : "不再计入") + "死亡榜")
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                true
        );
        return 1;
    }

    private static int ranks(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }
        LeaderboardService.setShowRanks(player, enabled);
        LeaderboardDisplayService.refresh(player);
        source.sendSuccess(
                () -> Component.literal("排名数字" + (enabled ? "已开启" : "已关闭"))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                false
        );
        return 1;
    }

    private static int footer(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }

        ListPulsePlayerStore.setFooterEnabled(player, enabled);
        ListPulseMod.refreshFooter(player);
        source.sendSuccess(
                () -> Component.literal("你的 ListPulse 页脚" + (enabled ? "已开启" : "已关闭"))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                false
        );
        return 1;
    }

    private static int ping(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }

        ListPulsePlayerStore.setActivePingEnabled(player, enabled);
        if (!enabled) {
            PingService.clearPending(player);
        }
        source.sendSuccess(
                () -> Component.literal("你的 ListPulse 主动 Ping" + (enabled ? "已开启" : "已关闭"))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                false
        );
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        ListPulseConfig.reload();
        source.sendSuccess(
                () -> Component.literal("ListPulse 全局配置已重载；个人设置保持不变")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetPlayerBoard(CommandSourceStack source, String playerName, String boardId) {
        LeaderboardType type = LeaderboardType.byId(boardId);
        if (!type.id().equalsIgnoreCase(boardId) || type.totalBoard()) {
            source.sendFailure(Component.literal("未知或不可重置的榜单: " + boardId));
            return 0;
        }
        UUID uuid = resolvePlayer(source.getServer(), playerName);
        if (uuid == null) {
            source.sendFailure(Component.literal("找不到玩家: " + playerName));
            return 0;
        }
        LeaderboardService.reset(source.getServer(), uuid, type);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal("已重置 " + playerName + " 的 " + type.title())
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetPlayerAll(CommandSourceStack source, String playerName) {
        UUID uuid = resolvePlayer(source.getServer(), playerName);
        if (uuid == null) {
            source.sendFailure(Component.literal("找不到玩家: " + playerName));
            return 0;
        }
        LeaderboardService.resetAll(source.getServer(), uuid);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal("已重置 " + playerName + " 的所有榜单数据")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetBoard(CommandSourceStack source, String boardId) {
        LeaderboardType type = LeaderboardType.byId(boardId);
        if (!type.id().equalsIgnoreCase(boardId) || type.totalBoard()) {
            source.sendFailure(Component.literal("未知或不可重置的榜单: " + boardId));
            return 0;
        }
        LeaderboardService.resetBoard(source.getServer(), type);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal("已重置全服 " + type.title() + " 数据")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static UUID resolvePlayer(MinecraftServer server, String playerName) {
        LeaderboardSavedData data = LeaderboardSavedData.get(server);
        UUID uuid = data.findByName(playerName);
        if (uuid != null) {
            return uuid;
        }
        return server.getProfileCache()
                .get(playerName)
                .map(com.mojang.authlib.GameProfile::getId)
                .orElse(null);
    }

    private static int playerOnly(CommandSourceStack source) {
        source.sendFailure(Component.literal("该 ListPulse 设置只能由玩家修改"));
        return 0;
    }

    private static String enabled(boolean enabled) {
        return enabled ? "开" : "关";
    }

    private static String titleFor(LeaderboardType type) {
        return type.totalBoard() ? ListPulseLeaderboardSettings.totalTitle() : type.title();
    }

    private static Component button(String label, String command, String hover) {
        Style style = Style.EMPTY
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover)));
        return Component.literal("[")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(label).withStyle(style))
                .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static Component suggestButton(String label, String commandPrefix, String hover) {
        Style style = Style.EMPTY
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, commandPrefix))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover)));
        return Component.literal("[")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(label).withStyle(style))
                .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
    }
}
