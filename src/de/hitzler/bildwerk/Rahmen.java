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
    static final String[] KATEGORIEN = {"Alle", "Klassisch", "Polaroid", "Urlaub", "Anlässe", "Jahreszeiten", "Wetter", "Lustig"};

    final int kind;
    final String name, cat;

    private Rahmen(int kind, String name, String cat) { this.kind = kind; this.name = name; this.cat = cat; }

    static final int OHNE = 0, WEISS = 1, GALERIE = 2, SCHWARZ = 3, GOLD = 4, POLAROID = 5, POLA_MINT = 6, POLA_ROSA = 7,
            POSTKARTE = 8, STRAND = 9, STEMPEL = 10, FILM = 11, KONFETTI = 12, HERZEN = 13, STERNE = 14, GEBURTSTAG = 15,
            COMIC = 16, RUND = 17, BERGE = 18, WEIHNACHT = 19, WINTER = 20, HERBST = 21, BLUMEN = 22, REGENBOGEN = 23,
            NEON = 24, KREIDE = 25, KLEBEBAND = 26, TICKET = 27, OSTERN = 28, BALLONS = 29, SCHULE = 30, HOCHZEIT = 31, BABY = 32,
            W_WERK = 33, W_POLA = 34, W_STEMPEL = 35, W_TAGEBUCH = 36, W_MINI = 37;

    /** Wetter zum Aufnahmezeitpunkt des aktuellen Fotos (null = noch nicht geladen). */
    static Wetter.Info wetter;

    boolean isWetter() { return kind >= W_WERK && kind <= W_MINI; }

    static final Rahmen[] ALLE = {
            new Rahmen(OHNE, "Randlos", "Klassisch"),
            new Rahmen(WEISS, "Weißer Rand", "Klassisch"),
            new Rahmen(GALERIE, "Galerie", "Klassisch"),
            new Rahmen(SCHWARZ, "Schwarz", "Klassisch"),
            new Rahmen(GOLD, "Goldlinie", "Klassisch"),
            new Rahmen(RUND, "Abgerundet", "Klassisch"),
            new Rahmen(POLAROID, "Polaroid", "Polaroid"),
            new Rahmen(POLA_MINT, "Polaroid Mint", "Polaroid"),
            new Rahmen(POLA_ROSA, "Polaroid Rosé", "Polaroid"),
            new Rahmen(POSTKARTE, "Postkarte", "Urlaub"),
            new Rahmen(STRAND, "Strand", "Urlaub"),
            new Rahmen(BERGE, "Berge", "Urlaub"),
            new Rahmen(STEMPEL, "Reisestempel", "Urlaub"),
            new Rahmen(TICKET, "Bordkarte", "Urlaub"),
            new Rahmen(FILM, "Filmstreifen", "Urlaub"),
            new Rahmen(GEBURTSTAG, "Geburtstag", "Anlässe"),
            new Rahmen(BALLONS, "Luftballons", "Anlässe"),
            new Rahmen(WEIHNACHT, "Weihnachten", "Anlässe"),
            new Rahmen(OSTERN, "Ostern", "Anlässe"),
            new Rahmen(HOCHZEIT, "Hochzeit", "Anlässe"),
            new Rahmen(BABY, "Baby", "Anlässe"),
            new Rahmen(SCHULE, "Schulstart", "Anlässe"),
            new Rahmen(W_WERK, "WetterWerk", "Wetter"),
            new Rahmen(W_POLA, "Wetter-Polaroid", "Wetter"),
            new Rahmen(W_TAGEBUCH, "Reisetagebuch", "Wetter"),
            new Rahmen(W_STEMPEL, "Wetter-Plakette", "Wetter"),
            new Rahmen(W_MINI, "Wetter schlicht", "Wetter"),
            new Rahmen(BLUMEN, "Frühling", "Jahreszeiten"),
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
        switch (kind) {
            case POLAROID: case POLA_MINT: case POLA_ROSA: case POSTKARTE: case STRAND: case BERGE:
            case STEMPEL: case GEBURTSTAG: case COMIC: case WEIHNACHT: case KREIDE: case TICKET: case OSTERN:
            case BALLONS: case SCHULE: case HOCHZEIT: case BABY:
            case W_WERK: case W_POLA: case W_STEMPEL: case W_TAGEBUCH: case W_MINI: return true;
            default: return false;
        }
    }

    String defaultText() {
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
            default: return new RectF(0, 0, w, h);
        }
    }

    private static RectF inset(float w, float h, float l, float t, float r, float b) { return new RectF(l, t, w - r, h - b); }

    /** Hintergrund (unter dem Foto). */
    void back(Canvas c, float w, float h) {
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

    /** Standardschrift des Rahmentexts (Index in Schriften), -1 = fest eingebaut. */
    int defaultFont() {
        switch (kind) {
            case WEIHNACHT: case HOCHZEIT: return 2;
            case W_TAGEBUCH: return 7;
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
    void front(Canvas c, float w, float h, String text, int fontIdx, int color) {
        ovFont = fontIdx >= 0 ? Schriften.get(fontIdx) : null;
        ovColor = color;
        try { frontInner(c, w, h, text); } finally { ovFont = null; ovColor = 0; }
    }

    private void frontInner(Canvas c, float w, float h, String text) {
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
        p.setTextSize(size);
        float tw = p.measureText(t);
        if (tw > maxW && maxW > 0) p.setTextSize(size * maxW / tw);
        Paint.FontMetrics fm = p.getFontMetrics();
        c.drawText(t, cx, cy - (fm.ascent + fm.descent) / 2f, p);
        p.setTextAlign(Paint.Align.LEFT);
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
