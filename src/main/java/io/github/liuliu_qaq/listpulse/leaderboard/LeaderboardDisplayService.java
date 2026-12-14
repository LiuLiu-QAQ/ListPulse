package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LeaderboardDisplayService {
    private static final int UPDATE_INTERVAL_TICKS = 20;
    private static final Set<UUID> VANILLA_SHOWN = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> TEAM_SIDEBARS_CLEARED = ConcurrentHashMap.newKeySet();
    private static int updateTicks;

    private LeaderboardDisplayService() {
    }

    public static void onServerTick(MinecraftServer server) {
        if (++updateTicks < UPDATE_INTERVAL_TICKS) {
            return;
        }
        updateTicks = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            refresh(player);
        }
    }

    public static void refresh(ServerPlayer player) {
        if (!LeaderboardService.visible(player)) {
            hide(player);
            return;
        }

        LeaderboardType type = LeaderboardService.selected(player);
        sendVanilla(player, type);
    }

    public static void refreshAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            refresh(player);
        }
    }

    public static void onLogin(ServerPlayer player) {
        VANILLA_SHOWN.remove(player.getUUID());
        TEAM_SIDEBARS_CLEARED.remove(player.getUUID());
        refresh(player);
    }

    public static void onLogout(ServerPlayer player) {
        hideVanilla(player);
        TEAM_SIDEBARS_CLEARED.remove(player.getUUID());
    }

    private static void hide(ServerPlayer player) {
        hideVanilla(player);
    }

    private static void sendVanilla(ServerPlayer player, LeaderboardType type) {
        clearTeamSidebars(player);
        LeaderboardSnapshot snapshot = LeaderboardService.snapshot(
                player,
                type,
                ListPulseLeaderboardSettings.vanillaTopCount()
        );
        String displayTitle = snapshot.title();
        if (!snapshot.totalBoard() && type.decimalScoreboard()) {
            displayTitle = displayTitle + " (" + type.scoreboardUnit() + ")";
        }
        Scoreboard scoreboard = player.server.getScoreboard();
        String objectiveName = objectiveName(player);
        Objective objective = scoreboard.getObjective(objectiveName);
        if (objective == null) {
            objective = scoreboard.addObjective(
                    objectiveName,
                    ObjectiveCriteria.DUMMY,
                    Component.literal(displayTitle).withStyle(type.color()),
                    ObjectiveCriteria.RenderType.INTEGER
            );
        } else {
            objective.setDisplayName(Component.literal(displayTitle).withStyle(type.color()));
        }

        boolean first = VANILLA_SHOWN.add(player.getUUID());
        player.connection.send(new ClientboundSetObjectivePacket(
                objective,
                first ? ClientboundSetObjectivePacket.METHOD_ADD : ClientboundSetObjectivePacket.METHOD_CHANGE
        ));

        clearScores(player, scoreboard, objective);

        if (!snapshot.totalBoard()) {
            sendScore(player, objective, snapshot.totalLabel(), snapshot.totalRaw(), type);
        }
        List<LeaderboardType> boards = LeaderboardType.playerBoards();
        for (int index = 0; index < snapshot.entries().size(); index++) {
            LeaderboardEntry entry = snapshot.entries().get(index);
            LeaderboardType entryType = snapshot.totalBoard() && index < boards.size()
                    ? boards.get(index)
                    : type;
            String owner = entry.name();
            if (snapshot.totalBoard() && entryType.decimalScoreboard()) {
                owner = owner + " (" + entryType.scoreboardUnit() + ")";
            }
            if (snapshot.showRanks() && entry.rank() > 0) {
                owner = entry.rank() + ". " + owner;
            }
            sendScore(player, objective, owner, entry.rawValue(), entryType);
        }

        player.connection.send(new ClientboundSetDisplayObjectivePacket(
                Scoreboard.DISPLAY_SLOT_SIDEBAR,
                objective
        ));
    }

    private static void clearTeamSidebars(ServerPlayer player) {
        if (!TEAM_SIDEBARS_CLEARED.add(player.getUUID())) {
            return;
        }
        for (int slot = Scoreboard.DISPLAY_SLOT_TEAMS_SIDEBAR_START;
             slot <= Scoreboard.DISPLAY_SLOT_TEAMS_SIDEBAR_END;
             slot++) {
            player.connection.send(new ClientboundSetDisplayObjectivePacket(slot, null));
        }
    }

    private static void clearScores(ServerPlayer player, Scoreboard scoreboard, Objective objective) {
        for (Score score : new ArrayList<>(scoreboard.getPlayerScores(objective))) {
            scoreboard.resetPlayerScore(score.getOwner(), objective);
            player.connection.send(new ClientboundSetScorePacket(
                    ServerScoreboard.Method.REMOVE,
                    score.getOwner(),
                    objective.getName(),
                    0
            ));
        }
    }

    private static void sendScore(
            ServerPlayer player,
            Objective objective,
            String owner,
            double rawValue,
            LeaderboardType type
    ) {
        double scaled = type.decimalScoreboard() ? rawValue * 10.0 : rawValue;
        int score = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(scaled)));
        player.server.getScoreboard().getOrCreatePlayerScore(owner, objective).setScore(score);
        player.connection.send(new ClientboundSetScorePacket(
                ServerScoreboard.Method.CHANGE,
                owner,
                objective.getName(),
                score
        ));
    }

    private static void hideVanilla(ServerPlayer player) {
        if (!VANILLA_SHOWN.remove(player.getUUID())) {
            return;
        }
        Scoreboard scoreboard = player.server.getScoreboard();
        Objective objective = scoreboard.getObjective(objectiveName(player));
        player.connection.send(new ClientboundSetDisplayObjectivePacket(
                Scoreboard.DISPLAY_SLOT_SIDEBAR,
                null
        ));
        if (objective != null) {
            player.connection.send(new ClientboundSetObjectivePacket(
                    objective,
                    ClientboundSetObjectivePacket.METHOD_REMOVE
            ));
            scoreboard.removeObjective(objective);
        }
    }

    private static String objectiveName(ServerPlayer player) {
        return "lp" + player.getUUID().toString().replace("-", "").substring(0, 12);
    }
}
