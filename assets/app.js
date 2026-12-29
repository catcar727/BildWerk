/* BildWerk – Aufbau wie FunkStille / WetterWerk / MuskelWerk */
'use strict';
const N = window.N || null;
const U = window.U || (window.DESKTOP ? N : null); // Selbst-Update: nur Direkt-Fassung und Windows, nicht bei Google Play
const FASSUNG = window.DESKTOP ? 'windows' : U ? 'direkt' : 'play';
const $ = s => document.querySelector(s), $$ = s => [...document.querySelectorAll(s)];
const esc = t => String(t == null ? '' : t).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));
const VER = N ? N.version() : '1.20';
const VCODE = N ? +N.versionCode() : 10;
const UPD_REPO = 'catcar727/BildWerk';
const LS = {
  get(k, d) { try { const v = localStorage.getItem('bw_' + k); return v == null ? d : JSON.parse(v); } catch (e) { return d; } },
  set(k, v) { try { localStorage.setItem('bw_' + k, JSON.stringify(v)); } catch (e) {} }
};
const cfg = Object.assign({autoUpdate: true, bubble: true}, LS.get('cfg', {}));
const saveCfg = () => LS.set('cfg', cfg);
let toastT;
function toast(t) { const e = $('#toast'); e.textContent = t; e.classList.add('show'); clearTimeout(toastT); toastT = setTimeout(() => e.classList.remove('show'), 2600); }
window.toast = toast;
$$('.vlabel').forEach(e => e.textContent = VER);
const J = (s, d) => { try { return JSON.parse(s); } catch (e) { return d; } };
const css = c => '#' + ((+c) & 0xFFFFFF).toString(16).padStart(6, '0');
const hell = c => { c = +c; const r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255; return (r * 299 + g * 587 + b * 114) / 1000 > 150; };

/* ---------- Daten aus der App ---------- */
const FRAMES = N ? J(N.frames(), []) : [{k: 0, n: 'Randlos', c: 'Klassisch', t: false, d: ''}, {k: 5, n: 'Polaroid', c: 'Polaroid', t: true, d: 'Dezember 2026'}];
const CATS = N ? J(N.categories(), ['Alle']) : ['Alle', 'Klassisch', 'Polaroid'];
const FONTS = N ? J(N.fonts(), []) : [['Handschrift', 'caveat_bold'], ['Pinsel', 'pacifico']];
const COLORS = N ? J(N.colors(), []) : [0xFFFFFFFF, 0xFF1E1E1E];
const FX = ['Normal', 'Schatten', 'Kontur', 'Banner'];
const FONT_GROUPS = [['W', 'Weihnachtlich'], ['S', 'Schreibschrift'], ['H', 'Handschrift'], ['A', 'Auffällig'], ['K', 'Klassisch & klar']];
const frameBy = k => FRAMES.find(f => f.k === k) || FRAMES[0];

/* ---------- Zustand des Bilds ---------- */
let ptype = N ? N.ptype() : 0;
let formats = N ? J(N.formats(), []) : [{n: '4 × 6"', w: 1200, h: 1800}];
const S = {
  kind: LS.get('kind', 50), text: '', capFont: -1, capColor: 0, capScale: 1, frameColor: LS.get('frameColor', 0), edited: false,
  zoom: 1, cx: .5, cy: .5, fit: false, landscape: false, layers: [],
  fmt: LS.get('fmt' + ptype, 0), copies: 1, cat: LS.get('cat', 0)
};
if (!FRAMES.some(f => f.k === S.kind)) S.kind = FRAMES[0].k;
S.text = LS.get('capText', frameBy(S.kind).d);
S.capScale = LS.get('capScale', 1);
let photo = null;           // {w,h,v}
/* Collage: Aufteilung, Fuge, Fotos je Feld (Hauptfoto = Hintergrund) */
const LAYOUTS = [
  {id: '1', n: 'Einzelbild', c: [[0, 0, 1, 1]]},
  {id: '2h', n: 'Halb · oben/unten', c: [[0, 0, 1, .5], [0, .5, 1, .5]]},
  {id: '2v', n: 'Halb · links/rechts', c: [[0, 0, .5, 1], [.5, 0, .5, 1]]},
  {id: '4', n: '4 Felder', g: [2, 2]},
  {id: '6', n: '6 Felder', g: [2, 3]},
  {id: '8', n: '8 Felder', g: [2, 4]},
  {id: '9', n: '9 Felder', g: [3, 3]},
  {id: '2r', n: '2 Kästchen + Rechteck', c: [[0, 0, .5, .5], [.5, 0, .5, .5], [0, .5, 1, .5]]},
  {id: 'r2', n: 'Rechteck + 2 Kästchen', c: [[0, 0, 1, .5], [0, .5, .5, .5], [.5, .5, .5, .5]]},
  {id: '3t', n: '1 groß + 2 klein', c: [[0, 0, 1, .62], [0, .62, .5, .38], [.5, .62, .5, .38]]},
  {id: '3l', n: '1 groß links + 2', c: [[0, 0, .6, 1], [.6, 0, .4, .5], [.6, .5, .4, .5]]},
  {id: '4b', n: '1 groß + 3 klein', c: [[0, 0, 1, .62], [0, .62, 1 / 3, .38], [1 / 3, .62, 1 / 3, .38], [2 / 3, .62, 1 / 3, .38]]},
  {id: '5', n: '2 + 3', c: [[0, 0, .5, .5], [.5, 0, .5, .5], [0, .5, 1 / 3, .5], [1 / 3, .5, 1 / 3, .5], [2 / 3, .5, 1 / 3, .5]]},
  {id: '3s', n: '3 Streifen', c: [[0, 0, 1, 1 / 3], [0, 1 / 3, 1, 1 / 3], [0, 2 / 3, 1, 1 / 3]]}
];
LAYOUTS.forEach(l => { if (l.g) { l.c = []; for (let r = 0; r < l.g[1]; r++) for (let k = 0; k < l.g[0]; k++) l.c.push([k / l.g[0], r / l.g[1], 1 / l.g[0], 1 / l.g[1]]); } });
const GAPS = [['Ohne', 0], ['Schmal', .012], ['Mittel', .025], ['Breit', .045]];
const GAP_COLORS = [0xFFFFFFFF, 0xFFF4EADB, 0xFF111111, 0xFF9E1B22, 0xFF143D2B, 0xFFC9A24A, 0];
const COL = Object.assign({id: '1', gap: .012, gapColor: 0xFFFFFFFF}, LS.get('col', {}));
COL.cells = [];
let selCell = -1;
const colOn = () => COL.id !== '1';
const hasContent = () => !!photo || COL.cells.some(c => c && c.id >= 0);
let weather = {v: 0};
let conn = {open: false, type: ptype, busy: false};
let printing = false;
const PREVIEW_LONG = 1100;   // Pixel der Rahmen-Ebenen (lange Seite)

function stateJson() {
  return JSON.stringify({kind: S.kind, text: S.text, capFont: S.capFont, capColor: S.capColor, capScale: S.capScale, frameColor: (+S.frameColor) >>> 0, zoom: S.zoom, cx: S.cx, cy: S.cy,
    fit: S.fit, landscape: S.landscape, gap: COL.gap, gapColor: (+COL.gapColor) >>> 0,
    cells: colOn() ? colRects().map((r, i) => { const c = COL.cells[i]; return {x: r[0], y: r[1], w: r[2], h: r[3], id: c ? c.id : -1, zoom: c ? c.zoom : 1, cx: c ? c.cx : .5, cy: c ? c.cy : .5}; }) : [],
    layers: S.layers.map(l => ({text: l.text, font: l.font, color: l.color, effect: l.effect, size: l.size, x: l.x, y: l.y, rot: l.rot}))});
}

/* ---------- Polli ---------- */
const TIPS = [
  'Tipp ein Rahmen-Bild an, dann siehst du es sofort im Foto.',
  'Mit zwei Fingern zoomst du ins Foto.',
  '„Automatisch“ sucht Gesichter und setzt sie in die Mitte.',
  'Wetter-Rahmen zeigen das Wetter zur Aufnahme – Ort und Zeit kommen aus dem Foto.',
  'Teilen schickt das fertige Bild mit Rahmen, ganz ohne Drucker.',
  'Schließ die Liene-App, sonst blockiert sie den Drucker.',
  'Eigene Texte kannst du direkt im Bild verschieben.',
  'Unter „Drucker“ siehst du Papier, Akku und Meldungen.',
  'Unter „Aufteilung“ machst du aus mehreren Fotos eine Collage.'
];
function renderHero(msg) {
  const f = $('#polli');
  f.classList.remove('happy', 'sleepy', 'busy');
  const pn = ptype === 1 ? 'Pearl' : 'Photo Printer';
  let t, s, mouth = 'M52 63q8 6 16 0';
  if (printing) { f.classList.add('busy'); t = 'Druckt …'; s = 'Gleich hältst du dein Foto in der Hand.'; mouth = 'M53 63q7 4 14 0'; }
  else if (!hasContent()) { f.classList.add(conn.open ? 'happy' : 'sleepy'); t = 'Foto wählen'; s = conn.open ? pn + ' ist bereit.' : 'Tipp auf das Bild unten, um loszulegen.'; mouth = conn.open ? 'M50 62q10 9 20 0' : 'M55 64h10'; }
  else if (conn.open) { f.classList.add('happy'); t = 'Bereit'; s = pn + ' verbunden · ' + (formats[S.fmt] || {}).n + (paper.left != null ? ' · noch ' + paper.left + ' Blatt' : ''); mouth = 'M50 62q10 9 20 0'; }
  else { t = 'Fast fertig'; s = 'Kein Drucker verbunden. Teilen geht trotzdem.'; }
  $('#sayT').textContent = t; $('#sayS').textContent = s;
  $('#mouth').setAttribute('d', mouth);
  if (msg !== undefined) $('#bubble').textContent = msg;
}
let bubT = 0;
new MutationObserver(() => { clearTimeout(bubT); if ($('#bubble').textContent) bubT = setTimeout(() => { $('#bubble').textContent = ''; }, 7000); }).observe($('#bubble'), {childList: true, characterData: true, subtree: true});
$('#polli').addEventListener('click', () => {
  const f = $('#polli'); f.classList.remove('poke'); void f.getBoundingClientRect(); f.classList.add('poke');
  $('#bubble').textContent = TIPS[Math.floor(Math.random() * TIPS.length)];
});

/* ---------- Vorschau: Papier, Fenster, Foto ---------- */
let geo = {dw: 0, dh: 0, PW: 0, PH: 0, win: [0, 0, 1, 1, 0]};
function paperPx() {
  const f = formats[S.fmt] || formats[0] || {w: 1200, h: 1800};
  let w = f.w, h = f.h; if (S.landscape) [w, h] = [h, w];
  const k = PREVIEW_LONG / Math.max(w, h);
  return [Math.round(w * k), Math.round(h * k)];
}
function layout() {
  const [PW, PH] = paperPx();
  const st = $('#stage');
  const cs = getComputedStyle(st), maxW = Math.max(120, (st.clientWidth || 320) - parseFloat(cs.paddingLeft) - parseFloat(cs.paddingRight)), maxH = Math.max(110, (st.clientHeight || 300) - parseFloat(cs.paddingTop) - parseFloat(cs.paddingBottom));
  let dw = maxW, dh = maxW * PH / PW;
  if (dh > maxH) { dh = maxH; dw = maxH * PW / PH; }
  dw = Math.round(dw); dh = Math.round(dh);
  const p = $('#paper'); p.style.width = dw + 'px'; p.style.height = dh + 'px';
  const w = N ? J(N.window(S.kind, PW, PH), [0, 0, PW, PH, 0]) : [PW * .06, PH * .06, PW * .94, PH * .75, 0];
  geo = {dw, dh, PW, PH, win: [w[0] / PW, w[1] / PH, w[2] / PW, w[3] / PH, w[4] / PW]};
  const W = $('#win');
  W.style.left = geo.win[0] * dw + 'px'; W.style.top = geo.win[1] * dh + 'px';
  W.style.width = (geo.win[2] - geo.win[0]) * dw + 'px'; W.style.height = (geo.win[3] - geo.win[1]) * dh + 'px';
  W.style.borderRadius = geo.win[4] * dw + 'px';
  W.style.background = S.fit || (colOn() && !photo) ? '#fff' : 'transparent';
  clamp(); placePhoto(); renderCells(); renderLayers();
}
const winW = () => (geo.win[2] - geo.win[0]) * geo.dw, winH = () => (geo.win[3] - geo.win[1]) * geo.dh;
function scale(fit, zoom) {
  if (!photo) return 1;
  const sx = winW() / photo.w, sy = winH() / photo.h;
  return (fit ? Math.min(sx, sy) : Math.max(sx, sy)) * zoom;
}
function clamp() {
  if (!photo || !geo.dw) return;
  S.zoom = Math.max(S.fit ? .5 : 1, Math.min(6, S.zoom));
  const s = scale(S.fit, S.zoom);
  const hw = winW() / 2 / s / photo.w, hh = winH() / 2 / s / photo.h;
  S.cx = hw >= .5 ? .5 : Math.max(hw, Math.min(1 - hw, S.cx));
  S.cy = hh >= .5 ? .5 : Math.max(hh, Math.min(1 - hh, S.cy));
}
function placeImg(img, fit, zoom, cx, cy) {
  const s = scale(fit, zoom), w = photo.w * s, h = photo.h * s;
  img.style.width = w + 'px'; img.style.height = h + 'px';
  img.style.left = (winW() / 2 - cx * w) + 'px'; img.style.top = (winH() / 2 - cy * h) + 'px';
}
function placePhoto() {
  const ph = $('#photo'), sf = $('#soft');
  $('#empty').hidden = !!photo || colOn();
  if (!photo) { ph.style.display = 'none'; sf.style.display = 'none'; return; }
  ph.style.display = 'block';
  placeImg(ph, S.fit, S.zoom, S.cx, S.cy);
  sf.style.display = S.fit ? 'block' : 'none';
  if (S.fit) placeImg(sf, false, 1, .5, .5);
}
const imgCache = {};
function swapSrc(el, url) {
  if (el.dataset.src === url) return;
  el.dataset.src = url;
  const im = new Image();
  im.onload = () => { if (el.dataset.src === url) el.src = url; };
  im.src = url;
}
function layerUrl(part) {
  const [PW, PH] = paperPx();
  let u = 'layer?part=' + part + '&k=' + S.kind + '&w=' + PW + '&h=' + PH + '&wv=' + weather.v + '&fc=' + ((+S.frameColor) >>> 0);
  if (part === 'front') u += '&t=' + encodeURIComponent(S.text) + '&f=' + S.capFont + '&c=' + ((+S.capColor) >>> 0) + '&s=' + Math.round(S.capScale * 100);
  return u;
}
let frontT;
function refreshFrame(immediate) {
  swapSrc($('#lBack'), layerUrl('back'));
  clearTimeout(frontT);
  const go = () => swapSrc($('#lFront'), layerUrl('front'));
  if (immediate) go(); else frontT = setTimeout(go, 260);
}

