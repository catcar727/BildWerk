package de.hitzler.bildwerk;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Update-Prüfung über GitHub-Releases (catcar727/BildWerk). */
final class Updater {
    static final String REPO = "catcar727/BildWerk";

    interface Progress { void on(long done, long total); }

    static final class Release { String version, notes, apkUrl; long apkSize; }

    /** Zuerst GitHub-Releases, sonst die Update-Datei im Repo (update/latest.json). */
    static Release latest() throws IOException {
        IOException err = null;
        try { Release r = fromReleases(); if (r != null) return r; } catch (IOException e) { err = e; }
        try { Release r = fromRepo(); if (r != null) return r; } catch (IOException e) { if (err == null) err = e; }
        if (err != null) throw err;
        return null;
    }

    static Release fromRepo() throws IOException {
        String base = "https://raw.githubusercontent.com/" + REPO + "/main/update/";
        HttpURLConnection h = (HttpURLConnection) new URL(base + "latest.json?t=" + System.currentTimeMillis() / 60000).openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(10000);
        h.setRequestProperty("User-Agent", "BildWerk");
        h.setUseCaches(false);
        try {
            if (h.getResponseCode() != 200) return null;
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            try (InputStream in = h.getInputStream()) { byte[] buf = new byte[8192]; int n; while ((n = in.read(buf)) > 0) b.write(buf, 0, n); }
            JSONObject o = new JSONObject(b.toString("UTF-8"));
            Release r = new Release();
            r.version = o.optString("version", "").replaceFirst("^[vV]", "");
            r.notes = o.optString("notes", "").trim();
            String apk = o.optString("apk", "");
            if (r.version.isEmpty() || apk.isEmpty()) return null;
            r.apkUrl = apk.startsWith("http") ? apk : base + apk;
            r.apkSize = o.optLong("size", 0);
            return r;
        } catch (org.json.JSONException e) {
            return null;
        } finally { h.disconnect(); }
    }

    static Release fromReleases() throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL("https://api.github.com/repos/" + REPO + "/releases/latest").openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(10000);
        h.setRequestProperty("Accept", "application/vnd.github+json");
        h.setRequestProperty("User-Agent", "BildWerk");
        try {
            if (h.getResponseCode() != 200) return null;
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            try (InputStream in = h.getInputStream()) {
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            }
            JSONObject o = new JSONObject(b.toString("UTF-8"));
            Release r = new Release();
            r.version = o.optString("tag_name", "").replaceFirst("^[vV]", "");
            r.notes = o.optString("body", "").trim();
            JSONArray as = o.optJSONArray("assets");
            if (as != null) for (int i = 0; i < as.length(); i++) {
                JSONObject a = as.getJSONObject(i);
                if (a.optString("name").endsWith(".apk")) { r.apkUrl = a.optString("browser_download_url"); r.apkSize = a.optLong("size"); break; }
            }
            return r.apkUrl == null ? null : r;
        } catch (org.json.JSONException e) {
            return null;
        } finally { h.disconnect(); }
    }

    /** true, wenn a neuer als b ist (1.10 > 1.9). */
    static boolean newer(String a, String b) {
        String[] x = a.split("[^0-9]+"), y = b.split("[^0-9]+");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    static File download(Context c, Release r, Progress p) throws IOException {
        File dir = new File(c.getCacheDir(), "update");
        dir.mkdirs();
        File f = new File(dir, "bildwerk-" + r.version + "-release.apk");
        URL u = new URL(r.apkUrl);
        for (int hop = 0; hop < 5; hop++) {
            HttpURLConnection h = (HttpURLConnection) u.openConnection();
            h.setInstanceFollowRedirects(false);
            h.setRequestProperty("User-Agent", "BildWerk");
            h.setConnectTimeout(10000);
            h.setReadTimeout(20000);
            int code = h.getResponseCode();
            if (code >= 300 && code < 400) { u = new URL(u, h.getHeaderField("Location")); h.disconnect(); continue; }
            if (code != 200) throw new IOException("Download fehlgeschlagen (" + code + ")");
            long total = h.getContentLengthLong() > 0 ? h.getContentLengthLong() : r.apkSize, done = 0;
            try (InputStream in = h.getInputStream(); OutputStream os = new FileOutputStream(f)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) { os.write(buf, 0, n); done += n; p.on(done, total); }
            } finally { h.disconnect(); }
            return f;
        }
        throw new IOException("Zu viele Weiterleitungen");
    }

    static void install(Context c, File apk) throws IOException {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        sp.setAppPackageName(c.getPackageName());
        sp.setSize(apk.length());
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(apk); OutputStream os = s.openWrite("bildwerk.apk", 0, apk.length())) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                s.fsync(os);
            }
            Intent i = new Intent(c, InstallReceiver.class);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            PendingIntent pend = PendingIntent.getBroadcast(c, id, i, fl);
            c.getSharedPreferences("bildwerk", Context.MODE_PRIVATE).edit().putBoolean("openAfterUpdate", true).apply();
            s.commit(pend.getIntentSender());
        }
    }
}
