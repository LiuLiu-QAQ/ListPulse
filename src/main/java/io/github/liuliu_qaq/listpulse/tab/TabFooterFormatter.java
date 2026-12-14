package io.github.liuliu_qaq.listpulse.tab;

import io.github.liuliu_qaq.listpulse.metrics.ServerMetrics;
import net.minecraft.ChatFormatting;

import java.util.Locale;
import java.util.regex.Pattern;

public final class TabFooterFormatter {
    private static final Pattern FORMATTING_CODE = Pattern.compile("\u00a7.");

    private TabFooterFormatter() {
    }

    public static String format(String template, ServerMetrics metrics, int ping, boolean colors) {
        String memory = formatBytes(metrics.usedMemory()) + "/" + formatBytes(metrics.maxMemory())
                + " (" + metrics.memoryPercent() + "%)";

        String result = template
                .replace("%tps%", colorize(formatDecimal(metrics.tps()), tpsColor(metrics.tps()), colors))
                .replace("%mspt%", colorize(formatDecimal(metrics.mspt()), msptColor(metrics.mspt()), colors))
                .replace("%ping%", colorize(ping + "ms", pingColor(ping), colors))
                .replace("%mem%", colorize(memory, memoryColor(metrics.memoryPercent()), colors))
                .replace("%mem_used%", formatBytes(metrics.usedMemory()))
                .replace("%mem_max%", formatBytes(metrics.maxMemory()))
                .replace("%mem_percent%", Integer.toString(metrics.memoryPercent()))
                .replace("%online%", Integer.toString(metrics.onlinePlayers()))
                .replace("%max_players%", Integer.toString(metrics.maxPlayers()))
                .replace("%uptime%", formatUptime(metrics.uptimeMillis()));

        return colors ? result : FORMATTING_CODE.matcher(result).replaceAll("");
    }

    private static String formatDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatBytes(long bytes) {
        if (bytes >= Long.MAX_VALUE / 2L) {
            return "unlimited";
        }

        double gib = bytes / 1024.0 / 1024.0 / 1024.0;
        if (gib >= 1.0) {
            return String.format(Locale.ROOT, "%.1fG", gib);
        }

        double mib = bytes / 1024.0 / 1024.0;
        if (mib >= 1.0) {
            return String.format(Locale.ROOT, "%.0fM", mib);
        }

        return String.format(Locale.ROOT, "%.0fK", bytes / 1024.0);
    }

    private static String formatUptime(long millis) {
        long totalMinutes = millis / 60_000L;
        long days = totalMinutes / 1440L;
        long hours = totalMinutes % 1440L / 60L;
        long minutes = totalMinutes % 60L;

        if (days > 0L) {
            return days + "d " + hours + "h";
        }
        if (hours > 0L) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }

    private static String colorize(String value, ChatFormatting color, boolean enabled) {
        return enabled ? color + value + ChatFormatting.RESET : value;
    }

    private static ChatFormatting tpsColor(double tps) {
        if (tps >= 18.0) {
            return ChatFormatting.GREEN;
        }
        if (tps >= 15.0) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    private static ChatFormatting msptColor(double mspt) {
        if (mspt <= 50.0) {
            return ChatFormatting.GREEN;
        }
        if (mspt <= 70.0) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    private static ChatFormatting memoryColor(int percent) {
        if (percent < 70) {
            return ChatFormatting.GREEN;
        }
        if (percent < 85) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    private static ChatFormatting pingColor(int ping) {
        if (ping <= 50) {
            return ChatFormatting.GREEN;
        }
        if (ping <= 150) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }
}
