package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class FakePlayerDetector {
    private static final String[] FAKE_CLASS_MARKERS = {
            "carpet",
            "carpetplayer",
            "fakeplayer",
            "fake_player",
            "fakeplayernet",
            "fakeplayerconnection",
            "curtain",
            "rollinggate",
            "rolling_gate",
            "bedsheet",
            "bed_sheet",
            "neoforgecarpet",
            "shadowplayer",
            "shadow_player",
            "carpet:"
    };

    private static final Map<Class<?>, Optional<Method>> IS_FAKE_METHOD_CACHE = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Boolean> FAKE_CLASS_CACHE = new ConcurrentHashMap<>();

    private FakePlayerDetector() {
    }

    public static boolean isFake(ServerPlayer player) {
        if (player == null) {
            return true;
        }

        if (invokeIsFakePlayer(player)) {
            return true;
        }

        if (isFakeClass(player.getClass())
                || (player.connection != null && isFakeClass(player.connection.getClass()))) {
            return true;
        }

        PlayerTeam team = player.server.getScoreboard().getPlayersTeam(player.getScoreboardName());
        return team != null && isFakeTeam(team.getName());
    }

    public static boolean isFakeTeam(String teamName) {
        if (teamName == null) {
            return false;
        }
        String normalized = teamName.toLowerCase(Locale.ROOT);
        return normalized.contains("scoreboard.fake")
                || normalized.contains("scoreboard.shadow")
                || normalized.contains("carpet.fake")
                || normalized.contains("carpet.shadow")
                || normalized.endsWith(".fake")
                || normalized.endsWith(".shadow");
    }

    public static boolean isAggregateName(String name) {
        return name != null && name.startsWith("总");
    }

    private static boolean invokeIsFakePlayer(ServerPlayer player) {
        Optional<Method> method = IS_FAKE_METHOD_CACHE.computeIfAbsent(player.getClass(), clazz -> {
            try {
                return Optional.of(clazz.getMethod("isFakePlayer"));
            } catch (ReflectiveOperationException ignored) {
                return Optional.empty();
            }
        });
        if (method.isEmpty()) {
            return false;
        }
        try {
            Object result = method.get().invoke(player);
            return result instanceof Boolean fake && fake;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private static boolean isFakeClass(Class<?> clazz) {
        return FAKE_CLASS_CACHE.computeIfAbsent(clazz, target -> containsFakeMarker(target.getName()));
    }

    private static boolean containsFakeMarker(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.toLowerCase(Locale.ROOT).replace("$", "");
        for (String marker : FAKE_CLASS_MARKERS) {
            if (normalized.contains(marker)) {
                return true;
            }
        }
        return false;
    }
}
