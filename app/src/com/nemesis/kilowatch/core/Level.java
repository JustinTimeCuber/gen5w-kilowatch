package com.nemesis.kilowatch.core;

/**
 * The battery level as a whole percent. The car sends half percents and its own screens drop the half (63.5 reads 63),
 * as ccNC does: rounded up, we'd show 1 % more than the cluster (Jacob, 2026-12-27). Every level shown goes through here.
 */
public final class Level {
    private Level() { }

    public static int whole(float soc) { return (int) Math.floor(soc + 0.01f); }

    /** from one level to another, as the two are shown */
    public static int gain(float from, float to) { return whole(to) - whole(from); }
}
