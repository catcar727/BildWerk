package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Typeface;

/** Mitgelieferte Schriften (alle Open Font License, inkl. Umlaute). */
final class Schriften {
    static final String[] NAMEN = {"Handschrift", "Pinsel", "Schwung", "Marker", "Plakat", "Retro", "Kreide", "Elegant", "Rund", "Comic", "Zart", "Modern", "Klar"};
    static final String[] DATEIEN = {"caveat_bold", "pacifico", "dancing_script", "permanent_marker", "bebas_neue", "lobster", "amatic_sc", "playfair_display", "fredoka", "bangers", "satisfy", "righteous", "manrope_extrabold"};
    private static final Typeface[] CACHE = new Typeface[NAMEN.length];
    private static Context app;

    static void init(Context c) { app = c.getApplicationContext(); }

    static Typeface get(int i) {
        if (i < 0 || i >= NAMEN.length) i = 0;
        if (CACHE[i] == null) {
            try { CACHE[i] = Typeface.createFromAsset(app.getAssets(), "fonts/" + DATEIEN[i] + ".ttf"); }
            catch (Exception e) { CACHE[i] = Typeface.DEFAULT_BOLD; }
        }
        return CACHE[i];
    }

    static final int[] FARBEN = {
            0xFFFFFFFF, 0xFF1E1E1E, 0xFFD4AF37, 0xFFE8505B, 0xFFF27C95, 0xFFF6A21E,
            0xFFFFD93B, 0xFF6CC56C, 0xFF2BA6B5, 0xFF2D5AA8, 0xFF8E5CC9, 0xFF8A5A1C
    };
}
