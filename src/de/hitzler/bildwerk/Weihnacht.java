package de.hitzler.bildwerk;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Calendar;
import java.util.Random;

/**
 * Weihnachtsrahmen mit weichem Auslauf: Das Foto geht ohne harte Kante in die Rahmenfarbe über.
 * Die Textfläche liegt je nach Rahmen unten, oben, links, rechts oder rundum (unten).
 */
final class Weihnacht {
    static final int FIRST = 62;
    static final int TANNE_U = 62, SCHNEE_U = 63, KERZE_U = 64, ROT_O = 65, NACHT_O = 66, LEBKUCHEN_O = 67,
            NACHT_L = 68, TANNE_L = 69, CREME_R = 70, ROT_R = 71, GOLD_A = 72, WINTER_A = 73,
            ECKE_UL = 74, ECKE_OR = 75, MARKT_B = 76, KUGEL_K = 77, GESCHENK_U = 78, ADVENT_U = 79, POLA_U = 80;
    static final int LAST = 80;

    static final int UNTEN = 0, OBEN = 1, LINKS = 2, RECHTS = 3, RUNDUM = 4, ECKE_UNTEN = 5, ECKE_OBEN = 6, BEIDE = 7, KUGEL = 8;

    static boolean is(int k) { return k >= FIRST && k <= LAST; }

    static int side(int k) {
        switch (k) {
            case TANNE_U: case SCHNEE_U: case KERZE_U: case GESCHENK_U: case ADVENT_U: case POLA_U: return UNTEN;
            case ECKE_UL: return ECKE_UNTEN;
            case ECKE_OR: return ECKE_OBEN;
            case MARKT_B: return BEIDE;
            case KUGEL_K: return KUGEL;
            case ROT_O: case NACHT_O: case LEBKUCHEN_O: return OBEN;
            case NACHT_L: case TANNE_L: return LINKS;
            case CREME_R: case ROT_R: return RECHTS;
            default: return RUNDUM;
        }
    }

    static int bg(int k) {
        if (Rahmen.ovFrame != 0) return Rahmen.ovFrame;
        switch (k) {
            case TANNE_U: case TANNE_L: return 0xFF143D2B;
            case SCHNEE_U: return 0xFFF6F8FB;
            case KERZE_U: return 0xFF1C120A;
            case ROT_O: return 0xFF761521;
            case NACHT_O: case NACHT_L: return 0xFF0E1830;
            case LEBKUCHEN_O: return 0xFF6A3B1C;
            case CREME_R: return 0xFFF4EADB;
            case ROT_R: return 0xFF9C1B24;
            case GOLD_A: return 0xFFF2E4C4;
            case ECKE_UL: return 0xFF0E1830;
            case ECKE_OR: return 0xFF8E1A24;
            case MARKT_B: return 0xFF1E130B;
            case KUGEL_K: return 0xFF12284A;
            case GESCHENK_U: return 0xFFA3202B;
            case ADVENT_U: return 0xFF173F2A;
            case POLA_U: return 0xFFFBFAF6;
            default: return 0xFFFFFFFF;
        }
    }

    static int textColor(int k) {
        switch (k) {
            case TANNE_U: case TANNE_L: return 0xFFF4E6C2;
            case SCHNEE_U: return 0xFF9E1B22;
            case KERZE_U: case NACHT_L: case ROT_O: return 0xFFE9C46A;
            case NACHT_O: case LEBKUCHEN_O: case ROT_R: return 0xFFFFFFFF;
            case CREME_R: return 0xFF8C1C24;
            case GOLD_A: return 0xFF7A5A1E;
            case ECKE_UL: case MARKT_B: case GESCHENK_U: return 0xFFE9C46A;
            case ECKE_OR: case KUGEL_K: return 0xFFFFFFFF;
            case ADVENT_U: return 0xFFF4E6C2;
            case POLA_U: return 0xFF3A3A3A;
            default: return 0xFF2E5C8A;
        }
    }