/* Eigene Rahmenfarbe – für jeden Rahmen, 0 = Originalfarbe */
const FRAME_COLORS = [0, 0xFF000000, 0xFFFFFFFF, 0xFFF4EADB, 0xFFC9A24A, 0xFF6E6E6E, 0xFF9E1B22, 0xFF5A1426, 0xFFF6D6DE,
  0xFF143D2B, 0xFF105240, 0xFFCFEBDD, 0xFF0E1830, 0xFF2D5AA8, 0xFF8EC5E8, 0xFF6A3B1C, 0xFFE8B04B, 0xFF8E5CC9];
const frameDots = () => FRAME_COLORS.map(c => c ? `<button class="${(+c >>> 0) === (+S.frameColor >>> 0) ? 'on' : ''}" data-fc="${c}" style="background:${css(c)}" aria-label="Rahmenfarbe"></button>`
  : `<button class="std ${!S.frameColor ? 'on' : ''}" data-fc="0">Original</button>`).join('');
function renderFrameCols() { $('#frameCols').innerHTML = frameDots(); if (!$('#ed').hidden) $('#edFrame').innerHTML = frameDots(); }
function setFrameColor(c) { S.frameColor = c; LS.set('frameColor', c); renderFrameCols(); refreshFrame(true); }
$('#frameCols').addEventListener('click', e => { const b = e.target.closest('[data-fc]'); if (b) setFrameColor(+b.dataset.fc); });

/* Texte im Bild (Vorschau in CSS, Druck in Java mit denselben Schriften) */
let selLayer = null;
function styleLayer(el, l) {
  const u = Math.min(geo.dw, geo.dh) / 100;
  el.textContent = l.text || ' ';
  el.style.fontFamily = "'f" + l.font + "'";
  el.style.fontSize = (l.size * u) + 'px';
  el.style.color = css(l.color);
  el.style.left = (l.x * geo.dw) + 'px'; el.style.top = (l.y * geo.dh) + 'px';
  el.style.transform = 'translate(-50%,-50%) rotate(' + l.rot + 'deg)';
  const light = hell(l.color);
  el.className = 'tl fx' + l.effect + (l === selLayer ? ' sel' : '');
  el.style.textShadow = ''; el.style.background = '';
  if (l.effect === 1) el.style.textShadow = (light ? 'rgba(0,0,0,.55)' : 'rgba(255,255,255,.6)') + ' .06em .07em 0';
  if (l.effect === 2) { const c = light ? '#1e1e1e' : '#fff', d = '.06em'; el.style.textShadow = [`${d} 0`, `-${d} 0`, `0 ${d}`, `0 -${d}`, `${d} ${d}`, `-${d} ${d}`, `${d} -${d}`, `-${d} -${d}`].map(o => o + ' 0 ' + c).join(','); }
  if (l.effect === 3) el.style.background = light ? 'rgba(0,0,0,.7)' : 'rgba(255,255,255,.9)';
}
function renderLayers() {
  const box = $('#layers');
  box.innerHTML = '';
  S.layers.forEach((l, i) => { const d = document.createElement('div'); d.dataset.i = i; styleLayer(d, l); box.appendChild(d); });
  renderLayerList();
}
function updateLayer(l) { const i = S.layers.indexOf(l); const el = $('#layers').children[i]; if (el) styleLayer(el, l); }
function renderLayerList() {
  renderTextChips();
  $('#layerList').innerHTML = S.layers.length ? S.layers.map((l, i) =>
    `<div class="lrow" data-i="${i}"><div class="n" style="font-family:'f${l.font}'">${esc((l.text || '(leer)').replace(/\n/g, ' '))}</div><div class="m">${esc((FONTS[l.font] || [''])[0])} · ${FX[l.effect]}</div><button class="btn" data-ed="${i}">Bearbeiten</button></div>`).join('')
    : '<div class="note" style="margin:0 0 4px">Freie Texte in 49 Schriften – zum Beispiel ein Name, ein Datum oder ein Spruch.</div>';
}
$('#layerList').addEventListener('click', e => { const b = e.target.closest('[data-ed]'); if (b) openEditor(S.layers[+b.dataset.ed], false); });
function addText() {
  const l = {text: 'Dein Text', font: 1, color: 0xFFFFFFFF, effect: 1, size: 11, x: .5, y: .2, rot: 0};
  S.layers.push(l); renderLayers(); openEditor(l, true);
}
$('#addText').addEventListener('click', addText);

/* Gesten: Foto verschieben/zoomen, Texte ziehen/skalieren */
const ptrs = new Map();
let gest = null, longT = 0;
$('#paper').addEventListener('pointerdown', e => {
  $('#paper').setPointerCapture(e.pointerId);
  ptrs.set(e.pointerId, {x: e.clientX, y: e.clientY});
  if (ptrs.size === 1) {
    const t = e.target.closest('.tl');
    const ci = t ? -1 : cellAt(e.clientX, e.clientY);
    gest = {layer: t ? S.layers[+t.dataset.i] : null, cell: ci, moved: false, sx: e.clientX, sy: e.clientY};
    // Langes Drücken auf ein belegtes Feld: auswählen (Text ins Feld, Feld leeren)
    clearTimeout(longT);
    if (ci >= 0 && cellPhoto(ci)) {
      const g0 = gest;
      longT = setTimeout(() => {
        if (gest !== g0 || g0.moved || ptrs.size !== 1) return;
        g0.long = true; selCell = ci; renderCells(); renderColOpts();
        try { navigator.vibrate && navigator.vibrate(18); } catch (x) {}
        $('#bubble').textContent = 'Feld ' + (ci + 1) + ' ausgewählt – unten: Text ins Feld oder Feld leeren.';
      }, 480);
    }
    if (gest.layer) { selLayer = gest.layer; renderLayers(); }
  } else if (ptrs.size === 2 && gest) {
    const [a, b] = [...ptrs.values()];
    gest.d0 = Math.hypot(a.x - b.x, a.y - b.y); gest.z0 = S.zoom; gest.cz0 = gest.cell >= 0 && COL.cells[gest.cell] ? COL.cells[gest.cell].zoom : 1; gest.s0 = gest.layer ? gest.layer.size : 0; gest.moved = true;
  }
});
$('#paper').addEventListener('pointermove', e => {
  if (!ptrs.has(e.pointerId) || !gest) return;
  const prev = ptrs.get(e.pointerId);
  const dx = e.clientX - prev.x, dy = e.clientY - prev.y;
  ptrs.set(e.pointerId, {x: e.clientX, y: e.clientY});
  if (Math.hypot(e.clientX - gest.sx, e.clientY - gest.sy) > 6) gest.moved = true;
  if (ptrs.size >= 2 && gest.d0) {
    const [a, b] = [...ptrs.values()];
    const f = Math.hypot(a.x - b.x, a.y - b.y) / gest.d0;
    if (gest.layer) { gest.layer.size = Math.max(3, Math.min(45, gest.s0 * f)); updateLayer(gest.layer); }
    else if (cellPhoto(gest.cell)) { const c = COL.cells[gest.cell]; c.zoom = gest.cz0 * f; clampCell(gest.cell); renderCells(); }
    else if (photo) { S.zoom = gest.z0 * f; clamp(); placePhoto(); }
    return;
  }
  if (gest.layer) {
    gest.layer.x = Math.max(0, Math.min(1, gest.layer.x + dx / geo.dw));
    gest.layer.y = Math.max(0, Math.min(1, gest.layer.y + dy / geo.dh));
    updateLayer(gest.layer);
  } else if (cellPhoto(gest.cell)) {
    const c = COL.cells[gest.cell], r = cellPx(gest.cell), s = cellScale(c, r);
    c.cx -= dx / (c.w * s); c.cy -= dy / (c.h * s);
    clampCell(gest.cell); renderCells();
  } else if (photo) {
    const s = scale(S.fit, S.zoom);
    S.cx -= dx / (photo.w * s); S.cy -= dy / (photo.h * s);
    clamp(); placePhoto();
  }
});
function endPtr(e) {
  if (!ptrs.has(e.pointerId)) return;
  clearTimeout(longT);
  ptrs.delete(e.pointerId);
  if (ptrs.size === 0 && gest) {
    const g = gest; gest = null;
    if (!g.moved) {
      if (g.layer) openEditor(g.layer, false);
      else if (g.long) { /* ausgewählt per langem Drücken */ }
      else if (g.cell >= 0) { if (selCell >= 0) { selCell = -1; renderCells(); renderColOpts(); } pickCell(g.cell); }
      else if (!photo && !colOn()) pickPhoto();
      else if (selLayer) { selLayer = null; renderLayers(); }
    } else if (g.layer) renderLayerList();
  }
}
$('#paper').addEventListener('pointerup', endPtr);
$('#paper').addEventListener('pointercancel', endPtr);

let editing = false;

