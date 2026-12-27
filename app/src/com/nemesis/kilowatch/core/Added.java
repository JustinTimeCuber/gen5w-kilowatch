package com.nemesis.kilowatch.core;

/**
 * The energy added so far, for the screen only. The level moves in half percents (0.4 kWh, some
 * 4 minutes at 7 kW), so between its steps the charging power is added up. Never below what the
 * level says, nor more than one step above it: the level corrects it at every step. The log and
 * the cost stay with the level.
 */
final class Added {
    static final float STEP = 0.5f;            // % per step of the level
    private static final long GAP_MS = 60000;  // a reading missing longer than this isn't filled in

    private long session, at;
    private float kw = Float.NaN;
    private double kwh;

    /** one reading while charging; power: what reaches the battery, kW (NaN: not known); byLevel: kWh by the level; cap: the battery, kWh */
    float add(long session, long time, float power, float byLevel, float cap) {
        if (session != this.session) { this.session = session; kwh = 0; kw = Float.NaN; }
        long dt = time - at;
        if (power > 0 && kw > 0 && dt > 0 && dt <= GAP_MS) kwh += (kw + power) / 2 * dt / 3600000.0;
        kwh = Math.max(byLevel, Math.min(kwh, byLevel + STEP / 100 * cap));
        at = time; kw = power;
        return (float) kwh;
    }

    /** charging stopped: the time until it goes on isn't counted */
    void pause() { kw = Float.NaN; }
}
