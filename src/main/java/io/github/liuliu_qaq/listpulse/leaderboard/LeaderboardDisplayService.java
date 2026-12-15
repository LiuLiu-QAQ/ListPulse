package io.github.liuliu_qaq.listpulse.leaderboard;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import net.minecraft.ChatFormatting;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LeaderboardDisplayService {
    private static final int VANILLA_MAX_SIDEBAR_LINES = 15;
    private static final Scoreboard PACKET_SCOREBOARD = new Scoreboard();
    private static final Map<UUID, RenderedBoard> RENDERED = new ConcurrentHashMap<>();
    private static final Set<UUID> TEAM_SIDEBARS_CLEARED = ConcurrentHashMap.newKeySet();
    private static int updateTicks;

    private LeaderboardDisplayService() {
    }

    public static void onServerTick(MinecraftServer server) {
        int interval = Math.max(5, ListPulseConfig.updateIntervalTicks);
        if (++updateTicks < interval) {
            return;
        }
        updateTicks = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            refresh(player);
        }
    }

    public static void refresh(ServerPlayer player) {
        if (!ListPulseConfig.enabled || !LeaderboardService.visible(player)) {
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
        RENDERED.remove(player.getUUID());
        TEAM_SIDEBARS_CLEARED.remove(player.getUUID());
        cleanupLegacyServerObjective(player);
        refresh(player);
    }

    public static void onLogout(ServerPlayer player) {
        hideVanilla(player);
        TEAM_SIDEBARS_CLEARED.remove(player.getUUID());
    }

    public static void onServerStopping() {
        RENDERED.clear();
        TEAM_SIDEBARS_CLEARED.clear();
        updateTicks = 0;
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
        LeaderboardType effectiveType = LeaderboardType.byId(snapshot.boardId());
        String displayTitle = snapshot.title();
        if (!snapshot.totalBoard() && effectiveType.decimalScoreboard()) {
            displayTitle = displayTitle + " (" + effectiveType.scoreboardUnit() + ")";
        }

        Map<String, Integer> nextScores = buildScoreMap(snapshot, effectiveType);
        String objectiveName = objectiveName(player);
        Objective virtualObjective = new Objective(
                PACKET_SCOREBOARD,
                objectiveName,
                ObjectiveCriteria.DUMMY,
                Component.literal(displayTitle).withStyle(effectiveType.color()),
                ObjectiveCriteria.RenderType.INTEGER
        );

        UUID uuid = player.getUUID();
        RenderedBoard previous = RENDERED.get(uuid);

        if (previous == null) {
            player.connection.send(new ClientboundSetObjectivePacket(
                    virtualObjective,
                    ClientboundSetObjectivePacket.METHOD_ADD
            ));
            for (Map.Entry<String, Integer> entry : nextScores.entrySet()) {
                player.connection.send(new ClientboundSetScorePacket(
                        ServerScoreboard.Method.CHANGE,
                        objectiveName,
                        entry.getKey(),
                        entry.getValue()
                ));
            }
            player.connection.send(new ClientboundSetDisplayObjectivePacket(
                    Scoreboard.DISPLAY_SLOT_SIDEBAR,
                    virtualObjective
            ));
        } else {
            if (!Objects.equals(previous.title(), displayTitle) || previous.color() != effectiveType.color()) {
                player.connection.send(new ClientboundSetObjectivePacket(
                        virtualObjective,
                        ClientboundSetObjectivePacket.METHOD_CHANGE
                ));
            }

            for (String oldOwner : previous.scores().keySet()) {
                if (!nextScores.containsKey(oldOwner)) {
                    player.connection.send(new ClientboundSetScorePacket(
                            ServerScoreboard.Method.REMOVE,
                            objectiveName,
                            oldOwner,
                            0
                    ));
                }
            }

            for (Map.Entry<String, Integer> entry : nextScores.entrySet()) {
                Integer oldScore = previous.scores().get(entry.getKey());
                if (oldScore == null || !oldScore.equals(entry.getValue())) {
                    player.connection.send(new ClientboundSetScorePacket(
                            ServerScoreboard.Method.CHANGE,
                            objectiveName,
                            entry.getKey(),
                            entry.getValue()
                    ));
                }
            }
        }

        RENDERED.put(uuid, new RenderedBoard(displayTitle, effectiveType.color(), nextScores));
    }

    private static Map<String, Integer> buildScoreMap(LeaderboardSnapshot snapshot, LeaderboardType effectiveType) {
        Map<String, Integer> scores = new LinkedHashMap<>();

        if (!snapshot.totalBoard()) {
            scores.put(snapshot.totalLabel(), toScore(snapshot.totalRaw(), effectiveType));
        }

        List<LeaderboardType> enabledBoards = LeaderboardType.enabledPlayerBoards();
        for (int index = 0; index < snapshot.entries().size(); index++) {
            if (scores.size() >= VANILLA_MAX_SIDEBAR_LINES) {
                break;
            }
            LeaderboardEntry entry = snapshot.entries().get(index);
            LeaderboardType entryType = snapshot.totalBoard() && index < enabledBoards.size()
                    ? enabledBoards.get(index)
                    : effectiveType;
            String owner = entry.name();
            if (snapshot.totalBoard() && entryType.decimalScoreboard()) {
                owner = owner + " (" + entryType.scoreboardUnit() + ")";
            }
            if (snapshot.showRanks() && entry.rank() > 0) {
                owner = entry.rank() + ". " + owner;
            }
            scores.put(truncateOwner(owner), toScore(entry.rawValue(), entryType));
        }

        LeaderboardEntry personal = snapshot.personalEntry();
        if (personal != null && !snapshot.totalBoard() && scores.size() < VANILLA_MAX_SIDEBAR_LINES) {
            String personalOwner = truncateOwner("#" + personal.rank() + " " + personal.name());
            scores.put(personalOwner, toScore(personal.rawValue(), effectiveType));
        }

        return scores;
    }

    private static int toScore(double rawValue, LeaderboardType type) {
        double scaled = type.decimalScoreboard() ? rawValue * 10.0 : rawValue;
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(scaled)));
    }

    private static String truncateOwner(String owner) {
        if (owner == null) {
            return "";
        }
        return owner.length() <= 40 ? owner : owner.substring(0, 40);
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

    private static void hideVanilla(ServerPlayer player) {
        RenderedBoard removed = RENDERED.remove(player.getUUID());
        if (removed == null) {
            return;
        }
        String objectiveName = objectiveName(player);
        Objective virtualObjective = new Objective(
                PACKET_SCOREBOARD,
                objectiveName,
                ObjectiveCriteria.DUMMY,
                Component.empty(),
                ObjectiveCriteria.RenderType.INTEGER
        );
        player.connection.send(new ClientboundSetDisplayObjectivePacket(
                Scoreboard.DISPLAY_SLOT_SIDEBAR,
                null
        ));
        player.connection.send(new ClientboundSetObjectivePacket(
                virtualObjective,
                ClientboundSetObjectivePacket.METHOD_REMOVE
        ));
    }

    private static void cleanupLegacyServerObjective(ServerPlayer player) {
        Scoreboard serverScoreboard = player.server.getScoreboard();
        Objective legacy = serverScoreboard.getObjective(objectiveName(player));
        if (legacy != null) {
            serverScoreboard.removeObjective(legacy);
        }
    }

    private static String objectiveName(ServerPlayer player) {
        return "lp" + player.getUUID().toString().replace("-", "").substring(0, 12);
    }

    private record RenderedBoard(String title, ChatFormatting color, Map<String, Integer> scores) {
    }
}
