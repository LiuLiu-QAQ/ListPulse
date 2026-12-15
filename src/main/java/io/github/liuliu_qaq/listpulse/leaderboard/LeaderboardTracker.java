package io.github.liuliu_qaq.listpulse.leaderboard;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = ListPulseMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LeaderboardTracker {
    private static final int DIRTY_SYNC_INTERVAL_TICKS = 20;
    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
    private static int dirtyTicks;

    private LeaderboardTracker() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || FakePlayerDetector.isFake(player)) {
            return;
        }
        LeaderboardSavedData data = LeaderboardSavedData.get(player.server);
        data.ensurePlayer(player);
        SESSIONS.put(player.getUUID(), new Session(
                System.currentTimeMillis(),
                player.getX(),
                player.getY(),
                player.getZ(),
                player.level().dimension().location().toString()
        ));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            flush(player);
            SESSIONS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            flush(player);
        }
        SESSIONS.clear();
        dirtyTicks = 0;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !ListPulseConfig.enabled) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        LeaderboardSavedData data = LeaderboardSavedData.get(server);
        long now = System.currentTimeMillis();
        boolean updatedAny = false;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (FakePlayerDetector.isFake(player)) {
                continue;
            }
            updatedAny = true;
            data.ensurePlayer(player);
            Session session = SESSIONS.computeIfAbsent(player.getUUID(), ignored -> new Session(
                    now,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    player.level().dimension().location().toString()
            ));

            PlayerStats stats = data.stats(player.getUUID());
            stats.addActiveMillis(now - session.lastMillis);
            session.lastMillis = now;

            String dimension = player.level().dimension().location().toString();
            double dx = player.getX() - session.lastX;
            double dy = player.getY() - session.lastY;
            double dz = player.getZ() - session.lastZ;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (!dimension.equals(session.dimension) || distance > 64.0) {
                session.updatePosition(player, dimension);
                continue;
            }

            if (FlightDetector.isFlying(player)) {
                stats.addFlightCm(distance * 100.0);
            } else if (!player.isSpectator()) {
                stats.addWalkCm((player.getVehicle() == null ? horizontal : distance) * 100.0);
            }
            session.updatePosition(player, dimension);
        }

        if (updatedAny && ++dirtyTicks >= DIRTY_SYNC_INTERVAL_TICKS) {
            dirtyTicks = 0;
            data.setDirty();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!ListPulseConfig.enabled || event.isCanceled()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && !FakePlayerDetector.isFake(player)
                && event.getAmount() > 0.0F) {
            stats(player).addDamageTaken(event.getAmount());
            markDirty(player.server);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!ListPulseConfig.enabled || event.isCanceled()) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer player) {
            if (FakePlayerDetector.isFake(player)) {
                return;
            }
            stats(player).addDeath();
            markDirty(player.server);
        }

        Killer killer = resolveKiller(event.getSource());
        if (killer != null && victim.getServer() != null) {
            LeaderboardSavedData data = LeaderboardSavedData.get(victim.getServer());
            if (killer.name() != null && !killer.name().isBlank()) {
                data.stats(killer.name(), killer.uuid()).addKill();
            } else {
                data.stats(killer.uuid()).addKill();
            }
            data.setDirty();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTotem(LivingUseTotemEvent event) {
        if (!ListPulseConfig.enabled || event.isCanceled()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player && !FakePlayerDetector.isFake(player)) {
            stats(player).addTotemUse();
            markDirty(player.server);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!ListPulseConfig.enabled || event.isCanceled()) {
            return;
        }
        Player player = event.getPlayer();
        if (player instanceof ServerPlayer serverPlayer && !FakePlayerDetector.isFake(serverPlayer)) {
            stats(serverPlayer).addMined();
            markDirty(serverPlayer.server);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!ListPulseConfig.enabled || event.isCanceled()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && !FakePlayerDetector.isFake(player)) {
            BlockState placed = event.getPlacedBlock();
            if (!placed.isAir()) {
                stats(player).addPlaced();
                markDirty(player.server);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFish(ItemFishedEvent event) {
        if (!ListPulseConfig.enabled || event.isCanceled() || event.getDrops().isEmpty()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player && !FakePlayerDetector.isFake(player)) {
            stats(player).addFish();
            markDirty(player.server);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!ListPulseConfig.enabled) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && !FakePlayerDetector.isFake(player)) {
            stats(player).addTrade();
            markDirty(player.server);
        }
    }

    public static void addPiglinBarter(ServerPlayer player) {
        if (ListPulseConfig.enabled
                && ListPulseConfig.includePiglinBarter
                && player != null
                && !FakePlayerDetector.isFake(player)) {
            stats(player).addTrade();
            markDirty(player.server);
        }
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        if (!ListPulseConfig.enabled || !ListPulseConfig.colorTabNames) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || FakePlayerDetector.isFake(player)) {
            return;
        }
        LeaderboardType type = LeaderboardService.selected(player);
        Component coloredName = Component.literal(player.getGameProfile().getName()).withStyle(type.color());
        PlayerTeam team = player.server.getScoreboard().getPlayersTeam(player.getScoreboardName());
        event.setDisplayName(team != null ? PlayerTeam.formatNameForTeam(team, coloredName) : coloredName);
    }

    private static PlayerStats stats(ServerPlayer player) {
        LeaderboardSavedData data = LeaderboardSavedData.get(player.server);
        data.ensurePlayer(player);
        return data.stats(player.getUUID());
    }

    private static void markDirty(MinecraftServer server) {
        if (server != null) {
            LeaderboardSavedData.get(server).setDirty();
        }
    }

    private static Killer resolveKiller(DamageSource source) {
        return source == null ? null : resolveKiller(source.getEntity(), 0);
    }

    private static Killer resolveKiller(Entity entity, int depth) {
        if (entity == null || depth > 4) {
            return null;
        }
        if (entity instanceof ServerPlayer player) {
            return FakePlayerDetector.isFake(player)
                    ? null
                    : new Killer(player.getUUID(), player.getGameProfile().getName());
        }
        if (entity instanceof Projectile projectile) {
            Killer owner = resolveKiller(projectile.getOwner(), depth + 1);
            if (owner != null) {
                return owner;
            }
        }

        UUID ownerUuid = ownerUuid(entity);
        MinecraftServer server = entity.getServer();
        if (ownerUuid == null || server == null) {
            return null;
        }

        ServerPlayer onlineOwner = server.getPlayerList().getPlayer(ownerUuid);
        if (onlineOwner != null) {
            return FakePlayerDetector.isFake(onlineOwner)
                    ? null
                    : new Killer(onlineOwner.getUUID(), onlineOwner.getGameProfile().getName());
        }
        return server.getProfileCache()
                .get(ownerUuid)
                .map(profile -> new Killer(profile.getId(), profile.getName()))
                .orElse(new Killer(ownerUuid, null));
    }

    private static UUID ownerUuid(Entity entity) {
        if (entity instanceof OwnableEntity ownable) {
            UUID uuid = ownable.getOwnerUUID();
            if (uuid != null) {
                return uuid;
            }
        }
        try {
            Method method = entity.getClass().getMethod("getOwnerUUID");
            Object result = method.invoke(entity);
            if (result instanceof UUID uuid) {
                return uuid;
            }
        } catch (ReflectiveOperationException ignored) {
        }
        try {
            Method method = entity.getClass().getMethod("getOwner");
            Object result = method.invoke(entity);
            if (result instanceof Entity owner) {
                return owner.getUUID();
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return null;
    }

    private static void flush(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || FakePlayerDetector.isFake(player)) {
            return;
        }
        long now = System.currentTimeMillis();
        LeaderboardSavedData data = LeaderboardSavedData.get(player.server);
        data.ensurePlayer(player);
        data.stats(player.getUUID()).addActiveMillis(now - session.lastMillis);
        session.lastMillis = now;
        data.setDirty();
    }

    private static final class Session {
        private long lastMillis;
        private double lastX;
        private double lastY;
        private double lastZ;
        private String dimension;

        private Session(long lastMillis, double lastX, double lastY, double lastZ, String dimension) {
            this.lastMillis = lastMillis;
            this.lastX = lastX;
            this.lastY = lastY;
            this.lastZ = lastZ;
            this.dimension = dimension;
        }

        private void updatePosition(ServerPlayer player, String dimension) {
            this.lastX = player.getX();
            this.lastY = player.getY();
            this.lastZ = player.getZ();
            this.dimension = dimension;
        }
    }

    private record Killer(UUID uuid, String name) {
    }
}
