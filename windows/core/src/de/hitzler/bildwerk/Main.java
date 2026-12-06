package de.hitzler.bildwerk;

import android.graphics.Canvas;
import android.graphics.RectF;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.json.JSONArray;
import org.json.JSONObject;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.prefs.Preferences;

import javax.imageio.ImageIO;

/**
 * BildWerk für Windows: lokaler Server für die gleiche HTML-Oberfläche wie am Handy (im Edge-App-Fenster),
 * Rahmen werden mit demselben Code wie in der App gezeichnet. Drucken per WLAN (Photo Printer) oder
 * Bluetooth-COM-Anschluss (Pearl, über die Starter-Exe als Brücke).
 */
public class Main {
    static final String LATEST = "https://raw.githubusercontent.com/catcar727/BildWerk/main/latest-windows.json";
    static String version = "1.0";
    static long versionCode = 1;
    static String launcher;            // Pfad der Starter-Exe (für die COM-Brücke und Neustart)
    static final Preferences prefs = Preferences.userRoot().node("de/hitzler/bildwerk");
    static final ExecutorService bg = Executors.newSingleThreadExecutor(), net = Executors.newSingleThreadExecutor();
    static final Object drawLock = new Object();
    static final List<OutputStream> sse = new CopyOnWriteArrayList<>();
    static volatile long lastSeen = System.currentTimeMillis();
    static volatile boolean everConnected;

    // Foto
    static volatile BufferedImage photo, thumb;
    static volatile byte[] photoJpg, photoOrig;
    static int photoV, picId;
    static final Map<Integer, byte[]> picJpg = new ConcurrentHashMap<>();

    // Wetter
    static volatile boolean wetterLaedt;
    static int wetterV;

