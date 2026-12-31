package com.nemesis.kilowatch.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Something that keeps waking the head unit while the car is parked (Nick, 2026-12-31, after an owner's openHAB asked Bluelink
 * for a fresh status every 5 minutes: 58 starts in a day, and nobody noticed). Each start uses the 12V battery.
 * The head unit also wakes itself, about every half hour for a couple of hours after parking, so only starts more than 3 hours
 * after the car was last on count, plugged in or not (a sleeping car doesn't say). In owners' logs that's 2 to 7 in 24 hours at most.
 * Counts and times only; it reads nothing new and sends nothing.
 */
public final class Wakes {
    static final long AFTER = 3 * 3600000L, DAY = 24 * 3600000L, AGAIN = 7 * DAY, OLD = 3 * DAY;
    /** ms without a reading: the head unit was off or asleep, so the next one is a start */
    static final long GAP = 90000;
    public static final int MANY = 15;

    /** the owner hasn't seen it yet; count: how many starts in the last 24 hours */
    public boolean open;
    public int count;
    private boolean told, dirty;
    private long lastOn, dueAt, answered, stepAt, savedOn;
    private final List<Long> times = new ArrayList<Long>();

    public Wakes(String saved) {
        try {
            String[] f = saved.split(";", -1);
            if (f.length < 7) return;
            lastOn = savedOn = Long.parseLong(f[0]); dueAt = Long.parseLong(f[1]); answered = Long.parseLong(f[2]);
            count = Integer.parseInt(f[3]); open = f[4].equals("1"); told = f[5].equals("1");
            for (String t : f[6].split(",")) if (!t.isEmpty()) times.add(Long.parseLong(t));
        } catch (RuntimeException e) { lastOn = savedOn = dueAt = answered = 0; count = 0; open = told = false; times.clear(); }
    }

    /**
     * One reading, once the clock is right. ready: the car is on. True: say it now, once, as the owner is in the car.
     */
    public boolean step(long now, boolean ready) {
        boolean start = stepAt == 0 || Math.abs(now - stepAt) > GAP;
        stepAt = now;
        if (lastOn > now) { lastOn = now; dirty = true; }   // the clock was put back
        if (open && now - dueAt > OLD) { open = false; dirty = true; }   // never seen, and over by now
        if (ready) {
            lastOn = now;
            if (now - savedOn > 300000) dirty = true;
            if (!open || told) return false;
            told = dirty = true;
            return true;
        }
        if (!start || lastOn == 0 || now - lastOn <= AFTER) return false;
        times.add(now);
        for (int i = times.size() - 1; i >= 0; i--) if (times.get(i) > now || now - times.get(i) >= DAY) times.remove(i);
        dirty = true;
        if (times.size() < MANY || answered > 0 && now - answered < AGAIN) return false;
        if (!open) { open = true; told = false; count = 0; }
        dueAt = now;
        count = Math.max(count, times.size());
        return false;
    }

    /** the owner has seen it: said again after a week at the earliest, if it goes on */
    public void seen(long now) { open = false; answered = now; times.clear(); dirty = true; }

    /** what to keep, or null if nothing changed */
    public String save() {
        if (!dirty) return null;
        dirty = false;
        savedOn = lastOn;
        StringBuilder b = new StringBuilder().append(lastOn).append(';').append(dueAt).append(';').append(answered).append(';').append(count)
            .append(';').append(open ? 1 : 0).append(';').append(told ? 1 : 0).append(';');
        for (int i = 0; i < times.size(); i++) b.append(i > 0 ? "," : "").append(times.get(i));
        return b.toString();
    }
}