    static int font(int k) {
        switch (k) {
            case TANNE_U: case NACHT_L: return 13;                 // Weihnachtsberg
            case SCHNEE_U: case KUGEL_K: return 14;                // Zuckerstange
            case ROT_O: case ECKE_OR: return 17;                   // Festtag
            case GESCHENK_U: case CREME_R: case ECKE_UL: return 23; // Grußkarte
            case NACHT_O: case GOLD_A: return 18;                  // Kapitell
            case KERZE_U: case MARKT_B: case ADVENT_U: return 7;   // Elegant
            case TANNE_L: return 1;                                // Pinsel
            case ROT_R: return 5;                                  // Retro
            case LEBKUCHEN_O: return 8;                            // Rund
            case POLA_U: return 0;                                 // Handschrift
            default: return 10;                                    // Zart
        }
    }

    static String text(int k) {
        int y = Calendar.getInstance().get(Calendar.YEAR);
        switch (k) {
            case TANNE_U: case SCHNEE_U: case NACHT_L: return "Frohe Weihnachten";
            case KERZE_U: return "Besinnliche Feiertage";
            case ROT_O: return "Merry Christmas";
            case NACHT_O: return "Stille Nacht";
            case LEBKUCHEN_O: case TANNE_L: return "Fröhliche Weihnachten";
            case CREME_R: return "Frohes Fest";
            case ROT_R: return "Fröhliche Weihnacht";
            case GOLD_A: return "Weihnachten " + y;
            case ECKE_UL: return "Frohe Weihnachten";
            case ECKE_OR: return "Merry Xmas";
            case MARKT_B: return "Weihnachtsmarkt " + y;
            case KUGEL_K: return "Let it snow";
            case GESCHENK_U: return "Für dich";
            case ADVENT_U: return "Schöne Adventszeit";
            case POLA_U: return "Weihnachten " + y;
            default: return "Winterzauber";
        }
    }

    // Größe der Textfläche (Anteil an Höhe bzw. Breite) und Länge des Auslaufs
    static float band(int s) { return s == LINKS || s == RECHTS ? 0.30f : s == RUNDUM || s == KUGEL ? 0.17f : s == BEIDE ? 0.18f : 0.20f; }
    static float fade(int s) { return s == LINKS || s == RECHTS ? 0.20f : 0.17f; }

    /** Fotofenster: sichtbarer Teil plus Auslauf, endet genau an der vollen Rahmenfarbe. */
    static RectF window(int k, float w, float h) {
        int s = side(k);
        float b = band(s);
        switch (s) {
            case OBEN: return new RectF(0, h * b, w, h);
            case LINKS: return new RectF(w * b, 0, w, h);
            case RECHTS: return new RectF(0, 0, w * (1 - b), h);
            case ECKE_UNTEN: case ECKE_OBEN: return new RectF(0, 0, w, h);
            case BEIDE: return new RectF(0, h * 0.09f, w, h * (1 - b));
            default: return new RectF(0, 0, w, h * (1 - b));
        }
    }

    /** Textfläche: volle Farbe plus ein Stück des Auslaufs. */
    static RectF textArea(int k, float w, float h) {
        int s = side(k);
        float b = band(s), f = fade(s);
        switch (s) {
            case OBEN: return new RectF(w * 0.06f, 0, w * 0.94f, h * (b + f * 0.35f));
            case LINKS: return new RectF(0, h * 0.06f, w * (b + f * 0.3f), h * 0.94f);
            case RECHTS: return new RectF(w * (1 - b - f * 0.3f), h * 0.06f, w, h * 0.94f);
            case ECKE_UNTEN: return new RectF(w * 0.03f, h * 0.78f, w * 0.66f, h * 0.98f);
            case ECKE_OBEN: return new RectF(w * 0.34f, h * 0.02f, w * 0.97f, h * 0.22f);
            default: return new RectF(w * 0.06f, h * (1 - b - f * 0.35f), w * 0.94f, h);
        }
    }