/* ---------- Collage ---------- */
function colRects() {
  const L = LAYOUTS.find(l => l.id === COL.id) || LAYOUTS[0];
  // Querformat-Fenster: Aufteilung drehen (Spalten ↔ Zeilen)
  return winW() > winH() * 1.02 ? L.c.map(r => [r[1], r[0], r[3], r[2]]) : L.c;
}
function cellPxOf(r) {
  const W = winW(), H = winH(), gp = COL.gap * Math.min(W, H);
  let l = r[0] * W, t = r[1] * H, rr = (r[0] + r[2]) * W, b = (r[1] + r[3]) * H;
  l += r[0] <= .001 ? gp : gp / 2; t += r[1] <= .001 ? gp : gp / 2;
  rr -= r[0] + r[2] >= .999 ? gp : gp / 2; b -= r[1] + r[3] >= .999 ? gp : gp / 2;
  return {l, t, w: rr - l, h: b - t};
}
const cellPx = i => cellPxOf(colRects()[i]);
const cellPhoto = i => i >= 0 && COL.cells[i] && COL.cells[i].id >= 0;
const cellScale = (c, r) => Math.max(r.w / c.w, r.h / c.h) * c.zoom;
function clampCell(i) {
  const c = COL.cells[i], rs = colRects(); if (!c || !rs[i]) return;
  const r = cellPxOf(rs[i]);
  c.zoom = Math.max(1, Math.min(6, c.zoom));
  const s = cellScale(c, r), hw = r.w / 2 / s / c.w, hh = r.h / 2 / s / c.h;
  c.cx = hw >= .5 ? .5 : Math.max(hw, Math.min(1 - hw, c.cx));
  c.cy = hh >= .5 ? .5 : Math.max(hh, Math.min(1 - hh, c.cy));
}
function cellAt(x, y) {
  if (!colOn()) return -1;
  const wr = $('#win').getBoundingClientRect(), px = x - wr.left, py = y - wr.top;
  const rs = colRects();
  for (let i = 0; i < rs.length; i++) { const r = cellPxOf(rs[i]); if (px >= r.l && px <= r.l + r.w && py >= r.t && py <= r.t + r.h) return i; }
  return -1;
}
function renderCells() {
  const box = $('#cells'), gv = $('#gapv');
  if (!colOn()) { box.innerHTML = ''; gv.hidden = true; return; }
  const rs = colRects(), W = winW(), H = winH();
  if (selCell >= rs.length) selCell = -1;
  let html = '', path = `M0 0H${W}V${H}H0Z`;
  rs.forEach((r, i) => {
    const p = cellPxOf(r), c = COL.cells[i];
    path += `M${p.l} ${p.t}H${p.l + p.w}V${p.t + p.h}H${p.l}Z`;
    const st = `left:${p.l}px;top:${p.t}px;width:${p.w}px;height:${p.h}px`;
    if (c && c.id >= 0) {
      const s = cellScale(c, p), iw = c.w * s, ih = c.h * s;
      html += `<div class="cell ${i === selCell ? 'sel' : ''}" style="${st}"><img src="pic?id=${c.id}" style="width:${iw}px;height:${ih}px;left:${p.w / 2 - c.cx * iw}px;top:${p.h / 2 - c.cy * ih}px" alt=""></div>`;
    } else html += `<div class="cell empty" style="${st}"><i>+</i></div>`;
  });
  box.innerHTML = html;
  gv.hidden = !COL.gapColor || !COL.gap;
  gv.style.background = css(COL.gapColor);
  gv.style.clipPath = `path(evenodd, "${path}")`;
}
function pickCell(i) { if (N) N.pickCellPhoto(i); else toast('Fotoauswahl geht nur auf dem Handy'); }
window.onCellPhoto = o => {
  $('#loadingPh').hidden = true;
  const old = COL.cells[o.slot];
  COL.cells[o.slot] = {id: o.id, w: o.w, h: o.h, zoom: 1, cx: o.cx, cy: o.cy};
  clampCell(o.slot); renderCells(); renderHero(); renderColOpts();
  const next = colRects().findIndex((r, i) => !cellPhoto(i));
  $('#bubble').textContent = next >= 0 ? 'Feld ' + (o.slot + 1) + ' belegt. Tipp auf das nächste freie Feld.' : 'Alle Felder belegt. Ziehen verschiebt, zwei Finger zoomen.';
};
const layIcon = l => `<svg viewBox="0 0 16 22">${l.c.map(r => `<rect x="${1 + r[0] * 14}" y="${1 + r[1] * 20}" width="${r[2] * 14}" height="${r[3] * 20}"/>`).join('')}</svg>`;
function renderColOpts() {
  $('#layouts').innerHTML = LAYOUTS.map(l => `<button class="chip ${l.id === COL.id ? 'on' : ''}" data-lay="${l.id}"><span class="lay">${layIcon(l)}${esc(l.n)}</span></button>`).join('');
  $('#colOpts').hidden = !colOn();
  if (!colOn()) return;
  $('#gaps').innerHTML = GAPS.map(g => `<button class="chip ${g[1] === COL.gap ? 'on' : ''}" data-gap="${g[1]}">${g[0]}</button>`).join('');
  $('#gapCols').innerHTML = GAP_COLORS.map(c => c ? `<button class="${(+c >>> 0) === (+COL.gapColor >>> 0) ? 'on' : ''}" data-gc="${c}" style="background:${css(c)}" aria-label="Farbe"></button>`
    : `<button class="std ${!COL.gapColor ? 'on' : ''}" data-gc="0">Durchsichtig</button>`).join('');
  $('#cellTools').hidden = !cellPhoto(selCell);
  const free = colRects().filter((r, i) => !cellPhoto(i)).length;
  $('#colHint').textContent = 'Feld antippen: Foto einsetzen oder austauschen. Ziehen verschiebt, zwei Finger zoomen. Lange drücken: Text ins Feld oder Feld leeren. Dein Hauptfoto ist das Hintergrundbild – es scheint in leeren Feldern durch, mit „Durchsichtig“ auch in den Fugen.';
}
$('#layouts').addEventListener('click', e => {
  const b = e.target.closest('[data-lay]'); if (!b) return;
  COL.id = b.dataset.lay; selCell = -1; LS.set('col', {id: COL.id, gap: COL.gap, gapColor: COL.gapColor});
  COL.cells.forEach((c, i) => c && clampCell(i));
  renderColOpts(); renderTools(); layout(); renderHero();
  if (colOn() && !COL.cells.some(c => c && c.id >= 0)) $('#bubble').textContent = 'Tipp auf ein Feld, um ein Foto einzusetzen.';
});
$('#colOpts').addEventListener('click', e => {
  const g = e.target.closest('[data-gap]'), gc = e.target.closest('[data-gc]'), ct = e.target.closest('[data-c]');
  if (g) COL.gap = +g.dataset.gap;
  else if (gc) COL.gapColor = +gc.dataset.gc;
  else if (ct && selCell >= 0) {
    const i = selCell;
    if (ct.dataset.c === 'swap') return pickCell(i);
    if (ct.dataset.c === 'clear') { const c = COL.cells[i]; COL.cells[i] = null; selCell = -1; }
    if (ct.dataset.c === 'text') {
      const r = colRects()[i], wx = geo.win[0] + (r[0] + r[2] / 2) * (geo.win[2] - geo.win[0]), wy = geo.win[1] + (r[1] + r[3] / 2) * (geo.win[3] - geo.win[1]);
      const l = {text: 'Text', font: 1, color: 0xFFFFFFFF, effect: 1, size: Math.max(5, 11 * Math.sqrt(r[2] * r[3])), x: wx, y: wy, rot: 0};
      S.layers.push(l); renderLayers(); openEditor(l, true); return;
    }
  } else return;
  LS.set('col', {id: COL.id, gap: COL.gap, gapColor: COL.gapColor});
  COL.cells.forEach((c, i) => c && clampCell(i));
  renderColOpts(); renderCells();
});

/* ---------- Werkzeuge ---------- */
function pickPhoto() { if (N) N.pickPhoto(); else toast('Fotoauswahl geht nur auf dem Handy'); }
function renderTools() {
  $('#tools [data-t=pick]').textContent = colOn() ? (photo ? 'Hintergrund ändern' : 'Hintergrundbild') : (photo ? 'Anderes Foto' : 'Foto wählen');
  let cb = $('#tools [data-t=clearbg]');
  if (colOn() && photo) { if (!cb) { cb = document.createElement('button'); cb.className = 'chip'; cb.dataset.t = 'clearbg'; cb.textContent = 'Hintergrund entfernen'; $('#tools').appendChild(cb); } }
  else if (cb) cb.remove();
  $('#tools [data-t=orient]').textContent = S.landscape ? 'Querformat' : 'Hochformat';
  $('#tools [data-t=fit]').textContent = S.fit ? 'Ganzes Bild' : 'Füllen';
  $('#hint').hidden = !photo;
}
$('#tools').addEventListener('click', e => {
  const b = e.target.closest('[data-t]'); if (!b) return;
  switch (b.dataset.t) {
    case 'pick': return pickPhoto();
    case 'clearbg': photo = null; N && N.clearPhoto(); $('#photo').removeAttribute('src'); $('#soft').removeAttribute('src'); toast('Hintergrundbild entfernt'); break;
    case 'orient': S.landscape = !S.landscape; break;
    case 'fit': S.fit = !S.fit; S.zoom = 1; break;
    case 'auto': {
      if (!photo) return pickPhoto();
      const a = N ? J(N.autoCrop(), {}) : {faces: 0, cx: .5, cy: .5};
      S.fit = false; S.zoom = 1; S.cx = a.cx; S.cy = a.cy;
      toast(a.faces ? (a.faces === 1 ? 'Gesicht gefunden und mittig gesetzt' : a.faces + ' Gesichter gefunden und mittig gesetzt') : 'Kein Gesicht gefunden – Bild mittig gesetzt');
      break;
    }
  }
  renderTools(); layout(); refreshFrame(true); renderThumbs();
});
window.onPhotoLoading = () => { $('#loadingPh').hidden = false; };
window.onPhotoFailed = () => { $('#loadingPh').hidden = true; };
window.onPhoto = o => {
  photo = {w: o.w, h: o.h, v: o.v};
  S.landscape = o.w > o.h; S.fit = false; S.zoom = 1; S.cx = o.cx; S.cy = o.cy;
  const ph = $('#photo'), sf = $('#soft');
  const url = 'photo?v=' + o.v;
  const im = new Image();
  im.onload = () => { ph.src = url; sf.src = url; $('#loadingPh').hidden = true; layout(); };
  im.onerror = () => { $('#loadingPh').hidden = true; };
  im.src = url;
  show('bild');
  renderTools(); layout(); refreshFrame(true); renderThumbs(); renderHero(o.faces ? 'Ausschnitt automatisch auf ' + (o.faces === 1 ? 'das Gesicht' : o.faces + ' Gesichter') + ' gesetzt.' : 'Foto geladen. Wähl einen Rahmen.');
  renderPrint();
  if (frameBy(S.kind).w && N) N.loadWeather();
};

/* ---------- Papier ---------- */
function renderFormats() {
  formats = N ? J(N.formats(), formats) : formats;
  if (S.fmt >= formats.length) S.fmt = 0;
  $('#formats').innerHTML = formats.map((f, i) => `<button class="chip ${i === S.fmt ? 'on' : ''}" data-f="${i}">${esc(f.n)}</button>`).join('');
  $('#paperNote').textContent = ptype === 1 ? 'Pearl N200 Pro' : 'Photo Printer';
}
$('#formats').addEventListener('click', e => {
  const b = e.target.closest('[data-f]'); if (!b) return;
  S.fmt = +b.dataset.f; LS.set('fmt' + ptype, S.fmt);
  renderFormats(); layout(); refreshFrame(true); renderThumbs(); renderHero();
});

/* ---------- Rahmen ---------- */
function renderCats() {
  $('#cats').innerHTML = CATS.map((c, i) => `<button class="chip ${i === S.cat ? 'on' : ''}" data-c="${i}">${esc(c)}</button>`).join('');
}
$('#cats').addEventListener('click', e => {
  const b = e.target.closest('[data-c]'); if (!b) return;
  S.cat = +b.dataset.c; LS.set('cat', S.cat); renderCats(); renderThumbs(true);
});
function thumbUrl(f) {
  const [PW, PH] = paperPx();
  const k = 168 / Math.max(PW, PH);
  return 'thumb?k=' + f.k + '&w=' + Math.round(PW * k) + '&h=' + Math.round(PH * k) + '&pv=' + (photo ? photo.v : 0) + '&wv=' + (f.w ? weather.v : 0);
}
function renderThumbs(scrollStart) {
  const cat = CATS[S.cat];
  // „Ohne Rahmen“ steht in jeder Kategorie ganz vorn
  const none = FRAMES.find(f => f.k === 0);
  const list = (none ? [none] : []).concat(FRAMES.filter(f => f.k !== 0 && (S.cat === 0 || f.c === cat)));
  $('#thumbs').innerHTML = list.map(f => `<button class="th ${f.k === S.kind ? 'on' : ''}" data-k="${f.k}"><div class="im"><img loading="lazy" src="${thumbUrl(f)}" alt=""></div><span>${esc(f.n)}</span></button>`).join('');
  if (scrollStart) $('#thumbs').scrollLeft = 0;
  else { const on = $('#thumbs .th.on'); if (on) $('#thumbs').scrollLeft = Math.max(0, on.offsetLeft - 40); }
  $('#frameName').textContent = frameBy(S.kind).n;
}
$('#thumbs').addEventListener('click', e => {
  const b = e.target.closest('[data-k]'); if (!b) return;
  selectFrame(+b.dataset.k);
});
function selectFrame(k) {
  const old = frameBy(S.kind), f = frameBy(k);
  const keep = S.edited && f.t && old.t && S.text !== old.d;
  S.kind = k;
  if (!keep) { S.text = N ? N.defaultText(k) : f.d; S.edited = false; }
  LS.set('kind', k); LS.set('capText', S.text);
  $$('#thumbs .th').forEach(t => t.classList.toggle('on', +t.dataset.k === k));
  $('#frameName').textContent = f.n;
  renderCap(); layout(); refreshFrame(true);
  if (f.w && photo && !weather.have && !weather.loading && N) N.loadWeather();
}

/* ---------- Rahmentext & Wetter ---------- */
function renderCap() {
  const f = frameBy(S.kind);
  $('#capSec').hidden = !f.t;
  $('#cap').value = S.text; $('#capShow').textContent = S.text || 'antippen zum Schreiben'; renderTextChips();
  const wl = $('#wline');
  wl.hidden = !f.w;
  if (f.w) {
    if (!photo) wl.innerHTML = 'Das Wetter erscheint, sobald ein Foto gewählt ist.';
    else if (weather.loading) wl.innerHTML = 'Wetter zum Aufnahmezeitpunkt wird geladen …';
    else if (!weather.have) wl.innerHTML = '<b>Ort &amp; Zeit wählen</b> · im Foto ist kein Aufnahmeort gespeichert';
    else wl.innerHTML = esc(weather.line) + ' · <b>ändern</b>';
  }
}
$('#cap').addEventListener('input', e => { S.text = e.target.value; S.edited = true; LS.set('capText', S.text); refreshFrame(false); });
$('#capStyle').addEventListener('click', () => openEditor(null, false));
$('#wline').addEventListener('click', () => { if (!photo) return pickPhoto(); openWeather(weather.time); });
window.onWeather = o => {
  const changed = o.v !== weather.v;
  weather = o;
  const f = frameBy(S.kind);
  if (changed && o.have && f.w && (!S.edited || !S.text || S.text === 'Ort')) { S.text = N ? N.defaultText(S.kind) : S.text; S.edited = false; LS.set('capText', S.text); }
  renderCap();
  if (changed) { refreshFrame(true); if (FRAMES.some(x => x.w && (S.cat === 0 || x.c === CATS[S.cat]))) renderThumbs(); }
};
window.onNeedPlace = o => { if (frameBy(S.kind).w) openWeather(o.time, true); };
let wsel = null;
function openWeather(time, noPlace) {
  const t = (time || new Date().toISOString()).slice(0, 16);
  wsel = weather.have ? {lat: weather.lat, lon: weather.lon, name: weather.ort} : null;
  openSheet('Wetter zur Aufnahme',
    `<p>${noPlace ? 'Im Foto ist kein Aufnahmeort gespeichert – Android entfernt ihn oft beim Teilen. Wähl den Ort, Datum und Uhrzeit sind aus dem Foto übernommen.' : 'Ort, Datum oder Uhrzeit ändern – das Wetter wird neu geladen.'}</p>
    <div class="fb-l">Datum &amp; Uhrzeit</div><input type="datetime-local" id="wTime" value="${esc(t)}">
    <div class="fb-l">Ort <span class="muted" id="wPlace">${wsel ? esc(wsel.name || '') : 'noch nicht gewählt'}</span></div>
    <div class="capline"><input type="text" id="wQ" placeholder="Ort suchen, z. B. Rom"><button class="btn" id="wGo">Suchen</button></div>
    <div id="wRes" class="res"></div>
    ${window.DESKTOP ? '' : '<div class="btns" style="margin-top:12px"><button class="btn" id="wHere">Aktueller Standort</button></div>'}
    <button class="btn solid wide" id="wLoad">Wetter laden</button>`);
  const search = () => { const q = $('#wQ').value.trim(); if (!q) return; $('#wRes').innerHTML = '<div class="note">Suche …</div>'; N && N.searchPlace(q); };
  $('#wGo').onclick = search;
  $('#wQ').onkeydown = e => { if (e.key === 'Enter') search(); };
  if ($('#wHere')) $('#wHere').onclick = () => { $('#wPlace').textContent = 'Standort wird ermittelt …'; N && N.here(); };
  $('#wLoad').onclick = () => {
    if (!wsel) return toast('Bitte zuerst einen Ort wählen');
    closeSheet();
    N && N.setWeather(wsel.lat, wsel.lon, $('#wTime').value || t, wsel.name || '');
  };
}
window.onPlaces = r => {
  const box = $('#wRes'); if (!box) return;
  if (!r.list.length) { box.innerHTML = '<div class="note">' + (r.err ? 'Keine Verbindung: ' + esc(r.err) : 'Nichts gefunden.') + '</div>'; return; }
  box.innerHTML = r.list.map((o, i) => `<div class="set" data-pl="${i}"><div class="l">${esc(o.name)}<small>${esc(o.detail)}</small></div><span class="muted">wählen</span></div>`).join('');
  box.onclick = e => { const x = e.target.closest('[data-pl]'); if (!x) return; const o = r.list[+x.dataset.pl]; wsel = {lat: o.lat, lon: o.lon, name: o.name}; $('#wPlace').textContent = o.name + (o.detail ? ' (' + o.detail + ')' : ''); box.innerHTML = ''; };
};
window.onHere = o => {
  if (!$('#wPlace')) return;
  if (!o) { $('#wPlace').textContent = 'nicht verfügbar'; return; }
  wsel = {lat: o.lat, lon: o.lon, name: o.name}; $('#wPlace').textContent = o.name || 'aktueller Standort';
};

