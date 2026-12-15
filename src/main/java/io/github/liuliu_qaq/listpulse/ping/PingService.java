package io.github.liuliu_qaq.listpulse.ping;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.player.ListPulsePlayerStore;
import net.minecraft.network.protocol.game.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class PingService {
    private static final Map<UUID, PendingPing> PENDING = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);
    private static int probeTicks;
    private static int broadcastTicks;
    private static volatile boolean dirty;

    private PingService() {
    }

    public static void onServerTick(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }

        if (++probeTicks >= ListPulseConfig.pingProbeIntervalTicks) {
            probeTicks = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!ListPulsePlayerStore.activePingEnabled(player)) {
                    continue;
                }
                int id = NEXT_ID.getAndIncrement();
                PENDING.put(player.getUUID(), new PendingPing(id, System.nanoTime()));
                player.connection.send(new ClientboundPingPacket(id));
            }
        }

        if (++broadcastTicks >= ListPulseConfig.pingBroadcastIntervalTicks) {
            broadcastTicks = 0;
            if (dirty) {
                dirty = false;
                broadcastLatency(server);
            }
        }
    }

    public static void onPong(ServerPlayer player, int id) {
        PendingPing pending = PENDING.get(player.getUUID());
        if (pending == null || pending.id() != id) {
            return;
        }

        PENDING.remove(player.getUUID(), pending);
        long elapsedNanos = Math.max(0L, System.nanoTime() - pending.sentNanos());
        int rtt = (int) Math.min(60_000L, elapsedNanos / 1_000_000L);

        int oldLatency = player.latency;
        player.latency = oldLatency > 0 ? (oldLatency * 3 + rtt) / 4 : rtt;
        dirty = true;
    }

    public static void onPlayerLogout(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    public static void clearPending(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    public static void onServerStopping() {
        PENDING.clear();
        probeTicks = 0;
        broadcastTicks = 0;
        dirty = false;
    }

    private static void broadcastLatency(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }

        ClientboundPlayerInfoUpdatePacket packet = new ClientboundPlayerInfoUpdatePacket(
                EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LATENCY),
                server.getPlayerList().getPlayers()
        );
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(packet);
        }
    }

    private record PendingPing(int id, long sentNanos) {
    }
}
