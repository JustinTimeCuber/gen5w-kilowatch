package com.nemesis.kilowatch;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * A card with what's new, shown once after an update (DashView, over the Charging page), and
 * again from Settings > About. ID changes whenever LINES do, so each set is shown once. Not
 * shown on a fresh install: nothing there is "new" to its owner.
 */
final class WhatsNew {
    private WhatsNew() { }

    static final String ID = "0.2.3-4";
    static final String[] LINES = {
        "Change your limits with one tap on them: Charging or Plan page.",
        "Charging away from home: enter the price, and it's remembered.",
        "Summer and winter prices, and holidays: Plan, Edit, a place, Cost.",
        "Off-peak hours can be filled in from the hours in Cost.",
        "Open Kilowatch when you park at home: Settings > Keys and pop-ups.",
        "Energy page: power coming back shows with a minus.",
        "Smart charging sends its hours again if the car missed them.",
        "Turning changes off puts back limits from 100% once or a stop.",
        "With HMG-API, both star keys are set in the car's button settings.",
        "Battery size by your drives, to compare: Settings > Rates and battery.",
        "Ioniq 6: the charge port can be closed too, since 0.2.2.",
    };

    /** true once after an update that brought new LINES */
    static boolean due(Context c) {
        SharedPreferences sp = c.getSharedPreferences("settings", Context.MODE_PRIVATE);
        String seen = sp.getString("seenNews", null);
        if (ID.equals(seen)) return false;
        boolean used = seen != null || new java.io.File(c.getFilesDir(), "sessions.csv").exists();
        if (!used) seen(c);   // a fresh install: nothing to show, and not next time either
        return used;
    }

    static void seen(Context c) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("seenNews", ID).apply();
    }
}