/* ---------- Text-Editor ---------- */
let edLayer = null, edNew = false;
function openEditor(l, isNew) {
  edLayer = l; edNew = isNew;
  const cap = !l;
  $('#edTitle').textContent = cap ? 'Rahmentext' : (isNew ? 'Neuer Text' : 'Text bearbeiten');
  $('#edText').value = cap ? S.text : l.text;
  $('#edFxTab').hidden = cap;
  $('#edFrameTab').hidden = !cap;
  if (cap) $('#edFrame').innerHTML = frameDots();
  $('#edDel').hidden = cap;
  if (!cap) { selLayer = l; renderLayers(); }
  edRender();
  $('#ed').hidden = false;
  edTab('font');
  pinPhoto();
  autoGrow();
  if (isNew || cap && !S.text) { const t = $('#edText'); t.focus(); t.select(); }
}
/* Bild bleibt stehen, das Dock sitzt über der Tastatur */
function pinPhoto() {
  editing = true;
  if (view !== 'bild') show('bild');
  document.body.classList.add('editing');
  requestAnimationFrame(dockSize);
}
function dockSize() {
  const d = $('#ed'); if (d.hidden) return;
  document.documentElement.style.setProperty('--dockH', d.offsetHeight + 'px');
  layout();
}
function edTab(t) {
  $$('#edTabs [data-tab]').forEach(b => b.classList.toggle('on', b.dataset.tab === t));
  $$('#ed .dock-pane').forEach(p => p.hidden = p.dataset.tab !== t);
  requestAnimationFrame(dockSize);
}
$('#edTabs').addEventListener('click', e => { const b = e.target.closest('[data-tab]'); if (b) edTab(b.dataset.tab); });
function edRender() {
  const cap = !edLayer;
  const font = cap ? S.capFont : edLayer.font, color = cap ? S.capColor : edLayer.color;
  $('#edFonts').innerHTML = (cap ? `<button class="chip ${font < 0 ? 'on' : ''}" data-fo="-1">Rahmen-Standard</button>` : '') +
    FONT_GROUPS.map(([g, label]) => {
      const list = FONTS.map((f, i) => [f, i]).filter(([f]) => (f[2] || 'K') === g);
      return list.length ? `<div class="fgrp">${label}</div>` + list.map(([f, i]) => `<button class="chip ${i === font ? 'on' : ''}" data-fo="${i}" style="font-family:'f${i}'">${esc(f[0])}</button>`).join('') : '';
    }).join('');
  $('#edColors').innerHTML = (cap ? `<button class="std ${!color ? 'on' : ''}" data-co="0">Standard</button>` : '') +
    COLORS.map(c => `<button class="${(+c >>> 0) === (+color >>> 0) ? 'on' : ''}" data-co="${c}" style="background:${css(c)}" aria-label="Farbe"></button>`).join('');
  sizeUi();
  if (!cap) {
    $('#edFx').innerHTML = FX.map((x, i) => `<button class="chip ${i === edLayer.effect ? 'on' : ''}" data-fx="${i}">${x}</button>`).join('');
    $('#edRot').value = edLayer.rot; $('#edRotV').textContent = Math.round(edLayer.rot) + '°';
  }
}
function edApply() {
  if (edLayer) { updateLayer(edLayer); renderLayerList(); }
  else { LS.set('capText', S.text); refreshFrame(false); renderCap(); }
}
function autoGrow() { const t = $('#edText'); t.style.height = 'auto'; t.style.height = Math.min(96, t.scrollHeight + 2) + 'px'; requestAnimationFrame(dockSize); }
$('#edText').addEventListener('input', e => {
  autoGrow();
  if (edLayer) edLayer.text = e.target.value; else { S.text = e.target.value; S.edited = true; }
  edApply();
});
$('#ed').addEventListener('click', e => {
  const fc = e.target.closest('[data-fc]'); if (fc) return setFrameColor(+fc.dataset.fc);
  const fo = e.target.closest('[data-fo]'), co = e.target.closest('[data-co]'), fx = e.target.closest('[data-fx]');
  if (fo) { if (edLayer) edLayer.font = +fo.dataset.fo; else S.capFont = +fo.dataset.fo; }
  else if (co) { if (edLayer) edLayer.color = +co.dataset.co; else S.capColor = +co.dataset.co; }
  else if (fx) edLayer.effect = +fx.dataset.fx;
  else return;
  edRender(); edApply();
  if (!edLayer) refreshFrame(true);
});
/* Schriftgröße: eigene Texte 3–45, Rahmentext 50–250 % */
function sizeUi() {
  const r = $('#edSize');
  if (edLayer) { r.min = 3; r.max = 45; r.step = 0.5; r.value = edLayer.size; $('#edSizeV').textContent = Math.round(edLayer.size); }
  else { r.min = 30; r.max = 250; r.step = 5; r.value = Math.round(S.capScale * 100); $('#edSizeV').textContent = Math.round(S.capScale * 100) + ' %'; }
}
function setSize(v) {
  if (edLayer) edLayer.size = Math.max(3, Math.min(45, v));
  else { S.capScale = Math.max(0.3, Math.min(2.5, v / 100)); LS.set('capScale', S.capScale); }
  sizeUi(); edApply();
}
$('#edSize').addEventListener('input', e => setSize(+e.target.value));
$('#edSmaller').addEventListener('click', () => setSize(edLayer ? edLayer.size - 1 : S.capScale * 100 - 10));
$('#edBigger').addEventListener('click', () => setSize(edLayer ? edLayer.size + 1 : S.capScale * 100 + 10));
$('#edRot').addEventListener('input', e => { edLayer.rot = +e.target.value; $('#edRotV').textContent = Math.round(edLayer.rot) + '°'; edApply(); });
function closeEditor() { editing = false; $('#edText').blur(); $('#ed').hidden = true; document.body.classList.remove('editing'); selLayer = null; renderLayers(); if (!edLayer) { refreshFrame(true); renderCap(); } requestAnimationFrame(layout); }
$('#edDone').addEventListener('click', closeEditor);
$('#edDel').addEventListener('click', () => {
  const i = S.layers.indexOf(edLayer); if (i >= 0) S.layers.splice(i, 1);
  closeEditor(); toast('Text gelöscht');
});

/* ---------- Papier-Zähler ----------
   Die Drucker melden keinen Füllstand, nur „Papier leer“. BildWerk zählt deshalb selbst:
   „Neu eingelegt“ setzt auf die Packungsgröße, jeder Druck zählt herunter. */
const PACKS = [[10, 20, 36, 50, 54, 108], [10, 20, 30, 50]];
const PAPER_EMPTY = [-7101, -7201, -7203];
const paperDefault = t => ({pack: t === 1 ? 10 : 20, left: null});
let paper = Object.assign(paperDefault(ptype), LS.get('paper' + ptype, {}));
let printCopies = 0;
function savePaper() { LS.set('paper' + ptype, paper); renderPaper(); if (view === 'prn') renderPrinter(); renderHero(); }
function loadPaper() { paper = Object.assign(paperDefault(ptype), LS.get('paper' + ptype, {})); renderPaper(); }
function renderPaper() {
  const l = paper.left, bar = $('#paperBar');
  if (l == null) {
    $('#paperLeft').textContent = 'Noch nicht gezählt – nach dem Einlegen antippen';
    bar.hidden = true;
  } else {
    $('#paperLeft').innerHTML = l === 0 ? '<b>Leer</b> – bitte neues Papier einlegen' : 'Noch <b>' + l + '</b> von ' + paper.pack + ' Blatt';
    bar.hidden = false;
    $('#paperFill').style.width = Math.max(3, Math.round(100 * l / paper.pack)) + '%';
    bar.classList.toggle('low', l > 0 && l <= 2); bar.classList.toggle('out', l === 0);
  }
}
function paperRefill(pack) {
  if (pack) paper.pack = pack;
  paper.left = paper.pack; savePaper();
  toast('Papier-Zähler steht auf ' + paper.pack + ' Blatt');
}
$('#paperNew').addEventListener('click', () => paperRefill());
function paperAfterPrint(o) {
  if (paper.left == null) return;
  const used = o.ok ? printCopies : Math.max(0, o.printed > 0 ? o.printed : 0);
  paper.left = Math.max(0, paper.left - used);
  if (PAPER_EMPTY.includes(o.code)) paper.left = 0;
  savePaper();
  if (paper.left === 0) confirmSheet('Papier ist leer', 'Leg ein neues Papierpaket (' + paper.pack + ' Blatt) ein. Danach setzt BildWerk den Zähler wieder auf voll.', 'Neu eingelegt', () => paperRefill());
  else if (paper.left <= 2) toast('Nur noch ' + paper.left + ' Blatt Papier im Drucker');
}

/* ---------- Ausgabe ---------- */
function renderPrint() {
  const max = ptype === 1 ? 10 : 20;
  if (S.copies > max) S.copies = max;
  $('#copies').textContent = S.copies;
  const b = $('#printBtn');
  b.textContent = printing ? 'Druckt …' : (S.copies > 1 ? S.copies + '× drucken' : 'Drucken');
  b.disabled = printing;
  $('#copiesNote').textContent = 'Kopien pro Druck · höchstens ' + max;
}
$('#cMinus').addEventListener('click', () => { S.copies = Math.max(1, S.copies - 1); renderPrint(); });
$('#cPlus').addEventListener('click', () => { S.copies = Math.min(ptype === 1 ? 10 : 20, S.copies + 1); renderPrint(); });
$('#printBtn').addEventListener('click', () => {
  if (!hasContent()) return colOn() ? toast('Tippe auf ein Feld, um ein Foto einzusetzen') : pickPhoto();
  if (!N) return toast('Drucken geht nur auf dem Handy');
  if (paper.left != null && S.copies > paper.left) {
    return confirmSheet(paper.left ? 'Nur noch ' + paper.left + ' Blatt' : 'Papier ist leer',
      paper.left ? 'Du möchtest ' + S.copies + ' Kopien drucken, laut Zähler sind aber nur noch ' + paper.left + ' Blatt im Drucker.' : 'Laut Zähler ist kein Papier mehr im Drucker. Hast du schon neues eingelegt?',
      paper.left ? 'Trotzdem drucken' : 'Neu eingelegt – drucken', () => { if (!paper.left) paperRefill(); startPrintNow(); });
  }
  startPrintNow();
});
function startPrintNow() {
  printCopies = S.copies;
  printing = true; renderPrint(); renderHero('Ich schicke das Bild an den Drucker.');
  $('#prState').className = 'prstate';
  N.print(stateJson(), S.fmt, S.copies);
}
$('#shareBtn').addEventListener('click', () => { if (!hasContent()) return pickPhoto(); toast('Bild wird vorbereitet …'); N && N.share(stateJson(), S.fmt); });
$('#saveBtn').addEventListener('click', () => { if (!hasContent()) return pickPhoto(); toast('Wird gespeichert …'); N && N.save(stateJson(), S.fmt); });
window.onPrint = o => {
  printing = !!o.busy && !o.done;
  $('#prState').textContent = o.t;
  $('#prState').className = 'prstate' + (o.done ? (o.ok ? ' ok' : ' err') : '');
  const bar = $('#prBar');
  bar.hidden = !!o.done && !o.ok;
  $('#prFill').style.width = (o.f < 0 ? 12 : Math.round(o.f * 100)) + '%';
  renderPrint();
  if (o.done) paperAfterPrint(o);
  if (o.done) renderHero(o.ok ? 'Geschafft! Viel Freude mit dem Foto.' : 'Das hat nicht geklappt. Unter „Drucker“ findest du Hilfe.');
  else renderHero();
};

