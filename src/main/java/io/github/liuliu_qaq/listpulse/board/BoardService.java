package io.github.liuliu_qaq.listpulse.board;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.metrics.ServerMetrics;
import io.github.liuliu_qaq.listpulse.player.ListPulsePlayerStore;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BoardService {
    private static final String OBJECTIVE_NAME = "listpulse.board";
    private static final Set<UUID> OBJECTIVE_SENT = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> DISPLAYED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, String> SENT_TITLE = new ConcurrentHashMap<>();

    private BoardService() {
    }

    public static boolean isEnabled(ServerPlayer player) {
        return ListPulsePlayerStore.boardEnabled(player);
    }

    public static void setEnabled(MinecraftServer server, ServerPlayer player, boolean enabled) {
        ListPulsePlayerStore.setBoardEnabled(player, enabled);
        if (enabled) {
            Objective objective = updateMetrics(server, ServerMetrics.capture(server));
            showFor(player, objective);
        } else {
            hideFor(player, server);
        }
    }

    public static void onPlayerLogin(ServerPlayer player) {
        if (isEnabled(player)) {
            Objective objective = updateMetrics(player.server, ServerMetrics.capture(player.server));
            showFor(player, objective);
        } else {
            forget(player);
        }
    }

    public static void onPlayerLogout(ServerPlayer player) {
        forget(player);
    }

    public static void reset() {
        OBJECTIVE_SENT.clear();
        DISPLAYED.clear();
        SENT_TITLE.clear();
    }

    public static void tick(MinecraftServer server, ServerMetrics metrics) {
        clearLegacyGlobalDisplay(server);

        boolean anyEnabled = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (isEnabled(player)) {
                anyEnabled = true;
                break;
            }
        }

        if (!anyEnabled) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                hideFor(player, server);
            }
            return;
        }

        Objective objective = updateMetrics(server, metrics);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (isEnabled(player)) {
                showFor(player, objective);
            } else {
                hideFor(player, server);
            }
        }
    }

    private static Objective updateMetrics(MinecraftServer server, ServerMetrics metrics) {
        Scoreboard scoreboard = server.getScoreboard();
        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            objective = scoreboard.addObjective(
                    OBJECTIVE_NAME,
                    ObjectiveCriteria.DUMMY,
                    Component.literal(ListPulseConfig.sidebarTitle),
                    ObjectiveCriteria.RenderType.INTEGER
            );
        } else if (!objective.getDisplayName().getString().equals(ListPulseConfig.sidebarTitle)) {
            objective.setDisplayName(Component.literal(ListPulseConfig.sidebarTitle));
        }

        for (BoardEntry entry : entries(metrics)) {
            scoreboard.getOrCreatePlayerScore(entry.label(), objective).setScore(entry.value());
        }
        return objective;
    }

    private static void showFor(ServerPlayer player, Objective objective) {
        UUID uuid = player.getUUID();
        String title = objective.getDisplayName().getString();
        boolean firstSend = OBJECTIVE_SENT.add(uuid);
        String previousTitle = SENT_TITLE.get(uuid);

        if (firstSend) {
            player.connection.send(new ClientboundSetObjectivePacket(
                    objective,
                    ClientboundSetObjectivePacket.METHOD_ADD
            ));
        } else if (!title.equals(previousTitle)) {
            player.connection.send(new ClientboundSetObjectivePacket(
                    objective,
                    ClientboundSetObjectivePacket.METHOD_CHANGE
            ));
        }
        SENT_TITLE.put(uuid, title);

        sendScores(player, objective);
        if (DISPLAYED.add(uuid)) {
            player.connection.send(new ClientboundSetDisplayObjectivePacket(
                    Scoreboard.DISPLAY_SLOT_SIDEBAR,
                    objective
            ));
        }
    }

    private static void sendScores(ServerPlayer player, Objective objective) {
        for (BoardEntry entry : entriesFromScoreboard(objective)) {
            player.connection.send(new ClientboundSetScorePacket(
                    ServerScoreboard.Method.CHANGE,
                    entry.label(),
                    objective.getName(),
                    entry.value()
            ));
        }
    }

    private static void hideFor(ServerPlayer player, MinecraftServer server) {
        UUID uuid = player.getUUID();
        if (DISPLAYED.remove(uuid)) {
            Objective fallback = server.getScoreboard().getDisplayObjective(Scoreboard.DISPLAY_SLOT_SIDEBAR);
            if (fallback != null && OBJECTIVE_NAME.equals(fallback.getName())) {
                fallback = null;
            }
            player.connection.send(new ClientboundSetDisplayObjectivePacket(
                    Scoreboard.DISPLAY_SLOT_SIDEBAR,
                    fallback
            ));
        }

        Objective objective = server.getScoreboard().getObjective(OBJECTIVE_NAME);
        if (objective != null && OBJECTIVE_SENT.remove(uuid)) {
            player.connection.send(new ClientboundSetObjectivePacket(
                    objective,
                    ClientboundSetObjectivePacket.METHOD_REMOVE
            ));
        }
        SENT_TITLE.remove(uuid);
    }

    private static void clearLegacyGlobalDisplay(MinecraftServer server) {
        Scoreboard scoreboard = server.getScoreboard();
        Objective current = scoreboard.getDisplayObjective(Scoreboard.DISPLAY_SLOT_SIDEBAR);
        if (current != null && OBJECTIVE_NAME.equals(current.getName())) {
            scoreboard.setDisplayObjective(Scoreboard.DISPLAY_SLOT_SIDEBAR, null);
            scoreboard.removeObjective(current);
            OBJECTIVE_SENT.clear();
            DISPLAYED.clear();
            SENT_TITLE.clear();
        }
    }

    private static void forget(ServerPlayer player) {
        UUID uuid = player.getUUID();
        OBJECTIVE_SENT.remove(uuid);
        DISPLAYED.remove(uuid);
        SENT_TITLE.remove(uuid);
    }

    private static List<BoardEntry> entries(ServerMetrics metrics) {
        return List.of(
                new BoardEntry("TPS", (int) Math.round(metrics.tps())),
                new BoardEntry("MSPT", (int) Math.round(metrics.mspt())),
                new BoardEntry("Mem%", metrics.memoryPercent()),
                new BoardEntry("Players", metrics.onlinePlayers()),
                new BoardEntry("Uptime", (int) (metrics.uptimeMillis() / 60_000L))
        );
    }

    private static List<BoardEntry> entriesFromScoreboard(Objective objective) {
        return objective.getScoreboard()
                .getPlayerScores(objective)
                .stream()
                .map(score -> new BoardEntry(score.getOwner(), score.getScore()))
                .toList();
    }
}
