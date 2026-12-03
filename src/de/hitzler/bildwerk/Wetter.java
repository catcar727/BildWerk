package de.hitzler.bildwerk;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Wetter zum Aufnahmezeitpunkt – Daten von Open-Meteo (Archiv ab 1940, frei für private Nutzung). */
final class Wetter {
    static final class Info {
        String ort = "";
        LocalDateTime zeit;
        double lat, lon;
        double temp = Double.NaN, wind = Double.NaN;
        int code = -1, feuchte = -1;
        boolean ok;

        boolean tag() { int h = zeit == null ? 12 : zeit.getHour(); return h >= 7 && h < 20; }
    }

    static final class Ort { String name, detail; double lat, lon; }

    // ------------------------------------------------------------------ Fotodaten

    /** Liest Aufnahmezeit und GPS aus den EXIF-Daten. Rückgabe: {lat, lon} oder null; zeit[0] wird gesetzt. */
    static double[] exif(InputStream in, LocalDateTime[] zeit) throws IOException {
        android.media.ExifInterface ex = new android.media.ExifInterface(in);
        String dt = ex.getAttribute(android.media.ExifInterface.TAG_DATETIME_ORIGINAL);
        if (dt == null) dt = ex.getAttribute(android.media.ExifInterface.TAG_DATETIME);
        if (dt != null) {
            try { zeit[0] = LocalDateTime.parse(dt.trim(), DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")); } catch (Exception ignored) { }
        }
        float[] ll = new float[2];
        if (ex.getLatLong(ll) && !(ll[0] == 0 && ll[1] == 0)) return new double[]{ll[0], ll[1]};
        return null;
    }

    // ------------------------------------------------------------------ Netz

    static String get(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10000);
        h.setReadTimeout(15000);
        h.setRequestProperty("User-Agent", "BildWerk (privat)");
        try {
            int code = h.getResponseCode();
            InputStream in = code >= 400 ? h.getErrorStream() : h.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            if (in != null) try (InputStream i = in) { byte[] buf = new byte[8192]; int n; while ((n = i.read(buf)) > 0) b.write(buf, 0, n); }
            if (code >= 400) throw new IOException("Wetterdienst meldet Fehler " + code);
            return b.toString("UTF-8");
        } finally { h.disconnect(); }
    }

    /** Stündliches Wetter am Ort zur (Orts-)Zeit. */
    static Info laden(double lat, double lon, LocalDateTime zeit) throws Exception {
        Info i = new Info();
        i.lat = lat; i.lon = lon; i.zeit = zeit;
        long tage = ChronoUnit.DAYS.between(zeit.toLocalDate(), LocalDateTime.now().toLocalDate());
        if (tage < -15) throw new Exception("Datum liegt in der Zukunft");
        String day = zeit.toLocalDate().toString();
        String q = "?latitude=" + String.format(Locale.US, "%.4f", lat) + "&longitude=" + String.format(Locale.US, "%.4f", lon)
                + "&hourly=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&start_date=" + day + "&end_date=" + day + "&timezone=auto";
        String[] urls = tage <= 80
                ? new String[]{"https://api.open-meteo.com/v1/forecast" + q, "https://archive-api.open-meteo.com/v1/archive" + q}
                : new String[]{"https://archive-api.open-meteo.com/v1/archive" + q, "https://api.open-meteo.com/v1/forecast" + q};
        Exception last = null;
        for (String u : urls) {
            try {
                JSONObject o = new JSONObject(get(u));
                JSONObject hr = o.getJSONObject("hourly");
                JSONArray t = hr.getJSONArray("time");
                String want = day + "T" + String.format(Locale.US, "%02d", zeit.getHour()) + ":00";
                int idx = -1;
                for (int k = 0; k < t.length(); k++) if (want.equals(t.optString(k))) { idx = k; break; }
                if (idx < 0) idx = Math.min(zeit.getHour(), t.length() - 1);
                JSONArray tt = hr.getJSONArray("temperature_2m");
                if (idx < 0 || tt.isNull(idx)) throw new Exception("Für diesen Tag gibt es noch keine Daten");
                i.temp = tt.getDouble(idx);
                JSONArray wc = hr.optJSONArray("weather_code");
                if (wc != null && !wc.isNull(idx)) i.code = wc.getInt(idx);
                JSONArray rh = hr.optJSONArray("relative_humidity_2m");
                if (rh != null && !rh.isNull(idx)) i.feuchte = rh.getInt(idx);
                JSONArray ws = hr.optJSONArray("wind_speed_10m");
                if (ws != null && !ws.isNull(idx)) i.wind = ws.getDouble(idx);
                i.ok = true;
                return i;
            } catch (Exception e) { last = e; }
        }
        throw last == null ? new Exception("Kein Wetter gefunden") : last;
    }

    /** Ortssuche (deutsche Namen). */
    static List<Ort> suche(String name) throws Exception {
        String u = "https://geocoding-api.open-meteo.com/v1/search?count=8&language=de&format=json&name=" + URLEncoder.encode(name, "UTF-8");
        JSONObject o = new JSONObject(get(u));
        List<Ort> out = new ArrayList<>();
        JSONArray r = o.optJSONArray("results");
        if (r != null) for (int k = 0; k < r.length(); k++) {
            JSONObject x = r.getJSONObject(k);
            Ort p = new Ort();
            p.name = x.optString("name");
            StringBuilder d = new StringBuilder();
            String a1 = x.optString("admin1", ""), c = x.optString("country", "");
            if (!a1.isEmpty()) d.append(a1);
            if (!c.isEmpty()) d.append(d.length() > 0 ? ", " : "").append(c);
            p.detail = d.toString();
            p.lat = x.optDouble("latitude");
            p.lon = x.optDouble("longitude");
            out.add(p);
        }
        return out;
    }

    /** Ortsname aus Koordinaten (Android-Geocoder). */
    @SuppressWarnings("deprecation")
    static String ortName(Context c, double lat, double lon) {
        try {
            if (!android.location.Geocoder.isPresent()) return "";
            List<android.location.Address> a = new android.location.Geocoder(c, Locale.GERMANY).getFromLocation(lat, lon, 1);
            if (a == null || a.isEmpty()) return "";
            android.location.Address ad = a.get(0);
            String n = ad.getLocality();
            if (n == null) n = ad.getSubAdminArea();
            if (n == null) n = ad.getAdminArea();
            if (n == null) n = ad.getCountryName();
            return n == null ? "" : n;
        } catch (Exception e) { return ""; }
    }

    // ------------------------------------------------------------------ Texte

    static String text(int c) {
        if (c < 0) return "Wetter";
        if (c == 0) return "Klar";
        if (c == 1) return "Überwiegend klar";
        if (c == 2) return "Teils bewölkt";
        if (c == 3) return "Bedeckt";
        if (c == 45 || c == 48) return "Nebel";
        if (c >= 51 && c <= 57) return "Nieselregen";
        if (c >= 61 && c <= 67) return "Regen";
        if (c >= 71 && c <= 77) return "Schnee";
        if (c >= 80 && c <= 82) return "Regenschauer";
        if (c == 85 || c == 86) return "Schneeschauer";
        if (c >= 95) return "Gewitter";
        return "Wetter";
    }

    static String tempText(Info w) {
        return w == null || Double.isNaN(w.temp) ? "–°" : Math.round(w.temp) + "°";
    }

    static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMANY);
    static final DateTimeFormatter DATUM_KURZ = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMANY);
    static final DateTimeFormatter WTAG = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMANY);
    static final DateTimeFormatter UHR = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMANY);

    static String fmt(Info w, DateTimeFormatter f, String leer) { return w == null || w.zeit == null ? leer : w.zeit.format(f); }

    // ------------------------------------------------------------------ Symbole

    /** Wettersymbol (gefüllt) in der Mitte cx/cy mit Radius r. */
    static void icon(Canvas c, float cx, float cy, float r, int code, boolean tag, int sunCol, int cloudCol) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        boolean sun = code <= 2 && code >= 0, cloud = code != 0, rain = (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || code >= 95,
                snow = (code >= 71 && code <= 77) || code == 85 || code == 86, fog = code == 45 || code == 48, storm = code >= 95;
        if (code < 0) { sun = true; cloud = true; }
        if (sun) {
            float sx = cloud ? cx - r * 0.3f : cx, sy = cloud ? cy - r * 0.3f : cy, sr = cloud ? r * 0.45f : r * 0.55f;
            if (tag) {
                p.setColor(sunCol);
                c.drawCircle(sx, sy, sr, p);
                s.setColor(sunCol); s.setStrokeWidth(r * 0.1f);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8;
                    c.drawLine(sx + (float) Math.cos(a) * sr * 1.3f, sy + (float) Math.sin(a) * sr * 1.3f, sx + (float) Math.cos(a) * sr * 1.65f, sy + (float) Math.sin(a) * sr * 1.65f, s);
                }
            } else {
                // Mond
                p.setColor(0xFFF1E3A6);
                Path m = new Path();
                m.addCircle(sx, sy, sr, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(sx + sr * 0.55f, sy - sr * 0.35f, sr * 0.85f, Path.Direction.CW);
                m.op(cut, Path.Op.DIFFERENCE);
                c.drawPath(m, p);
            }
        }
        if (cloud) {
            float ox = sun ? r * 0.18f : 0, oy = sun ? r * 0.12f : -r * 0.05f;
            p.setColor(cloudCol);
            RectF base = new RectF(cx - r * 0.75f + ox, cy + r * 0.0f + oy, cx + r * 0.75f + ox, cy + r * 0.45f + oy);
            c.drawRoundRect(base, r * 0.22f, r * 0.22f, p);
            c.drawCircle(cx - r * 0.3f + ox, cy + r * 0.02f + oy, r * 0.32f, p);
            c.drawCircle(cx + r * 0.15f + ox, cy - r * 0.12f + oy, r * 0.42f, p);
            if (rain || snow) {
                float y0 = cy + r * 0.62f + oy;
                for (int k = -1; k <= 1; k++) {
                    float x = cx + k * r * 0.35f + ox;
                    if (snow) { p.setColor(0xFFDDEBFA); c.drawCircle(x, y0 + r * 0.12f, r * 0.09f, p); c.drawCircle(x - r * 0.12f, y0 + r * 0.34f, r * 0.07f, p); }
                    else { s.setColor(0xFF4FA3E0); s.setStrokeWidth(r * 0.09f); c.drawLine(x, y0, x - r * 0.12f, y0 + r * 0.3f, s); }
                }
            }
            if (storm) {
                p.setColor(0xFFF6C34A);
                Path b = new Path();
                b.moveTo(cx + ox + r * 0.05f, cy + r * 0.45f + oy); b.lineTo(cx + ox - r * 0.18f, cy + r * 0.85f + oy);
                b.lineTo(cx + ox + r * 0.02f, cy + r * 0.8f + oy); b.lineTo(cx + ox - r * 0.12f, cy + r * 1.1f + oy);
                b.lineTo(cx + ox + r * 0.2f, cy + r * 0.68f + oy); b.lineTo(cx + ox, cy + r * 0.72f + oy); b.close();
                c.drawPath(b, p);
            }
            if (fog) {
                s.setColor(cloudCol); s.setStrokeWidth(r * 0.08f);
                for (int k = 0; k < 2; k++) c.drawLine(cx - r * 0.7f, cy + r * (0.62f + k * 0.2f), cx + r * 0.7f, cy + r * (0.62f + k * 0.2f), s);
            }
        }
    }
}
