package io.github.liuliu_qaq.listpulse.leaderboard;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class FzLeaderboardImporter {
    private static final String ACTIVATION = "fzsd.module.scoreboard.display.activation";
    private static final String FLIGHT = "fzsd.module.scoreboard.display.aviating_distance";
    private static final String DAMAGE = "fzsd.module.scoreboard.display.damage_taken";
    private static final String DEATHS = "fzsd.module.scoreboard.display.death_count";
    private static final String MINING = "fzsd.module.scoreboard.display.dig_count";
    private static final String FISHING = "fzsd.module.scoreboard.display.fishing_count";
    private static final String KILLS = "fzsd.module.scoreboard.display.kill_count";
    private static final String PLACEMENT = "fzsd.module.scoreboard.display.placement_count";
    private static final String TRADES = "fzsd.module.scoreboard.display.trade_count";
    private static final String PLAY_TICKS = "fzsd.event.play_ticks";

    private FzLeaderboardImporter() {
    }

    public static void importIfNeeded(MinecraftServer server, LeaderboardSavedData data) {
        if (data.fzImported()) {
            return;
        }

        Scoreboard scoreboard = server.getScoreboard();
        Map<String, Map<String, Integer>> values = new HashMap<>();
        boolean found = false;
        for (String objectiveName : new String[]{
                ACTIVATION, FLIGHT, DAMAGE, DEATHS, MINING, FISHING, KILLS, PLACEMENT, TRADES
        }) {
            Objective objective = scoreboard.getObjective(objectiveName);
            if (objective == null) {
                continue;
            }
            found = true;
            values.put(objectiveName, scores(scoreboard, objective));
        }
        Objective playTicksObjective = scoreboard.getObjective(PLAY_TICKS);
        if (playTicksObjective != null) {
            values.put(PLAY_TICKS, scores(scoreboard, playTicksObjective));
        }
        if (!found) {
            return;
        }

        Map<String, Integer> playTicks = values.getOrDefault(PLAY_TICKS, Map.of());
        for (String name : values.values().stream().flatMap(map -> map.keySet().stream()).distinct().toList()) {
            if (!isRealFzPlayer(scoreboard, name)) {
                continue;
            }

            Optional<com.mojang.authlib.GameProfile> profile = server.getProfileCache().get(name);
            UUID uuid = profile.map(com.mojang.authlib.GameProfile::getId)
                    .orElseGet(() -> LeaderboardSavedData.offlineUuid(name));
            PlayerStats stats = data.stats(name, uuid);

            int activeHours = value(values, ACTIVATION, name);
            int remainderTicks = playTicks.getOrDefault(name, 0);
            stats.addActiveMillis(activeHours * 3_600_000L + remainderTicks * 50L);
            stats.addFlightCm(value(values, FLIGHT, name) * 200.0);
            stats.addDamageTaken(value(values, DAMAGE, name));
            for (int index = 0; index < value(values, DEATHS, name); index++) {
                stats.addDeath();
            }
            for (int index = 0; index < value(values, MINING, name); index++) {
                stats.addMined();
            }
            for (int index = 0; index < value(values, FISHING, name); index++) {
                stats.addFish();
            }
            for (int index = 0; index < value(values, KILLS, name); index++) {
                stats.addKill();
            }
            for (int index = 0; index < value(values, PLACEMENT, name); index++) {
                stats.addPlaced();
            }
            for (int index = 0; index < value(values, TRADES, name); index++) {
                stats.addTrade();
            }
        }

        data.markFzImported();
        data.setDirty();
        ListPulseMod.LOGGER.info("Imported FZ leaderboard data into ListPulse");
    }

    private static Map<String, Integer> scores(Scoreboard scoreboard, Objective objective) {
        Map<String, Integer> result = new HashMap<>();
        for (Score score : scoreboard.getPlayerScores(objective)) {
            result.put(score.getOwner(), score.getScore());
        }
        return result;
    }

    private static int value(Map<String, Map<String, Integer>> values, String objective, String name) {
        return values.getOrDefault(objective, Map.of()).getOrDefault(name, 0);
    }

    private static boolean isRealFzPlayer(Scoreboard scoreboard, String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        if (FakePlayerDetector.isAggregateName(name)) {
            return false;
        }
        PlayerTeam team = scoreboard.getPlayersTeam(name);
        if (team != null && FakePlayerDetector.isFakeTeam(team.getName())) {
            return false;
        }
        return true;
    }
}
