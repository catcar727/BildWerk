package de.hitzler.bildwerk;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/**
 * WLAN-Protokoll des Liene Photo Printer (Hannto „Fennel overseas“).
 * Rahmen: 7E 64 00 | Kanal | Interaktion | Typ | u32 0 | u32 Nr | u16 Gesamt | u16 Index | u16 Flags+Länge | Daten | Prüfsumme | 7E
 * Handshake: Diffie-Hellman (g = 2), danach AES/ECB ohne Padding (mit Nullen aufgefüllt).
 */
final class PrinterLink {
    interface Log { void log(String s); }
    interface Events { void onEvent(JSONObject o); void onClosed(String why); }
    interface Progress { void on(long done, long total); }

    static final int DEFAULT_PORT = 5556;
    static final String DIRECT_IP = "10.192.168.1";
    static final String DIRECT_IP6 = "fe80::200:ff:fe00:0%wlan0";

    private static final byte MARK = 0x7E, TYPE = 100;
    private static final int ENC_AES = 5;
    private static final int CHUNK = 892;

    /** true = Pearl über Bluetooth: kein Handshake, keine Verschlüsselung, Befehle mit Bindestrich. */
    final boolean bt;
    private static final int BT_JSON_CHUNK = 896;
    private java.io.Closeable conn;
    private final Log log;
    private Events events;
    private Socket sock;
    private InputStream in;
    private OutputStream out;
    private byte[] key;
    private int sn = 0;
    private int nextId = 1 + new SecureRandom().nextInt(5000);
    private Thread reader;
    private final Map<Integer, JSONObject> answers = new HashMap<>();
    private final ByteArrayOutputStream textBuf = new ByteArrayOutputStream();
    private volatile boolean open;
    String host;
    int port;

    PrinterLink(Log log, boolean bt) { this.log = log; this.bt = bt; }

    void setEvents(Events e) { events = e; }

    boolean isOpen() { return open && conn != null && (sock == null || (sock.isConnected() && !sock.isClosed())); }

    // ------------------------------------------------------------------ Verbindung

    void connect(Socket s, String host, int port) throws IOException {
        close();
        this.host = host; this.port = port;
        log.log("Verbinde mit " + host + ":" + port + " …");
        s.setTcpNoDelay(true);
        s.setKeepAlive(true);
        s.connect(new InetSocketAddress(host, port), 8000);
        s.setSoTimeout(4000);
        sock = s; conn = s; in = s.getInputStream(); out = s.getOutputStream();
        log.log("TCP verbunden, Handshake …");
        handshake();
        s.setSoTimeout(0);
        startReader();
    }

    /** Bluetooth-Verbindung (bereits geöffneter RFCOMM-Kanal). */
    void connectStreams(java.io.Closeable c, InputStream i, OutputStream o, String label) {
        close();
        host = label; port = 0;
        conn = c; in = i; out = o; sn = 0;
        startReader();
        log.log("Bluetooth-Kanal offen ✓ (" + label + ")");
    }

    private void startReader() {
        open = true;
        reader = new Thread(this::readLoop, "printer-reader");
        reader.setDaemon(true);
        reader.start();
        if (sock != null) log.log("Verbunden & verschlüsselt ✓");
    }

