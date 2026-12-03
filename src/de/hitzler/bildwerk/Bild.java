package de.hitzler.bildwerk;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.media.FaceDetector;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Zustand eines Druckbilds (aus der Oberfläche) und das Zusammensetzen von Papier, Foto, Rahmen und Texten. */
final class Bild {
    Rahmen rahmen = Rahmen.ALLE[0];
    String text = "";
    int capFont = -1, capColor = 0;
    float capScale = 1f;
    int frameColor;   // 0 = Farbe des Rahmens
    float zoom = 1f, cx = 0.5f, cy = 0.5f;
    boolean fit, landscape;
    final List<TextEbene> layers = new ArrayList<>();

    /** Collage: Fotos der Felder (id → Bild), von MainActivity befüllt. */
    static final java.util.Map<Integer, Bitmap> PICS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Ein Feld der Collage: Lage als Anteil des Fotofensters, eigenes Foto mit Ausschnitt. */
    static final class Zelle { float x, y, w, h, zoom = 1, cx = .5f, cy = .5f; int id = -1; }
    final List<Zelle> cells = new ArrayList<>();
    float gap;      // Fugenbreite als Anteil der kürzeren Fensterseite
    int gapColor;   // 0 = durchsichtig (Hintergrundbild scheint durch)

    static Bild from(JSONObject o) {
        Bild b = new Bild();
        b.rahmen = Rahmen.byKind(o.optInt("kind", 0));
        b.text = o.optString("text", "");
        b.capFont = o.optInt("capFont", -1);
        b.capScale = (float) o.optDouble("capScale", 1);
        b.frameColor = (int) o.optLong("frameColor", 0);
        b.capColor = (int) o.optLong("capColor", 0);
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

    static float scaleFor(Bitmap b, float ww, float wh, float zoom, boolean fit) {
        float sx = ww / b.getWidth(), sy = wh / b.getHeight();
        return (fit ? Math.min(sx, sy) : Math.max(sx, sy)) * zoom;
    }

    static Matrix matrix(Bitmap b, RectF win, float cx, float cy, float zoom, boolean fit) {
        float s = scaleFor(b, win.width(), win.height(), zoom, fit);
        Matrix m = new Matrix();
        m.postTranslate(-cx * b.getWidth(), -cy * b.getHeight());
        m.postScale(s, s);
        m.postTranslate(win.centerX(), win.centerY());
        return m;
    }

    /** Papier (w × h) mit Rahmen-Hintergrund, Foto, Rahmen-Vordergrund und Texten. */
    void compose(Canvas c, float w, float h, Bitmap b, boolean withLayers) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.save();
        c.clipRect(0, 0, w, h);
        Rahmen.ovFrame = frameColor;
        rahmen.back(c, w, h);
        RectF win = rahmen.window(w, h);
        float rad = rahmen.radius(w, h);
        c.save();
        if (rad > 0) { Path cp = new Path(); cp.addRoundRect(win, rad, rad, Path.Direction.CW); c.clipPath(cp); }
        else c.clipRect(win);
        if (b == null) { if (cells.isEmpty()) placeholder(c, win); else c.drawColor(Color.WHITE); }
        else {
            if (fit) {
                Paint soft = new Paint(paint);
                soft.setAlpha(90);
                c.drawColor(Color.WHITE);
                c.drawBitmap(b, matrix(b, win, .5f, .5f, 1f, false), soft);
            }
            c.drawBitmap(b, matrix(b, win, cx, cy, zoom, fit), paint);
        }
        if (!cells.isEmpty()) collage(c, win, b, paint);
        c.restore();
        rahmen.front(c, w, h, text, capFont, capColor, capScale);
        Rahmen.ovFrame = 0;
        if (withLayers) for (TextEbene t : layers) t.draw(c, w, h);
        c.restore();
    }

    /** Feld-Rechteck mit Fuge: außen volle, innen halbe Fugenbreite. */
    static RectF cellRect(RectF win, Zelle z, float gp) {
        float l = win.left + z.x * win.width(), t = win.top + z.y * win.height();
        float r = win.left + (z.x + z.w) * win.width(), bt = win.top + (z.y + z.h) * win.height();
        l += z.x <= 0.001f ? gp : gp / 2; t += z.y <= 0.001f ? gp : gp / 2;
        r -= z.x + z.w >= 0.999f ? gp : gp / 2; bt -= z.y + z.h >= 0.999f ? gp : gp / 2;
        return new RectF(l, t, r, bt);
    }

    void collage(Canvas c, RectF win, Bitmap bg, Paint paint) {
        float gp = gap * Math.min(win.width(), win.height());
        if (gapColor != 0) { Paint g = new Paint(); g.setColor(gapColor); c.drawRect(win, g); }
        for (Zelle z : cells) {
            RectF r = cellRect(win, z, gp);
            Bitmap cb = z.id >= 0 ? PICS.get(z.id) : null;
            c.save();
            c.clipRect(r);
            if (cb != null) c.drawBitmap(cb, matrix(cb, r, z.cx, z.cy, z.zoom, false), paint);
            else if (gapColor != 0) {
                if (bg != null) c.drawBitmap(bg, matrix(bg, win, cx, cy, zoom, fit), paint);
                else c.drawColor(Color.WHITE);
            }
            c.restore();
        }
    }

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

    /** Fertiges Bild; forPrinter = Hochformat, wie der Drucker es braucht. */
    Bitmap render(Bitmap full, int pw, int ph, boolean forPrinter) {
        int w = landscape ? ph : pw, h = landscape ? pw : ph;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Color.WHITE);
        compose(c, w, h, full, true);
        if (landscape && forPrinter) {
            Matrix r = new Matrix();
            r.postRotate(90);
            Bitmap rot = Bitmap.createBitmap(out, 0, 0, w, h, r, true);
            out.recycle();
            out = rot;
        }
        return out;
    }

    /** Automatischer Ausschnitt: Gesichter suchen und mittig setzen. Liefert {anzahl, cx, cy}. */
    static float[] autoCrop(Bitmap bmp) {
        float cx = .5f, cy = .5f;
        int found = 0;
        if (bmp == null) return new float[]{0, cx, cy};
        try {
            float f = Math.min(1f, 640f / Math.max(bmp.getWidth(), bmp.getHeight()));
            int w = Math.max(2, Math.round(bmp.getWidth() * f) & ~1), h = Math.max(2, Math.round(bmp.getHeight() * f));
            Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
            new Canvas(small).drawBitmap(bmp, null, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
            FaceDetector.Face[] faces = new FaceDetector.Face[8];
            found = new FaceDetector(w, h, faces.length).findFaces(small, faces);
            small.recycle();
            if (found > 0) {
                float minX = 1, minY = 1, maxX = 0, maxY = 0;
                PointF mid = new PointF();
                for (int i = 0; i < found; i++) {
                    faces[i].getMidPoint(mid);
                    float ed = faces[i].eyesDistance();
                    minX = Math.min(minX, (mid.x - ed * 1.5f) / w); maxX = Math.max(maxX, (mid.x + ed * 1.5f) / w);
                    minY = Math.min(minY, (mid.y - ed * 1.6f) / h); maxY = Math.max(maxY, (mid.y + ed * 2.4f) / h);
                }
                cx = (minX + maxX) / 2f;
                cy = (minY + maxY) / 2f + 0.04f;
            } else cy = bmp.getHeight() > bmp.getWidth() ? 0.42f : 0.5f;
        } catch (Throwable t) { found = 0; }
        return new float[]{found, cx, cy};
    }
}
