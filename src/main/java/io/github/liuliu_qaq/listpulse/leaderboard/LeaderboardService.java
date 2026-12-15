package io.github.liuliu_qaq.listpulse.leaderboard;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class LeaderboardService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter EXPORT_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private LeaderboardService() {
    }

    public static LeaderboardSnapshot snapshot(ServerPlayer viewer, LeaderboardType type, int limit) {
        LeaderboardSavedData data = LeaderboardSavedData.get(viewer.server);
        LeaderboardType effectiveType = type.enabled() ? type : LeaderboardType.firstEnabled();

        if (effectiveType.totalBoard()) {
            List<LeaderboardEntry> entries = new ArrayList<>();
            for (LeaderboardType board : LeaderboardType.enabledPlayerBoards()) {
                double total = total(data, board);
                entries.add(new LeaderboardEntry(0, board.totalLabel(), board.format(total), total));
            }
            return new LeaderboardSnapshot(
                    effectiveType.id(),
                    ListPulseLeaderboardSettings.totalTitle(),
                    "",
                    "",
                    entries,
                    null,
                    effectiveType.colorValue(),
                    false,
                    true,
                    0.0,
                    true
            );
        }

        double total = total(data, effectiveType);
        List<Map.Entry<UUID, PlayerStats>> sorted = sortedEntries(data, effectiveType);
        int count = Math.min(Math.max(0, limit), sorted.size());
        List<LeaderboardEntry> entries = new ArrayList<>(count);
        boolean viewerInTop = false;
        UUID viewerUuid = viewer.getUUID();

        for (int index = 0; index < count; index++) {
            Map.Entry<UUID, PlayerStats> entry = sorted.get(index);
            if (viewerUuid.equals(entry.getKey())) {
                viewerInTop = true;
            }
            double val = effectiveType.value(entry.getValue());
            entries.add(new LeaderboardEntry(
                    index + 1,
                    data.name(entry.getKey()),
                    effectiveType.format(val),
                    val
            ));
        }

        LeaderboardEntry personalEntry = null;
        if (ListPulseConfig.showPersonalRank && !viewerInTop) {
            for (int index = count; index < sorted.size(); index++) {
                Map.Entry<UUID, PlayerStats> entry = sorted.get(index);
                if (viewerUuid.equals(entry.getKey())) {
                    double val = effectiveType.value(entry.getValue());
                    personalEntry = new LeaderboardEntry(
                            index + 1,
                            data.name(entry.getKey()),
                            effectiveType.format(val),
                            val
                    );
                    break;
                }
            }
        }

        return new LeaderboardSnapshot(
                effectiveType.id(),
                effectiveType.title(),
                effectiveType.totalLabel(),
                effectiveType.format(total),
                entries,
                personalEntry,
                effectiveType.colorValue(),
                data.showRanks(viewerUuid),
                false,
                total,
                true
        );
    }

    public static LeaderboardType selected(ServerPlayer player) {
        LeaderboardType selected = LeaderboardSavedData.get(player.server).selectedBoard(player.getUUID());
        return selected.enabled() ? selected : LeaderboardType.firstEnabled();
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

    public static int playerRank(LeaderboardSavedData data, UUID uuid, LeaderboardType type) {
        if (uuid == null || type.totalBoard()) {
            return -1;
        }
        List<Map.Entry<UUID, PlayerStats>> sorted = sortedEntries(data, type);
        for (int i = 0; i < sorted.size(); i++) {
            if (uuid.equals(sorted.get(i).getKey())) {
                return i + 1;
            }
        }
        return -1;
    }

    public static List<LeaderboardEntry> topEntries(LeaderboardSavedData data, LeaderboardType type, int limit) {
        List<Map.Entry<UUID, PlayerStats>> sorted = sortedEntries(data, type);
        List<LeaderboardEntry> result = new ArrayList<>();
        int count = Math.min(Math.max(0, limit), sorted.size());
        for (int index = 0; index < count; index++) {
            Map.Entry<UUID, PlayerStats> entry = sorted.get(index);
            double val = type.value(entry.getValue());
            result.add(new LeaderboardEntry(
                    index + 1,
                    data.name(entry.getKey()),
                    type.format(val),
                    val
            ));
        }
        return result;
    }

    private static List<Map.Entry<UUID, PlayerStats>> sortedEntries(LeaderboardSavedData data, LeaderboardType type) {
        List<Map.Entry<UUID, PlayerStats>> sorted = new ArrayList<>(data.entries());
        sorted.removeIf(entry -> type.value(entry.getValue()) <= 0.0);
        sorted.sort(Comparator
                .comparingDouble((Map.Entry<UUID, PlayerStats> entry) -> type.value(entry.getValue()))
                .reversed()
                .thenComparing(entry -> data.name(entry.getKey()), String.CASE_INSENSITIVE_ORDER));
        return sorted;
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

    public static Path export(MinecraftServer server, String format) throws IOException {
        String normalized = format.trim().toLowerCase(Locale.ROOT);
        Path dir = FMLPaths.CONFIGDIR.get().resolve("listpulse-exports");
        Files.createDirectories(dir);
        String timestamp = LocalDateTime.now().format(EXPORT_TIME_FORMAT);
        Path file = dir.resolve("leaderboards-" + timestamp + "." + normalized);

        LeaderboardSavedData data = LeaderboardSavedData.get(server);
        List<LeaderboardType> boards = LeaderboardType.playerBoards();

        if ("csv".equals(normalized)) {
            writeCsv(file, data, boards);
        } else {
            writeJson(file, data, boards);
        }
        return file;
    }

    private static void writeJson(Path file, LeaderboardSavedData data, List<LeaderboardType> boards) throws IOException {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<UUID, PlayerStats> entry : data.entries()) {
            UUID uuid = entry.getKey();
            PlayerStats stats = entry.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("uuid", uuid.toString());
            row.put("name", data.name(uuid));
            for (LeaderboardType board : boards) {
                row.put(board.id(), board.value(stats));
            }
            rows.add(row);
        }
        rows.sort(Comparator.comparing(row -> String.valueOf(row.get("name")), String.CASE_INSENSITIVE_ORDER));

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("exportedAt", LocalDateTime.now().toString());
        root.put("players", rows);

        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(root, writer);
        }
    }

    private static void writeCsv(Path file, LeaderboardSavedData data, List<LeaderboardType> boards) throws IOException {
        List<Map.Entry<UUID, PlayerStats>> entries = new ArrayList<>(data.entries());
        entries.sort(Comparator.comparing(e -> data.name(e.getKey()), String.CASE_INSENSITIVE_ORDER));

        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("uuid,name");
            for (LeaderboardType board : boards) {
                writer.write(",");
                writer.write(board.id());
            }
            writer.write("\n");

            for (Map.Entry<UUID, PlayerStats> entry : entries) {
                UUID uuid = entry.getKey();
                PlayerStats stats = entry.getValue();
                writer.write(uuid.toString());
                writer.write(",");
                writer.write(csvEscape(data.name(uuid)));
                for (LeaderboardType board : boards) {
                    writer.write(",");
                    double value = board.value(stats);
                    if (board.decimalScoreboard()) {
                        writer.write(String.format(Locale.ROOT, "%.2f", value));
                    } else {
                        writer.write(Long.toString(Math.round(value)));
                    }
                }
                writer.write("\n");
            }
        }
    }

    private static String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