/* ---------- Drucker ---------- */
let btFoundList = [], wifiFound = [], printerRows = null;
function renderPrinter() {
  $$('#ptypes .chip').forEach(c => c.classList.toggle('on', +c.dataset.p === ptype));
  const c = $('.conn');
  c.classList.toggle('on', conn.open); c.classList.toggle('wait', !!conn.wait);
  $('#connT').textContent = conn.wait ? 'Verbinde …' : conn.open ? 'Verbunden' : 'Nicht verbunden';
  $('#connS').textContent = conn.wait || (conn.open ? conn.label : (conn.saved ? 'Zuletzt: ' + conn.saved : (ptype === 1 ? 'Pearl koppeln und unten antippen' : 'Mit dem Drucker-WLAN verbinden')));
  let h = '';
  if (ptype === 0) {
    h += '<div class="btns" style="margin-top:14px"><button class="btn solid" data-a="direct">Verbinden (WLAN-Direkt)</button><button class="btn" data-a="wifi">WLAN-Einstellungen</button>' + (conn.open ? '<button class="btn" data-a="disc">Trennen</button>' : '') + '</div>';
    h += '<div class="sec"><h2>So klappt es</h2><ol class="steps"><li>Drucker einschalten.</li><li>Liene-App schließen, sonst blockiert sie den Drucker.</li><li>In den WLAN-Einstellungen ' + (window.DESKTOP ? 'des PCs ' : '') + 'mit „Liene Photo Printer [006G]“ verbinden. Das Passwort steht in der Liene-App unter „Direktverbindung (WLAN)“ oder auf dem Drucker.</li><li>' + (window.DESKTOP ? 'Windows zeigt „Kein Internet“ – das ist normal, die Verbindung zum Drucker steht trotzdem.' : 'Meldet Android „Kein Internet“: „Verbunden bleiben“ wählen.') + '</li><li>Zurück in BildWerk: „Verbinden (WLAN-Direkt)“.</li></ol></div>';
    h += '<div class="sec"><h2>Im Heim-WLAN</h2><div class="note" style="margin:0 0 8px">Falls der Drucker mit deinem Heim-WLAN verbunden ist.</div><div class="list" id="wifiList">' +
      wifiFound.map((w, i) => `<div class="set" data-w="${i}"><div class="l">${esc(w.name)}<small>${esc(w.host)}</small></div><span class="muted">verbinden</span></div>`).join('') +
      '</div><div class="btns"><button class="btn" data-a="search">Drucker suchen</button></div>' +
      `<div class="iprow"><input type="text" id="ip" placeholder="IP-Adresse" inputmode="decimal" value="${esc(LS.get('ip', ''))}"><input type="number" id="port" value="${LS.get('port', 5556)}"><button class="btn" data-a="ip">Verbinden</button></div></div>`;
  } else {
    const d = N ? J(N.btDevices(), {state: 'none'}) : {state: 'ok', liene: [], other: []};
    h += '<div class="sec"><h2>' + (window.DESKTOP ? 'Bluetooth-Anschlüsse (COM)' : 'Gekoppelte Drucker') + '</h2><div class="list" id="btList">';
    if (d.state === 'none') h += '<div class="note">Dieses Handy hat kein Bluetooth.</div>';
    else if (d.state === 'noperm') h += '<div class="note">BildWerk braucht den Bluetooth-Zugriff.</div><div class="btns"><button class="btn solid" data-a="btperm">Bluetooth erlauben</button></div>';
    else if (d.state === 'off') h += '<div class="note">Bluetooth ist aus – bitte einschalten.</div>';
    else {
      const all = (d.liene || []).concat(btFoundList.filter(x => !(d.liene || []).some(y => y.mac === x.mac)));
      if (!all.length) h += '<div class="note" style="margin:0">' + (window.DESKTOP ? 'Kein Bluetooth-COM-Anschluss gefunden. Koppel den Pearl zuerst in Windows (Bluetooth-Einstellungen).' : 'Kein gekoppelter Pearl gefunden. „Neue Geräte suchen“ oder in den Bluetooth-Einstellungen koppeln.') + '</div>';
      h += all.map(x => `<div class="set" data-bt="${esc(x.mac)}"><div class="l">${esc(x.name)}<small>${esc(x.mac)}${x.mac === d.saved ? ' · zuletzt genutzt' : ''}</small></div><span class="muted">verbinden</span></div>`).join('');
      if ((d.other || []).length) h += `<details class="note"><summary>${window.DESKTOP ? 'Andere COM-Anschlüsse' : 'Andere gekoppelte Geräte'} (${d.other.length})</summary>` + d.other.map(x => `<div class="set" data-bt="${esc(x.mac)}"><div class="l">${esc(x.name)}<small>${esc(x.mac)}</small></div><span class="muted">verbinden</span></div>`).join('') + '</details>';
    }
    if (window.DESKTOP) {
      h += '</div><div class="btns" style="margin-top:12px"><button class="btn" data-a="btrefresh">Neu einlesen</button><button class="btn" data-a="btset">Windows-Bluetooth öffnen</button>' + (conn.open ? '<button class="btn" data-a="disc">Trennen</button>' : '') + '</div>';
      h += '<div class="sec"><h2>So klappt es am PC</h2><ol class="steps"><li>Pearl einschalten, Liene-App am Handy schließen.</li><li>Windows: Einstellungen → Bluetooth und Geräte → Gerät hinzufügen → Bluetooth → „Pearl N200 Pro“.</li><li>Windows legt dafür einen COM-Anschluss an („Standardmäßige Seriell-über-Bluetooth-Verbindung“). „Neu einlesen“ antippen.</li><li>Erscheinen zwei Anschlüsse, den ersten (ausgehend) probieren.</li></ol></div></div>';
    } else {
    h += '</div><div class="btns" style="margin-top:12px"><button class="btn" data-a="btscan" id="btScan">Neue Geräte suchen</button><button class="btn" data-a="btset">Bluetooth-Einstellungen</button>' + (conn.open ? '<button class="btn" data-a="disc">Trennen</button>' : '') + '</div>';
    h += '<div class="note">Tipp: Liene-App vorher schließen – ein Bluetooth-Drucker spricht nur mit einer App gleichzeitig.</div></div>';
    }
  }
  h += '<div class="sec"><h2>Gerät</h2><div id="devInfo">' + (printerRows && conn.open ? printerRows.map(r => `<div class="dev"><span>${esc(r[0])}</span><b>${esc(r[1])}</b></div>`).join('') : '<div class="note" style="margin:0">Verbinde dich, um Modell, Firmware, Papier und Akku zu sehen.</div>') + '</div>' +
    (conn.open ? '<div class="btns" style="margin-top:10px"><button class="btn" data-a="info">Aktualisieren</button></div>' : '') + '</div>';
  h += '<div class="sec"><h2>Papier-Zähler</h2><div class="note" style="margin:0 0 10px">Der Drucker meldet keinen Füllstand, nur „Papier leer“. BildWerk zählt deshalb selbst mit: nach dem Einlegen „Neu eingelegt“ antippen, jeder Druck zählt herunter.</div>' +
    '<div class="fb-l" style="margin-top:0">Blatt pro Paket</div><div class="chips" id="packs">' + PACKS[ptype].map(n => `<button class="chip ${n === paper.pack ? 'on' : ''}" data-pack="${n}">${n}</button>`).join('') + '</div>' +
    `<div class="set" style="margin-top:10px"><div class="l">Im Drucker<small>${paper.left == null ? 'noch nicht gezählt' : 'von ' + paper.pack + ' Blatt'}</small></div><div class="step"><button data-pl="-1" aria-label="Weniger">−</button><b>${paper.left == null ? '–' : paper.left}</b><button data-pl="1" aria-label="Mehr">+</button></div></div>` +
    '<div class="btns"><button class="btn solid" data-a="refill">Neues Papier eingelegt</button></div></div>';
  h += '<div class="sec"><h2>Wartung</h2><div class="btns">' + (ptype === 0 ? '<button class="btn" data-a="clean">Druckkopf reinigen</button>' : '') +
    '<button class="btn" data-a="resume">Weiterdrucken</button><button class="btn" data-a="cancel">Auftrag abbrechen</button><button class="btn" data-a="log">Protokoll</button></div></div>';
  $('#prnBody').innerHTML = h;
  $('#prnBtn').classList.toggle('live', conn.open);
}
$('#ptypes').addEventListener('click', e => {
  const b = e.target.closest('[data-p]'); if (!b) return;
  if (printing) return toast('Bitte warten, bis der Druck fertig ist');
  ptype = +b.dataset.p; printerRows = null; btFoundList = []; loadPaper();
  N && N.setPtype(ptype);
  S.fmt = LS.get('fmt' + ptype, 0);
  if (ptype === 1 && N) { const bp = J(N.perms(), []).find(p => p.id === 'bt'); if (bp && !bp.ok) N.askPerm('bt'); }
  renderFormats(); renderPrint(); renderPrinter(); layout(); refreshFrame(true); renderThumbs(); renderHero();
});
$('#prnBody').addEventListener('click', e => {
  const pk = e.target.closest('[data-pack]'); if (pk) { paper.pack = +pk.dataset.pack; if (paper.left != null) paper.left = Math.min(paper.left, paper.pack); return savePaper(); }
  const pl = e.target.closest('[data-pl]'); if (pl) { paper.left = Math.max(0, Math.min(paper.pack, (paper.left == null ? paper.pack : paper.left) + +pl.dataset.pl)); return savePaper(); }
  if (e.target.closest('[data-a=refill]')) return paperRefill();
  const bt = e.target.closest('[data-bt]'); if (bt) return N && N.connectBt(bt.dataset.bt);
  const w = e.target.closest('[data-w]'); if (w) { const x = wifiFound[+w.dataset.w]; return N && N.connectHost(x.host, x.port); }
  const a = e.target.closest('[data-a]'); if (!a || !N) return;
  switch (a.dataset.a) {
    case 'direct': return N.connectDirect();
    case 'wifi': return N.openWifi();
    case 'disc': return N.disconnect();
    case 'search': wifiFound = []; toast('Suche läuft (10 Sekunden) …'); return N.discoverWifi();
    case 'ip': {
      const ip = $('#ip').value.trim(), port = +$('#port').value || 5556;
      if (!ip) return toast('Bitte IP-Adresse eingeben');
      LS.set('ip', ip); LS.set('port', port); return N.connectHost(ip, port);
    }
    case 'btperm': return N.askPerm('bt');
    case 'btscan': a.textContent = 'Suche läuft …'; a.disabled = true; return N.discoverBt();
    case 'btset': return N.openBt();
    case 'btrefresh': return renderPrinter();
    case 'info': return N.refreshInfo();
    case 'clean': return confirmSheet('Druckkopf reinigen?', 'Leg dafür das Reinigungsblatt ein, falls dein Drucker eines verlangt. Der Drucker zieht das Blatt einmal durch.', 'Reinigen', () => N.clean());
    case 'resume': return N.resume();
    case 'cancel': return N.cancelJob();
    case 'log': return openSheet('Protokoll', '<pre class="log">' + esc(N.log() || 'Noch keine Einträge.') + '</pre>');
  }
});
window.onConn = o => {
  const was = conn.open;
  conn = Object.assign({}, o, {wait: null});
  if (o.type !== ptype) { ptype = o.type; loadPaper(); }
  if (!o.open) printerRows = null;
  renderPrinter(); renderHero();
  if (o.open && !was) $('#bubble').textContent = (ptype === 1 ? 'Pearl' : 'Photo Printer') + ' ist verbunden.';
};
window.onConnecting = t => { conn.wait = t; renderPrinter(); };
window.onConnResult = r => {
  conn.wait = null; renderPrinter();
  if (r.ok) return toast(r.bt ? 'Mit dem Pearl verbunden' : 'Mit dem Drucker verbunden');
  const tips = r.bt
    ? '<ul><li>Pearl ist eingeschaltet und in der Nähe.</li><li>Die Liene-App ist geschlossen (sie hält sonst die Verbindung).</li><li>Der Pearl ist in den Bluetooth-Einstellungen gekoppelt.</li></ul>'
    : '<ul><li>Drucker ist eingeschaltet.</li><li>Dein Handy ist im WLAN „Liene Photo Printer …“ – oder Handy und Drucker sind im selben Heim-WLAN.</li><li>Die Liene-App ist geschlossen (sie belegt sonst die Verbindung).</li></ul>';
  confirmSheet('Keine Verbindung', '<div class="ds"><p>Fehler: ' + esc(r.err) + '</p><h4>Prüfe bitte</h4>' + tips + '</div>', r.bt ? 'Bluetooth öffnen' : 'WLAN öffnen', () => r.bt ? N.openBt() : N.openWifi(), true);
};
window.onPrinterInfo = o => {
  printerRows = o.rows || [];
  if (o.paper != null && !printing && o.paper !== S.fmt) { S.fmt = o.paper; LS.set('fmt' + ptype, S.fmt); renderFormats(); layout(); refreshFrame(true); renderThumbs(); toast('Papier erkannt: ' + formats[S.fmt].n); }
  if (view === 'prn') renderPrinter();
};
window.onBtFound = x => { if (!btFoundList.some(y => y.mac === x.mac)) btFoundList.push(x); if (view === 'prn' && ptype === 1) renderPrinter(); };
window.onBtDone = n => { if (view === 'prn' && ptype === 1) renderPrinter(); toast(n ? n + ' Pearl gefunden – antippen zum Verbinden' : 'Kein Pearl gefunden. Ist er eingeschaltet?'); };
window.onWifiFound = x => { wifiFound.push(x); if (view === 'prn') renderPrinter(); };
window.onWifiDone = n => { if (!n) toast('Kein Drucker im Heim-WLAN gefunden. Nutze WLAN-Direkt oder die IP.'); };
$('#prnBtn').addEventListener('click', () => show('prn'));

