package io.github.liuliu_qaq.listpulse.config;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(modid = ListPulseMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ListPulseConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Enable ListPulse services.")
            .define("enabled", true);

    private static final ForgeConfigSpec.IntValue UPDATE_INTERVAL_TICKS = BUILDER
            .comment("Refresh interval for the tab footer and sidebar metrics, in server ticks.")
            .defineInRange("updateIntervalTicks", 20, 5, 1200);

    private static final ForgeConfigSpec.BooleanValue USE_COLORS = BUILDER
            .comment("Use Minecraft color codes for metric values.")
            .define("useColors", true);

    private static final ForgeConfigSpec.ConfigValue<String> HEADER_FORMAT = BUILDER
            .comment("Tab header text. Leave empty for no header.")
            .define("headerFormat", "");

    private static final ForgeConfigSpec.ConfigValue<String> FOOTER_FORMAT = BUILDER
            .comment(
                    "Tab footer text. Placeholders: %tps%, %mspt%, %mem%, %mem_used%, %mem_max%, ",
                    "%mem_percent%, %ping%, %online%, %max_players%, %uptime%."
            )
            .define(
                    "footerFormat",
                    "TPS: %tps% | MSPT: %mspt% | Mem: %mem% | Players: %online%/%max_players%"
            );

    private static final ForgeConfigSpec.BooleanValue AUTO_WRAP = BUILDER
            .comment("Wrap the footer to the estimated tab-list width when wrapWidthPixels is 0.")
            .define("autoWrap", true);

    private static final ForgeConfigSpec.IntValue WRAP_WIDTH_PIXELS = BUILDER
            .comment("Fixed footer wrap width in GUI pixels. 0 uses autoWrap.")
            .defineInRange("wrapWidthPixels", 0, 0, 2000);

    private static final ForgeConfigSpec.ConfigValue<String> WRAP_SEPARATOR = BUILDER
            .comment("Preferred separator to break on when wrapping.")
            .define("wrapSeparator", " | ");

    private static final ForgeConfigSpec.BooleanValue ACTIVE_PING = BUILDER
            .comment("Default active latency probing state for players who have not chosen yet.")
            .define("activePing", true);

    private static final ForgeConfigSpec.IntValue PING_PROBE_INTERVAL_TICKS = BUILDER
            .comment("How often to send a latency probe to each player, in server ticks.")
            .defineInRange("pingProbeIntervalTicks", 20, 10, 1200);

    private static final ForgeConfigSpec.IntValue PING_BROADCAST_INTERVAL_TICKS = BUILDER
            .comment("How often to broadcast updated latency to clients, in server ticks.")
            .defineInRange("pingBroadcastIntervalTicks", 20, 10, 1200);

    private static final ForgeConfigSpec.BooleanValue SIDEBAR_BOARD = BUILDER
            .comment("Default leaderboard visibility for players who have not chosen yet.")
            .define("boardEnabled", true);

    private static final ForgeConfigSpec.ConfigValue<String> SIDEBAR_TITLE = BUILDER
            .comment("Sidebar board title.")
            .define("sidebarTitle", "ListPulse");

    private static final ForgeConfigSpec.ConfigValue<String> TOTAL_LEADERBOARD_TITLE = BUILDER
            .comment("Title of the aggregate leaderboard.")
            .define("totalLeaderboardTitle", "总积分榜");

    private static final ForgeConfigSpec.IntValue LEADERBOARD_TOP_COUNT = BUILDER
            .comment("Number of player rows shown to vanilla clients (max 13; title and total also use lines).")
            .defineInRange("leaderboardTopCount", 6, 1, 13);

    private static final ForgeConfigSpec.BooleanValue INCLUDE_TOTEM_DEATHS = BUILDER
            .comment("Include totem activations in the death leaderboard.")
            .define("includeTotemDeaths", false);

    private static final ForgeConfigSpec.BooleanValue WELCOME_ENABLED = BUILDER
            .comment("Send a welcome message to each joining player.")
            .define("welcomeEnabled", true);

    private static final ForgeConfigSpec.ConfigValue<String> WELCOME_MESSAGE = BUILDER
            .comment(
                    "Welcome message template. Placeholders: %server_name%, %listpulse_link%, ",
                    "%menu_command%. Use \\n for a new line."
            )
            .define(
                    "welcomeMessage",
                    "欢迎游玩%server_name%，本服已经安装 %listpulse_link%\n请输入 %menu_command% 打开配置菜单"
            );

    private static final ForgeConfigSpec.ConfigValue<String> WELCOME_LINK_URL = BUILDER
            .comment("URL used by %listpulse_link%.")
            .define("welcomeLinkUrl", "https://github.com/LiuLiu-QAQ/ListPulse");

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public static volatile boolean enabled = true;
    public static volatile int updateIntervalTicks = 20;
    public static volatile boolean useColors = true;
    public static volatile String headerFormat = "";
    public static volatile String footerFormat =
            "TPS: %tps% | MSPT: %mspt% | Mem: %mem% | Players: %online%/%max_players%";
    public static volatile boolean autoWrap = true;
    public static volatile int wrapWidthPixels;
    public static volatile String wrapSeparator = " | ";
    public static volatile boolean activePing = true;
    public static volatile int pingProbeIntervalTicks = 20;
    public static volatile int pingBroadcastIntervalTicks = 20;
    public static volatile boolean boardEnabled = true;
    public static volatile String sidebarTitle = "ListPulse";
    public static volatile String totalLeaderboardTitle = "总积分榜";
    public static volatile int leaderboardTopCount = 6;
    public static volatile boolean includeTotemDeaths;
    public static volatile boolean welcomeEnabled = true;
    public static volatile String welcomeMessage =
            "欢迎游玩%server_name%，本服已经安装 %listpulse_link%\n请输入 %menu_command% 打开配置菜单";
    public static volatile String welcomeLinkUrl = "https://github.com/LiuLiu-QAQ/ListPulse";

    public static boolean sidebarEnabled() {
        return boardEnabled;
    }

    private ListPulseConfig() {
    }

    @SubscribeEvent
    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getModId().equals(ListPulseMod.MODID)
                && event.getConfig().getType() == ModConfig.Type.COMMON) {
            reload();
        }
    }

    public static void reload() {
        enabled = ENABLED.get();
        updateIntervalTicks = UPDATE_INTERVAL_TICKS.get();
        useColors = USE_COLORS.get();
        headerFormat = HEADER_FORMAT.get();
        footerFormat = FOOTER_FORMAT.get();
        autoWrap = AUTO_WRAP.get();
        wrapWidthPixels = WRAP_WIDTH_PIXELS.get();
        wrapSeparator = WRAP_SEPARATOR.get();
        activePing = ACTIVE_PING.get();
        pingProbeIntervalTicks = PING_PROBE_INTERVAL_TICKS.get();
        pingBroadcastIntervalTicks = PING_BROADCAST_INTERVAL_TICKS.get();
        boardEnabled = SIDEBAR_BOARD.get();
        sidebarTitle = SIDEBAR_TITLE.get();
        totalLeaderboardTitle = TOTAL_LEADERBOARD_TITLE.get();
        leaderboardTopCount = LEADERBOARD_TOP_COUNT.get();
        includeTotemDeaths = INCLUDE_TOTEM_DEATHS.get();
        welcomeEnabled = WELCOME_ENABLED.get();
        welcomeMessage = WELCOME_MESSAGE.get();
        welcomeLinkUrl = WELCOME_LINK_URL.get();
    }

    public static void setIncludeTotemDeaths(boolean value) {
        INCLUDE_TOTEM_DEATHS.set(value);
        INCLUDE_TOTEM_DEATHS.save();
        includeTotemDeaths = value;
    }
}
