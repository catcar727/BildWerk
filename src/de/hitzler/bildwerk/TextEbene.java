package de.hitzler.bildwerk;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** Ein frei platzierbarer Text auf dem Bild. Position relativ zum Papier (0..1), Größe in Hundertstel der kurzen Seite. */
final class TextEbene {
    static final int NORMAL = 0, SCHATTEN = 1, KONTUR = 2, BANNER = 3;
    static final String[] EFFEKTE = {"Normal", "Schatten", "Kontur", "Banner"};

    String text = "Dein Text";
    int font = 1, color = 0xFFFFFFFF, effect = SCHATTEN;
    float size = 11f, x = 0.5f, y = 0.2f, rot = 0f;
    /** Zuletzt gezeichnete Fläche (Vorschau-Koordinaten) – für Antippen/Ziehen. */
    final RectF hit = new RectF();

    TextEbene copy() {
        TextEbene t = new TextEbene();
        t.text = text; t.font = font; t.color = color; t.effect = effect; t.size = size; t.x = x; t.y = y; t.rot = rot;
        return t;
    }

    static boolean hell(int c) {
        return (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000 > 150;
    }

    /** Zeichnet den Text ins Papier (w × h, Ursprung oben links). Liefert die Fläche (ohne Drehung) zurück. */
    RectF draw(Canvas c, float w, float h) {
        String[] lines = (text == null ? "" : text).split("\n");
        float u = Math.min(w, h) / 100f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Typeface tf = Schriften.get(font);
        p.setTypeface(tf);
        p.setTextSize(size * u);
        p.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = p.getFontMetrics();
        float lh = (fm.descent - fm.ascent) * 1.02f;
        float maxW = 0;
        for (String l : lines) maxW = Math.max(maxW, p.measureText(l));
        float th = lh * lines.length;
        float cx = x * w, cy = y * h;
        RectF box = new RectF(cx - maxW / 2, cy - th / 2, cx + maxW / 2, cy + th / 2);
        c.save();
        c.rotate(rot, cx, cy);
        boolean light = hell(color);
        if (effect == BANNER) {
            Paint b = new Paint(Paint.ANTI_ALIAS_FLAG);
            b.setColor(light ? 0xB3000000 : 0xE6FFFFFF);
            RectF bb = new RectF(box);
            bb.inset(-size * u * 0.45f, -size * u * 0.18f);
            c.drawRoundRect(bb, size * u * 0.3f, size * u * 0.3f, b);
        }
        for (int i = 0; i < lines.length; i++) {
            float base = box.top + i * lh - fm.ascent;
            if (effect == SCHATTEN) {
                Paint s = new Paint(p);
                s.setColor(light ? 0x8C000000 : 0x99FFFFFF);
                c.drawText(lines[i], cx + size * u * 0.06f, base + size * u * 0.07f, s);
            } else if (effect == KONTUR) {
                Paint s = new Paint(p);
                s.setStyle(Paint.Style.STROKE);
                s.setStrokeWidth(size * u * 0.12f);
                s.setStrokeJoin(Paint.Join.ROUND);
                s.setColor(light ? 0xFF1E1E1E : 0xFFFFFFFF);
                c.drawText(lines[i], cx, base, s);
            }
            p.setColor(color);
            c.drawText(lines[i], cx, base, p);
        }
        c.restore();
        return box;
    }
}
