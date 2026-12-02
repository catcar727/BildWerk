package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/** Vorschau im Papierformat: Bild verschieben (ziehen) und zoomen (zwei Finger). */
final class CropView extends View {
    Bitmap bmp;
    float aspect = 1800f / 1200f; // Höhe/Breite des Rahmens (Hochformat)
    boolean landscape = false;
    boolean border = false;
    float zoom = 1f, cx = 0.5f, cy = 0.5f; // Mittelpunkt im Bild (0..1)
    final RectF frame = new RectF();
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    final ScaleGestureDetector sg;
    float lx, ly;
    Runnable onEmptyTap;

    CropView(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(Ui.GOLD);
        line.setStrokeWidth(Ui.dp(c, 1.5f));
        sg = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoom = Math.max(1f, Math.min(6f, zoom * d.getScaleFactor()));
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

    /** Rahmenverhältnis Breite/Höhe, wie er angezeigt wird. */
    float frameRatio() { return landscape ? aspect : 1f / aspect; }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int maxH = MeasureSpec.getMode(hSpec) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(hSpec);
        int h = Math.min(maxH, Math.round(w / frameRatio()) + Ui.dp(getContext(), 16));
        setMeasuredDimension(w, h);
    }

    void layoutFrame() {
        float pad = Ui.dp(getContext(), 8);
        float aw = getWidth() - 2 * pad, ah = getHeight() - 2 * pad, r = frameRatio();
        float fw = aw, fh = aw / r;
        if (fh > ah) { fh = ah; fw = ah * r; }
        float l = (getWidth() - fw) / 2f, t = (getHeight() - fh) / 2f;
        frame.set(l, t, l + fw, t + fh);
    }

    /** Skalierung Bild → Rahmen, sodass der Rahmen bei zoom = 1 gefüllt ist. */
    float baseScale(float fw, float fh) {
        return Math.max(fw / bmp.getWidth(), fh / bmp.getHeight());
    }

    void clamp() {
        if (bmp == null || frame.width() <= 0) return;
        float s = baseScale(frame.width(), frame.height()) * zoom;
        float halfW = frame.width() / 2f / s / bmp.getWidth(), halfH = frame.height() / 2f / s / bmp.getHeight();
        cx = Math.max(halfW, Math.min(1 - halfW, cx));
        cy = Math.max(halfH, Math.min(1 - halfH, cy));
    }

    Matrix matrixFor(float fl, float ft, float fw, float fh) {
        float s = baseScale(fw, fh) * zoom;
        Matrix m = new Matrix();
        m.postTranslate(-cx * bmp.getWidth(), -cy * bmp.getHeight());
        m.postScale(s, s);
        m.postTranslate(fl + fw / 2f, ft + fh / 2f);
        return m;
    }

    @Override protected void onDraw(Canvas c) {
        layoutFrame();
        clamp();
        Paint bg = new Paint();
        bg.setColor(0xFF1D1912);
        if (bmp == null) {
            c.drawRoundRect(frame, Ui.dp(getContext(), 14), Ui.dp(getContext(), 14), bg);
            c.drawRoundRect(frame, Ui.dp(getContext(), 14), Ui.dp(getContext(), 14), line);
            return;
        }
        Paint white = new Paint();
        white.setColor(Color.WHITE);
        c.drawRect(frame, white);
        RectF inner = innerRect(frame);
        c.save();
        c.clipRect(inner);
        c.drawBitmap(bmp, matrixFor(inner.left, inner.top, inner.width(), inner.height()), paint);
        c.restore();
        c.drawRect(frame, line);
    }

    RectF innerRect(RectF f) {
        if (!border) return new RectF(f);
        float m = Math.min(f.width(), f.height()) * 0.05f;
        return new RectF(f.left + m, f.top + m, f.right - m, f.bottom - m);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (bmp == null) {
            if (e.getAction() == MotionEvent.ACTION_UP && onEmptyTap != null) onEmptyTap.run();
            return true;
        }
        getParent().requestDisallowInterceptTouchEvent(true);
        sg.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: lx = e.getX(); ly = e.getY(); break;
            case MotionEvent.ACTION_POINTER_UP: case MotionEvent.ACTION_POINTER_DOWN:
                lx = e.getX(0); ly = e.getY(0); break;
            case MotionEvent.ACTION_MOVE:
                if (!sg.isInProgress() && e.getPointerCount() == 1) {
                    float s = baseScale(frame.width(), frame.height()) * zoom;
                    cx -= (e.getX() - lx) / s / bmp.getWidth();
                    cy -= (e.getY() - ly) / s / bmp.getHeight();
                    lx = e.getX(); ly = e.getY();
                    clamp(); invalidate();
                }
                break;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                getParent().requestDisallowInterceptTouchEvent(false); break;
        }
        return true;
    }

    /** Fertiges Druckbild im Hochformat (Breite × Höhe in Pixeln des Druckers). */
    Bitmap render(Bitmap full, int pw, int ph) {
        int w = landscape ? ph : pw, h = landscape ? pw : ph;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Color.WHITE);
        RectF inner = innerRect(new RectF(0, 0, w, h));
        Bitmap src = full != null ? full : bmp;
        // gleiche Ausschnittsposition, aber mit dem Bild in voller Auflösung
        Bitmap keep = bmp;
        bmp = src;
        c.save();
        c.clipRect(inner);
        c.drawBitmap(src, matrixFor(inner.left, inner.top, inner.width(), inner.height()), paint);
        c.restore();
        bmp = keep;
        if (landscape) {
            Matrix r = new Matrix();
            r.postRotate(90);
            Bitmap rot = Bitmap.createBitmap(out, 0, 0, w, h, r, true);
            out.recycle();
            out = rot;
        }
        return out;
    }
}
