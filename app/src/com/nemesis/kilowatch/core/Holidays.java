package com.nemesis.kilowatch.core;

import java.util.Calendar;

/**
 * US holidays many time-of-use plans treat like a weekend (#93: PG&E). Which ones differs by utility, so the owner ticks them; a bit each,
 * in the order of NAMES (saved: new ones only at the end). One that falls on a Sunday counts on the Monday, when it's observed; on a Saturday it stays there.
 */
public final class Holidays {
    private Holidays() { }

    public static final String[] NAMES = { "New Year's Day", "MLK Day", "Presidents' Day", "Memorial Day", "Juneteenth", "July 4th",
        "Labor Day", "Columbus Day", "Veterans Day", "Thanksgiving", "Day after Thanksgiving", "Christmas" };
    /** PG&E's eight, ticked to start with */
    public static final int USUAL = 1 | 1 << 2 | 1 << 3 | 1 << 5 | 1 << 6 | 1 << 8 | 1 << 9 | 1 << 11;
    public static final int ALL = (1 << NAMES.length) - 1;

    /** is the day one of those in the set */
    public static boolean on(int set, Calendar c) {
        return set != 0 && on(set, c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), (c.get(Calendar.DAY_OF_WEEK) + 5) % 7);
    }

    /** day: Monday 0 .. Sunday 6 */
    static boolean on(int set, int month, int date, int day) {
        int nth = (date - 1) / 7 + 1, k = -1;
        switch (month) {
            case 1: k = fixed(date, day, 1) ? 0 : day == 0 && nth == 3 ? 1 : -1; break;
            case 2: k = day == 0 && nth == 3 ? 2 : -1; break;
            case 5: k = day == 0 && date >= 25 ? 3 : -1; break;
            case 6: k = fixed(date, day, 19) ? 4 : -1; break;
            case 7: k = fixed(date, day, 4) ? 5 : -1; break;
            case 9: k = day == 0 && nth == 1 ? 6 : -1; break;
            case 10: k = day == 0 && nth == 2 ? 7 : -1; break;
            case 11: k = fixed(date, day, 11) ? 8 : day == 3 && nth == 4 ? 9 : day == 4 && date >= 23 && date <= 29 ? 10 : -1; break;
            case 12: k = fixed(date, day, 25) ? 11 : -1; break;
            default: break;
        }
        return k >= 0 && (set >> k & 1) == 1;
    }

    private static boolean fixed(int date, int day, int on) { return date == on || day == 0 && date == on + 1; }
}
