package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Typeface;

/** Mitgelieferte Schriften (alle Open Font License, inkl. Umlaute). */
final class Schriften {
    static final String[] NAMEN = {"Handschrift", "Pinsel", "Schwung", "Marker", "Plakat", "Retro", "Kreide", "Elegant", "Rund", "Comic", "Zart", "Modern", "Klar", "Weihnachtsberg", "Zuckerstange", "Schneegestöber", "Fraktur", "Festtag", "Kapitell", "Märchen", "Prinzessin", "Zauberwald", "Gotisch", "Grußkarte", "Kalligrafie", "Feder", "Paris", "Hauch", "Tusche", "Fünfziger", "Keks", "Brief", "Notizzettel", "Bleistift", "Füller", "Filzstift", "Tafel", "Schreibmaschine", "Western", "Titel", "Stempel", "Spaß", "Poster", "Straße", "Leuchtreklame", "Kirsche", "Schlank", "Weich", "Leicht"};
    static final String[] DATEIEN = {"caveat_bold", "pacifico", "dancing_script", "permanent_marker", "bebas_neue", "lobster", "amatic_sc", "playfair_display", "fredoka", "bangers", "satisfy", "righteous", "manrope_extrabold", "mountains_of_christmas", "emilys_candy", "snowburst_one", "unifrakturmaguntia", "berkshire_swash", "cinzel_decorative", "henny_penny", "princess_sofia", "mystery_quest", "grenze_gotisch", "great_vibes", "pinyon_script", "allura", "parisienne", "sacramento", "kaushan_script", "yellowtail", "cookie", "courgette", "indie_flower", "shadows_into_light", "kalam", "rock_salt", "fredericka_the_great", "special_elite", "rye", "abril_fatface", "alfa_slab_one", "luckiest_guy", "lilita_one", "bungee", "monoton", "cherry_swash", "oswald", "comfortaa", "quicksand"};
    /** Gruppe für die Auswahl: W = Weihnachtlich, S = Schreibschrift, H = Handschrift, A = Auffällig, K = Klassisch & klar */
    static final String GRUPPEN = "HSSHASHKKASAKWWWWWWWWWWSSSSSSSSSHHHHHKAAAAAAAAKKK";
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