/* ---------- Navigation ---------- */
let view = 'bild';
function show(v) {
  if (v === 'fb') return openFeedback();
  view = v;
  $$('.view').forEach(x => x.classList.toggle('active', x.id === 'v-' + v));
  $$('#nav button').forEach(b => b.classList.toggle('on', b.dataset.v === v));
  if (v === 'prn') renderPrinter();
  if (v === 'set') renderSettings();
  if (v === 'bild') { requestAnimationFrame(layout); renderHero(); }
  else if (!$('#ed').hidden) closeEditor();
}
$('#nav').addEventListener('click', e => { const b = e.target.closest('[data-v]'); if (b) show(b.dataset.v); });

/* ---------- Einstellungen ---------- */
function sw(id, on) { return `<label class="sw"><input type="checkbox" data-set="${id}" ${on ? 'checked' : ''}><span></span></label>`; }
function row(l, s, right) { return `<div class="set"><div class="l">${l}${s ? '<small>' + s + '</small>' : ''}</div>${right}</div>`; }
function renderSettings() {
  const ov = U ? U.canOverlay() : false;
  const perms = N ? J(N.perms(), []) : [];
  let h = perms.length ? '<div class="sec-t">Berechtigungen</div>' : '';
  perms.forEach(p => { h += row(p.n, p.s, p.ok ? '<span class="muted" style="font-size:13px">✓ erlaubt</span>' : `<button class="btn" data-perm="${p.id}">Erlauben</button>`); });
  if (perms.some(p => !p.ok)) h += row('Alles auf einmal', 'Fragt alle fehlenden Berechtigungen nacheinander ab', '<button class="btn" data-act="askAll">Einrichten</button>');
  h += '<div class="sec-t">Drucker</div>';
  h += row('Beim Start automatisch verbinden', 'Mit dem zuletzt genutzten Drucker', sw('autoConnect', N ? N.autoConnect() : true));
  h += row('Polli-Tipps', 'Kurze Hinweise unter Polli', sw('bubble', cfg.bubble));
  h += '<div class="sec-t">Updates</div>';
  if (!U) h += row('Über Google Play', 'Neue Versionen kommen von selbst über den Play Store', '<span class="muted" style="font-size:13px">✓</span>');
  else {
  if (FASSUNG === 'direkt') h += row('Umzug in den Play Store', 'Adresse schicken und über Google Play installieren', '<button class="btn" data-move="open">Ansehen</button>');
  h += row('Bei jedem Öffnen nach Updates suchen', 'Sieht im Repo ' + UPD_REPO + ' nach', sw('autoUpdate', cfg.autoUpdate));
  h += row('Jetzt nach Updates suchen', LS.get('updLast', ''), '<button class="btn" data-act="updCheck">Suchen</button>');
  if (!window.DESKTOP) h += row('Nach dem Update automatisch starten', ov ? 'Ist eingerichtet' : 'Braucht einmalig „Über anderen Apps einblenden“. Ohne: Meldung zum Öffnen.', ov ? '<span class="muted" style="font-size:13px">✓</span>' : '<button class="btn" data-act="relaunch">Einrichten</button>');
  }
  h += '<div class="sec-t">Info &amp; Hilfe</div>';
  h += row('Neuigkeiten', 'Was sich in den letzten Versionen getan hat', '<button class="btn" data-act="news">Ansehen</button>');
  h += row('Einführung', 'Was BildWerk alles kann', '<button class="btn" data-act="intro">Ansehen</button>');
  h += row('Feedback', 'Lob, Fehler oder Wünsche teilen', '<button class="btn" data-act="fb">Senden</button>');
  h += row('Datenschutz', 'Kein Konto, kein Tracking, Fotos bleiben auf dem Handy', '<button class="btn" data-act="priv">Lesen</button>');
  h += `<div class="foot">BildWerk ${VER}<br>${N ? esc(N.deviceInfo()) : ''}</div>`;
  $('#settings').innerHTML = h;
}
$('#settings').addEventListener('change', e => {
  const k = e.target.dataset.set; if (!k) return;
  if (k === 'autoConnect') { N && N.setAutoConnect(e.target.checked); return; }
  cfg[k] = e.target.checked; saveCfg();
  if (k === 'bubble' && !cfg.bubble) $('#bubble').textContent = '';
});
$('#settings').addEventListener('click', e => {
  const p = e.target.closest('[data-perm]'); if (p) return N && N.askPerm(p.dataset.perm);
  const b = e.target.closest('[data-act]'); if (!b) return;
  switch (b.dataset.act) {
    case 'askAll': return N && N.askAll();
    case 'updCheck': return checkUpdate(true);
    case 'relaunch': return U && U.allowOverlay();
    case 'news': return openNews(NEWS.filter(newsHere).slice(0, 6), 'Neuigkeiten');
    case 'intro': return openNews(INTRO, 'Einführung');
    case 'fb': return openFeedback();
    case 'priv': return openSheet('Datenschutz', PRIVACY);
  }
});
window.onPerms = () => { if (view === 'set') renderSettings(); if (view === 'prn') renderPrinter(); };
function openSheet(t, html) { $('#sheetTitle').textContent = t; $('#sheetBody').innerHTML = html; $('#sheet').hidden = false; }
function closeSheet() { $('#sheet').hidden = true; }
function confirmSheet(t, msg, yes, fn, isHtml) {
  openSheet(t, (isHtml ? msg : '<p>' + esc(msg) + '</p>') + `<div class="pair"><button class="btn" id="cNo">Schließen</button><button class="btn solid" id="cYes">${esc(yes)}</button></div>`);
  $('#cNo').onclick = closeSheet;
  $('#cYes').onclick = () => { closeSheet(); fn(); };
}
$('#sheetClose').addEventListener('click', closeSheet);
$('#sheet').addEventListener('click', e => { if (e.target.id === 'sheet') closeSheet(); });
const PRIVACY = '<div class="ds"><h4>Kurz gesagt</h4><ul><li>Kein Konto, keine Werbung, kein Tracking.</li><li>Fotos werden nur auf dem Handy bearbeitet und direkt an deinen Drucker geschickt – per WLAN-Direkt oder Bluetooth.</li><li>Einstellungen bleiben auf dem Gerät.</li></ul><h4>Was ins Internet geht</h4><ul><li>Wetter-Rahmen: Ort und Zeit der Aufnahme an Open-Meteo (ohne Foto).</li>' + (U ? '<li>Update-Prüfung: eine Abfrage im Repo ' + UPD_REPO + ' bei GitHub.</li>' : '<li>Installation und Updates laufen über Google Play.</li>') + (FASSUNG === 'direkt' ? '<li>Umzug zu Google Play: Deine E-Mail-Adresse geht nur an Chris, wenn du sie selbst abschickst. Chris trägt sie bei Google Play als Tester ein.</li>' : '') + '<li>Teilen und Feedback nur, wenn du es selbst verschickst.</li></ul><h4>Berechtigungen</h4><ul><li>Bluetooth: für den Pearl N200 Pro.</li><li>Standort in Fotos und ungefährer Standort (optional): für Wetter-Rahmen.</li><li>Geräte im lokalen Netzwerk (ab Android 17): für den Photo Printer im WLAN.</li>' + (FASSUNG === 'direkt' ? '<li>Apps installieren, Benachrichtigungen, Über anderen Apps einblenden (optional): Updates und Umzugshinweis.</li>' : '') + '</ul></div>';

