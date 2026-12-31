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

    static final String ID = "0.2.3-6";
    /** the few that most owners notice, each on a line; everything is in the release notes, a scan away (Nick, 2026-12-30) */
    static final String[] LINES = {
        "Tap your limits to change them",
        "Charging away: enter the price once",
        "Summer and winter prices, and holidays",
        "Can open by itself when you park at home",
        "More reliable Smart charging",
        "Your own server? Update it too",
    };

    /** this version's release notes; a test build has none of its own, so the list */
    static String link(String version) {
        String all = "https://github.com/zpoon/gen5w-kilowatch/releases";
        return version != null && version.matches("[0-9]+(\\.[0-9]+)+") ? all + "/tag/v" + version : all;
    }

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
