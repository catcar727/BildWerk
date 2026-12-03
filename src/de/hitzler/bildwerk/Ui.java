package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Typeface;

/** Schriften für das Zeichnen der Rahmen (die Oberfläche selbst ist HTML). */
final class Ui {
    static final int GOLD = 0xFFD4AF37; // Druckfarbe einiger Rahmen, nicht UI
    static Typeface REG, SEMI, XBOLD;

    static void init(Context c) {
        if (REG != null) return;
        try {
            REG = Typeface.createFromAsset(c.getAssets(), "fonts/manrope_regular.ttf");
            SEMI = Typeface.createFromAsset(c.getAssets(), "fonts/manrope_semibold.ttf");
            XBOLD = Typeface.createFromAsset(c.getAssets(), "fonts/manrope_extrabold.ttf");
        } catch (Exception e) {
            REG = Typeface.DEFAULT; SEMI = Typeface.DEFAULT_BOLD; XBOLD = Typeface.DEFAULT_BOLD;
        }
    }
}
