package com.nemesis.kilowatch.core;

import java.util.TimeZone;

/**
 * "Ready by": a finish time turned into a charge limit, from how fast the charge under way goes. Worked out once, when it's set: the car
 * then charges to that limit, and is done sooner or later if the power changes. Times are whole steps on the clock (:15, :30, ...).
 */
public final class ReadyBy {
    private ReadyBy() { }

    private static final int[] STEPS = { 1, 2, 5, 10, 15, 30, 60, 120 };

    /** minutes for each percent: by the car's own time left to the limit it has, else by the power (a tenth more, for losses); NaN: unknown */
    public static float perPct(int minutesLeft, float limit, float soc, float kw, float capKwh) {
        if (Float.isNaN(soc)) return Float.NaN;
        float v = minutesLeft > 0 && limit - soc >= 1 ? minutesLeft / (limit - soc) : kw > 0.5f && capKwh > 0 ? capKwh / 100 / kw * 66 : Float.NaN;
        return v > 0.05f && v < 600 ? v : Float.NaN;
    }

    /** the lowest limit a time can give: over the level now (at it the charge would end), and none under 50 % */
    public static int lowest(float soc) { return Math.max(50, Math.min(100, (int) Math.floor(soc) + 1)); }

    /** the clock steps to choose from, in minutes: each at least 2 % apart */
    public static int step(float perPct) {
        for (int s : STEPS) if (s / perPct >= 2) return s;
        return STEPS[STEPS.length - 1];
    }

    public static long at(long now, float soc, float perPct, float pct) { return now + (long) (Math.max(0, pct - soc) * perPct * 60000); }

    /** the limit it reaches by then, rounded down so it's done in time */
    public static int limit(long now, float soc, float perPct, long at) {
        int v = (int) Math.floor(soc + (at - now) / 60000f / perPct + 0.01f);
        return Math.max(lowest(soc), Math.min(100, v));
    }

    /** the nearest whole step, from the first one that allows the lowest limit to the first one that allows 100 % */
    public static long snap(long now, float soc, float perPct, long at, TimeZone tz) {
        long step = step(perPct) * 60000L, off = tz.getOffset(now);
        long v = Math.round((at + off) / (double) step) * step - off;
        return Math.max(up(at(now, soc, perPct, lowest(soc)), step, off), Math.min(up(at(now, soc, perPct, 100), step, off), v));
    }

    private static long up(long at, long step, long off) { return (at + off + step - 1) / step * step - off; }
}