    // Drucker
    static final List<String> logLines = new ArrayList<>();
    static PrinterLink link;
    static int ptype;
    static volatile boolean busy;
    static volatile int lastCode, printedPages = -1;
    static Process serialProc;

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        int port = 8765;
        for (int i = 0; i < a.length - 1; i++) {
            if (a[i].equals("--port")) port = Integer.parseInt(a[i + 1]);
            if (a[i].equals("--launcher")) launcher = a[i + 1];
        }
        try (InputStream in = Main.class.getResourceAsStream("/web/version.txt")) {
            String[] v = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim().split("\\s+");
            version = v[0]; versionCode = Long.parseLong(v[1]);
        } catch (Exception ignored) { }
        Rahmen.init(new android.content.Context());
        Schriften.init(new android.content.Context());
        ptype = prefs.getInt("ptype", 0);
        makeLink();
        HttpServer s = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        s.createContext("/", Main::handle);
        s.setExecutor(Executors.newFixedThreadPool(6));
        s.start();
        log("BildWerk " + version + " für Windows gestartet, Port " + port);
        // Fenster geschlossen → keine Verbindung mehr → beenden
        Thread watch = new Thread(() -> {
            while (true) {
                try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
                long idle = System.currentTimeMillis() - lastSeen;
                if ((everConnected && sse.isEmpty() && idle > 15000) || idle > 600000) quit();
                for (OutputStream o : sse) { try { o.write(": ping\n\n".getBytes()); o.flush(); } catch (Exception e) { sse.remove(o); } }
            }
        });
        watch.setDaemon(true);
        watch.start();
        if (prefs.getBoolean("autoConnect", true)) bg.execute(() -> { try { Thread.sleep(1500); } catch (Exception ignored) { } autoConnect(); });
    }

    static void quit() {
        try { link.close(); } catch (Exception ignored) { }
        if (serialProc != null) serialProc.destroy();
        System.exit(0);
    }

    static void autoConnect() {
        if (link.isOpen() || busy) return;
        if (ptype == 1 && prefs.get("btMac", null) != null) connectBt(prefs.get("btMac", null), false);
        else if (ptype == 0 && prefs.get("host", null) != null) connectWifi(prefs.get("host", null), prefs.getInt("port", PrinterLink.DEFAULT_PORT), false);
    }

    // ------------------------------------------------------------------ HTTP

    static Map<String, String> query(HttpExchange x) {
        Map<String, String> m = new HashMap<>();
        String q = x.getRequestURI().getRawQuery();
        if (q != null) for (String p : q.split("&")) {
            int i = p.indexOf('=');
            if (i > 0) m.put(p.substring(0, i), URLDecoder.decode(p.substring(i + 1), StandardCharsets.UTF_8));
        }
        return m;
    }

    static int qi(Map<String, String> m, String k, int d) { try { return Integer.parseInt(m.get(k)); } catch (Exception e) { return d; } }

    static void send(HttpExchange x, int code, String mime, byte[] d) throws java.io.IOException {
        x.getResponseHeaders().add("Content-Type", mime);
        x.getResponseHeaders().add("Cache-Control", "no-store");
        x.sendResponseHeaders(code, d.length == 0 ? -1 : d.length);
        if (d.length > 0) x.getResponseBody().write(d);
        x.close();
    }

    static final Map<String, String> MIME = Map.of("html", "text/html; charset=utf-8", "css", "text/css; charset=utf-8", "js", "application/javascript; charset=utf-8",
            "woff2", "font/woff2", "ttf", "font/ttf", "png", "image/png", "svg", "image/svg+xml", "json", "application/json", "ico", "image/x-icon");

    static void handle(HttpExchange x) {
        lastSeen = System.currentTimeMillis();
        try {
            String p = x.getRequestURI().getPath();
            Map<String, String> q = query(x);
            if (p.startsWith("/n/")) { bridge(x, p.substring(3)); return; }
            switch (p) {
                case "/events": events(x); return;
                case "/ping": send(x, 200, "text/plain", "ok".getBytes()); return;
                case "/upload": {
                    byte[] data = x.getRequestBody().readAllBytes();
                    send(x, 200, "text/plain", "ok".getBytes());
                    int slot = qi(q, "slot", -1);
                    if (slot < 0) loadPhoto(data); else loadCellPhoto(data, slot);
                    return;
                }
                case "/photo": { byte[] j = photoJpg; send(x, 200, "image/jpeg", j == null ? new byte[0] : j); return; }
                case "/pic": { byte[] j = picJpg.get(qi(q, "id", -1)); send(x, 200, "image/jpeg", j == null ? new byte[0] : j); return; }
                case "/layer": send(x, 200, "image/png", layer(q)); return;
                case "/thumb": send(x, 200, "image/jpeg", thumbImg(q)); return;
            }
            String name = p.equals("/") ? "index.html" : p.substring(1);
            if (name.contains("..")) { send(x, 404, "text/plain", new byte[0]); return; }
            try (InputStream in = Main.class.getResourceAsStream("/web/" + name)) {
                if (in == null) { send(x, 404, "text/plain", new byte[0]); return; }
                byte[] d = in.readAllBytes();
                if (name.equals("index.html")) d = new String(d, StandardCharsets.UTF_8)
                        .replace("<script src=\"app.js\"></script>", "<script src=\"desktop.js\"></script>\n<script src=\"app.js\"></script>")
                        .replace("<link rel=\"stylesheet\" href=\"app.css\">", "<link rel=\"stylesheet\" href=\"app.css\">\n<link rel=\"stylesheet\" href=\"desktop.css\">\n<link rel=\"icon\" href=\"icon.png\">").getBytes(StandardCharsets.UTF_8);
                String ext = name.substring(name.lastIndexOf('.') + 1);
                send(x, 200, MIME.getOrDefault(ext, "application/octet-stream"), d);
            }
        } catch (Throwable e) {
            log("HTTP: " + e);
            try { send(x, 500, "text/plain", String.valueOf(e).getBytes()); } catch (Exception ignored) { }
        }
    }

    static void events(HttpExchange x) throws java.io.IOException {
        x.getResponseHeaders().add("Content-Type", "text/event-stream");
        x.getResponseHeaders().add("Cache-Control", "no-store");
        x.sendResponseHeaders(200, 0);
        OutputStream o = x.getResponseBody();
        o.write(": hallo\n\n".getBytes());
        o.flush();
        sse.add(o);
        everConnected = true;
    }

    /** Rückruf an die Oberfläche: window.fn(arg). */
    static void call(String fn, Object arg) {
        JSONObject m = new JSONObject();
        m.put("fn", fn);
        m.put("arg", arg == null ? JSONObject.NULL : arg);
        byte[] b = ("data: " + m.toString().replace("\n", "\\n") + "\n\n").getBytes(StandardCharsets.UTF_8);
        for (OutputStream o : sse) {
            try { synchronized (o) { o.write(b); o.flush(); } } catch (Exception e) { sse.remove(o); }
        }
    }

    static void toast(String s) { call("toast", s); }

    static void log(String s) {
        String line = new SimpleDateFormat("HH:mm:ss", Locale.GERMANY).format(new Date()) + "  " + s;
        synchronized (logLines) {
            logLines.add(line.length() > 600 ? line.substring(0, 600) + " …" : line);
            while (logLines.size() > 400) logLines.remove(0);
        }
    }

    static void open(String what) {
        try { new ProcessBuilder("cmd", "/c", "start", "", what).start(); }
        catch (Exception e) { log("Öffnen: " + e.getMessage()); }
    }

    // ------------------------------------------------------------------ Rahmen-Ebenen

    static byte[] png(BufferedImage im, String fmt) throws java.io.IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        ImageIO.write(im, fmt, bo);
        return bo.toByteArray();
    }

    static byte[] jpg(BufferedImage im, float quality) throws java.io.IOException {
        BufferedImage rgb = im;
        if (im.getType() != BufferedImage.TYPE_INT_RGB) {
            rgb = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics(); g.setColor(java.awt.Color.WHITE); g.fillRect(0, 0, im.getWidth(), im.getHeight()); g.drawImage(im, 0, 0, null); g.dispose();
        }
        javax.imageio.ImageWriter w = ImageIO.getImageWritersByFormatName("jpeg").next();
        javax.imageio.ImageWriteParam pr = w.getDefaultWriteParam();
        pr.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
        pr.setCompressionQuality(quality);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (javax.imageio.stream.ImageOutputStream os = ImageIO.createImageOutputStream(bo)) {
            w.setOutput(os);
            w.write(null, new javax.imageio.IIOImage(rgb, null, null), pr);
        }
        w.dispose();
        return bo.toByteArray();
    }

    static byte[] layer(Map<String, String> q) throws java.io.IOException {
        int w = Math.max(16, Math.min(2000, qi(q, "w", 600))), h = Math.max(16, Math.min(2000, qi(q, "h", 900)));
        Rahmen r = Rahmen.byKind(qi(q, "k", 0));
        boolean front = "front".equals(q.get("part"));
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        synchronized (drawLock) {
            Canvas c = new Canvas(g);
            Rahmen.ovFrame = (int) Long.parseLong(q.getOrDefault("fc", "0"));
            if (front) r.front(c, w, h, q.getOrDefault("t", ""), qi(q, "f", -1), (int) Long.parseLong(q.getOrDefault("c", "0")), qi(q, "s", 100) / 100f);
            else { g.setColor(java.awt.Color.WHITE); g.fillRect(0, 0, w, h); r.back(c, w, h); }
            Rahmen.ovFrame = 0;
        }
        g.dispose();
        return png(im, "png");
    }

    static byte[] thumbImg(Map<String, String> q) throws java.io.IOException {
        int w = Math.max(16, Math.min(600, qi(q, "w", 140))), h = Math.max(16, Math.min(600, qi(q, "h", 210)));
        DBild b = new DBild();
        b.rahmen = Rahmen.byKind(qi(q, "k", 0));
        b.text = b.rahmen.defaultText();
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setColor(java.awt.Color.WHITE); g.fillRect(0, 0, w, h);
        synchronized (drawLock) { b.compose(new Canvas(g), w, h, thumb, false); }
        g.dispose();
        return jpg(im, 0.86f);
    }

    // ------------------------------------------------------------------ Fotos

    static BufferedImage decode(byte[] data, int max) throws Exception {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(data));
        if (src == null) throw new Exception("Format wird nicht unterstützt (bitte JPG oder PNG)");
        src = orient(src, exifOrientation(data));
        return scaled(src, max);
    }

    static BufferedImage scaled(BufferedImage b, int max) {
        float f = max / (float) Math.max(b.getWidth(), b.getHeight());
        int w = f >= 1 ? b.getWidth() : Math.max(1, Math.round(b.getWidth() * f)), h = f >= 1 ? b.getHeight() : Math.max(1, Math.round(b.getHeight() * f));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(b, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    /** EXIF-Drehung (Handyfotos sind oft gedreht gespeichert). */
    static int exifOrientation(byte[] b) {
        try {
            int i = 2;
            while (i + 4 < b.length && (b[i] & 255) == 0xFF) {
                int m = b[i + 1] & 255, len = ((b[i + 2] & 255) << 8) | (b[i + 3] & 255);
                if (m == 0xE1 && b[i + 4] == 'E' && b[i + 5] == 'x') {
                    java.nio.ByteBuffer t = java.nio.ByteBuffer.wrap(b, i + 10, Math.min(len - 8, b.length - i - 10)).slice();
                    t.order(t.get(0) == 'I' ? java.nio.ByteOrder.LITTLE_ENDIAN : java.nio.ByteOrder.BIG_ENDIAN);
                    int off = t.getInt(4), n = t.getShort(off) & 0xFFFF;
                    for (int k = 0; k < n; k++) { int p = off + 2 + k * 12; if ((t.getShort(p) & 0xFFFF) == 0x0112) return t.getShort(p + 8) & 0xFFFF; }
                    return 1;
                }
                if (m == 0xDA) break;
                i += 2 + len;
            }
        } catch (Exception ignored) { }
        return 1;
    }

    static BufferedImage orient(BufferedImage s, int o) {
        if (o <= 1 || o > 8) return s;
        boolean swap = o >= 5;
        int w = s.getWidth(), h = s.getHeight();
        BufferedImage d = new BufferedImage(swap ? h : w, swap ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = d.createGraphics();
        java.awt.geom.AffineTransform t = new java.awt.geom.AffineTransform();
        switch (o) {
            case 2: t.translate(w, 0); t.scale(-1, 1); break;
            case 3: t.translate(w, h); t.rotate(Math.PI); break;
            case 4: t.translate(0, h); t.scale(1, -1); break;
            case 5: t.rotate(Math.PI / 2); t.scale(1, -1); break;
            case 6: t.translate(h, 0); t.rotate(Math.PI / 2); break;
            case 7: t.scale(-1, 1); t.translate(-h, 0); t.translate(0, w); t.rotate(-Math.PI / 2); break;
            case 8: t.translate(0, w); t.rotate(-Math.PI / 2); break;
        }
        g.drawImage(s, t, null);
        g.dispose();
        return d;
    }

    static void loadPhoto(byte[] data) {
        call("onPhotoLoading", null);
        bg.execute(() -> {
            try {
                BufferedImage b = decode(data, 2600);
                byte[] pv = jpg(scaled(b, 1600), 0.88f);
                thumb = scaled(b, 360);
                float[] ac = DBild.autoCrop(b);
                photo = b; photoJpg = pv; photoOrig = data; photoV++;
                Rahmen.wetter = null; wetterV++;
                JSONObject o = new JSONObject();
                o.put("w", b.getWidth()); o.put("h", b.getHeight()); o.put("v", photoV);
                o.put("faces", 0); o.put("cx", ac[1]); o.put("cy", ac[2]);
                call("onPhoto", o);
                pushWeather();
            } catch (Throwable e) { toast("Bild konnte nicht geladen werden: " + e.getMessage()); call("onPhotoFailed", null); }
        });
    }

    static void loadCellPhoto(byte[] data, int slot) {
        call("onPhotoLoading", null);
        bg.execute(() -> {
            try {
                BufferedImage b = decode(data, 1600);
                byte[] pv = jpg(scaled(b, 900), 0.86f);
                float[] ac = DBild.autoCrop(b);
                int id = ++picId;
                DBild.PICS.put(id, b);
                picJpg.put(id, pv);
                JSONObject o = new JSONObject();
                o.put("slot", slot); o.put("id", id); o.put("w", b.getWidth()); o.put("h", b.getHeight());
                o.put("cx", ac[1]); o.put("cy", ac[2]); o.put("faces", 0);
                call("onCellPhoto", o);
            } catch (Throwable e) { toast("Bild konnte nicht geladen werden: " + e.getMessage()); call("onPhotoFailed", null); }
        });
    }

    static int[] format(int idx) {
        int[][] f = Texte.FORMATE[ptype];
        return f[Math.max(0, Math.min(f.length - 1, idx))];
    }

    static String myPictures;

    static File picturesDir() {
        // echter Bilder-Ordner (kann in OneDrive liegen)
        if (myPictures == null) {
            myPictures = "";
            try {
                Process p = new ProcessBuilder("powershell", "-NoProfile", "-Command", "[Environment]::GetFolderPath('MyPictures')").redirectErrorStream(true).start();
                String out = new String(p.getInputStream().readAllBytes(), "UTF-8").trim();
                p.waitFor();
                if (!out.isEmpty() && new File(out).isDirectory()) myPictures = out;
            } catch (Exception ignored) { }
        }
        if (!myPictures.isEmpty()) { File b = new File(myPictures, "BildWerk"); b.mkdirs(); return b; }
        File d = new File(System.getProperty("user.home"), "Pictures");
        if (!d.isDirectory()) d = new File(System.getProperty("user.home"), "Bilder");
        File b = new File(d, "BildWerk");
        b.mkdirs();
        return b;
    }

    static void exportImage(String state, int fmt, boolean show) {
        if (photo == null && DBild.PICS.isEmpty()) { toast("Bitte zuerst ein Foto wählen"); return; }
        bg.execute(() -> {
            try {
                DBild b = DBild.from(new JSONObject(state));
                int[] f = format(fmt);
                float k = 2700f / Math.max(f[1], f[2]);
                BufferedImage out;
                synchronized (drawLock) { out = b.render(photo, Math.round(f[1] * k), Math.round(f[2] * k), false); }
                File file = new File(picturesDir(), "BildWerk_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(new Date()) + ".jpg");
                Files.write(file.toPath(), jpg(out, 0.95f));
                log("Gespeichert: " + file + " (" + out.getWidth() + "×" + out.getHeight() + ")");
                if (show) new ProcessBuilder("explorer.exe", "/select,", file.getAbsolutePath()).start();
                toast("Gespeichert in Bilder\\BildWerk");
            } catch (Throwable e) { toast("Fehlgeschlagen: " + e.getMessage()); }
        });
    }

    // ------------------------------------------------------------------ Wetter

    static void pushWeather() {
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
    }

    static void loadWeather() {
        if (photoOrig == null || wetterLaedt) return;
        wetterLaedt = true;
        pushWeather();
        net.execute(() -> {
            LocalDateTime[] zeit = new LocalDateTime[1];
            double[] ll = null;
            try { ll = Wetter.exif(new ByteArrayInputStream(photoOrig), zeit); } catch (Exception e) { log("EXIF: " + e.getMessage()); }
            log("Fotodaten: Zeit " + zeit[0] + ", Ort " + (ll == null ? "–" : ll[0] + ", " + ll[1]));
            LocalDateTime z = zeit[0] != null ? zeit[0] : LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
            if (ll == null) {
                wetterLaedt = false;
                pushWeather();
                JSONObject o = new JSONObject();
                o.put("time", z.toString());
                o.put("reason", "noplace");
                call("onNeedPlace", o);
                return;
            }
            fetchWeather(ll[0], ll[1], z, null);
        });
    }

    static void fetchWeather(double lat, double lon, LocalDateTime z, String ort) {
        wetterLaedt = true;
        pushWeather();
        net.execute(() -> {
            try {
                Wetter.Info w = Wetter.laden(lat, lon, z);
                w.ort = ort != null && !ort.isEmpty() ? ort : Wetter.ortName(new android.content.Context(), lat, lon);
                Rahmen.wetter = w;
                wetterV++;
            } catch (Exception e) { log("Wetter: " + e.getMessage()); toast("Wetter nicht geladen – Internet nötig"); }
            wetterLaedt = false;
            pushWeather();
        });
    }

    // ------------------------------------------------------------------ Drucker

    static void makeLink() {
        if (link != null) link.close();
        link = new PrinterLink(Main::log, ptype == 1);
        link.setEvents(new PrinterLink.Events() {
            public void onEvent(JSONObject o) {
                Object err = find(o, "error");
                if (err instanceof Number && ((Number) err).intValue() != 0) log("Meldung des Druckers: " + Texte.fehler(((Number) err).intValue()));
            }
            public void onClosed(String why) { pushConn(); }
        });
    }

    static void pushConn() {
        JSONObject o = new JSONObject();
        boolean on = link.isOpen();
        o.put("open", on);
        o.put("type", ptype);
        o.put("busy", busy);
        o.put("label", on ? (link.bt ? link.host : link.host + ":" + link.port) : "");
        o.put("saved", ptype == 1 ? prefs.get("btName", "") : prefs.get("host", ""));
        call("onConn", o);
    }

    static void doConnect(String host, int port) throws Exception {
        Socket s = new Socket();
        link.connect(s, host, port);
        prefs.put("host", host); prefs.putInt("port", port);
        pushConn();
        loadDeviceInfo();
    }

    /** Pearl: Windows stellt ihn nach dem Koppeln als COM-Anschluss bereit, die Starter-Exe reicht die Bytes durch. */
    static void doConnectBt(String com) throws Exception {
        if (launcher == null) throw new Exception("COM-Brücke nicht verfügbar");
        if (serialProc != null) serialProc.destroy();
        log("Bluetooth: öffne " + com + " …");
        serialProc = new ProcessBuilder(launcher, "--serial", com).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        Thread.sleep(600);
        if (!serialProc.isAlive()) throw new Exception(com + " lässt sich nicht öffnen – ist der Pearl eingeschaltet und gekoppelt?");
        final Process p = serialProc;
        link.connectStreams(p::destroy, p.getInputStream(), p.getOutputStream(), "Pearl (" + com + ")");
        prefs.put("btMac", com); prefs.put("btName", "Pearl (" + com + ")");
        pushConn();
        loadDeviceInfo();
    }

    static void connectWifi(String host, int port, boolean show) {
        if (host == null || busy) return;
        busy = true;
        call("onConnecting", "Verbinde mit " + host + " …");
        net.execute(() -> {
            String err = null;
            try { doConnect(host, port); } catch (Exception e) { err = e.getMessage(); log("Verbindung: " + err); }
            busy = false;
            pushConn();
            if (show) call("onConnResult", res(err, false));
        });
    }

    static void connectBt(String com, boolean show) {
        if (com == null || busy) return;
        busy = true;
        call("onConnecting", "Verbinde mit " + com + " …");
        net.execute(() -> {
            String err = null;
            try { doConnectBt(com); } catch (Exception e) { err = e.getMessage(); log("Bluetooth: " + err); }
            busy = false;
            pushConn();
            if (show) call("onConnResult", res(err, true));
        });
    }

    static JSONObject res(String err, boolean bt) {
        JSONObject o = new JSONObject();
        o.put("ok", err == null); o.put("err", err == null ? "" : err); o.put("bt", bt);
        return o;
    }

    /** COM-Anschlüsse mit Windows-Namen (Bluetooth-Anschlüsse zuerst). */
    static String comPorts() {
        JSONObject o = new JSONObject();
        JSONArray liene = new JSONArray(), other = new JSONArray();
        try {
            Process p = new ProcessBuilder("powershell", "-NoProfile", "-Command",
                    "Get-CimInstance Win32_PnPEntity | Where-Object { $_.Name -match '\\(COM[0-9]+\\)' } | ForEach-Object { $_.Name }").redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), "UTF-8");
            p.waitFor();
            for (String line : out.split("\\r?\\n")) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\((COM\\d+)\\)").matcher(line);
                if (!m.find()) continue;
                JSONObject x = new JSONObject();
                x.put("mac", m.group(1)); x.put("name", line.trim());
                String l = line.toLowerCase(Locale.ROOT);
                (l.contains("bluetooth") ? liene : other).put(x);
            }
        } catch (Exception e) { log("COM-Liste: " + e.getMessage()); }
        o.put("state", "ok"); o.put("liene", liene); o.put("other", other); o.put("saved", prefs.get("btMac", ""));
        return o.toString();
    }

    /** Photo Printer im Heim-WLAN per mDNS (_hniot._tcp) suchen. */
    static void discoverWifi() {
        net.execute(() -> {
            int found = 0;
            try (MulticastSocket ms = new MulticastSocket()) {
                ms.setSoTimeout(800);
                byte[] qn = dnsName("_hniot._tcp.local");
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                b.write(new byte[]{0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0});
                b.write(qn); b.write(new byte[]{0, 12, 0, 1});
                byte[] pkt = b.toByteArray();
                ms.send(new DatagramPacket(pkt, pkt.length, InetAddress.getByName("224.0.0.251"), 5353));
                long end = System.currentTimeMillis() + 8000;
                java.util.Set<String> seen = new java.util.HashSet<>();
                byte[] buf = new byte[4096];
                while (System.currentTimeMillis() < end) {
                    DatagramPacket dp = new DatagramPacket(buf, buf.length);
                    try { ms.receive(dp); } catch (java.net.SocketTimeoutException t) { continue; }
                    String host = dp.getAddress().getHostAddress();
                    int port = srvPort(buf, dp.getLength());
                    if (port <= 0 || !seen.add(host)) continue;
                    found++;
                    JSONObject x = new JSONObject();
                    x.put("name", "Liene-Drucker"); x.put("host", host); x.put("port", port);
                    call("onWifiFound", x);
                }
            } catch (Exception e) { log("mDNS: " + e.getMessage()); }
            call("onWifiDone", found);
        });
    }

    static byte[] dnsName(String n) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (String part : n.split("\\.")) { b.write(part.length()); b.writeBytes(part.getBytes()); }
        b.write(0);
        return b.toByteArray();
    }

    /** Port aus einem SRV-Eintrag der mDNS-Antwort (grob, reicht für den Drucker). */
    static int srvPort(byte[] b, int len) {
        for (int i = 12; i + 10 < len; i++) {
            if (b[i] == 0 && b[i + 1] == 33 && (b[i + 2] & 0x7F) == 0 && b[i + 3] == 1) {
                int p = i + 10 + 4;
                if (p + 1 < len) return ((b[p] & 255) << 8) | (b[p + 1] & 255);
            }
        }
        return 0;
    }

    static void loadDeviceInfo() {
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

    static void simple(String method, Object params, String okMsg) {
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

    static void progress(String t, float frac) {
        JSONObject o = new JSONObject();
        o.put("t", t); o.put("f", frac); o.put("busy", busy);
        call("onPrint", o);
    }

    static void finishPrint(String msg, boolean ok) {
        busy = false;
        JSONObject o = new JSONObject();
        o.put("t", msg); o.put("f", ok ? 1 : 0); o.put("busy", false); o.put("done", true); o.put("ok", ok);
        o.put("code", lastCode); o.put("printed", printedPages);
        call("onPrint", o);
        pushConn();
    }

    static void startPrint(String state, int fmt, int copies) {
        if (photo == null && DBild.PICS.isEmpty()) { toast("Bitte zuerst ein Foto wählen"); return; }
        if (busy) return;
        busy = true;
        lastCode = 0; printedPages = -1;
        final int[] f = format(fmt);
        final boolean pearl = ptype == 1;
        final int n = Math.max(1, Math.min(pearl ? 10 : 20, copies));
        progress("Bild wird vorbereitet …", -1);
        net.execute(() -> {
            try {
                DBild b = DBild.from(new JSONObject(state));
                BufferedImage out;
                synchronized (drawLock) { out = b.render(photo, f[1], f[2], true); }
                byte[] jpg = jpg(out, 0.95f);
                log("Druckbild " + f[1] + "×" + f[2] + ", " + jpg.length + " Bytes, " + n + " Kopie(n)");
                if (!link.isOpen()) {
                    progress("Verbinde mit dem Drucker …", -1);
                    if (pearl) {
                        String com = prefs.get("btMac", null);
                        if (com == null) throw new Exception("Bitte zuerst unter „Drucker“ den COM-Anschluss des Pearl wählen");
                        doConnectBt(com);
                    } else doConnect(prefs.get("host", PrinterLink.DIRECT_IP), prefs.getInt("port", PrinterLink.DEFAULT_PORT));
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
                prefs.putInt("lastJob", jobId);
                link.sendFile(jobId, jpg, (d, t) -> progress("Bild wird gesendet … " + (d * 100 / t) + " %", d / (float) t * 0.35f));
                watchJob(jobId);
            } catch (Exception e) {
                String m = e.getMessage() == null ? e.toString() : e.getMessage();
                log("Druckfehler: " + m);
                finishPrint("Nicht gedruckt: " + m, false);
            }
        });
    }

    static void printPearl(byte[] jpg, int n, int media) throws Exception {
        JSONObject params = new JSONObject();
        params.put("channel", 14864); params.put("copies", n); params.put("document-format", 9);
        params.put("document-name", "bildwerk_" + System.currentTimeMillis() + ".jpg");
        params.put("file-size", jpg.length); params.put("job-type", 0); params.put("media-size", media); params.put("media-type", 3000);
        JSONObject a = link.call("print-job", params, 10000);
        int code = PrinterLink.errorCode(a);
        Object jid = find(a.opt("result"), "job-id");
        if (jid == null) jid = find(a.opt("result"), "job_id");
        if (code != 0 || !(jid instanceof Number) || ((Number) jid).intValue() == 0) {
            lastCode = code;
            throw new Exception(code != 0 ? Texte.fehler(code) : "Drucker hat keinen Auftrag angelegt");
        }
        int jobId = ((Number) jid).intValue();
        prefs.putInt("lastJob", jobId);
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

    static void watchJob(int jobId) {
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
        try (InputStream in = c.getInputStream()) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
    }

    static void installUpdate(String url, long size, String sha) {
        new Thread(() -> {
            try {
                File f = new File(System.getProperty("java.io.tmpdir"), "BildWerk-Update.exe");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(true);
                long total = c.getContentLengthLong();
                if (total <= 0) total = size;
                long done = 0; int last = -1;
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[65536]; int n;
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
                call("onUpdProgress", 101);
                // Neue Version starten; sie wartet, bis diese beendet ist, und übernimmt dann
                new ProcessBuilder(f.getAbsolutePath(), "--after-update").start();
                Thread.sleep(800);
                quit();
            } catch (Exception e) { call("onUpdError", String.valueOf(e.getMessage())); }
        }).start();
    }

    // ------------------------------------------------------------------ Bridge (synchrone Aufrufe aus app.js)

    static void bridge(HttpExchange x, String m) throws Exception {
        String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        JSONArray a = body.isEmpty() ? new JSONArray() : new JSONArray(body);
        Object r = dispatch(m, a);
        String out = r == null ? "null" : r instanceof String ? JSONObject.quote((String) r) : String.valueOf(r);
        send(x, 200, "application/json; charset=utf-8", out.getBytes(StandardCharsets.UTF_8));
    }

    static Object dispatch(String m, JSONArray a) throws Exception {
        switch (m) {
            case "version": return version;
            case "versionCode": return versionCode;
            case "deviceInfo": return "Windows " + System.getProperty("os.version") + " · " + System.getenv().getOrDefault("COMPUTERNAME", "PC");
            case "updatedTo": {
                String last = prefs.get("lastVersion", null);
                prefs.put("lastVersion", version);
                return last != null && !last.equals(version) ? version : "";
            }
            case "frames": {
                JSONArray r = new JSONArray();
                for (Rahmen f : Rahmen.ALLE) {
                    JSONObject o = new JSONObject();
                    o.put("k", f.kind); o.put("n", f.name); o.put("c", f.cat);
                    o.put("t", f.hasText()); o.put("d", f.defaultText()); o.put("w", f.isWetter());
                    r.put(o);
                }
                return r.toString();
            }
            case "categories": return new JSONArray(java.util.Arrays.asList(Rahmen.KATEGORIEN)).toString();
            case "defaultText": return Rahmen.byKind(a.getInt(0)).defaultText();
            case "window": {
                Rahmen f = Rahmen.byKind(a.getInt(0));
                float w = (float) a.getDouble(1), h = (float) a.getDouble(2);
                RectF win = f.window(w, h);
                return "[" + win.left + "," + win.top + "," + win.right + "," + win.bottom + "," + f.radius(w, h) + "]";
            }
            case "fonts": {
                JSONArray r = new JSONArray();
                for (int i = 0; i < Schriften.NAMEN.length; i++) { JSONArray z = new JSONArray(); z.put(Schriften.NAMEN[i]); z.put(Schriften.DATEIEN[i]); z.put(String.valueOf(Schriften.GRUPPEN.charAt(i))); r.put(z); }
                return r.toString();
            }
            case "colors": { JSONArray r = new JSONArray(); for (int c : Schriften.FARBEN) r.put(c & 0xFFFFFFFFL); return r.toString(); }
            case "autoCrop": { float[] c = DBild.autoCrop(photo); return "{\"faces\":0,\"cx\":" + c[1] + ",\"cy\":" + c[2] + "}"; }
            case "share": exportImage(a.getString(0), a.getInt(1), true); return null;
            case "save": exportImage(a.getString(0), a.getInt(1), false); return null;
            case "dropPic": DBild.PICS.remove(a.getInt(0)); picJpg.remove(a.getInt(0)); return null;
            case "clearPhoto": photo = null; photoJpg = null; thumb = null; photoOrig = null; return null;
            case "loadWeather": loadWeather(); return null;
            case "pushWeather": pushWeather(); return null;
            case "setWeather": {
                String iso = a.getString(2);
                LocalDateTime z;
                try { z = LocalDateTime.parse(iso.length() == 16 ? iso + ":00" : iso); } catch (Exception e) { z = LocalDateTime.now().withMinute(0); }
                fetchWeather(a.getDouble(0), a.getDouble(1), z, a.optString(3, ""));
                return null;
            }
            case "searchPlace": {
                String qq = a.getString(0);
                net.execute(() -> {
                    JSONArray r = new JSONArray(); String err = "";
                    try { for (Wetter.Ort o : Wetter.suche(qq)) { JSONObject y = new JSONObject(); y.put("name", o.name); y.put("detail", o.detail); y.put("lat", o.lat); y.put("lon", o.lon); r.put(y); } }
                    catch (Exception e) { err = String.valueOf(e.getMessage()); }
                    JSONObject res = new JSONObject(); res.put("list", r); res.put("err", err);
                    call("onPlaces", res);
                });
                return null;
            }
            case "here": toast("Am PC gibt es keinen Standort – bitte den Ort suchen"); call("onHere", null); return null;
            case "ptype": return ptype;
            case "setPtype": {
                int t = a.getInt(0);
                if (busy) { toast("Bitte warten, bis der Druck fertig ist"); return null; }
                if (t != ptype) { ptype = t; prefs.putInt("ptype", t); makeLink(); }
                pushConn();
                return null;
            }
            case "formats": {
                JSONArray r = new JSONArray();
                for (int i = 0; i < Texte.FORMATE[ptype].length; i++) {
                    JSONObject o = new JSONObject();
                    o.put("n", Texte.FORMAT_NAMEN[ptype][i]); o.put("w", Texte.FORMATE[ptype][i][1]); o.put("h", Texte.FORMATE[ptype][i][2]);
                    r.put(o);
                }
                return r.toString();
            }
            case "pushConn": pushConn(); return null;
            case "connectDirect": connectWifi(PrinterLink.DIRECT_IP, PrinterLink.DEFAULT_PORT, true); return null;
            case "connectHost": connectWifi(a.getString(0), a.optInt(1, 0) <= 0 ? PrinterLink.DEFAULT_PORT : a.getInt(1), true); return null;
            case "connectBt": connectBt(a.getString(0), true); return null;
            case "disconnect": link.close(); if (serialProc != null) serialProc.destroy(); pushConn(); return null;
            case "btDevices": return comPorts();
            case "discoverBt": call("onBtDone", -1); open("ms-settings:bluetooth"); return null;
            case "discoverWifi": discoverWifi(); return null;
            case "refreshInfo": if (link.isOpen()) net.execute(Main::loadDeviceInfo); else toast("Nicht verbunden"); return null;
            case "clean": simple("clean_eng", new JSONObject(), "Reinigung gestartet"); return null;
            case "resume": simple(link.bt ? "resume-printer" : "resume_printer", new JSONArray(), "Drucker setzt fort"); return null;
            case "cancelJob": {
                JSONObject p = new JSONObject();
                if (link.bt) p.put("job-id", prefs.getInt("lastJob", 0));
                simple(link.bt ? "cancel-job" : "cancel_job", link.bt ? p : PrinterLink.arr(prefs.getInt("lastJob", 0)), "Auftrag abgebrochen");
                return null;
            }
            case "print": startPrint(a.getString(0), a.getInt(1), a.getInt(2)); return null;
            case "busy": return busy;
            case "log": synchronized (logLines) { return String.join("\n", logLines); }
            case "openWifi": open("ms-settings:network-wifi"); return null;
            case "openBt": open("ms-settings:bluetooth"); return null;
            case "autoConnect": return prefs.getBoolean("autoConnect", true);
            case "setAutoConnect": prefs.putBoolean("autoConnect", a.getBoolean(0)); return null;
            case "perms": return "[]";
            case "askPerm": case "askAll": case "appSettings": case "allowInstall": case "allowOverlay": return null;
            case "checkUpdate":
                net.execute(() -> {
                    try { call("onUpdInfo", new JSONObject(httpGet(LATEST + "?t=" + System.currentTimeMillis()))); }
                    catch (Exception e) { log("Update-Prüfung: " + e.getMessage()); call("onUpdInfo", null); }
                });
                return null;
            case "canInstall": case "canOverlay": return true;
            case "installUpdate": installUpdate(a.getString(0), (long) a.getDouble(1), a.optString(2, "")); return null;
            case "shareText": {
                // Am PC: in die Zwischenablage, dann in Messenger oder Mail einfügen
                String text = a.getString(1);
                try {
                    File tmp = File.createTempFile("bildwerk-feedback", ".txt");
                    Files.write(tmp.toPath(), text.getBytes(StandardCharsets.UTF_8));
                    Process p = new ProcessBuilder("powershell", "-NoProfile", "-Command",
                            "Get-Content -Raw -Encoding UTF8 -LiteralPath '" + tmp.getAbsolutePath().replace("'", "''") + "' | Set-Clipboard").start();
                    p.waitFor();
                    tmp.delete();
                    toast("Feedback in die Zwischenablage kopiert – einfach in WhatsApp oder eine Mail einfügen");
                } catch (Exception e) { toast("Kopieren fehlgeschlagen"); }
                return null;
            }
            case "openUrl": open(a.getString(0)); return null;
            case "quit": new Thread(() -> { try { Thread.sleep(200); } catch (Exception ignored) { } quit(); }).start(); return null;
        }
        log("Unbekannter Aufruf: " + m);
        return null;
    }
}