/* ---------- Einführung & Neuigkeiten (Vollbild beim Öffnen) ---------- */
const ART = {
  logo: '<svg viewBox="0 0 120 120"><g class="float"><rect x="22" y="14" width="76" height="92" rx="7" stroke-width="2"/><rect x="31" y="23" width="58" height="57" rx="2"/><path d="M34 74l16-16 10 9 10-10 16 17"/><circle class="fa pulse" cx="77" cy="36" r="5"/></g></svg>',
  print: '<svg viewBox="0 0 200 200"><path d="M62 82V40h76v42"/><rect x="40" y="82" width="120" height="56" rx="12"/><circle class="fa pulse" cx="140" cy="100" r="4"/><g class="float"><rect x="70" y="120" width="60" height="58" rx="2" class="a"/><path class="m" d="M78 128h44v32H78z"/></g></svg>',
  frames: '<svg viewBox="0 0 200 200"><rect x="34" y="46" width="58" height="72" rx="3" class="m"/><rect x="108" y="46" width="58" height="72" rx="3" class="m"/><g class="float"><rect x="66" y="74" width="68" height="86" rx="3"/><rect x="74" y="82" width="52" height="54"/><path class="a" d="M82 148h36"/></g></svg>',
  crop: '<svg viewBox="0 0 200 200"><rect x="40" y="40" width="120" height="120" rx="4" class="m"/><path d="M64 40v96h96M40 64h96v96"/><g class="float"><circle class="a" cx="100" cy="92" r="16"/><circle class="fa" cx="94" cy="89" r="2"/><circle class="fa" cx="106" cy="89" r="2"/></g></svg>',
  text: '<svg viewBox="0 0 200 200"><rect x="36" y="44" width="128" height="112" rx="4" class="m"/><g class="float"><path d="M68 80h64M100 80v52" stroke-width="2"/></g><path class="a" d="M62 144h76" stroke-width="1.6"/></svg>',
  weather: '<svg viewBox="0 0 200 200"><circle class="fa pulse" cx="84" cy="80" r="16"/><g class="float"><path d="M70 132h66a20 20 0 0 0-4-39 28 28 0 0 0-54 8 16 16 0 0 0-8 31z"/></g><path class="m" d="M60 160h80"/></svg>',
  share: '<svg viewBox="0 0 200 200"><rect x="56" y="40" width="88" height="120" rx="14"/><circle class="fa" cx="80" cy="128" r="5"/><circle class="ft" cx="120" cy="104" r="5"/><circle class="ft" cx="120" cy="148" r="5"/><path class="m" d="M80 128l40-24M80 128l40 20"/><g class="float"><path class="a" d="M100 30v-14M92 22l8-8 8 8"/></g></svg>',
  polli: '<svg viewBox="0 0 120 120"><g class="float"><rect x="22" y="14" width="76" height="92" rx="7" stroke-width="2.2"/><circle class="fa pulse" cx="78" cy="33" r="4"/><path d="M44 52q5-7 10 0M66 52q5-7 10 0" stroke-width="1.8"/><path d="M50 62q10 9 20 0" stroke-width="1.8"/></g></svg>',
  feedback: '<svg viewBox="0 0 200 200"><path d="M46 52h108a14 14 0 0 1 14 14v52a14 14 0 0 1-14 14H96l-30 24v-24H46a14 14 0 0 1-14-14V66a14 14 0 0 1 14-14z"/><path class="m" d="M60 80h80M60 98h52"/><circle class="fa pulse" cx="150" cy="58" r="6"/></svg>',
  update: '<svg viewBox="0 0 200 200"><path d="M150 100a50 50 0 1 1-14.6-35.4"/><path d="M150 46v22h-22"/><g class="float"><path class="a" d="M100 78v40M86 104l14 14 14-14" stroke-width="1.8"/></g></svg>',
  nav: '<svg viewBox="0 0 200 200"><rect x="28" y="40" width="144" height="120" rx="16"/><path class="m" d="M28 132h144"/><path class="m" d="M44 146h18M76 146h24M112 146h22M146 146h14"/><circle class="fa pulse" cx="53" cy="154" r="2.5"/><path class="m" d="M48 64h70M48 82h50"/></svg>'
};
const INTRO = [
  {art: 'logo', t: 'Willkommen bei BildWerk', p: 'Deine Fotos auf dem Liene Photo Printer (WLAN) und dem Pearl N200 Pro (Bluetooth) – mit Rahmen, Texten und dem Wetter vom Aufnahmetag.'},
  {art: 'print', t: 'Foto wählen, drucken', p: 'Oben tippst du auf das Bild und wählst ein Foto. Unten „Drucken“ – BildWerk verbindet sich bei Bedarf selbst mit dem zuletzt genutzten Drucker.'},
  {art: 'frames', t: '81 Rahmen – oder keiner', p: 'Ganz vorn steht „Ohne Rahmen“ für randlose Fotos. Dazu: Weihnachten, elegant, klassisch, Polaroid, Urlaub, Anlässe, Jahreszeiten, Wetter und Lustiges. Die Vorschau zeigt jeden Rahmen gleich mit deinem Foto.'},
  {art: 'crop', t: 'Passt automatisch', p: 'BildWerk sucht Gesichter und setzt den Ausschnitt. Mit einem Finger verschiebst du, mit zwei Fingern zoomst du. „Ganzes Bild“ zeigt das Foto ohne Beschnitt.'},
  {art: 'text', t: 'Texte in 49 Schriften', p: 'Den Rahmentext änderst du direkt. Eigene Texte setzt du frei ins Bild – mit Farbe, Schatten, Kontur oder Banner.'},
  {art: 'weather', t: 'Wetter zur Aufnahme', p: 'Wetter-Rahmen zeigen Temperatur, Himmel und Ort vom Moment der Aufnahme. Fehlt der Ort im Foto, wählst du ihn einfach aus.'},
  {art: 'share', t: 'Teilen statt drucken', p: 'Das fertige Bild mit Rahmen kannst du auch teilen oder in der Galerie speichern – ganz ohne Drucker.'},
  {art: 'polli', t: 'Das ist Polli', p: 'Polli zeigt dir, ob der Drucker bereit ist, und strahlt, wenn alles klappt. Tipp ihn an für einen Hinweis.'},
  {art: 'feedback', t: 'Feedback & Updates', p: 'Unten in der Leiste: Bild, Drucker, Feedback und Einstellungen. ' + (U ? 'Neue Versionen findet BildWerk bei jedem Öffnen selbst.' : 'Neue Versionen kommen über Google Play.')}
];
const NEWS = [
  {v: '1.20', nur: 'play', art: 'update', t: 'Jetzt über Google Play', p: 'BildWerk kommt ab jetzt über Google Play und wird dort aktualisiert. Deine Einstellungen und der gemerkte Drucker bleiben erhalten.'},
  {v: '1.20', nur: 'direkt', art: 'update', t: 'BildWerk zieht um', p: 'Neue Versionen gibt es ab jetzt über Google Play. Das ist die letzte Version auf dem bisherigen Weg. Der Hinweis danach zeigt dir, wie es weitergeht.'},
  {v: '1.20', art: 'print', t: 'WLAN-Druck mit Android 17', p: 'Android 17 sperrt Geräte im WLAN, bis du es erlaubst. BildWerk fragt jetzt danach, sobald du dich mit dem Photo Printer verbindest.'},
  {v: '1.19', art: 'frames', t: 'Neues Studio in 5 Schritten', p: 'Das Bild bleibt jetzt immer gleich groß stehen. Unten führen dich die Schritte ① Foto ② Felder ③ Rahmen ④ Text ⑤ Drucken – „Weiter“ schlägt jeweils den nächsten vor.'},
  {v: '1.19', art: 'text', t: 'Schreiben direkt über der Tastatur', p: 'Die Eingabezeile sitzt jetzt direkt über der Tastatur, das Bild bleibt darüber sichtbar. Schrift, Farbe, Größe und Stil wechselst du über die Reiter im Editor.'},
  {v: '1.19', art: 'frames', t: 'Rückgängig und Wiederholen', p: 'Mit den Pfeilen oben rechts machst du Änderungen am Bild rückgängig – Rahmen, Texte, Collage, Ausschnitt – und stellst sie wieder her.'},
  {v: '1.18', art: 'frames', t: 'Fotos schneller tauschen', p: 'In einer Collage tippst du einfach auf ein Bild, um es auszutauschen. Lange drücken wählt das Feld aus – für „Text ins Feld“ oder „Feld leeren“.'},
  {v: '1.17', art: 'frames', t: 'Eigene Rahmenfarbe', p: 'Unter den Rahmen und im Rahmentext-Editor: 17 Farben für jeden Rahmen – auch für die Weihnachtsrahmen mit weichem Übergang. „Original“ stellt die Farbe des Rahmens wieder her.'},
  {v: '1.17', art: 'text', t: 'Mehr Spielraum bei der Größe', p: 'Der Rahmentext lässt sich jetzt von 30 bis 250 % einstellen und darf beim Vergrößern bis fast an den Papierrand wachsen.'},
  {v: '1.16', art: 'print', t: 'Papier-Zähler', p: 'Nach dem Einlegen „Neu eingelegt“ antippen – BildWerk zählt jeden Druck herunter, warnt vor dem letzten Blatt und fragt, wenn eine Kopie mehr gedruckt werden soll als Papier da ist. Paketgröße unter „Drucker“, beim Pearl 10 Blatt. Der Pearl druckt jetzt bis zu 10 Kopien auf einmal.'},
  {v: '1.15', art: 'frames', t: 'Collagen', p: 'Unter „Aufteilung“: Hälften, 4, 6, 8 oder 9 Felder, Kästchen mit Rechteck und mehr. Jedes Feld bekommt sein eigenes Foto und lässt sich verschieben, zoomen und beschriften.'},
  {v: '1.15', art: 'crop', t: 'Hintergrundbild', p: 'Dein Hauptfoto wird bei Collagen zum Hintergrund – es scheint in leeren Feldern durch. Mit Fuge „Durchsichtig“ liegt die Aufteilung als Gitter über einem einzigen Bild.'},
  {v: '1.14', art: 'text', t: 'Schriftgröße', p: 'Direkt unter dem Textfeld: A− und A+ oder den Regler ziehen – für eigene Texte und jetzt auch für den Rahmentext (30 bis 250 %).'},
  {v: '1.13', art: 'text', t: 'Live-Vorschau beim Text', p: 'Beim Bearbeiten von Texten bleibt das Bild oben stehen. Schrift, Farbe, Effekt und Größe siehst du sofort – und den Text kannst du dabei direkt im Bild verschieben.'},
  {v: '1.12', art: 'text', t: '36 neue Schriften', p: 'Jetzt 49 Schriften, sortiert nach Weihnachtlich, Schreibschrift, Handschrift, Auffällig und Klassisch – darunter Weihnachtsberg, Zuckerstange, Schneegestöber und Fraktur.'},
  {v: '1.12', art: 'crop', t: 'Foto bleibt sichtbar', p: 'Beim Scrollen bleibt dein Bild oben stehen und lässt sich weiter verschieben und zoomen, während du Rahmen, Texte und Papier wählst.'},
  {v: '1.11', art: 'frames', t: '19 Weihnachtsrahmen', p: 'Neue Kategorie „Weihnachten“: Text unten, oben, links, rechts, in der Ecke oder rundum. Dazu Schneekugel, Geschenk, Adventskranz und Weihnachtsmarkt.'},
  {v: '1.11', art: 'crop', t: 'Weicher Übergang', p: 'Bei den neuen Rahmen läuft dein Foto sanft in die Rahmenfarbe aus, ohne harte Kante. Der Text sitzt im Auslauf und bleibt gut lesbar.'},
  {v: '1.10', art: 'frames', t: 'Ohne Rahmen drucken', p: '„Ohne Rahmen“ steht jetzt in jeder Rahmen-Kategorie ganz vorn – ein Tipp, und das Foto wird randlos über das ganze Papier gedruckt.'},
  {v: '1.9', art: 'nav', t: 'Neuer Aufbau', p: 'BildWerk sieht jetzt aus wie FunkStille, WetterWerk und MuskelWerk: reines Schwarz, feine Linien, unten Bild, Drucker, Feedback und Einstellungen.'},
  {v: '1.9', art: 'polli', t: 'Polli ist da', p: 'Dein neuer Begleiter zeigt, ob der Drucker verbunden ist, druckt sichtbar mit und hat Tipps parat.'},
  {v: '1.9', art: 'crop', t: 'Flüssigere Vorschau', p: 'Verschieben und Zoomen laufen jetzt direkt in der Vorschau, Texte ziehst und vergrößerst du mit den Fingern.'},
  {v: '1.9', nur: 'direkt', art: 'update', t: 'Sichere Updates', p: 'Updates kommen aus dem BildWerk-Repo und werden vor der Installation per Prüfsumme kontrolliert. Auf Wunsch startet BildWerk danach von selbst.'},
  {v: '1.9', art: 'feedback', t: 'Feedback in Sekunden', p: 'Art, Bereich und Bewertung antippen, auf Wunsch ein Satz dazu – und über das Teilen-Menü verschicken.'}
];
const newsHere = n => !n.nur || n.nur === FASSUNG;
const vNum = v => String(v || '0').split('.').reduce((a, x, i) => a + (+x || 0) / Math.pow(100, i), 0);
let newsIdx = 0, newsList = [];
function maybeShowNews() {
  const seen = LS.get('newsSeen', null);
  LS.set('newsSeen', VER);
  if (!seen) {
    const neu = NEWS.filter(n => newsHere(n) && n.v === VER);
    openNews(INTRO.concat(neu.length ? [{art: 'nav', t: 'Neu in ' + VER, p: neu.map(n => n.t).join(' · ')}] : []), 'Willkommen · Version ' + VER, true);
    return;
  }
  if (seen === VER) return;
  const list = NEWS.filter(n => newsHere(n) && vNum(n.v) > vNum(seen) && vNum(n.v) <= vNum(VER));
  if (list.length) openNews(list, 'Neu seit Version ' + seen);
}
let newsFirst = false;
function openNews(list, kicker, first) {
  newsList = list; newsIdx = 0; newsFirst = !!first;
  $('#newsKicker').textContent = kicker || 'Neuigkeiten';
  $('#newsTrack').innerHTML = list.map(n => `<div class="slide"><div class="art">${ART[n.art] || ''}</div><div class="tag">${n.v ? 'Version ' + n.v : 'BildWerk'}</div><h3>${n.t}</h3><p>${n.p}</p></div>`).join('');
  $('#newsDots').innerHTML = list.map((_, i) => `<i class="${i ? '' : 'on'}"></i>`).join('');
  $('#news').hidden = false; $('#newsTrack').scrollLeft = 0; newsMark(0);
}
function newsMark(i) {
  newsIdx = i;
  $$('#newsDots i').forEach((d, k) => d.classList.toggle('on', k === i));
  $$('#newsTrack .slide').forEach((d, k) => d.classList.toggle('vis', k === i));
  $('#newsNext').textContent = i === newsList.length - 1 ? 'Los geht’s' : 'Weiter';
}
function closeNews() {
  $('#news').hidden = true;
  if (newsFirst) { newsFirst = false; firstSetup(); }
}
$('#newsTrack').addEventListener('scroll', e => { const t = e.target, i = Math.round(t.scrollLeft / t.clientWidth); if (i !== newsIdx) newsMark(i); });
$('#newsNext').addEventListener('click', () => {
  if (newsIdx >= newsList.length - 1) return closeNews();
  const t = $('#newsTrack'); t.scrollTo({left: (newsIdx + 1) * t.clientWidth, behavior: 'smooth'}); newsMark(newsIdx + 1);
});
$('#newsClose').addEventListener('click', closeNews);

/* Erster Start: alle Berechtigungen gesammelt */
function firstSetup() {
  if (!N || LS.get('setupDone', false)) return;
  const perms = J(N.perms(), []).filter(p => !p.ok);
  LS.set('setupDone', true);
  if (!perms.length) return;
  openSheet('Kurz einrichten', '<p>Damit alles klappt, braucht BildWerk ein paar Erlaubnisse. Du kannst sie jederzeit unter Einstellungen ändern.</p>' +
    perms.map(p => row(p.n, p.s, '')).join('') +
    '<button class="btn solid wide" id="setupGo">Alles erlauben</button><button class="btn wide" id="setupLater" style="margin-top:10px">Später</button>');
  $('#setupGo').onclick = () => { closeSheet(); N.askAll(); };
  $('#setupLater').onclick = closeSheet;
}

/* ---------- Feedback ---------- */
const FB = {
  type: ['Lob', 'Fehler', 'Idee / Wunsch', 'Frage'],
  area: ['Drucken', 'Rahmen', 'Ausschnitt', 'Texte', 'Wetter', 'Teilen & Speichern', 'WLAN-Drucker', 'Bluetooth-Drucker', 'Polli', 'Updates', 'Design', 'Sonstiges'],
  quick: ['Drucker verbindet nicht', 'Druck bricht ab', 'Farben sehen anders aus', 'Ausschnitt stimmt nicht', 'Rahmen sieht falsch aus', 'Wetter stimmt nicht', 'Text verrutscht beim Druck', 'Teilen klappt nicht', 'Update klappt nicht', 'Wunsch: neuer Rahmen', 'Gefällt mir sehr']
};
const fbSel = {type: 'Lob', area: new Set(), quick: new Set(), rate: 0};
function fbRender() {
  $('#fbType').innerHTML = FB.type.map(t => `<button class="chip ${fbSel.type === t ? 'on' : ''}" data-fbt="${t}">${t}</button>`).join('');
  $('#fbArea').innerHTML = FB.area.map(t => `<button class="chip ${fbSel.area.has(t) ? 'on' : ''}" data-fba="${t}">${t}</button>`).join('');
  $('#fbQuick').innerHTML = FB.quick.map(t => `<button class="chip ${fbSel.quick.has(t) ? 'on' : ''}" data-fbq="${t}">${t}</button>`).join('');
  const words = ['', 'geht so', 'okay', 'gut', 'sehr gut', 'großartig'];
  $('#fbRate').innerHTML = [1, 2, 3, 4, 5].map(i => `<button class="${i <= fbSel.rate ? 'on' : ''}" data-fbr="${i}" aria-label="${i} von 5"></button>`).join('') + `<span>${fbSel.rate ? fbSel.rate + ' / 5 · ' + words[fbSel.rate] : 'antippen'}</span>`;
}
const devInfo = () => { try { return N ? N.deviceInfo() : navigator.userAgent; } catch (e) { return ''; } };
function openFeedback() { fbRender(); $('#fbDevInfo').textContent = 'BildWerk ' + VER + ' · ' + devInfo(); $('#fb').hidden = false; }
function closeFeedback() { $('#fb').hidden = true; }
function fbCompose() {
  const L = ['BildWerk ' + VER + ' – Feedback', '', 'Art: ' + fbSel.type];
  if (fbSel.area.size) L.push('Bereich: ' + [...fbSel.area].join(', '));
  if (fbSel.rate) L.push('Bewertung: ' + '●'.repeat(fbSel.rate) + '○'.repeat(5 - fbSel.rate) + ' (' + fbSel.rate + '/5)');
  if (fbSel.quick.size) L.push('', ...[...fbSel.quick].map(q => '• ' + q));
  const txt = $('#fbText').value.trim(); if (txt) L.push('', txt);
  if ($('#fbDev').checked) {
    L.push('', '—', 'App: BildWerk ' + VER, 'Gerät: ' + devInfo(),
      'Drucker: ' + (ptype === 1 ? 'Pearl N200 Pro' : 'Photo Printer') + ' · ' + (conn.open ? 'verbunden' : 'getrennt') + ' · Papier ' + ((formats[S.fmt] || {}).n || '–') + ' · Rahmen ' + frameBy(S.kind).n);
  }
  return L.join('\n');
}
$('#fb').addEventListener('click', e => {
  if (e.target.id === 'fb') return closeFeedback();
  const b = e.target.closest('[data-fbt],[data-fba],[data-fbq],[data-fbr]'); if (!b) return;
  if (b.dataset.fbt) fbSel.type = b.dataset.fbt;
  const tog = (set, v) => set.has(v) ? set.delete(v) : set.add(v);
  if (b.dataset.fba) tog(fbSel.area, b.dataset.fba);
  if (b.dataset.fbq) tog(fbSel.quick, b.dataset.fbq);
  if (b.dataset.fbr) fbSel.rate = +b.dataset.fbr === fbSel.rate ? 0 : +b.dataset.fbr;
  fbRender();
});
$('#fbClose').addEventListener('click', closeFeedback);
$('#fbSend').addEventListener('click', () => {
  const text = fbCompose();
  if (N) N.shareText('BildWerk ' + VER + ' – Feedback', text);
  else { try { navigator.clipboard.writeText(text); toast('In die Zwischenablage kopiert'); } catch (e) {} }
  closeFeedback(); $('#fbText').value = ''; fbSel.area.clear(); fbSel.quick.clear(); fbSel.rate = 0;
});

