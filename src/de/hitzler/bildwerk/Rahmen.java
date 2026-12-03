package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/** Rahmen, die per Code gezeichnet werden – passen dadurch zu jedem Papier und jeder Ausrichtung. */
final class Rahmen {
    static final String[] KATEGORIEN = {"Alle", "Weihnachten", "Elegant", "Klassisch", "Polaroid", "Urlaub", "Anlässe", "Jahreszeiten", "Wetter", "Lustig"};

    final int kind;
    final String name, cat;

    private Rahmen(int kind, String name, String cat) { this.kind = kind; this.name = name; this.cat = cat; }

    static final int OHNE = 0, WEISS = 1, GALERIE = 2, SCHWARZ = 3, GOLD = 4, POLAROID = 5, POLA_MINT = 6, POLA_ROSA = 7,
            POSTKARTE = 8, STRAND = 9, STEMPEL = 10, FILM = 11, KONFETTI = 12, HERZEN = 13, STERNE = 14, GEBURTSTAG = 15,
            COMIC = 16, RUND = 17, BERGE = 18, WEIHNACHT = 19, WINTER = 20, HERBST = 21, BLUMEN = 22, REGENBOGEN = 23,
            NEON = 24, KREIDE = 25, KLEBEBAND = 26, TICKET = 27, OSTERN = 28, BALLONS = 29, SCHULE = 30, HOCHZEIT = 31, BABY = 32,
            W_WERK = 33, W_POLA = 34, W_STEMPEL = 35, W_TAGEBUCH = 36, W_MINI = 37,
            SOMMER = 38, HALLOWEEN = 39, SILVESTER = 40, ABSCHLUSS = 41, CAMPING = 42, UNTERWASSER = 43, PALMEN = 44,
            ZEITUNG = 45, GESUCHT = 46, PIXEL = 47, HOLZ = 48, MUSEUM = 49,
            ARTDECO = 50, MARMOR = 51, BORDEAUX = 52, SMARAGD = 53, NACHTBLAU = 54, CHAMPAGNER = 55, PASSEPARTOUT = 56,
            ROSEGOLD = 57, LORBEER = 58, BAROCK = 59, SCHWARZGOLD = 60, AQUARELL = 61;

    static boolean elegant(int k) { return k >= ARTDECO && k <= AQUARELL; }

    /** Wetter zum Aufnahmezeitpunkt des aktuellen Fotos (null = noch nicht geladen). */
    static Wetter.Info wetter;

    boolean isWetter() { return kind >= W_WERK && kind <= W_MINI; }

    static final Rahmen[] ALLE = {
            new Rahmen(Weihnacht.TANNE_U, "Tanne · unten", "Weihnachten"),
            new Rahmen(Weihnacht.SCHNEE_U, "Schnee · unten", "Weihnachten"),
            new Rahmen(Weihnacht.KERZE_U, "Kerzenlicht · unten", "Weihnachten"),
            new Rahmen(Weihnacht.ROT_O, "Lichterkette · oben", "Weihnachten"),
            new Rahmen(Weihnacht.NACHT_O, "Sternennacht · oben", "Weihnachten"),
            new Rahmen(Weihnacht.LEBKUCHEN_O, "Lebkuchen · oben", "Weihnachten"),
            new Rahmen(Weihnacht.NACHT_L, "Nachtblau · links", "Weihnachten"),
            new Rahmen(Weihnacht.TANNE_L, "Tannengrün · links", "Weihnachten"),
            new Rahmen(Weihnacht.CREME_R, "Creme · rechts", "Weihnachten"),
            new Rahmen(Weihnacht.ROT_R, "Weihnachtsrot · rechts", "Weihnachten"),
            new Rahmen(Weihnacht.GOLD_A, "Goldglanz · rundum", "Weihnachten"),
            new Rahmen(Weihnacht.WINTER_A, "Winterzauber · rundum", "Weihnachten"),
            new Rahmen(Weihnacht.ECKE_UL, "Sternenecke · unten links", "Weihnachten"),
            new Rahmen(Weihnacht.ECKE_OR, "Schneeecke · oben rechts", "Weihnachten"),
            new Rahmen(Weihnacht.MARKT_B, "Weihnachtsmarkt · oben & unten", "Weihnachten"),
            new Rahmen(Weihnacht.KUGEL_K, "Schneekugel", "Weihnachten"),
            new Rahmen(Weihnacht.GESCHENK_U, "Geschenk · unten", "Weihnachten"),
            new Rahmen(Weihnacht.ADVENT_U, "Adventskranz · unten", "Weihnachten"),
            new Rahmen(Weihnacht.POLA_U, "Polaroid weich", "Weihnachten"),
            new Rahmen(ARTDECO, "Art déco", "Elegant"),
            new Rahmen(BORDEAUX, "Bordeaux", "Elegant"),
            new Rahmen(MARMOR, "Marmor", "Elegant"),
            new Rahmen(SMARAGD, "Smaragd", "Elegant"),
            new Rahmen(NACHTBLAU, "Nachtblau", "Elegant"),
            new Rahmen(CHAMPAGNER, "Champagner", "Elegant"),
            new Rahmen(ROSEGOLD, "Roségold", "Elegant"),
            new Rahmen(LORBEER, "Lorbeer", "Elegant"),
            new Rahmen(BAROCK, "Barock", "Elegant"),
            new Rahmen(SCHWARZGOLD, "Schwarz & Gold", "Elegant"),
            new Rahmen(PASSEPARTOUT, "Passepartout", "Elegant"),
            new Rahmen(AQUARELL, "Aquarell", "Elegant"),
            new Rahmen(OHNE, "Ohne Rahmen", "Klassisch"),
            new Rahmen(WEISS, "Weißer Rand", "Klassisch"),
            new Rahmen(GALERIE, "Galerie", "Klassisch"),
            new Rahmen(SCHWARZ, "Schwarz", "Klassisch"),
            new Rahmen(GOLD, "Goldlinie", "Klassisch"),
            new Rahmen(RUND, "Abgerundet", "Klassisch"),
            new Rahmen(HOLZ, "Holzrahmen", "Klassisch"),
            new Rahmen(MUSEUM, "Museum", "Klassisch"),
            new Rahmen(POLAROID, "Polaroid", "Polaroid"),
            new Rahmen(POLA_MINT, "Polaroid Mint", "Polaroid"),
            new Rahmen(POLA_ROSA, "Polaroid Rosé", "Polaroid"),
            new Rahmen(POSTKARTE, "Postkarte", "Urlaub"),
            new Rahmen(STRAND, "Strand", "Urlaub"),
            new Rahmen(BERGE, "Berge", "Urlaub"),
            new Rahmen(STEMPEL, "Reisestempel", "Urlaub"),
            new Rahmen(TICKET, "Bordkarte", "Urlaub"),
            new Rahmen(FILM, "Filmstreifen", "Urlaub"),
            new Rahmen(PALMEN, "Palmen", "Urlaub"),
            new Rahmen(UNTERWASSER, "Unterwasser", "Urlaub"),
            new Rahmen(CAMPING, "Camping", "Urlaub"),
            new Rahmen(GEBURTSTAG, "Geburtstag", "Anlässe"),
            new Rahmen(BALLONS, "Luftballons", "Anlässe"),
            new Rahmen(WEIHNACHT, "Klassisch rot", "Weihnachten"),
            new Rahmen(OSTERN, "Ostern", "Anlässe"),
            new Rahmen(HOCHZEIT, "Hochzeit", "Anlässe"),
            new Rahmen(BABY, "Baby", "Anlässe"),
            new Rahmen(SCHULE, "Schulstart", "Anlässe"),
            new Rahmen(ABSCHLUSS, "Abschluss", "Anlässe"),
            new Rahmen(HALLOWEEN, "Halloween", "Anlässe"),
            new Rahmen(SILVESTER, "Silvester", "Anlässe"),
            new Rahmen(W_WERK, "WetterWerk", "Wetter"),
            new Rahmen(W_POLA, "Wetter-Polaroid", "Wetter"),
            new Rahmen(W_TAGEBUCH, "Reisetagebuch", "Wetter"),
            new Rahmen(W_STEMPEL, "Wetter-Plakette", "Wetter"),
            new Rahmen(W_MINI, "Wetter schlicht", "Wetter"),
            new Rahmen(BLUMEN, "Frühling", "Jahreszeiten"),
            new Rahmen(SOMMER, "Sommer", "Jahreszeiten"),
            new Rahmen(HERBST, "Herbst", "Jahreszeiten"),
            new Rahmen(WINTER, "Winter", "Jahreszeiten"),
            new Rahmen(KONFETTI, "Konfetti", "Lustig"),
            new Rahmen(HERZEN, "Herzen", "Lustig"),
            new Rahmen(STERNE, "Sternenhimmel", "Lustig"),
            new Rahmen(COMIC, "Comic", "Lustig"),
            new Rahmen(REGENBOGEN, "Regenbogen", "Lustig"),
            new Rahmen(NEON, "Neon", "Lustig"),
            new Rahmen(KREIDE, "Kreidetafel", "Lustig"),
            new Rahmen(KLEBEBAND, "Klebeband", "Lustig"),
            new Rahmen(ZEITUNG, "Zeitung", "Lustig"),
            new Rahmen(GESUCHT, "Gesucht", "Lustig"),
            new Rahmen(PIXEL, "Pixel", "Lustig"),
    };

    static Rahmen byKind(int k) { for (Rahmen r : ALLE) if (r.kind == k) return r; return ALLE[0]; }

    static Typeface HAND, BOLD, REG;

    static void init(Context c) {
        if (HAND != null) return;
        try { HAND = Typeface.createFromAsset(c.getAssets(), "fonts/caveat_bold.ttf"); } catch (Exception e) { HAND = Typeface.SERIF; }
        BOLD = Ui.XBOLD != null ? Ui.XBOLD : Typeface.DEFAULT_BOLD;
        REG = Ui.SEMI != null ? Ui.SEMI : Typeface.DEFAULT;
    }

    boolean hasText() {
        if (Weihnacht.is(kind)) return true;
        switch (kind) {
            case POLAROID: case POLA_MINT: case POLA_ROSA: case POSTKARTE: case STRAND: case BERGE:
            case STEMPEL: case GEBURTSTAG: case COMIC: case WEIHNACHT: case KREIDE: case TICKET: case OSTERN:
            case BALLONS: case SCHULE: case HOCHZEIT: case BABY:
            case W_WERK: case W_POLA: case W_STEMPEL: case W_TAGEBUCH: case W_MINI:
            case SOMMER: case HALLOWEEN: case SILVESTER: case ABSCHLUSS: case CAMPING: case PALMEN: case ZEITUNG: case GESUCHT: case MUSEUM: return true;
            case ARTDECO: case MARMOR: case BORDEAUX: case SMARAGD: case NACHTBLAU: case CHAMPAGNER: case PASSEPARTOUT:
            case ROSEGOLD: case LORBEER: case BAROCK: case SCHWARZGOLD: case AQUARELL: return true;
            default: return false;
        }
    }

