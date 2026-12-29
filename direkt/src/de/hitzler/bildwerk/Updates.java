package de.hitzler.bildwerk;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.List;

/** Selbst-Update über GitHub und Umzugshinweis. Gibt es nur in der Direkt-Fassung, in der Oberfläche als „U“ erreichbar. */
class Updates {
    private static final String LATEST = "https://raw.githubusercontent.com/catcar727/BildWerk/main/latest.json";
    static final String[][] PERMS = {
            {"notif", "Benachrichtigungen", "Hinweis nach einem Update und zum Umzug"},
            {"install", "Apps installieren", "Updates direkt aus BildWerk"}};

    private final MainActivity act;

    private Updates(MainActivity a) { act = a; }

    static void attach(MainActivity a) {
        a.web.addJavascriptInterface(new Updates(a), "U");
        Umzug.schedule(a.getApplicationContext());
    }

    // ---------- Berechtigungen, die nur diese Fassung braucht
    static boolean permOk(MainActivity a, String id) {
        switch (id) {
            case "notif": return Build.VERSION.SDK_INT < 33 || a.granted(Manifest.permission.POST_NOTIFICATIONS);
            case "install": return a.getPackageManager().canRequestPackageInstalls();
        }
        return true;
    }

    static void askPerm(MainActivity a, String id) {
        if (id.equals("notif") && Build.VERSION.SDK_INT >= 33) a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, MainActivity.REQ_PERMS);
        if (id.equals("install")) open(a, Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
    }

    static void addPerms(MainActivity a, List<String> p) { if (!permOk(a, "notif")) p.add(Manifest.permission.POST_NOTIFICATIONS); }

    static void askRest(MainActivity a) { if (!permOk(a, "install")) askPerm(a, "install"); }

    private static void open(MainActivity a, String action) {
        try { a.startActivity(new Intent(action, Uri.parse("package:" + a.getPackageName()))); } catch (Exception ignored) { }
    }

    // ---------- Umzug zu Google Play
    @JavascriptInterface public boolean moveSent() { return Umzug.sent(act); }

    @JavascriptInterface public void setMoveSent(boolean on) { Umzug.setSent(act, on); }

    @JavascriptInterface public String playLink() { return Umzug.PLAY_LINK; }

    @JavascriptInterface public boolean mail(String to, String subject, String body) {
        try {
            act.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + to + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body))));
            return true;
        } catch (Exception e) { return false; }
    }

    // ---------- Updates
    @JavascriptInterface public void checkUpdate() {
        act.net.execute(() -> {
            try { act.call("onUpdInfo", new JSONObject(httpGet(LATEST + "?t=" + System.currentTimeMillis()))); }
            catch (Exception e) { act.log("Update-Prüfung: " + e.getMessage()); act.call("onUpdInfo", null); }
        });
    }

    @JavascriptInterface public boolean canInstall() { return permOk(act, "install"); }

    @JavascriptInterface public void allowInstall() { askPerm(act, "install"); }

    @JavascriptInterface public boolean canOverlay() { return Settings.canDrawOverlays(act); }

    @JavascriptInterface public void allowOverlay() { open(act, Settings.ACTION_MANAGE_OVERLAY_PERMISSION); }

    @JavascriptInterface public void installUpdate(String url, double size, String sha) { install(url, (long) size, sha); }

    static String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(15000);
        c.setRequestProperty("Cache-Control", "no-cache");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            return bo.toString("UTF-8");
        }
    }

    private void install(String url, long size, String sha) {
        new Thread(() -> {
            try {
                File f = new File(act.getCacheDir(), "update.apk");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(true);
                c.setConnectTimeout(10000); c.setReadTimeout(30000);
                long total = c.getContentLengthLong();
                if (total <= 0) total = size;
                long done = 0; int last = -1;
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[16384]; int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n); md.update(buf, 0, n);
                        done += n;
                        if (total > 0) { int pc = (int) Math.min(100, done * 100 / total); if (pc != last) { last = pc; act.call("onUpdProgress", pc); } }
                    }
                }
                if (size > 0 && f.length() != size) throw new Exception("Download unvollständig");
                if (sha != null && !sha.isEmpty()) {
                    StringBuilder hex = new StringBuilder();
                    for (byte x : md.digest()) hex.append(String.format("%02x", x));
                    if (!hex.toString().equalsIgnoreCase(sha)) throw new Exception("Prüfsumme stimmt nicht");
                }
                act.prefs.edit().putBoolean("openAfterUpdate", true).apply();
                PackageInstaller pi = act.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                if (Build.VERSION.SDK_INT >= 31) sp.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
                int id = pi.createSession(sp);
                try (PackageInstaller.Session s = pi.openSession(id)) {
                    try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("bildwerk.apk", 0, f.length())) {
                        byte[] buf = new byte[16384]; int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                        s.fsync(out);
                    }
                    PendingIntent pend = PendingIntent.getBroadcast(act, id, new Intent(act, InstallReceiver.class),
                            PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                    act.call("onUpdProgress", 101);
                    s.commit(pend.getIntentSender());
                }
            } catch (Exception e) {
                act.prefs.edit().putBoolean("openAfterUpdate", false).apply();
                act.call("onUpdError", String.valueOf(e.getMessage()));
            }
        }).start();
    }
}
