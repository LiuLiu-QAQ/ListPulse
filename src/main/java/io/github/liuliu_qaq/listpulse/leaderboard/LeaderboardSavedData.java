package io.github.liuliu_qaq.listpulse.leaderboard;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class LeaderboardSavedData extends SavedData {
    private static final String DATA_NAME = "listpulse_leaderboards";
    private static final int VERSION = 1;

    private final Map<UUID, PlayerStats> stats = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, String> selectedBoards = new HashMap<>();
    private final Map<UUID, Boolean> showRanks = new HashMap<>();
    private final Map<UUID, Boolean> visible = new HashMap<>();
    private boolean fzImported;

    public static LeaderboardSavedData get(MinecraftServer server) {
        return server.overworld()
                .getDataStorage()
                .computeIfAbsent(LeaderboardSavedData::load, LeaderboardSavedData::new, DATA_NAME);
    }

    public static LeaderboardSavedData load(CompoundTag tag) {
        LeaderboardSavedData data = new LeaderboardSavedData();
        data.fzImported = tag.getBoolean("fzImported");
        ListTag players = tag.getList("players", 10);
        for (int index = 0; index < players.size(); index++) {
            CompoundTag entry = players.getCompound(index);
            UUID uuid = entry.getUUID("uuid");
            if (uuid == null) {
                continue;
            }
            String name = entry.getString("name");
            PlayerStats playerStats = PlayerStats.load(entry.getCompound("stats"));
            data.stats.put(uuid, playerStats);
            data.names.put(uuid, name);
            if (entry.contains("selectedBoard")) {
                data.selectedBoards.put(uuid, entry.getString("selectedBoard"));
            }
            if (entry.contains("showRanks")) {
                data.showRanks.put(uuid, entry.getBoolean("showRanks"));
            }
            if (entry.contains("visible")) {
                data.visible.put(uuid, entry.getBoolean("visible"));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("version", VERSION);
        tag.putBoolean("fzImported", fzImported);
        ListTag players = new ListTag();
        for (Map.Entry<UUID, PlayerStats> entry : stats.entrySet()) {
            UUID uuid = entry.getKey();
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("uuid", uuid);
            playerTag.putString("name", names.getOrDefault(uuid, ""));
            playerTag.put("stats", entry.getValue().save());
            playerTag.putString("selectedBoard", selectedBoards.getOrDefault(uuid, LeaderboardType.ACTIVE.id()));
            playerTag.putBoolean("showRanks", showRanks.getOrDefault(uuid, false));
            playerTag.putBoolean("visible", visible.getOrDefault(uuid, defaultVisible()));
            players.add(playerTag);
        }
        tag.put("players", players);
        return tag;
    }

    public PlayerStats stats(UUID uuid) {
        PlayerStats playerStats = stats.get(uuid);
        if (playerStats == null) {
            playerStats = new PlayerStats();
            stats.put(uuid, playerStats);
            setDirty();
        }
        return playerStats;
    }

    public PlayerStats stats(String name, UUID fallbackUuid) {
        UUID uuid = resolveUuid(name, fallbackUuid);
        names.put(uuid, name);
        return stats(uuid);
    }

    public UUID resolveUuid(String name, UUID fallbackUuid) {
        for (Map.Entry<UUID, String> entry : names.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                return entry.getKey();
            }
        }
        return fallbackUuid;
    }

    public UUID findByName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        for (Map.Entry<UUID, String> entry : names.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public void ensurePlayer(ServerPlayer player) {
        UUID uuid = player.getUUID();
        String name = player.getGameProfile().getName();
        UUID existing = findByName(name);
        if (existing != null
                && !existing.equals(uuid)
                && existing.equals(offlineUuid(name))) {
            merge(existing, uuid);
        }
        String previousName = names.put(uuid, name);
        if (previousName == null) {
            stats.computeIfAbsent(uuid, ignored -> new PlayerStats());
            setDirty();
        } else if (!previousName.equals(name)) {
            setDirty();
        }
    }

    public void merge(UUID from, UUID to) {
        if (from.equals(to)) {
            return;
        }
        PlayerStats source = stats.remove(from);
        if (source != null) {
            stats(to).merge(source);
        }
        String name = names.remove(from);
        if (name != null) {
            names.put(to, name);
        }
        String selected = selectedBoards.remove(from);
        if (selected != null) {
            selectedBoards.putIfAbsent(to, selected);
        }
        Boolean ranks = showRanks.remove(from);
        if (ranks != null) {
            showRanks.putIfAbsent(to, ranks);
        }
        Boolean shown = visible.remove(from);
        if (shown != null) {
            visible.putIfAbsent(to, shown);
        }
        setDirty();
    }

    public Collection<PlayerStats> allStats() {
        return new ArrayList<>(stats.values());
    }

    public Collection<Map.Entry<UUID, PlayerStats>> entries() {
        return new ArrayList<>(stats.entrySet());
    }

    public String name(UUID uuid) {
        return names.getOrDefault(uuid, "");
    }

    public LeaderboardType selectedBoard(UUID uuid) {
        return LeaderboardType.byId(selectedBoards.getOrDefault(uuid, LeaderboardType.ACTIVE.id()));
    }

    public void setSelectedBoard(UUID uuid, LeaderboardType type) {
        selectedBoards.put(uuid, type.id());
        setDirty();
    }

    public boolean showRanks(UUID uuid) {
        return showRanks.getOrDefault(uuid, false);
    }

    public void setShowRanks(UUID uuid, boolean value) {
        showRanks.put(uuid, value);
        setDirty();
    }

    public boolean visible(UUID uuid) {
        return visible.getOrDefault(uuid, defaultVisible());
    }

    public void setVisible(UUID uuid, boolean value) {
        visible.put(uuid, value);
        setDirty();
    }

    public boolean fzImported() {
        return fzImported;
    }

    public void markFzImported() {
        fzImported = true;
        setDirty();
    }

    public void resetPlayer(UUID uuid, LeaderboardType type) {
        PlayerStats playerStats = stats.get(uuid);
        if (playerStats == null) {
            return;
        }
        playerStats.reset(type);
        setDirty();
    }

    public void resetAll(UUID uuid) {
        PlayerStats playerStats = stats.get(uuid);
        if (playerStats != null) {
            playerStats.resetAll();
            setDirty();
        }
    }

    public void resetBoard(LeaderboardType type) {
        for (PlayerStats playerStats : stats.values()) {
            playerStats.reset(type);
        }
        setDirty();
    }

    public static UUID offlineUuid(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    private static boolean defaultVisible() {
        return ListPulseConfig.boardEnabled;
    }

    private LeaderboardSavedData() {
    }
}
