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
    static final String[] KATEGORIEN = {"Alle", "Klassisch", "Polaroid", "Urlaub", "Lustig"};

    final int kind;
    final String name, cat;

    private Rahmen(int kind, String name, String cat) { this.kind = kind; this.name = name; this.cat = cat; }

    static final int OHNE = 0, WEISS = 1, GALERIE = 2, SCHWARZ = 3, GOLD = 4, POLAROID = 5, POLA_MINT = 6, POLA_ROSA = 7,
            POSTKARTE = 8, STRAND = 9, STEMPEL = 10, FILM = 11, KONFETTI = 12, HERZEN = 13, STERNE = 14, GEBURTSTAG = 15,
            COMIC = 16, RUND = 17, BERGE = 18;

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
            new Rahmen(FILM, "Filmstreifen", "Urlaub"),
            new Rahmen(KONFETTI, "Konfetti", "Lustig"),
            new Rahmen(HERZEN, "Herzen", "Lustig"),
            new Rahmen(STERNE, "Sternenhimmel", "Lustig"),
            new Rahmen(GEBURTSTAG, "Geburtstag", "Lustig"),
            new Rahmen(COMIC, "Comic", "Lustig"),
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
            case STEMPEL: case GEBURTSTAG: case COMIC: return true;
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
        if (kind == STERNE) {
            Random r = new Random(11);
            p.setColor(0x55FFFFFF);
            for (int i = 0; i < 160; i++) c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (0.15f + r.nextFloat() * 0.3f) * u, p);
        }
    }

    /** Verzierungen über dem Foto. */
    void front(Canvas c, float w, float h, String text) {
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
            default: break;
        }
    }

    /** Zentrierter Text, der bei Bedarf kleiner wird, damit er passt. */
    static void caption(Canvas c, String t, float cx, float cy, float maxW, float size, int color, Typeface tf, Paint p) {
        if (t == null || t.isEmpty()) return;
        p.setColor(color);
        p.setTypeface(tf);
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
