package io.github.liuliu_qaq.listpulse.config;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Mod.EventBusSubscriber(modid = ListPulseMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ListPulseConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Enable ListPulse services.")
            .define("enabled", true);

    private static final ForgeConfigSpec.ConfigValue<String> LANGUAGE = BUILDER
            .comment("Server-side message and leaderboard language: zh_cn or en_us.")
            .define("language", "zh_cn");

    private static final ForgeConfigSpec.IntValue UPDATE_INTERVAL_TICKS = BUILDER
            .comment("Refresh interval for the tab footer and sidebar leaderboard, in server ticks.")
            .defineInRange("updateIntervalTicks", 20, 5, 1200);

    private static final ForgeConfigSpec.BooleanValue USE_COLORS = BUILDER
            .comment("Use Minecraft color codes for metric values.")
            .define("useColors", true);

    private static final ForgeConfigSpec.ConfigValue<String> HEADER_FORMAT = BUILDER
            .comment("Tab header text. Leave empty for no header. Supports the same placeholders as footerFormat and \\n for multiple lines.")
            .define("headerFormat", "");

    private static final ForgeConfigSpec.ConfigValue<String> FOOTER_FORMAT = BUILDER
            .comment(
                    "Tab footer text. Placeholders: %tps%, %mspt%, %mem%, %mem_used%, %mem_max%, ",
                    "%mem_percent%, %ping%, %online%, %max_players%, %uptime%, %entities%, %chunks%, ",
                    "%dimension%, %time%, %server_time%. Supports \\n for multiple lines."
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

    private static final ForgeConfigSpec.DoubleValue TPS_GOOD_THRESHOLD = BUILDER
            .comment("TPS values at or above this threshold are colored green.")
            .defineInRange("tpsGoodThreshold", 18.0, 1.0, 20.0);

    private static final ForgeConfigSpec.DoubleValue TPS_WARN_THRESHOLD = BUILDER
            .comment("TPS values at or above this threshold (and below good) are colored yellow.")
            .defineInRange("tpsWarnThreshold", 15.0, 1.0, 20.0);

    private static final ForgeConfigSpec.DoubleValue MSPT_GOOD_THRESHOLD = BUILDER
            .comment("MSPT values at or below this threshold are colored green.")
            .defineInRange("msptGoodThreshold", 50.0, 1.0, 500.0);

    private static final ForgeConfigSpec.DoubleValue MSPT_WARN_THRESHOLD = BUILDER
            .comment("MSPT values at or below this threshold (and above good) are colored yellow.")
            .defineInRange("msptWarnThreshold", 70.0, 1.0, 500.0);

    private static final ForgeConfigSpec.IntValue MEMORY_WARN_PERCENT = BUILDER
            .comment("Memory usage percentage at or above this threshold is colored yellow.")
            .defineInRange("memoryWarnPercent", 70, 1, 99);

    private static final ForgeConfigSpec.IntValue MEMORY_CRITICAL_PERCENT = BUILDER
            .comment("Memory usage percentage at or above this threshold is colored red.")
            .defineInRange("memoryCriticalPercent", 85, 1, 100);

    private static final ForgeConfigSpec.IntValue PING_GOOD_THRESHOLD = BUILDER
            .comment("Ping values (ms) at or below this threshold are colored green.")
            .defineInRange("pingGoodThreshold", 50, 1, 2000);

    private static final ForgeConfigSpec.IntValue PING_WARN_THRESHOLD = BUILDER
            .comment("Ping values (ms) at or below this threshold (and above good) are colored yellow.")
            .defineInRange("pingWarnThreshold", 150, 1, 5000);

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

    private static final ForgeConfigSpec.ConfigValue<String> TOTAL_LEADERBOARD_TITLE = BUILDER
            .comment("Title of the aggregate leaderboard. Leave empty to use the localized default.")
            .define("totalLeaderboardTitle", "");

    private static final ForgeConfigSpec.IntValue LEADERBOARD_TOP_COUNT = BUILDER
            .comment("Number of player rows shown on the sidebar (max 13; title and total also use lines).")
            .defineInRange("leaderboardTopCount", 6, 1, 13);

    private static final ForgeConfigSpec.BooleanValue SHOW_PERSONAL_RANK = BUILDER
            .comment("Show an extra row with the viewer's own rank when they are outside the displayed top N.")
            .define("showPersonalRank", true);

    private static final ForgeConfigSpec.BooleanValue INCLUDE_TOTEM_DEATHS = BUILDER
            .comment("Include totem activations in the death leaderboard.")
            .define("includeTotemDeaths", false);

    private static final ForgeConfigSpec.BooleanValue INCLUDE_PIGLIN_BARTER = BUILDER
            .comment("Include Piglin bartering in the trade leaderboard.")
            .define("includePiglinBarter", true);

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_BOARDS = BUILDER
            .comment("List of leaderboard IDs to disable (e.g. [\"fishing\", \"trades\"]).")
            .defineListAllowEmpty("disabledBoards", List::of, entry -> entry instanceof String);

    private static final ForgeConfigSpec.BooleanValue COLOR_TAB_NAMES = BUILDER
            .comment("Color player names in the Tab list using their selected leaderboard color while preserving team prefix/suffix.")
            .define("colorTabNames", true);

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

    private static final ForgeConfigSpec.BooleanValue CONFLICT_WARNINGS = BUILDER
            .comment("Log warnings when potential mod/scoreboard conflicts (e.g. BetterPingDisplay, FZ sidebar) are detected.")
            .define("conflictWarnings", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public static volatile boolean enabled = true;
    public static volatile String language = "zh_cn";
    public static volatile int updateIntervalTicks = 20;
    public static volatile boolean useColors = true;
    public static volatile String headerFormat = "";
    public static volatile String footerFormat =
            "TPS: %tps% | MSPT: %mspt% | Mem: %mem% | Players: %online%/%max_players%";
    public static volatile boolean autoWrap = true;
    public static volatile int wrapWidthPixels;
    public static volatile String wrapSeparator = " | ";
    public static volatile double tpsGoodThreshold = 18.0;
    public static volatile double tpsWarnThreshold = 15.0;
    public static volatile double msptGoodThreshold = 50.0;
    public static volatile double msptWarnThreshold = 70.0;
    public static volatile int memoryWarnPercent = 70;
    public static volatile int memoryCriticalPercent = 85;
    public static volatile int pingGoodThreshold = 50;
    public static volatile int pingWarnThreshold = 150;
    public static volatile boolean activePing = true;
    public static volatile int pingProbeIntervalTicks = 20;
    public static volatile int pingBroadcastIntervalTicks = 20;
    public static volatile boolean boardEnabled = true;
    public static volatile String totalLeaderboardTitle = "";
    public static volatile int leaderboardTopCount = 6;
    public static volatile boolean showPersonalRank = true;
    public static volatile boolean includeTotemDeaths;
    public static volatile boolean includePiglinBarter = true;
    public static volatile Set<String> disabledBoards = Set.of();
    public static volatile boolean colorTabNames = true;
    public static volatile boolean welcomeEnabled = true;
    public static volatile String welcomeMessage =
            "欢迎游玩%server_name%，本服已经安装 %listpulse_link%\n请输入 %menu_command% 打开配置菜单";
    public static volatile String welcomeLinkUrl = "https://github.com/LiuLiu-QAQ/ListPulse";
    public static volatile boolean conflictWarnings = true;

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
        language = normalizeLanguage(LANGUAGE.get());
        updateIntervalTicks = UPDATE_INTERVAL_TICKS.get();
        useColors = USE_COLORS.get();
        headerFormat = HEADER_FORMAT.get();
        footerFormat = FOOTER_FORMAT.get();
        autoWrap = AUTO_WRAP.get();
        wrapWidthPixels = WRAP_WIDTH_PIXELS.get();
        wrapSeparator = WRAP_SEPARATOR.get();
        tpsGoodThreshold = TPS_GOOD_THRESHOLD.get();
        tpsWarnThreshold = Math.min(tpsGoodThreshold, TPS_WARN_THRESHOLD.get());
        msptGoodThreshold = MSPT_GOOD_THRESHOLD.get();
        msptWarnThreshold = Math.max(msptGoodThreshold, MSPT_WARN_THRESHOLD.get());
        memoryWarnPercent = MEMORY_WARN_PERCENT.get();
        memoryCriticalPercent = Math.max(memoryWarnPercent, MEMORY_CRITICAL_PERCENT.get());
        pingGoodThreshold = PING_GOOD_THRESHOLD.get();
        pingWarnThreshold = Math.max(pingGoodThreshold, PING_WARN_THRESHOLD.get());
        activePing = ACTIVE_PING.get();
        pingProbeIntervalTicks = PING_PROBE_INTERVAL_TICKS.get();
        pingBroadcastIntervalTicks = PING_BROADCAST_INTERVAL_TICKS.get();
        boardEnabled = SIDEBAR_BOARD.get();
        totalLeaderboardTitle = TOTAL_LEADERBOARD_TITLE.get();
        leaderboardTopCount = LEADERBOARD_TOP_COUNT.get();
        showPersonalRank = SHOW_PERSONAL_RANK.get();
        includeTotemDeaths = INCLUDE_TOTEM_DEATHS.get();
        includePiglinBarter = INCLUDE_PIGLIN_BARTER.get();
        Set<String> disabled = new HashSet<>();
        for (String id : DISABLED_BOARDS.get()) {
            if (id != null && !id.isBlank()) {
                disabled.add(id.trim().toLowerCase(Locale.ROOT));
            }
        }
        disabledBoards = Set.copyOf(disabled);
        colorTabNames = COLOR_TAB_NAMES.get();
        welcomeEnabled = WELCOME_ENABLED.get();
        welcomeMessage = WELCOME_MESSAGE.get();
        welcomeLinkUrl = WELCOME_LINK_URL.get();
        conflictWarnings = CONFLICT_WARNINGS.get();
    }

    public static boolean isBoardDisabled(String boardId) {
        return boardId != null && disabledBoards.contains(boardId.toLowerCase(Locale.ROOT));
    }

    public static void setIncludeTotemDeaths(boolean value) {
        INCLUDE_TOTEM_DEATHS.set(value);
        INCLUDE_TOTEM_DEATHS.save();
        includeTotemDeaths = value;
    }

    public static void setIncludePiglinBarter(boolean value) {
        INCLUDE_PIGLIN_BARTER.set(value);
        INCLUDE_PIGLIN_BARTER.save();
        includePiglinBarter = value;
    }

    private static String normalizeLanguage(String value) {
        if (value == null || value.isBlank()) {
            return "zh_cn";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.startsWith("en") ? "en_us" : "zh_cn";
    }
}
