package io.github.liuliu_qaq.listpulse.client;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(
        modid = ListPulseMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public final class ListPulseClientConfig {
    private static final int DEFAULT_PING_COLOR = 0xA0A0A0;
    private static final String DEFAULT_PING_COLOR_HEX = "#A0A0A0";
    private static final String DEFAULT_PING_FORMAT = "%dms";

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue PING_TEXT_ENABLED = BUILDER
            .comment("Show each player's latency as text in the tab player list.")
            .define("pingTextEnabled", true);

    private static final ForgeConfigSpec.ConfigValue<String> PING_TEXT_FORMAT = BUILDER
            .comment("Latency text format. Must contain %d, for example %dms or %d ms.")
            .define("pingTextFormat", DEFAULT_PING_FORMAT);

    private static final ForgeConfigSpec.BooleanValue PING_TEXT_AUTO_COLOR = BUILDER
            .comment("Color latency text by quality: green <= 50 ms, yellow <= 150 ms, red otherwise.")
            .define("pingTextAutoColor", true);

    private static final ForgeConfigSpec.ConfigValue<String> PING_TEXT_COLOR = BUILDER
            .comment("Fallback latency text color in #RRGGBB format when pingTextAutoColor is false.")
            .define("pingTextColor", DEFAULT_PING_COLOR_HEX);

    private static final ForgeConfigSpec.BooleanValue SHOW_PING_BARS = BUILDER
            .comment("Also draw the vanilla ping bars next to the latency text.")
            .define("showPingBars", false);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public static volatile boolean pingTextEnabled = true;
    public static volatile String pingTextFormat = DEFAULT_PING_FORMAT;
    public static volatile boolean pingTextAutoColor = true;
    public static volatile int pingTextColor = DEFAULT_PING_COLOR;
    public static volatile String pingTextColorHex = DEFAULT_PING_COLOR_HEX;
    public static volatile boolean showPingBars;

    private ListPulseClientConfig() {
    }

    @SubscribeEvent
    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            reload();
        }
    }

    public static void reload() {
        pingTextEnabled = PING_TEXT_ENABLED.get();
        pingTextFormat = validFormat(PING_TEXT_FORMAT.get());
        pingTextAutoColor = PING_TEXT_AUTO_COLOR.get();
        String rawColor = PING_TEXT_COLOR.get();
        pingTextColor = parseColor(rawColor);
        pingTextColorHex = normalizeColorHex(rawColor);
        showPingBars = SHOW_PING_BARS.get();
    }

    public static void setPingTextEnabled(boolean enabled) {
        PING_TEXT_ENABLED.set(enabled);
        PING_TEXT_ENABLED.save();
        pingTextEnabled = enabled;
    }

    public static void setShowPingBars(boolean enabled) {
        SHOW_PING_BARS.set(enabled);
        SHOW_PING_BARS.save();
        showPingBars = enabled;
    }

    public static void setPingTextAutoColor(boolean enabled) {
        PING_TEXT_AUTO_COLOR.set(enabled);
        PING_TEXT_AUTO_COLOR.save();
        pingTextAutoColor = enabled;
    }

    public static boolean setPingTextFormat(String format) {
        if (format == null || !format.contains("%d")) {
            return false;
        }
        PING_TEXT_FORMAT.set(format);
        PING_TEXT_FORMAT.save();
        pingTextFormat = format;
        return true;
    }

    public static boolean setPingTextColor(String color) {
        Integer parsed = tryParseColor(color);
        if (parsed == null) {
            return false;
        }
        String normalized = String.format("#%06X", parsed);
        PING_TEXT_COLOR.set(normalized);
        PING_TEXT_COLOR.save();
        pingTextColor = parsed;
        pingTextColorHex = normalized;
        return true;
    }

    private static String validFormat(String format) {
        return format != null && format.contains("%d") ? format : DEFAULT_PING_FORMAT;
    }

    private static int parseColor(String color) {
        Integer parsed = tryParseColor(color);
        if (parsed == null) {
            ListPulseMod.LOGGER.warn("Invalid ListPulse client pingTextColor '{}'; using #A0A0A0", color);
            return DEFAULT_PING_COLOR;
        }
        return parsed;
    }

    private static String normalizeColorHex(String color) {
        Integer parsed = tryParseColor(color);
        return parsed == null ? DEFAULT_PING_COLOR_HEX : String.format("#%06X", parsed);
    }

    private static Integer tryParseColor(String color) {
        if (color == null) {
            return null;
        }
        String value = color.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        } else if (value.startsWith("0x") || value.startsWith("0X")) {
            value = value.substring(2);
        }
        if (value.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
