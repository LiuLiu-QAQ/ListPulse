package io.github.liuliu_qaq.listpulse;

import com.mojang.logging.LogUtils;
import io.github.liuliu_qaq.listpulse.admin.ListPulseAdminStore;
import io.github.liuliu_qaq.listpulse.command.ListPulseCommand;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.leaderboard.FzLeaderboardImporter;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardDisplayService;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardSavedData;
import io.github.liuliu_qaq.listpulse.metrics.ServerMetrics;
import io.github.liuliu_qaq.listpulse.ping.PingService;
import io.github.liuliu_qaq.listpulse.player.ListPulsePlayerStore;
import io.github.liuliu_qaq.listpulse.tab.TabFooterFormatter;
import io.github.liuliu_qaq.listpulse.tab.TabFooterWrapper;
import io.github.liuliu_qaq.listpulse.welcome.WelcomeService;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod(ListPulseMod.MODID)
public final class ListPulseMod {
    public static final String MODID = "listpulse";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final long START_TIME = System.currentTimeMillis();
    private static final Set<UUID> FOOTER_VISIBLE = ConcurrentHashMap.newKeySet();
    private int updateTicks;

    public ListPulseMod(FMLJavaModLoadingContext context) {
        ListPulseAdminStore.load();
        ListPulsePlayerStore.load();
        context.registerConfig(ModConfig.Type.COMMON, ListPulseConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.liuliu_qaq.listpulse.client.ListPulseClient.registerConfigScreen(context));
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("ListPulse initialized");
    }

    public static long startTime() {
        return START_TIME;
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ListPulseCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !ListPulseConfig.enabled) {
            return;
        }

        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }

        PingService.onServerTick(server);
        LeaderboardDisplayService.onServerTick(server);

        if (++updateTicks < ListPulseConfig.updateIntervalTicks) {
            return;
        }
        updateTicks = 0;

        ServerMetrics metrics = ServerMetrics.capture(server);
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        if (ListPulseConfig.headerFormat.isEmpty() && ListPulseConfig.footerFormat.isEmpty()) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (FOOTER_VISIBLE.remove(player.getUUID())) {
                    clearFooter(player);
                }
            }
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ListPulsePlayerStore.footerEnabled(player)) {
                sendFooter(player, metrics);
            } else if (FOOTER_VISIBLE.remove(player.getUUID())) {
                clearFooter(player);
            }
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        LeaderboardSavedData data = LeaderboardSavedData.get(event.getServer());
        FzLeaderboardImporter.importIfNeeded(event.getServer(), data);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ListPulseConfig.enabled) {
            return;
        }
        ListPulsePlayerStore.get(player);
        if (ListPulseConfig.welcomeEnabled) {
            WelcomeService.send(player);
        }
        LeaderboardDisplayService.onLogin(player);
        if (ListPulsePlayerStore.footerEnabled(player)
                && !(ListPulseConfig.headerFormat.isEmpty() && ListPulseConfig.footerFormat.isEmpty())) {
            sendFooter(player, ServerMetrics.capture(player.server));
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PingService.onPlayerLogout(player);
            LeaderboardDisplayService.onLogout(player);
            FOOTER_VISIBLE.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        ListPulsePlayerStore.save();
        FOOTER_VISIBLE.clear();
    }

    public static void refreshFooter(ServerPlayer player) {
        if (!ListPulseConfig.enabled || !ListPulsePlayerStore.footerEnabled(player)
                || (ListPulseConfig.headerFormat.isEmpty() && ListPulseConfig.footerFormat.isEmpty())) {
            if (FOOTER_VISIBLE.remove(player.getUUID())) {
                clearFooter(player);
            }
            return;
        }
        sendFooter(player, ServerMetrics.capture(player.server));
    }

    private static void sendFooter(ServerPlayer player, ServerMetrics metrics) {
        String header = TabFooterFormatter.format(
                ListPulseConfig.headerFormat,
                metrics,
                player.latency,
                ListPulseConfig.useColors
        );
        String footer = TabFooterFormatter.format(
                ListPulseConfig.footerFormat,
                metrics,
                player.latency,
                ListPulseConfig.useColors
        );
        footer = TabFooterWrapper.wrap(
                footer,
                player.server,
                ListPulseConfig.autoWrap,
                ListPulseConfig.wrapWidthPixels,
                ListPulseConfig.wrapSeparator
        );

        player.connection.send(new ClientboundTabListPacket(
                Component.literal(header),
                Component.literal(footer)
        ));
        FOOTER_VISIBLE.add(player.getUUID());
    }

    private static void clearFooter(ServerPlayer player) {
        player.connection.send(new ClientboundTabListPacket(
                Component.empty(),
                Component.empty()
        ));
    }
}
