package io.github.liuliu_qaq.listpulse.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.liuliu_qaq.listpulse.ListPulseMod;
import io.github.liuliu_qaq.listpulse.admin.ListPulseAdminStore;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.i18n.ListPulseMessages;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardDisplayService;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardSavedData;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardService;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardType;
import io.github.liuliu_qaq.listpulse.leaderboard.ListPulseLeaderboardSettings;
import io.github.liuliu_qaq.listpulse.leaderboard.PlayerStats;
import io.github.liuliu_qaq.listpulse.metrics.ServerMetrics;
import io.github.liuliu_qaq.listpulse.ping.PingService;
import io.github.liuliu_qaq.listpulse.player.ListPulsePlayerStore;
import io.github.liuliu_qaq.listpulse.tab.TabFooterFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ListPulseCommand {
    private static final long CONFIRM_WINDOW_MILLIS = 30_000L;
    private static final Map<String, PendingConfirmation> PENDING_CONFIRMATIONS = new ConcurrentHashMap<>();

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_VIEW_BOARDS = (context, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(LeaderboardType.values())
                            .filter(LeaderboardType::enabled)
                            .map(LeaderboardType::id),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_PLAYER_BOARDS = (context, builder) ->
            SharedSuggestionProvider.suggest(
                    LeaderboardType.playerBoards().stream().map(LeaderboardType::id),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_PLAYERS = (context, builder) -> {
        MinecraftServer server = context.getSource().getServer();
        Set<String> names = new LinkedHashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            names.add(player.getGameProfile().getName());
        }
        LeaderboardSavedData data = LeaderboardSavedData.get(server);
        for (Map.Entry<UUID, PlayerStats> entry : data.entries()) {
            String name = data.name(entry.getKey());
            if (name != null && !name.isBlank()) {
                names.add(name);
            }
        }
        return SharedSuggestionProvider.suggest(names, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_EXPORT_FORMATS = (context, builder) ->
            SharedSuggestionProvider.suggest(List.of("json", "csv"), builder);

    private ListPulseCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("listpulse")
                .executes(context -> publicMenu(context.getSource()))
                .then(Commands.literal("status")
                        .executes(context -> status(context.getSource())))
                .then(Commands.literal("stats")
                        .executes(context -> statsSelf(context.getSource()))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(SUGGEST_PLAYERS)
                                .executes(context -> statsPlayer(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player")
                                ))))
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
                                .suggests(SUGGEST_PLAYERS)
                                .executes(context -> addWhitelist(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player")
                                ))))
                .then(Commands.literal("admin:removewhitelist")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(SUGGEST_PLAYERS)
                                .executes(context -> removeWhitelist(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player")
                                ))))
                .then(Commands.literal("admin:reset")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(SUGGEST_PLAYERS)
                                .then(Commands.argument("board", StringArgumentType.word())
                                        .suggests(SUGGEST_PLAYER_BOARDS)
                                        .executes(context -> resetPlayerBoard(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "player"),
                                                StringArgumentType.getString(context, "board")
                                        )))))
                .then(Commands.literal("admin:resetall")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(SUGGEST_PLAYERS)
                                .executes(context -> resetPlayerAll(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "player"),
                                        false
                                ))
                                .then(Commands.literal("confirm")
                                        .executes(context -> resetPlayerAll(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "player"),
                                                true
                                        )))))
                .then(Commands.literal("admin:resetboard")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.argument("board", StringArgumentType.word())
                                .suggests(SUGGEST_PLAYER_BOARDS)
                                .executes(context -> resetBoard(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "board"),
                                        false
                                ))
                                .then(Commands.literal("confirm")
                                        .executes(context -> resetBoard(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "board"),
                                                true
                                        )))))
                .then(Commands.literal("admin:totem")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.literal("on")
                                .executes(context -> totem(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> totem(context.getSource(), false))))
                .then(Commands.literal("admin:piglin")
                        .requires(ListPulseCommand::isAdmin)
                        .then(Commands.literal("on")
                                .executes(context -> piglinBarter(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> piglinBarter(context.getSource(), false))))
                .then(Commands.literal("admin:export")
                        .requires(ListPulseCommand::isAdmin)
                        .executes(context -> exportData(context.getSource(), "json"))
                        .then(Commands.argument("format", StringArgumentType.word())
                                .suggests(SUGGEST_EXPORT_FORMATS)
                                .executes(context -> exportData(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "format")
                                ))))
                .then(Commands.literal("board")
                        .then(Commands.literal("on")
                                .executes(context -> board(context.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(context -> board(context.getSource(), false))))
                .then(Commands.literal("view")
                        .then(Commands.argument("board", StringArgumentType.word())
                                .suggests(SUGGEST_VIEW_BOARDS)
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

    public static void clearConfirmations() {
        PENDING_CONFIRMATIONS.clear();
    }

    private static int status(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        ServerMetrics metrics = ServerMetrics.capture(server);
        ServerPlayer player = source.getPlayer();
        int ping = player == null ? 0 : player.latency;
        String text = TabFooterFormatter.format(
                ListPulseConfig.footerFormat,
                metrics,
                player,
                ping,
                false
        );
        source.sendSuccess(() -> Component.literal(text), false);

        if (player != null) {
            ListPulsePlayerStore.Preferences preferences = ListPulsePlayerStore.get(player);
            source.sendSuccess(
                    () -> Component.literal(ListPulseMessages.format(
                                    "status.personal",
                                    ListPulseMessages.onOff(preferences.footerEnabled()),
                                    titleFor(LeaderboardService.selected(player)),
                                    ListPulseMessages.onOff(LeaderboardService.showRanks(player)),
                                    ListPulseMessages.onOff(LeaderboardService.visible(player)),
                                    ListPulseMessages.onOff(preferences.activePingEnabled())
                            ))
                            .withStyle(ChatFormatting.GRAY),
                    false
            );
        }
        return 1;
    }

    private static int statsSelf(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }
        return statsPlayer(source, player.getGameProfile().getName());
    }

    private static int statsPlayer(CommandSourceStack source, String playerName) {
        UUID uuid = resolvePlayer(source.getServer(), playerName);
        if (uuid == null) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.reset.player_not_found", playerName)));
            return 0;
        }
        LeaderboardSavedData data = LeaderboardSavedData.get(source.getServer());
        String displayName = data.name(uuid);
        if (displayName.isBlank()) {
            displayName = playerName;
        }
        PlayerStats stats = data.stats(uuid);
        String finalName = displayName;
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("cmd.stats.title", finalName))
                        .withStyle(ChatFormatting.GOLD),
                false
        );
        for (LeaderboardType board : LeaderboardType.enabledPlayerBoards()) {
            double val = board.value(stats);
            int rank = LeaderboardService.playerRank(data, uuid, board);
            String rankText = rank > 0 ? "#" + rank : ListPulseMessages.get("cmd.stats.unranked");
            source.sendSuccess(
                    () -> Component.literal(ListPulseMessages.format(
                                    "cmd.stats.line",
                                    board.title(),
                                    board.format(val),
                                    rankText
                            ))
                            .withStyle(board.color()),
                    false
            );
        }
        return 1;
    }

    private static int publicMenu(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal(ListPulseMessages.get("menu.player_only")));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.get("menu.title")).withStyle(ChatFormatting.GOLD),
                false
        );
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("menu.player", player.getScoreboardName()))
                        .withStyle(ChatFormatting.GRAY),
                false
        );
        sendPersonalSettings(source, player);
        sendBoardButtons(source);

        MutableComponent actions = Component.empty()
                .append(button(ListPulseMessages.get("menu.btn.status"), "/listpulse status", ListPulseMessages.get("menu.hover.status")))
                .append(Component.literal(" "))
                .append(button(ListPulseMessages.get("menu.btn.my_stats"), "/listpulse stats", ListPulseMessages.get("menu.hover.my_stats")))
                .append(Component.literal(" "));
        if (isAdmin(source)) {
            actions.append(button(ListPulseMessages.get("menu.btn.admin"), "/listpulse admin:menu", ListPulseMessages.get("menu.hover.admin")))
                    .append(Component.literal(" "));
        }
        actions.append(button(ListPulseMessages.get("menu.btn.close"), "/listpulse menu close", ListPulseMessages.get("menu.hover.close")));
        source.sendSuccess(() -> actions, false);
        return 1;
    }

    private static int adminMenu(CommandSourceStack source) {
        if (!isAdmin(source)) {
            source.sendFailure(Component.literal(ListPulseMessages.get("menu.admin_no_perm")));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.get("menu.admin_title")).withStyle(ChatFormatting.GOLD),
                false
        );
        ServerPlayer player = source.getPlayer();
        if (player != null) {
            sendPersonalSettings(source, player);
            sendBoardButtons(source);
        }

        MutableComponent actions = Component.empty()
                .append(button(ListPulseMessages.get("menu.btn.status"), "/listpulse status", ListPulseMessages.get("menu.hover.status")))
                .append(Component.literal(" "))
                .append(button(ListPulseMessages.get("menu.btn.reload"), "/listpulse reload", ListPulseMessages.get("menu.hover.reload")))
                .append(Component.literal(" "))
                .append(button(ListPulseMessages.get("menu.btn.export"), "/listpulse admin:export json", ListPulseMessages.get("menu.hover.export")));
        if (source.hasPermission(2)) {
            actions.append(Component.literal(" "))
                    .append(suggestButton(ListPulseMessages.get("menu.btn.add_admin"), "/listpulse admin:addwhitelist ", ListPulseMessages.get("menu.hover.add_admin")));
        }
        source.sendSuccess(() -> actions, false);

        MutableComponent adminActions = Component.empty()
                .append(button(
                        ListPulseMessages.format("menu.btn.totem", ListPulseMessages.onOff(ListPulseConfig.includeTotemDeaths)),
                        ListPulseConfig.includeTotemDeaths ? "/listpulse admin:totem off" : "/listpulse admin:totem on",
                        ListPulseMessages.get("menu.hover.totem")
                ))
                .append(Component.literal(" "))
                .append(button(
                        ListPulseMessages.format("menu.btn.piglin", ListPulseMessages.onOff(ListPulseConfig.includePiglinBarter)),
                        ListPulseConfig.includePiglinBarter ? "/listpulse admin:piglin off" : "/listpulse admin:piglin on",
                        ListPulseMessages.get("menu.hover.piglin")
                ))
                .append(Component.literal(" "))
                .append(suggestButton(ListPulseMessages.get("menu.btn.reset_one"), "/listpulse admin:reset ", ListPulseMessages.get("menu.hover.reset_one")))
                .append(Component.literal(" "))
                .append(suggestButton(ListPulseMessages.get("menu.btn.reset_all"), "/listpulse admin:resetall ", ListPulseMessages.get("menu.hover.reset_all")))
                .append(Component.literal(" "))
                .append(suggestButton(ListPulseMessages.get("menu.btn.reset_board"), "/listpulse admin:resetboard ", ListPulseMessages.get("menu.hover.reset_board")))
                .append(Component.literal(" "))
                .append(button(ListPulseMessages.get("menu.btn.personal"), "/listpulse menu", ListPulseMessages.get("menu.hover.personal")))
                .append(Component.literal(" "))
                .append(button(ListPulseMessages.get("menu.btn.close"), "/listpulse menu close", ListPulseMessages.get("menu.hover.close")));
        source.sendSuccess(() -> adminActions, false);
        return 1;
    }

    private static void sendPersonalSettings(CommandSourceStack source, ServerPlayer player) {
        ListPulsePlayerStore.Preferences preferences = ListPulsePlayerStore.get(player);
        source.sendSuccess(
                () -> Component.empty()
                        .append(toggleButton(ListPulseMessages.get("menu.toggle.footer"), preferences.footerEnabled(),
                                "/listpulse footer on", "/listpulse footer off"))
                        .append(Component.literal("  "))
                        .append(toggleButton(ListPulseMessages.get("menu.toggle.board"), LeaderboardService.visible(player),
                                "/listpulse board on", "/listpulse board off")),
                false
        );
        source.sendSuccess(
                () -> Component.empty()
                        .append(toggleButton(ListPulseMessages.get("menu.toggle.ranks"), LeaderboardService.showRanks(player),
                                "/listpulse ranks on", "/listpulse ranks off"))
                        .append(Component.literal("  "))
                        .append(toggleButton(ListPulseMessages.get("menu.toggle.ping"), preferences.activePingEnabled(),
                                "/listpulse ping on", "/listpulse ping off"))
                        .append(Component.literal("  "))
                        .append(Component.literal(ListPulseMessages.get("menu.saved_hint")).withStyle(ChatFormatting.DARK_GRAY)),
                false
        );
    }

    private static void sendBoardButtons(CommandSourceStack source) {
        MutableComponent line = Component.empty();
        boolean first = true;
        if (LeaderboardType.TOTAL.enabled()) {
            String totalTitle = ListPulseLeaderboardSettings.totalTitle();
            line.append(button(totalTitle, "/listpulse view total", ListPulseMessages.format("menu.open_total", totalTitle)));
            first = false;
        }
        for (LeaderboardType type : LeaderboardType.enabledPlayerBoards()) {
            if (!first) {
                line.append(Component.literal(" "));
            }
            line.append(button(type.title(), "/listpulse view " + type.id(), ListPulseMessages.format("menu.switch_board", type.title())));
            first = false;
        }
        source.sendSuccess(() -> line, false);
    }

    private static Component toggleButton(String label, boolean enabled, String onCommand, String offCommand) {
        return Component.empty()
                .append(button(label + ": " + ListPulseMessages.get("on"), onCommand, ListPulseMessages.format("menu.toggle.enable", label)))
                .append(Component.literal(" "))
                .append(button(label + ": " + ListPulseMessages.get("off"), offCommand, ListPulseMessages.format("menu.toggle.disable", label)))
                .append(Component.literal(ListPulseMessages.format("menu.toggle.current", ListPulseMessages.onOff(enabled)))
                        .withStyle(ChatFormatting.GRAY));
    }

    private static boolean isAdmin(CommandSourceStack source) {
        return source.hasPermission(2) || ListPulseAdminStore.isAdmin(source.getTextName());
    }

    private static int addWhitelist(CommandSourceStack source, String playerName) {
        boolean added = ListPulseAdminStore.add(playerName);
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format(added ? "cmd.admin.added" : "cmd.admin.exists", playerName))
                        .withStyle(added ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                true
        );
        return 1;
    }

    private static int removeWhitelist(CommandSourceStack source, String playerName) {
        boolean removed = ListPulseAdminStore.remove(playerName);
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format(removed ? "cmd.admin.removed" : "cmd.admin.not_found", playerName))
                        .withStyle(removed ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                true
        );
        return 1;
    }

    private static int closeMenu(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(ListPulseMessages.get("cmd.closed")).withStyle(ChatFormatting.GRAY), false);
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
                () -> Component.literal(ListPulseMessages.format("cmd.board.toggled", ListPulseMessages.onOff(enabled)))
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
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.board.unknown", boardId)));
            return 0;
        }
        if (!type.enabled()) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.board.disabled", boardId)));
            return 0;
        }
        LeaderboardService.setSelected(player, type);
        LeaderboardDisplayService.refresh(player);
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("cmd.board.switched", titleFor(type)))
                        .withStyle(type.color()),
                false
        );
        return 1;
    }

    private static int totem(CommandSourceStack source, boolean enabled) {
        ListPulseConfig.setIncludeTotemDeaths(enabled);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format(
                                "cmd.totem.toggled",
                                ListPulseMessages.get(enabled ? "cmd.totem.included" : "cmd.totem.excluded")
                        ))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                true
        );
        return 1;
    }

    private static int piglinBarter(CommandSourceStack source, boolean enabled) {
        ListPulseConfig.setIncludePiglinBarter(enabled);
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format(
                                "cmd.piglin.toggled",
                                ListPulseMessages.get(enabled ? "cmd.totem.included" : "cmd.totem.excluded")
                        ))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                true
        );
        return 1;
    }

    private static int exportData(CommandSourceStack source, String format) {
        String normalized = format == null ? "json" : format.trim().toLowerCase(Locale.ROOT);
        if (!"json".equals(normalized) && !"csv".equals(normalized)) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.export.invalid_format", format)));
            return 0;
        }
        try {
            Path output = LeaderboardService.export(source.getServer(), normalized);
            source.sendSuccess(
                    () -> Component.literal(ListPulseMessages.format("cmd.export.done", normalized, output.toString()))
                            .withStyle(ChatFormatting.GREEN),
                    true
            );
            return 1;
        } catch (IOException exception) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.export.failed", exception.getMessage())));
            return 0;
        }
    }

    private static int ranks(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return playerOnly(source);
        }
        LeaderboardService.setShowRanks(player, enabled);
        LeaderboardDisplayService.refresh(player);
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("cmd.ranks.toggled", ListPulseMessages.onOff(enabled)))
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
                () -> Component.literal(ListPulseMessages.format("cmd.footer.toggled", ListPulseMessages.onOff(enabled)))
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
                () -> Component.literal(ListPulseMessages.format("cmd.ping.toggled", ListPulseMessages.onOff(enabled)))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                false
        );
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        ListPulseConfig.reload();
        MinecraftServer server = source.getServer();
        ListPulseMod.refreshAllFooters(server);
        LeaderboardDisplayService.refreshAll(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.refreshTabListName();
        }
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.get("cmd.reload.done"))
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetPlayerBoard(CommandSourceStack source, String playerName, String boardId) {
        LeaderboardType type = LeaderboardType.byId(boardId);
        if (!type.id().equalsIgnoreCase(boardId) || type.totalBoard()) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.reset.invalid_board", boardId)));
            return 0;
        }
        UUID uuid = resolvePlayer(source.getServer(), playerName);
        if (uuid == null) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.reset.player_not_found", playerName)));
            return 0;
        }
        LeaderboardService.reset(source.getServer(), uuid, type);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("cmd.reset.one_done", playerName, type.title()))
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetPlayerAll(CommandSourceStack source, String playerName, boolean confirmed) {
        UUID uuid = resolvePlayer(source.getServer(), playerName);
        if (uuid == null) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.reset.player_not_found", playerName)));
            return 0;
        }
        String actionKey = "resetall:" + playerName.toLowerCase(Locale.ROOT);
        String confirmCmd = "/listpulse admin:resetall " + playerName + " confirm";
        if (!checkConfirmation(source, actionKey, confirmCmd, confirmed)) {
            return 1;
        }
        LeaderboardService.resetAll(source.getServer(), uuid);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("cmd.reset.all_done", playerName))
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetBoard(CommandSourceStack source, String boardId, boolean confirmed) {
        LeaderboardType type = LeaderboardType.byId(boardId);
        if (!type.id().equalsIgnoreCase(boardId) || type.totalBoard()) {
            source.sendFailure(Component.literal(ListPulseMessages.format("cmd.reset.invalid_board", boardId)));
            return 0;
        }
        String actionKey = "resetboard:" + type.id();
        String confirmCmd = "/listpulse admin:resetboard " + type.id() + " confirm";
        if (!checkConfirmation(source, actionKey, confirmCmd, confirmed)) {
            return 1;
        }
        LeaderboardService.resetBoard(source.getServer(), type);
        LeaderboardDisplayService.refreshAll(source.getServer());
        source.sendSuccess(
                () -> Component.literal(ListPulseMessages.format("cmd.reset.board_done", type.title()))
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static boolean checkConfirmation(
            CommandSourceStack source,
            String actionKey,
            String confirmCommand,
            boolean confirmed
    ) {
        if (source.getPlayer() == null) {
            return true;
        }
        String key = source.getPlayer().getUUID() + ":" + actionKey;
        long now = System.currentTimeMillis();
        if (confirmed) {
            PendingConfirmation pending = PENDING_CONFIRMATIONS.remove(key);
            if (pending != null && pending.expiresAt() >= now) {
                return true;
            }
        }
        PENDING_CONFIRMATIONS.put(key, new PendingConfirmation(now + CONFIRM_WINDOW_MILLIS));
        MutableComponent warning = Component.literal(
                        ListPulseMessages.format("cmd.confirm.required", CONFIRM_WINDOW_MILLIS / 1000L, confirmCommand))
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" "))
                .append(button(
                        ListPulseMessages.get("cmd.confirm.button"),
                        confirmCommand,
                        ListPulseMessages.get("cmd.confirm.hover")
                ));
        source.sendSuccess(() -> warning, false);
        return false;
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
        source.sendFailure(Component.literal(ListPulseMessages.get("cmd.player_only")));
        return 0;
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

    private record PendingConfirmation(long expiresAt) {
    }
}
