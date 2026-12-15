package io.github.liuliu_qaq.listpulse.tab;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class TabFooterWrapper {
    private static final int MIN_AUTO_WIDTH = 120;
    private static final int MAX_AUTO_WIDTH = 420;

    private TabFooterWrapper() {
    }

    public static String wrap(String text, MinecraftServer server, boolean autoWrap, int fixedWidth, String separator) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        int maxWidth = fixedWidth > 0 ? fixedWidth : (autoWrap ? estimateTabWidth(server) : 0);
        if (maxWidth <= 0) {
            return text;
        }

        if (separator == null || separator.isEmpty()) {
            return text;
        }

        if (text.indexOf('\n') >= 0) {
            String[] rawLines = text.split("\n", -1);
            List<String> wrappedLines = new ArrayList<>(rawLines.length);
            for (String rawLine : rawLines) {
                wrappedLines.add(wrapSingleLine(rawLine, maxWidth, separator));
            }
            return String.join("\n", wrappedLines);
        }

        return wrapSingleLine(text, maxWidth, separator);
    }

    private static String wrapSingleLine(String text, int maxWidth, String separator) {
        if (text.isEmpty() || !text.contains(separator)) {
            return text;
        }

        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String part : text.split(Pattern.quote(separator), -1)) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            if (current.length() > 0 && width(current + separator + trimmed) > maxWidth) {
                lines.add(current.toString());
                current.setLength(0);
            }

            if (current.length() > 0) {
                current.append(separator);
            }
            current.append(trimmed);
        }

        if (current.length() > 0) {
            lines.add(current.toString());
        }

        return String.join("\n", lines);
    }

    private static int estimateTabWidth(MinecraftServer server) {
        int shownPlayers = Math.min(server.getPlayerCount(), 80);
        if (shownPlayers <= 0) {
            return MAX_AUTO_WIDTH;
        }

        int columns = 1;
        int rows = shownPlayers;
        while (rows > 20) {
            columns++;
            rows = (shownPlayers + columns - 1) / columns;
        }

        int maxNameWidth = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            maxNameWidth = Math.max(maxNameWidth, width(player.getDisplayName().getString()));
            maxNameWidth = Math.max(maxNameWidth, width(player.getScoreboardName()));
        }

        int healthWidth = 0;
        Objective listObjective = server.getScoreboard().getDisplayObjective(Scoreboard.DISPLAY_SLOT_LIST);
        if (listObjective != null) {
            healthWidth = listObjective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS ? 90 : 28;
        }

        int columnWidth = maxNameWidth + 9 + healthWidth + 13;
        int totalWidth = columns * columnWidth + (columns - 1) * 5;
        return Math.max(MIN_AUTO_WIDTH, Math.min(totalWidth - 16, MAX_AUTO_WIDTH));
    }

    private static int width(CharSequence text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            if (c == '\n') {
                continue;
            }
            width += charWidth(c);
        }
        return width;
    }

    private static int charWidth(char c) {
        if (c == ' ') {
            return 4;
        }
        if ("iIl.,:;'!|".indexOf(c) >= 0) {
            return 3;
        }
        if ("mwMW@".indexOf(c) >= 0) {
            return 8;
        }
        if (c >= 0x2E80) {
            return 9;
        }
        return 6;
    }
}
