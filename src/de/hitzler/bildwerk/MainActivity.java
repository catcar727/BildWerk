package de.hitzler.bildwerk;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.RectF;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.window.OnBackInvokedDispatcher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Socket;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** BildWerk: WebView-Oberfläche (assets/index.html) + dünne Bridge „N“ für Fotos, Rahmen, Drucker und Updates. */
public class MainActivity extends Activity {
    static final String HOST = "bw.local", ORIGIN = "https://" + HOST + "/";
    static final String LATEST = "https://raw.githubusercontent.com/catcar727/BildWerk/main/latest.json";
    static final int REQ_PICK_CELL = 22;
    static final int REQ_PICK = 21, REQ_PERMS = 26, REQ_LOC = 25;
    static final java.util.UUID SPP = java.util.UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");

    WebView web;
    boolean ready;
    final Handler h = new Handler(Looper.getMainLooper());
    final ExecutorService bg = Executors.newSingleThreadExecutor();
    final ExecutorService net = Executors.newSingleThreadExecutor();
    final ExecutorService poll = Executors.newSingleThreadExecutor();
    final Object drawLock = new Object();
    SharedPreferences prefs;
    String version = "1.19";
    long versionCode = 10;

    // Foto
    volatile Bitmap photo, thumb;
    volatile byte[] photoJpg;
    Uri photoUri;
    int photoV;
    Uri pendingShare;
    // Collage: Fotos der Felder
    final Map<Integer, byte[]> picJpg = new java.util.concurrent.ConcurrentHashMap<>();
    int picId, pendingSlot = -1;

    // Wetter
    volatile boolean wetterLaedt;
    int wetterV;
    boolean askedMediaLoc;

