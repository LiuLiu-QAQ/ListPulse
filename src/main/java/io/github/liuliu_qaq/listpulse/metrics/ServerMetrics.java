package io.github.liuliu_qaq.listpulse.metrics;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraft.server.MinecraftServer;

public record ServerMetrics(
        double tps,
        double mspt,
        long usedMemory,
        long maxMemory,
        int onlinePlayers,
        int maxPlayers,
        long uptimeMillis
) {
    public static ServerMetrics capture(MinecraftServer server) {
        double mspt = Math.max(0.0, server.getAverageTickTime());
        double tps = Math.min(20.0, 1000.0 / Math.max(50.0, mspt));

        Runtime runtime = Runtime.getRuntime();
        long usedMemory = Math.max(0L, runtime.totalMemory() - runtime.freeMemory());
        long maxMemory = runtime.maxMemory();
        if (maxMemory <= 0L) {
            maxMemory = runtime.totalMemory();
        }

        long uptimeMillis = Math.max(0L, System.currentTimeMillis() - ListPulseMod.startTime());
        return new ServerMetrics(
                tps,
                mspt,
                usedMemory,
                maxMemory,
                server.getPlayerCount(),
                server.getMaxPlayers(),
                uptimeMillis
        );
    }

    public int memoryPercent() {
        if (maxMemory <= 0L || maxMemory >= Long.MAX_VALUE / 2L) {
            return 0;
        }
        return (int) Math.min(100L, Math.round(usedMemory * 100.0 / maxMemory));
    }
}
