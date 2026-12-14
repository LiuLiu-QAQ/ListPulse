package io.github.liuliu_qaq.listpulse.admin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ListPulseAdminStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("listpulse-admins.json");
    private static final Set<String> ADMINS = ConcurrentHashMap.newKeySet();

    private ListPulseAdminStore() {
    }

    public static void load() {
        ADMINS.clear();
        if (!Files.exists(PATH)) {
            return;
        }

        try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
            String[] names = GSON.fromJson(reader, String[].class);
            if (names == null) {
                return;
            }
            for (String name : names) {
                if (name != null && !name.isBlank()) {
                    ADMINS.add(normalize(name));
                }
            }
        } catch (Exception exception) {
            ListPulseMod.LOGGER.warn("Failed to load ListPulse admin whitelist", exception);
        }
    }

    public static boolean isAdmin(String playerName) {
        return playerName != null && ADMINS.contains(normalize(playerName));
    }

    public static boolean add(String playerName) {
        boolean added = ADMINS.add(normalize(playerName));
        if (added) {
            save();
        }
        return added;
    }

    public static boolean remove(String playerName) {
        boolean removed = ADMINS.remove(normalize(playerName));
        if (removed) {
            save();
        }
        return removed;
    }

    private static String normalize(String playerName) {
        return playerName.trim().toLowerCase(Locale.ROOT);
    }

    private static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(ADMINS.stream().sorted().toArray(String[]::new), writer);
            }
        } catch (IOException exception) {
            ListPulseMod.LOGGER.error("Failed to save ListPulse admin whitelist", exception);
        }
    }
}