/* ---------- Selbst-Update über latest.json im Repo ---------- */
let updInfo = null, sessionSkip = '', updManual = false;
function checkUpdate(manual) {
  if (!manual && !cfg.autoUpdate) return;
  if (!$('#upd').hidden || !U) return;
  updManual = !!manual;
  if (manual) toast('Suche nach Updates …');
  U.checkUpdate();
}
window.onUpdInfo = r => {
  if (!r) { if (updManual) toast('Update-Suche fehlgeschlagen'); return; }
  LS.set('updLast', 'Zuletzt geprüft: ' + new Date().toLocaleString('de-DE', {day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit'}) + ' · neueste Version ' + (r.version || '–'));
  if (view === 'set') renderSettings();
  const newer = (+r.versionCode || 0) > VCODE || (!r.versionCode && vNum(r.version) > vNum(VER));
  if (!newer || !r.url) { if (updManual) toast('BildWerk ist aktuell'); return; }
  if (!updManual && sessionSkip === r.version) return;
  updInfo = {tag: r.version, url: r.url, size: r.size || 0, sha: r.sha256 || '', notes: r.notes || '', date: r.date || ''};
  openUpd();
};
function openUpd() {
  const u = updInfo; if (!u) return;
  $('#updTitle').textContent = 'Update auf ' + u.tag + ' verfügbar';
  $('#updSub').textContent = 'Installiert: ' + VER + (u.size ? ' · ' + (u.size / 1048576).toFixed(2).replace('.', ',') + ' MB' : '') + (u.date ? ' · ' + new Date(u.date).toLocaleDateString('de-DE') : '');
  $('#updNotes').textContent = u.notes.replace(/[#*`]/g, '').trim() || 'Neue Version von BildWerk.';
  $('#updBar').hidden = true; $('#updState').textContent = ''; $('#updGo').disabled = false; $('#updGo').textContent = 'Jetzt installieren';
  $('#updRelaunch').hidden = !U || U.canOverlay();
  $('#upd').hidden = false;
}
function closeUpd() { $('#upd').hidden = true; if (updInfo) sessionSkip = updInfo.tag; }
$('#updClose').addEventListener('click', closeUpd);
$('#relaunchAllow').addEventListener('click', () => U && U.allowOverlay());
$('#updGo').addEventListener('click', () => {
  if (!updInfo) return;
  if (!U) return;
  if (!U.canInstall()) {
    LS.set('pendingUpd', Object.assign({at: Date.now()}, updInfo));
    $('#updState').textContent = 'Erlaube BildWerk einmalig „Unbekannte Apps installieren“. Danach geht es automatisch weiter.';
    return U.allowInstall();
  }
  $('#updGo').disabled = true; $('#updGo').textContent = 'Lade herunter …';
  $('#updBar').hidden = false; $('#updFill').style.width = '0';
  U.installUpdate(updInfo.url, updInfo.size, updInfo.sha);
});
window.onUpdProgress = pc => {
  if (pc > 100) { $('#updFill').style.width = '100%'; $('#updGo').textContent = 'Installation läuft …'; $('#updState').textContent = 'Android fragt gleich nach der Bestätigung. Danach startet BildWerk neu.'; return; }
  $('#updFill').style.width = pc + '%'; $('#updState').textContent = pc + ' %';
};
window.onUpdError = m => { $('#updGo').disabled = false; $('#updGo').textContent = 'Erneut versuchen'; $('#updState').textContent = 'Fehler: ' + m; };
function resumePendingUpdate() {
  const p = LS.get('pendingUpd', null); if (!p) return false;
  LS.set('pendingUpd', null);
  if (Date.now() - p.at > 10 * 60000 || !U || !U.canInstall() || vNum(p.tag) <= vNum(VER)) return false;
  updInfo = p; openUpd(); setTimeout(() => $('#updGo').click(), 400); return true;
}

/* ---------- Zurück-Taste ---------- */
window.onBack = () => {
  for (const id of ['#upd', '#ed', '#fb', '#sheet', '#news']) if (!$(id).hidden) {
    if (id === '#upd') closeUpd(); else if (id === '#ed') closeEditor(); else if (id === '#news') closeNews(); else $(id).hidden = true;
    return true;
  }
  if (view !== 'bild') { show('bild'); return true; }
  return false;
};
window.onResume = () => {
  sessionSkip = '';
  if (view === 'set') renderSettings();
  if (view === 'prn') renderPrinter();
  N && N.pushConn();
  setTimeout(() => { if (!resumePendingUpdate()) checkUpdate(false); }, 800);
};
window.addEventListener('resize', () => { if (view === 'bild') layout(); });

/* ---------- Start ---------- */
/* ---------- Studio: Schritte ①–⑤ ---------- */
const STEPS = ['Foto', 'Felder', 'Rahmen', 'Text', 'Drucken'];
let step = 1;
const stepDone = n => n === 1 ? hasContent() : n === 2 ? colOn() : n === 3 ? S.kind !== 0 || !!S.frameColor : n === 4 ? S.layers.length > 0 || (!!frameBy(S.kind).t && S.edited) : false;
function setStep(n) {
  step = n;
  $$('#panels .panel').forEach(p => p.hidden = +p.dataset.panel !== n);
  $('#panels').scrollTop = 0;
  renderSteps();
  if (n === 4) renderTextChips();
  if (n === 3) requestAnimationFrame(() => { const on = $('#thumbs .th.on'); if (on) on.scrollIntoView({inline: 'center', block: 'nearest'}); });
}
function renderSteps() {
  $$('#steps [data-s]').forEach(b => { const n = +b.dataset.s; b.classList.toggle('on', n === step); b.classList.toggle('done', n !== step && stepDone(n)); });
  const nb = $('#nextBtn');
  nb.hidden = step >= 5;
  if (step < 5) nb.textContent = 'Weiter: ' + STEPS[step] + ' ›';
}
$('#steps').addEventListener('click', e => { const b = e.target.closest('[data-s]'); if (b) setStep(+b.dataset.s); });
$('#nextBtn').addEventListener('click', () => setStep(Math.min(5, step + 1)));

/* Texte als Chips: antippen = bearbeiten */
function renderTextChips() {
  const box = $('#textChips'); if (!box) return;
  const f = frameBy(S.kind);
  let h = S.layers.map((l, i) => `<button class="chip" data-tc="${i}" style="font-family:'f${l.font}'">${esc((l.text || '(leer)').replace(/\n/g, ' '))}</button>`).join('');
  if (f.t) h += `<button class="chip" data-tc="cap">Rahmentext: ${esc(S.text || '–')}</button>`;
  h += `<button class="chip add" data-tc="new">+ Neuer Text</button>`;
  box.innerHTML = h;
}
$('#textChips').addEventListener('click', e => {
  const b = e.target.closest('[data-tc]'); if (!b) return;
  const v = b.dataset.tc;
  if (v === 'new') addText(); else if (v === 'cap') openEditor(null, false); else openEditor(S.layers[+v], false);
});

/* Tastatur: Höhe kommt aus Android (onIme), im Browser über visualViewport */
/* Falls das System die Ansicht schon selbst verkleinert, nur den Rest anheben (nie doppelt) */
let baseH = window.innerHeight;
window.onIme = kb => {
  if (kb <= 0) baseH = Math.max(window.innerHeight, kb === 0 ? window.innerHeight : baseH);
  const shrunk = Math.max(0, baseH - window.innerHeight);
  if (N && !window.DESKTOP) { kb = Math.max(0, kb - shrunk); document.documentElement.style.setProperty('--kb', kb + 'px'); }
  document.body.classList.toggle('kb', kb > 40 || shrunk > 120);
  requestAnimationFrame(() => { dockSize(); if (!editing) layout(); });
};
if (!N || window.DESKTOP) {
  const vv = window.visualViewport;
  if (vv) vv.addEventListener('resize', () => { const kb = Math.max(0, Math.round(window.innerHeight - vv.height)); document.documentElement.style.setProperty('--kb', kb + 'px'); onIme(kb); });
}
if (window.ResizeObserver) new ResizeObserver(() => { if (view === 'bild') layout(); }).observe($('#stage'));

/* ---------- Rückgängig / Wiederholen ---------- */
const hist = []; let hIdx = -1, hT = 0, hApplying = false;
function snap() {
  return JSON.stringify({
    s: {kind: S.kind, text: S.text, capFont: S.capFont, capColor: S.capColor, capScale: S.capScale, frameColor: S.frameColor, edited: S.edited,
      zoom: S.zoom, cx: S.cx, cy: S.cy, fit: S.fit, landscape: S.landscape, layers: S.layers, fmt: S.fmt, cat: S.cat},
    c: {id: COL.id, gap: COL.gap, gapColor: COL.gapColor, cells: COL.cells}
  });
}
function record() {
  if (hApplying || gest) return;
  const x = snap();
  if (hist[hIdx] === x) return;
  hist.splice(hIdx + 1); hist.push(x);
  if (hist.length > 40) hist.shift();
  hIdx = hist.length - 1;
  undoUi();
}
const recordSoon = () => { clearTimeout(hT); hT = setTimeout(record, 400); };
function undoUi() { $('#undoBtn').disabled = hIdx <= 0; $('#redoBtn').disabled = hIdx >= hist.length - 1; renderSteps(); }
function restore(i) {
  clearTimeout(hT);
  if (!$('#ed').hidden) { edLayer = null; closeEditor(); }
  hApplying = true;
  const o = JSON.parse(hist[i]);
  Object.assign(S, o.s); S.layers = o.s.layers;
  COL.id = o.c.id; COL.gap = o.c.gap; COL.gapColor = o.c.gapColor; COL.cells = o.c.cells;
  selCell = -1; selLayer = null;
  LS.set('kind', S.kind); LS.set('capText', S.text); LS.set('capScale', S.capScale); LS.set('frameColor', S.frameColor); LS.set('fmt' + ptype, S.fmt); LS.set('cat', S.cat);
  LS.set('col', {id: COL.id, gap: COL.gap, gapColor: COL.gapColor});
  hIdx = i;
  renderAll();
  hApplying = false;
  undoUi();
}
function renderAll() {
  $('#frameName').textContent = frameBy(S.kind).n;
  renderColOpts(); renderTools(); renderFormats(); renderCats(); renderFrameCols(); renderCap(); layout(); refreshFrame(true); renderHero(); renderPrint(); renderTextChips();
}
$('#undoBtn').addEventListener('click', e => { e.stopPropagation(); if (hIdx > 0) { restore(hIdx - 1); toast('Rückgängig'); } });
$('#redoBtn').addEventListener('click', e => { e.stopPropagation(); if (hIdx < hist.length - 1) { restore(hIdx + 1); toast('Wiederholt'); } });
['click', 'pointerup', 'input', 'change'].forEach(ev => document.addEventListener(ev, recordSoon, true));
['onPhoto', 'onCellPhoto'].forEach(fn => { const f = window[fn]; window[fn] = o => { f(o); recordSoon(); }; });

renderColOpts(); renderTools(); renderFormats(); renderPaper(); renderCats(); renderFrameCols(); renderCap(); renderLayers(); renderPrint(); renderHero('');
setStep(1); record();
requestAnimationFrame(() => { layout(); refreshFrame(true); renderThumbs(); });
document.fonts && document.fonts.ready.then(() => renderLayers());
(() => {
  const sp = $('#splash'); if (!sp) return;
  const hide = () => { sp.classList.add('out'); setTimeout(() => { sp.remove(); maybeShowNews(); }, 300); };
  setTimeout(hide, 1250);
  sp.addEventListener('click', hide, {once: true});
})();
setTimeout(() => { N && N.pushConn(); N && N.pushWeather(); }, 300);
setTimeout(() => { if (!resumePendingUpdate()) checkUpdate(false); }, 2600);
setTimeout(() => { try { const v = N ? N.updatedTo() : ''; if (v) toast('BildWerk ' + v + ' ist installiert'); } catch (e) {} }, 2300);
setInterval(() => { if (cfg.bubble && view === 'bild' && !printing && Math.random() < .35 && !$('#bubble').textContent) $('#bubble').textContent = TIPS[Math.floor(Math.random() * TIPS.length)]; }, 20000);