    private void handshake() throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                writeFrame(0xFF, 16, 3, 0, 0, false, ENC_AES, "hello".getBytes(StandardCharsets.US_ASCII));
                Frame info = readFrame();
                if ((info.channel & 0xFF) != 0xFF || info.interactive != 17 || info.body.length != 36)
                    throw new IOException("Unerwartete Antwort (Kanal " + (info.channel & 0xFF) + ", Typ " + info.interactive + ", " + info.body.length + " Bytes)");
                String p = new String(info.body, 4, 16, StandardCharsets.US_ASCII);
                String ra = new String(info.body, 20, 16, StandardCharsets.US_ASCII);
                BigInteger P = new BigInteger(p, 16), RA = new BigInteger(ra, 16);
                BigInteger b = rnd(P.subtract(BigInteger.valueOf(2)));
                BigInteger RB = BigInteger.valueOf(2).modPow(b, P);
                BigInteger K = RA.modPow(b, P);
                byte[] rb = RB.toString(16).toUpperCase().getBytes(StandardCharsets.US_ASCII);
                if (rb.length < 16) { byte[] t = new byte[16]; java.util.Arrays.fill(t, (byte) '0'); System.arraycopy(rb, 0, t, 16 - rb.length, rb.length); rb = t; }
                byte[] k = K.toString(16).toUpperCase().getBytes(StandardCharsets.US_ASCII);
                if (k.length < 16) { byte[] t = new byte[16]; System.arraycopy(k, 0, t, 0, k.length); k = t; }
                key = java.util.Arrays.copyOf(k, 16);
                byte[] encP = aes(true, p.getBytes(StandardCharsets.US_ASCII));
                byte[] body = new byte[32];
                System.arraycopy(rb, 0, body, 0, 16);
                System.arraycopy(encP, 0, body, 16, 16);
                writeFrame(0xFF, 18, 3, 0, 0, false, ENC_AES, body);
                Frame ok = readFrame();
                String r = new String(trimZero(ok.body), StandardCharsets.US_ASCII);
                if ((ok.channel & 0xFF) == 0xFF && ok.interactive == 19 && r.equalsIgnoreCase("ok")) return;
                throw new IOException("Drucker lehnt ab (" + r + ")");
            } catch (IOException e) {
                last = e;
                log.log("Handshake-Versuch " + attempt + " fehlgeschlagen: " + e.getMessage());
            }
        }
        throw last;
    }

    private static BigInteger rnd(BigInteger max) {
        SecureRandom r = new SecureRandom();
        BigInteger two = BigInteger.valueOf(2), x;
        do { x = new BigInteger(max.bitLength(), r); } while (x.compareTo(max) >= 0 || x.compareTo(two) <= 0);
        return x;
    }

    void close() {
        open = false;
        try { if (conn != null) conn.close(); } catch (IOException ignored) { }
        sock = null; conn = null;
        synchronized (answers) { answers.notifyAll(); }
    }

    // ------------------------------------------------------------------ Befehle

    JSONObject call(String method, Object params, int timeoutMs) throws IOException {
        if (!isOpen()) throw new IOException("Nicht verbunden");
        int id;
        synchronized (this) { id = nextId++; }
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("method", method);
            o.put("params", params == null ? new JSONObject() : params);
            o.put("spec_type", bt ? 1 : 0);
            byte[] data = o.toString().getBytes(StandardCharsets.UTF_8);
            log.log("→ " + o);
            if (bt) {
                int total = (data.length + BT_JSON_CHUNK - 1) / BT_JSON_CHUNK;
                synchronized (this) {
                    for (int i = 0; i < total; i++) {
                        int off = i * BT_JSON_CHUNK, len = Math.min(BT_JSON_CHUNK, data.length - off);
                        byte[] part = java.util.Arrays.copyOfRange(data, off, off + len);
                        rawWrite(frame(i + 1, 1, 6, 3, total, i + 1, false, 0, part));
                    }
                }
            } else {
                if (data.length > 1008) throw new IOException("Befehl zu lang");
                writeFrame(1, 6, 3, 0, 0, false, ENC_AES, aes(true, data));
            }
        } catch (org.json.JSONException e) { throw new IOException(e.getMessage()); }
        long end = System.currentTimeMillis() + timeoutMs;
        synchronized (answers) {
            while (!answers.containsKey(id)) {
                long left = end - System.currentTimeMillis();
                if (left <= 0 || !open) break;
                try { answers.wait(left); } catch (InterruptedException e) { throw new IOException("Abgebrochen"); }
            }
            JSONObject a = answers.remove(id);
            if (a == null) throw new IOException(open ? "Keine Antwort vom Drucker (" + method + ")" : "Verbindung getrennt");
            return a;
        }
    }

    /** Schickt die Bilddatei in Blöcken zu je 892 Bytes (+ Auftragsnummer). */
    void sendFile(int jobId, byte[] file, Progress p) throws IOException {
        int total = (file.length + CHUNK - 1) / CHUNK;
        log.log("Sende " + file.length + " Bytes in " + total + " Paketen …");
        for (int i = 0; i < total; i++) {
            int off = i * CHUNK, len = Math.min(CHUNK, file.length - off);
            byte[] body = new byte[4 + len];
            le32(body, 0, jobId);
            System.arraycopy(file, off, body, 4, len);
            if (bt) rawWrite(frame(i + 1, 2, 6, 2, total, i + 1, true, 0, body));
            else writeFrame(2, 6, 2, total, i + 1, true, ENC_AES, aes(true, body));
            if (p != null) p.on(off + len, file.length);
        }
        log.log("Datei vollständig gesendet");
    }

    // ------------------------------------------------------------------ Empfang

    private void readLoop() {
        String why = "Verbindung beendet";
        try {
            while (open) {
                Frame f = readFrame();
                if (f.interactive == 5) continue; // Herzschlag des Druckers
                byte[] plain = (f.enc == ENC_AES && key != null) ? trimZero(aes(false, f.body)) : trimZero(f.body);
                synchronized (textBuf) {
                    textBuf.write(plain, 0, plain.length);
                    String s = new String(textBuf.toByteArray(), StandardCharsets.UTF_8).trim();
                    JSONObject o;
                    try { o = new JSONObject(s); } catch (org.json.JSONException e) {
                        if (textBuf.size() > 64 * 1024) textBuf.reset();
                        continue; // auf weitere Teile warten
                    }
                    textBuf.reset();
                    log.log("← " + s);
                    if (o.has("id") && !o.optString("method").startsWith("event")) {
                        synchronized (answers) { answers.put(o.optInt("id"), o); answers.notifyAll(); }
                    } else if (events != null) events.onEvent(o);
                }
            }
        } catch (Exception e) {
            if (open) why = e.getMessage() == null ? e.toString() : e.getMessage();
        }
        boolean was = open;
        close();
        if (was) { log.log("Getrennt: " + why); if (events != null) events.onClosed(why); }
    }

    static final class Frame { byte channel; int interactive; int enc; byte[] body; }

    private Frame readFrame() throws IOException {
        // Anfang suchen: 7E 64 00
        int b;
        int state = 0;
        while (true) {
            b = in.read();
            if (b < 0) throw new IOException("Verbindung geschlossen");
            if (state == 0) { if (b == 0x7E) state = 1; }
            else if (state == 1) { state = (b == TYPE) ? 2 : (b == 0x7E ? 1 : 0); }
            else { if (b == 0) break; state = (b == 0x7E) ? 1 : 0; }
        }
        byte[] head = new byte[22];
        head[0] = MARK; head[1] = TYPE; head[2] = 0;
        readFully(head, 3, 17);
        int flags = (head[18] & 0xFF) | ((head[19] & 0xFF) << 8);
        int len = flags & 0x3FF;
        byte[] rest = new byte[len + 2];
        readFully(rest, 0, rest.length);
        if (rest[len + 1] != MARK) throw new IOException("Rahmenende fehlt");
        Frame f = new Frame();
        f.channel = head[3];
        f.interactive = head[4];
        f.enc = (flags >> 10) & 7;
        f.body = java.util.Arrays.copyOf(rest, len);
        return f;
    }

    private void readFully(byte[] buf, int off, int len) throws IOException {
        while (len > 0) {
            int n = in.read(buf, off, len);
            if (n < 0) throw new IOException("Verbindung geschlossen");
            off += n; len -= n;
        }
    }

    // ------------------------------------------------------------------ Rahmen bauen

    static byte[] frame(int sn, int channel, int interactive, int dtype, int total, int index, boolean file, int enc, byte[] body) {
        int len = body.length & 0x3FF;
        byte[] f = new byte[len + 22];
        f[0] = MARK; f[1] = TYPE; f[2] = 0;
        f[3] = (byte) channel; f[4] = (byte) interactive; f[5] = (byte) dtype;
        le32(f, 6, 0);
        le32(f, 10, sn);
        le16(f, 14, total);
        le16(f, 16, index);
        int flags = (file ? 0x2000 : 0) | ((enc & 7) << 10) | len;
        le16(f, 18, flags);
        System.arraycopy(body, 0, f, 20, len);
        byte sum = 0;
        for (int i = 1; i < len + 20; i++) sum += f[i];
        f[len + 20] = sum;
        f[len + 21] = MARK;
        return f;
    }

    private synchronized void writeFrame(int channel, int interactive, int dtype, int total, int index, boolean file, int enc, byte[] body) throws IOException {
        if (body.length > 1023) throw new IOException("Paket zu groß");
        byte[] f = frame(sn++, channel, interactive, dtype, total, index, file, enc, body);
        out.write(f);
        out.flush();
    }

    private synchronized void rawWrite(byte[] f) throws IOException {
        out.write(f);
        out.flush();
    }

    private byte[] aes(boolean enc, byte[] data) throws IOException {
        try {
            Cipher c = Cipher.getInstance("AES/ECB/NoPadding");
            c.init(enc ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"));
            int n = data.length;
            if (n % 16 != 0) n += 16 - n % 16;
            return c.doFinal(java.util.Arrays.copyOf(data, n));
        } catch (Exception e) { throw new IOException("Verschlüsselung: " + e.getMessage()); }
    }

    static byte[] trimZero(byte[] b) {
        int n = b.length;
        for (int i = 0; i < b.length; i++) if (b[i] == 0) { n = i; break; }
        return java.util.Arrays.copyOf(b, n);
    }

    static void le16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }
    static void le32(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); b[o + 2] = (byte) (v >> 16); b[o + 3] = (byte) (v >> 24); }

    // ------------------------------------------------------------------ Hilfen für Befehle

    static JSONArray arr(Object... v) { JSONArray a = new JSONArray(); for (Object o : v) a.put(o); return a; }

    /** Fehlercode aus einer Antwort (0 = ok). */
    static int errorCode(JSONObject a) {
        if (a == null) return -1;
        JSONObject e = a.optJSONObject("error");
        if (e != null) return e.optInt("code", -1);
        Object r = a.opt("result");
        if (r instanceof JSONObject && ((JSONObject) r).has("error-code")) return ((JSONObject) r).optInt("error-code");
        if (r instanceof JSONObject && ((JSONObject) r).has("code")) return ((JSONObject) r).optInt("code");
        return a.optInt("code", 0);
    }
}
