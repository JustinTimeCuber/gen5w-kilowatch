package com.nemesis.kilowatch.core;

/**
 * "Keep battery conditioning on" (Settings > Changing settings, off by default; Nick, 2026-12-30): changing the
 * preconditioning preference in Bluelink can leave the car's own setting off, which nobody notices until a slow fast
 * charge. Back on, at the next drive, if it went off with nobody at the screen. Turned off while someone was there
 * (here, in the car's EV settings, in another app), it's the owner's choice and stays off until it's on again.
 */
public final class KeepConditioning {
    /** ms: two readings no further apart than this show a change as it happens */
    static final long CLOSE = 15000;
    /** ms READY before anything is sent (the first readings can be old), and between tries */
    static final long SETTLE = 10000, GAP = 20000;
    /** sent at most this often a drive, whatever comes back */
    static final int TRIES = 3;

    /** whether it's meant to be on: kept over restarts by whoever drives this */
    public boolean wanted;
    private int last = -1, tries;
    private boolean lastThere;
    private long lastAt, stepAt, readyAt = -1, sentAt;

    public KeepConditioning(boolean wanted) { this.wanted = wanted; }

    /**
     * One reading. setting: 1 on, 0 off, -1 not read; ready: the car is on; there: the car or the screen is on;
     * now: ms that only ever go up. True: turn it on now.
     */
    public boolean step(int setting, boolean ready, boolean there, long now) {
        if (!ready || now - stepAt > 60000) { readyAt = -1; tries = 0; }   // a gap: the head unit slept
        stepAt = now;
        if (ready && readyAt < 0) readyAt = now;
        if (setting < 0) return false;
        if (setting == 1) wanted = true;
        else if (last == 1 && there && lastThere && now - lastAt <= CLOSE) wanted = false;
        last = setting; lastThere = there; lastAt = now;
        if (setting == 1 || !wanted || !ready || now - readyAt < SETTLE || tries >= TRIES || tries > 0 && now - sentAt < GAP) return false;
        tries++; sentAt = now;
        return true;
    }
}
