package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

import java.lang.reflect.Method;
import java.util.Locale;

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

    private FakePlayerDetector() {
    }

    public static boolean isFake(ServerPlayer player) {
        if (player == null) {
            return true;
        }

        try {
            Method method = player.getClass().getMethod("isFakePlayer");
            Object result = method.invoke(player);
            if (result instanceof Boolean fake && fake) {
                return true;
            }
        } catch (ReflectiveOperationException ignored) {
            // Older Forge/Carpet ports do not expose this method.
        }

        if (containsFakeMarker(player.getClass().getName())
                || containsFakeMarker(player.connection.getClass().getName())) {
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
