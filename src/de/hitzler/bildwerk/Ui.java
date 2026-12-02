package de.hitzler.bildwerk;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kleine Helfer für den Ruhepol-Look. */
final class Ui {
    static final int BG = 0xFF0A0806;
    static final int BG_TOP = 0xFF14110A;
    static final int CARD = 0xFF15120C;
    static final int CARD2 = 0xFF1D1912;
    static final int GOLD = 0xFFD4AF37;
    static final int GOLD_DIM = 0x33D4AF37;
    static final int TEXT = 0xFFF1EBDD;
    static final int MUTED = 0xFF8F8775;
    static final int LINE = 0x1FD4AF37;
    static final int DANGER = 0xFFD9775A;

    static Typeface REG, SEMI, XBOLD;

    static void init(Context c) {
        if (REG != null) return;
        try {
            REG = Typeface.createFromAsset(c.getAssets(), "fonts/manrope_regular.ttf");
            SEMI = Typeface.createFromAsset(c.getAssets(), "fonts/manrope_semibold.ttf");
            XBOLD = Typeface.createFromAsset(c.getAssets(), "fonts/manrope_extrabold.ttf");
        } catch (Exception e) {
            REG = Typeface.SANS_SERIF;
            SEMI = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
            XBOLD = SEMI;
        }
    }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(true);
        return t;
    }

    static GradientDrawable round(int color, float radiusPx, int stroke, int strokeW) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        if (strokeW > 0) g.setStroke(strokeW, stroke);
        return g;
    }

    static void ripple(View v, GradientDrawable bg) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33D4AF37), bg, null));
        v.setClickable(true);
        v.setFocusable(true);
    }

    static GradientDrawable pageBg() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{BG_TOP, BG, 0xFF050505});
        return g;
    }

    /** Pillen-Button. primary = goldgefüllt. */
    static TextView button(Context c, String s, boolean primary) {
        TextView b = text(c, s, 15, primary ? 0xFF14110A : GOLD, SEMI);
        b.setGravity(Gravity.CENTER);
        int ph = dp(c, 20), pv = dp(c, 13);
        b.setPadding(ph, pv, ph, pv);
        ripple(b, primary ? round(GOLD, dp(c, 26), 0, 0) : round(0x00000000, dp(c, 26), 0x66D4AF37, dp(c, 1)));
        return b;
    }

    static TextView chip(Context c, String s) {
        TextView t = text(c, s, 13, MUTED, SEMI);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setGravity(Gravity.CENTER);
        setChip(c, t, false);
        return t;
    }

    static void setChip(Context c, TextView t, boolean on) {
        t.setTextColor(on ? 0xFF14110A : MUTED);
        ripple(t, on ? round(GOLD, dp(c, 18), 0, 0) : round(CARD2, dp(c, 18), LINE, dp(c, 1)));
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        l.setBackground(round(CARD, dp(c, 20), LINE, dp(c, 1)));
        return l;
    }

    static EditText input(Context c, String hint, boolean multi) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFF5F584A);
        e.setTextColor(TEXT);
        e.setTypeface(REG);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        int p = dp(c, 14);
        e.setPadding(p + dp(c, 2), p, p, p);
        e.setBackground(round(CARD2, dp(c, 16), LINE, dp(c, 1)));
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(5);
            e.setGravity(Gravity.TOP | Gravity.START);
        } else {
            e.setSingleLine(true);
        }
        return e;
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lpm(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static String size(long b) {
        if (b < 1024) return b + " B";
        double k = b / 1024.0;
        if (k < 1024) return String.format(java.util.Locale.GERMANY, "%.0f KB", k);
        double m = k / 1024.0;
        if (m < 1024) return String.format(java.util.Locale.GERMANY, m < 10 ? "%.1f MB" : "%.0f MB", m);
        return String.format(java.util.Locale.GERMANY, "%.2f GB", m / 1024.0);
    }

    /** Einfache Linien-Icons für Leiste und Buttons. */
    static final class Glyph extends View {
        static final int APPS = 0, ARCHIVE = 1, SETTINGS = 2, FEEDBACK = 3, DOWNLOAD = 4, SHARE = 5, CHECK = 6, TRASH = 7, INFO = 8, PHOTO = 9, PRINTER = 10;
        final int type;
        int color = MUTED;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final RectF r = new RectF();

        Glyph(Context c, int type) {
            super(c);
            this.type = type;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        void setColor(int c) { color = c; invalidate(); }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h), u = s / 24f;
            cv.save();
            cv.translate((w - s) / 2f, (h - s) / 2f);
            p.setColor(color);
            p.setStrokeWidth(1.8f * u);
            path.reset();
            switch (type) {
                case APPS:
                    for (int i = 0; i < 4; i++) {
                        float x = (i % 2 == 0) ? 4 : 13.5f, y = (i < 2) ? 4 : 13.5f;
                        r.set(x * u, y * u, (x + 6.5f) * u, (y + 6.5f) * u);
                        cv.drawRoundRect(r, 2 * u, 2 * u, p);
                    }
                    break;
                case ARCHIVE:
                    r.set(3.5f * u, 4.5f * u, 20.5f * u, 9 * u); cv.drawRoundRect(r, 1.5f * u, 1.5f * u, p);
                    r.set(5 * u, 9 * u, 19 * u, 19.5f * u); cv.drawRoundRect(r, 2 * u, 2 * u, p);
                    cv.drawLine(10 * u, 13 * u, 14 * u, 13 * u, p);
                    break;
                case SETTINGS:
                    cv.drawCircle(12 * u, 12 * u, 3.2f * u, p);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        float x1 = 12 + (float) Math.cos(a) * 6.3f, y1 = 12 + (float) Math.sin(a) * 6.3f;
                        float x2 = 12 + (float) Math.cos(a) * 8.6f, y2 = 12 + (float) Math.sin(a) * 8.6f;
                        cv.drawLine(x1 * u, y1 * u, x2 * u, y2 * u, p);
                    }
                    cv.drawCircle(12 * u, 12 * u, 6.3f * u, p);
                    break;
                case FEEDBACK:
                    path.moveTo(5 * u, 5 * u); path.lineTo(19 * u, 5 * u);
                    path.quadTo(21 * u, 5 * u, 21 * u, 7 * u); path.lineTo(21 * u, 14 * u);
                    path.quadTo(21 * u, 16 * u, 19 * u, 16 * u); path.lineTo(10 * u, 16 * u);
                    path.lineTo(6 * u, 19.5f * u); path.lineTo(6 * u, 16 * u); path.lineTo(5 * u, 16 * u);
                    path.quadTo(3 * u, 16 * u, 3 * u, 14 * u); path.lineTo(3 * u, 7 * u);
                    path.quadTo(3 * u, 5 * u, 5 * u, 5 * u); path.close();
                    cv.drawPath(path, p);
                    break;
                case DOWNLOAD:
                    cv.drawLine(12 * u, 4 * u, 12 * u, 15 * u, p);
                    cv.drawLine(7.5f * u, 10.5f * u, 12 * u, 15 * u, p);
                    cv.drawLine(16.5f * u, 10.5f * u, 12 * u, 15 * u, p);
                    cv.drawLine(5 * u, 19.5f * u, 19 * u, 19.5f * u, p);
                    break;
                case SHARE:
                    cv.drawCircle(17.5f * u, 6 * u, 2.5f * u, p);
                    cv.drawCircle(6.5f * u, 12 * u, 2.5f * u, p);
                    cv.drawCircle(17.5f * u, 18 * u, 2.5f * u, p);
                    cv.drawLine(8.7f * u, 10.8f * u, 15.3f * u, 7.2f * u, p);
                    cv.drawLine(8.7f * u, 13.2f * u, 15.3f * u, 16.8f * u, p);
                    break;
                case CHECK:
                    p.setStrokeWidth(2.4f * u);
                    cv.drawLine(6 * u, 12.5f * u, 10.5f * u, 17 * u, p);
                    cv.drawLine(10.5f * u, 17 * u, 18.5f * u, 7.5f * u, p);
                    break;
                case TRASH:
                    cv.drawLine(4.5f * u, 7 * u, 19.5f * u, 7 * u, p);
                    cv.drawLine(9.5f * u, 7 * u, 10 * u, 4.5f * u, p);
                    cv.drawLine(10 * u, 4.5f * u, 14 * u, 4.5f * u, p);
                    cv.drawLine(14 * u, 4.5f * u, 14.5f * u, 7 * u, p);
                    path.moveTo(6.5f * u, 7 * u); path.lineTo(7.5f * u, 19.5f * u);
                    path.lineTo(16.5f * u, 19.5f * u); path.lineTo(17.5f * u, 7 * u);
                    cv.drawPath(path, p);
                    break;
                case PHOTO:
                    r.set(3.5f * u, 5 * u, 20.5f * u, 19 * u); cv.drawRoundRect(r, 2.5f * u, 2.5f * u, p);
                    path.moveTo(5.5f * u, 17 * u); path.lineTo(10 * u, 11.5f * u); path.lineTo(13 * u, 14.5f * u);
                    path.lineTo(15 * u, 12.5f * u); path.lineTo(18.5f * u, 17 * u);
                    cv.drawPath(path, p);
                    cv.drawCircle(15.5f * u, 8.8f * u, 1.4f * u, p);
                    break;
                case PRINTER:
                    r.set(3.5f * u, 9 * u, 20.5f * u, 16.5f * u); cv.drawRoundRect(r, 2 * u, 2 * u, p);
                    cv.drawLine(7 * u, 9 * u, 7 * u, 4.5f * u, p); cv.drawLine(7 * u, 4.5f * u, 17 * u, 4.5f * u, p); cv.drawLine(17 * u, 4.5f * u, 17 * u, 9 * u, p);
                    r.set(7 * u, 13.5f * u, 17 * u, 20 * u); cv.drawRect(r, p);
                    break;
                case INFO:
                    cv.drawCircle(12 * u, 12 * u, 8.5f * u, p);
                    cv.drawLine(12 * u, 11 * u, 12 * u, 16.5f * u, p);
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(12 * u, 7.8f * u, 1.2f * u, p);
                    p.setStyle(Paint.Style.STROKE);
                    break;
            }
            cv.restore();
        }
    }

    static int alpha(int color, int a) { return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color)); }
}