    static void back(int k, Canvas c, float w, float h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg(k));
        c.drawRect(0, 0, w, h, p);
    }

    /** Weicher Verlauf von transparent (fromA) zur Rahmenfarbe (toB), mit sanfter Kurve. */
    static void soft(Canvas c, int col, float x0, float y0, float x1, float y1, RectF r) {
        int rgb = col & 0xFFFFFF;
        float[] a = {0f, 0.06f, 0.2f, 0.42f, 0.66f, 0.86f, 1f};
        float[] pos = {0f, 0.18f, 0.36f, 0.54f, 0.72f, 0.88f, 1f};
        int[] cs = new int[a.length];
        for (int i = 0; i < a.length; i++) cs[i] = (Math.round(a[i] * 255) << 24) | rgb;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(x0, y0, x1, y1, cs, pos, Shader.TileMode.CLAMP));
        c.drawRect(r, p);
    }

    static void front(int k, Canvas c, float w, float h, String text) {
        float u = Rahmen.u(w, h);
        int s = side(k), col = bg(k);
        float b = band(s), f = fade(s), g = 1.2f * u;
        switch (s) {
            // volle Farbe beginnt g vor dem Fensterrand und greift darüber – keine Naht in der Vorschau
            case UNTEN: { float e = h * (1 - b), y1 = e - g, y0 = e - h * f; soft(c, col, 0, y0, 0, y1, new RectF(0, y0, w, e + g)); break; }
            case OBEN: { float e = h * b, y1 = e + g, y0 = e + h * f; soft(c, col, 0, y0, 0, y1, new RectF(0, e - g, w, y0)); break; }
            case LINKS: { float e = w * b, x1 = e + g, x0 = e + w * f; soft(c, col, x0, 0, x1, 0, new RectF(e - g, 0, x0, h)); break; }
            case RECHTS: { float e = w * (1 - b), x1 = e - g, x0 = e - w * f; soft(c, col, x0, 0, x1, 0, new RectF(x0, 0, e + g, h)); break; }
            case ECKE_UNTEN: soft(c, col, w * 0.66f, h * 0.5f, w * 0.2f, h * 0.9f, new RectF(0, 0, w, h)); break;
            case ECKE_OBEN: soft(c, col, w * 0.34f, h * 0.5f, w * 0.8f, h * 0.1f, new RectF(0, 0, w, h)); break;
            case BEIDE: {
                float e = h * (1 - b), y1 = e - g, y0 = e - h * 0.13f, et = h * 0.09f, t1 = et + g, t0 = et + h * 0.1f;
                soft(c, col, 0, y0, 0, y1, new RectF(0, y0, w, e + g));
                soft(c, col, 0, t0, 0, t1, new RectF(0, et - g, w, t0));
                break;
            }
            case KUGEL: {
                float cx = w / 2f, cy = h * (1 - b) / 2f, r = Math.max(w * 0.62f, h * 0.5f);
                int rgb = col & 0xFFFFFF;
                int[] cs = {rgb, rgb, 0x1E000000 | rgb, 0x6E000000 | rgb, 0xC8000000 | rgb, 0xFF000000 | rgb};
                float[] pos = {0f, 0.52f, 0.64f, 0.76f, 0.88f, 1f};
                Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
                rp.setShader(new RadialGradient(cx, cy, r, cs, pos, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, rp);
                float e = h * (1 - b), y1 = e - g, y0 = e - h * 0.1f;
                soft(c, col, 0, y0, 0, y1, new RectF(0, y0, w, e + g));
                break;
            }
            default: {
                float e = 9 * u, eb = h * (1 - b), y1 = eb - g, y0 = eb - h * f;
                soft(c, col, 0, y0, 0, y1, new RectF(0, y0, w, eb + g));
                soft(c, col, 0, e, 0, 0, new RectF(0, 0, w, e));
                soft(c, col, e, 0, 0, 0, new RectF(0, 0, e, y1));
                soft(c, col, w - e, 0, w, 0, new RectF(w - e, 0, w, y1));
            }
        }
        RectF ta = textArea(k, w, h);
        deco(k, c, w, h, u, ta);
        block(c, text, ta, s == LINKS || s == RECHTS ? 11 * u : 10.5f * u, textColor(k), Schriften.get(font(k)), s == LINKS || s == RECHTS ? 3 : 2);
    }

    // ------------------------------------------------------------------ Verzierungen

    static void deco(int k, Canvas c, float w, float h, float u, RectF ta) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE); st.setStrokeCap(Paint.Cap.ROUND);
        Random r = new Random(k * 31L);
        switch (k) {
            case TANNE_U: {
                zweig(c, -2 * u, h + 1 * u, 26 * u, -38, u);
                zweig(c, w + 2 * u, h + 1 * u, 26 * u, -142, u);
                kugel(c, 13 * u, h - 6.5f * u, 2.6f * u, 0xFFC8283A, u);
                kugel(c, w - 14 * u, h - 8 * u, 2.3f * u, 0xFFE0B048, u);
                st.setColor(0x66FFFFFF);
                for (int i = 0; i < 18; i++) Rahmen.flake(c, ta.left + r.nextFloat() * ta.width(), ta.top + r.nextFloat() * ta.height() * 0.9f, (0.7f + r.nextFloat()) * u, st);
                break;
            }
            case SCHNEE_U: {
                Path d = new Path();
                d.moveTo(0, h);
                d.lineTo(0, h - 5 * u);
                for (int i = 0; i < 4; i++) d.rQuadTo(w / 8f, -(2.5f + (i % 2) * 1.5f) * u, w / 4f, 0);
                d.lineTo(w, h); d.close();
                p.setColor(0xFFFFFFFF); c.drawPath(d, p);
                st.setColor(0xFF8FB5D9);
                for (int i = 0; i < 16; i++) {
                    float x = r.nextFloat() * w, y = ta.top - 6 * u + r.nextFloat() * (h - ta.top);
                    st.setColor(r.nextInt(3) == 0 ? 0xFFC8283A : 0xFF8FB5D9);
                    Rahmen.flake(c, x, y, (0.9f + r.nextFloat() * 1.4f) * u, st);
                }
                break;
            }
            case KERZE_U: {
                for (int i = 0; i < 26; i++) {
                    float x = r.nextFloat() * w, y = ta.top + r.nextFloat() * (h - ta.top);
                    float rr = (1.2f + r.nextFloat() * 3.4f) * u;
                    p.setColor(((int) (30 + r.nextFloat() * 70) << 24) | (r.nextBoolean() ? 0xE9B04B : 0xF6D58E));
                    c.drawCircle(x, y, rr, p);
                }
                p.setColor(0xFFE9C46A);
                Rahmen.star(c, w / 2f, h - 3.2f * u, 1.4f * u, p);
                break;
            }
            case ROT_O: lichter(c, -2 * u, w + 2 * u, 1.5f * u, 7 * u, 11, u); break;
            case NACHT_O: {
                for (int i = 0; i < 30; i++) {
                    float x = r.nextFloat() * w, y = r.nextFloat() * ta.bottom * 0.95f;
                    p.setColor(r.nextInt(4) == 0 ? 0xFFE9C46A : 0xCCFFFFFF);
                    c.drawCircle(x, y, (0.18f + r.nextFloat() * 0.35f) * u, p);
                }
                p.setColor(0xFFE9C46A);
                Rahmen.star(c, w * 0.86f, 6 * u, 2.6f * u, p);
                Rahmen.star(c, w * 0.12f, 5 * u, 1.2f * u, p);
                break;
            }
            case LEBKUCHEN_O: {
                st.setColor(0xFFFFFFFF); st.setStrokeWidth(0.8f * u);
                Path z = new Path();
                float y = 3.2f * u;
                z.moveTo(0, y);
                for (float x = 0; x < w; x += 4 * u) { z.quadTo(x + 1 * u, y + 2 * u, x + 2 * u, y); z.quadTo(x + 3 * u, y - 2 * u, x + 4 * u, y); }
                c.drawPath(z, st);
                p.setColor(0xFFFFFFFF);
                for (float x = 3 * u; x < w; x += 7 * u) c.drawCircle(x, 7.5f * u, 0.55f * u, p);
                p.setColor(0xFFD8333F);
                Rahmen.heart(c, 7 * u, ta.bottom - 6 * u, 1.8f * u, -12, p);
                Rahmen.heart(c, w - 7 * u, ta.bottom - 6 * u, 1.8f * u, 12, p);
                break;
            }
            case NACHT_L: {
                for (int i = 0; i < 26; i++) {
                    float x = r.nextFloat() * ta.right * 0.95f, y = r.nextFloat() * h;
                    p.setColor(r.nextInt(3) == 0 ? 0xFFE9C46A : 0xCCFFFFFF);
                    c.drawCircle(x, y, (0.18f + r.nextFloat() * 0.35f) * u, p);
                }
                p.setColor(0xFFE9C46A);
                Rahmen.star(c, ta.centerX() - 2 * u, ta.top + 8 * u, 3 * u, p);
                break;
            }
            case TANNE_L: {
                zweig(c, -2 * u, -2 * u, 24 * u, 55, u);
                zweig(c, -2 * u, h + 2 * u, 24 * u, -55, u);
                kugel(c, 9 * u, 15 * u, 2.4f * u, 0xFFC8283A, u);
                kugel(c, 14 * u, h - 13 * u, 2.2f * u, 0xFFE0B048, u);
                break;
            }
            case CREME_R: {
                p.setColor(0xFFC9A24A);
                for (int i = 0; i < 9; i++) Rahmen.star(c, ta.left + (0.2f + r.nextFloat() * 0.75f) * ta.width(), r.nextFloat() * h, (0.7f + r.nextFloat() * 1.1f) * u, p);
                kugel(c, w - 9 * u, 13 * u, 2.8f * u, 0xFFB3202C, u);
                kugel(c, w - 16 * u, h - 11 * u, 2.2f * u, 0xFF1F5E45, u);
                break;
            }
            case ROT_R: {
                st.setColor(0xDDFFFFFF);
                for (int i = 0; i < 22; i++) Rahmen.flake(c, ta.left + (0.15f + r.nextFloat() * 0.85f) * ta.width(), r.nextFloat() * h, (0.8f + r.nextFloat() * 1.5f) * u, st);
                break;
            }
            case GOLD_A: {
                p.setColor(0xFFC9A24A);
                for (int i = 0; i < 7; i++) Rahmen.star(c, w * (0.08f + 0.14f * i), h - 3 * u - (i % 2) * 1.4f * u, (0.8f + (i % 3) * 0.3f) * u, p);
                break;
            }
            case ECKE_UL: {
                for (int i = 0; i < 22; i++) {
                    float x = r.nextFloat() * w * 0.55f, y = h * 0.62f + r.nextFloat() * h * 0.38f;
                    if (x + (h - y) * w / h * 0.9f > w * 0.62f) continue;
                    p.setColor(r.nextInt(3) == 0 ? 0xFFE9C46A : 0xCCFFFFFF);
                    c.drawCircle(x, y, (0.2f + r.nextFloat() * 0.35f) * u, p);
                }
                p.setColor(0xFFE9C46A);
                Rahmen.star(c, ta.left + 5 * u, ta.top - 2 * u, 2.2f * u, p);
                break;
            }
            case ECKE_OR: {
                st.setColor(0xDDFFFFFF);
                for (int i = 0; i < 16; i++) {
                    float x = w * 0.45f + r.nextFloat() * w * 0.55f, y = r.nextFloat() * h * 0.36f;
                    if ((w - x) + y * w / h * 0.9f > w * 0.6f) continue;
                    Rahmen.flake(c, x, y, (0.8f + r.nextFloat() * 1.3f) * u, st);
                }
                break;
            }
            case MARKT_B: {
                lichter(c, -2 * u, w + 2 * u, 1.2f * u, 4.5f * u, 9, u);
                for (int i = 0; i < 24; i++) {
                    float x = r.nextFloat() * w, y = ta.top + r.nextFloat() * (h - ta.top);
                    p.setColor(((int) (30 + r.nextFloat() * 70) << 24) | (r.nextBoolean() ? 0xE9B04B : 0xF06A4A));
                    c.drawCircle(x, y, (1.2f + r.nextFloat() * 3f) * u, p);
                }
                break;
            }
            case KUGEL_K: {
                p.setColor(0xEEFFFFFF);
                for (int i = 0; i < 70; i++) {
                    float x = r.nextFloat() * w, y = r.nextFloat() * h;
                    float dx = (x - w / 2f) / (w * 0.5f), dy = (y - h * 0.41f) / (h * 0.42f);
                    if (dx * dx + dy * dy < 0.55f && y < ta.top) continue;
                    c.drawCircle(x, y, (0.25f + r.nextFloat() * 0.6f) * u, p);
                }
                break;
            }
            case GESCHENK_U: {
                float y = ta.top + 2.5f * u;
                p.setColor(0xFFE0B048);
                c.drawRect(0, y - 0.9f * u, w, y + 0.9f * u, p);
                schleife(c, w / 2f, y, 4.2f * u, u);
                ta.top = y + 3 * u;
                break;
            }
            case ADVENT_U: {
                zweig(c, -2 * u, h - 2 * u, 22 * u, -12, u);
                zweig(c, w + 2 * u, h - 2 * u, 22 * u, -168, u);
                float base = h - 2.5f * u;
                kerze(c, 5 * u, base, u, 0xFFB3202C);
                kerze(c, 10.5f * u, base - 1.5f * u, u, 0xFFE9D9B8);
                kerze(c, w - 10.5f * u, base - 1.5f * u, u, 0xFFE9D9B8);
                kerze(c, w - 5 * u, base, u, 0xFFB3202C);
                ta.left += 12 * u; ta.right -= 12 * u;
                break;
            }
            case POLA_U: {
                st.setColor(0x55A8C4DD);
                for (int i = 0; i < 10; i++) Rahmen.flake(c, r.nextFloat() * w, ta.top + r.nextFloat() * ta.height(), (0.7f + r.nextFloat()) * u, st);
                break;
            }
            default: {
                st.setColor(0xFF9DBEDD);
                for (int i = 0; i < 26; i++) {
                    float[] pt = edgePoint(r, w, h, u);
                    Rahmen.flake(c, pt[0], pt[1], (0.8f + r.nextFloat() * 1.4f) * u, st);
                }
            }
        }
    }

    /** Geschenkschleife. */
    static void schleife(Canvas c, float x, float y, float r, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFE0B048);
        for (int d = -1; d <= 1; d += 2) {
            Path l = new Path();
            l.moveTo(x, y);
            l.cubicTo(x + d * r * 1.6f, y - r * 1.3f, x + d * r * 1.9f, y + r * 0.6f, x, y);
            c.drawPath(l, p);
            Path t = new Path();
            t.moveTo(x, y); t.lineTo(x + d * r * 0.9f, y + r * 1.4f); t.lineTo(x + d * r * 0.45f, y + r * 1.25f); t.close();
            c.drawPath(t, p);
        }
        p.setColor(0xFFC8962F);
        c.drawCircle(x, y, r * 0.32f, p);
    }

    /** Kerze mit Flamme und Schein. */
    static void kerze(Canvas c, float x, float base, float u, int col) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cw = 1.5f * u, ch = 6 * u;
        p.setColor(0x33F6C453);
        c.drawCircle(x, base - ch - 1.6f * u, 3.2f * u, p);
        p.setColor(col);
        c.drawRect(x - cw, base - ch, x + cw, base, p);
        p.setColor(0x22000000);
        c.drawRect(x + cw * 0.3f, base - ch, x + cw, base, p);
        p.setColor(0xFFF6C453);
        Path f = new Path();
        f.moveTo(x, base - ch - 3 * u);
        f.quadTo(x + 1 * u, base - ch - 1.2f * u, x, base - ch - 0.3f * u);
        f.quadTo(x - 1 * u, base - ch - 1.2f * u, x, base - ch - 3 * u);
        c.drawPath(f, p);
    }

    /** Punkt am Rand (für Rundum-Rahmen). */
    static float[] edgePoint(Random r, float w, float h, float u) {
        int s = r.nextInt(4);
        float e = 6 * u;
        switch (s) {
            case 0: return new float[]{r.nextFloat() * w, r.nextFloat() * e};
            case 1: return new float[]{w - r.nextFloat() * e, r.nextFloat() * h * 0.8f};
            case 2: return new float[]{r.nextFloat() * e, r.nextFloat() * h * 0.8f};
            default: return new float[]{r.nextFloat() * w, h - r.nextFloat() * h * 0.17f};
        }
    }

    /** Tannenzweig: Ast mit Nadeln, ab (x,y) in Richtung deg. */
    static void zweig(Canvas c, float x, float y, float len, float deg, float u) {
        c.save();
        c.translate(x, y);
        c.rotate(deg);
        Paint n = new Paint(Paint.ANTI_ALIAS_FLAG);
        n.setStyle(Paint.Style.STROKE); n.setStrokeCap(Paint.Cap.ROUND);
        n.setColor(0xFF4A2E1A); n.setStrokeWidth(0.7f * u);
        c.drawLine(0, 0, len, 0, n);
        int[] greens = {0xFF1F6B3E, 0xFF2C8350, 0xFF175A33, 0xFF3A9460};
        n.setStrokeWidth(0.42f * u);
        int i = 0;
        for (float t = 0.04f; t < 1f; t += 0.035f, i++) {
            float px = t * len, l = (3.6f - t * 1.6f) * u;
            n.setColor(greens[i % greens.length]);
            c.drawLine(px, 0, px + l * 0.55f, -l, n);
            n.setColor(greens[(i + 1) % greens.length]);
            c.drawLine(px, 0, px + l * 0.55f, l, n);
            if (i % 3 == 0) { n.setColor(greens[(i + 2) % greens.length]); c.drawLine(px, 0, px + l * 0.8f, -l * 0.3f, n); }
        }
        c.restore();
    }

    /** Christbaumkugel mit Glanzpunkt, Kappe und Faden. */
    static void kugel(Canvas c, float x, float y, float r, int col, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE); s.setStrokeWidth(0.25f * u); s.setColor(0xCCE0C070);
        c.drawLine(x, y - r - 3.5f * u, x, y - r, s);
        p.setColor(col);
        c.drawCircle(x, y, r, p);
        p.setColor(0x55FFFFFF);
        c.drawCircle(x - r * 0.35f, y - r * 0.38f, r * 0.32f, p);
        p.setColor(0x88FFFFFF);
        c.drawCircle(x - r * 0.42f, y - r * 0.45f, r * 0.12f, p);
        p.setColor(0xFFD9B45A);
        c.drawRect(x - r * 0.28f, y - r - 0.9f * u, x + r * 0.28f, y - r + 0.25f * u, p);
    }

    /** Lichterkette als durchhängender Bogen mit bunten Birnchen. */
    static void lichter(Canvas c, float x0, float x1, float y, float sag, int n, float u) {
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE); s.setStrokeWidth(0.3f * u); s.setColor(0xFF2A2A2A);
        int[] cols = {0xFFF6D04D, 0xFF5ED17A, 0xFFF06A6A, 0xFF6BB8F2, 0xFFF4A64A};
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float seg = (x1 - x0) / 2f;
        for (int part = 0; part < 2; part++) {
            float a = x0 + part * seg, b = a + seg, mx = (a + b) / 2;
            Path pa = new Path();
            pa.moveTo(a, y); pa.quadTo(mx, y + sag * 2, b, y);
            c.drawPath(pa, s);
            for (int i = 1; i < n; i++) {
                float t = i / (float) n;
                float bx = (1 - t) * (1 - t) * a + 2 * (1 - t) * t * mx + t * t * b;
                float by = (1 - t) * (1 - t) * y + 2 * (1 - t) * t * (y + sag * 2) + t * t * y;
                int col = cols[(i + part * 2) % cols.length];
                p.setColor((col & 0xFFFFFF) | 0x40000000);
                c.drawCircle(bx, by + 1.3f * u, 1.9f * u, p);
                p.setColor(col);
                c.drawOval(new RectF(bx - 0.65f * u, by + 0.3f * u, bx + 0.65f * u, by + 2.3f * u), p);
                p.setColor(0xFF3A3A3A);
                c.drawRect(bx - 0.4f * u, by - 0.2f * u, bx + 0.4f * u, by + 0.45f * u, p);
            }
        }
    }

    // ------------------------------------------------------------------ Text

    /** Text in eine Fläche setzen: 1 bis maxLines Zeilen, so groß wie möglich (höchstens size). */
    static void block(Canvas c, String t, RectF area, float size, int color, Typeface tf, int maxLines) {
        if (t == null || (t = t.trim()).isEmpty()) return;
        size *= Rahmen.ovScale;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Rahmen.ovColor != 0 ? Rahmen.ovColor : color);
        p.setTypeface(Rahmen.ovFont != null ? Rahmen.ovFont : tf);
        p.setTextAlign(Paint.Align.CENTER);
        String[] words = t.split("\\s+");
        String[] best = {t};
        float bestSize = 0;
        for (int lines = 1; lines <= Math.min(maxLines, words.length); lines++) {
            String[] ls = split(words, lines, p, size);
            p.setTextSize(size);
            float widest = 0;
            for (String l : ls) widest = Math.max(widest, p.measureText(l));
            float sz = size, k = Math.max(1f, Rahmen.ovScale);
            float aw = area.width() * 0.92f * k, ah = area.height() * 0.82f * k;
            if (Rahmen.curW > 0) aw = Math.min(aw, Rahmen.curW * 0.96f);
            if (widest > aw) sz = size * aw / widest;
            float hNeed = sz * 1.18f * ls.length;
            if (hNeed > ah) sz *= ah / hNeed;
            if (sz > bestSize * 1.08f) { bestSize = sz; best = ls; }
        }
        p.setTextSize(bestSize);
        Paint.FontMetrics fm = p.getFontMetrics();
        float lh = bestSize * 1.18f;
        float y0 = area.centerY() - lh * (best.length - 1) / 2f - (fm.ascent + fm.descent) / 2f;
        for (int i = 0; i < best.length; i++) c.drawText(best[i], area.centerX(), y0 + i * lh, p);
    }

    /** Wörter möglichst gleichmäßig auf n Zeilen verteilen. */
    static String[] split(String[] words, int n, Paint p, float size) {
        if (n <= 1) return new String[]{String.join(" ", words)};
        p.setTextSize(size);
        float total = p.measureText(String.join(" ", words));
        String[] out = new String[n];
        int wi = 0;
        for (int line = 0; line < n; line++) {
            StringBuilder b = new StringBuilder();
            int left = n - line - 1;
            while (wi < words.length - left) {
                String cand = b.length() == 0 ? words[wi] : b + " " + words[wi];
                if (b.length() > 0 && p.measureText(cand) > total / n * 1.12f && line < n - 1) break;
                b.setLength(0); b.append(cand); wi++;
            }
            out[line] = b.toString();
        }
        if (wi < words.length) {
            StringBuilder b = new StringBuilder(out[n - 1]);
            while (wi < words.length) b.append(' ').append(words[wi++]);
            out[n - 1] = b.toString();
        }
        return out;
    }
}
