package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.ChatFormatting;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum LeaderboardType {
    ACTIVE("activation", "活跃榜", "总活跃时间", ChatFormatting.AQUA, Unit.HOURS),
    FLIGHT("flight", "飞行榜", "总飞行距离", ChatFormatting.LIGHT_PURPLE, Unit.KM),
    WALK("walk", "行走榜", "总行走距离", ChatFormatting.GREEN, Unit.KM),
    DAMAGE("damage", "受伤榜", "总受伤", ChatFormatting.YELLOW, Unit.COUNT),
    DEATHS("deaths", "死亡榜", "总死亡", ChatFormatting.DARK_RED, Unit.COUNT),
    MINING("mining", "挖掘榜", "总挖掘", ChatFormatting.GRAY, Unit.COUNT),
    FISHING("fishing", "钓鱼榜", "总钓鱼", ChatFormatting.BLUE, Unit.COUNT),
    KILLS("kills", "击杀榜", "总击杀", ChatFormatting.RED, Unit.COUNT),
    PLACEMENT("placement", "放置榜", "总放置", ChatFormatting.DARK_BLUE, Unit.COUNT),
    TRADES("trades", "交易榜", "总交易", ChatFormatting.DARK_GREEN, Unit.COUNT),
    TOTAL("total", "总积分榜", "", ChatFormatting.DARK_AQUA, Unit.COUNT);

    private final String id;
    private final String title;
    private final String totalLabel;
    private final ChatFormatting color;
    private final Unit unit;

    LeaderboardType(String id, String title, String totalLabel, ChatFormatting color, Unit unit) {
        this.id = id;
        this.title = title;
        this.totalLabel = totalLabel;
        this.color = color;
        this.unit = unit;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String totalLabel() {
        return totalLabel;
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

    public static List<LeaderboardType> playerBoards() {
        return Arrays.stream(values())
                .filter(type -> !type.totalBoard())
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