    String defaultText() {
        if (Weihnacht.is(kind)) return Weihnacht.text(kind);
        Calendar c = Calendar.getInstance();
        int y = c.get(Calendar.YEAR);
        String monat = c.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.GERMANY);
        switch (kind) {
            case POLAROID: case POLA_MINT: case POLA_ROSA: return monat + " " + y;
            case POSTKARTE: return "Grüße aus Italien";
            case STRAND: return "Sommer " + y;
            case BERGE: return "Bergliebe " + y;
            case STEMPEL: return "Urlaub " + y;
            case GEBURTSTAG: return "Alles Gute!";
            case COMIC: return "WOW!";
            case WEIHNACHT: return "Frohe Weihnachten";
            case KREIDE: return "Bester Tag ever";
            case TICKET: return "Mallorca";
            case OSTERN: return "Frohe Ostern";
            case BALLONS: return "Party Time!";
            case SCHULE: return "Mein erster Schultag";
            case HOCHZEIT: return "Just Married";
            case BABY: return "Willkommen, kleiner Schatz";
            case SOMMER: return "Sommer " + y;
            case HALLOWEEN: return "Happy Halloween";
            case SILVESTER: return "Frohes neues Jahr " + (c.get(Calendar.MONTH) == Calendar.DECEMBER ? y + 1 : y);
            case ABSCHLUSS: return "Geschafft!";
            case CAMPING: return "Abenteuer " + y;
            case PALMEN: return "Aloha!";
            case ZEITUNG: return "Sensation im Urlaub!";
            case GESUCHT: return "Die Urlaubsbande";
            case MUSEUM: return "Meisterwerk, " + y;
            case ARTDECO: return "Unvergesslich";
            case MARMOR: return "Für immer";
            case BORDEAUX: return "Ein besonderer Moment";
            case SMARAGD: return "Erinnerung";
            case NACHTBLAU: return "Sternstunde";
            case CHAMPAGNER: return "Unser Tag";
            case PASSEPARTOUT: return "Edition " + y;
            case ROSEGOLD: return "Liebe";
            case LORBEER: return "Ehrentag";
            case BAROCK: return "Prachtstück";
            case SCHWARZGOLD: return "Moments";
            case AQUARELL: return "Leichtigkeit";
            case W_WERK: case W_POLA: case W_STEMPEL: case W_TAGEBUCH: case W_MINI:
                return wetter != null && wetter.ort != null && !wetter.ort.isEmpty() ? wetter.ort : "Ort";
            default: return "";
        }
    }

    /** Ecken-Radius des Fotofensters (0 = eckig). */
    float radius(float w, float h) { return kind == RUND ? u(w, h) * 6 : 0; }

    static float u(float w, float h) { return Math.min(w, h) / 100f; }

    /** Fotofenster innerhalb des Papiers (w × h). */
    RectF window(float w, float h) {
        if (Weihnacht.is(kind)) return Weihnacht.window(kind, w, h);
        float u = u(w, h);
        switch (kind) {
            case OHNE: return new RectF(0, 0, w, h);
            case WEISS: return inset(w, h, 5 * u, 5 * u, 5 * u, 5 * u);
            case GALERIE: return inset(w, h, 9 * u, 9 * u, 9 * u, 9 * u);
            case SCHWARZ: return inset(w, h, 6 * u, 6 * u, 6 * u, 6 * u);
            case GOLD: return inset(w, h, 8 * u, 8 * u, 8 * u, 8 * u);
            case RUND: return inset(w, h, 6 * u, 6 * u, 6 * u, 6 * u);
            case POLAROID: case POLA_MINT: case POLA_ROSA: return inset(w, h, 6 * u, 6 * u, 6 * u, 25 * u);
            case POSTKARTE: return inset(w, h, 9 * u, 9 * u, 9 * u, 24 * u);
            case STRAND: case BERGE: return inset(w, h, 6 * u, 6 * u, 6 * u, 25 * u);
            case STEMPEL: return inset(w, h, 5 * u, 5 * u, 5 * u, 5 * u);
            case FILM: return w <= h ? inset(w, h, 14 * u, 4 * u, 14 * u, 4 * u) : inset(w, h, 4 * u, 14 * u, 4 * u, 14 * u);
            case KONFETTI: case HERZEN: case STERNE: return inset(w, h, 8 * u, 8 * u, 8 * u, 8 * u);
            case GEBURTSTAG: return inset(w, h, 7 * u, 7 * u, 7 * u, 24 * u);
            case COMIC: return inset(w, h, 6 * u, 6 * u, 6 * u, 6 * u);
            case WINTER: case HERBST: case NEON: return inset(w, h, 8 * u, 8 * u, 8 * u, 8 * u);
            case BLUMEN: return inset(w, h, 9 * u, 9 * u, 9 * u, 9 * u);
            case REGENBOGEN: return inset(w, h, 9 * u, 9 * u, 9 * u, 9 * u);
            case KLEBEBAND: return inset(w, h, 9 * u, 9 * u, 9 * u, 9 * u);
            case WEIHNACHT: case OSTERN: case BALLONS: case HOCHZEIT: case BABY: return inset(w, h, 7 * u, 7 * u, 7 * u, 23 * u);
            case KREIDE: return inset(w, h, 9 * u, 9 * u, 9 * u, 23 * u);
            case SCHULE: return inset(w, h, 7 * u, 7 * u, 7 * u, 24 * u);
            case TICKET: return inset(w, h, 5 * u, 5 * u, 5 * u, 28 * u);
            case W_WERK: return new RectF(0, 0, w, h);
            case W_POLA: return inset(w, h, 6 * u, 6 * u, 6 * u, 27 * u);
            case W_STEMPEL: return inset(w, h, 5 * u, 5 * u, 5 * u, 5 * u);
            case W_TAGEBUCH: return inset(w, h, 7 * u, 7 * u, 7 * u, 27 * u);
            case W_MINI: return inset(w, h, 5 * u, 5 * u, 5 * u, 14 * u);
            case SOMMER: case ABSCHLUSS: case CAMPING: case PALMEN: return inset(w, h, 7 * u, 7 * u, 7 * u, 24 * u);
            case HALLOWEEN: case SILVESTER: return inset(w, h, 7 * u, 7 * u, 7 * u, 23 * u);
            case UNTERWASSER: case PIXEL: return inset(w, h, 8 * u, 8 * u, 8 * u, 8 * u);
            case ZEITUNG: return inset(w, h, 6 * u, 30 * u, 6 * u, 16 * u);
            case GESUCHT: return inset(w, h, 10 * u, 25 * u, 10 * u, 27 * u);
            case HOLZ: return inset(w, h, 9 * u, 9 * u, 9 * u, 9 * u);
            case MUSEUM: return inset(w, h, 16 * u, 16 * u, 16 * u, 20 * u);
            case ARTDECO: case BORDEAUX: case NACHTBLAU: case ROSEGOLD: case AQUARELL: return inset(w, h, 10 * u, 10 * u, 10 * u, 23 * u);
            case MARMOR: case SMARAGD: return inset(w, h, 9 * u, 9 * u, 9 * u, 21 * u);
            case CHAMPAGNER: case LORBEER: return inset(w, h, 9 * u, 9 * u, 9 * u, 25 * u);
            case PASSEPARTOUT: return inset(w, h, 14 * u, 14 * u, 14 * u, 22 * u);
            case BAROCK: return inset(w, h, 14 * u, 14 * u, 14 * u, 24 * u);
            case SCHWARZGOLD: return inset(w, h, 7 * u, 7 * u, 7 * u, 17 * u);
            default: return new RectF(0, 0, w, h);
        }
    }

    private static RectF inset(float w, float h, float l, float t, float r, float b) { return new RectF(l, t, w - r, h - b); }

    /** Hintergrund (unter dem Foto). */
    void back(Canvas c, float w, float h) {
        if (Weihnacht.is(kind)) Weihnacht.back(kind, c, w, h); else backInner(c, w, h);
        // eigene Rahmenfarbe: ganze Fläche einfärben, das Foto kommt danach darüber
        if (ovFrame != 0) c.drawColor(ovFrame);
    }

    private void backInner(Canvas c, float w, float h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int bg;
        switch (kind) {
            case SCHWARZ: case FILM: bg = 0xFF111111; break;
            case GOLD: bg = 0xFF14110A; break;
            case RUND: bg = 0xFFF2E8D5; break;
            case POLAROID: bg = 0xFFFBFAF6; break;
            case POLA_MINT: bg = 0xFFCFEBDD; break;
            case POLA_ROSA: bg = 0xFFF6D6DE; break;
            case STRAND: bg = 0xFFF3E2B8; break;
            case BERGE: bg = 0xFFE7EEF3; break;
            case HERZEN: bg = 0xFFF9D3DC; break;
            case STERNE: bg = 0xFF1B2340; break;
            case COMIC: bg = 0xFFFFD93B; break;
            case WEIHNACHT: bg = 0xFF9E1B22; break;
            case WINTER: bg = 0xFFDCEBF7; break;
            case HERBST: bg = 0xFFF4E3C8; break;
            case BLUMEN: bg = 0xFFFFF6E9; break;
            case NEON: bg = 0xFF0B0B12; break;
            case KREIDE: bg = 0xFF6B4A2B; break;
            case KLEBEBAND: bg = 0xFFF7F3EA; break;
            case OSTERN: bg = 0xFFEAF6E3; break;
            case SCHULE: bg = 0xFFFFF8DC; break;
            case HOCHZEIT: bg = 0xFFFBF7F0; break;
            case BABY: bg = 0xFFEAF3FB; break;
            case W_POLA: bg = 0xFFFBFAF6; break;
            case W_TAGEBUCH: bg = 0xFFF5EEDC; break;
            case SOMMER: bg = 0xFFFFE9A8; break;
            case HALLOWEEN: bg = 0xFF1C1424; break;
            case SILVESTER: bg = 0xFF0E1430; break;
            case ABSCHLUSS: bg = 0xFFF3F0FA; break;
            case CAMPING: bg = 0xFF22303A; break;
            case UNTERWASSER: bg = 0xFF0E6A9A; break;
            case PALMEN: bg = 0xFFFFF3E0; break;
            case ZEITUNG: bg = 0xFFF2EEE6; break;
            case GESUCHT: bg = 0xFFE9D3A6; break;
            case PIXEL: bg = 0xFF2B2140; break;
            case HOLZ: bg = 0xFF8B5A2B; break;
            case MUSEUM: bg = 0xFF7A5A1E; break;
            case ARTDECO: bg = 0xFF0D0D0D; break;
            case MARMOR: bg = 0xFFF4F2EE; break;
            case PASSEPARTOUT: bg = 0xFFFAFAF7; break;
            case ROSEGOLD: bg = 0xFFF6E7E3; break;
            case LORBEER: bg = 0xFFFBF8F1; break;
            case BAROCK: bg = 0xFF121212; break;
            case SCHWARZGOLD: bg = 0xFF000000; break;
            case AQUARELL: bg = 0xFFFFFFFF; break;
            default: bg = Color.WHITE;
        }
        c.drawColor(bg);
        float u = u(w, h);
        if (kind == POSTKARTE) {
            // Luftpost-Streifen am Rand
            c.save();
            Path band = new Path();
            band.addRect(0, 0, w, h, Path.Direction.CW);
            band.addRect(4 * u, 4 * u, w - 4 * u, h - 4 * u, Path.Direction.CCW);
            band.setFillType(Path.FillType.EVEN_ODD);
            c.clipPath(band);
            float step = 7 * u;
            Path stripe = new Path();
            for (float x = -h; x < w + h; x += step * 2) {
                stripe.reset();
                stripe.moveTo(x, 0); stripe.lineTo(x + step, 0); stripe.lineTo(x + step - h, h); stripe.lineTo(x - h, h); stripe.close();
                p.setColor(0xFFD2393C); c.drawPath(stripe, p);
                stripe.offset(step, 0);
                p.setColor(0xFF2D5AA8); c.drawPath(stripe, p);
            }
            c.restore();
        }
        if (kind == COMIC) {
            // Rasterpunkte im Rand
            p.setColor(0x33E08A00);
            float d = 3.2f * u;
            for (float y = d / 2; y < h; y += d) for (float x = ((int) (y / d) % 2 == 0 ? d / 2 : d); x < w; x += d) c.drawCircle(x, y, d * 0.28f, p);
        }
        if (kind == REGENBOGEN) {
            int[] rb = {0xFFE8505B, 0xFFF6A21E, 0xFFFFD93B, 0xFF6CC56C, 0xFF2BA6B5, 0xFF2D5AA8, 0xFF8E5CC9};
            float b = 1.15f * u;
            for (int i = 0; i < rb.length; i++) { p.setColor(rb[i]); c.drawRect(i * b, i * b, w - i * b, h - i * b, p); }
            p.setColor(Color.WHITE);
            c.drawRect(rb.length * b, rb.length * b, w - rb.length * b, h - rb.length * b, p);
        }
        if (kind == KREIDE) {
            p.setColor(0xFF2F4A3A);
            c.drawRect(3 * u, 3 * u, w - 3 * u, h - 3 * u, p);
            p.setColor(0x0AFFFFFF);
            Random r = new Random(4);
            for (int i = 0; i < 14; i++) { float x = r.nextFloat() * w, y = r.nextFloat() * h; c.drawCircle(x, y, (6 + r.nextFloat() * 10) * u, p); }
        }
        if (kind == SCHULE) {
            Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
            ln.setColor(0x334A90C2); ln.setStrokeWidth(0.25f * u); ln.setStyle(Paint.Style.STROKE);
            for (float y = 4 * u; y < h; y += 4 * u) c.drawLine(0, y, w, y, ln);
            ln.setColor(0x66E8505B);
            c.drawLine(4 * u, 0, 4 * u, h, ln);
        }
        if (kind == BABY) {
            Random r = new Random(3);
            int[] cols = {0x66F27C95, 0x662BA6B5, 0x66FFD93B, 0x666CC56C};
            for (float y = 2 * u; y < h; y += 5 * u) for (float x = ((int) (y / (5 * u)) % 2 == 0 ? 2 * u : 4.5f * u); x < w; x += 5 * u) {
                p.setColor(cols[r.nextInt(cols.length)]); c.drawCircle(x, y, 0.7f * u, p);
            }
        }
        if (kind == BORDEAUX || kind == SMARAGD || kind == NACHTBLAU || kind == CHAMPAGNER) {
            int a = kind == BORDEAUX ? 0xFF5A1426 : kind == SMARAGD ? 0xFF105240 : kind == NACHTBLAU ? 0xFF162A4D : 0xFFF8F0E0;
            int b = kind == BORDEAUX ? 0xFF2A0610 : kind == SMARAGD ? 0xFF06281D : kind == NACHTBLAU ? 0xFF0A1428 : 0xFFE9D6B6;
            Paint g = new Paint();
            g.setShader(new android.graphics.LinearGradient(0, 0, w * 0.3f, h, a, b, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, g);
            if (kind == NACHTBLAU) {
                Random r = new Random(54);
                p.setColor(0x55FFFFFF);
                for (int i = 0; i < 90; i++) c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (0.1f + r.nextFloat() * 0.22f) * u, p);
            }
        }
        if (kind == MARMOR) {
            Random r = new Random(51);
            Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
            for (int i = 0; i < 10; i++) { soft.setColor(r.nextBoolean() ? 0x0F8A8A8A : 0x0FD8C8B0); c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (12 + r.nextFloat() * 25) * u, soft); }
            Paint v = new Paint(Paint.ANTI_ALIAS_FLAG);
            v.setStyle(Paint.Style.STROKE); v.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 16; i++) {
                float x = r.nextFloat() * w, y = r.nextFloat() * h;
                double ang = r.nextDouble() * Math.PI;
                Path vein = new Path();
                vein.moveTo(x, y);
                float step = 3 * u;
                for (int k = 0; k < 40; k++) {
                    ang += (r.nextDouble() - 0.5) * 0.7;
                    x += (float) Math.cos(ang) * step; y += (float) Math.sin(ang) * step;
                    vein.lineTo(x, y);
                }
                v.setColor(r.nextInt(4) == 0 ? 0x44B8A47A : 0x33707070);
                v.setStrokeWidth((0.15f + r.nextFloat() * 0.45f) * u);
                c.drawPath(vein, v);
            }
        }
        if (kind == AQUARELL) {
            Random r = new Random(61);
            int[] cols = {0x1CE8A0A8, 0x1CA8C8A0, 0x1CB8A8D8, 0x1CF4C49A, 0x16A0C4D8};
            Paint wc = new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF win = window(w, h);
            for (int i = 0; i < 130; i++) {
                float[] pt = edgePoint(r, w, h, win, u, null);
                wc.setColor(cols[r.nextInt(cols.length)]);
                c.drawCircle(pt[0], pt[1], (3 + r.nextFloat() * 9) * u, wc);
            }
        }
        if (kind == BAROCK) {
            Paint g = new Paint();
            g.setShader(new android.graphics.LinearGradient(0, 0, w, h, new int[]{0xFF8A6A1E, 0xFFF2D480, 0xFFB08D2E, 0xFFF7E3A1, 0xFF8A6A1E}, null, android.graphics.Shader.TileMode.CLAMP));
            Path band = new Path();
            band.addRect(0, 0, w, h, Path.Direction.CW);
            band.addRect(5 * u, 5 * u, w - 5 * u, h - 5 * u, Path.Direction.CCW);
            band.setFillType(Path.FillType.EVEN_ODD);
            c.drawPath(band, g);
            Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
            d.setStyle(Paint.Style.STROKE); d.setColor(0x885E4314); d.setStrokeWidth(0.3f * u);
            c.drawRect(1.4f * u, 1.4f * u, w - 1.4f * u, h - 1.4f * u, d);
            c.drawRect(3.8f * u, 3.8f * u, w - 3.8f * u, h - 3.8f * u, d);
        }
        if (kind == UNTERWASSER) {
            Paint g = new Paint();
            g.setShader(new android.graphics.LinearGradient(0, 0, 0, h, 0xFF2FA4D4, 0xFF08405F, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, g);
        }
        if (kind == GESUCHT) {
            Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 6; i++) { g.setColor(((0x22 - i * 4) << 24) | 0x5A3A12); g.setStrokeWidth(2.5f * u); c.drawRect(i * 1.2f * u, i * 1.2f * u, w - i * 1.2f * u, h - i * 1.2f * u, g); }
            Random r = new Random(6);
            p.setColor(0x115A3A12);
            for (int i = 0; i < 26; i++) c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (1 + r.nextFloat() * 5) * u, p);
        }
        if (kind == HOLZ) {
            Random r = new Random(2);
            Paint gr = new Paint(Paint.ANTI_ALIAS_FLAG);
            gr.setStyle(Paint.Style.STROKE); gr.setStrokeWidth(0.35f * u);
            for (int i = 0; i < 70; i++) {
                gr.setColor(r.nextBoolean() ? 0x335A3410 : 0x22C08A50);
                float y = r.nextFloat() * h;
                Path g = new Path();
                g.moveTo(0, y);
                for (float x = 0; x < w; x += 8 * u) g.rQuadTo(4 * u, (r.nextFloat() - 0.5f) * 1.6f * u, 8 * u, 0);
                c.drawPath(g, gr);
            }
            for (int i = 0; i < 70; i++) {
                gr.setColor(r.nextBoolean() ? 0x335A3410 : 0x22C08A50);
                float x = r.nextFloat() * w;
                Path g = new Path();
                g.moveTo(x, 0);
                float cx = x;
                for (float y = 0; y < h; y += 8 * u) { g.quadTo(cx + (r.nextFloat() - 0.5f) * 1.6f * u, y + 4 * u, cx, y + 8 * u); }
                c.save();
                Path side = new Path();
                side.moveTo(0, 0); side.lineTo(9 * u, 9 * u); side.lineTo(9 * u, h - 9 * u); side.lineTo(0, h); side.close();
                side.moveTo(w, 0); side.lineTo(w - 9 * u, 9 * u); side.lineTo(w - 9 * u, h - 9 * u); side.lineTo(w, h); side.close();
                c.clipPath(side);
                p.setColor(0xFF8B5A2B);
                if (i == 0) c.drawRect(0, 0, w, h, p);
                c.drawPath(g, gr);
                c.restore();
            }
        }
        if (kind == MUSEUM) {
            int[] bands = {0xFF5E4314, 0xFFC9A646, 0xFFE8CC6E, 0xFFB08D2E, 0xFF6E5018};
            float[] widths = {2.2f, 2.8f, 1.6f, 2.4f, 1.2f};
            float off = 0;
            for (int i = 0; i < bands.length; i++) {
                p.setColor(bands[i]);
                c.drawRect(off * u, off * u, w - off * u, h - off * u, p);
                off += widths[i];
            }
            p.setColor(0xFFFBF8F0);
            c.drawRect(off * u, off * u, w - off * u, h - off * u, p);
            Paint orn = new Paint(Paint.ANTI_ALIAS_FLAG);
            orn.setColor(0xFFF3DD8A);
            float[][] cs = {{3.2f * u, 3.2f * u}, {w - 3.2f * u, 3.2f * u}, {3.2f * u, h - 3.2f * u}, {w - 3.2f * u, h - 3.2f * u}};
            for (float[] q : cs) { c.drawCircle(q[0], q[1], 2.4f * u, orn); }
            orn.setColor(0xFF8A6A20);
            for (float[] q : cs) { c.drawCircle(q[0], q[1], 1.1f * u, orn); }
        }
        if (kind == ZEITUNG) {
            Random r = new Random(19);
            p.setColor(0x08000000);
            for (int i = 0; i < 300; i++) c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, 0.25f * u, p);
        }
        if (kind == TICKET) {
            p.setColor(0xFF1E3A6B);
            c.drawRect(0, 0, w, 3 * u, p);
        }
        if (kind == STERNE) {
            Random r = new Random(11);
            p.setColor(0x55FFFFFF);
            for (int i = 0; i < 160; i++) c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (0.15f + r.nextFloat() * 0.3f) * u, p);
        }
    }

    static Typeface ovFont;
    static int ovColor;
    /** Größenfaktor für den Rahmentext (1 = Standard). */
    static float ovScale = 1f;
    /** Eigene Rahmenfarbe (0 = Farbe des Rahmens). Wird vom Aufrufer um back()/front() gesetzt. */
    static int ovFrame;
    /** Papierbreite des laufenden Zeichnens – Obergrenze für vergrößerten Text. */
    static float curW;

    /** Standardschrift des Rahmentexts (Index in Schriften), -1 = fest eingebaut. */
    int defaultFont() {
        if (Weihnacht.is(kind)) return Weihnacht.font(kind);
        switch (kind) {
            case WEIHNACHT: case HOCHZEIT: return 2;
            case W_TAGEBUCH: case ABSCHLUSS: case MUSEUM: return 7;
            case SOMMER: case PALMEN: return 1;
            case HALLOWEEN: return 5;
            case SILVESTER: return 2;
            case ZEITUNG: case GESUCHT: return 4;
            case BORDEAUX: case CHAMPAGNER: case ROSEGOLD: return 2;
            case MARMOR: case SMARAGD: case NACHTBLAU: case LORBEER: case BAROCK: return 7;
            case ARTDECO: return 4;
            case PASSEPARTOUT: case AQUARELL: return 10;
            case SCHWARZGOLD: return 12;
            case W_WERK: case W_STEMPEL: case W_MINI: return 12;
            case KREIDE: return 6;
            case TICKET: return 4;
            case OSTERN: case BALLONS: case BABY: return 8;
            case SCHULE: return 3;
            default: return 0;
        }
    }

    void front(Canvas c, float w, float h, String text) { front(c, w, h, text, -1, 0); }

    /** Verzierungen über dem Foto; fontIdx/color überschreiben den Stil des Rahmentexts (-1 / 0 = Standard). */
    void front(Canvas c, float w, float h, String text, int fontIdx, int color) { front(c, w, h, text, fontIdx, color, 1f); }

    void front(Canvas c, float w, float h, String text, int fontIdx, int color, float scale) {
        ovScale = scale > 0 ? scale : 1f;
        curW = w;
        ovFont = fontIdx >= 0 ? Schriften.get(fontIdx) : null;
        ovColor = color;
        try { frontInner(c, w, h, text); } finally { ovFont = null; ovColor = 0; ovScale = 1f; }
    }

    private void frontInner(Canvas c, float w, float h, String text) {
        if (Weihnacht.is(kind)) { Weihnacht.front(kind, c, w, h, text); return; }
        float u = u(w, h);
        RectF win = window(w, h);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE);
        String t = text == null ? "" : text.trim();
        switch (kind) {
            case GALERIE: {
                s.setColor(0xFF3A3A3A); s.setStrokeWidth(0.35f * u);
                RectF r = new RectF(win); r.inset(-2.2f * u, -2.2f * u);
                c.drawRect(r, s);
                break;
            }
            case GOLD: {
                s.setColor(Ui.GOLD); s.setStrokeWidth(0.5f * u);
                RectF r = new RectF(win); r.inset(-2.6f * u, -2.6f * u);
                c.drawRect(r, s);
                break;
            }
            case POLAROID: case POLA_MINT: case POLA_ROSA: {
                int col = kind == POLAROID ? 0xFF2B2B2B : kind == POLA_MINT ? 0xFF1F5E45 : 0xFF7A2E45;
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.58f, w - 12 * u, 11 * u, col, HAND, p);
                break;
            }
            case POSTKARTE: {
                // Briefmarke
                float sw = 15 * u, sh = 18 * u, sx = w - 9 * u - sw, sy = win.bottom + 3 * u;
                if (sy + sh > h - 5 * u) { sh = h - 5 * u - sy; sw = sh * 0.83f; sx = w - 9 * u - sw; }
                p.setColor(Color.WHITE);
                c.drawRect(sx, sy, sx + sw, sy + sh, p);
                Paint perf = new Paint(Paint.ANTI_ALIAS_FLAG);
                perf.setStyle(Paint.Style.STROKE);
                perf.setColor(0xFFBBBBBB);
                perf.setStrokeWidth(0.9f * u);
                perf.setPathEffect(new DashPathEffect(new float[]{0.9f * u, 0.9f * u}, 0));
                c.drawRect(sx, sy, sx + sw, sy + sh, perf);
                p.setColor(0xFFF2A541);
                c.drawRect(sx + 1.8f * u, sy + 1.8f * u, sx + sw - 1.8f * u, sy + sh - 1.8f * u, p);
                p.setColor(0xFFFFF3C4);
                c.drawCircle(sx + sw / 2, sy + sh * 0.42f, Math.min(sw, sh) * 0.18f, p);
                p.setColor(0xFF2D8FA8);
                c.drawRect(sx + 1.8f * u, sy + sh * 0.68f, sx + sw - 1.8f * u, sy + sh - 1.8f * u, p);
                // Poststempel-Wellen
                s.setColor(0x99333333); s.setStrokeWidth(0.45f * u);
                for (int i = 0; i < 3; i++) {
                    Path wv = new Path();
                    float y0 = sy + sh * 0.35f + i * 2.2f * u;
                    wv.moveTo(sx - 12 * u, y0);
                    for (int k = 0; k < 4; k++) wv.rQuadTo(1.5f * u, -1.2f * u, 3 * u, 0);
                    c.drawPath(wv, s);
                }
                caption(c, t, 9 * u + (sx - 24 * u) / 2f + 2 * u, win.bottom + (h - 4 * u - win.bottom) * 0.55f, sx - 24 * u, 11 * u, 0xFF1E3A6B, HAND, p);
                break;
            }
            case STRAND: {
                float base = h - 4 * u;
                // Sonne
                float cx = w - 13 * u, cy = win.bottom + (h - win.bottom) * 0.45f, r = 5 * u;
                p.setColor(0xFFF6A21E);
                c.drawCircle(cx, cy, r, p);
                s.setColor(0xFFF6A21E); s.setStrokeWidth(0.9f * u); s.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8;
                    c.drawLine(cx + (float) Math.cos(a) * r * 1.35f, cy + (float) Math.sin(a) * r * 1.35f, cx + (float) Math.cos(a) * r * 1.8f, cy + (float) Math.sin(a) * r * 1.8f, s);
                }
                // Wellen
                for (int i = 0; i < 2; i++) {
                    Path wv = new Path();
                    float y = base - i * 2.6f * u;
                    wv.moveTo(0, y);
                    boolean up = true;
                    for (float x = 0; x < w; x += 4 * u) { wv.rQuadTo(2 * u, (up ? -1.6f : 1.6f) * u, 4 * u, 0); up = !up; }
                    s.setColor(i == 0 ? 0xFF2BA6B5 : 0xFF7FD0D9); s.setStrokeWidth(0.9f * u);
                    c.drawPath(wv, s);
                }
                caption(c, t, (w - 22 * u) / 2f + 3 * u, win.bottom + (h - win.bottom) * 0.48f, w - 34 * u, 11 * u, 0xFF8A5A1C, HAND, p);
                break;
            }
            case BERGE: {
                float yb = h - 3 * u;
                Path m = new Path();
                m.moveTo(0, yb); m.lineTo(8 * u, yb - 7 * u); m.lineTo(13 * u, yb - 3.5f * u); m.lineTo(19 * u, yb - 10 * u); m.lineTo(28 * u, yb); m.close();
                p.setColor(0xFF6F8FA6); c.drawPath(m, p);
                Path m2 = new Path();
                m2.moveTo(w, yb); m2.lineTo(w - 9 * u, yb - 9 * u); m2.lineTo(w - 15 * u, yb - 4 * u); m2.lineTo(w - 21 * u, yb - 7 * u); m2.lineTo(w - 28 * u, yb); m2.close();
                p.setColor(0xFF8AA6B9); c.drawPath(m2, p);
                p.setColor(Color.WHITE);
                Path snow = new Path();
                snow.moveTo(19 * u, yb - 10 * u); snow.lineTo(16.8f * u, yb - 7.4f * u); snow.lineTo(19 * u, yb - 8.1f * u); snow.lineTo(21.2f * u, yb - 7.2f * u); snow.close();
                c.drawPath(snow, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.42f, w - 60 * u, 10.5f * u, 0xFF2E4A5E, HAND, p);
                break;
            }
            case STEMPEL: {
                float r = 17 * u, cx = win.right - r * 0.85f, cy = win.bottom - r * 0.85f;
                c.save();
                c.rotate(-14, cx, cy);
                int red = 0xCCB3262B;
                s.setColor(red); s.setStrokeWidth(0.9f * u);
                c.drawCircle(cx, cy, r, s);
                s.setStrokeWidth(0.45f * u);
                c.drawCircle(cx, cy, r * 0.8f, s);
                p.setColor(red);
                caption(c, t.toUpperCase(Locale.GERMANY), cx, cy + 0.6f * u, r * 1.4f, 7f * u, red, BOLD, p);
                star(c, cx, cy - r * 0.5f, 2.2f * u, p);
                star(c, cx - 4.5f * u, cy + r * 0.5f, 1.5f * u, p);
                star(c, cx + 4.5f * u, cy + r * 0.5f, 1.5f * u, p);
                c.restore();
                break;
            }
            case FILM: {
                p.setColor(0xFFEDEDED);
                boolean vert = w <= h;
                float hole = 3.2f * u, gap = 7 * u;
                if (vert) {
                    for (float y = 3 * u; y + hole * 1.3f < h; y += gap) {
                        c.drawRoundRect(4 * u, y, 4 * u + hole * 1.5f, y + hole * 1.2f, 0.6f * u, 0.6f * u, p);
                        c.drawRoundRect(w - 4 * u - hole * 1.5f, y, w - 4 * u, y + hole * 1.2f, 0.6f * u, 0.6f * u, p);
                    }
                } else {
                    for (float x = 3 * u; x + hole * 1.3f < w; x += gap) {
                        c.drawRoundRect(x, 4 * u, x + hole * 1.2f, 4 * u + hole * 1.5f, 0.6f * u, 0.6f * u, p);
                        c.drawRoundRect(x, h - 4 * u - hole * 1.5f, x + hole * 1.2f, h - 4 * u, 0.6f * u, 0.6f * u, p);
                    }
                }
                break;
            }
            case KONFETTI: confetti(c, w, h, win, u, 110, 3, null); break;
            case GEBURTSTAG: {
                RectF txt = new RectF(w * 0.12f, win.bottom + 2 * u, w * 0.88f, h - 2 * u);
                confetti(c, w, h, win, u, 80, 5, txt);
                int[] cols = {0xFFE8505B, 0xFFF6A21E, 0xFF2BA6B5, 0xFF8E5CC9};
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.56f, w - 14 * u, 12 * u, cols[0], HAND, p);
                break;
            }
            case HERZEN: {
                Random r = new Random(5);
                int[] cols = {0xFFE8505B, 0xFFF27C95, 0xFFD43C6A, 0xFFFFFFFF};
                for (int i = 0; i < 60; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, null);
                    p.setColor(cols[r.nextInt(cols.length)]);
                    heart(c, pt[0], pt[1], (1.6f + r.nextFloat() * 2.4f) * u, r.nextFloat() * 40 - 20, p);
                }
                break;
            }
            case STERNE: {
                Random r = new Random(9);
                for (int i = 0; i < 55; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, null);
                    p.setColor(r.nextInt(4) == 0 ? Color.WHITE : 0xFFE8C34A);
                    star(c, pt[0], pt[1], (0.9f + r.nextFloat() * 2f) * u, p);
                }
                break;
            }
            case COMIC: {
                s.setColor(Color.BLACK); s.setStrokeWidth(1.4f * u);
                c.drawRect(win, s);
                if (t.isEmpty()) break;
                float bw = Math.min(46 * u, win.width() * 0.62f), bh = 17 * u;
                float bx = win.left + 4 * u, by = win.top + 4 * u;
                Path tail = new Path();
                tail.moveTo(bx + bw * 0.35f, by + bh * 0.8f);
                tail.lineTo(bx + bw * 0.5f, by + bh + 7 * u);
                tail.lineTo(bx + bw * 0.55f, by + bh * 0.8f);
                tail.close();
                p.setColor(Color.WHITE);
                RectF oval = new RectF(bx, by, bx + bw, by + bh);
                c.drawPath(tail, p); c.drawOval(oval, p);
                s.setStrokeWidth(0.8f * u);
                c.drawPath(tail, s); c.drawOval(oval, s);
                p.setColor(Color.WHITE);
                oval.inset(0.5f * u, 0.5f * u);
                c.drawOval(oval, p);
                c.save();
                c.rotate(-5, bx + bw / 2, by + bh / 2);
                caption(c, t.toUpperCase(Locale.GERMANY), bx + bw / 2, by + bh / 2, bw * 0.78f, 8.5f * u, 0xFFE0262E, BOLD, p);
                c.restore();
                break;
            }
            case WEIHNACHT: {
                Random r = new Random(21);
                Paint sf = new Paint(Paint.ANTI_ALIAS_FLAG);
                sf.setStyle(Paint.Style.STROKE); sf.setStrokeCap(Paint.Cap.ROUND); sf.setColor(0xEEFFFFFF);
                RectF txt = new RectF(w * 0.08f, win.bottom + 2 * u, w * 0.92f, h - 2 * u);
                for (int i = 0; i < 34; i++) { float[] pt = edgePoint(r, w, h, win, u, txt); flake(c, pt[0], pt[1], (1.2f + r.nextFloat() * 1.6f) * u, sf); }
                p.setColor(0xFFE8C34A);
                star(c, w / 2f, win.top / 2f + 0.3f * u, 2.6f * u, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.52f, w - 14 * u, 11.5f * u, 0xFFF4E3B0, Schriften.get(defaultFont()), p);
                break;
            }
            case WINTER: {
                Random r = new Random(8);
                Paint sf = new Paint(Paint.ANTI_ALIAS_FLAG);
                sf.setStyle(Paint.Style.STROKE); sf.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 46; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, null);
                    sf.setColor(r.nextInt(3) == 0 ? 0xFFFFFFFF : 0xFF6E9CC8);
                    flake(c, pt[0], pt[1], (1.1f + r.nextFloat() * 1.8f) * u, sf);
                }
                break;
            }
            case HERBST: {
                Random r = new Random(12);
                int[] cols = {0xFFD9622B, 0xFFE89B2E, 0xFFB3402A, 0xFF8A5A1C, 0xFFCF9B3A};
                for (int i = 0; i < 48; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, null);
                    p.setColor(cols[r.nextInt(cols.length)]);
                    leaf(c, pt[0], pt[1], (1.6f + r.nextFloat() * 1.8f) * u, r.nextFloat() * 360, p);
                }
                break;
            }
            case BLUMEN: {
                Random r = new Random(17);
                int[] cols = {0xFFF27C95, 0xFFFFB347, 0xFFB39DDB, 0xFFFFFFFF, 0xFF81C7E8};
                Paint leafP = new Paint(Paint.ANTI_ALIAS_FLAG);
                leafP.setColor(0xFF7BB661);
                for (int i = 0; i < 34; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, null);
                    float sz = (1.6f + r.nextFloat() * 1.7f) * u;
                    leaf(c, pt[0] + sz, pt[1] + sz * 0.6f, sz * 0.9f, r.nextFloat() * 360, leafP);
                    flower(c, pt[0], pt[1], sz, cols[r.nextInt(cols.length)], p);
                }
                break;
            }
            case NEON: {
                int[] layers = {0x22FF3DA5, 0x44FF3DA5, 0xFFFF6EC7};
                float[] widths = {2.6f, 1.4f, 0.45f};
                RectF r1 = new RectF(win); r1.inset(-3.6f * u, -3.6f * u);
                for (int i = 0; i < 3; i++) { s.setColor(layers[i]); s.setStrokeWidth(widths[i] * u); c.drawRoundRect(r1, 2 * u, 2 * u, s); }
                int[] layers2 = {0x2219E6FF, 0x4419E6FF, 0xFF7DF3FF};
                RectF r2 = new RectF(win); r2.inset(-1.6f * u, -1.6f * u);
                for (int i = 0; i < 3; i++) { s.setColor(layers2[i]); s.setStrokeWidth(widths[i] * 0.8f * u); c.drawRoundRect(r2, 1.2f * u, 1.2f * u, s); }
                break;
            }
            case KREIDE: {
                Paint ch = new Paint(Paint.ANTI_ALIAS_FLAG);
                ch.setStyle(Paint.Style.STROKE); ch.setColor(0xCCFFFFFF); ch.setStrokeWidth(0.5f * u); ch.setStrokeCap(Paint.Cap.ROUND);
                RectF r1 = new RectF(win); r1.inset(-1.5f * u, -1.5f * u);
                c.drawRect(r1, ch);
                Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
                fill.setColor(0xCCFFFFFF);
                star(c, 7 * u, win.bottom + 7 * u, 2 * u, fill);
                heart(c, w - 8 * u, win.bottom + 7 * u, 2.2f * u, 12, fill);
                caption(c, t, w / 2f, win.bottom + (h - 3 * u - win.bottom) * 0.55f, w - 30 * u, 14 * u, 0xF2FFFFFF, Schriften.get(defaultFont()), p);
                break;
            }
            case KLEBEBAND: {
                int[][] tapes = {{0xE6F2A7B8, 0x99FFFFFF}, {0xE69FD8BE, 0x99FFFFFF}, {0xE6FFD27A, 0x99FFFFFF}, {0xE6A9C1EE, 0x99FFFFFF}};
                float tw = 20 * u, th = 6 * u;
                float[][] corners = {{win.left, win.top, -40}, {win.right, win.top, 40}, {win.left, win.bottom, 40}, {win.right, win.bottom, -40}};
                for (int i = 0; i < 4; i++) {
                    c.save();
                    c.rotate(corners[i][2], corners[i][0], corners[i][1]);
                    RectF tr = new RectF(corners[i][0] - tw / 2, corners[i][1] - th / 2, corners[i][0] + tw / 2, corners[i][1] + th / 2);
                    p.setColor(tapes[i][0]); c.drawRect(tr, p);
                    p.setColor(tapes[i][1]);
                    for (float x = tr.left + 1.5f * u; x < tr.right; x += 3.4f * u) c.drawRect(x, tr.top, x + 1.3f * u, tr.bottom, p);
                    c.restore();
                }
                break;
            }
            case TICKET: {
                float sep = win.bottom + 3 * u;
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                d.setStyle(Paint.Style.STROKE); d.setColor(0xFF9AA5B5); d.setStrokeWidth(0.4f * u);
                d.setPathEffect(new DashPathEffect(new float[]{1.4f * u, 1f * u}, 0));
                c.drawLine(4 * u, sep, w - 4 * u, sep, d);
                p.setColor(0xFF2B2B2B);
                c.drawCircle(0, sep, 2.4f * u, p); c.drawCircle(w, sep, 2.4f * u, p);
                float top = sep + 2 * u, bot = h - 3 * u;
                Paint lbl = new Paint(Paint.ANTI_ALIAS_FLAG);
                lbl.setTypeface(BOLD); lbl.setColor(0xFF1E3A6B); lbl.setTextSize(3.4f * u);
                c.drawText("BORDKARTE  ·  BOARDING PASS", 6 * u, top + 3.6f * u, lbl);
                float barW = Math.min(22 * u, w * 0.26f), bx = w - 6 * u - barW;
                Random r = new Random(1);
                p.setColor(0xFF1E1E1E);
                for (float x = bx; x < bx + barW; x += 0.9f * u) { float bw = (0.25f + r.nextFloat() * 0.5f) * u; c.drawRect(x, top + 1 * u, x + bw, bot - 1 * u, p); }
                Paint sm = new Paint(Paint.ANTI_ALIAS_FLAG);
                sm.setTypeface(REG); sm.setColor(0xFF5B6B80); sm.setTextSize(2.8f * u);
                c.drawText("GATE A7   ·   SITZ 12F   ·   " + Calendar.getInstance().get(Calendar.YEAR), 6 * u, bot - 0.6f * u, sm);
                p.setTextAlign(Paint.Align.LEFT);
                Typeface tf = ovFont != null ? ovFont : Schriften.get(defaultFont());
                p.setTypeface(tf); p.setColor(ovColor != 0 ? ovColor : 0xFF1E3A6B);
                float sz = 11 * u; p.setTextSize(sz);
                float maxW = bx - 10 * u, tw = p.measureText(t);
                if (tw > maxW) p.setTextSize(sz * maxW / tw);
                Paint.FontMetrics fm = p.getFontMetrics();
                float mid = (top + 4.6f * u + bot - 3.6f * u) / 2f;
                c.drawText(t.toUpperCase(Locale.GERMANY), 6 * u, mid - (fm.ascent + fm.descent) / 2f, p);
                break;
            }
            case OSTERN: {
                Random r = new Random(30);
                int[] cols = {0xFFF7B6C8, 0xFFB6E3F7, 0xFFFFE08A, 0xFFC7B6F7, 0xFFB8E6B0};
                float yb = h - 4.5f * u;
                egg(c, 8 * u, yb, 4.2f * u, cols[0], -12, p);
                egg(c, 15 * u, yb + 0.6f * u, 3.4f * u, cols[1], 10, p);
                egg(c, w - 8 * u, yb, 4.2f * u, cols[2], 12, p);
                egg(c, w - 15 * u, yb + 0.6f * u, 3.4f * u, cols[3], -8, p);
                for (int i = 0; i < 18; i++) { float[] pt = edgePoint(r, w, win.bottom + 2 * u, win, u, null); p.setColor(0xFF9BCF7E); leaf(c, pt[0], pt[1], 1.4f * u, r.nextFloat() * 360, p); }
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.5f, w - 44 * u, 11 * u, 0xFF4E8A3A, Schriften.get(defaultFont()), p);
                break;
            }
            case BALLONS: {
                int[] cols = {0xFFE8505B, 0xFF2BA6B5, 0xFFFFD93B, 0xFF8E5CC9, 0xFF6CC56C};
                balloon(c, 7 * u, win.bottom - 2 * u, 5 * u, cols[0], h, u);
                balloon(c, 14 * u, win.bottom + 2 * u, 4.2f * u, cols[2], h, u);
                balloon(c, 4 * u, win.bottom + 8 * u, 3.8f * u, cols[1], h, u);
                balloon(c, w - 7 * u, win.bottom - 2 * u, 5 * u, cols[3], h, u);
                balloon(c, w - 14 * u, win.bottom + 2 * u, 4.2f * u, cols[4], h, u);
                balloon(c, w - 4 * u, win.bottom + 8 * u, 3.8f * u, cols[0], h, u);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.5f, w - 44 * u, 11 * u, 0xFF8E5CC9, Schriften.get(defaultFont()), p);
                break;
            }
            case SCHULE: {
                Random r = new Random(14);
                String abc = "ABC123";
                int[] cols = {0xFFE8505B, 0xFF2BA6B5, 0xFFF6A21E, 0xFF6CC56C, 0xFF8E5CC9, 0xFF2D5AA8};
                Paint lt = new Paint(Paint.ANTI_ALIAS_FLAG);
                lt.setTypeface(Schriften.get(8)); lt.setTextSize(5.5f * u); lt.setTextAlign(Paint.Align.CENTER);
                for (int i = 0; i < abc.length(); i++) {
                    float x = (i < 3 ? 6 * u + i * 5.5f * u : w - 6 * u - (5 - i) * 5.5f * u);
                    lt.setColor(cols[i]);
                    c.save(); c.rotate(r.nextFloat() * 30 - 15, x, h - 5 * u);
                    c.drawText(String.valueOf(abc.charAt(i)), x, h - 3.2f * u, lt);
                    c.restore();
                }
                pencil(c, win.right - 2 * u, win.top + 6 * u, 26 * u, u);
                caption(c, t, w / 2f, win.bottom + (h - 9 * u - win.bottom) * 0.55f, w - 14 * u, 9.5f * u, 0xFF2D5AA8, Schriften.get(defaultFont()), p);
                break;
            }
            case HOCHZEIT: {
                s.setColor(0xFFC9A646); s.setStrokeWidth(0.5f * u);
                RectF r1 = new RectF(3 * u, 3 * u, w - 3 * u, h - 3 * u);
                c.drawRect(r1, s);
                s.setStrokeWidth(0.25f * u);
                r1.inset(1.2f * u, 1.2f * u);
                c.drawRect(r1, s);
                p.setColor(0xFFC9A646);
                heart(c, w / 2f - 1.6f * u, win.bottom + 4.2f * u, 1.6f * u, -12, p);
                p.setColor(0xFFE8A0B0);
                heart(c, w / 2f + 1.6f * u, win.bottom + 4.6f * u, 1.6f * u, 12, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.6f, w - 18 * u, 11 * u, 0xFFB08D2E, Schriften.get(defaultFont()), p);
                break;
            }
            case BABY: {
                p.setColor(0xFFF7B6C8);
                star(c, 7 * u, win.bottom + 7 * u, 2.2f * u, p);
                p.setColor(0xFF81C7E8);
                star(c, w - 7 * u, win.bottom + 7 * u, 2.2f * u, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.5f, w - 26 * u, 9.5f * u, 0xFF5B7FA6, Schriften.get(defaultFont()), p);
                break;
            }
            case ARTDECO: {
                int gold = 0xFFD4AF37;
                s.setColor(gold); s.setStrokeWidth(0.45f * u);
                RectF a1 = new RectF(win); a1.inset(-2 * u, -2 * u); c.drawRect(a1, s);
                s.setStrokeWidth(0.2f * u);
                RectF a2 = new RectF(win); a2.inset(-3.3f * u, -3.3f * u); c.drawRect(a2, s);
                // Fächer in den Ecken
                float[][] cs = {{a2.left, a2.top, 0}, {a2.right, a2.top, 90}, {a2.right, a2.bottom, 180}, {a2.left, a2.bottom, 270}};
                for (float[] q : cs) {
                    c.save(); c.rotate(q[2], q[0], q[1]);
                    for (int i = 0; i <= 6; i++) {
                        double ang = Math.toRadians(-90 + i * 15) ;
                        float ex = q[0] - (float) Math.cos(ang - Math.PI / 2) * 0, ey = 0;
                        c.drawLine(q[0], q[1], q[0] - (float) Math.sin(Math.toRadians(i * 15)) * 6 * u, q[1] - (float) Math.cos(Math.toRadians(i * 15)) * 6 * u, s);
                    }
                    RectF arc = new RectF(q[0] - 6 * u, q[1] - 6 * u, q[0] + 6 * u, q[1] + 6 * u);
                    c.drawArc(arc, 180, 90, false, s);
                    arc.inset(1.6f * u, 1.6f * u);
                    c.drawArc(arc, 180, 90, false, s);
                    c.restore();
                }
                // Sonnenfächer oben mittig
                float cx = w / 2f, cy = a2.top;
                for (int i = 0; i <= 8; i++) {
                    double ang = Math.PI + Math.PI * i / 8;
                    c.drawLine(cx + (float) Math.cos(ang) * 1.5f * u, cy + (float) Math.sin(ang) * 1.5f * u, cx + (float) Math.cos(ang) * 5.5f * u, cy + (float) Math.sin(ang) * 5.5f * u, s);
                }
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
                gp.setColor(gold);
                diamond(c, cx, cy, 1.1f * u, gp);
                float ty = win.bottom + (h - win.bottom) * 0.55f;
                String sp = t.toUpperCase(Locale.GERMANY);
                spacing = 0.22f;
                caption(c, sp, w / 2f, ty, w - 40 * u, 6.5f * u, gold, Schriften.get(defaultFont()), p);
                p.setLetterSpacing(0.22f);
                float tw = p.measureText(sp);
                p.setLetterSpacing(0);
                s.setStrokeWidth(0.3f * u);
                // Zierlinien nur, solange neben dem (evtl. vergrößerten) Text Platz ist
                if (w / 2f - tw / 2 - 3 * u > 13 * u) {
                    c.drawLine(10 * u, ty, w / 2f - tw / 2 - 3 * u, ty, s);
                    c.drawLine(w / 2f + tw / 2 + 3 * u, ty, w - 10 * u, ty, s);
                    diamond(c, 10 * u, ty, 0.8f * u, gp);
                    diamond(c, w - 10 * u, ty, 0.8f * u, gp);
                }
                break;
            }
            case MARMOR: {
                s.setColor(0xFFC2A25A); s.setStrokeWidth(0.35f * u);
                RectF a1 = new RectF(win); a1.inset(-1.5f * u, -1.5f * u); c.drawRect(a1, s);
                float ty = win.bottom + (h - win.bottom) * 0.48f;
                caption(c, t, w / 2f, ty, w - 24 * u, 8.5f * u, 0xFF3A3632, Schriften.get(defaultFont()), p);
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG); gp.setColor(0xFFC2A25A);
                c.drawLine(w / 2f - 8 * u, ty + 5.5f * u, w / 2f - 1.5f * u, ty + 5.5f * u, s);
                c.drawLine(w / 2f + 1.5f * u, ty + 5.5f * u, w / 2f + 8 * u, ty + 5.5f * u, s);
                diamond(c, w / 2f, ty + 5.5f * u, 0.7f * u, gp);
                break;
            }
            case BORDEAUX: case BAROCK: {
                int gold = 0xFFE2C26F;
                s.setColor(gold); s.setStrokeWidth(0.5f * u);
                RectF a1 = new RectF(win); a1.inset(-2.4f * u, -2.4f * u); c.drawRect(a1, s);
                s.setStrokeWidth(0.22f * u);
                RectF a2 = new RectF(win); a2.inset(-1.1f * u, -1.1f * u); c.drawRect(a2, s);
                float o = kind == BAROCK ? 7 * u : 3.2f * u, L = kind == BAROCK ? 15 * u : 13 * u;
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG); gp.setColor(gold);
                s.setStrokeWidth(0.4f * u);
                ornament(c, o, o, 1, 1, L, s, gp);
                ornament(c, w - o, o, -1, 1, L, s, gp);
                ornament(c, o, h - o, 1, -1, L, s, gp);
                ornament(c, w - o, h - o, -1, -1, L, s, gp);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.5f, w - 40 * u, 9.5f * u, gold, Schriften.get(defaultFont()), p);
                break;
            }
            case SMARAGD: {
                int gold = 0xFFD9B95E;
                s.setColor(gold); s.setStrokeWidth(0.4f * u);
                RectF o1 = new RectF(3 * u, 3 * u, w - 3 * u, h - 3 * u); c.drawRect(o1, s);
                s.setStrokeWidth(0.22f * u);
                RectF a2 = new RectF(win); a2.inset(-1.6f * u, -1.6f * u); c.drawRect(a2, s);
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG); gp.setColor(gold);
                diamond(c, w / 2f, o1.top, 1.4f * u, gp); diamond(c, w / 2f, o1.bottom, 1.4f * u, gp);
                diamond(c, o1.left, h / 2f, 1.4f * u, gp); diamond(c, o1.right, h / 2f, 1.4f * u, gp);
                for (float[] q : new float[][]{{o1.left, o1.top}, {o1.right, o1.top}, {o1.left, o1.bottom}, {o1.right, o1.bottom}}) c.drawCircle(q[0], q[1], 0.9f * u, gp);
                float ty = win.bottom + (h - win.bottom) * 0.45f;
                caption(c, t, w / 2f, ty, w - 26 * u, 8.5f * u, 0xFFF1E3B6, Schriften.get(defaultFont()), p);
                c.drawLine(w / 2f - 10 * u, ty + 5.6f * u, w / 2f - 2 * u, ty + 5.6f * u, s);
                c.drawLine(w / 2f + 2 * u, ty + 5.6f * u, w / 2f + 10 * u, ty + 5.6f * u, s);
                diamond(c, w / 2f, ty + 5.6f * u, 0.8f * u, gp);
                break;
            }
            case NACHTBLAU: {
                int gold = 0xFFD4AF37;
                s.setColor(gold); s.setStrokeWidth(0.6f * u); s.setStrokeCap(Paint.Cap.SQUARE);
                RectF a = new RectF(win); a.inset(-2.2f * u, -2.2f * u);
                float L = 9 * u;
                c.drawLine(a.left, a.top, a.left + L, a.top, s); c.drawLine(a.left, a.top, a.left, a.top + L, s);
                c.drawLine(a.right, a.top, a.right - L, a.top, s); c.drawLine(a.right, a.top, a.right, a.top + L, s);
                c.drawLine(a.left, a.bottom, a.left + L, a.bottom, s); c.drawLine(a.left, a.bottom, a.left, a.bottom - L, s);
                c.drawLine(a.right, a.bottom, a.right - L, a.bottom, s); c.drawLine(a.right, a.bottom, a.right, a.bottom - L, s);
                s.setStrokeCap(Paint.Cap.BUTT); s.setStrokeWidth(0.18f * u); s.setColor(0x88D4AF37);
                c.drawRect(a, s);
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG); gp.setColor(gold);
                star8(c, w / 2f, a.top, 2.4f * u, gp);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.4f, w - 26 * u, 9 * u, 0xFFF1E6C8, Schriften.get(defaultFont()), p);
                Paint sm = new Paint(Paint.ANTI_ALIAS_FLAG);
                sm.setTypeface(REG); sm.setColor(0xAAD4AF37); sm.setTextSize(2.8f * u); sm.setTextAlign(Paint.Align.CENTER); sm.setLetterSpacing(0.3f);
                c.drawText(spaced(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMANY)).toUpperCase(Locale.GERMANY)), w / 2f, win.bottom + (h - win.bottom) * 0.8f, sm);
                break;
            }
            case CHAMPAGNER: {
                int rg = 0xFFB8866B;
                s.setColor(rg); s.setStrokeWidth(0.4f * u);
                RectF a1 = new RectF(4 * u, 4 * u, w - 4 * u, h - 4 * u); c.drawRect(a1, s);
                s.setStrokeWidth(0.2f * u);
                a1.inset(1.2f * u, 1.2f * u); c.drawRect(a1, s);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.42f, w - 26 * u, 11 * u, 0xFF8A5A44, Schriften.get(defaultFont()), p);
                Paint sm = new Paint(Paint.ANTI_ALIAS_FLAG);
                sm.setTypeface(REG); sm.setColor(0xFFA07A62); sm.setTextSize(3 * u); sm.setTextAlign(Paint.Align.CENTER); sm.setLetterSpacing(0.25f);
                String d = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d · MMMM · yyyy", Locale.GERMANY)).toUpperCase(Locale.GERMANY);
                c.drawText(spaced(d), w / 2f, win.bottom + (h - win.bottom) * 0.74f, sm);
                break;
            }
            case PASSEPARTOUT: {
                // Schrägschnitt (Facette) des Passepartouts
                float b = 1.1f * u;
                RectF o = new RectF(win.left - b, win.top - b, win.right + b, win.bottom + b);
                Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
                Path top = new Path(); top.moveTo(o.left, o.top); top.lineTo(o.right, o.top); top.lineTo(win.right, win.top); top.lineTo(win.left, win.top); top.close();
                Path left = new Path(); left.moveTo(o.left, o.top); left.lineTo(win.left, win.top); left.lineTo(win.left, win.bottom); left.lineTo(o.left, o.bottom); left.close();
                Path bot = new Path(); bot.moveTo(o.left, o.bottom); bot.lineTo(win.left, win.bottom); bot.lineTo(win.right, win.bottom); bot.lineTo(o.right, o.bottom); bot.close();
                Path right = new Path(); right.moveTo(o.right, o.top); right.lineTo(o.right, o.bottom); right.lineTo(win.right, win.bottom); right.lineTo(win.right, win.top); right.close();
                f.setColor(0xFFE4E1D8); c.drawPath(top, f); c.drawPath(left, f);
                f.setColor(0xFFF2F0EA); c.drawPath(bot, f); c.drawPath(right, f);
                Paint sig = new Paint(Paint.ANTI_ALIAS_FLAG);
                sig.setTypeface(ovFont != null ? ovFont : Schriften.get(defaultFont())); sig.setColor(ovColor != 0 ? ovColor : 0xFF5A5650);
                sig.setTextSize(6 * u); sig.setTextAlign(Paint.Align.RIGHT);
                fit(sig, t, w * 0.5f);
                c.drawText(t, win.right, win.bottom + 10 * u, sig);
                Paint ed = new Paint(Paint.ANTI_ALIAS_FLAG);
                ed.setTypeface(REG); ed.setColor(0xFF9A968C); ed.setTextSize(2.8f * u);
                c.drawText("Nr. 1 / 1", win.left, win.bottom + 9.4f * u, ed);
                break;
            }
            case ROSEGOLD: {
                int rg = 0xFFB76E79;
                s.setColor(rg); s.setStrokeWidth(0.35f * u);
                RectF a1 = new RectF(win); a1.inset(-2 * u, -2 * u); c.drawRect(a1, s);
                float k = 12 * u;
                Path pth = new Path();
                for (float[] q : new float[][]{{0, 0, 1, 1}, {w, 0, -1, 1}, {0, h, 1, -1}, {w, h, -1, -1}}) {
                    float x = q[0], y = q[1], dx = q[2], dy = q[3];
                    c.drawLine(x + dx * k, y, x, y + dy * k, s);
                    c.drawLine(x + dx * k * 1.35f, y, x, y + dy * k * 1.35f, s);
                    c.drawLine(x + dx * k * 0.5f, y + dy * k * 0.5f, x + dx * 4.4f * u, y + dy * 4.4f * u, s);
                }
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG); gp.setColor(rg);
                diamond(c, w / 2f, a1.top, 1 * u, gp);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.48f, w - 34 * u, 11 * u, 0xFF9C4F5B, Schriften.get(defaultFont()), p);
                break;
            }
            case LORBEER: {
                int gold = 0xFFC2A25A;
                s.setColor(gold); s.setStrokeWidth(0.3f * u);
                RectF a1 = new RectF(win); a1.inset(-1.5f * u, -1.5f * u); c.drawRect(a1, s);
                float cx = w / 2f, by = h - 4 * u;
                laurel(c, cx, by, -1, Math.min(w * 0.36f, 40 * u), gold, u);
                laurel(c, cx, by, 1, Math.min(w * 0.36f, 40 * u), gold, u);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.42f, w - 44 * u, 8.5f * u, 0xFF4A3B1E, Schriften.get(defaultFont()), p);
                break;
            }
            case SCHWARZGOLD: {
                int gold = 0xFFD4AF37;
                s.setColor(gold); s.setStrokeWidth(0.22f * u);
                RectF a1 = new RectF(win); a1.inset(-2 * u, -2 * u); c.drawRect(a1, s);
                float ty = win.bottom + (h - win.bottom) * 0.52f;
                String sp = t.toUpperCase(Locale.GERMANY);
                spacing = 0.45f;
                caption(c, sp, w / 2f, ty, w - 40 * u, 4.2f * u, gold, Schriften.get(defaultFont()), p);
                p.setLetterSpacing(0.45f);
                float tw = p.measureText(sp);
                p.setLetterSpacing(0);
                if (w / 2f - tw / 2 - 9 * u > 1.5f * u) {
                    c.drawLine(w / 2f - tw / 2 - 9 * u, ty, w / 2f - tw / 2 - 3 * u, ty, s);
                    c.drawLine(w / 2f + tw / 2 + 3 * u, ty, w / 2f + tw / 2 + 9 * u, ty, s);
                }
                break;
            }
            case AQUARELL: {
                Random r = new Random(62);
                Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
                gp.setColor(0xCCC9A646);
                for (int i = 0; i < 22; i++) { float[] pt = edgePoint(r, w, h, win, u, null); c.drawCircle(pt[0], pt[1], (0.25f + r.nextFloat() * 0.35f) * u, gp); }
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.5f, w - 30 * u, 11 * u, 0xFF6A5A7A, Schriften.get(defaultFont()), p);
                break;
            }
            case SOMMER: {
                // Sonne oben rechts
                float sx = w - 6 * u, sy = 6 * u, sr = 7 * u;
                p.setColor(0xFFFFB020);
                c.drawCircle(sx, sy, sr, p);
                s.setColor(0xFFFFB020); s.setStrokeWidth(1.1f * u); s.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    c.drawLine(sx + (float) Math.cos(a) * sr * 1.3f, sy + (float) Math.sin(a) * sr * 1.3f, sx + (float) Math.cos(a) * sr * 1.75f, sy + (float) Math.sin(a) * sr * 1.75f, s);
                }
                float base = h - 3 * u;
                iceCream(c, 10 * u, base, 7 * u, u);
                melon(c, w - 12 * u, base - 0.5f * u, 9 * u, u);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.52f, w - 44 * u, 11 * u, 0xFFE8662B, Schriften.get(defaultFont()), p);
                break;
            }
            case HALLOWEEN: {
                pumpkin(c, 10 * u, h - 6.5f * u, 6 * u, u);
                pumpkin(c, w - 10 * u, h - 6 * u, 5.2f * u, u);
                p.setColor(0xFFF3E6B8);
                c.drawCircle(w * 0.4f, 3.6f * u, 2.6f * u, p);
                p.setColor(0xFF8E7BA8);
                bat(c, 12 * u, 3.6f * u, 5 * u, p);
                bat(c, w * 0.62f, 3.2f * u, 4 * u, p);
                bat(c, w - 10 * u, 4 * u, 4.6f * u, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.52f, w - 42 * u, 10.5f * u, 0xFFFF8A1E, Schriften.get(defaultFont()), p);
                break;
            }
            case SILVESTER: {
                Random r = new Random(40);
                int[] cols = {0xFFFFD166, 0xFFEF476F, 0xFF06D6A0, 0xFF4CC9F0, 0xFFF8F9FA, 0xFFB5179E};
                RectF txt = new RectF(w * 0.08f, win.bottom + 2 * u, w * 0.92f, h - 2 * u);
                for (int i = 0; i < 9; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, txt);
                    firework(c, pt[0], pt[1], (3 + r.nextFloat() * 3.5f) * u, cols[r.nextInt(cols.length)], u);
                }
                p.setColor(0xFFE8C34A);
                for (int i = 0; i < 16; i++) { float[] pt = edgePoint(r, w, h, win, u, txt); star(c, pt[0], pt[1], (0.6f + r.nextFloat()) * u, p); }
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.52f, w - 14 * u, 10.5f * u, 0xFFF4D27A, Schriften.get(defaultFont()), p);
                break;
            }
            case ABSCHLUSS: {
                hat(c, win.left + 3 * u, win.top + 1 * u, 9 * u, u);
                p.setColor(0xFFC9A646);
                star(c, w - 9 * u, win.bottom + 8 * u, 2.2f * u, p);
                star(c, 9 * u, win.bottom + 8 * u, 2.2f * u, p);
                s.setColor(0xFF2D3A6B); s.setStrokeWidth(0.4f * u);
                c.drawLine(w * 0.3f, h - 5 * u, w * 0.7f, h - 5 * u, s);
                caption(c, t, w / 2f, win.bottom + (h - 5 * u - win.bottom) * 0.5f, w - 30 * u, 11 * u, 0xFF2D3A6B, Schriften.get(defaultFont()), p);
                break;
            }
            case CAMPING: {
                Random r = new Random(42);
                p.setColor(0xCCFFFFFF);
                for (int i = 0; i < 40; i++) { float[] pt = edgePoint(r, w, win.bottom, win, u, null); c.drawCircle(pt[0], pt[1], (0.15f + r.nextFloat() * 0.35f) * u, p); }
                p.setColor(0xFFF1E3A6);
                Path moon = new Path();
                moon.addCircle(w - 7 * u, 4.6f * u, 2.8f * u, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(w - 5.6f * u, 3.8f * u, 2.4f * u, Path.Direction.CW);
                moon.op(cut, Path.Op.DIFFERENCE);
                c.drawPath(moon, p);
                float base = h;
                tree(c, 4 * u, base, 7 * u, 16 * u, 0xFF1F4D3A);
                tree(c, 10 * u, base, 5 * u, 11 * u, 0xFF2A6049);
                tree(c, w - 4 * u, base, 7 * u, 17 * u, 0xFF1F4D3A);
                tree(c, w - 10.5f * u, base, 5 * u, 12 * u, 0xFF2A6049);
                // Zelt
                Path tent = new Path();
                float tx = w - 25 * u;
                tent.moveTo(tx - 9 * u, base - 0.5f * u); tent.lineTo(tx, base - 13 * u); tent.lineTo(tx + 9 * u, base - 0.5f * u); tent.close();
                p.setColor(0xFFE8862B); c.drawPath(tent, p);
                Path door = new Path();
                door.moveTo(tx - 2.8f * u, base - 0.5f * u); door.lineTo(tx, base - 7.5f * u); door.lineTo(tx + 2.8f * u, base - 0.5f * u); door.close();
                p.setColor(0xFF7A3E12); c.drawPath(door, p);
                // Lagerfeuer
                float fx = 21 * u;
                Paint lg = new Paint(Paint.ANTI_ALIAS_FLAG);
                lg.setColor(0xFF6B4423);
                c.save(); c.rotate(18, fx, base - 1 * u); c.drawRect(fx - 4 * u, base - 1.8f * u, fx + 4 * u, base - 0.6f * u, lg); c.restore();
                c.save(); c.rotate(-18, fx, base - 1 * u); c.drawRect(fx - 4 * u, base - 1.8f * u, fx + 4 * u, base - 0.6f * u, lg); c.restore();
                p.setColor(0xFFFF9F1C);
                Path fl = new Path();
                fl.moveTo(fx - 2.6f * u, base - 1.5f * u); fl.quadTo(fx - 3 * u, base - 5.5f * u, fx, base - 8.5f * u); fl.quadTo(fx + 3 * u, base - 5.5f * u, fx + 2.6f * u, base - 1.5f * u); fl.close();
                c.drawPath(fl, p);
                p.setColor(0xFFFFE066);
                Path f2 = new Path();
                f2.moveTo(fx - 1.2f * u, base - 1.6f * u); f2.quadTo(fx - 1.4f * u, base - 3.8f * u, fx, base - 5.4f * u); f2.quadTo(fx + 1.4f * u, base - 3.8f * u, fx + 1.2f * u, base - 1.6f * u); f2.close();
                c.drawPath(f2, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.36f, w - 30 * u, 9.5f * u, 0xFFF4E3B0, Schriften.get(defaultFont()), p);
                break;
            }
            case UNTERWASSER: {
                Random r = new Random(43);
                Paint bb = new Paint(Paint.ANTI_ALIAS_FLAG);
                bb.setStyle(Paint.Style.STROKE); bb.setColor(0xAAFFFFFF);
                for (int i = 0; i < 40; i++) {
                    float[] pt = edgePoint(r, w, h, win, u, null);
                    float br = (0.5f + r.nextFloat() * 1.4f) * u;
                    bb.setStrokeWidth(br * 0.22f);
                    c.drawCircle(pt[0], pt[1], br, bb);
                }
                int[] fc = {0xFFFF8C42, 0xFFFFD23F, 0xFFEE4266, 0xFF3BCEAC};
                for (int i = 0; i < 7; i++) {
                    float[] pt = edgePoint(r, w, h * 0.85f, win, u, null);
                    fish(c, pt[0], pt[1], (3 + r.nextFloat() * 2f) * u, fc[r.nextInt(fc.length)], r.nextBoolean(), p);
                }
                seaweed(c, 3 * u, h, 14 * u, u);
                seaweed(c, 6.5f * u, h, 10 * u, u);
                seaweed(c, w - 4 * u, h, 15 * u, u);
                break;
            }
            case PALMEN: {
                palmLeaves(c, 0, 0, 22 * u, 1, u);
                palmLeaves(c, w, 0, 22 * u, -1, u);
                flower(c, 12 * u, h - 7 * u, 3.2f * u, 0xFFE2577A, p);
                flower(c, w - 12 * u, h - 7 * u, 3.2f * u, 0xFFFF8C42, p);
                flower(c, w - 18 * u, h - 4 * u, 2.2f * u, 0xFFE2577A, p);
                caption(c, t, w / 2f, win.bottom + (h - win.bottom) * 0.5f, w - 46 * u, 12 * u, 0xFFE2577A, Schriften.get(defaultFont()), p);
                break;
            }
            case ZEITUNG: {
                Paint mh = new Paint(Paint.ANTI_ALIAS_FLAG);
                mh.setTypeface(Schriften.get(7)); mh.setColor(0xFF1E1E1E); mh.setTextSize(9 * u); mh.setTextAlign(Paint.Align.CENTER);
                fit(mh, "Der Tageskurier", w - 14 * u);
                c.drawText("Der Tageskurier", w / 2f, 11 * u, mh);
                Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
                ln.setColor(0xFF1E1E1E); ln.setStrokeWidth(0.5f * u);
                c.drawLine(6 * u, 13.6f * u, w - 6 * u, 13.6f * u, ln);
                ln.setStrokeWidth(0.2f * u);
                c.drawLine(6 * u, 14.6f * u, w - 6 * u, 14.6f * u, ln);
                Paint sm = new Paint(Paint.ANTI_ALIAS_FLAG);
                sm.setTypeface(REG); sm.setColor(0xFF444444); sm.setTextSize(2.6f * u);
                String dat = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMANY));
                c.drawText("Ausgabe Nr. 1  ·  " + dat, 6 * u, 17.6f * u, sm);
                sm.setTextAlign(Paint.Align.RIGHT);
                c.drawText("1,50 €", w - 6 * u, 17.6f * u, sm);
                sm.setTextAlign(Paint.Align.LEFT);
                caption(c, t.toUpperCase(Locale.GERMANY), w / 2f, 24 * u, w - 12 * u, 8 * u, 0xFF111111, Schriften.get(defaultFont()), p);
                // Textspalten
                p.setColor(0x33000000);
                float colW = (w - 12 * u - 4 * u) / 3f;
                Random r = new Random(5);
                for (int col = 0; col < 3; col++) {
                    float x0 = 6 * u + col * (colW + 2 * u);
                    for (float y = win.bottom + 3 * u; y < h - 3 * u; y += 1.8f * u) {
                        float lw = colW * (0.7f + r.nextFloat() * 0.3f);
                        c.drawRect(x0, y, x0 + lw, y + 0.7f * u, p);
                    }
                }
                break;
            }
            case GESUCHT: {
                Paint hd = new Paint(Paint.ANTI_ALIAS_FLAG);
                hd.setTypeface(Schriften.get(4)); hd.setColor(0xFF4A2C0E); hd.setTextSize(17 * u); hd.setTextAlign(Paint.Align.CENTER);
                fit(hd, "GESUCHT", w - 16 * u);
                Paint.FontMetrics fm = hd.getFontMetrics();
                c.drawText("GESUCHT", w / 2f, 13 * u - (fm.ascent + fm.descent) / 2f, hd);
                Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
                sub.setTypeface(Schriften.get(7)); sub.setColor(0xFF6B4A22); sub.setTextSize(3.6f * u); sub.setTextAlign(Paint.Align.CENTER);
                c.drawText("— lebendig & gut gelaunt —", w / 2f, 22 * u, sub);
                s.setColor(0xFF4A2C0E); s.setStrokeWidth(0.6f * u);
                c.drawRect(win, s);
                caption(c, t.toUpperCase(Locale.GERMANY), w / 2f, win.bottom + 8 * u, w - 20 * u, 8 * u, 0xFF4A2C0E, Schriften.get(defaultFont()), p);
                sub.setTextSize(4.2f * u);
                c.drawText("Belohnung: 1 Kugel Eis", w / 2f, win.bottom + 16.5f * u, sub);
                p.setColor(0xFF9A9A9A);
                c.drawCircle(w / 2f, 2.6f * u, 1.1f * u, p);
                break;
            }
            case PIXEL: {
                Random r = new Random(47);
                int[] pal = {0xFFFF6B9D, 0xFFFFD93B, 0xFF4ECDC4, 0xFF7C5CFF, 0xFFFF8C42, 0xFF6CC56C};
                float px = 2.6f * u;
                for (float y = 0; y < h; y += px) for (float x = 0; x < w; x += px) {
                    boolean border = x < win.left - px * 0.3f || x > win.right - px * 0.7f || y < win.top - px * 0.3f || y > win.bottom - px * 0.7f;
                    if (!border) continue;
                    if (r.nextInt(3) == 0) continue;
                    p.setColor(pal[r.nextInt(pal.length)]);
                    c.drawRect(x + 0.2f * u, y + 0.2f * u, x + px - 0.2f * u, y + px - 0.2f * u, p);
                }
                s.setColor(Color.WHITE); s.setStrokeWidth(0.8f * u);
                c.drawRect(win, s);
                break;
            }
            case HOLZ: {
                Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
                ln.setStyle(Paint.Style.STROKE); ln.setStrokeWidth(0.35f * u); ln.setColor(0x665A3410);
                c.drawLine(0, 0, win.left, win.top, ln); c.drawLine(w, 0, win.right, win.top, ln);
                c.drawLine(0, h, win.left, win.bottom, ln); c.drawLine(w, h, win.right, win.bottom, ln);
                ln.setColor(0x55FFE0B0); ln.setStrokeWidth(0.5f * u);
                c.drawRect(0.4f * u, 0.4f * u, w - 0.4f * u, h - 0.4f * u, ln);
                ln.setColor(0xFF4A2C0E); ln.setStrokeWidth(0.8f * u);
                c.drawRect(win, ln);
                break;
            }
            case MUSEUM: {
                float pw = Math.min(w * 0.62f, 52 * u), ph = 7.5f * u, px = (w - pw) / 2f, py = win.bottom + (h - 9 * u - win.bottom - ph) / 2f + 1 * u;
                Paint pl = new Paint();
                pl.setShader(new android.graphics.LinearGradient(0, py, 0, py + ph, 0xFFE9D27E, 0xFFB08D2E, android.graphics.Shader.TileMode.CLAMP));
                c.drawRoundRect(new RectF(px, py, px + pw, py + ph), 0.8f * u, 0.8f * u, pl);
                p.setColor(0xFF7A5A1E);
                c.drawCircle(px + 1.6f * u, py + ph / 2, 0.5f * u, p);
                c.drawCircle(px + pw - 1.6f * u, py + ph / 2, 0.5f * u, p);
                caption(c, t, w / 2f, py + ph / 2f, pw - 6 * u, 3.8f * u, 0xFF3D2A08, Schriften.get(defaultFont()), p);
                break;
            }
            case W_WERK: {
                Wetter.Info we = wetter;
                // dunkler Verlauf unten für Lesbarkeit
                Paint g = new Paint();
                float gy = h * 0.55f;
                g.setShader(new android.graphics.LinearGradient(0, gy, 0, h, 0x000A0806, 0xE60A0806, android.graphics.Shader.TileMode.CLAMP));
                c.drawRect(0, gy, w, h, g);
                float L = 6 * u, B = h - 6 * u;
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setTypeface(BOLD); tp.setColor(Color.WHITE); tp.setTextSize(17 * u);
                String uhr = Wetter.fmt(we, Wetter.UHR, "--:--");
                Paint.FontMetrics fm = tp.getFontMetrics();
                float ySmall = B, yOrt = B - 5.6f * u, yUhr = yOrt - 6 * u;
                c.drawText(uhr, L, yUhr, tp);
                float leftW = (w - 2 * L) * 0.57f, rightW = (w - 2 * L) * 0.38f;
                Paint sm = new Paint(Paint.ANTI_ALIAS_FLAG);
                sm.setTypeface(REG); sm.setColor(0xCCFFFFFF); sm.setTextSize(3.8f * u);
                String datum = Wetter.fmt(we, Wetter.WTAG, "Datum der Aufnahme");
                if (sm.measureText(datum) > leftW) datum = Wetter.fmt(we, Wetter.DATUM, "Datum");
                fit(sm, datum, leftW);
                c.drawText(datum, L, ySmall, sm);
                Paint og = new Paint(Paint.ANTI_ALIAS_FLAG);
                og.setTypeface(ovFont != null ? ovFont : REG); og.setColor(ovColor != 0 ? ovColor : Ui.GOLD); og.setTextSize(4.6f * u);
                fit(og, t, leftW);
                c.drawText(t, L, yOrt, og);
                // Temperatur + Symbol rechts
                Paint tt = new Paint(Paint.ANTI_ALIAS_FLAG);
                tt.setTypeface(BOLD); tt.setColor(Color.WHITE); tt.setTextSize(13 * u); tt.setTextAlign(Paint.Align.RIGHT);
                String temp = Wetter.tempText(we);
                c.drawText(temp, w - L, yUhr, tt);
                float tw = tt.measureText(temp);
                Wetter.icon(c, w - L - tw - 7 * u, yUhr - 4.6f * u, 5.6f * u, we == null ? -1 : we.code, we == null || we.tag(), 0xFFF6C34A, 0xFFEDEDED);
                Paint ct = new Paint(Paint.ANTI_ALIAS_FLAG);
                ct.setTypeface(REG); ct.setColor(0xCCFFFFFF); ct.setTextSize(3.8f * u); ct.setTextAlign(Paint.Align.RIGHT);
                String cond = Wetter.text(we == null ? -1 : we.code);
                fit(ct, cond, rightW);
                c.drawText(cond, w - L, yOrt, ct);
                if (we != null && !Double.isNaN(we.wind)) {
                    String wl = "Wind " + Math.round(we.wind) + " km/h" + (we.feuchte >= 0 ? " · " + we.feuchte + " %" : "");
                    ct.setTextSize(3.8f * u);
                    fit(ct, wl, rightW);
                    c.drawText(wl, w - L, ySmall, ct);
                }
                Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
                ln.setColor(0x99D4AF37); ln.setStrokeWidth(0.3f * u); ln.setStyle(Paint.Style.STROKE);
                c.drawLine(L, yUhr + 2.2f * u, w - L, yUhr + 2.2f * u, ln);
                break;
            }
            case W_POLA: {
                Wetter.Info we = wetter;
                float top = win.bottom, mid = top + (h - top) * 0.42f;
                float rightW = 30 * u;
                caption(c, t, 6 * u + (w - 12 * u - rightW) / 2f, mid, w - 14 * u - rightW, 10 * u, 0xFF2B2B2B, HAND, p);
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                d.setTypeface(HAND); d.setColor(0xFF6B6B6B); d.setTextSize(5.6f * u); d.setTextAlign(Paint.Align.CENTER);
                c.drawText(Wetter.fmt(we, Wetter.DATUM, "Datum") + "  ·  " + Wetter.fmt(we, Wetter.UHR, "--:--"), 6 * u + (w - 12 * u - rightW) / 2f, mid + 9 * u, d);
                float ix = w - 6 * u - rightW + 8 * u, iy = mid + 1 * u;
                Wetter.icon(c, ix, iy, 6 * u, we == null ? -1 : we.code, we == null || we.tag(), 0xFFF6A21E, 0xFF9DB3C8);
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setTypeface(HAND); tp.setColor(0xFF2B2B2B); tp.setTextSize(12 * u);
                c.drawText(Wetter.tempText(we), ix + 7.5f * u, iy + 4 * u, tp);
                break;
            }
            case W_STEMPEL: {
                Wetter.Info we = wetter;
                float r = 15 * u, cx = win.right - r - 3 * u, cy = win.bottom - r - 3 * u;
                p.setColor(0xCC0A0806);
                c.drawCircle(cx, cy, r, p);
                s.setColor(Ui.GOLD); s.setStrokeWidth(0.5f * u);
                c.drawCircle(cx, cy, r - 1.2f * u, s);
                Wetter.icon(c, cx, cy - r * 0.42f, r * 0.34f, we == null ? -1 : we.code, we == null || we.tag(), 0xFFF6C34A, 0xFFEDEDED);
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setTypeface(BOLD); tp.setColor(Color.WHITE); tp.setTextSize(8.5f * u); tp.setTextAlign(Paint.Align.CENTER);
                c.drawText(Wetter.tempText(we), cx, cy + 3.6f * u, tp);
                caption(c, t, cx, cy + r * 0.48f, r * 1.45f, 3.6f * u, Ui.GOLD, REG, p);
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                d.setTypeface(REG); d.setColor(0xCCFFFFFF); d.setTextSize(2.8f * u); d.setTextAlign(Paint.Align.CENTER);
                c.drawText(Wetter.fmt(we, Wetter.DATUM_KURZ, ""), cx, cy + r * 0.72f, d);
                break;
            }
            case W_TAGEBUCH: {
                Wetter.Info we = wetter;
                float top = win.bottom, L = 8 * u;
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setTypeface(ovFont != null ? ovFont : Schriften.get(7)); tp.setColor(ovColor != 0 ? ovColor : 0xFF3D2E1E);
                float sz = 8.5f * u; tp.setTextSize(sz);
                float maxW = w * 0.55f, tw = tp.measureText(t);
                if (tw > maxW) tp.setTextSize(sz * maxW / tw);
                c.drawText(t, L, top + 10 * u, tp);
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                d.setTypeface(REG); d.setColor(0xFF7A6A55); d.setTextSize(3.6f * u);
                c.drawText(Wetter.fmt(we, Wetter.WTAG, "Datum der Aufnahme") + "  ·  " + Wetter.fmt(we, Wetter.UHR, "--:--") + " Uhr", L, top + 16 * u, d);
                Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
                ln.setColor(0x553D2E1E); ln.setStrokeWidth(0.25f * u);
                c.drawLine(L, top + 19 * u, w - L, top + 19 * u, ln);
                // Werte rechts oben
                float ix = w - L - 7 * u;
                Wetter.icon(c, ix, top + 6.6f * u, 5.2f * u, we == null ? -1 : we.code, we == null || we.tag(), 0xFFE0952B, 0xFF9DA9B5);
                Paint v = new Paint(Paint.ANTI_ALIAS_FLAG);
                v.setTypeface(BOLD); v.setColor(0xFF3D2E1E); v.setTextSize(7 * u); v.setTextAlign(Paint.Align.RIGHT);
                c.drawText(Wetter.tempText(we), ix - 7 * u, top + 9.2f * u, v);
                Paint v2 = new Paint(Paint.ANTI_ALIAS_FLAG);
                v2.setTypeface(REG); v2.setColor(0xFF7A6A55); v2.setTextSize(3.3f * u);
                String info = Wetter.text(we == null ? -1 : we.code);
                if (we != null && !Double.isNaN(we.wind)) info += "   ·   Wind " + Math.round(we.wind) + " km/h";
                if (we != null && we.feuchte >= 0) info += "   ·   Luftfeuchte " + we.feuchte + " %";
                c.drawText(info, L, top + 23.6f * u, v2);
                break;
            }
            case W_MINI: {
                Wetter.Info we = wetter;
                String line = Wetter.tempText(we) + "   ·   " + t + "   ·   " + Wetter.fmt(we, Wetter.DATUM_KURZ, "Datum");
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setTypeface(ovFont != null ? ovFont : REG); tp.setColor(ovColor != 0 ? ovColor : 0xFF3A3A3A);
                float sz = 4.6f * u; tp.setTextSize(sz);
                float tw = tp.measureText(line), maxW = w - 22 * u;
                if (tw > maxW) { tp.setTextSize(sz * maxW / tw); tw = maxW; }
                float ir = 3 * u, total = ir * 2.4f + tw, x0 = (w - total) / 2f, y = win.bottom + (h - win.bottom) / 2f;
                Wetter.icon(c, x0 + ir, y - 0.3f * u, ir, we == null ? -1 : we.code, we == null || we.tag(), 0xFFF6A21E, 0xFF9DB3C8);
                Paint.FontMetrics fm = tp.getFontMetrics();
                c.drawText(line, x0 + ir * 2.4f, y - (fm.ascent + fm.descent) / 2f, tp);
                break;
            }
            default: break;
        }
    }

    /** Buchstabenabstand (em) für den nächsten caption()-Aufruf. */
    static float spacing;

    static String spaced(String t) { return t; }

    static void diamond(Canvas c, float x, float y, float r, Paint p) {
        Path d = new Path();
        d.moveTo(x, y - r); d.lineTo(x + r, y); d.lineTo(x, y + r); d.lineTo(x - r, y); d.close();
        c.drawPath(d, p);
    }

    static void star8(Canvas c, float x, float y, float r, Paint p) {
        Path s = new Path();
        for (int i = 0; i < 16; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 8;
            float rr = i % 2 == 0 ? r : r * 0.38f;
            float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr;
            if (i == 0) s.moveTo(px, py); else s.lineTo(px, py);
        }
        s.close();
        c.drawPath(s, p);
    }

    /** Eck-Ornament mit Ranken; (x, y) = Ecke, dx/dy = Richtung nach innen (±1). */
    static void ornament(Canvas c, float x, float y, float dx, float dy, float L, Paint s, Paint fill) {
        c.save();
        c.translate(x, y);
        c.scale(dx, dy);
        for (int k = 0; k < 2; k++) {
            Path a = new Path();
            a.moveTo(L * 0.1f, L * 0.02f);
            a.cubicTo(L * 0.4f, -L * 0.02f, L * 0.55f, L * 0.1f, L * 0.75f, L * 0.06f);
            a.quadTo(L * 0.95f, L * 0.02f, L * 0.93f, L * 0.15f);
            a.quadTo(L * 0.9f, L * 0.25f, L * 0.8f, L * 0.22f);
            a.quadTo(L * 0.72f, L * 0.18f, L * 0.78f, L * 0.12f);
            Path b = new Path();
            b.moveTo(L * 0.3f, L * 0.03f);
            b.quadTo(L * 0.4f, L * 0.18f, L * 0.3f, L * 0.27f);
            b.quadTo(L * 0.22f, L * 0.32f, L * 0.2f, L * 0.24f);
            c.drawPath(a, s);
            c.drawPath(b, s);
            // zweiter Ast: an der Diagonale gespiegelt
            c.save();
            c.rotate(90);
            c.scale(1, -1);
            c.drawPath(a, s);
            c.drawPath(b, s);
            c.restore();
            break;
        }
        diamond(c, L * 0.07f, L * 0.07f, L * 0.06f, fill);
        c.drawCircle(L * 0.2f, L * 0.2f, L * 0.025f, fill);
        c.restore();
    }

    static void laurel(Canvas c, float cx, float by, int dir, float len, int col, float u) {
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE); st.setColor(col); st.setStrokeWidth(0.35f * u);
        Path stem = new Path();
        stem.moveTo(cx + dir * 2 * u, by);
        float ex = cx + dir * len, ey = by - len * 0.32f;
        stem.quadTo(cx + dir * len * 0.6f, by + 0.5f * u, ex, ey);
        c.drawPath(stem, st);
        Paint lf = new Paint(Paint.ANTI_ALIAS_FLAG);
        lf.setColor(col);
        int n = 9;
        for (int i = 1; i <= n; i++) {
            float t = i / (float) (n + 1);
            float x0 = cx + dir * 2 * u, y0 = by, x1 = cx + dir * len * 0.6f, y1 = by + 0.5f * u;
            float x = (1 - t) * (1 - t) * x0 + 2 * (1 - t) * t * x1 + t * t * ex;
            float y = (1 - t) * (1 - t) * y0 + 2 * (1 - t) * t * y1 + t * t * ey;
            float tx = 2 * (1 - t) * (x1 - x0) + 2 * t * (ex - x1), ty = 2 * (1 - t) * (y1 - y0) + 2 * t * (ey - y1);
            float ang = (float) Math.toDegrees(Math.atan2(ty, tx));
            float sz = (1.9f - t * 0.6f) * u;
            leaf(c, x + (float) Math.cos(Math.toRadians(ang - 60)) * sz, y + (float) Math.sin(Math.toRadians(ang - 60)) * sz, sz, ang - 40 * dir, lf);
            leaf(c, x + (float) Math.cos(Math.toRadians(ang + 60)) * sz, y + (float) Math.sin(Math.toRadians(ang + 60)) * sz, sz, ang + 40 * dir, lf);
        }
        lf.setColor(col);
        c.drawCircle(ex, ey, 0.6f * u, lf);
    }

    static void iceCream(Canvas c, float x, float base, float r, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path cone = new Path();
        cone.moveTo(x - r * 0.7f, base - r * 1.6f); cone.lineTo(x + r * 0.7f, base - r * 1.6f); cone.lineTo(x, base); cone.close();
        p.setColor(0xFFE3A857); c.drawPath(cone, p);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setStyle(Paint.Style.STROKE); g.setColor(0x88A0682A); g.setStrokeWidth(0.3f * u);
        c.save(); c.clipPath(cone);
        for (float k = -r * 2; k < r * 2; k += r * 0.45f) { c.drawLine(x + k, base - r * 1.6f, x + k + r, base, g); c.drawLine(x + k, base - r * 1.6f, x + k - r, base, g); }
        c.restore();
        p.setColor(0xFF9DE0C8); c.drawCircle(x - r * 0.3f, base - r * 1.85f, r * 0.55f, p);
        p.setColor(0xFFF7A1B5); c.drawCircle(x + r * 0.3f, base - r * 2.05f, r * 0.58f, p);
        p.setColor(0xFFE8505B); c.drawCircle(x + r * 0.35f, base - r * 2.65f, r * 0.16f, p);
    }

    static void melon(Canvas c, float x, float y, float r, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF o = new RectF(x - r, y - r, x + r, y + r);
        p.setColor(0xFF3E9B4F); c.drawArc(o, 180, 180, true, p);
        o.inset(r * 0.12f, r * 0.12f);
        p.setColor(0xFFEFF7D9); c.drawArc(o, 180, 180, true, p);
        o.inset(r * 0.06f, r * 0.06f);
        p.setColor(0xFFF0505F); c.drawArc(o, 180, 180, true, p);
        p.setColor(0xFF2B2B2B);
        for (int i = 0; i < 5; i++) { double a = Math.PI + Math.PI * (i + 0.5) / 5; c.drawCircle(x + (float) Math.cos(a) * r * 0.5f, y + (float) Math.sin(a) * r * 0.5f, r * 0.06f, p); }
    }

    static void pumpkin(Canvas c, float x, float y, float r, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF4E7A2A); c.drawRect(x - r * 0.12f, y - r * 1.05f, x + r * 0.12f, y - r * 0.7f, p);
        p.setColor(0xFFE8731E);
        c.drawOval(new RectF(x - r * 1.1f, y - r * 0.8f, x - r * 0.1f, y + r * 0.8f), p);
        c.drawOval(new RectF(x + r * 0.1f, y - r * 0.8f, x + r * 1.1f, y + r * 0.8f), p);
        p.setColor(0xFFF68A2E);
        c.drawOval(new RectF(x - r * 0.6f, y - r * 0.85f, x + r * 0.6f, y + r * 0.85f), p);
        p.setColor(0xFFFFE066);
        Path e = new Path();
        e.moveTo(x - r * 0.5f, y - r * 0.1f); e.lineTo(x - r * 0.3f, y - r * 0.4f); e.lineTo(x - r * 0.1f, y - r * 0.1f); e.close();
        e.moveTo(x + r * 0.5f, y - r * 0.1f); e.lineTo(x + r * 0.3f, y - r * 0.4f); e.lineTo(x + r * 0.1f, y - r * 0.1f); e.close();
        c.drawPath(e, p);
        Path m = new Path();
        m.moveTo(x - r * 0.55f, y + r * 0.2f);
        m.lineTo(x - r * 0.3f, y + r * 0.35f); m.lineTo(x - r * 0.15f, y + r * 0.22f); m.lineTo(x, y + r * 0.38f);
        m.lineTo(x + r * 0.15f, y + r * 0.22f); m.lineTo(x + r * 0.3f, y + r * 0.35f); m.lineTo(x + r * 0.55f, y + r * 0.2f);
        m.lineTo(x + r * 0.3f, y + r * 0.55f); m.lineTo(x - r * 0.3f, y + r * 0.55f); m.close();
        c.drawPath(m, p);
    }

    static void bat(Canvas c, float x, float y, float r, Paint p) {
        Path b = new Path();
        b.moveTo(x, y - r * 0.15f);
        b.quadTo(x - r * 0.4f, y - r * 0.6f, x - r, y - r * 0.3f);
        b.quadTo(x - r * 0.75f, y, x - r * 0.85f, y + r * 0.25f);
        b.quadTo(x - r * 0.55f, y + r * 0.05f, x - r * 0.4f, y + r * 0.3f);
        b.quadTo(x - r * 0.2f, y + r * 0.1f, x, y + r * 0.35f);
        b.quadTo(x + r * 0.2f, y + r * 0.1f, x + r * 0.4f, y + r * 0.3f);
        b.quadTo(x + r * 0.55f, y + r * 0.05f, x + r * 0.85f, y + r * 0.25f);
        b.quadTo(x + r * 0.75f, y, x + r, y - r * 0.3f);
        b.quadTo(x + r * 0.4f, y - r * 0.6f, x, y - r * 0.15f);
        b.close();
        c.drawPath(b, p);
    }

    static void firework(Canvas c, float x, float y, float r, int col, float u) {
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE); s.setStrokeCap(Paint.Cap.ROUND); s.setColor(col); s.setStrokeWidth(0.35f * u);
        Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
        d.setColor(col);
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
            c.drawLine(x + cs * r * 0.25f, y + sn * r * 0.25f, x + cs * r * 0.8f, y + sn * r * 0.8f, s);
            c.drawCircle(x + cs * r, y + sn * r, 0.35f * u, d);
        }
    }

    static void hat(Canvas c, float x, float y, float r, float u) {
        c.save();
        c.rotate(-14, x, y);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF1E2A4A);
        Path top = new Path();
        top.moveTo(x - r, y); top.lineTo(x, y - r * 0.45f); top.lineTo(x + r, y); top.lineTo(x, y + r * 0.45f); top.close();
        c.drawPath(top, p);
        c.drawRect(x - r * 0.55f, y + r * 0.15f, x + r * 0.55f, y + r * 0.6f, p);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setStyle(Paint.Style.STROKE); t.setColor(0xFFE8C34A); t.setStrokeWidth(0.45f * u);
        c.drawLine(x, y, x + r * 0.8f, y + r * 0.25f, t);
        c.drawLine(x + r * 0.8f, y + r * 0.25f, x + r * 0.8f, y + r * 0.8f, t);
        p.setColor(0xFFE8C34A);
        c.drawCircle(x + r * 0.8f, y + r * 0.85f, 0.7f * u, p);
        c.restore();
    }

    static void tree(Canvas c, float x, float base, float hw, float hh, int col) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(col);
        for (int k = 0; k < 3; k++) {
            float top = base - hh + k * hh * 0.25f, bot = base - hh * 0.35f + k * hh * 0.22f, wd = hw * (0.6f + k * 0.2f);
            Path t = new Path();
            t.moveTo(x, top); t.lineTo(x + wd, bot); t.lineTo(x - wd, bot); t.close();
            c.drawPath(t, p);
        }
    }

    static void fish(Canvas c, float x, float y, float r, int col, boolean left, Paint p) {
        c.save();
        if (left) c.rotate(180, x, y);
        p.setColor(col);
        c.drawOval(new RectF(x - r, y - r * 0.55f, x + r * 0.6f, y + r * 0.55f), p);
        Path tail = new Path();
        tail.moveTo(x - r * 0.8f, y); tail.lineTo(x - r * 1.5f, y - r * 0.5f); tail.lineTo(x - r * 1.5f, y + r * 0.5f); tail.close();
        c.drawPath(tail, p);
        p.setColor(Color.WHITE);
        c.drawCircle(x + r * 0.25f, y - r * 0.12f, r * 0.14f, p);
        p.setColor(0xFF222222);
        c.drawCircle(x + r * 0.28f, y - r * 0.12f, r * 0.07f, p);
        c.restore();
    }

    static void seaweed(Canvas c, float x, float base, float hh, float u) {
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE); s.setStrokeCap(Paint.Cap.ROUND); s.setColor(0xFF3BB273); s.setStrokeWidth(1.2f * u);
        Path w = new Path();
        w.moveTo(x, base);
        boolean l = true;
        for (float y = base; y > base - hh; y -= 3 * u) { w.quadTo(x + (l ? -1.6f : 1.6f) * u, y - 1.5f * u, x, y - 3 * u); l = !l; }
        c.drawPath(w, s);
    }

    static void palmLeaves(Canvas c, float x, float y, float len, int dir, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] cols = {0xFF2E8B57, 0xFF3CA66B, 0xFF4CBB7A};
        float[] angles = {10, 32, 55, 78};
        for (int i = 0; i < angles.length; i++) {
            c.save();
            float a = dir > 0 ? angles[i] : 180 - angles[i];
            c.rotate(a, x, y);
            p.setColor(cols[i % cols.length]);
            Path l = new Path();
            l.moveTo(x, y);
            l.quadTo(x + len * 0.5f, y - len * 0.22f, x + len, y + len * 0.05f);
            l.quadTo(x + len * 0.5f, y + len * 0.18f, x, y);
            l.close();
            c.drawPath(l, p);
            Paint v = new Paint(Paint.ANTI_ALIAS_FLAG);
            v.setStyle(Paint.Style.STROKE); v.setColor(0x55FFFFFF); v.setStrokeWidth(0.3f * u);
            c.drawLine(x, y, x + len * 0.95f, y + len * 0.04f, v);
            c.restore();
        }
    }

    static void flake(Canvas c, float cx, float cy, float r, Paint p) {
        p.setStrokeWidth(r * 0.22f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3;
            float ex = cx + (float) Math.cos(a) * r, ey = cy + (float) Math.sin(a) * r;
            c.drawLine(cx, cy, ex, ey, p);
            float mx = cx + (float) Math.cos(a) * r * 0.55f, my = cy + (float) Math.sin(a) * r * 0.55f;
            for (int k = -1; k <= 1; k += 2) {
                double b = a + k * 0.7;
                c.drawLine(mx, my, mx + (float) Math.cos(b) * r * 0.35f, my + (float) Math.sin(b) * r * 0.35f, p);
            }
        }
    }

    static void leaf(Canvas c, float cx, float cy, float r, float rot, Paint p) {
        c.save();
        c.rotate(rot, cx, cy);
        Path l = new Path();
        l.moveTo(cx - r, cy);
        l.cubicTo(cx - r * 0.3f, cy - r * 0.9f, cx + r * 0.5f, cy - r * 0.7f, cx + r, cy);
        l.cubicTo(cx + r * 0.5f, cy + r * 0.7f, cx - r * 0.3f, cy + r * 0.9f, cx - r, cy);
        l.close();
        c.drawPath(l, p);
        c.restore();
    }

    static void flower(Canvas c, float cx, float cy, float r, int col, Paint p) {
        p.setColor(col);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5;
            c.drawCircle(cx + (float) Math.cos(a) * r * 0.55f, cy + (float) Math.sin(a) * r * 0.55f, r * 0.45f, p);
        }
        p.setColor(0xFFFFC93C);
        c.drawCircle(cx, cy, r * 0.32f, p);
    }

    static void egg(Canvas c, float cx, float cy, float r, int col, float rot, Paint p) {
        c.save();
        c.rotate(rot, cx, cy);
        RectF o = new RectF(cx - r * 0.75f, cy - r, cx + r * 0.75f, cy + r);
        p.setColor(col);
        c.drawOval(o, p);
        Paint z = new Paint(Paint.ANTI_ALIAS_FLAG);
        z.setStyle(Paint.Style.STROKE); z.setColor(0xCCFFFFFF); z.setStrokeWidth(r * 0.14f);
        Path zz = new Path();
        zz.moveTo(o.left + r * 0.05f, cy);
        boolean up = true;
        for (float x = o.left + r * 0.05f; x < o.right - r * 0.2f; x += r * 0.25f) { zz.lineTo(x + r * 0.25f, cy + (up ? -r * 0.15f : r * 0.15f)); up = !up; }
        c.drawPath(zz, z);
        c.restore();
    }

    static void balloon(Canvas c, float cx, float cy, float r, int col, float h, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE); st.setColor(0x99555555); st.setStrokeWidth(0.25f * u);
        Path s = new Path();
        s.moveTo(cx, cy + r * 1.15f);
        s.cubicTo(cx - r * 0.5f, cy + r * 2f, cx + r * 0.5f, cy + r * 2.8f, cx, h);
        c.drawPath(s, st);
        p.setColor(col);
        c.drawOval(new RectF(cx - r * 0.85f, cy - r, cx + r * 0.85f, cy + r * 1.1f), p);
        Path knot = new Path();
        knot.moveTo(cx, cy + r * 1.05f); knot.lineTo(cx - r * 0.18f, cy + r * 1.3f); knot.lineTo(cx + r * 0.18f, cy + r * 1.3f); knot.close();
        c.drawPath(knot, p);
        p.setColor(0x66FFFFFF);
        c.drawOval(new RectF(cx - r * 0.5f, cy - r * 0.7f, cx - r * 0.15f, cy - r * 0.15f), p);
    }

    static void pencil(Canvas c, float x, float y, float len, float u) {
        c.save();
        c.rotate(35, x, y);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float t = 2.6f * u;
        p.setColor(0xFFF6C34A); c.drawRect(x - len / 2, y - t / 2, x + len / 2 - 4 * u, y + t / 2, p);
        p.setColor(0xFFE89B2E); c.drawRect(x - len / 2, y - t / 6, x + len / 2 - 4 * u, y + t / 6, p);
        p.setColor(0xFFF2A3A8); c.drawRect(x - len / 2 - 2.5f * u, y - t / 2, x - len / 2, y + t / 2, p);
        p.setColor(0xFFB0B0B0); c.drawRect(x - len / 2 - 0.6f * u, y - t / 2, x - len / 2 + 0.6f * u, y + t / 2, p);
        Path tip = new Path();
        tip.moveTo(x + len / 2 - 4 * u, y - t / 2); tip.lineTo(x + len / 2, y); tip.lineTo(x + len / 2 - 4 * u, y + t / 2); tip.close();
        p.setColor(0xFFF1D7B0); c.drawPath(tip, p);
        Path lead = new Path();
        lead.moveTo(x + len / 2 - 1.3f * u, y - t * 0.16f); lead.lineTo(x + len / 2, y); lead.lineTo(x + len / 2 - 1.3f * u, y + t * 0.16f); lead.close();
        p.setColor(0xFF333333); c.drawPath(lead, p);
        c.restore();
    }

    /** Verkleinert die Schrift, bis der Text in maxW passt. */
    static void fit(Paint p, String t, float maxW) {
        float tw = p.measureText(t);
        if (tw > maxW && tw > 0) p.setTextSize(p.getTextSize() * maxW / tw);
    }

    /** Zentrierter Text, der bei Bedarf kleiner wird, damit er passt. */
    static void caption(Canvas c, String t, float cx, float cy, float maxW, float size, int color, Typeface tf, Paint p) {
        if (t == null || t.isEmpty()) return;
        p.setColor(ovColor != 0 ? ovColor : color);
        p.setTypeface(ovFont != null ? ovFont : tf);
        p.setTextAlign(Paint.Align.CENTER);
        size *= ovScale;
        p.setTextSize(size);
        p.setLetterSpacing(spacing);
        float tw = p.measureText(t);
        // vergrößert darf der Text über die Textfläche hinaus bis fast an den Papierrand wachsen
        float lim = maxW;
        if (ovScale > 1f && curW > 0) lim = Math.min(maxW * ovScale, curW * 0.96f);
        if (tw > lim && lim > 0) p.setTextSize(size * lim / tw);
        Paint.FontMetrics fm = p.getFontMetrics();
        c.drawText(t, cx, cy - (fm.ascent + fm.descent) / 2f, p);
        p.setTextAlign(Paint.Align.LEFT);
        p.setLetterSpacing(0);
        spacing = 0;
    }

    /** Gleichmäßig rundum verteilter Punkt im Randbereich (teils leicht ins Foto hinein), außerhalb von avoid. */
    static float[] edgePoint(Random r, float w, float h, RectF win, float u, RectF avoid) {
        for (int i = 0; i < 40; i++) {
            float per = 2 * (w + h), t = r.nextFloat() * per, x, y;
            float into = 2.2f * u;
            if (t < w) { x = t; y = r.nextFloat() * (win.top + into); }
            else if (t < w + h) { y = t - w; x = w - r.nextFloat() * (w - win.right + into); }
            else if (t < 2 * w + h) { x = t - w - h; y = h - r.nextFloat() * (h - win.bottom + into); }
            else { y = t - 2 * w - h; x = r.nextFloat() * (win.left + into); }
            if (avoid == null || !avoid.contains(x, y)) return new float[]{x, y};
        }
        return new float[]{r.nextFloat() * w, u};
    }

    static void confetti(Canvas c, float w, float h, RectF win, float u, int n, long seed, RectF avoid) {
        Random r = new Random(seed);
        int[] cols = {0xFFE8505B, 0xFFF6A21E, 0xFF2BA6B5, 0xFF8E5CC9, 0xFF6CC56C, 0xFFF27C95};
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < n; i++) {
            float[] pt = edgePoint(r, w, h, win, u, avoid);
            p.setColor(cols[r.nextInt(cols.length)]);
            c.save();
            c.rotate(r.nextFloat() * 360, pt[0], pt[1]);
            int t = r.nextInt(3);
            float sz = (0.8f + r.nextFloat() * 1.3f) * u;
            if (t == 0) c.drawRect(pt[0] - sz, pt[1] - sz * 0.45f, pt[0] + sz, pt[1] + sz * 0.45f, p);
            else if (t == 1) c.drawCircle(pt[0], pt[1], sz * 0.7f, p);
            else {
                Path tri = new Path();
                tri.moveTo(pt[0], pt[1] - sz); tri.lineTo(pt[0] + sz, pt[1] + sz * 0.8f); tri.lineTo(pt[0] - sz, pt[1] + sz * 0.8f); tri.close();
                c.drawPath(tri, p);
            }
            c.restore();
        }
    }

    static void star(Canvas c, float cx, float cy, float r, Paint p) {
        Path s = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
            if (i == 0) s.moveTo(x, y); else s.lineTo(x, y);
        }
        s.close();
        c.drawPath(s, p);
    }

    static void heart(Canvas c, float cx, float cy, float r, float rot, Paint p) {
        c.save();
        c.rotate(rot, cx, cy);
        Path h = new Path();
        h.moveTo(cx, cy + r * 0.9f);
        h.cubicTo(cx - r * 1.4f, cy - r * 0.1f, cx - r * 0.7f, cy - r * 1.1f, cx, cy - r * 0.35f);
        h.cubicTo(cx + r * 0.7f, cy - r * 1.1f, cx + r * 1.4f, cy - r * 0.1f, cx, cy + r * 0.9f);
        h.close();
        c.drawPath(h, p);
        c.restore();
    }
}
