package de.hitzler.bildwerk;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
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
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    static final int REQ_PICK = 21, REQ_NOTIF = 22, REQ_BT = 23, REQ_MEDIA_LOC = 24, REQ_LOC = 25, REQ_ALL = 26;
    Uri photoUri;
    TextView wetterLine;
    volatile boolean wetterLaedt;
    boolean askedMediaLoc;
    Runnable afterLocPermission;
    static final java.util.UUID SPP = java.util.UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");

    final Handler ui = new Handler(Looper.getMainLooper());
    final ExecutorService bg = Executors.newSingleThreadExecutor();
    final ExecutorService poll = Executors.newSingleThreadExecutor();
    SharedPreferences prefs;
    String version = "1.0";
    long versionCode = 1;

    FrameLayout root;
    LinearLayout shell;
    TextView title, subtitle;
    final View[] pageViews = new View[4];
    final LinearLayout[] navItems = new LinearLayout[4];
    int current = 0;
    View infoOverlay;
    TextView[] permStatus, infoPerm;

    // Drucker
    final List<String> logLines = new ArrayList<>();
    PrinterLink link;
    int ptype = 0; // 0 = Liene Photo Printer (WLAN), 1 = Pearl N200 Pro (Bluetooth)
    TextView[] typeChips;
    LinearLayout wlanBox, btBox, btList;
    TextView cleanBtn;
    volatile boolean busy;
    TextView connState, connState2, infoText;
    View connDot, connDot2;
    LinearLayout foundList;
    EditText ipField, portField;
    JSONObject deviceInfo;

    // Drucken
    CropView crop;
    Bitmap photo;
    int format = 0, copies = 1;
    TextView[] formatChips;
    TextView copiesText, orientChip, fitChip, autoChip, printBtn, pickBtn, printStatus;
    Bitmap thumbBmp;
    LinearLayout thumbRow;
    TextView[] catChips;
    int rahmenCat = 0;
    EditText captionField;
    final List<View> thumbs = new ArrayList<>();
    boolean captionEdited;
    LinearLayout layerList;
    TextView capStyleBtn;
    ProgressBar printBar;
    LinearLayout progressCard;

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
        format = prefs.getInt("format" + ptype, 0);
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
        else w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        buildShell();
        setContentView(root);
        showIntro();
        handleShare(getIntent());
        bg.execute(this::checkUpdate);
        if (prefs.getBoolean("autoConnect", true)) ui.postDelayed(() -> {
            if (ptype == 1 && prefs.getString("btMac", null) != null && btAllowed()) connectBt(prefs.getString("btMac", null), false);
            else if (ptype == 0 && prefs.getString("host", null) != null) connect(prefs.getString("host", null), prefs.getInt("port", PrinterLink.DEFAULT_PORT), false);
        }, 1500);
    }

    void makeLink() {
        if (link != null) link.close();
        link = new PrinterLink(this::log, ptype == 1);
        link.setEvents(new PrinterLink.Events() {
            public void onEvent(JSONObject o) { ui.post(() -> onPrinterEvent(o)); }
            public void onClosed(String why) { ui.post(() -> updateConn()); }
        });
    }

    void setPrinterType(int t) {
        if (busy) { toast("Bitte warten, bis der Druck fertig ist"); return; }
        if (t != ptype) {
            ptype = t;
            prefs.edit().putInt("ptype", t).apply();
            makeLink();
            deviceInfo = null;
            format = prefs.getInt("format" + ptype, 0);
            if (infoText != null) infoText.setText("Verbinde dich, um Modell, Firmware und Papier zu sehen.");
        }
        if (t == 1 && !btAllowed()) askBt();
        updatePrinterUi();
        updatePrintUi();
        updateConn();
    }

    void updatePrinterUi() {
        if (typeChips == null) return;
        for (int i = 0; i < 2; i++) Ui.setChip(this, typeChips[i], i == ptype);
        wlanBox.setVisibility(ptype == 0 ? View.VISIBLE : View.GONE);
        btBox.setVisibility(ptype == 1 ? View.VISIBLE : View.GONE);
        cleanBtn.setVisibility(ptype == 0 ? View.VISIBLE : View.GONE);
        View wl = (View) wlanBox.getTag();
        if (wl != null) wl.setVisibility(ptype == 0 ? View.VISIBLE : View.GONE);
        if (ptype == 1) refreshBonded();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handleShare(i); }

    @Override protected void onResume() { super.onResume(); refreshPermStatus(); updateConn(); }

    @Override protected void onDestroy() {
        super.onDestroy();
        link.close();
        bg.shutdownNow(); poll.shutdownNow();
    }

    @Override public void onBackPressed() {
        if (infoOverlay != null) { closeInfo(); return; }
        if (current != 0) { showPage(0); return; }
        super.onBackPressed();
    }

    int dp(float v) { return Ui.dp(this, v); }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    void log(String s) {
        String line = new SimpleDateFormat("HH:mm:ss", Locale.GERMANY).format(new Date()) + "  " + s;
        synchronized (logLines) {
            logLines.add(line.length() > 600 ? line.substring(0, 600) + " …" : line);
            while (logLines.size() > 400) logLines.remove(0);
        }
    }

    // ------------------------------------------------------------------ Grundgerüst

    CharSequence titleWithVersion(String name, float rel) {
        SpannableStringBuilder s = new SpannableStringBuilder(name);
        int st = s.length();
        s.append(" ").append(version);
        s.setSpan(new SuperscriptSpan(), st, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new RelativeSizeSpan(rel), st, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(Ui.MUTED), st, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    void buildShell() {
        root = new FrameLayout(this);
        root.setBackground(Ui.pageBg());
        shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        root.addView(shell, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(20), dp(14), dp(20), dp(6));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        head.addView(logo, Ui.lpm(this, dp(40), dp(40), 0, 0, 10, 0));
        LinearLayout tcol = new LinearLayout(this);
        tcol.setOrientation(LinearLayout.VERTICAL);
        title = Ui.text(this, titleWithVersion("BildWerk", 0.45f), 26, Ui.TEXT, Ui.XBOLD);
        subtitle = Ui.text(this, "", 13, Ui.MUTED, Ui.REG);
        tcol.addView(title);
        tcol.addView(subtitle);
        head.addView(tcol, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(10), dp(6), dp(12), dp(6));
        pill.setBackground(Ui.round(Ui.CARD2, dp(16), Ui.LINE, dp(1)));
        connDot = new View(this);
        pill.addView(connDot, Ui.lpm(this, dp(8), dp(8), 0, 0, 7, 0));
        connState = Ui.text(this, "", 12, Ui.MUTED, Ui.SEMI);
        pill.addView(connState);
        pill.setOnClickListener(v -> showPage(1));
        head.addView(pill);
        shell.addView(head);

        FrameLayout pages = new FrameLayout(this);
        shell.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));
        pageViews[0] = buildPrintPage();
        pageViews[1] = buildPrinterPage();
        pageViews[2] = buildSettingsPage();
        pageViews[3] = buildFeedbackPage();
        for (View v : pageViews) { v.setVisibility(View.GONE); pages.addView(v, new FrameLayout.LayoutParams(-1, -1)); }

        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(dp(6), dp(6), dp(6), dp(6));
        nav.setBackground(Ui.round(0xF0110E09, dp(26), Ui.LINE, dp(1)));
        String[] names = {"Drucken", "Drucker", "Einstellungen", "Feedback"};
        int[] glyphs = {Ui.Glyph.PHOTO, Ui.Glyph.PRINTER, Ui.Glyph.SETTINGS, Ui.Glyph.FEEDBACK};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout it = new LinearLayout(this);
            it.setOrientation(LinearLayout.VERTICAL);
            it.setGravity(Gravity.CENTER);
            it.setPadding(0, dp(7), 0, dp(6));
            it.addView(new Ui.Glyph(this, glyphs[i]), new LinearLayout.LayoutParams(dp(24), dp(24)));
            TextView t = Ui.text(this, names[i], 11, Ui.MUTED, Ui.SEMI);
            t.setSingleLine(true);
            it.addView(t, Ui.lpm(this, -2, -2, 0, 3, 0, 0));
            it.setOnClickListener(v -> showPage(idx));
            navItems[i] = it;
            nav.addView(it, new LinearLayout.LayoutParams(0, -2, 1));
        }
        shell.addView(nav, Ui.lpm(this, -1, -2, 12, 0, 12, 10));

        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int t, bt, l, r;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets s = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = ins.getInsets(WindowInsets.Type.ime());
                t = s.top; l = s.left; r = s.right; bt = Math.max(s.bottom, ime.bottom);
            } else {
                t = ins.getSystemWindowInsetTop(); bt = ins.getSystemWindowInsetBottom();
                l = ins.getSystemWindowInsetLeft(); r = ins.getSystemWindowInsetRight();
            }
            shell.setPadding(l, t, r, bt);
            if (infoOverlay != null) infoOverlay.setPadding(l, t, r, bt);
            return ins;
        });
        showPage(0);
        updateConn();
    }

    void showPage(int i) {
        current = i;
        for (int k = 0; k < 4; k++) {
            pageViews[k].setVisibility(k == i ? View.VISIBLE : View.GONE);
            boolean on = k == i;
            ((Ui.Glyph) navItems[k].getChildAt(0)).setColor(on ? Ui.GOLD : Ui.MUTED);
            ((TextView) navItems[k].getChildAt(1)).setTextColor(on ? Ui.GOLD : Ui.MUTED);
            navItems[k].setBackground(on ? Ui.round(0x22D4AF37, dp(20), 0, 0) : null);
        }
        String[] subs = {"Fotos drucken – einfach & auf Deutsch", "Verbindung, Status & Wartung", "So arbeitet BildWerk", "Sag mir, was besser werden soll"};
        subtitle.setText(subs[i]);
        pageViews[i].setAlpha(0f);
        pageViews[i].animate().alpha(1f).setDuration(180).start();
    }

    ScrollView scrollPage(LinearLayout content) {
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(20));
        sv.addView(content);
        return sv;
    }

    LinearLayout section(LinearLayout p, String t) {
        p.addView(Ui.text(this, t, 13, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -1, -2, 4, p.getChildCount() == 0 ? 4 : 18, 0, 8));
        LinearLayout c = Ui.card(this);
        p.addView(c);
        return c;
    }

    LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    void addPair(LinearLayout parent, View a, View b, int top) {
        LinearLayout r = row();
        r.addView(a, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(10);
        r.addView(b, lp);
        parent.addView(r, Ui.lpm(this, -1, -2, 0, top, 0, 0));
    }

    // ------------------------------------------------------------------ Seite „Drucken“

    View buildPrintPage() {
        LinearLayout p = new LinearLayout(this);
        ScrollView sv = scrollPage(p);

        crop = new CropView(this);
        if (prefs.getBoolean("keepFrame", true)) {
            crop.rahmen = Rahmen.byKind(prefs.getInt("rahmen", Rahmen.OHNE));
            crop.text = prefs.getString("rahmenText", crop.rahmen.defaultText());
        }
        crop.onChanged = this::refreshThumbs;
        crop.capFont = prefs.getInt("capFont", -1);
        crop.capColor = prefs.getInt("capColor", 0);
        crop.onLayerTap = t -> editText(t, false);
        crop.onCaptionTap = this::editCaption;
        crop.onEmptyTap = this::pickPhoto;
        FrameLayout cf = new FrameLayout(this);
        cf.addView(crop, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout empty = new LinearLayout(this);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        Ui.Glyph g = new Ui.Glyph(this, Ui.Glyph.PHOTO);
        g.setColor(Ui.GOLD);
        empty.addView(g, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView et = Ui.text(this, "Tippe hier, um ein Foto zu wählen", 15, Ui.TEXT, Ui.SEMI);
        et.setGravity(Gravity.CENTER);
        empty.addView(et, Ui.lpm(this, -2, -2, 0, 10, 0, 2));
        TextView es = Ui.text(this, "oder teile ein Bild aus der Galerie an BildWerk", 12, Ui.MUTED, Ui.REG);
        es.setGravity(Gravity.CENTER);
        empty.addView(es);
        empty.setClickable(false);
        cf.addView(empty, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        empty.setTag("empty");
        p.addView(cf, Ui.lp(-1, -2));
        TextView hint = Ui.text(this, "Ziehen zum Verschieben · zwei Finger zum Zoomen", 12, Ui.MUTED, Ui.REG);
        hint.setGravity(Gravity.CENTER);
        hint.setTag("hint");
        hint.setVisibility(View.GONE);
        p.addView(hint, Ui.lpm(this, -1, -2, 0, 4, 0, 0));

        // Werkzeuge direkt unter der Vorschau
        LinearLayout tools = row();
        autoChip = Ui.chip(this, "✨ Auto-Zuschnitt");
        autoChip.setOnClickListener(v -> {
            if (photo == null) { pickPhoto(); return; }
            int n = crop.autoCrop();
            toast(n > 0 ? (n == 1 ? "Gesicht erkannt – Ausschnitt angepasst" : n + " Gesichter erkannt – Ausschnitt angepasst") : "Automatisch mittig zugeschnitten");
            updatePrintUi();
        });
        fitChip = Ui.chip(this, "");
        fitChip.setOnClickListener(v -> { crop.fit = !crop.fit; crop.zoom = 1f; crop.cx = 0.5f; crop.cy = 0.5f; crop.invalidate(); updatePrintUi(); });
        orientChip = Ui.chip(this, "");
        orientChip.setOnClickListener(v -> { crop.landscape = !crop.landscape; crop.requestLayout(); crop.invalidate(); updatePrintUi(); });
        tools.addView(autoChip, Ui.lpm(this, -2, -2, 0, 0, 8, 0));
        tools.addView(fitChip, Ui.lpm(this, -2, -2, 0, 0, 8, 0));
        tools.addView(orientChip);
        android.widget.HorizontalScrollView ts = new android.widget.HorizontalScrollView(this);
        ts.setHorizontalScrollBarEnabled(false);
        ts.addView(tools);
        p.addView(ts, Ui.lpm(this, -1, -2, 0, 10, 0, 0));

        // Rahmen
        LinearLayout cr0 = section(p, "Rahmen");
        LinearLayout cats = row();
        catChips = new TextView[Rahmen.KATEGORIEN.length];
        for (int i = 0; i < catChips.length; i++) {
            final int idx = i;
            catChips[i] = Ui.chip(this, Rahmen.KATEGORIEN[i]);
            catChips[i].setOnClickListener(v -> { rahmenCat = idx; buildThumbs(); });
            cats.addView(catChips[i], Ui.lpm(this, -2, -2, 0, 0, 6, 0));
        }
        android.widget.HorizontalScrollView cs = new android.widget.HorizontalScrollView(this);
        cs.setHorizontalScrollBarEnabled(false);
        cs.addView(cats);
        cr0.addView(cs);
        thumbRow = row();
        thumbRow.setGravity(Gravity.TOP);
        android.widget.HorizontalScrollView th = new android.widget.HorizontalScrollView(this);
        th.setHorizontalScrollBarEnabled(false);
        th.addView(thumbRow);
        cr0.addView(th, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        wetterLine = Ui.button(this, "", false);
        wetterLine.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        wetterLine.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
        wetterLine.setOnClickListener(v -> {
            if (photo == null) { toast("Bitte zuerst ein Foto wählen"); return; }
            if (Rahmen.wetter == null && !wetterLaedt) loadWeather(true); else ortSheet();
        });
        wetterLine.setVisibility(View.GONE);
        cr0.addView(wetterLine, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        captionField = Ui.input(this, "Text auf dem Rahmen", false);
        captionField.setText(crop.text);
        captionField.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence q, int a1, int b1, int c1) { }
            public void onTextChanged(CharSequence q, int a1, int b1, int c1) { }
            public void afterTextChanged(android.text.Editable e) {
                crop.text = e.toString();
                captionEdited = true;
                prefs.edit().putString("rahmenText", crop.text).apply();
                crop.invalidate();
                refreshThumbs();
            }
        });
        LinearLayout capRow = row();
        capRow.addView(captionField, new LinearLayout.LayoutParams(0, -2, 1));
        capStyleBtn = Ui.button(this, "Aa", false);
        capStyleBtn.setTypeface(Schriften.get(5));
        capStyleBtn.setOnClickListener(v -> editCaption());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(64), -2);
        clp.leftMargin = dp(8);
        capRow.addView(capStyleBtn, clp);
        cr0.addView(capRow, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        buildThumbs();

        // Texte aufs Bild
        LinearLayout ctx = section(p, "Texte aufs Bild");
        ctx.addView(Ui.text(this, "Antippen zum Bearbeiten, ziehen zum Verschieben, zwei Finger für die Größe.", 12, Ui.MUTED, Ui.REG));
        layerList = new LinearLayout(this);
        layerList.setOrientation(LinearLayout.VERTICAL);
        ctx.addView(layerList);
        TextView addTxt = Ui.button(this, "+  Text hinzufügen", true);
        addTxt.setOnClickListener(v -> {
            if (photo == null) { toast("Bitte zuerst ein Foto wählen"); return; }
            TextEbene t = new TextEbene();
            t.y = crop.layers.isEmpty() ? 0.16f : Math.min(0.85f, 0.16f + 0.14f * crop.layers.size());
            crop.layers.add(t);
            crop.invalidate();
            refreshLayers();
            editText(t, true);
        });
        ctx.addView(addTxt, Ui.lpm(this, -1, -2, 0, 12, 0, 0));

        // Format
        LinearLayout c1 = section(p, "Papier");
        LinearLayout fr = row();
        formatChips = new TextView[2];
        for (int i = 0; i < formatChips.length; i++) {
            final int idx = i;
            formatChips[i] = Ui.chip(this, Texte.FORMAT_NAMEN[ptype][i]);
            formatChips[i].setOnClickListener(v -> setFormat(idx));
            fr.addView(formatChips[i], Ui.lpm(this, -2, -2, 0, 0, 6, 0));
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(fr);
        c1.addView(hs);

        // Kopien
        LinearLayout c2 = section(p, "Kopien");
        LinearLayout cr = row();
        TextView minus = Ui.button(this, "–", false);
        TextView plus = Ui.button(this, "+", false);
        copiesText = Ui.text(this, "1", 22, Ui.TEXT, Ui.XBOLD);
        copiesText.setGravity(Gravity.CENTER);
        cr.addView(minus, new LinearLayout.LayoutParams(dp(64), -2));
        cr.addView(copiesText, new LinearLayout.LayoutParams(0, -2, 1));
        cr.addView(plus, new LinearLayout.LayoutParams(dp(64), -2));
        minus.setOnClickListener(v -> { copies = Math.max(1, copies - 1); updatePrintUi(); });
        plus.setOnClickListener(v -> { copies = Math.min(20, copies + 1); updatePrintUi(); });
        c2.addView(cr);

        // Fortschritt
        progressCard = Ui.card(this);
        printStatus = Ui.text(this, "", 14, Ui.TEXT, Ui.SEMI);
        printBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        printBar.setMax(1000);
        printBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.GOLD));
        printBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2A2418));
        progressCard.addView(printStatus);
        progressCard.addView(printBar, Ui.lpm(this, -1, dp(8), 0, 10, 0, 0));
        progressCard.setVisibility(View.GONE);
        p.addView(progressCard, Ui.lpm(this, -1, -2, 0, 16, 0, 0));

        pickBtn = Ui.button(this, "Anderes Foto", false);
        printBtn = Ui.button(this, "Drucken", true);
        pickBtn.setOnClickListener(v -> pickPhoto());
        printBtn.setOnClickListener(v -> startPrint());
        addPair(p, pickBtn, printBtn, 18);
        TextView shareBtn = Ui.button(this, "Teilen", false);
        TextView saveBtn = Ui.button(this, "In Galerie speichern", false);
        shareBtn.setOnClickListener(v -> exportImage(true));
        saveBtn.setOnClickListener(v -> exportImage(false));
        addPair(p, shareBtn, saveBtn, 10);
        updatePrintUi();
        return sv;
    }

    void setFormat(int i) {
        format = i;
        prefs.edit().putInt("format" + ptype, i).apply();
        int[] f = Texte.FORMATE[ptype][i];
        crop.aspect = f[2] / (float) f[1];
        crop.requestLayout(); crop.invalidate();
        updatePrintUi();
    }

    void updatePrintUi() {
        if (formatChips == null) return;
        if (format >= Texte.FORMATE[ptype].length) format = 0;
        int[] f = Texte.FORMATE[ptype][format];
        crop.aspect = f[2] / (float) f[1];
        for (int i = 0; i < formatChips.length; i++) { formatChips[i].setText(Texte.FORMAT_NAMEN[ptype][i]); Ui.setChip(this, formatChips[i], i == format); }
        orientChip.setText(crop.landscape ? "⟲ Querformat" : "⟲ Hochformat");
        fitChip.setText(crop.fit ? "Ganzes Bild" : "Füllen");
        for (TextView t : new TextView[]{orientChip, fitChip, autoChip}) { Ui.setChip(this, t, false); t.setTextColor(Ui.GOLD); }
        refreshThumbs();
        if (ptype == 1 && copies > 9) copies = 9;
        copiesText.setText(String.valueOf(copies));
        View root0 = (View) crop.getParent();
        View empty = root0.findViewWithTag("empty");
        if (empty != null) empty.setVisibility(photo == null ? View.VISIBLE : View.GONE);
        View hint = pageViews[0] == null ? null : pageViews[0].findViewWithTag("hint");
        if (hint != null) hint.setVisibility(photo == null ? View.GONE : View.VISIBLE);
        pickBtn.setText(photo == null ? "Foto wählen" : "Anderes Foto");
        printBtn.setText(busy ? "Druckt …" : (copies > 1 ? copies + "× drucken" : "Drucken"));
        printBtn.setAlpha(photo == null || busy ? 0.45f : 1f);
    }

    void pickPhoto() {
        // Galerie-App bevorzugen: dort bleibt der Aufnahmeort (für Wetter-Rahmen) erhalten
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
        if (u != null) { loadPhoto(u); showPage(0); }
    }

    void loadPhoto(Uri u) {
        bg.execute(() -> {
            try {
                ImageDecoder.Source src = ImageDecoder.createSource(getContentResolver(), u);
                Bitmap b = ImageDecoder.decodeBitmap(src, (dec, info, s) -> {
                    int w = info.getSize().getWidth(), h = info.getSize().getHeight(), m = Math.max(w, h);
                    if (m > 2600) { float f = 2600f / m; dec.setTargetSize(Math.round(w * f), Math.round(h * f)); }
                    dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                float tf = 360f / Math.max(b.getWidth(), b.getHeight());
                Bitmap tb = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * tf)), Math.max(1, Math.round(b.getHeight() * tf)), true);
                ui.post(() -> {
                    photo = b; thumbBmp = tb; photoUri = u;
                    Rahmen.wetter = null;
                    crop.setBitmap(b);
                    crop.autoCrop();
                    updatePrintUi();
                    if (crop.rahmen.isWetter()) loadWeather(true);
                    updateWetterLine();
                });
            } catch (Exception e) { ui.post(() -> toast("Bild konnte nicht geladen werden: " + e.getMessage())); }
        });
    }

    @Override protected void onActivityResult(int rc, int res, Intent data) {
        super.onActivityResult(rc, res, data);
        if (rc == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null) loadPhoto(data.getData());
    }

    /** Rahmen-Vorschaubilder der gewählten Kategorie aufbauen. */
    void buildThumbs() {
        for (int i = 0; i < catChips.length; i++) Ui.setChip(this, catChips[i], i == rahmenCat);
        thumbRow.removeAllViews();
        thumbs.clear();
        for (Rahmen r : Rahmen.ALLE) {
            if (rahmenCat != 0 && !r.cat.equals(Rahmen.KATEGORIEN[rahmenCat])) continue;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(5), dp(5), dp(5), dp(6));
            View t = new View(this) {
                @Override protected void onDraw(android.graphics.Canvas c) {
                    float ratio = crop.paperRatio(), W = getWidth(), H = getHeight();
                    float pw = W, ph = W / ratio;
                    if (ph > H) { ph = H; pw = H * ratio; }
                    android.graphics.RectF pap = new android.graphics.RectF((W - pw) / 2, (H - ph) / 2, (W + pw) / 2, (H + ph) / 2);
                    String txt = r == crop.rahmen ? crop.text : r.defaultText();
                    float zf = r == crop.rahmen ? crop.zoom : 1f, xf = r == crop.rahmen ? crop.cx : 0.5f, yf = r == crop.rahmen ? crop.cy : 0.5f;
                    if (r == crop.rahmen) CropView.compose(c, pap, thumbBmp, r, txt, xf, yf, zf, crop.fit, crop.capFont, crop.capColor, null);
                    else CropView.compose(c, pap, thumbBmp, r, txt, xf, yf, zf, crop.fit);
                }
            };
            col.addView(t, new LinearLayout.LayoutParams(dp(74), dp(92)));
            TextView n = Ui.text(this, r.name, 11, Ui.MUTED, Ui.SEMI);
            n.setGravity(Gravity.CENTER);
            n.setSingleLine(true);
            col.addView(n, new LinearLayout.LayoutParams(dp(84), -2));
            col.setTag(r);
            col.setOnClickListener(v -> selectRahmen(r));
            thumbRow.addView(col, Ui.lpm(this, -2, -2, 0, 0, 6, 0));
            thumbs.add(col);
        }
        refreshThumbs();
    }

    void selectRahmen(Rahmen r) {
        boolean keepText = captionEdited && r.hasText() && crop.rahmen.hasText() && !crop.text.equals(crop.rahmen.defaultText());
        crop.rahmen = r;
        if (!keepText) {
            crop.text = r.defaultText();
            captionField.setText(crop.text);
            captionEdited = false;
        }
        prefs.edit().putInt("rahmen", r.kind).putString("rahmenText", crop.text).apply();
        crop.clamp();
        crop.invalidate();
        refreshThumbs();
        updateWetterLine();
        if (r.isWetter() && photo != null && Rahmen.wetter == null && !wetterLaedt) loadWeather(true);
    }

    // ------------------------------------------------------------------ Wetter zum Aufnahmezeitpunkt

    void updateWetterLine() {
        if (wetterLine == null) return;
        boolean show = crop.rahmen.isWetter();
        wetterLine.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        Wetter.Info w = Rahmen.wetter;
        if (photo == null) wetterLine.setText("☁  Wetter erscheint, sobald ein Foto gewählt ist");
        else if (wetterLaedt) wetterLine.setText("☁  Wetter zum Aufnahmezeitpunkt wird geladen …");
        else if (w == null) wetterLine.setText("☁  Tippen, um Ort & Zeit der Aufnahme zu wählen");
        else wetterLine.setText("☀  " + Wetter.tempText(w) + " · " + Wetter.text(w.code) + " · " + (w.ort.isEmpty() ? "?" : w.ort) + " · "
                + Wetter.fmt(w, Wetter.DATUM_KURZ, "") + " " + Wetter.fmt(w, Wetter.UHR, "") + "   ✎");
    }

    void applyWeather(Wetter.Info w) {
        Rahmen.wetter = w;
        if (crop.rahmen.isWetter() && (!captionEdited || crop.text.isEmpty() || crop.text.equals("Ort"))) {
            crop.text = crop.rahmen.defaultText();
            captionField.setText(crop.text);
            captionEdited = false;
        }
        crop.invalidate();
        refreshThumbs();
        updateWetterLine();
    }

    /** Liest Zeit & Ort aus dem Foto und lädt das Wetter. Fehlt der Ort, wird nachgefragt. */
    void loadWeather(boolean interactive) {
        if (photoUri == null) return;
        if (Build.VERSION.SDK_INT >= 29 && !askedMediaLoc && checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askedMediaLoc = true;
            requestPermissions(new String[]{Manifest.permission.ACCESS_MEDIA_LOCATION}, REQ_MEDIA_LOC);
            return;
        }
        wetterLaedt = true;
        updateWetterLine();
        final Uri u = photoUri;
        bg.execute(() -> {
            java.time.LocalDateTime[] zeit = new java.time.LocalDateTime[1];
            double[] ll = null;
            Uri[] tries = {null, u};
            try {
                if ("media".equals(u.getAuthority()) && checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED)
                    tries[0] = MediaStore.setRequireOriginal(u);
            } catch (Exception ignored) { }
            for (Uri t : tries) {
                if (t == null) continue;
                try (java.io.InputStream in = getContentResolver().openInputStream(t)) {
                    if (in == null) continue;
                    ll = Wetter.exif(in, zeit);
                    log("Fotodaten: Zeit " + zeit[0] + ", Ort " + (ll == null ? "–" : ll[0] + ", " + ll[1]));
                    break;
                } catch (Exception e) { log("EXIF: " + e.getMessage()); }
            }
            final java.time.LocalDateTime z = zeit[0] != null ? zeit[0] : java.time.LocalDateTime.now().withMinute(0);
            if (ll == null) {
                wetterLaedt = false;
                ui.post(() -> {
                    updateWetterLine();
                    if (interactive) ortSheetFor(z, null, null, Double.NaN, Double.NaN);
                });
                return;
            }
            fetchWeather(ll[0], ll[1], z, null);
        });
    }

    /** Blockierend bzw. im Hintergrund: Wetter holen und anwenden. */
    void fetchWeather(double lat, double lon, java.time.LocalDateTime z, String ort) {
        wetterLaedt = true;
        ui.post(this::updateWetterLine);
        bg.execute(() -> {
            try {
                Wetter.Info w = Wetter.laden(lat, lon, z);
                w.ort = ort != null ? ort : Wetter.ortName(this, lat, lon);
                log("Wetter: " + w.ort + " " + z + " → " + w.temp + "°, Code " + w.code);
                wetterLaedt = false;
                ui.post(() -> applyWeather(w));
            } catch (Exception e) {
                wetterLaedt = false;
                log("Wetter: " + e.getMessage());
                ui.post(() -> {
                    updateWetterLine();
                    toast("Wetter nicht geladen: " + e.getMessage() + " – Internet nötig");
                });
            }
        });
    }

    void ortSheet() {
        Wetter.Info w = Rahmen.wetter;
        ortSheetFor(w != null && w.zeit != null ? w.zeit : java.time.LocalDateTime.now().withMinute(0),
                w != null ? w.ort : null, null, w != null ? w.lat : Double.NaN, w != null ? w.lon : Double.NaN);
    }

    /** Ort & Zeit der Aufnahme wählen (Suche, aktueller Standort, Datum/Uhrzeit). */
    void ortSheetFor(java.time.LocalDateTime start, String ortName, String unused, double lat0, double lon0) {
        final java.time.LocalDateTime[] zeit = {start};
        final double[] pos = {lat0, lon0};
        final String[] name = {ortName};
        Dialog d = sheet();
        LinearLayout b = sheetBox();
        b.addView(Ui.text(this, "Wetter zur Aufnahme", 17, Ui.TEXT, Ui.SEMI));
        b.addView(Ui.text(this, Double.isNaN(lat0)
                ? "Im Foto ist kein Aufnahmeort gespeichert (Android entfernt ihn oft beim Teilen). Wähle den Ort – Datum und Uhrzeit sind aus dem Foto übernommen."
                : "Ort, Datum oder Uhrzeit ändern – das Wetter wird neu geladen.", 13, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 6, 0, 0));
        TextView when = Ui.button(this, "", false);
        Runnable showWhen = () -> when.setText("📅  " + zeit[0].format(Wetter.WTAG) + ", " + zeit[0].format(Wetter.UHR) + " Uhr   ✎");
        showWhen.run();
        when.setOnClickListener(v -> new android.app.DatePickerDialog(this, (dp, y, m, dd) -> {
            zeit[0] = zeit[0].withYear(y).withMonth(m + 1).withDayOfMonth(dd);
            new android.app.TimePickerDialog(this, (tp, hh, mm) -> { zeit[0] = zeit[0].withHour(hh).withMinute(mm); showWhen.run(); },
                    zeit[0].getHour(), zeit[0].getMinute(), true).show();
            showWhen.run();
        }, zeit[0].getYear(), zeit[0].getMonthValue() - 1, zeit[0].getDayOfMonth()).show());
        b.addView(when, Ui.lpm(this, -1, -2, 0, 14, 0, 0));
        TextView where = Ui.text(this, ortName == null || ortName.isEmpty() ? "Ort: noch nicht gewählt" : "Ort: " + ortName, 14, Ui.TEXT, Ui.SEMI);
        b.addView(where, Ui.lpm(this, -1, -2, 2, 14, 0, 0));
        LinearLayout sr = row();
        EditText q = Ui.input(this, "Ort suchen, z. B. Rom", false);
        q.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        sr.addView(q, new LinearLayout.LayoutParams(0, -2, 1));
        TextView go = Ui.button(this, "Suchen", false);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2);
        gl.leftMargin = dp(8);
        sr.addView(go, gl);
        b.addView(sr, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        b.addView(results);
        Runnable search = () -> {
            String text = q.getText().toString().trim();
            if (text.isEmpty()) return;
            results.removeAllViews();
            results.addView(Ui.text(this, "Suche …", 13, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 8, 0, 0));
            bg.execute(() -> {
                List<Wetter.Ort> r;
                String err = null;
                try { r = Wetter.suche(text); } catch (Exception e) { r = new ArrayList<>(); err = e.getMessage(); }
                final List<Wetter.Ort> rf = r; final String ef = err;
                ui.post(() -> {
                    results.removeAllViews();
                    if (rf.isEmpty()) results.addView(Ui.text(this, ef != null ? "Keine Verbindung: " + ef : "Nichts gefunden.", 13, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 8, 0, 0));
                    for (Wetter.Ort o : rf) {
                        TextView ob = Ui.button(this, o.name + (o.detail.isEmpty() ? "" : "  ·  " + o.detail), false);
                        ob.setSingleLine(true);
                        ob.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        ob.setOnClickListener(v -> {
                            pos[0] = o.lat; pos[1] = o.lon; name[0] = o.name;
                            where.setText("Ort: " + o.name + (o.detail.isEmpty() ? "" : " (" + o.detail + ")"));
                            results.removeAllViews();
                        });
                        results.addView(ob, Ui.lpm(this, -1, -2, 0, 8, 0, 0));
                    }
                });
            });
        };
        go.setOnClickListener(v -> search.run());
        q.setOnEditorActionListener((v, a, e) -> { search.run(); return true; });
        TextView here = Ui.button(this, "📍  Aktueller Standort", false);
        here.setOnClickListener(v -> withLocation(loc -> {
            pos[0] = loc.getLatitude(); pos[1] = loc.getLongitude();
            where.setText("Ort: aktueller Standort");
            bg.execute(() -> { String n = Wetter.ortName(this, pos[0], pos[1]); name[0] = n; ui.post(() -> where.setText("Ort: " + (n.isEmpty() ? "aktueller Standort" : n))); });
        }));
        b.addView(here, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        TextView cancel = Ui.button(this, "Abbrechen", false);
        TextView ok = Ui.button(this, "Wetter laden", true);
        cancel.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> {
            if (Double.isNaN(pos[0])) { toast("Bitte zuerst einen Ort wählen"); return; }
            d.dismiss();
            fetchWeather(pos[0], pos[1], zeit[0], name[0]);
        });
        addPair(b, cancel, ok, 18);
        showSheet(d, b);
    }

    interface LocCb { void on(android.location.Location l); }

    @SuppressWarnings("MissingPermission")
    void withLocation(LocCb cb) {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            afterLocPermission = () -> withLocation(cb);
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
        if (Build.VERSION.SDK_INT < 30) { toast("Standort gerade nicht verfügbar – bitte Ort suchen"); return; }
        try {
            lm.getCurrentLocation("network", null, getMainExecutor(), l -> {
                if (l != null) cb.on(l); else toast("Standort gerade nicht verfügbar – bitte Ort suchen");
            });
        } catch (Exception e) { toast("Standort nicht verfügbar – bitte Ort suchen"); }
    }

    void refreshLayers() {
        if (layerList == null) return;
        layerList.removeAllViews();
        for (TextEbene t : crop.layers) {
            TextView b = Ui.button(this, (t.text.isEmpty() ? "(leer)" : t.text.replace('\n', ' ')), false);
            b.setTypeface(Schriften.get(t.font));
            b.setSingleLine(true);
            b.setEllipsize(android.text.TextUtils.TruncateAt.END);
            b.setOnClickListener(v -> editText(t, false));
            layerList.addView(b, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        }
    }

    /** Editor-Blatt für eine Textebene bzw. den Rahmentext. */
    void editText(TextEbene t, boolean isNew) { openEditor(t, isNew); }

    void editCaption() {
        if (!crop.rahmen.hasText()) { toast("Dieser Rahmen hat keinen Text – wähle z. B. Polaroid oder Postkarte"); return; }
        openEditor(null, false);
    }

    void openEditor(TextEbene t, boolean isNew) {
        final boolean cap = t == null;
        Dialog d = sheet();
        LinearLayout b = sheetBox();
        b.addView(Ui.text(this, cap ? "Rahmentext gestalten" : "Text gestalten", 17, Ui.TEXT, Ui.SEMI));
        EditText et = Ui.input(this, "Text", true);
        et.setMinLines(2);
        et.setText(cap ? crop.text : t.text);
        et.setSelection(et.getText().length());
        et.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence q, int a1, int b1, int c1) { }
            public void onTextChanged(CharSequence q, int a1, int b1, int c1) { }
            public void afterTextChanged(android.text.Editable e) {
                if (cap) { captionField.setText(e.toString()); } else { t.text = e.toString(); refreshLayers(); }
                crop.invalidate();
            }
        });
        b.addView(et, Ui.lpm(this, -1, -2, 0, 12, 0, 0));

        // Schriften
        b.addView(Ui.text(this, "Schrift", 13, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -1, -2, 0, 14, 0, 6));
        LinearLayout fr = row();
        final TextView[] fchips = new TextView[Schriften.NAMEN.length];
        final int cur = cap ? (crop.capFont >= 0 ? crop.capFont : crop.rahmen.defaultFont()) : t.font;
        for (int i = 0; i < fchips.length; i++) {
            final int idx = i;
            TextView c = Ui.chip(this, Schriften.NAMEN[i]);
            c.setTypeface(Schriften.get(i));
            c.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16);
            c.setOnClickListener(v -> {
                for (int k = 0; k < fchips.length; k++) Ui.setChip(this, fchips[k], k == idx);
                if (cap) { crop.capFont = idx; prefs.edit().putInt("capFont", idx).apply(); } else { t.font = idx; refreshLayers(); }
                crop.invalidate(); refreshThumbs();
            });
            Ui.setChip(this, c, i == cur);
            fchips[i] = c;
            fr.addView(c, Ui.lpm(this, -2, -2, 0, 0, 6, 0));
        }
        android.widget.HorizontalScrollView fs = new android.widget.HorizontalScrollView(this);
        fs.setHorizontalScrollBarEnabled(false);
        fs.addView(fr);
        b.addView(fs);

        // Farben
        b.addView(Ui.text(this, "Farbe", 13, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -1, -2, 0, 14, 0, 6));
        LinearLayout cr = row();
        final java.util.List<View> sw = new java.util.ArrayList<>();
        int curCol = cap ? crop.capColor : t.color;
        if (cap) {
            TextView std = Ui.chip(this, "Standard");
            Ui.setChip(this, std, curCol == 0);
            std.setOnClickListener(v -> { crop.capColor = 0; prefs.edit().putInt("capColor", 0).apply(); for (View x : sw) x.setScaleX(1f); for (View x : sw) x.setScaleY(1f); Ui.setChip(this, std, true); crop.invalidate(); refreshThumbs(); });
            cr.addView(std, Ui.lpm(this, -2, -2, 0, 0, 8, 0));
            sw.add(null);
        }
        for (int col : Schriften.FARBEN) {
            View v = new View(this);
            v.setBackground(Ui.round(col, dp(16), 0x66FFFFFF, dp(1)));
            boolean on = col == curCol;
            v.setScaleX(on ? 1.25f : 1f); v.setScaleY(on ? 1.25f : 1f);
            v.setOnClickListener(x -> {
                for (View o : sw) if (o != null) { o.setScaleX(1f); o.setScaleY(1f); }
                v.setScaleX(1.25f); v.setScaleY(1.25f);
                if (cap) {
                    crop.capColor = col; prefs.edit().putInt("capColor", col).apply();
                    View std = cr.getChildAt(0);
                    if (std instanceof TextView) Ui.setChip(this, (TextView) std, false);
                } else t.color = col;
                crop.invalidate(); refreshThumbs();
            });
            sw.add(v);
            cr.addView(v, Ui.lpm(this, dp(32), dp(32), 0, 0, 10, 0));
        }
        sw.remove(null);
        android.widget.HorizontalScrollView cs = new android.widget.HorizontalScrollView(this);
        cs.setHorizontalScrollBarEnabled(false);
        cs.setPadding(dp(4), dp(4), dp(4), dp(4));
        cs.addView(cr);
        b.addView(cs);

        if (!cap) {
            // Effekt
            b.addView(Ui.text(this, "Effekt", 13, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -1, -2, 0, 14, 0, 6));
            LinearLayout er = row();
            final TextView[] ech = new TextView[TextEbene.EFFEKTE.length];
            for (int i = 0; i < ech.length; i++) {
                final int idx = i;
                ech[i] = Ui.chip(this, TextEbene.EFFEKTE[i]);
                Ui.setChip(this, ech[i], t.effect == i);
                ech[i].setOnClickListener(v -> { t.effect = idx; for (int k = 0; k < ech.length; k++) Ui.setChip(this, ech[k], k == idx); crop.invalidate(); });
                er.addView(ech[i], Ui.lpm(this, -2, -2, 0, 0, 6, 0));
            }
            android.widget.HorizontalScrollView es = new android.widget.HorizontalScrollView(this);
            es.setHorizontalScrollBarEnabled(false);
            es.addView(er);
            b.addView(es);
            // Größe & Drehung
            b.addView(Ui.text(this, "Größe", 13, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -1, -2, 0, 14, 0, 0));
            android.widget.SeekBar size = slider(30, 450, Math.round(t.size * 10), v -> { t.size = v / 10f; crop.invalidate(); });
            b.addView(size);
            b.addView(Ui.text(this, "Drehung", 13, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -1, -2, 0, 10, 0, 0));
            android.widget.SeekBar rot = slider(0, 90, Math.round(t.rot) + 45, v -> { t.rot = v - 45; crop.invalidate(); });
            b.addView(rot);
        }

        TextView del = Ui.button(this, cap ? "Text entfernen" : "Löschen", false);
        del.setTextColor(Ui.DANGER);
        TextView ok = Ui.button(this, "Fertig", true);
        del.setOnClickListener(v -> {
            if (cap) captionField.setText("");
            else { crop.layers.remove(t); refreshLayers(); }
            crop.invalidate();
            d.dismiss();
        });
        ok.setOnClickListener(v -> d.dismiss());
        addPair(b, del, ok, 18);
        showSheet(d, b);
        Window w = d.getWindow();
        if (w != null) w.setDimAmount(0.15f);
        if (isNew) { et.requestFocus(); et.selectAll(); }
    }

    interface IntCb { void on(int v); }

    android.widget.SeekBar slider(int min, int max, int value, IntCb cb) {
        android.widget.SeekBar sb = new android.widget.SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, value - min)));
        sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.GOLD));
        sb.setThumbTintList(android.content.res.ColorStateList.valueOf(Ui.GOLD));
        sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar s, int p, boolean u) { if (u) cb.on(p + min); }
            public void onStartTrackingTouch(android.widget.SeekBar s) { }
            public void onStopTrackingTouch(android.widget.SeekBar s) { }
        });
        return sb;
    }

    void refreshThumbs() {
        if (captionField != null) {
            int vis = crop.rahmen.hasText() ? View.VISIBLE : View.GONE;
            ((View) captionField.getParent()).setVisibility(vis);
        }
        for (View v : thumbs) {
            boolean on = v.getTag() == crop.rahmen;
            v.setBackground(on ? Ui.round(0x22D4AF37, dp(12), 0xAAD4AF37, dp(1)) : null);
            ((TextView) ((LinearLayout) v).getChildAt(1)).setTextColor(on ? Ui.GOLD : Ui.MUTED);
            ((LinearLayout) v).getChildAt(0).invalidate();
        }
    }

    /** Fertiges Bild mit Rahmen & Texten erzeugen und teilen bzw. in der Galerie speichern. */
    void exportImage(boolean share) {
        if (photo == null) { pickPhoto(); return; }
        int[] f = Texte.FORMATE[ptype][format];
        float k = 2700f / Math.max(f[1], f[2]);
        int pw = Math.round(f[1] * k), ph = Math.round(f[2] * k);
        final Bitmap out;
        try { out = crop.render(photo, pw, ph, false); }
        catch (OutOfMemoryError e) { toast("Zu wenig Speicher für das Bild"); return; }
        final String name = "BildWerk_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(new Date()) + ".jpg";
        toast(share ? "Bild wird vorbereitet …" : "Wird gespeichert …");
        bg.execute(() -> {
            String err = null;
            Uri uri = null;
            try {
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
                    try (java.io.OutputStream os = getContentResolver().openOutputStream(uri)) { out.compress(Bitmap.CompressFormat.JPEG, 95, os); }
                    android.content.ContentValues done = new android.content.ContentValues();
                    done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    getContentResolver().update(uri, done, null, null);
                }
                log((share ? "Geteilt: " : "Gespeichert: ") + name + " (" + out.getWidth() + "×" + out.getHeight() + ")");
            } catch (Exception e) { err = e.getMessage(); }
            out.recycle();
            final Uri u = uri; final String ef = err;
            ui.post(() -> {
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

    void setProgress(String s, float frac) {
        ui.post(() -> {
            progressCard.setVisibility(View.VISIBLE);
            printStatus.setText(s);
            if (frac >= 0) { printBar.setIndeterminate(false); printBar.setProgress((int) (frac * 1000)); }
            else printBar.setIndeterminate(true);
        });
    }

    void startPrint() {
        if (photo == null) { pickPhoto(); return; }
        if (busy) return;
        busy = true;
        updatePrintUi();
        final int[] f = Texte.FORMATE[ptype][format];
        final boolean pearl = ptype == 1;
        final int n = copies;
        setProgress("Bild wird vorbereitet …", -1);
        Bitmap out = crop.render(photo, f[1], f[2]);
        bg.execute(() -> {
            String err = null;
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                out.compress(Bitmap.CompressFormat.JPEG, 95, bos);
                out.recycle();
                byte[] jpg = bos.toByteArray();
                log("Druckbild " + f[1] + "×" + f[2] + ", " + jpg.length + " Bytes, " + n + " Kopie(n)");
                if (!link.isOpen()) {
                    setProgress("Verbinde mit dem Drucker …", -1);
                    if (pearl) {
                        String mac = prefs.getString("btMac", null);
                        if (mac == null) throw new Exception("Bitte zuerst unter „Drucker“ den Pearl auswählen");
                        doConnectBt(mac);
                    } else doConnect(prefs.getString("host", PrinterLink.DIRECT_IP), prefs.getInt("port", PrinterLink.DEFAULT_PORT));
                }
                setProgress("Druckauftrag wird angelegt …", -1);
                if (pearl) { printPearl(jpg, n, f[0]); return; }
                JSONObject params = new JSONObject();
                params.put("channel", 31264);
                params.put("code", 0);
                params.put("copies", n);
                params.put("file_name", "bildwerk_" + System.currentTimeMillis() + ".jpg");
                params.put("file_size", jpg.length);
                params.put("file_type", 11);
                params.put("job_id", 0);
                params.put("job_type", 0);
                params.put("media_size", 0);
                params.put("media_type", 0);
                params.put("os", "a_");
                params.put("picture_size", 0);
                params.put("plt_size", 0);
                params.put("plugin_ver", "");
                params.put("send_time", (int) (System.currentTimeMillis() / 1000));
                JSONObject a = link.call("print_job", params, 8000);
                int code = PrinterLink.errorCode(a);
                Object jid = find(a.opt("result"), "job_id");
                if (code != 0 || jid == null) throw new Exception(code != 0 ? Texte.fehler(code) : "Drucker hat keinen Auftrag angelegt");
                int jobId = ((Number) jid).intValue();
                prefs.edit().putInt("lastJob", jobId).apply();
                link.sendFile(jobId, jpg, (d, t) -> setProgress("Bild wird gesendet … " + (d * 100 / t) + " %", d / (float) t * 0.35f));
                watchJob(jobId);
            } catch (Exception e) {
                err = e.getMessage() == null ? e.toString() : e.getMessage();
                log("Druckfehler: " + err);
            }
            if (err != null) {
                final String m = err;
                busy = false;
                ui.post(() -> { updatePrintUi(); updateConn(); setProgress("Nicht gedruckt: " + m, 0); });
            }
        });
    }

    /** Druck auf dem Pearl N200 Pro (Bluetooth, Befehle mit Bindestrich). */
    void printPearl(byte[] jpg, int n, int media) throws Exception {
        JSONObject params = new JSONObject();
        params.put("channel", 14864);
        params.put("copies", n);
        params.put("document-format", 9);
        params.put("document-name", "bildwerk_" + System.currentTimeMillis() + ".jpg");
        params.put("file-size", jpg.length);
        params.put("job-type", 0);
        params.put("media-size", media);
        params.put("media-type", 3000);
        JSONObject a = link.call("print-job", params, 10000);
        int code = PrinterLink.errorCode(a);
        Object jid = find(a.opt("result"), "job-id");
        if (jid == null) jid = find(a.opt("result"), "job_id");
        if (code != 0 || !(jid instanceof Number) || ((Number) jid).intValue() == 0)
            throw new Exception(code != 0 ? Texte.fehler(code) : "Drucker hat keinen Auftrag angelegt");
        int jobId = ((Number) jid).intValue();
        prefs.edit().putInt("lastJob", jobId).apply();
        link.sendFile(jobId, jpg, (d, t) -> setProgress("Bild wird per Bluetooth gesendet … " + (d * 100 / t) + " %", d / (float) t * 0.6f));
        long end = System.currentTimeMillis() + 4 * 60_000;
        int last = -1;
        setProgress("Drucker arbeitet …", 0.62f);
        while (System.currentTimeMillis() < end && link.isOpen()) {
            try {
                JSONObject p = new JSONObject();
                p.put("job-id", jobId);
                JSONObject r = link.call("get-job-info", p, 6000);
                int ec = PrinterLink.errorCode(r);
                if (ec != 0) { finishPrint("Problem: " + Texte.fehler(ec) + " – beheben, dann unter „Drucker“ → „Weiterdrucken“.", false); return; }
                Object st = find(r.opt("result"), "job-state");
                if (st instanceof Number) {
                    int sv = ((Number) st).intValue();
                    if (sv != last) { last = sv; log("Auftrag " + jobId + ": job-state " + sv); }
                    Object done = find(r.opt("result"), "printing-page-number");
                    if (done == null) done = find(r.opt("result"), "prt-copies");
                    String extra = (done instanceof Number && n > 1) ? "  (" + done + " von " + n + ")" : "";
                    setProgress(Texte.pearlAuftrag(sv) + extra, sv == 9 ? 1f : sv == 5 ? 0.8f : 0.65f);
                    if (sv >= 7) { finishPrint(Texte.pearlAuftrag(sv), sv == 9); return; }
                }
            } catch (Exception e) { log("Statusabfrage: " + e.getMessage()); }
            try { Thread.sleep(1500); } catch (InterruptedException e) { break; }
        }
        finishPrint(link.isOpen() ? "Gesendet ✓ – der Drucker meldet keinen Status mehr." : "Gesendet ✓ – Verbindung danach getrennt.", true);
    }

    /** Fortschritt eines Auftrags abfragen, bis er fertig ist. */
    void watchJob(int jobId) {
        String[] order = {"waiting", "downloading", "initlization", "home_feed", "printing_Y", "printing_M", "printing_C", "printing_OC", "cool_down", "finished"};
        long end = System.currentTimeMillis() + 4 * 60_000;
        String last = "";
        setProgress("Drucker arbeitet …", 0.36f);
        while (System.currentTimeMillis() < end && link.isOpen()) {
            try {
                JSONObject a = link.call("job_info", PrinterLink.arr(jobId), 5000);
                Object st = find(a.opt("result"), "job_state");
                Object er = find(a.opt("result"), "error");
                if (er instanceof Number && ((Number) er).intValue() != 0) {
                    int c = ((Number) er).intValue();
                    finishPrint("Problem: " + Texte.fehler(c) + " – beheben, dann unter „Drucker“ → „Weiterdrucken“.", false);
                    return;
                }
                if (st != null) {
                    String s = st.toString();
                    if (!s.equals(last)) { last = s; log("Auftrag " + jobId + ": " + s); }
                    int idx = java.util.Arrays.asList(order).indexOf(s);
                    float frac = idx < 0 ? -1 : 0.36f + 0.64f * idx / (order.length - 1);
                    setProgress(Texte.auftrag(s), frac);
                    if (Texte.fertig(s)) { finishPrint(Texte.auftrag(s), "finished".equals(s)); return; }
                }
            } catch (Exception e) { log("Statusabfrage: " + e.getMessage()); }
            try { Thread.sleep(1500); } catch (InterruptedException e) { break; }
        }
        finishPrint(link.isOpen() ? "Gesendet ✓ – der Drucker meldet keinen Status mehr." : "Gesendet ✓ – Verbindung danach getrennt.", true);
    }

    void finishPrint(String msg, boolean ok) {
        busy = false;
        ui.post(() -> { updatePrintUi(); setProgress(msg, ok ? 1f : 0f); });
    }

    void onPrinterEvent(JSONObject o) {
        Object err = find(o, "error");
        if (err instanceof Number && ((Number) err).intValue() != 0 && infoText != null)
            log("Meldung des Druckers: " + Texte.fehler(((Number) err).intValue()));
    }

    static Object first(Object o, String a, String b) { Object r = find(o, a); return r != null ? r : find(o, b); }

    /** Sucht rekursiv den ersten Wert zu einem Schlüssel. */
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

    // ------------------------------------------------------------------ Verbindung

    Network wifiNet() {
        ConnectivityManager cm = getSystemService(ConnectivityManager.class);
        if (cm == null) return null;
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities nc = cm.getNetworkCapabilities(n);
            if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return n;
        }
        return null;
    }

    /** Blockierend: verbindet (mit IPv6-Rückfall bei WLAN-Direkt). */
    void doConnect(String host, int port) throws Exception {
        Exception first = null;
        String[] hosts = PrinterLink.DIRECT_IP.equals(host) ? new String[]{host, PrinterLink.DIRECT_IP6} : new String[]{host};
        for (String h : hosts) {
            try {
                Socket s = new Socket();
                Network n = wifiNet();
                if (n != null) n.bindSocket(s);
                else log("Kein WLAN aktiv – versuche es trotzdem");
                link.connect(s, h, port);
                prefs.edit().putString("host", host).putInt("port", port).apply();
                ui.post(this::updateConn);
                loadDeviceInfo();
                return;
            } catch (Exception e) {
                log("Verbindung zu " + h + " fehlgeschlagen: " + e.getMessage());
                if (first == null) first = e;
            }
        }
        throw new Exception(first == null ? "Unbekannter Fehler" : first.getMessage());
    }

    boolean btAllowed() {
        return Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    void askBt() {
        if (Build.VERSION.SDK_INT >= 31)
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, REQ_BT);
    }

    BluetoothAdapter adapter() {
        BluetoothManager bm = getSystemService(BluetoothManager.class);
        return bm == null ? null : bm.getAdapter();
    }

    String devName(BluetoothDevice d) {
        try { String n = d.getName(); return n == null ? d.getAddress() : n; } catch (SecurityException e) { return d.getAddress(); }
    }

    /** Blockierend: RFCOMM-Kanal (seriell) zum Pearl öffnen. */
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
                ui.post(this::updateConn);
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

    void connectBt(String mac, boolean showResult) {
        if (mac == null || busy) return;
        busy = true;
        ui.post(() -> { connState.setText("Verbinde …"); if (connState2 != null) connState2.setText("Verbinde per Bluetooth …"); });
        bg.execute(() -> {
            String err = null;
            try { doConnectBt(mac); } catch (Exception e) { err = e.getMessage(); }
            busy = false;
            final String m = err;
            ui.post(() -> {
                updateConn();
                updatePrintUi();
                if (m != null && showResult) confirmSheet("Keine Bluetooth-Verbindung", "Fehler: " + m + "\n\nPrüfe bitte:\n•  Pearl ist eingeschaltet und in der Nähe\n•  Die Liene-App ist geschlossen (sie hält sonst die Verbindung)\n•  Der Pearl ist in den Bluetooth-Einstellungen gekoppelt", "Bluetooth öffnen", this::openBt);
                else if (m == null && showResult) toast("Mit dem Pearl verbunden");
            });
        });
    }

    void openBt() {
        try { startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); } catch (Exception ignored) { }
    }

    @SuppressWarnings("MissingPermission")
    void refreshBonded() {
        if (btList == null) return;
        btList.removeAllViews();
        BluetoothAdapter ad = adapter();
        if (ad == null) { btList.addView(Ui.text(this, "Kein Bluetooth vorhanden.", 13, Ui.MUTED, Ui.REG)); return; }
        if (!btAllowed()) {
            TextView b = Ui.button(this, "Bluetooth-Zugriff erlauben", true);
            b.setOnClickListener(v -> askBt());
            btList.addView(b);
            return;
        }
        if (!ad.isEnabled()) { btList.addView(Ui.text(this, "Bluetooth ist aus – bitte einschalten.", 13, Ui.MUTED, Ui.REG)); return; }
        List<BluetoothDevice> liene = new ArrayList<>(), other = new ArrayList<>();
        try {
            for (BluetoothDevice d : ad.getBondedDevices()) {
                String n = devName(d).toLowerCase(Locale.ROOT);
                if (n.contains("liene") || n.contains("pearl") || n.contains("n200") || n.contains("jiyin") || n.contains("printer")) liene.add(d); else other.add(d);
            }
        } catch (SecurityException e) { log("Gekoppelte Geräte: " + e.getMessage()); }
        if (liene.isEmpty()) btList.addView(Ui.text(this, "Kein gekoppelter Pearl gefunden. Unten „Neue Geräte suchen“ oder in den Bluetooth-Einstellungen koppeln.", 13, Ui.MUTED, Ui.REG));
        String saved = prefs.getString("btMac", null);
        for (BluetoothDevice d : liene) addBtButton(d, d.getAddress().equals(saved));
        if (!other.isEmpty()) {
            TextView more = Ui.text(this, "Andere gekoppelte Geräte anzeigen (" + other.size() + ")", 13, Ui.GOLD, Ui.SEMI);
            more.setPadding(0, dp(12), 0, dp(4));
            more.setOnClickListener(v -> { btList.removeView(more); for (BluetoothDevice d : other) addBtButton(d, d.getAddress().equals(saved)); });
            btList.addView(more);
        }
    }

    void addBtButton(BluetoothDevice d, boolean primary) {
        TextView b = Ui.button(this, devName(d) + (primary ? "  ✓" : ""), primary);
        b.setOnClickListener(v -> connectBt(d.getAddress(), true));
        btList.addView(b, Ui.lpm(this, -1, -2, 0, 8, 0, 0));
    }

    BroadcastReceiver btFound;

    @SuppressWarnings("MissingPermission")
    void discoverBt() {
        BluetoothAdapter ad = adapter();
        if (ad == null || !ad.isEnabled()) { toast("Bitte Bluetooth einschalten"); return; }
        if (Build.VERSION.SDK_INT < 31) { toast("Bitte den Pearl in den Bluetooth-Einstellungen koppeln"); openBt(); return; }
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) { askBt(); return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView head = Ui.text(this, "Suche läuft (12 Sekunden) …", 13, Ui.MUTED, Ui.REG);
        box.addView(head);
        btList.addView(box, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        final Set<String> seen = new HashSet<>();
        if (btFound != null) try { unregisterReceiver(btFound); } catch (Exception ignored) { }
        btFound = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                BluetoothDevice d = Build.VERSION.SDK_INT >= 33 ? i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class) : i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (d == null || !seen.add(d.getAddress())) return;
                String n = devName(d);
                log("Bluetooth gefunden: " + n);
                String l = n.toLowerCase(Locale.ROOT);
                if (!(l.contains("liene") || l.contains("pearl") || l.contains("n200") || l.contains("jiyin"))) return;
                TextView b = Ui.button(MainActivity.this, n + "  ·  verbinden", false);
                b.setOnClickListener(v -> connectBt(d.getAddress(), true));
                box.addView(b, Ui.lpm(MainActivity.this, -1, -2, 0, 8, 0, 0));
            }
        };
        IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(btFound, f, Context.RECEIVER_EXPORTED); else registerReceiver(btFound, f);
        try { ad.startDiscovery(); } catch (SecurityException e) { head.setText("Suche nicht erlaubt"); }
        ui.postDelayed(() -> {
            try { ad.cancelDiscovery(); } catch (SecurityException ignored) { }
            try { unregisterReceiver(btFound); } catch (Exception ignored) { }
            btFound = null;
            head.setText(box.getChildCount() > 1 ? "Gefunden – antippen zum Verbinden:" : "Kein Pearl gefunden. Ist er eingeschaltet? Notfalls in den Bluetooth-Einstellungen koppeln.");
        }, 12000);
    }

    void connect(String host, int port, boolean showResult) {
        if (host == null || busy) return;
        busy = true;
        ui.post(() -> { connState.setText("Verbinde …"); if (connState2 != null) connState2.setText("Verbinde mit " + host + " …"); });
        bg.execute(() -> {
            String err = null;
            try { doConnect(host, port); } catch (Exception e) { err = e.getMessage(); }
            busy = false;
            final String m = err;
            ui.post(() -> {
                updateConn();
                updatePrintUi();
                if (m != null && showResult) connectHelp(m);
                else if (m == null && showResult) toast("Mit dem Drucker verbunden");
            });
        });
    }

    void connectHelp(String err) {
        confirmSheet("Keine Verbindung", "Fehler: " + err + "\n\nPrüfe bitte:\n•  Drucker ist eingeschaltet\n•  Dein Handy ist im WLAN „Liene Photo Printer …“ (WLAN-Direkt) – oder Handy und Drucker sind im selben Heim-WLAN\n•  Die Liene-App ist geschlossen (sie belegt sonst die Verbindung)", "WLAN öffnen", this::openWifi);
    }

    void openWifi() {
        try {
            if (Build.VERSION.SDK_INT >= 29) startActivity(new Intent(Settings.Panel.ACTION_WIFI));
            else startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
        } catch (Exception e) { startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
    }

    void updateConn() {
        if (connState == null) return;
        boolean on = link.isOpen();
        String s = on ? "Verbunden" : "Getrennt";
        connState.setText(s);
        connState.setTextColor(on ? Ui.GOLD : Ui.MUTED);
        connDot.setBackground(Ui.round(on ? 0xFF7BC47F : 0xFF6B6455, dp(4), 0, 0));
        if (connState2 != null) {
            connState2.setText(on ? "Verbunden mit " + link.host + (link.bt ? "" : ":" + link.port) : "Nicht verbunden");
            connDot2.setBackground(Ui.round(on ? 0xFF7BC47F : 0xFF6B6455, dp(6), 0, 0));
        }
        if (infoText != null && !on) infoText.setText("Verbinde dich, um Modell, Firmware und Papier zu sehen.");
    }

    void loadDeviceInfo() {
        if (link.bt) {
            try {
                JSONObject a = link.call("get-prop", PrinterLink.arr("model", "mac-address", "serial-number", "firmware-revision", "hardware-revision", "media-size", "auto-off-interval"), 6000);
                JSONObject s = null;
                try { s = link.call("get-prop", PrinterLink.arr("printer-state", "printer-sub-state", "printer-state-alerts", "media-size", "battery"), 6000); } catch (Exception e) { log("Status: " + e.getMessage()); }
                deviceInfo = a;
                final JSONObject st = s;
                ui.post(() -> showDeviceInfo(a, st));
            } catch (Exception e) { log("Geräteinfo: " + e.getMessage()); }
            return;
        }
        try {
            JSONObject a = link.call("get_prop", PrinterLink.arr("device_info"), 5000);
            JSONObject s = null;
            try { s = link.call("device_status", new JSONObject(), 5000); } catch (Exception e) { log("device_status: " + e.getMessage()); }
            deviceInfo = a;
            final JSONObject st = s;
            ui.post(() -> showDeviceInfo(a, st));
        } catch (Exception e) { log("Geräteinfo: " + e.getMessage()); }
    }

    void showDeviceInfo(JSONObject info, JSONObject status) {
        StringBuilder sb = new StringBuilder();
        Object model = find(info, "model"), fw = first(info, "fw_ver", "firmware-revision"), sn = first(info, "sn_all", "serial-number"), media = first(info, "media_size", "media-size");
        Object off = first(info, "auto_off_interval", "auto-off-interval");
        if (model != null) sb.append("Modell: ").append(model).append('\n');
        if (fw != null) sb.append("Firmware: ").append(fw).append('\n');
        if (sn != null) sb.append("Seriennummer: ").append(sn).append('\n');
        if (media instanceof Number) {
            int m = ((Number) media).intValue();
            for (int i = 0; i < Texte.FORMATE[ptype].length; i++) if (Texte.FORMATE[ptype][i][0] == m) {
                sb.append("Eingelegtes Papier: ").append(Texte.FORMAT_NAMEN[ptype][i]).append('\n');
                if (!busy) setFormat(i);
            }
        }
        if (off != null) sb.append("Auto-Aus: ").append(off).append('\n');
        if (status != null) {
            Object bat = find(status, "battery"), err = first(status, "error", "error-code"), cat = first(status, "category", "printer-state");
            Object alerts = find(status, "printer-state-alerts");
            if (alerts instanceof JSONArray && ((JSONArray) alerts).length() > 0) {
                JSONArray al = (JSONArray) alerts;
                for (int i = 0; i < al.length(); i++) {
                    Object x = al.opt(i);
                    sb.append("Meldung: ").append(x instanceof Number ? Texte.fehler(((Number) x).intValue()) : String.valueOf(x)).append('\n');
                }
            }
            if (bat instanceof Number && ((Number) bat).intValue() > 0) sb.append("Akku: ").append(bat).append(" %\n");
            if (err instanceof Number && ((Number) err).intValue() != 0) sb.append("Meldung: ").append(Texte.fehler(((Number) err).intValue())).append('\n');
            else if (cat != null) sb.append("Zustand: ").append(cat).append('\n');
        }
        if (sb.length() == 0) sb.append("Verbunden – der Drucker hat keine Details geschickt.");
        if (infoText != null) infoText.setText(sb.toString().trim());
    }

    // ------------------------------------------------------------------ Seite „Drucker“

    View buildPrinterPage() {
        LinearLayout p = new LinearLayout(this);
        ScrollView sv = scrollPage(p);

        LinearLayout ct = section(p, "Welcher Drucker?");
        typeChips = new TextView[2];
        String[] tn = {"Fotodrucker (WLAN)", "Pearl N200 Pro (Bluetooth)"};
        LinearLayout tr = new LinearLayout(this);
        tr.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            typeChips[i] = Ui.chip(this, tn[i]);
            typeChips[i].setOnClickListener(v -> setPrinterType(idx));
            tr.addView(typeChips[i], Ui.lpm(this, -1, -2, 0, i == 0 ? 0 : 8, 0, 0));
        }
        ct.addView(tr);

        LinearLayout c0 = section(p, "Verbindung");
        LinearLayout sr = row();
        connDot2 = new View(this);
        sr.addView(connDot2, Ui.lpm(this, dp(12), dp(12), 0, 0, 10, 0));
        connState2 = Ui.text(this, "", 15, Ui.TEXT, Ui.SEMI);
        sr.addView(connState2, new LinearLayout.LayoutParams(0, -2, 1));
        c0.addView(sr);
        wlanBox = new LinearLayout(this);
        wlanBox.setOrientation(LinearLayout.VERTICAL);
        btBox = new LinearLayout(this);
        btBox.setOrientation(LinearLayout.VERTICAL);
        TextView direct = Ui.button(this, "Verbinden (WLAN-Direkt)", true);
        direct.setOnClickListener(v -> connect(PrinterLink.DIRECT_IP, PrinterLink.DEFAULT_PORT, true));
        wlanBox.addView(direct, Ui.lpm(this, -1, -2, 0, 14, 0, 0));
        TextView wifi = Ui.button(this, "WLAN-Einstellungen", false);
        TextView disc = Ui.button(this, "Trennen", false);
        wifi.setOnClickListener(v -> openWifi());
        disc.setOnClickListener(v -> { link.close(); updateConn(); });
        addPair(wlanBox, wifi, disc, 10);
        c0.addView(wlanBox);

        // Bluetooth (Pearl)
        btList = new LinearLayout(this);
        btList.setOrientation(LinearLayout.VERTICAL);
        btBox.addView(Ui.text(this, "Gekoppelte Drucker – antippen zum Verbinden:", 13, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 14, 0, 4));
        btBox.addView(btList);
        TextView scan = Ui.button(this, "Neue Geräte suchen", false);
        scan.setOnClickListener(v -> discoverBt());
        btBox.addView(scan, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        TextView bts = Ui.button(this, "Bluetooth-Einstellungen", false);
        TextView disc2 = Ui.button(this, "Trennen", false);
        bts.setOnClickListener(v -> openBt());
        disc2.setOnClickListener(v -> { link.close(); updateConn(); });
        addPair(btBox, bts, disc2, 10);
        btBox.addView(Ui.text(this, "Tipp: Liene-App vorher schließen – ein Bluetooth-Drucker kann nur mit einer App gleichzeitig sprechen.", 12, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        c0.addView(btBox);

        LinearLayout wl = new LinearLayout(this);
        wl.setOrientation(LinearLayout.VERTICAL);
        LinearLayout c1 = section(wl, "So verbindest du dich");
        c1.addView(Ui.text(this, "1.  Drucker einschalten\n2.  Liene-App schließen (sonst blockiert sie den Drucker)\n3.  In den WLAN-Einstellungen mit „Liene Photo Printer [006G]“ verbinden – das Passwort steht in der Liene-App unter „Direktverbindung (WLAN)“ oder auf dem Drucker\n4.  Android meldet „Kein Internet“ → „Verbunden bleiben“ wählen\n5.  Zurück in BildWerk → „Verbinden (WLAN-Direkt)“", 14, Ui.TEXT, Ui.REG));

        LinearLayout c2 = section(wl, "Im Heim-WLAN suchen");
        c2.addView(Ui.text(this, "Falls der Drucker mit deinem Heim-WLAN verbunden ist.", 12, Ui.MUTED, Ui.REG));
        TextView search = Ui.button(this, "Drucker suchen", false);
        search.setOnClickListener(v -> discover());
        c2.addView(search, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        foundList = new LinearLayout(this);
        foundList.setOrientation(LinearLayout.VERTICAL);
        c2.addView(foundList);
        LinearLayout ipr = row();
        ipField = Ui.input(this, "IP-Adresse", false);
        ipField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        portField = Ui.input(this, "Port", false);
        portField.setInputType(InputType.TYPE_CLASS_NUMBER);
        portField.setText(String.valueOf(PrinterLink.DEFAULT_PORT));
        ipr.addView(ipField, new LinearLayout.LayoutParams(0, -2, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(8);
        ipr.addView(portField, lp);
        c2.addView(ipr, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        TextView manual = Ui.button(this, "Mit IP verbinden", false);
        manual.setOnClickListener(v -> {
            String ip = ipField.getText().toString().trim();
            int port;
            try { port = Integer.parseInt(portField.getText().toString().trim()); } catch (Exception e) { port = PrinterLink.DEFAULT_PORT; }
            if (ip.isEmpty()) { toast("Bitte IP-Adresse eingeben"); return; }
            connect(ip, port, true);
        });
        c2.addView(manual, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        p.addView(wl);
        wlanBox.setTag(wl);

        LinearLayout c3 = section(p, "Drucker-Infos");
        infoText = Ui.text(this, "Verbinde dich, um Modell, Firmware und Papier zu sehen.", 14, Ui.TEXT, Ui.REG);
        c3.addView(infoText);
        TextView refresh = Ui.button(this, "Aktualisieren", false);
        refresh.setOnClickListener(v -> { if (link.isOpen()) bg.execute(this::loadDeviceInfo); else toast("Nicht verbunden"); });
        c3.addView(refresh, Ui.lpm(this, -1, -2, 0, 12, 0, 0));

        LinearLayout c4 = section(p, "Wartung");
        TextView clean = Ui.button(this, "Druckkopf reinigen", false);
        cleanBtn = clean;
        clean.setOnClickListener(v -> confirmSheet("Druckkopf reinigen?", "Lege dafür das Reinigungsblatt ein, falls dein Drucker eines verlangt. Der Drucker zieht das Blatt einmal durch.", "Reinigen", () -> simple("clean_eng", new JSONObject(), "Reinigung gestartet")));
        TextView resume = Ui.button(this, "Weiterdrucken", false);
        resume.setOnClickListener(v -> simple(link.bt ? "resume-printer" : "resume_printer", new JSONArray(), "Drucker setzt fort"));
        c4.addView(clean);
        c4.addView(resume, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        TextView cancel = Ui.button(this, "Aktuellen Auftrag abbrechen", false);
        cancel.setOnClickListener(v -> {
            int job = prefs.getInt("lastJob", 0);
            Object params = PrinterLink.arr(job);
            if (link.bt) { JSONObject o = new JSONObject(); try { o.put("job-id", job); } catch (Exception ignored) { } params = o; }
            simple(link.bt ? "cancel-job" : "cancel_job", params, "Auftrag abgebrochen");
        });
        c4.addView(cancel, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        updatePrinterUi();
        return sv;
    }

    void simple(String method, Object params, String okMsg) {
        if (!link.isOpen()) { toast("Bitte zuerst verbinden"); return; }
        bg.execute(() -> {
            String m;
            try {
                JSONObject a = link.call(method, params, 6000);
                int c = PrinterLink.errorCode(a);
                m = c == 0 ? okMsg : Texte.fehler(c);
            } catch (Exception e) { m = "Fehler: " + e.getMessage(); }
            final String f = m;
            ui.post(() -> toast(f));
        });
    }

    NsdManager nsd;
    NsdManager.DiscoveryListener discovery;
    WifiManager.MulticastLock mlock;

    void discover() {
        foundList.removeAllViews();
        TextView wait = Ui.text(this, "Suche läuft (10 Sekunden) …", 13, Ui.MUTED, Ui.REG);
        foundList.addView(wait, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        nsd = getSystemService(NsdManager.class);
        try {
            WifiManager wm = getApplicationContext().getSystemService(WifiManager.class);
            mlock = wm.createMulticastLock("bildwerk");
            mlock.setReferenceCounted(false);
            mlock.acquire();
        } catch (Exception ignored) { }
        final int[] found = {0};
        discovery = new NsdManager.DiscoveryListener() {
            public void onStartDiscoveryFailed(String t, int c) { ui.post(() -> wait.setText("Suche nicht möglich (" + c + ")")); }
            public void onStopDiscoveryFailed(String t, int c) { }
            public void onDiscoveryStarted(String t) { log("mDNS-Suche gestartet"); }
            public void onDiscoveryStopped(String t) { }
            public void onServiceLost(NsdServiceInfo s) { }
            public void onServiceFound(NsdServiceInfo s) {
                log("Gefunden: " + s.getServiceName());
                nsd.resolveService(s, new NsdManager.ResolveListener() {
                    public void onResolveFailed(NsdServiceInfo i, int c) { log("Auflösen fehlgeschlagen: " + c); }
                    public void onServiceResolved(NsdServiceInfo i) {
                        String host = i.getHost() == null ? null : i.getHost().getHostAddress();
                        if (host == null) return;
                        found[0]++;
                        ui.post(() -> {
                            TextView b = Ui.button(MainActivity.this, i.getServiceName() + "  ·  " + host, false);
                            b.setOnClickListener(v -> connect(host, i.getPort(), true));
                            foundList.addView(b, Ui.lpm(MainActivity.this, -1, -2, 0, 8, 0, 0));
                        });
                    }
                });
            }
        };
        try { nsd.discoverServices("_hniot._tcp", NsdManager.PROTOCOL_DNS_SD, discovery); }
        catch (Exception e) { wait.setText("Suche nicht möglich: " + e.getMessage()); }
        ui.postDelayed(() -> {
            try { nsd.stopServiceDiscovery(discovery); } catch (Exception ignored) { }
            try { if (mlock != null) mlock.release(); } catch (Exception ignored) { }
            wait.setText(found[0] == 0 ? "Kein Drucker im Heim-WLAN gefunden. Nutze WLAN-Direkt oder gib die IP ein." : found[0] + " gefunden – antippen zum Verbinden:");
        }, 10000);
    }

    // ------------------------------------------------------------------ Dialoge

    Dialog sheet() {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return d;
    }

    LinearLayout sheetBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        return box;
    }

    void showSheet(Dialog d, LinearLayout box) {
        ScrollView sv = new ScrollView(this);
        sv.setBackground(Ui.round(0xFF100D08, dp(28), 0x33D4AF37, dp(1)));
        sv.addView(box);
        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels - dp(20), dp(560)), -2);
            w.setGravity(Gravity.BOTTOM);
            w.getAttributes().y = dp(16);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.6f);
        }
        d.show();
    }

    void confirmSheet(String t, String m, String yes, Runnable r) {
        Dialog d = sheet();
        LinearLayout b = sheetBox();
        b.addView(Ui.text(this, t, 17, Ui.TEXT, Ui.SEMI));
        b.addView(Ui.text(this, m, 14, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 8, 0, 0));
        TextView no = Ui.button(this, "Schließen", false);
        TextView ok = Ui.button(this, yes, true);
        no.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> { d.dismiss(); r.run(); });
        addPair(b, no, ok, 20);
        showSheet(d, b);
    }

    void showLog() {
        Dialog d = sheet();
        LinearLayout b = sheetBox();
        b.addView(Ui.text(this, "Verbindungsprotokoll", 17, Ui.TEXT, Ui.SEMI));
        String txt;
        synchronized (logLines) { txt = logLines.isEmpty() ? "Noch keine Einträge." : String.join("\n", logLines); }
        TextView t = Ui.text(this, txt, 11, Ui.MUTED, Typeface_mono());
        t.setTextIsSelectable(true);
        b.addView(t, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        TextView close = Ui.button(this, "Schließen", false);
        TextView share = Ui.button(this, "Teilen", true);
        close.setOnClickListener(v -> d.dismiss());
        final String all = txt;
        share.setOnClickListener(v -> {
            Intent s = new Intent(Intent.ACTION_SEND).setType("text/plain");
            s.putExtra(Intent.EXTRA_SUBJECT, "BildWerk " + version + " – Protokoll");
            s.putExtra(Intent.EXTRA_TEXT, "BildWerk " + version + " · " + Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + "\n\n" + all);
            startActivity(Intent.createChooser(s, "Protokoll teilen"));
        });
        addPair(b, close, share, 16);
        showSheet(d, b);
    }

    static android.graphics.Typeface Typeface_mono() { return android.graphics.Typeface.MONOSPACE; }

    // ------------------------------------------------------------------ Einstellungen

    View buildSettingsPage() {
        LinearLayout p = new LinearLayout(this);
        ScrollView sv = scrollPage(p);
        LinearLayout c1 = section(p, "Drucken");
        toggle(c1, "Zuletzt genutzten Rahmen merken", "Sonst startet BildWerk immer randlos", "keepFrame", true, null);
        toggle(c1, "Beim Start automatisch verbinden", "Mit dem zuletzt genutzten Drucker", "autoConnect", true, null);

        LinearLayout c2 = section(p, "Hilfe bei Problemen");
        c2.addView(Ui.text(this, "Das Protokoll zeigt jeden Schritt der Verbindung. Schick es mir, wenn etwas nicht klappt.", 13, Ui.MUTED, Ui.REG));
        TextView lg = Ui.button(this, "Verbindungsprotokoll anzeigen", false);
        lg.setOnClickListener(v -> showLog());
        c2.addView(lg, Ui.lpm(this, -1, -2, 0, 12, 0, 0));

        LinearLayout c3 = section(p, "Updates");
        TextView us = Ui.text(this, "Wird bei jedem Start über GitHub geprüft.", 13, Ui.MUTED, Ui.REG);
        us.setTag("updateStatus");
        c3.addView(us);
        TextView chk = Ui.button(this, "Jetzt nach Updates suchen", false);
        chk.setOnClickListener(v -> { us.setText("Suche läuft …"); bg.execute(() -> checkUpdateManual(us)); });
        c3.addView(chk, Ui.lpm(this, -1, -2, 0, 12, 0, 0));

        LinearLayout c4 = section(p, "Berechtigungen");
        permStatus = permRows(c4);
        TextView allP = Ui.button(this, "Alle erlauben", false);
        allP.setOnClickListener(v -> askAll());
        c4.addView(allP, Ui.lpm(this, -1, -2, 0, 14, 0, 0));

        LinearLayout c5 = section(p, "Über BildWerk");
        c5.addView(Ui.text(this, titleWithVersion("BildWerk", 0.5f), 16, Ui.TEXT, Ui.SEMI));
        c5.addView(Ui.text(this, "Von Christian Hitzler · gebaut mit Claude", 12, Ui.MUTED, Ui.REG));
        TextView infoBtn = Ui.button(this, "Infos & Neuerungen anzeigen", false);
        infoBtn.setOnClickListener(v -> showInfo(false));
        c5.addView(infoBtn, Ui.lpm(this, -1, -2, 0, 12, 0, 0));
        c5.addView(Ui.text(this, "Datenschutz: BildWerk spricht direkt mit deinem Drucker. Es gibt kein Konto, keine Werbung und kein Tracking. Fotos verlassen dein Handy nur Richtung Drucker. Internet wird nur für die Update-Prüfung bei GitHub und – bei Wetter-Rahmen – für Wetterdaten von Open-Meteo (Ort & Zeit der Aufnahme) genutzt.\n\nBildWerk ist eine private App und gehört nicht zu Liene oder Hannto.", 12, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 14, 0, 0));
        return sv;
    }

    interface OnToggle { void on(boolean v); }

    void toggle(LinearLayout parent, String t, String sub, String key, boolean def, OnToggle cb) {
        LinearLayout r = row();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.text(this, t, 14, Ui.TEXT, Ui.SEMI));
        col.addView(Ui.text(this, sub, 12, Ui.MUTED, Ui.REG));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(this);
        s.setChecked(prefs.getBoolean(key, def));
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new android.content.res.ColorStateList(st, new int[]{Ui.GOLD, 0xFF7A725F}));
        s.setTrackTintList(new android.content.res.ColorStateList(st, new int[]{0x88D4AF37, 0xFF2A2418}));
        s.setOnCheckedChangeListener((b, on) -> { prefs.edit().putBoolean(key, on).apply(); if (cb != null) cb.on(on); });
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());
        parent.addView(r, Ui.lpm(this, -1, -2, 0, parent.getChildCount() == 0 ? 0 : 14, 0, 0));
    }

    TextView permRow(LinearLayout parent, String t, String sub, View.OnClickListener l) {
        LinearLayout r = row();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.text(this, t, 14, Ui.TEXT, Ui.SEMI));
        col.addView(Ui.text(this, sub, 12, Ui.MUTED, Ui.REG));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        TextView st = Ui.chip(this, "");
        st.setOnClickListener(l);
        r.addView(st);
        parent.addView(r, Ui.lpm(this, -1, -2, 0, parent.getChildCount() == 0 ? 0 : 14, 0, 0));
        return st;
    }

    boolean notifOk() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    boolean granted(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    boolean[] permOk() {
        return new boolean[]{notifOk(), getPackageManager().canRequestPackageInstalls(), btAllowed(),
                granted(Manifest.permission.ACCESS_MEDIA_LOCATION), granted(Manifest.permission.ACCESS_COARSE_LOCATION)};
    }

    boolean allPermsOk() { for (boolean b : permOk()) if (!b) return false; return true; }

    /** Alle Berechtigungen der App als Liste (Reihenfolge wie permOk). */
    TextView[] permRows(LinearLayout pc) {
        TextView[] t = new TextView[5];
        t[0] = permRow(pc, "Benachrichtigungen", "Damit BildWerk nach einem Update fragt, ob es sich öffnen soll", v -> askNotif());
        t[1] = permRow(pc, "Apps installieren", "Für Updates direkt aus BildWerk", v -> askInstallPermission());
        t[2] = permRow(pc, "Bluetooth", "Für den Pearl N200 Pro", v -> askBt());
        t[3] = permRow(pc, "Standort in Fotos", "Damit Wetter-Rahmen den Aufnahmeort erkennen", v -> requestPermissions(new String[]{Manifest.permission.ACCESS_MEDIA_LOCATION}, REQ_MEDIA_LOC + 100));
        t[4] = permRow(pc, "Ungefährer Standort", "Für „📍 Aktueller Standort“ bei Wetter-Rahmen", v -> requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC + 100));
        return t;
    }

    /** Alle Laufzeit-Berechtigungen auf einmal anfragen, danach ggf. „Apps installieren“. */
    void askAll() {
        List<String> need = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33 && !notifOk()) need.add(Manifest.permission.POST_NOTIFICATIONS);
        if (Build.VERSION.SDK_INT >= 31 && !btAllowed()) { need.add(Manifest.permission.BLUETOOTH_CONNECT); need.add(Manifest.permission.BLUETOOTH_SCAN); }
        if (!granted(Manifest.permission.ACCESS_MEDIA_LOCATION)) need.add(Manifest.permission.ACCESS_MEDIA_LOCATION);
        if (!granted(Manifest.permission.ACCESS_COARSE_LOCATION)) need.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        askedMediaLoc = true;
        if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), REQ_ALL);
        else askInstallPermission();
    }

    void refreshPermStatus() {
        boolean[] ok = permOk();
        TextView[][] sets = {permStatus, infoPerm};
        for (TextView[] set : sets) {
            if (set == null) continue;
            for (int i = 0; i < set.length; i++) {
                if (set[i] == null) continue;
                set[i].setText(ok[i] ? "Erlaubt ✓" : "Erlauben");
                Ui.setChip(this, set[i], !ok[i]);
                if (ok[i]) set[i].setTextColor(Ui.GOLD);
            }
        }
    }

    void askNotif() { if (!notifOk()) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF); }

    void askInstallPermission() {
        if (getPackageManager().canRequestPackageInstalls()) return;
        try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
        catch (Exception x) { toast("Bitte in den Android-Einstellungen erlauben"); }
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        refreshPermStatus();
        if (rc == REQ_BT) refreshBonded();
        if (rc == REQ_MEDIA_LOC) loadWeather(true);
        if (rc == REQ_ALL && !getPackageManager().canRequestPackageInstalls()) askInstallPermission();
        if (rc == REQ_LOC && afterLocPermission != null && g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) { Runnable r = afterLocPermission; afterLocPermission = null; r.run(); }
    }

    // ------------------------------------------------------------------ Feedback

    View buildFeedbackPage() {
        LinearLayout p = new LinearLayout(this);
        ScrollView sv = scrollPage(p);
        LinearLayout c = section(p, "Worum geht's?");
        String[] opts = {"Fehler melden", "Idee / Wunsch", "Druckqualität", "Design", "Lob", "Sonstiges"};
        final TextView[] chips = new TextView[opts.length];
        final int[] sel = {0};
        LinearLayout row1 = row(), row2 = row();
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            chips[i] = Ui.chip(this, opts[i]);
            chips[i].setOnClickListener(v -> { sel[0] = idx; for (int k = 0; k < chips.length; k++) Ui.setChip(this, chips[k], k == idx); });
            (i < 3 ? row1 : row2).addView(chips[i], Ui.lpm(this, -2, -2, 0, 0, 8, 0));
        }
        Ui.setChip(this, chips[0], true);
        c.addView(row1);
        c.addView(row2, Ui.lpm(this, -1, -2, 0, 8, 0, 0));

        LinearLayout c2 = section(p, "Deine Nachricht");
        EditText msg = Ui.input(this, "Was ist passiert bzw. was wünschst du dir?", true);
        c2.addView(msg);
        CheckBox dev = new CheckBox(this);
        dev.setText("Geräteinfos & Protokoll anhängen");
        dev.setTextColor(Ui.MUTED);
        dev.setTypeface(Ui.REG);
        dev.setChecked(true);
        dev.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.GOLD));
        c2.addView(dev, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        TextView send = Ui.button(this, "Über GitHub senden", true);
        TextView other = Ui.button(this, "Anders teilen …", false);
        c2.addView(send, Ui.lpm(this, -1, -2, 0, 14, 0, 0));
        c2.addView(other, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        View.OnClickListener go = v -> {
            String body = msg.getText().toString().trim();
            if (body.isEmpty()) { toast("Bitte kurz beschreiben, worum es geht"); return; }
            String extra = "";
            if (dev.isChecked()) {
                StringBuilder sb = new StringBuilder("\n\n---\nBildWerk " + version + " (" + versionCode + ")\n" + Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE);
                synchronized (logLines) {
                    int from = Math.max(0, logLines.size() - (v == send ? 25 : 120));
                    if (logLines.size() > 0) sb.append("\n\nProtokoll:\n");
                    for (int i = from; i < logLines.size(); i++) sb.append(logLines.get(i)).append('\n');
                }
                extra = sb.toString();
            }
            String full = body + extra;
            String t = "[" + opts[sel[0]] + "] " + (body.length() > 50 ? body.substring(0, 50) + "…" : body);
            if (v == send) {
                if (full.length() > 6000) full = full.substring(0, 6000);
                Uri u = Uri.parse("https://github.com/" + Updater.REPO + "/issues/new?title=" + Uri.encode(t) + "&body=" + Uri.encode(full));
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception x) { toast("Kein Browser gefunden"); }
            } else {
                Intent s = new Intent(Intent.ACTION_SEND).setType("text/plain");
                s.putExtra(Intent.EXTRA_SUBJECT, "BildWerk-Feedback: " + opts[sel[0]]);
                s.putExtra(Intent.EXTRA_TEXT, t + "\n\n" + full);
                startActivity(Intent.createChooser(s, "Feedback senden"));
            }
        };
        send.setOnClickListener(go);
        other.setOnClickListener(go);
        return sv;
    }

    // ------------------------------------------------------------------ Intro & Infos

    void showIntro() {
        boolean info = prefs.getLong("infoSeen", 0) != versionCode;
        FrameLayout intro = new FrameLayout(this);
        intro.setBackgroundColor(0xFF050505);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        col.addView(logo, new LinearLayout.LayoutParams(dp(110), dp(110)));
        TextView t = Ui.text(this, "BildWerk", 30, Ui.TEXT, Ui.XBOLD);
        col.addView(t, Ui.lpm(this, -2, -2, 0, 8, 0, 0));
        intro.addView(col, new FrameLayout.LayoutParams(-1, -1));
        root.addView(intro, new FrameLayout.LayoutParams(-1, -1));
        logo.setScaleX(0.85f); logo.setScaleY(0.85f); logo.setAlpha(0f); t.setAlpha(0f);
        logo.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(500).setInterpolator(new DecelerateInterpolator()).start();
        t.animate().alpha(1f).setStartDelay(200).setDuration(400).start();
        ui.postDelayed(() -> {
            if (info) showInfo(prefs.getLong("infoSeen", 0) == 0);
            intro.animate().alpha(0f).setDuration(300).withEndAction(() -> root.removeView(intro)).start();
        }, 1000);
    }

    void showInfo(boolean firstStart) {
        if (infoOverlay != null) return;
        FrameLayout ov = new FrameLayout(this);
        ov.setBackground(Ui.pageBg());
        ov.setClickable(true);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(dp(26), dp(30), dp(26), dp(30));
        sv.addView(b);
        ov.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        b.addView(logo, new LinearLayout.LayoutParams(dp(84), dp(84)));
        b.addView(Ui.text(this, titleWithVersion("BildWerk", 0.4f), 34, Ui.TEXT, Ui.XBOLD), Ui.lpm(this, -2, -2, 0, 10, 0, 0));
        b.addView(Ui.text(this, firstStart ? "Willkommen! Deine eigene Druck-App für deine Liene-Drucker:" : "Das kann BildWerk:", 16, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 4, 0, 22));
        String[][] feats = {
                {"Zwei Drucker", "Liene Photo Printer über WLAN und Pearl N200 Pro über Bluetooth – einfach unter „Drucker“ wählen."},
                {"Direkt drucken", "Ohne Liene-App, ohne Konto, ohne Werbung – BildWerk spricht selbst mit dem Drucker."},
                {"62 Rahmen", "Elegant (Art déco, Marmor, Barock, Smaragd …), Klassisch, Polaroid, Urlaub, Anlässe, alle vier Jahreszeiten, Wetter und Lustiges – mit eigenem Text."},
                {"Automatisch zugeschnitten", "Das Foto passt sich jedem Rahmen an, Gesichter werden erkannt und mittig gesetzt."},
                {"Oder selbst anpassen", "Verschieben, zoomen, „Füllen“ oder „Ganzes Bild“, Hoch- oder Querformat."},
                {"Wetter-Rahmen", "Zeigen das Wetter zum Zeitpunkt der Aufnahme – Temperatur, Wetterlage, Ort, Datum und Uhrzeit. Auch im WetterWerk-Look."},
                {"Text-Editor", "Beliebig viele Texte aufs Bild – 13 Schriften, 12 Farben, Schatten, Kontur oder Banner, frei drehbar und verschiebbar."},
                {"Papierformate", "Fotodrucker: 4 × 6\" und 4 × 7\" · Pearl: 2 × 3\" und 4 × 7\" – wird nach dem Verbinden erkannt."},
                {"Kopien & Fortschritt", "Bis zu 20 Kopien, und du siehst jeden Druckschritt: Gelb, Magenta, Cyan, Schutzschicht."},
                {"Teilen & Speichern", "Fertige Bilder mit Rahmen und Text per WhatsApp, Mail & Co. verschicken oder in der Galerie speichern – ganz ohne Drucker."},
                {"Aus der Galerie teilen", "Foto in der Galerie teilen → BildWerk wählen → drucken."},
                {"Wartung", "Druckkopf reinigen, nach einer Störung weiterdrucken, Aufträge abbrechen."},
                {"Fehler auf Deutsch", "Papier leer, Farbband leer, Deckel offen … klar verständlich."}
        };
        for (String[] f : feats) {
            LinearLayout r = new LinearLayout(this);
            View dot = new View(this);
            dot.setBackground(Ui.round(Ui.GOLD, dp(4), 0, 0));
            r.addView(dot, Ui.lpm(this, dp(8), dp(8), 0, 8, 14, 0));
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(Ui.text(this, f[0], 17, Ui.TEXT, Ui.SEMI));
            col.addView(Ui.text(this, f[1], 14, Ui.MUTED, Ui.REG));
            r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            b.addView(r, Ui.lpm(this, -1, -2, 0, 0, 0, 16));
        }
        LinearLayout nw = Ui.card(this);
        nw.addView(Ui.text(this, "Neu in Version " + version, 15, Ui.GOLD, Ui.SEMI));
        nw.addView(Ui.text(this, "•  Neu: Alle Berechtigungen gesammelt auf einen Blick – mit „Alle erlauben“\n•  Neu: Updates kommen jetzt zuverlässig über GitHub (auch ohne Release)\n•  Update-Fenster mittig im BildWerk-Design\n•  62 Rahmen inkl. „Elegant“, Text-Editor, Wetter, Teilen, Pearl & Fotodrucker", 14, Ui.TEXT, Ui.REG), Ui.lpm(this, -1, -2, 0, 6, 0, 0));
        b.addView(nw, Ui.lpm(this, -1, -2, 0, 10, 0, 0));
        if (firstStart || !allPermsOk()) {
            LinearLayout pc = Ui.card(this);
            pc.addView(Ui.text(this, "Kurz einrichten", 15, Ui.GOLD, Ui.SEMI));
            pc.addView(Ui.text(this, "Alle Berechtigungen auf einen Blick – du kannst sie später unter Einstellungen ändern.", 12, Ui.MUTED, Ui.REG), Ui.lpm(this, -1, -2, 0, 4, 0, 6));
            infoPerm = permRows(pc);
            TextView all = Ui.button(this, "Alle erlauben", true);
            all.setOnClickListener(v -> askAll());
            pc.addView(all, Ui.lpm(this, -1, -2, 0, 16, 0, 0));
            b.addView(pc, Ui.lpm(this, -1, -2, 0, 14, 0, 0));
            refreshPermStatus();
        }
        TextView go = Ui.button(this, "Los geht's", true);
        go.setOnClickListener(v -> closeInfo());
        b.addView(go, Ui.lpm(this, -1, -2, 0, 24, 0, 0));
        infoOverlay = ov;
        root.addView(ov, new FrameLayout.LayoutParams(-1, -1));
        root.requestApplyInsets();
        ov.setAlpha(0f);
        ov.setTranslationY(dp(30));
        ov.animate().alpha(1f).translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator()).start();
    }

    void closeInfo() {
        View ov = infoOverlay;
        if (ov == null) return;
        infoOverlay = null;
        infoPerm = null;
        prefs.edit().putLong("infoSeen", versionCode).apply();
        ov.animate().alpha(0f).setDuration(220).withEndAction(() -> root.removeView(ov)).start();
    }

    // ------------------------------------------------------------------ Updates

    void checkUpdate() {
        try {
            Updater.Release r = Updater.latest();
            if (r != null && Updater.newer(r.version, version)) ui.post(() -> showUpdate(r));
        } catch (Exception ignored) { }
    }

    void checkUpdateManual(TextView status) {
        String msg;
        Updater.Release r = null;
        try {
            r = Updater.latest();
            if (r == null) msg = "Noch keine Version auf GitHub gefunden.";
            else if (Updater.newer(r.version, version)) msg = "Version " + r.version + " ist verfügbar.";
            else msg = "Du hast die neueste Version (" + version + ").";
        } catch (Exception e) { msg = "Keine Verbindung zu GitHub (im Drucker-WLAN gibt es kein Internet)."; }
        final String m = msg;
        final Updater.Release rf = r;
        ui.post(() -> { status.setText(m); if (rf != null && Updater.newer(rf.version, version)) showUpdate(rf); });
    }

    void showUpdate(Updater.Release r) {
        if (isFinishing()) return;
        Dialog d = sheet();
        LinearLayout b = sheetBox();
        b.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        b.addView(logo, new LinearLayout.LayoutParams(dp(64), dp(64)));
        TextView t = Ui.text(this, "Update verfügbar", 20, Ui.TEXT, Ui.XBOLD);
        b.addView(t, Ui.lpm(this, -2, -2, 0, 10, 0, 0));
        b.addView(Ui.text(this, version + "  →  " + r.version, 14, Ui.GOLD, Ui.SEMI), Ui.lpm(this, -2, -2, 0, 2, 0, 12));
        if (!r.notes.isEmpty()) {
            LinearLayout nc = Ui.card(this);
            nc.setBackground(Ui.round(Ui.CARD2, dp(16), Ui.LINE, dp(1)));
            nc.addView(Ui.text(this, r.notes.replace("\r", ""), 13, Ui.TEXT, Ui.REG));
            b.addView(nc, Ui.lp(-1, -2));
        }
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.GOLD));
        bar.setVisibility(View.GONE);
        b.addView(bar, Ui.lpm(this, -1, dp(8), 0, 14, 0, 0));
        TextView later = Ui.button(this, "Später", false);
        TextView now = Ui.button(this, "Aktualisieren", true);
        addPair(b, later, now, 18);
        later.setOnClickListener(x -> d.dismiss());
        now.setOnClickListener(x -> {
            if (!getPackageManager().canRequestPackageInstalls()) { askInstallPermission(); return; }
            now.setEnabled(false); later.setEnabled(false);
            now.setText("Lädt …");
            bar.setVisibility(View.VISIBLE);
            d.setCancelable(false);
            new Thread(() -> {
                try {
                    File f = Updater.download(this, r, (dn, tt) -> ui.post(() -> bar.setProgress(tt > 0 ? (int) (dn * 1000 / tt) : 0)));
                    ui.post(() -> now.setText("Installiert …"));
                    Updater.install(this, f);
                } catch (Exception e) {
                    ui.post(() -> { toast("Update fehlgeschlagen: " + e.getMessage()); d.dismiss(); });
                }
            }).start();
        });
        ScrollView sv = new ScrollView(this);
        sv.setBackground(Ui.round(0xFF100D08, dp(28), 0x55D4AF37, dp(1)));
        sv.addView(b);
        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels - dp(40), dp(460)), -2);
            w.setGravity(Gravity.CENTER);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.7f);
        }
        d.show();
    }
}
