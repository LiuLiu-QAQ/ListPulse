package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LeaderboardService {
    private LeaderboardService() {
    }

    public static LeaderboardSnapshot snapshot(ServerPlayer viewer, LeaderboardType type, int limit) {
        LeaderboardSavedData data = LeaderboardSavedData.get(viewer.server);
        if (type.totalBoard()) {
            List<LeaderboardEntry> entries = new ArrayList<>();
            for (LeaderboardType board : LeaderboardType.playerBoards()) {
                double total = total(data, board);
                entries.add(new LeaderboardEntry(0, board.totalLabel(), board.format(total), total));
            }
            return new LeaderboardSnapshot(
                    type.id(),
                    ListPulseLeaderboardSettings.totalTitle(),
                    "",
                    "",
                    entries,
                    type.colorValue(),
                    false,
                    true,
                    0.0,
                    true
            );
        }

        double total = total(data, type);
        List<LeaderboardEntry> entries = topEntries(data, type, limit);
        return new LeaderboardSnapshot(
                type.id(),
                type.title(),
                type.totalLabel(),
                type.format(total),
                entries,
                type.colorValue(),
                data.showRanks(viewer.getUUID()),
                false,
                total,
                true
        );
    }

    public static LeaderboardType selected(ServerPlayer player) {
        return LeaderboardSavedData.get(player.server).selectedBoard(player.getUUID());
    }

    public static void setSelected(ServerPlayer player, LeaderboardType type) {
        LeaderboardSavedData data = LeaderboardSavedData.get(player.server);
        data.setSelectedBoard(player.getUUID(), type);
        player.refreshTabListName();
    }

    public static boolean visible(ServerPlayer player) {
        return LeaderboardSavedData.get(player.server).visible(player.getUUID());
    }

    public static void setVisible(ServerPlayer player, boolean visible) {
        LeaderboardSavedData.get(player.server).setVisible(player.getUUID(), visible);
    }

    public static boolean showRanks(ServerPlayer player) {
        return LeaderboardSavedData.get(player.server).showRanks(player.getUUID());
    }

    public static void setShowRanks(ServerPlayer player, boolean showRanks) {
        LeaderboardSavedData.get(player.server).setShowRanks(player.getUUID(), showRanks);
    }

    public static double total(LeaderboardSavedData data, LeaderboardType type) {
        double total = 0.0;
        for (PlayerStats stats : data.allStats()) {
            total += type.value(stats);
        }
        return total;
    }

    public static List<LeaderboardEntry> topEntries(LeaderboardSavedData data, LeaderboardType type, int limit) {
        List<Map.Entry<UUID, PlayerStats>> sorted = new ArrayList<>(data.entries());
        sorted.removeIf(entry -> type.value(entry.getValue()) <= 0.0);
        sorted.sort(Comparator
                .comparingDouble((Map.Entry<UUID, PlayerStats> entry) -> type.value(entry.getValue()))
                .reversed()
                .thenComparing(entry -> data.name(entry.getKey()), String.CASE_INSENSITIVE_ORDER));

        List<LeaderboardEntry> result = new ArrayList<>();
        int count = Math.min(Math.max(0, limit), sorted.size());
        for (int index = 0; index < count; index++) {
            Map.Entry<UUID, PlayerStats> entry = sorted.get(index);
            result.add(new LeaderboardEntry(
                    index + 1,
                    data.name(entry.getKey()),
                    type.format(type.value(entry.getValue())),
                    type.value(entry.getValue())
            ));
        }
        return result;
    }

    public static void reset(MinecraftServer server, UUID uuid, LeaderboardType type) {
        LeaderboardSavedData.get(server).resetPlayer(uuid, type);
    }

    public static void resetAll(MinecraftServer server, UUID uuid) {
        LeaderboardSavedData.get(server).resetAll(uuid);
    }

    public static void resetBoard(MinecraftServer server, LeaderboardType type) {
        LeaderboardSavedData.get(server).resetBoard(type);
    }

}
