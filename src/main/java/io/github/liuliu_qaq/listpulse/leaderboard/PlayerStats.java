package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.nbt.CompoundTag;

public final class PlayerStats {
    private long activeMillis;
    private long flightCm;
    private long walkCm;
    private double damageTaken;
    private long deaths;
    private long totemUses;
    private long mined;
    private long fishCaught;
    private long kills;
    private long placed;
    private long trades;

    public long activeMillis() {
        return activeMillis;
    }

    public long flightCm() {
        return flightCm;
    }

    public long walkCm() {
        return walkCm;
    }

    public double damageTaken() {
        return damageTaken;
    }

    public long deaths() {
        return deaths;
    }

    public long totemUses() {
        return totemUses;
    }

    public long mined() {
        return mined;
    }

    public long fishCaught() {
        return fishCaught;
    }

    public long kills() {
        return kills;
    }

    public long placed() {
        return placed;
    }

    public long trades() {
        return trades;
    }

    public void addActiveMillis(long value) {
        activeMillis += Math.max(0L, value);
    }

    public void addFlightCm(double value) {
        if (value > 0.0) {
            flightCm += Math.round(value);
        }
    }

    public void addWalkCm(double value) {
        if (value > 0.0) {
            walkCm += Math.round(value);
        }
    }

    public void addDamageTaken(double value) {
        if (value > 0.0) {
            damageTaken += value;
        }
    }

    public void addDeath() {
        deaths++;
    }

    public void addTotemUse() {
        totemUses++;
    }

    public void addMined() {
        mined++;
    }

    public void addFish() {
        fishCaught++;
    }

    public void addKill() {
        kills++;
    }

    public void addPlaced() {
        placed++;
    }

    public void addTrade() {
        trades++;
    }

    public void merge(PlayerStats other) {
        if (other == null) {
            return;
        }
        activeMillis += other.activeMillis;
        flightCm += other.flightCm;
        walkCm += other.walkCm;
        damageTaken += other.damageTaken;
        deaths += other.deaths;
        totemUses += other.totemUses;
        mined += other.mined;
        fishCaught += other.fishCaught;
        kills += other.kills;
        placed += other.placed;
        trades += other.trades;
    }

    public void reset(LeaderboardType type) {
        switch (type) {
            case ACTIVE -> activeMillis = 0L;
            case FLIGHT -> flightCm = 0L;
            case WALK -> walkCm = 0L;
            case DAMAGE -> damageTaken = 0.0;
            case DEATHS -> {
                deaths = 0L;
                totemUses = 0L;
            }
            case MINING -> mined = 0L;
            case FISHING -> fishCaught = 0L;
            case KILLS -> kills = 0L;
            case PLACEMENT -> placed = 0L;
            case TRADES -> trades = 0L;
            case TOTAL -> resetAll();
        }
    }

    public void resetAll() {
        activeMillis = 0L;
        flightCm = 0L;
        walkCm = 0L;
        damageTaken = 0.0;
        deaths = 0L;
        totemUses = 0L;
        mined = 0L;
        fishCaught = 0L;
        kills = 0L;
        placed = 0L;
        trades = 0L;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("activeMillis", activeMillis);
        tag.putLong("flightCm", flightCm);
        tag.putLong("walkCm", walkCm);
        tag.putDouble("damageTaken", damageTaken);
        tag.putLong("deaths", deaths);
        tag.putLong("totemUses", totemUses);
        tag.putLong("mined", mined);
        tag.putLong("fishCaught", fishCaught);
        tag.putLong("kills", kills);
        tag.putLong("placed", placed);
        tag.putLong("trades", trades);
        return tag;
    }

    public static PlayerStats load(CompoundTag tag) {
        PlayerStats stats = new PlayerStats();
        stats.activeMillis = Math.max(0L, tag.getLong("activeMillis"));
        stats.flightCm = Math.max(0L, tag.getLong("flightCm"));
        stats.walkCm = Math.max(0L, tag.getLong("walkCm"));
        stats.damageTaken = Math.max(0.0, tag.getDouble("damageTaken"));
        stats.deaths = Math.max(0L, tag.getLong("deaths"));
        stats.totemUses = Math.max(0L, tag.getLong("totemUses"));
        stats.mined = Math.max(0L, tag.getLong("mined"));
        stats.fishCaught = Math.max(0L, tag.getLong("fishCaught"));
        stats.kills = Math.max(0L, tag.getLong("kills"));
        stats.placed = Math.max(0L, tag.getLong("placed"));
        stats.trades = Math.max(0L, tag.getLong("trades"));
        return stats;
    }
}
