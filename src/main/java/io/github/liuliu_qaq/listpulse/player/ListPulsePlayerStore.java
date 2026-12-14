package io.github.liuliu_qaq.listpulse.player;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.liuliu_qaq.listpulse.ListPulseMod;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public final class ListPulsePlayerStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Map<String, Preferences>>() {
    }.getType();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("listpulse-players.json");
    private static final Map<String, Preferences> PREFERENCES = new ConcurrentHashMap<>();
    private static final Object SAVE_LOCK = new Object();

    private ListPulsePlayerStore() {
    }

    public static void load() {
        PREFERENCES.clear();
        if (!Files.exists(PATH)) {
            return;
        }

        try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
            Map<String, Preferences> loaded = GSON.fromJson(reader, TYPE);
            if (loaded == null) {
                return;
            }
            for (Map.Entry<String, Preferences> entry : loaded.entrySet()) {
                if (entry.getKey() != null && !entry.getKey().isBlank() && entry.getValue() != null) {
                    PREFERENCES.put(entry.getKey(), entry.getValue());
                }
            }
        } catch (Exception exception) {
            ListPulseMod.LOGGER.warn("Failed to load ListPulse player preferences", exception);
        }
    }

    public static Preferences get(ServerPlayer player) {
        String key = player.getUUID().toString();
        String name = player.getGameProfile().getName();
        Preferences preferences = PREFERENCES.get(key);

        if (preferences == null) {
            preferences = new Preferences();
            preferences.name = name;
            preferences.footerEnabled = ListPulseConfig.enabled;
            preferences.boardEnabled = ListPulseConfig.boardEnabled;
            preferences.activePingEnabled = ListPulseConfig.activePing;
            PREFERENCES.put(key, preferences);
            save();
        } else if (!name.equals(preferences.name)) {
            preferences.name = name;
            save();
        }
        return preferences;
    }

    public static boolean footerEnabled(ServerPlayer player) {
        return get(player).footerEnabled();
    }

    public static boolean boardEnabled(ServerPlayer player) {
        return get(player).boardEnabled();
    }

    public static boolean activePingEnabled(ServerPlayer player) {
        return get(player).activePingEnabled();
    }

    public static void setFooterEnabled(ServerPlayer player, boolean enabled) {
        get(player).footerEnabled = enabled;
        save();
    }

    public static void setBoardEnabled(ServerPlayer player, boolean enabled) {
        get(player).boardEnabled = enabled;
        save();
    }

    public static void setActivePingEnabled(ServerPlayer player, boolean enabled) {
        get(player).activePingEnabled = enabled;
        save();
    }

    public static void save() {
        synchronized (SAVE_LOCK) {
            try {
                Files.createDirectories(PATH.getParent());
                Map<String, Preferences> snapshot = new TreeMap<>(PREFERENCES);
                try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
                    GSON.toJson(snapshot, TYPE, writer);
                }
            } catch (IOException exception) {
                ListPulseMod.LOGGER.error("Failed to save ListPulse player preferences", exception);
            }
        }
    }

    public static final class Preferences {
        private String name = "";
        private Boolean footerEnabled;
        private Boolean boardEnabled;
        private Boolean activePingEnabled;

        public Preferences() {
        }

        public boolean footerEnabled() {
            return footerEnabled == null ? ListPulseConfig.enabled : footerEnabled;
        }

        public boolean boardEnabled() {
            return boardEnabled == null ? ListPulseConfig.boardEnabled : boardEnabled;
        }

        public boolean activePingEnabled() {
            return activePingEnabled == null ? ListPulseConfig.activePing : activePingEnabled;
        }
    }
}
