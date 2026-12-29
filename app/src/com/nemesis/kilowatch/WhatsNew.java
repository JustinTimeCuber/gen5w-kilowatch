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

    static final String ID = "0.2.3";
    static final String[] LINES = {
        "Turning changes off now ends 100% once and puts your limits back.",
        "It also puts back a limit that was lowered to stop a charge.",
        "With HMG-API, both star keys are set in the car's button settings.",
        "A star key you set in Kilowatch before keeps working.",
        "Battery size by your drives, to compare: Settings > Rates and battery.",
        "HMG-API 2.0: the phone page stays off its new hotspot.",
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