    // Drucker
    final List<String> logLines = new ArrayList<>();
    PrinterLink link;
    int ptype;
    volatile boolean busy;
    volatile int lastCode, printedPages = -1;   // für den Papier-Zähler

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        Rahmen.init(this);
        Schriften.init(this);
        prefs = getSharedPreferences("bildwerk", MODE_PRIVATE);
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = pi.versionName; versionCode = pi.getLongVersionCode();
        } catch (Exception ignored) { }
        ptype = prefs.getInt("ptype", 0);
        makeLink();
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        s.setAllowFileAccess(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (HOST.equals(u.getHost())) return false;
                openUrl(u.toString());
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (!HOST.equals(u.getHost())) return null;
                return serve(u);
            }
            @Override public void onPageFinished(WebView v, String url) {
                ready = true;
                pushInsets(v.getRootWindowInsets());
                if (pendingShare != null) { Uri p = pendingShare; pendingShare = null; loadPhoto(p); }
            }
        });
        web.addJavascriptInterface(new Bridge(), "N");
        web.setOnApplyWindowInsetsListener((v, ins) -> { pushInsets(ins); return ins; });
        setContentView(web);
        web.loadUrl(ORIGIN + "index.html");
        if (Build.VERSION.SDK_INT >= 33)
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        handleShare(getIntent());
        if (prefs.getBoolean("autoConnect", true)) h.postDelayed(this::autoConnect, 1500);
    }

    void autoConnect() {
        if (link.isOpen() || busy) return;
        if (ptype == 1 && prefs.getString("btMac", null) != null && btAllowed()) connectBt(prefs.getString("btMac", null), false);
        else if (ptype == 0 && prefs.getString("host", null) != null) connectWifi(prefs.getString("host", null), prefs.getInt("port", PrinterLink.DEFAULT_PORT), false);
    }

    // ------------------------------------------------------------------ WebView-Grundlagen

    void pushInsets(WindowInsets ins) {
        if (ins == null || !ready) return;
        float d = getResources().getDisplayMetrics().density;
        android.graphics.Insets i = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        android.graphics.Insets ime = ins.getInsets(WindowInsets.Type.ime());
        // Systemleisten und Tastatur getrennt: --sab bleibt fest, --kb ist die Tastaturhöhe darüber
        int top = i.top, bot = i.bottom, kb = Math.max(0, ime.bottom - i.bottom);
        js("document.documentElement.style.setProperty('--sat','" + Math.round(top / d) + "px');"
                + "document.documentElement.style.setProperty('--sab','" + Math.round(bot / d) + "px');"
                + "document.documentElement.style.setProperty('--kb','" + Math.round(kb / d) + "px');"
                + "window.onIme&&onIme(" + Math.round(kb / d) + ")");
    }

    void js(String code) { h.post(() -> { if (web != null) web.evaluateJavascript(code, null); }); }

    void call(String fn, Object arg) {
        String a = arg == null ? "null" : arg instanceof String ? JSONObject.quote((String) arg) : arg.toString();
        js("window." + fn + "&&" + fn + "(" + a + ")");
    }

    void toast(String s) { call("toast", s); }

    void handleBack() {
        web.evaluateJavascript("window.onBack?onBack():false", v -> { if (!"true".equals(v)) finish(); });
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { handleBack(); }

    @Override protected void onResume() {
        super.onResume();
        if (ready) js("window.onResume&&onResume()");
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handleShare(i); }

    @Override protected void onDestroy() {
        super.onDestroy();
        link.close();
        bg.shutdownNow(); net.shutdownNow(); poll.shutdownNow();
    }

    void openUrl(String u) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception ignored) { }
    }

    void log(String s) {
        String line = new SimpleDateFormat("HH:mm:ss", Locale.GERMANY).format(new Date()) + "  " + s;
        synchronized (logLines) {
            logLines.add(line.length() > 600 ? line.substring(0, 600) + " …" : line);
            while (logLines.size() > 400) logLines.remove(0);
        }
    }

    // ------------------------------------------------------------------ Dateien für die Oberfläche

    static final Map<String, String> MIME = new HashMap<>();
    static {
        MIME.put("html", "text/html"); MIME.put("css", "text/css"); MIME.put("js", "application/javascript");
        MIME.put("woff2", "font/woff2"); MIME.put("ttf", "font/ttf"); MIME.put("png", "image/png");
        MIME.put("svg", "image/svg+xml"); MIME.put("json", "application/json"); MIME.put("jpg", "image/jpeg");
    }

    WebResourceResponse resp(String mime, byte[] data) {
        WebResourceResponse r = new WebResourceResponse(mime, mime.startsWith("text") || mime.contains("javascript") ? "utf-8" : null, new ByteArrayInputStream(data));
        Map<String, String> hd = new HashMap<>();
        hd.put("Cache-Control", "no-store");
        hd.put("Access-Control-Allow-Origin", "*");
        r.setResponseHeaders(hd);
        return r;
    }

    WebResourceResponse serve(Uri u) {
        String p = u.getPath() == null ? "/" : u.getPath();
        try {
            switch (p) {
                case "/photo": {
                    byte[] j = photoJpg;
                    return j == null ? resp("text/plain", new byte[0]) : resp("image/jpeg", j);
                }
                case "/layer": return resp("image/png", layer(u));
                case "/pic": {
                    byte[] j = picJpg.get(qi(u, "id", -1));
                    return j == null ? resp("text/plain", new byte[0]) : resp("image/jpeg", j);
                }
                case "/thumb": return resp("image/jpeg", thumbImg(u));
            }
            String name = p.startsWith("/") ? p.substring(1) : p;
            if (name.isEmpty()) name = "index.html";
            String ext = name.substring(name.lastIndexOf('.') + 1);
            try (InputStream in = getAssets().open(name)) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[16384]; int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                return resp(MIME.containsKey(ext) ? MIME.get(ext) : "application/octet-stream", bo.toByteArray());
            }
        } catch (Throwable e) {
            log("Datei " + p + ": " + e);
            WebResourceResponse r = resp("text/plain", new byte[0]);
            r.setStatusCodeAndReasonPhrase(404, "Not Found");
            return r;
        }
    }

    static int qi(Uri u, String k, int d) { try { return Integer.parseInt(u.getQueryParameter(k)); } catch (Exception e) { return d; } }

    /** Rahmen-Ebene als PNG: part=back (Papier) oder front (Verzierung + Rahmentext, transparent). */
    byte[] layer(Uri u) {
        int w = Math.max(16, Math.min(2000, qi(u, "w", 600))), hh = Math.max(16, Math.min(2000, qi(u, "h", 900)));
        Rahmen r = Rahmen.byKind(qi(u, "k", 0));
        String t = u.getQueryParameter("t");
        boolean front = "front".equals(u.getQueryParameter("part"));
        Bitmap bm = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
        synchronized (drawLock) {
            Canvas c = new Canvas(bm);
            Rahmen.ovFrame = (int) Long.parseLong(u.getQueryParameter("fc") == null ? "0" : u.getQueryParameter("fc"));
            if (front) r.front(c, w, hh, t == null ? "" : t, qi(u, "f", -1), (int) Long.parseLong(u.getQueryParameter("c") == null ? "0" : u.getQueryParameter("c")), qi(u, "s", 100) / 100f);
            else { c.drawColor(Color.WHITE); r.back(c, w, hh); }
            Rahmen.ovFrame = 0;
        }
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        bm.compress(Bitmap.CompressFormat.PNG, 100, bo);
        bm.recycle();
        return bo.toByteArray();
    }

    /** Kleines Vorschaubild eines Rahmens mit dem aktuellen Foto. */
    byte[] thumbImg(Uri u) {
        int w = Math.max(16, Math.min(600, qi(u, "w", 140))), hh = Math.max(16, Math.min(600, qi(u, "h", 210)));
        Bild b = new Bild();
        b.rahmen = Rahmen.byKind(qi(u, "k", 0));
        b.text = b.rahmen.defaultText();
        Bitmap bm = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
        synchronized (drawLock) {
            Canvas c = new Canvas(bm);
            c.drawColor(Color.WHITE);
            Bitmap tb = thumb;
            b.compose(c, w, hh, tb, false);
        }
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        bm.compress(Bitmap.CompressFormat.JPEG, 86, bo);
        bm.recycle();
        return bo.toByteArray();
    }

    // ------------------------------------------------------------------ Foto

    void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_PICK).setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        if (i.resolveActivity(getPackageManager()) == null) {
            if (Build.VERSION.SDK_INT >= 33) i = new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*");
            else i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        }
        try { startActivityForResult(i, REQ_PICK); }
        catch (Exception e) {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), REQ_PICK); }
            catch (Exception x) { toast("Keine Galerie gefunden"); }
        }
    }

    void handleShare(Intent i) {
        if (i == null) return;
        Uri u = null;
        if (Intent.ACTION_SEND.equals(i.getAction())) {
            if (Build.VERSION.SDK_INT >= 33) u = i.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
            else u = i.getParcelableExtra(Intent.EXTRA_STREAM);
        } else if (Intent.ACTION_VIEW.equals(i.getAction())) u = i.getData();
        if (u == null) return;
        if (ready) loadPhoto(u); else pendingShare = u;
    }

    void loadPhoto(Uri u) {
        call("onPhotoLoading", null);
        bg.execute(() -> {
            try {
                ImageDecoder.Source src = ImageDecoder.createSource(getContentResolver(), u);
                Bitmap b = ImageDecoder.decodeBitmap(src, (dec, info, s) -> {
                    int w = info.getSize().getWidth(), hh = info.getSize().getHeight(), m = Math.max(w, hh);
                    if (m > 2600) { float f = 2600f / m; dec.setTargetSize(Math.round(w * f), Math.round(hh * f)); }
                    dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                Bitmap pv = scaled(b, 1600);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                pv.compress(Bitmap.CompressFormat.JPEG, 88, bo);
                Bitmap tb = scaled(b, 360);
                float[] ac = Bild.autoCrop(b);
                photo = b; thumb = tb; photoUri = u; photoJpg = bo.toByteArray(); photoV++;
                if (pv != b) pv.recycle();
                Rahmen.wetter = null; wetterV++;
                JSONObject o = new JSONObject();
                o.put("w", b.getWidth()); o.put("h", b.getHeight()); o.put("v", photoV);
                o.put("faces", (int) ac[0]); o.put("cx", ac[1]); o.put("cy", ac[2]);
                call("onPhoto", o);
                pushWeather();
            } catch (Exception e) { toast("Bild konnte nicht geladen werden: " + e.getMessage()); call("onPhotoFailed", null); }
        });
    }

    void pickCellPhoto(int slot) {
        pendingSlot = slot;
        Intent i = new Intent(Intent.ACTION_PICK).setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        if (i.resolveActivity(getPackageManager()) == null) {
            if (Build.VERSION.SDK_INT >= 33) i = new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*");
            else i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        }
        try { startActivityForResult(i, REQ_PICK_CELL); } catch (Exception e) { toast("Keine Galerie gefunden"); }
    }

    /** Foto für ein Collage-Feld: kleiner als das Hauptfoto, reicht für ein Feld aber in Druckqualität. */
    void loadCellPhoto(Uri u, int slot) {
        call("onPhotoLoading", null);
        bg.execute(() -> {
            try {
                Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), u), (dec, info, s) -> {
                    int w = info.getSize().getWidth(), hh = info.getSize().getHeight(), m = Math.max(w, hh);
                    if (m > 1600) { float f = 1600f / m; dec.setTargetSize(Math.round(w * f), Math.round(hh * f)); }
                    dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                Bitmap pv = scaled(b, 900);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                pv.compress(Bitmap.CompressFormat.JPEG, 86, bo);
                if (pv != b) pv.recycle();
                float[] ac = Bild.autoCrop(b);
                int id = ++picId;
                Bild.PICS.put(id, b);
                picJpg.put(id, bo.toByteArray());
                JSONObject o = new JSONObject();
                o.put("slot", slot); o.put("id", id); o.put("w", b.getWidth()); o.put("h", b.getHeight());
                o.put("cx", ac[1]); o.put("cy", ac[2]); o.put("faces", (int) ac[0]);
                call("onCellPhoto", o);
            } catch (Exception e) { toast("Bild konnte nicht geladen werden: " + e.getMessage()); call("onPhotoFailed", null); }
        });
    }

    static Bitmap scaled(Bitmap b, int max) {
        float f = max / (float) Math.max(b.getWidth(), b.getHeight());
        if (f >= 1) return b;
        return Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * f)), Math.max(1, Math.round(b.getHeight() * f)), true);
    }

    @Override protected void onActivityResult(int rc, int res, Intent data) {
        super.onActivityResult(rc, res, data);
        if (rc == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null) loadPhoto(data.getData());
        if (rc == REQ_PICK_CELL && res == RESULT_OK && data != null && data.getData() != null) loadCellPhoto(data.getData(), pendingSlot);
    }

    int[] format(int idx) {
        int[][] f = Texte.FORMATE[ptype];
        return f[Math.max(0, Math.min(f.length - 1, idx))];
    }

    void exportImage(String state, int fmt, boolean share) {
        if (photo == null && Bild.PICS.isEmpty()) { toast("Bitte zuerst ein Foto wählen"); return; }
        bg.execute(() -> {
            String err = null; Uri uri = null;
            final String name = "BildWerk_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(new Date()) + ".jpg";
            try {
                Bild b = Bild.from(new JSONObject(state));
                int[] f = format(fmt);
                float k = 2700f / Math.max(f[1], f[2]);
                Bitmap out;
                synchronized (drawLock) { out = b.render(photo, Math.round(f[1] * k), Math.round(f[2] * k), false); }
                if (share) {
                    File dir = new File(getCacheDir(), "share");
                    dir.mkdirs();
                    File[] old = dir.listFiles();
                    if (old != null) for (File o : old) o.delete();
                    File file = new File(dir, name);
                    try (FileOutputStream fo = new FileOutputStream(file)) { out.compress(Bitmap.CompressFormat.JPEG, 93, fo); }
                    uri = ShareProvider.uriFor(file);
                } else {
                    android.content.ContentValues cv = new android.content.ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/BildWerk");
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) throw new Exception("Galerie nicht erreichbar");
                    try (OutputStream os = getContentResolver().openOutputStream(uri)) { out.compress(Bitmap.CompressFormat.JPEG, 95, os); }
                    android.content.ContentValues done = new android.content.ContentValues();
                    done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    getContentResolver().update(uri, done, null, null);
                }
                log((share ? "Geteilt: " : "Gespeichert: ") + name + " (" + out.getWidth() + "×" + out.getHeight() + ")");
                out.recycle();
            } catch (OutOfMemoryError e) { err = "Zu wenig Speicher";
            } catch (Exception e) { err = e.getMessage(); }
            final Uri u = uri; final String ef = err;
            h.post(() -> {
                if (ef != null) { toast("Fehlgeschlagen: " + ef); return; }
                if (share) {
                    Intent s = new Intent(Intent.ACTION_SEND).setType("image/jpeg");
                    s.putExtra(Intent.EXTRA_STREAM, u);
                    s.setClipData(ClipData.newRawUri(name, u));
                    s.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(s, "Bild teilen"));
                } else toast("Gespeichert in Galerie → Bilder/BildWerk");
            });
        });
    }

    // ------------------------------------------------------------------ Wetter

    void pushWeather() {
        try {
            JSONObject o = new JSONObject();
            Wetter.Info w = Rahmen.wetter;
            o.put("loading", wetterLaedt);
            o.put("photo", photo != null);
            o.put("v", wetterV);
            if (w != null) {
                o.put("have", true);
                o.put("line", Wetter.tempText(w) + " · " + Wetter.text(w.code) + " · " + (w.ort.isEmpty() ? "?" : w.ort) + " · "
                        + Wetter.fmt(w, Wetter.DATUM_KURZ, "") + " " + Wetter.fmt(w, Wetter.UHR, ""));
                o.put("ort", w.ort);
                if (w.zeit != null) o.put("time", w.zeit.toString());
                o.put("lat", w.lat); o.put("lon", w.lon);
            }
            call("onWeather", o);
        } catch (Exception ignored) { }
    }

    void loadWeather() {
        if (photoUri == null || wetterLaedt) return;
        if (!askedMediaLoc && checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askedMediaLoc = true;
            requestPermissions(new String[]{Manifest.permission.ACCESS_MEDIA_LOCATION}, 24);
            return;
        }
        wetterLaedt = true;
        pushWeather();
        final Uri u = photoUri;
        net.execute(() -> {
            LocalDateTime[] zeit = new LocalDateTime[1];
            double[] ll = null;
            Uri[] tries = {null, u};
            try {
                if ("media".equals(u.getAuthority()) && checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED)
                    tries[0] = MediaStore.setRequireOriginal(u);
            } catch (Exception ignored) { }
            for (Uri t : tries) {
                if (t == null) continue;
                try (InputStream in = getContentResolver().openInputStream(t)) {
                    if (in == null) continue;
                    ll = Wetter.exif(in, zeit);
                    log("Fotodaten: Zeit " + zeit[0] + ", Ort " + (ll == null ? "–" : ll[0] + ", " + ll[1]));
                    break;
                } catch (Exception e) { log("EXIF: " + e.getMessage()); }
            }
            LocalDateTime z = zeit[0] != null ? zeit[0] : LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
            if (ll == null) {
                wetterLaedt = false;
                pushWeather();
                try {
                    JSONObject o = new JSONObject();
                    o.put("time", z.toString());
                    o.put("reason", "noplace");
                    call("onNeedPlace", o);
                } catch (Exception ignored) { }
                return;
            }
            fetchWeather(ll[0], ll[1], z, null);
        });
    }

    void fetchWeather(double lat, double lon, LocalDateTime z, String ort) {
        wetterLaedt = true;
        pushWeather();
        net.execute(() -> {
            try {
                Wetter.Info w = Wetter.laden(lat, lon, z);
                w.ort = ort != null && !ort.isEmpty() ? ort : Wetter.ortName(this, lat, lon);
                log("Wetter: " + w.ort + " " + z + " → " + w.temp + "°, Code " + w.code);
                Rahmen.wetter = w;
                wetterV++;
            } catch (Exception e) {
                log("Wetter: " + e.getMessage());
                toast("Wetter nicht geladen – Internet nötig");
            }
            wetterLaedt = false;
            pushWeather();
        });
    }

    interface LocCb { void on(android.location.Location l); }
    Runnable afterLoc;

    @SuppressWarnings("MissingPermission")
    void withLocation(LocCb cb) {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            afterLoc = () -> withLocation(cb);
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
            return;
        }
        android.location.LocationManager lm = getSystemService(android.location.LocationManager.class);
        android.location.Location best = null;
        for (String prov : new String[]{"network", "gps", "passive", "fused"}) {
            try {
                android.location.Location l = lm.getLastKnownLocation(prov);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (Exception ignored) { }
        }
        if (best != null) { cb.on(best); return; }
        try {
            lm.getCurrentLocation("network", null, getMainExecutor(), l -> {
                if (l != null) cb.on(l); else { toast("Standort gerade nicht verfügbar – bitte Ort suchen"); call("onHere", null); }
            });
        } catch (Exception e) { toast("Standort nicht verfügbar – bitte Ort suchen"); call("onHere", null); }
    }

    // ------------------------------------------------------------------ Berechtigungen

    static final String[] PERM_IDS = {"notif", "install", "bt", "media", "loc"};

    boolean granted(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    boolean btAllowed() { return Build.VERSION.SDK_INT < 31 || granted(Manifest.permission.BLUETOOTH_CONNECT); }

    boolean permOk(String id) {
        switch (id) {
            case "notif": return Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS);
            case "install": return getPackageManager().canRequestPackageInstalls();
            case "bt": return btAllowed() && (Build.VERSION.SDK_INT < 31 || granted(Manifest.permission.BLUETOOTH_SCAN));
            case "media": return granted(Manifest.permission.ACCESS_MEDIA_LOCATION);
            case "loc": return granted(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        return true;
    }

    void askPerm(String id) {
        switch (id) {
            case "notif": if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_PERMS); break;
            case "install":
                try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); } catch (Exception ignored) { }
                break;
            case "bt": if (Build.VERSION.SDK_INT >= 31) requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, REQ_PERMS); break;
            case "media": requestPermissions(new String[]{Manifest.permission.ACCESS_MEDIA_LOCATION}, REQ_PERMS); break;
            case "loc": requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_PERMS); break;
        }
    }

    void askAll() {
        List<String> p = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33 && !permOk("notif")) p.add(Manifest.permission.POST_NOTIFICATIONS);
        if (Build.VERSION.SDK_INT >= 31 && !permOk("bt")) { p.add(Manifest.permission.BLUETOOTH_CONNECT); p.add(Manifest.permission.BLUETOOTH_SCAN); }
        if (!permOk("media")) p.add(Manifest.permission.ACCESS_MEDIA_LOCATION);
        if (!permOk("loc")) p.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (!p.isEmpty()) requestPermissions(p.toArray(new String[0]), REQ_PERMS);
        else if (!permOk("install")) askPerm("install");
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        super.onRequestPermissionsResult(rc, p, g);
        if (rc == REQ_LOC && afterLoc != null && granted(Manifest.permission.ACCESS_COARSE_LOCATION)) { Runnable r = afterLoc; afterLoc = null; r.run(); }
        if (rc == 24) loadWeather();
        js("window.onPerms&&onPerms()");
        pushConn();
    }

    // ------------------------------------------------------------------ Drucker: Verbindung

    void makeLink() {
        if (link != null) link.close();
        link = new PrinterLink(this::log, ptype == 1);
        link.setEvents(new PrinterLink.Events() {
            public void onEvent(JSONObject o) {
                Object err = find(o, "error");
                if (err instanceof Number && ((Number) err).intValue() != 0) log("Meldung des Druckers: " + Texte.fehler(((Number) err).intValue()));
            }
            public void onClosed(String why) { pushConn(); }
        });
    }

    void pushConn() {
        try {
            JSONObject o = new JSONObject();
            boolean on = link.isOpen();
            o.put("open", on);
            o.put("type", ptype);
            o.put("busy", busy);
            o.put("label", on ? (link.bt ? link.host : link.host + ":" + link.port) : "");
            o.put("saved", ptype == 1 ? prefs.getString("btName", "") : prefs.getString("host", ""));
            call("onConn", o);
        } catch (Exception ignored) { }
    }

    Network wifiNet() {
        ConnectivityManager cm = getSystemService(ConnectivityManager.class);
        if (cm == null) return null;
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities nc = cm.getNetworkCapabilities(n);
            if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return n;
        }
        return null;
    }

    void doConnect(String host, int port) throws Exception {
        Exception first = null;
        String[] hosts = PrinterLink.DIRECT_IP.equals(host) ? new String[]{host, PrinterLink.DIRECT_IP6} : new String[]{host};
        for (String hh : hosts) {
            try {
                Socket s = new Socket();
                Network n = wifiNet();
                if (n != null) n.bindSocket(s); else log("Kein WLAN aktiv – versuche es trotzdem");
                link.connect(s, hh, port);
                prefs.edit().putString("host", host).putInt("port", port).apply();
                pushConn();
                loadDeviceInfo();
                return;
            } catch (Exception e) {
                log("Verbindung zu " + hh + " fehlgeschlagen: " + e.getMessage());
                if (first == null) first = e;
            }
        }
        throw new Exception(first == null ? "Unbekannter Fehler" : first.getMessage());
    }

    BluetoothAdapter adapter() {
        BluetoothManager bm = getSystemService(BluetoothManager.class);
        return bm == null ? null : bm.getAdapter();
    }

    String devName(BluetoothDevice d) {
        try { String n = d.getName(); return n == null ? d.getAddress() : n; } catch (SecurityException e) { return d.getAddress(); }
    }

    static boolean isLiene(String n) {
        String l = n.toLowerCase(Locale.ROOT);
        return l.contains("liene") || l.contains("pearl") || l.contains("n200") || l.contains("jiyin") || l.contains("printer");
    }

    @SuppressWarnings("MissingPermission")
    void doConnectBt(String mac) throws Exception {
        BluetoothAdapter ad = adapter();
        if (ad == null) throw new Exception("Dieses Handy hat kein Bluetooth");
        if (!btAllowed()) throw new Exception("Bluetooth-Berechtigung fehlt – bitte erlauben");
        if (!ad.isEnabled()) throw new Exception("Bluetooth ist ausgeschaltet");
        BluetoothDevice dev = ad.getRemoteDevice(mac);
        try { ad.cancelDiscovery(); } catch (SecurityException ignored) { }
        String name = devName(dev);
        log("Bluetooth: verbinde mit " + name + " (" + mac + ") …");
        Exception last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            BluetoothSocket s = null;
            try {
                s = attempt == 0 ? dev.createInsecureRfcommSocketToServiceRecord(SPP) : dev.createRfcommSocketToServiceRecord(SPP);
                s.connect();
                link.connectStreams(s, s.getInputStream(), s.getOutputStream(), name);
                prefs.edit().putString("btMac", mac).putString("btName", name).apply();
                pushConn();
                loadDeviceInfo();
                return;
            } catch (Exception e) {
                last = e;
                log("Bluetooth-Versuch " + (attempt + 1) + " fehlgeschlagen: " + e.getMessage());
                try { if (s != null) s.close(); } catch (Exception ignored) { }
            }
        }
        throw new Exception(last == null ? "Unbekannter Fehler" : last.getMessage());
    }

    void connectWifi(String host, int port, boolean show) {
        if (host == null || busy) return;
        busy = true;
        call("onConnecting", "Verbinde mit " + host + " …");
        net.execute(() -> {
            String err = null;
            try { doConnect(host, port); } catch (Exception e) { err = e.getMessage(); }
            busy = false;
            pushConn();
            if (show) call("onConnResult", res(err, false));
        });
    }

    void connectBt(String mac, boolean show) {
        if (mac == null || busy) return;
        busy = true;
        call("onConnecting", "Verbinde per Bluetooth …");
        net.execute(() -> {
            String err = null;
            try { doConnectBt(mac); } catch (Exception e) { err = e.getMessage(); }
            busy = false;
            pushConn();
            if (show) call("onConnResult", res(err, true));
        });
    }

    static JSONObject res(String err, boolean bt) {
        JSONObject o = new JSONObject();
        try { o.put("ok", err == null); o.put("err", err == null ? "" : err); o.put("bt", bt); } catch (Exception ignored) { }
        return o;
    }

    @SuppressWarnings("MissingPermission")
    String btDevices() {
        JSONObject o = new JSONObject();
        try {
            BluetoothAdapter ad = adapter();
            if (ad == null) { o.put("state", "none"); return o.toString(); }
            if (!btAllowed()) { o.put("state", "noperm"); return o.toString(); }
            if (!ad.isEnabled()) { o.put("state", "off"); return o.toString(); }
            o.put("state", "ok");
            JSONArray liene = new JSONArray(), other = new JSONArray();
            for (BluetoothDevice d : ad.getBondedDevices()) {
                JSONObject x = new JSONObject();
                String n = devName(d);
                x.put("mac", d.getAddress()); x.put("name", n);
                (isLiene(n) ? liene : other).put(x);
            }
            o.put("liene", liene); o.put("other", other);
            o.put("saved", prefs.getString("btMac", ""));
        } catch (Exception e) { try { o.put("state", "err"); } catch (Exception ignored) { } }
        return o.toString();
    }

    BroadcastReceiver btFound;

    @SuppressWarnings("MissingPermission")
    void discoverBt() {
        BluetoothAdapter ad = adapter();
        if (ad == null || !ad.isEnabled()) { toast("Bitte Bluetooth einschalten"); call("onBtDone", 0); return; }
        if (Build.VERSION.SDK_INT >= 31 && !granted(Manifest.permission.BLUETOOTH_SCAN)) { askPerm("bt"); call("onBtDone", 0); return; }
        final Set<String> seen = new HashSet<>();
        final int[] n = {0};
        if (btFound != null) try { unregisterReceiver(btFound); } catch (Exception ignored) { }
        btFound = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                BluetoothDevice d = Build.VERSION.SDK_INT >= 33 ? i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class) : i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (d == null || !seen.add(d.getAddress())) return;
                String nm = devName(d);
                log("Bluetooth gefunden: " + nm);
                if (!isLiene(nm)) return;
                n[0]++;
                try { JSONObject x = new JSONObject(); x.put("mac", d.getAddress()); x.put("name", nm); call("onBtFound", x); } catch (Exception ignored) { }
            }
        };
        IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(btFound, f, Context.RECEIVER_EXPORTED); else registerReceiver(btFound, f);
        try { ad.startDiscovery(); } catch (SecurityException e) { toast("Suche nicht erlaubt"); }
        h.postDelayed(() -> {
            try { ad.cancelDiscovery(); } catch (SecurityException ignored) { }
            try { unregisterReceiver(btFound); } catch (Exception ignored) { }
            btFound = null;
            call("onBtDone", n[0]);
        }, 12000);
    }

    NsdManager nsd;
    NsdManager.DiscoveryListener discovery;
    WifiManager.MulticastLock mlock;

    void discoverWifi() {
        nsd = getSystemService(NsdManager.class);
        try {
            WifiManager wm = getApplicationContext().getSystemService(WifiManager.class);
            mlock = wm.createMulticastLock("bildwerk");
            mlock.setReferenceCounted(false);
            mlock.acquire();
        } catch (Exception ignored) { }
        final int[] found = {0};
        discovery = new NsdManager.DiscoveryListener() {
            public void onStartDiscoveryFailed(String t, int c) { toast("Suche nicht möglich (" + c + ")"); }
            public void onStopDiscoveryFailed(String t, int c) { }
            public void onDiscoveryStarted(String t) { log("mDNS-Suche gestartet"); }
            public void onDiscoveryStopped(String t) { }
            public void onServiceLost(NsdServiceInfo s) { }
            @SuppressWarnings("deprecation")
            public void onServiceFound(NsdServiceInfo s) {
                nsd.resolveService(s, new NsdManager.ResolveListener() {
                    public void onResolveFailed(NsdServiceInfo i, int c) { log("Auflösen fehlgeschlagen: " + c); }
                    public void onServiceResolved(NsdServiceInfo i) {
                        String host = i.getHost() == null ? null : i.getHost().getHostAddress();
                        if (host == null) return;
                        found[0]++;
                        try { JSONObject x = new JSONObject(); x.put("name", i.getServiceName()); x.put("host", host); x.put("port", i.getPort()); call("onWifiFound", x); } catch (Exception ignored) { }
                    }
                });
            }
        };
        try { nsd.discoverServices("_hniot._tcp", NsdManager.PROTOCOL_DNS_SD, discovery); }
        catch (Exception e) { toast("Suche nicht möglich: " + e.getMessage()); }
        h.postDelayed(() -> {
            try { nsd.stopServiceDiscovery(discovery); } catch (Exception ignored) { }
            try { if (mlock != null) mlock.release(); } catch (Exception ignored) { }
            call("onWifiDone", found[0]);
        }, 10000);
    }

    void loadDeviceInfo() {
        try {
            JSONObject info, st = null;
            if (link.bt) {
                info = link.call("get-prop", PrinterLink.arr("model", "mac-address", "serial-number", "firmware-revision", "hardware-revision", "media-size", "auto-off-interval"), 6000);
                try { st = link.call("get-prop", PrinterLink.arr("printer-state", "printer-sub-state", "printer-state-alerts", "media-size", "battery"), 6000); } catch (Exception e) { log("Status: " + e.getMessage()); }
            } else {
                info = link.call("get_prop", PrinterLink.arr("device_info"), 5000);
                try { st = link.call("device_status", new JSONObject(), 5000); } catch (Exception e) { log("device_status: " + e.getMessage()); }
            }
            JSONObject o = new JSONObject();
            JSONArray rows = new JSONArray();
            Object model = find(info, "model"), fw = first(info, "fw_ver", "firmware-revision"), sn = first(info, "sn_all", "serial-number"), media = first(info, "media_size", "media-size");
            Object off = first(info, "auto_off_interval", "auto-off-interval");
            if (model != null) rows.put(row("Modell", model));
            if (fw != null) rows.put(row("Firmware", fw));
            if (sn != null) rows.put(row("Seriennummer", sn));
            if (media instanceof Number) {
                int m = ((Number) media).intValue();
                for (int i = 0; i < Texte.FORMATE[ptype].length; i++) if (Texte.FORMATE[ptype][i][0] == m) {
                    rows.put(row("Eingelegtes Papier", Texte.FORMAT_NAMEN[ptype][i]));
                    o.put("paper", i);
                }
            }
            if (off != null) rows.put(row("Auto-Aus", off));
            if (st != null) {
                Object bat = find(st, "battery"), err = first(st, "error", "error-code"), cat = first(st, "category", "printer-state");
                Object alerts = find(st, "printer-state-alerts");
                if (alerts instanceof JSONArray) {
                    JSONArray al = (JSONArray) alerts;
                    for (int i = 0; i < al.length(); i++) {
                        Object x = al.opt(i);
                        rows.put(row("Meldung", x instanceof Number ? Texte.fehler(((Number) x).intValue()) : String.valueOf(x)));
                    }
                }
                if (bat instanceof Number && ((Number) bat).intValue() > 0) rows.put(row("Akku", bat + " %"));
                if (err instanceof Number && ((Number) err).intValue() != 0) rows.put(row("Meldung", Texte.fehler(((Number) err).intValue())));
                else if (cat != null) rows.put(row("Zustand", cat));
            }
            o.put("rows", rows);
            call("onPrinterInfo", o);
        } catch (Exception e) { log("Geräteinfo: " + e.getMessage()); }
    }

    static JSONArray row(String k, Object v) { JSONArray a = new JSONArray(); a.put(k); a.put(String.valueOf(v)); return a; }

    static Object first(Object o, String a, String b) { Object r = find(o, a); return r != null ? r : find(o, b); }

    static Object find(Object o, String key) {
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            if (j.has(key)) return j.opt(key);
            Iterator<String> it = j.keys();
            while (it.hasNext()) { Object r = find(j.opt(it.next()), key); if (r != null) return r; }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) { Object r = find(a.opt(i), key); if (r != null) return r; }
        }
        return null;
    }

    void simple(String method, Object params, String okMsg) {
        if (!link.isOpen()) { toast("Bitte zuerst verbinden"); return; }
        net.execute(() -> {
            String m;
            try {
                JSONObject a = link.call(method, params, 6000);
                int c = PrinterLink.errorCode(a);
                m = c == 0 ? okMsg : Texte.fehler(c);
            } catch (Exception e) { m = "Fehler: " + e.getMessage(); }
            toast(m);
        });
    }

    // ------------------------------------------------------------------ Drucken

    void progress(String t, float frac) {
        try {
            JSONObject o = new JSONObject();
            o.put("t", t); o.put("f", frac); o.put("busy", busy);
            call("onPrint", o);
        } catch (Exception ignored) { }
    }

    void finishPrint(String msg, boolean ok) {
        busy = false;
        try {
            JSONObject o = new JSONObject();
            o.put("t", msg); o.put("f", ok ? 1 : 0); o.put("busy", false); o.put("done", true); o.put("ok", ok);
            o.put("code", lastCode); o.put("printed", printedPages);
            call("onPrint", o);
        } catch (Exception ignored) { }
        pushConn();
    }

    void startPrint(String state, int fmt, int copies) {
        if (photo == null && Bild.PICS.isEmpty()) { toast("Bitte zuerst ein Foto wählen"); return; }
        if (busy) return;
        busy = true;
        lastCode = 0; printedPages = -1;
        final int[] f = format(fmt);
        final boolean pearl = ptype == 1;
        final int n = Math.max(1, Math.min(pearl ? 10 : 20, copies));
        progress("Bild wird vorbereitet …", -1);
        net.execute(() -> {
            try {
                Bild b = Bild.from(new JSONObject(state));
                Bitmap out;
                synchronized (drawLock) { out = b.render(photo, f[1], f[2], true); }
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                out.compress(Bitmap.CompressFormat.JPEG, 95, bos);
                out.recycle();
                byte[] jpg = bos.toByteArray();
                log("Druckbild " + f[1] + "×" + f[2] + ", " + jpg.length + " Bytes, " + n + " Kopie(n)");
                if (!link.isOpen()) {
                    progress("Verbinde mit dem Drucker …", -1);
                    if (pearl) {
                        String mac = prefs.getString("btMac", null);
                        if (mac == null) throw new Exception("Bitte zuerst unter „Drucker“ den Pearl auswählen");
                        doConnectBt(mac);
                    } else doConnect(prefs.getString("host", PrinterLink.DIRECT_IP), prefs.getInt("port", PrinterLink.DEFAULT_PORT));
                }
                progress("Druckauftrag wird angelegt …", -1);
                if (pearl) { printPearl(jpg, n, f[0]); return; }
                JSONObject params = new JSONObject();
                params.put("channel", 31264); params.put("code", 0); params.put("copies", n);
                params.put("file_name", "bildwerk_" + System.currentTimeMillis() + ".jpg");
                params.put("file_size", jpg.length); params.put("file_type", 11); params.put("job_id", 0);
                params.put("job_type", 0); params.put("media_size", 0); params.put("media_type", 0);
                params.put("os", "a_"); params.put("picture_size", 0); params.put("plt_size", 0);
                params.put("plugin_ver", ""); params.put("send_time", (int) (System.currentTimeMillis() / 1000));
                JSONObject a = link.call("print_job", params, 8000);
                int code = PrinterLink.errorCode(a);
                Object jid = find(a.opt("result"), "job_id");
                lastCode = code;
                if (code != 0 || jid == null) throw new Exception(code != 0 ? Texte.fehler(code) : "Drucker hat keinen Auftrag angelegt");
                int jobId = ((Number) jid).intValue();
                prefs.edit().putInt("lastJob", jobId).apply();
                link.sendFile(jobId, jpg, (d, t) -> progress("Bild wird gesendet … " + (d * 100 / t) + " %", d / (float) t * 0.35f));
                watchJob(jobId);
            } catch (Exception e) {
                String m = e.getMessage() == null ? e.toString() : e.getMessage();
                log("Druckfehler: " + m);
                finishPrint("Nicht gedruckt: " + m, false);
            }
        });
    }

    void printPearl(byte[] jpg, int n, int media) throws Exception {
        JSONObject params = new JSONObject();
        params.put("channel", 14864); params.put("copies", n); params.put("document-format", 9);
        params.put("document-name", "bildwerk_" + System.currentTimeMillis() + ".jpg");
        params.put("file-size", jpg.length); params.put("job-type", 0); params.put("media-size", media); params.put("media-type", 3000);
        JSONObject a = link.call("print-job", params, 10000);
        int code = PrinterLink.errorCode(a);
        Object jid = find(a.opt("result"), "job-id");
        if (jid == null) jid = find(a.opt("result"), "job_id");
        if (code != 0 || !(jid instanceof Number) || ((Number) jid).intValue() == 0)
            { lastCode = code; throw new Exception(code != 0 ? Texte.fehler(code) : "Drucker hat keinen Auftrag angelegt"); }
        int jobId = ((Number) jid).intValue();
        prefs.edit().putInt("lastJob", jobId).apply();
        link.sendFile(jobId, jpg, (d, t) -> progress("Bild wird per Bluetooth gesendet … " + (d * 100 / t) + " %", d / (float) t * 0.6f));
        long end = System.currentTimeMillis() + 4 * 60_000;
        int last = -1;
        progress("Drucker arbeitet …", 0.62f);
        while (System.currentTimeMillis() < end && link.isOpen()) {
            try {
                JSONObject p = new JSONObject();
                p.put("job-id", jobId);
                JSONObject r = link.call("get-job-info", p, 6000);
                int ec = PrinterLink.errorCode(r);
                if (ec != 0) { lastCode = ec; finishPrint("Problem: " + Texte.fehler(ec) + " – beheben, dann unter „Drucker“ → „Weiterdrucken“.", false); return; }
                Object st = find(r.opt("result"), "job-state");
                if (st instanceof Number) {
                    int sv = ((Number) st).intValue();
                    if (sv != last) { last = sv; log("Auftrag " + jobId + ": job-state " + sv); }
                    Object done = find(r.opt("result"), "printing-page-number");
                    if (done == null) done = find(r.opt("result"), "prt-copies");
                    if (done instanceof Number) printedPages = ((Number) done).intValue();
                    String extra = (done instanceof Number && n > 1) ? "  (" + done + " von " + n + ")" : "";
                    progress(Texte.pearlAuftrag(sv) + extra, sv == 9 ? 1f : sv == 5 ? 0.8f : 0.65f);
                    if (sv >= 7) { finishPrint(Texte.pearlAuftrag(sv), sv == 9); return; }
                }
            } catch (Exception e) { log("Statusabfrage: " + e.getMessage()); }
            try { Thread.sleep(1500); } catch (InterruptedException e) { break; }
        }
        finishPrint(link.isOpen() ? "Gesendet ✓ – der Drucker meldet keinen Status mehr." : "Gesendet ✓ – Verbindung danach getrennt.", true);
    }

    void watchJob(int jobId) {
        String[] order = {"waiting", "downloading", "initlization", "home_feed", "printing_Y", "printing_M", "printing_C", "printing_OC", "cool_down", "finished"};
        long end = System.currentTimeMillis() + 4 * 60_000;
        String last = "";
        progress("Drucker arbeitet …", 0.36f);
        while (System.currentTimeMillis() < end && link.isOpen()) {
            try {
                JSONObject a = link.call("job_info", PrinterLink.arr(jobId), 5000);
                Object st = find(a.opt("result"), "job_state");
                Object er = find(a.opt("result"), "error");
                if (er instanceof Number && ((Number) er).intValue() != 0) {
                    lastCode = ((Number) er).intValue();
                    finishPrint("Problem: " + Texte.fehler(((Number) er).intValue()) + " – beheben, dann unter „Drucker“ → „Weiterdrucken“.", false);
                    return;
                }
                if (st != null) {
                    String s = st.toString();
                    if (!s.equals(last)) { last = s; log("Auftrag " + jobId + ": " + s); }
                    int idx = java.util.Arrays.asList(order).indexOf(s);
                    progress(Texte.auftrag(s), idx < 0 ? -1 : 0.36f + 0.64f * idx / (order.length - 1));
                    if (Texte.fertig(s)) { finishPrint(Texte.auftrag(s), "finished".equals(s)); return; }
                }
            } catch (Exception e) { log("Statusabfrage: " + e.getMessage()); }
            try { Thread.sleep(1500); } catch (InterruptedException e) { break; }
        }
        finishPrint(link.isOpen() ? "Gesendet ✓ – der Drucker meldet keinen Status mehr." : "Gesendet ✓ – Verbindung danach getrennt.", true);
    }

    // ------------------------------------------------------------------ Updates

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

    void installUpdate(String url, long size, String sha) {
        new Thread(() -> {
            try {
                File f = new File(getCacheDir(), "update.apk");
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
                        if (total > 0) { int pc = (int) Math.min(100, done * 100 / total); if (pc != last) { last = pc; call("onUpdProgress", pc); } }
                    }
                }
                if (size > 0 && f.length() != size) throw new Exception("Download unvollständig");
                if (sha != null && !sha.isEmpty()) {
                    StringBuilder hex = new StringBuilder();
                    for (byte x : md.digest()) hex.append(String.format("%02x", x));
                    if (!hex.toString().equalsIgnoreCase(sha)) throw new Exception("Prüfsumme stimmt nicht");
                }
                prefs.edit().putBoolean("openAfterUpdate", true).apply();
                PackageInstaller pi = getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                if (Build.VERSION.SDK_INT >= 31) sp.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
                int id = pi.createSession(sp);
                try (PackageInstaller.Session s = pi.openSession(id)) {
                    try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("bildwerk.apk", 0, f.length())) {
                        byte[] buf = new byte[16384]; int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                        s.fsync(out);
                    }
                    PendingIntent pend = PendingIntent.getBroadcast(this, id, new Intent(this, InstallReceiver.class),
                            PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                    call("onUpdProgress", 101);
                    s.commit(pend.getIntentSender());
                }
            } catch (Exception e) {
                prefs.edit().putBoolean("openAfterUpdate", false).apply();
                call("onUpdError", String.valueOf(e.getMessage()));
            }
        }).start();
    }

    // ------------------------------------------------------------------ Bridge

    class Bridge {
        @JavascriptInterface public String version() { return version; }
        @JavascriptInterface public long versionCode() { return versionCode; }
        @JavascriptInterface public String deviceInfo() { return Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"; }
        @JavascriptInterface public String updatedTo() {
            String last = prefs.getString("lastVersion", null);
            prefs.edit().putString("lastVersion", version).apply();
            return last != null && !last.equals(version) ? version : "";
        }

        // Rahmen & Schriften
        @JavascriptInterface public String frames() {
            JSONArray a = new JSONArray();
            try {
                for (Rahmen r : Rahmen.ALLE) {
                    JSONObject o = new JSONObject();
                    o.put("k", r.kind); o.put("n", r.name); o.put("c", r.cat);
                    o.put("t", r.hasText()); o.put("d", r.defaultText()); o.put("w", r.isWetter());
                    a.put(o);
                }
            } catch (Exception ignored) { }
            return a.toString();
        }
        @JavascriptInterface public String categories() { return new JSONArray(java.util.Arrays.asList(Rahmen.KATEGORIEN)).toString(); }
        @JavascriptInterface public String defaultText(int kind) { return Rahmen.byKind(kind).defaultText(); }
        @JavascriptInterface public String window(int kind, float w, float hh) {
            Rahmen r = Rahmen.byKind(kind);
            RectF win = r.window(w, hh);
            return "[" + win.left + "," + win.top + "," + win.right + "," + win.bottom + "," + r.radius(w, hh) + "]";
        }
        @JavascriptInterface public String fonts() {
            JSONArray a = new JSONArray();
            for (int i = 0; i < Schriften.NAMEN.length; i++) { JSONArray x = new JSONArray(); x.put(Schriften.NAMEN[i]); x.put(Schriften.DATEIEN[i]); x.put(String.valueOf(Schriften.GRUPPEN.charAt(i))); a.put(x); }
            return a.toString();
        }
        @JavascriptInterface public String colors() {
            JSONArray a = new JSONArray();
            for (int c : Schriften.FARBEN) a.put(c & 0xFFFFFFFFL);
            return a.toString();
        }

        // Foto & Export
        @JavascriptInterface public void pickPhoto() { h.post(MainActivity.this::pickPhoto); }
        @JavascriptInterface public void pickCellPhoto(int slot) { h.post(() -> MainActivity.this.pickCellPhoto(slot)); }
        @JavascriptInterface public void dropPic(int id) { Bild.PICS.remove(id); picJpg.remove(id); }
        @JavascriptInterface public void clearPhoto() { photo = null; photoJpg = null; thumb = null; photoUri = null; }
        @JavascriptInterface public String autoCrop() {
            float[] a = Bild.autoCrop(photo);
            return "{\"faces\":" + (int) a[0] + ",\"cx\":" + a[1] + ",\"cy\":" + a[2] + "}";
        }
        @JavascriptInterface public void share(String state, int fmt) { exportImage(state, fmt, true); }
        @JavascriptInterface public void save(String state, int fmt) { exportImage(state, fmt, false); }

        // Wetter
        @JavascriptInterface public void loadWeather() { h.post(MainActivity.this::loadWeather); }
        @JavascriptInterface public void pushWeather() { MainActivity.this.pushWeather(); }
        @JavascriptInterface public void setWeather(double lat, double lon, String iso, String name) {
            LocalDateTime z;
            try { z = LocalDateTime.parse(iso.length() == 16 ? iso + ":00" : iso); } catch (Exception e) { z = LocalDateTime.now().withMinute(0); }
            fetchWeather(lat, lon, z, name);
        }
        @JavascriptInterface public void searchPlace(String q) {
            net.execute(() -> {
                JSONArray a = new JSONArray();
                String err = "";
                try {
                    for (Wetter.Ort o : Wetter.suche(q)) {
                        JSONObject x = new JSONObject();
                        x.put("name", o.name); x.put("detail", o.detail); x.put("lat", o.lat); x.put("lon", o.lon);
                        a.put(x);
                    }
                } catch (Exception e) { err = String.valueOf(e.getMessage()); }
                JSONObject r = new JSONObject();
                try { r.put("list", a); r.put("err", err); } catch (Exception ignored) { }
                call("onPlaces", r);
            });
        }
        @JavascriptInterface public void here() {
            h.post(() -> withLocation(loc -> net.execute(() -> {
                String n = Wetter.ortName(MainActivity.this, loc.getLatitude(), loc.getLongitude());
                try {
                    JSONObject o = new JSONObject();
                    o.put("lat", loc.getLatitude()); o.put("lon", loc.getLongitude()); o.put("name", n);
                    call("onHere", o);
                } catch (Exception ignored) { }
            })));
        }

        // Drucker
        @JavascriptInterface public int ptype() { return ptype; }
        @JavascriptInterface public void setPtype(int t) {
            h.post(() -> {
                if (busy) { toast("Bitte warten, bis der Druck fertig ist"); return; }
                if (t != ptype) { ptype = t; prefs.edit().putInt("ptype", t).apply(); makeLink(); }
                pushConn();
            });
        }
        @JavascriptInterface public String formats() {
            JSONArray a = new JSONArray();
            try {
                for (int i = 0; i < Texte.FORMATE[ptype].length; i++) {
                    JSONObject o = new JSONObject();
                    o.put("n", Texte.FORMAT_NAMEN[ptype][i]); o.put("w", Texte.FORMATE[ptype][i][1]); o.put("h", Texte.FORMATE[ptype][i][2]);
                    a.put(o);
                }
            } catch (Exception ignored) { }
            return a.toString();
        }
        @JavascriptInterface public void pushConn() { MainActivity.this.pushConn(); }
        @JavascriptInterface public void connectDirect() { connectWifi(PrinterLink.DIRECT_IP, PrinterLink.DEFAULT_PORT, true); }
        @JavascriptInterface public void connectHost(String host, int port) { connectWifi(host, port <= 0 ? PrinterLink.DEFAULT_PORT : port, true); }
        @JavascriptInterface public void connectBt(String mac) { MainActivity.this.connectBt(mac, true); }
        @JavascriptInterface public void disconnect() { link.close(); MainActivity.this.pushConn(); }
        @JavascriptInterface public String btDevices() { return MainActivity.this.btDevices(); }
        @JavascriptInterface public void discoverBt() { h.post(MainActivity.this::discoverBt); }
        @JavascriptInterface public void discoverWifi() { h.post(MainActivity.this::discoverWifi); }
        @JavascriptInterface public void refreshInfo() { if (link.isOpen()) net.execute(MainActivity.this::loadDeviceInfo); else toast("Nicht verbunden"); }
        @JavascriptInterface public void clean() { simple("clean_eng", new JSONObject(), "Reinigung gestartet"); }
        @JavascriptInterface public void resume() { simple(link.bt ? "resume-printer" : "resume_printer", new JSONArray(), "Drucker setzt fort"); }
        @JavascriptInterface public void cancelJob() {
            JSONObject p = new JSONObject();
            try { if (link.bt) p.put("job-id", prefs.getInt("lastJob", 0)); else p.put("job_id", prefs.getInt("lastJob", 0)); } catch (Exception ignored) { }
            simple(link.bt ? "cancel-job" : "cancel_job", link.bt ? p : PrinterLink.arr(prefs.getInt("lastJob", 0)), "Auftrag abgebrochen");
        }
        @JavascriptInterface public void print(String state, int fmt, int copies) { startPrint(state, fmt, copies); }
        @JavascriptInterface public boolean busy() { return busy; }
        @JavascriptInterface public String log() { synchronized (logLines) { return String.join("\n", logLines); } }
        @JavascriptInterface public void openWifi() {
            h.post(() -> { try { startActivity(new Intent(Settings.Panel.ACTION_WIFI)); } catch (Exception e) { startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); } });
        }
        @JavascriptInterface public void openBt() { h.post(() -> { try { startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); } catch (Exception ignored) { } }); }
        @JavascriptInterface public boolean autoConnect() { return prefs.getBoolean("autoConnect", true); }
        @JavascriptInterface public void setAutoConnect(boolean on) { prefs.edit().putBoolean("autoConnect", on).apply(); }

        // Berechtigungen
        @JavascriptInterface public String perms() {
            String[][] p = {
                    {"notif", "Benachrichtigungen", "Hinweis nach einem Update"},
                    {"install", "Apps installieren", "Updates direkt aus BildWerk"},
                    {"bt", "Bluetooth", "Für den Pearl N200 Pro"},
                    {"media", "Standort in Fotos", "Aufnahmeort für Wetter-Rahmen"},
                    {"loc", "Ungefährer Standort", "„Aktueller Standort“ beim Wetter"}};
            JSONArray a = new JSONArray();
            try {
                for (String[] x : p) {
                    JSONObject o = new JSONObject();
                    o.put("id", x[0]); o.put("n", x[1]); o.put("s", x[2]); o.put("ok", permOk(x[0]));
                    a.put(o);
                }
            } catch (Exception ignored) { }
            return a.toString();
        }
        @JavascriptInterface public void askPerm(String id) { h.post(() -> MainActivity.this.askPerm(id)); }
        @JavascriptInterface public void askAll() { h.post(MainActivity.this::askAll); }
        @JavascriptInterface public void appSettings() {
            h.post(() -> { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception ignored) { } });
        }

        // Updates & Teilen
        @JavascriptInterface public void checkUpdate() {
            net.execute(() -> {
                try { call("onUpdInfo", new JSONObject(httpGet(LATEST + "?t=" + System.currentTimeMillis()))); }
                catch (Exception e) { MainActivity.this.log("Update-Prüfung: " + e.getMessage()); call("onUpdInfo", null); }
            });
        }
        @JavascriptInterface public boolean canInstall() { return getPackageManager().canRequestPackageInstalls(); }
        @JavascriptInterface public void allowInstall() { askPerm("install"); }
        @JavascriptInterface public boolean canOverlay() { return Settings.canDrawOverlays(MainActivity.this); }
        @JavascriptInterface public void allowOverlay() {
            h.post(() -> { try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } catch (Exception ignored) { } });
        }
        @JavascriptInterface public void installUpdate(String url, double size, String sha) { MainActivity.this.installUpdate(url, (long) size, sha); }
        @JavascriptInterface public void shareText(String title, String text) {
            h.post(() -> {
                Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain");
                i.putExtra(Intent.EXTRA_SUBJECT, title);
                i.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(i, title));
            });
        }
        @JavascriptInterface public void openUrl(String u) { MainActivity.this.openUrl(u); }
    }
}
