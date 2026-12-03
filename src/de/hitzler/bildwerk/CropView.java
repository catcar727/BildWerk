package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.media.FaceDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/** Vorschau im Papierformat mit Rahmen: Bild verschieben (ziehen), zoomen (zwei Finger), automatisch zuschneiden. */
final class CropView extends View {
    Bitmap bmp;
    float aspect = 1800f / 1200f; // Höhe/Breite des Papiers (Hochformat)
    boolean landscape = false;
    boolean fit = false;           // true = ganzes Bild zeigen statt Fenster füllen
    Rahmen rahmen = Rahmen.ALLE[0];
    String text = "";
    int capFont = -1, capColor = 0;
    final java.util.List<TextEbene> layers = new java.util.ArrayList<>();
    TextEbene drag;
    boolean dragMoved;
    float downX, downY;
    interface LayerTap { void on(TextEbene t); }
    LayerTap onLayerTap;
    Runnable onCaptionTap;
    float zoom = 1f, cx = 0.5f, cy = 0.5f; // Bildmitte des Ausschnitts (0..1)
    final RectF paper = new RectF();
    final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    final ScaleGestureDetector sg;
    float lx, ly;
    Runnable onEmptyTap, onChanged;

    CropView(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(0x55D4AF37);
        line.setStrokeWidth(Ui.dp(c, 1f));
        sg = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                if (drag != null) {
                    drag.size = Math.max(3f, Math.min(45f, drag.size * d.getScaleFactor()));
                    dragMoved = true;
                    invalidate();
                    return true;
                }
                zoom = Math.max(fit ? 0.5f : 1f, Math.min(6f, zoom * d.getScaleFactor()));
                clamp(); invalidate();
                return true;
            }
        });
    }

    void setBitmap(Bitmap b) {
        bmp = b; zoom = 1f; cx = 0.5f; cy = 0.5f;
        if (b != null) landscape = b.getWidth() > b.getHeight();
        requestLayout(); invalidate();
    }

    float paperRatio() { return landscape ? aspect : 1f / aspect; }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int maxH = Math.round(getResources().getDisplayMetrics().heightPixels * 0.5f);
        int h = Math.min(maxH, Math.round(w / paperRatio()) + Ui.dp(getContext(), 16));
        setMeasuredDimension(w, h);
    }

    void layoutPaper() {
        float pad = Ui.dp(getContext(), 8);
        float aw = getWidth() - 2 * pad, ah = getHeight() - 2 * pad, r = paperRatio();
        float fw = aw, fh = aw / r;
        if (fh > ah) { fh = ah; fw = ah * r; }
        float l = (getWidth() - fw) / 2f, t = (getHeight() - fh) / 2f;
        paper.set(l, t, l + fw, t + fh);
    }

    RectF windowIn(RectF pap) {
        RectF w = rahmen.window(pap.width(), pap.height());
        w.offset(pap.left, pap.top);
        return w;
    }

    static float scaleFor(Bitmap b, float ww, float wh, float zoom, boolean fit) {
        float sx = ww / b.getWidth(), sy = wh / b.getHeight();
        return (fit ? Math.min(sx, sy) : Math.max(sx, sy)) * zoom;
    }

    void clamp() {
        if (bmp == null || paper.width() <= 0) return;
        RectF win = windowIn(paper);
        float s = scaleFor(bmp, win.width(), win.height(), zoom, fit);
        float halfW = win.width() / 2f / s / bmp.getWidth(), halfH = win.height() / 2f / s / bmp.getHeight();
        cx = halfW >= 0.5f ? 0.5f : Math.max(halfW, Math.min(1 - halfW, cx));
        cy = halfH >= 0.5f ? 0.5f : Math.max(halfH, Math.min(1 - halfH, cy));
    }

    /** Zeichnet Papier, Rahmen und Foto in das Rechteck pap. */
    static void compose(Canvas c, RectF pap, Bitmap b, Rahmen rahmen, String text, float cx, float cy, float zoom, boolean fit) {
        compose(c, pap, b, rahmen, text, cx, cy, zoom, fit, -1, 0, null);
    }

    static void compose(Canvas c, RectF pap, Bitmap b, Rahmen rahmen, String text, float cx, float cy, float zoom, boolean fit,
                        int capFont, int capColor, java.util.List<TextEbene> layers) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.save();
        c.translate(pap.left, pap.top);
        c.clipRect(0, 0, pap.width(), pap.height());
        rahmen.back(c, pap.width(), pap.height());
        RectF win = rahmen.window(pap.width(), pap.height());
        float rad = rahmen.radius(pap.width(), pap.height());
        c.save();
        if (rad > 0) { Path cp = new Path(); cp.addRoundRect(win, rad, rad, Path.Direction.CW); c.clipPath(cp); }
        else c.clipRect(win);
        if (b == null) {
            Paint g = new Paint();
            g.setShader(new android.graphics.LinearGradient(0, win.top, 0, win.bottom, 0xFF8EC5E8, 0xFFF3D9A4, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(win, g);
            Paint hill = new Paint(Paint.ANTI_ALIAS_FLAG);
            hill.setColor(0xFF6FA36B);
            c.drawCircle(win.left + win.width() * 0.3f, win.bottom + win.height() * 0.25f, win.width() * 0.55f, hill);
            hill.setColor(0xFFF6C34A);
            c.drawCircle(win.right - win.width() * 0.25f, win.top + win.height() * 0.28f, win.width() * 0.1f, hill);
        } else {
            if (fit) {
                // weicher Hintergrund: Bild füllend, abgedunkelt
                Paint soft = new Paint(paint);
                soft.setAlpha(90);
                c.drawColor(Color.WHITE);
                c.drawBitmap(b, matrix(b, win, 0.5f, 0.5f, 1f, false), soft);
            }
            c.drawBitmap(b, matrix(b, win, cx, cy, zoom, fit), paint);
        }
        c.restore();
        rahmen.front(c, pap.width(), pap.height(), text, capFont, capColor);
        if (layers != null) for (TextEbene t : layers) {
            RectF box = t.draw(c, pap.width(), pap.height());
            float pad = Math.min(pap.width(), pap.height()) * 0.03f;
            t.hit.set(box.left + pap.left - pad, box.top + pap.top - pad, box.right + pap.left + pad, box.bottom + pap.top + pad);
        }
        c.restore();
    }

    static Matrix matrix(Bitmap b, RectF win, float cx, float cy, float zoom, boolean fit) {
        float s = scaleFor(b, win.width(), win.height(), zoom, fit);
        Matrix m = new Matrix();
        m.postTranslate(-cx * b.getWidth(), -cy * b.getHeight());
        m.postScale(s, s);
        m.postTranslate(win.centerX(), win.centerY());
        return m;
    }

    @Override protected void onDraw(Canvas c) {
        layoutPaper();
        clamp();
        if (bmp == null) {
            Paint bg = new Paint();
            bg.setColor(0xFF1D1912);
            float r = Ui.dp(getContext(), 14);
            c.drawRoundRect(paper, r, r, bg);
            Paint gl = new Paint(line);
            gl.setColor(Ui.GOLD);
            c.drawRoundRect(paper, r, r, gl);
            return;
        }
        compose(c, paper, bmp, rahmen, text, cx, cy, zoom, fit, capFont, capColor, layers);
        c.drawRect(paper, line);
        if (drag != null) {
            Paint sel = new Paint(Paint.ANTI_ALIAS_FLAG);
            sel.setStyle(Paint.Style.STROKE); sel.setColor(Ui.GOLD); sel.setStrokeWidth(Ui.dp(getContext(), 1.5f));
            sel.setPathEffect(new android.graphics.DashPathEffect(new float[]{Ui.dp(getContext(), 5), Ui.dp(getContext(), 4)}, 0));
            c.drawRoundRect(drag.hit, Ui.dp(getContext(), 6), Ui.dp(getContext(), 6), sel);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (bmp == null) {
            if (e.getAction() == MotionEvent.ACTION_UP && onEmptyTap != null) onEmptyTap.run();
            return true;
        }
        getParent().requestDisallowInterceptTouchEvent(true);
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            drag = null; dragMoved = false; downX = e.getX(); downY = e.getY();
            for (int i = layers.size() - 1; i >= 0; i--) if (layers.get(i).hit.contains(e.getX(), e.getY())) { drag = layers.get(i); break; }
            if (drag != null) invalidate();
        }
        sg.onTouchEvent(e);
        if (drag != null) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: lx = e.getX(); ly = e.getY(); break;
                case MotionEvent.ACTION_POINTER_UP: case MotionEvent.ACTION_POINTER_DOWN: lx = e.getX(0); ly = e.getY(0); break;
                case MotionEvent.ACTION_MOVE:
                    if (!sg.isInProgress() && e.getPointerCount() == 1) {
                        if (Math.abs(e.getX() - downX) + Math.abs(e.getY() - downY) > Ui.dp(getContext(), 6)) dragMoved = true;
                        drag.x = Math.max(0f, Math.min(1f, drag.x + (e.getX() - lx) / paper.width()));
                        drag.y = Math.max(0f, Math.min(1f, drag.y + (e.getY() - ly) / paper.height()));
                        lx = e.getX(); ly = e.getY();
                        invalidate();
                    }
                    break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    TextEbene t = drag;
                    boolean tap = !dragMoved && e.getActionMasked() == MotionEvent.ACTION_UP;
                    drag = null;
                    invalidate();
                    if (tap && onLayerTap != null) onLayerTap.on(t);
                    break;
            }
            return true;
        }
        if (e.getActionMasked() == MotionEvent.ACTION_UP && rahmen.hasText() && onCaptionTap != null
                && Math.abs(e.getX() - downX) + Math.abs(e.getY() - downY) < Ui.dp(getContext(), 6)) {
            RectF win = windowIn(paper);
            if (paper.contains(e.getX(), e.getY()) && !win.contains(e.getX(), e.getY())) { onCaptionTap.run(); return true; }
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: lx = e.getX(); ly = e.getY(); break;
            case MotionEvent.ACTION_POINTER_UP: case MotionEvent.ACTION_POINTER_DOWN:
                lx = e.getX(0); ly = e.getY(0); break;
            case MotionEvent.ACTION_MOVE:
                if (!sg.isInProgress() && e.getPointerCount() == 1) {
                    RectF win = windowIn(paper);
                    float s = scaleFor(bmp, win.width(), win.height(), zoom, fit);
                    cx -= (e.getX() - lx) / s / bmp.getWidth();
                    cy -= (e.getY() - ly) / s / bmp.getHeight();
                    lx = e.getX(); ly = e.getY();
                    clamp(); invalidate();
                }
                break;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false);
                if (onChanged != null) onChanged.run();
                break;
        }
        return true;
    }

    /** Automatischer Zuschnitt: Gesichter suchen und den Ausschnitt darauf ausrichten. Gibt die Anzahl Gesichter zurück. */
    int autoCrop() {
        fit = false; zoom = 1f; cx = 0.5f; cy = 0.5f;
        if (bmp == null) return 0;
        int found = 0;
        try {
            int max = 640;
            float f = Math.min(1f, max / (float) Math.max(bmp.getWidth(), bmp.getHeight()));
            int w = Math.max(2, Math.round(bmp.getWidth() * f) & ~1), h = Math.max(2, Math.round(bmp.getHeight() * f));
            Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
            Canvas c = new Canvas(small);
            c.drawBitmap(bmp, null, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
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
                // Gesichter leicht oberhalb der Mitte (wirkt natürlicher)
                cy = (minY + maxY) / 2f + 0.04f;
            } else {
                // ohne Gesichter: bei Hochkant-Motiven etwas nach oben (Köpfe, Himmel)
                cy = bmp.getHeight() > bmp.getWidth() ? 0.42f : 0.5f;
            }
        } catch (Throwable t) { found = 0; }
        clamp();
        invalidate();
        return found;
    }

    /** Fertiges Druckbild im Hochformat (Pixel des Druckers). */
    Bitmap render(Bitmap full, int pw, int ph) { return render(full, pw, ph, true); }

    /** forPrinter = true: immer Hochformat (wie der Drucker es braucht); false: so, wie es angezeigt wird. */
    Bitmap render(Bitmap full, int pw, int ph, boolean forPrinter) {
        int w = landscape ? ph : pw, h = landscape ? pw : ph;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Color.WHITE);
        compose(c, new RectF(0, 0, w, h), full != null ? full : bmp, rahmen, text, cx, cy, zoom, fit, capFont, capColor, layers);
        if (landscape && forPrinter) {
            Matrix r = new Matrix();
            r.postRotate(90);
            Bitmap rot = Bitmap.createBitmap(out, 0, 0, w, h, r, true);
            out.recycle();
            out = rot;
        }
        postInvalidate();
        return out;
    }
}
