package io.github.liuliu_qaq.listpulse.tab;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.metrics.ServerMetrics;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TabFooterFormatter {
    private static final Pattern FORMATTING_CODE = Pattern.compile("\u00a7.");
    private static final DateTimeFormatter SERVER_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private TabFooterFormatter() {
    }

    public static String format(String template, ServerMetrics metrics, int ping, boolean colors) {
        return format(template, metrics, null, ping, colors);
    }

    public static String format(
            String template,
            ServerMetrics metrics,
            ServerPlayer player,
            int ping,
            boolean colors
    ) {
        if (template == null || template.isEmpty()) {
            return "";
        }

        String memory = formatBytes(metrics.usedMemory()) + "/" + formatBytes(metrics.maxMemory())
                + " (" + metrics.memoryPercent() + "%)";

        String dimension = player != null
                ? player.level().dimension().location().getPath()
                : "overworld";
        String gameTime = player != null
                ? formatGameTime(player.level().getDayTime())
                : "00:00";

        String result = template
                .replace("\\n", "\n")
                .replace("%tps%", colorize(formatDecimal(metrics.tps()), tpsColor(metrics.tps()), colors))
                .replace("%mspt%", colorize(formatDecimal(metrics.mspt()), msptColor(metrics.mspt()), colors))
                .replace("%ping%", colorize(ping + "ms", pingColor(ping), colors))
                .replace("%mem%", colorize(memory, memoryColor(metrics.memoryPercent()), colors))
                .replace("%mem_used%", formatBytes(metrics.usedMemory()))
                .replace("%mem_max%", formatBytes(metrics.maxMemory()))
                .replace("%mem_percent%", Integer.toString(metrics.memoryPercent()))
                .replace("%online%", Integer.toString(metrics.onlinePlayers()))
                .replace("%max_players%", Integer.toString(metrics.maxPlayers()))
                .replace("%uptime%", formatUptime(metrics.uptimeMillis()))
                .replace("%entities%", Integer.toString(metrics.entityCount()))
                .replace("%chunks%", Integer.toString(metrics.loadedChunks()))
                .replace("%dimension%", dimension)
                .replace("%time%", gameTime)
                .replace("%server_time%", LocalTime.now().format(SERVER_TIME_FORMAT));

        return colors ? result : FORMATTING_CODE.matcher(result).replaceAll("");
    }

    private static String formatGameTime(long dayTime) {
        long ticks = (dayTime + 6000L) % 24000L;
        if (ticks < 0L) {
            ticks += 24000L;
        }
        int hours = (int) (ticks / 1000L);
        int minutes = (int) ((ticks % 1000L) * 60L / 1000L);
        return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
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
        if (tps >= ListPulseConfig.tpsGoodThreshold) {
            return ChatFormatting.GREEN;
        }
        if (tps >= ListPulseConfig.tpsWarnThreshold) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    private static ChatFormatting msptColor(double mspt) {
        if (mspt <= ListPulseConfig.msptGoodThreshold) {
            return ChatFormatting.GREEN;
        }
        if (mspt <= ListPulseConfig.msptWarnThreshold) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    private static ChatFormatting memoryColor(int percent) {
        if (percent < ListPulseConfig.memoryWarnPercent) {
            return ChatFormatting.GREEN;
        }
        if (percent < ListPulseConfig.memoryCriticalPercent) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    private static ChatFormatting pingColor(int ping) {
        if (ping <= ListPulseConfig.pingGoodThreshold) {
            return ChatFormatting.GREEN;
        }
        if (ping <= ListPulseConfig.pingWarnThreshold) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }
}
