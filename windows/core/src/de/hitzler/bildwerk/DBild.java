package de.hitzler.bildwerk;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import org.json.JSONArray;
import org.json.JSONObject;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Desktop-Gegenstück zu Bild.java: gleicher Zustand aus der Oberfläche, gezeichnet mit Java2D. */
final class DBild {
    Rahmen rahmen = Rahmen.ALLE[0];
    String text = "";
    int capFont = -1, capColor = 0, frameColor = 0;
    float capScale = 1f;
    float zoom = 1f, cx = 0.5f, cy = 0.5f;
    boolean fit, landscape;
    final List<TextEbene> layers = new ArrayList<>();

    static final Map<Integer, BufferedImage> PICS = new ConcurrentHashMap<>();
    static final class Zelle { float x, y, w, h, zoom = 1, cx = .5f, cy = .5f; int id = -1; }
    final List<Zelle> cells = new ArrayList<>();
    float gap;
    int gapColor;

    static DBild from(JSONObject o) {
        DBild b = new DBild();
        b.rahmen = Rahmen.byKind(o.optInt("kind", 0));
        b.text = o.optString("text", "");
        b.capFont = o.optInt("capFont", -1);
        b.capColor = (int) o.optLong("capColor", 0);
        b.capScale = (float) o.optDouble("capScale", 1);
        b.frameColor = (int) o.optLong("frameColor", 0);
        b.zoom = (float) o.optDouble("zoom", 1);
        b.cx = (float) o.optDouble("cx", .5);
        b.cy = (float) o.optDouble("cy", .5);
        b.fit = o.optBoolean("fit", false);
        b.landscape = o.optBoolean("landscape", false);
        JSONArray cs = o.optJSONArray("cells");
        if (cs != null) for (int i = 0; i < cs.length(); i++) {
            JSONObject z = cs.optJSONObject(i);
            if (z == null) continue;
            Zelle c = new Zelle();
            c.x = (float) z.optDouble("x", 0); c.y = (float) z.optDouble("y", 0);
            c.w = (float) z.optDouble("w", 1); c.h = (float) z.optDouble("h", 1);
            c.id = z.optInt("id", -1);
            c.zoom = (float) z.optDouble("zoom", 1); c.cx = (float) z.optDouble("cx", .5); c.cy = (float) z.optDouble("cy", .5);
            b.cells.add(c);
        }
        b.gap = (float) o.optDouble("gap", 0);
        b.gapColor = (int) o.optLong("gapColor", 0);
        JSONArray a = o.optJSONArray("layers");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject l = a.optJSONObject(i);
            if (l == null) continue;
            TextEbene t = new TextEbene();
            t.text = l.optString("text", "");
            t.font = l.optInt("font", 1);
            t.color = (int) l.optLong("color", 0xFFFFFFFFL);
            t.effect = l.optInt("effect", TextEbene.SCHATTEN);
            t.size = (float) l.optDouble("size", 11);
            t.x = (float) l.optDouble("x", .5);
            t.y = (float) l.optDouble("y", .2);
            t.rot = (float) l.optDouble("rot", 0);
            b.layers.add(t);
        }
        return b;
    }

    static float scaleFor(BufferedImage b, float ww, float wh, float zoom, boolean fit) {
        float sx = ww / b.getWidth(), sy = wh / b.getHeight();
        return (fit ? Math.min(sx, sy) : Math.max(sx, sy)) * zoom;
    }

    static AffineTransform matrix(BufferedImage b, RectF win, float cx, float cy, float zoom, boolean fit) {
        float s = scaleFor(b, win.width(), win.height(), zoom, fit);
        AffineTransform t = new AffineTransform();
        t.translate(win.centerX(), win.centerY());
        t.scale(s, s);
        t.translate(-cx * b.getWidth(), -cy * b.getHeight());
        return t;
    }

    void compose(Canvas c, float w, float h, BufferedImage b, boolean withLayers) {
        c.save();
        c.clipRect(0, 0, w, h);
        Rahmen.ovFrame = frameColor;
        rahmen.back(c, w, h);
        RectF win = rahmen.window(w, h);
        float rad = rahmen.radius(w, h);
        c.save();
        if (rad > 0) { Path cp = new Path(); cp.addRoundRect(win, rad, rad, Path.Direction.CW); c.clipPath(cp); }
        else c.clipRect(win);
        if (b == null) { if (cells.isEmpty()) Bild0.placeholder(c, win); else c.drawColor(Color.WHITE); }
        else {
            if (fit) {
                c.drawColor(Color.WHITE);
                c.drawImage(b, matrix(b, win, .5f, .5f, 1f, false), 90 / 255f);
            }
            c.drawImage(b, matrix(b, win, cx, cy, zoom, fit), 1f);
        }
        if (!cells.isEmpty()) collage(c, win, b);
        c.restore();
        rahmen.front(c, w, h, text, capFont, capColor, capScale);
        Rahmen.ovFrame = 0;
        if (withLayers) for (TextEbene t : layers) t.draw(c, w, h);
        c.restore();
    }

    static RectF cellRect(RectF win, Zelle z, float gp) {
        float l = win.left + z.x * win.width(), t = win.top + z.y * win.height();
        float r = win.left + (z.x + z.w) * win.width(), bt = win.top + (z.y + z.h) * win.height();
        l += z.x <= 0.001f ? gp : gp / 2; t += z.y <= 0.001f ? gp : gp / 2;
        r -= z.x + z.w >= 0.999f ? gp : gp / 2; bt -= z.y + z.h >= 0.999f ? gp : gp / 2;
        return new RectF(l, t, r, bt);
    }

    void collage(Canvas c, RectF win, BufferedImage bg) {
        float gp = gap * Math.min(win.width(), win.height());
        if (gapColor != 0) { Paint g = new Paint(); g.setColor(gapColor); c.drawRect(win, g); }
        for (Zelle z : cells) {
            RectF r = cellRect(win, z, gp);
            BufferedImage cb = z.id >= 0 ? PICS.get(z.id) : null;
            c.save();
            c.clipRect(r);
            if (cb != null) c.drawImage(cb, matrix(cb, r, z.cx, z.cy, z.zoom, false), 1f);
            else if (gapColor != 0) {
                if (bg != null) c.drawImage(bg, matrix(bg, win, cx, cy, zoom, fit), 1f);
                else c.drawColor(Color.WHITE);
            }
            c.restore();
        }
    }

    /** Fertiges Bild (RGB); forPrinter = Hochformat, wie der Drucker es braucht. */
    BufferedImage render(BufferedImage full, int pw, int ph, boolean forPrinter) {
        int w = landscape ? ph : pw, h = landscape ? pw : ph;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, w, h);
        compose(new Canvas(g), w, h, full, true);
        g.dispose();
        if (landscape && forPrinter) {
            BufferedImage rot = new BufferedImage(h, w, BufferedImage.TYPE_INT_RGB);
            Graphics2D r = rot.createGraphics();
            r.translate(h, 0);
            r.rotate(Math.PI / 2);
            r.drawImage(out, 0, 0, null);
            r.dispose();
            out = rot;
        }
        return out;
    }

    /** Ohne Gesichtserkennung am PC: Hochformat etwas oberhalb der Mitte, sonst mittig. */
    static float[] autoCrop(BufferedImage b) {
        if (b == null) return new float[]{0, .5f, .5f};
        return new float[]{0, .5f, b.getHeight() > b.getWidth() ? 0.42f : 0.5f};
    }

    /** Platzhalter-Landschaft (wie Bild.placeholder). */
    static final class Bild0 {
        static void placeholder(Canvas c, RectF win) {
            Paint g = new Paint();
            g.setShader(new android.graphics.LinearGradient(0, win.top, 0, win.bottom, 0xFF8EC5E8, 0xFFF3D9A4, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(win, g);
            Paint hill = new Paint(Paint.ANTI_ALIAS_FLAG);
            hill.setColor(0xFF6FA36B);
            c.drawCircle(win.left + win.width() * 0.3f, win.bottom + win.height() * 0.25f, win.width() * 0.55f, hill);
            hill.setColor(0xFFF6C34A);
            c.drawCircle(win.right - win.width() * 0.25f, win.top + win.height() * 0.28f, win.width() * 0.1f, hill);
        }
    }
}
