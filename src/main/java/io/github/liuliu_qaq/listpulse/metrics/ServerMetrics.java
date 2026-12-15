package io.github.liuliu_qaq.listpulse.metrics;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public record ServerMetrics(
        double tps,
        double mspt,
        long usedMemory,
        long maxMemory,
        int onlinePlayers,
        int maxPlayers,
        long uptimeMillis,
        int loadedChunks,
        int entityCount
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

        int loadedChunks = 0;
        int entityCount = 0;
        for (ServerLevel level : server.getAllLevels()) {
            loadedChunks += level.getChunkSource().getLoadedChunksCount();
            for (Entity ignored : level.getAllEntities()) {
                entityCount++;
            }
        }

        long uptimeMillis = Math.max(0L, System.currentTimeMillis() - ListPulseMod.startTime());
        return new ServerMetrics(
                tps,
                mspt,
                usedMemory,
                maxMemory,
                server.getPlayerCount(),
                server.getMaxPlayers(),
                uptimeMillis,
                loadedChunks,
                entityCount
        );
    }

    public int memoryPercent() {
        if (maxMemory <= 0L || maxMemory >= Long.MAX_VALUE / 2L) {
            return 0;
        }
        return (int) Math.min(100L, Math.round(usedMemory * 100.0 / maxMemory));
    }
}
