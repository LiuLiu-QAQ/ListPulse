package io.github.liuliu_qaq.listpulse.leaderboard;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.i18n.ListPulseMessages;
import net.minecraft.ChatFormatting;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum LeaderboardType {
    ACTIVE("activation", "board.activation", "board.activation.total", ChatFormatting.AQUA, Unit.HOURS),
    FLIGHT("flight", "board.flight", "board.flight.total", ChatFormatting.LIGHT_PURPLE, Unit.KM),
    WALK("walk", "board.walk", "board.walk.total", ChatFormatting.GREEN, Unit.KM),
    DAMAGE("damage", "board.damage", "board.damage.total", ChatFormatting.YELLOW, Unit.COUNT),
    DEATHS("deaths", "board.deaths", "board.deaths.total", ChatFormatting.DARK_RED, Unit.COUNT),
    MINING("mining", "board.mining", "board.mining.total", ChatFormatting.GRAY, Unit.COUNT),
    FISHING("fishing", "board.fishing", "board.fishing.total", ChatFormatting.BLUE, Unit.COUNT),
    KILLS("kills", "board.kills", "board.kills.total", ChatFormatting.RED, Unit.COUNT),
    PLACEMENT("placement", "board.placement", "board.placement.total", ChatFormatting.DARK_BLUE, Unit.COUNT),
    TRADES("trades", "board.trades", "board.trades.total", ChatFormatting.DARK_GREEN, Unit.COUNT),
    TOTAL("total", "board.total", "", ChatFormatting.DARK_AQUA, Unit.COUNT);

    private final String id;
    private final String titleKey;
    private final String totalLabelKey;
    private final ChatFormatting color;
    private final Unit unit;

    LeaderboardType(String id, String titleKey, String totalLabelKey, ChatFormatting color, Unit unit) {
        this.id = id;
        this.titleKey = titleKey;
        this.totalLabelKey = totalLabelKey;
        this.color = color;
        this.unit = unit;
    }

    public String id() {
        return id;
    }

    public String title() {
        return ListPulseMessages.get(titleKey);
    }

    public String totalLabel() {
        return totalLabelKey.isEmpty() ? "" : ListPulseMessages.get(totalLabelKey);
    }

    public ChatFormatting color() {
        return color;
    }

    public int colorValue() {
        Integer value = color.getColor();
        return value == null ? 0xFFFFFF : value;
    }

    public boolean totalBoard() {
        return this == TOTAL;
    }

    public boolean enabled() {
        return !ListPulseConfig.isBoardDisabled(this.id);
    }

    public boolean decimalScoreboard() {
        return unit == Unit.HOURS || unit == Unit.KM;
    }

    public String scoreboardUnit() {
        return switch (unit) {
            case HOURS -> "0.1h";
            case KM -> "0.1km";
            case COUNT -> "";
        };
    }

    public double value(PlayerStats stats) {
        return switch (this) {
            case ACTIVE -> stats.activeMillis() / 3_600_000.0;
            case FLIGHT -> stats.flightCm() / 100_000.0;
            case WALK -> stats.walkCm() / 100_000.0;
            case DAMAGE -> stats.damageTaken();
            case DEATHS -> stats.deaths() + (ListPulseLeaderboardSettings.includeTotemDeaths()
                    ? stats.totemUses()
                    : 0L);
            case MINING -> stats.mined();
            case FISHING -> stats.fishCaught();
            case KILLS -> stats.kills();
            case PLACEMENT -> stats.placed();
            case TRADES -> stats.trades();
            case TOTAL -> 0.0;
        };
    }

    public String format(double value) {
        return unit.format(value);
    }

    public static LeaderboardType byId(String id) {
        if (id == null) {
            return ACTIVE;
        }
        return Arrays.stream(values())
                .filter(type -> type.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(ACTIVE);
    }

    public static LeaderboardType firstEnabled() {
        for (LeaderboardType type : values()) {
            if (type.enabled()) {
                return type;
            }
        }
        return TOTAL;
    }

    public static List<LeaderboardType> playerBoards() {
        return Arrays.stream(values())
                .filter(type -> !type.totalBoard())
                .toList();
    }

    public static List<LeaderboardType> enabledPlayerBoards() {
        return Arrays.stream(values())
                .filter(type -> !type.totalBoard() && type.enabled())
                .toList();
    }

    public enum Unit {
        HOURS {
            @Override
            public String format(double value) {
                return String.format(Locale.ROOT, "%.1fh", value);
            }
        },
        KM {
            @Override
            public String format(double value) {
                return String.format(Locale.ROOT, "%.1fkm", value);
            }
        },
        COUNT {
            @Override
            public String format(double value) {
                return Long.toString(Math.round(value));
            }
        };

        public abstract String format(double value);
    }
}
