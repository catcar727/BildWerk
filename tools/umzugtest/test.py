#!/usr/bin/env python3
"""Prüft im Emulator den Umstieg 1.19 (GitHub) -> Direkt 1.20 -> Play bzw. 1.19 -> Play samt Druck auf einen nachgebauten Drucker (drucker.py).
Aufruf: test.py ueber-direkt|direkt-play   (apks/: alt.apk, direkt.apk, play.apk)"""
import json, os, re, subprocess, sys, time, urllib.request
import websocket
from PIL import Image
import drucker
A = 'de.hitzler.bildwerk'; OUT = 'out'; os.makedirs(OUT, exist_ok=True); fehler = []
def adb(*a, **k): return subprocess.run(['adb', *a], capture_output=True, text=True, timeout=k.get('t', 90)).stdout
def sh(c): return adb('shell', c)
def ok(name, wert):
    print(('OK     ' if wert else 'FEHLER ') + name, flush=True)
    if not wert: fehler.append(name)
def bild(n): open(f'{OUT}/{n}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True).stdout)

class Seite:
    """Spricht mit der WebView (auf google_apis-Emulatoren ist ihr Debug-Anschluss offen)."""
    def __init__(s):
        for _ in range(40):
            pid = sh(f'pidof {A}').strip()
            if pid and f'webview_devtools_remote_{pid}' in sh('cat /proc/net/unix'):
                adb('forward', 'tcp:9222', f'localabstract:webview_devtools_remote_{pid}')
                try:
                    t = [x for x in json.load(urllib.request.urlopen('http://localhost:9222/json', timeout=5)) if x['type'] == 'page']
                    s.ws = websocket.create_connection(t[0]['webSocketDebuggerUrl'], suppress_origin=True, timeout=30); s.n = 0; return
                except Exception as e: print('warte', e)
            time.sleep(1)
        raise SystemExit('WebView nicht erreichbar')
    def js(s, c):
        s.n += 1; s.ws.send(json.dumps({'id': s.n, 'method': 'Runtime.evaluate', 'params': {'expression': c, 'returnByValue': True, 'awaitPromise': True}}))
        while True:
            r = json.loads(s.ws.recv())
            if r.get('id') == s.n: return r['result'].get('result', {}).get('value', r['result'].get('exceptionDetails'))
    def warte(s, c, sek=60):
        for _ in range(sek):
            if s.js(c): return True
            time.sleep(1)
        return False

def start():
    sh(f'am force-stop {A}'); time.sleep(1); sh(f'am start -W -n {A}/.MainActivity'); p = Seite(); time.sleep(5); return p
def version(): return re.findall(r'version(?:Name|Code)=(\S+)', sh(f'dumpsys package {A}'))
def install(f):
    sh('input keyevent HOME'); time.sleep(1)  # Android 17 öffnet eine App nach dem Update von selbst wieder, wenn sie gerade vorn war
    r = subprocess.run(['adb', 'install', '-r', f'apks/{f}.apk'], capture_output=True, text=True); ok(f'{f}.apk installiert ({r.stdout.strip()[-60:]}{r.stderr.strip()[-200:]})', 'Success' in r.stdout)
def darf(*r): [sh(f'pm grant {A} android.permission.{x}') for x in r]
def tippen(texte, sek=12):
    """Tippt im Systemfenster auf einen Knopf (Berechtigungsfrage)."""
    for _ in range(sek):
        x = sh('uiautomator dump /sdcard/u.xml >/dev/null 2>&1; cat /sdcard/u.xml')
        m = re.search(r'text="(?:' + texte + r')"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
        if m: a, b, c, d = map(int, m.groups()); sh(f'input tap {(a + c) // 2} {(b + d) // 2}'); return True
        time.sleep(1)
    return False
FENSTER = "['news','upd','sheet','fb','ed'].filter(i=>!document.getElementById(i).hidden).join()"
ZU = "$('#news').hidden||closeNews();$('#upd').hidden||closeUpd();$('#sheet').hidden=true;1"
STAND = """JSON.stringify({kind:S.kind,text:LS.get('capText'),farbe:S.frameColor,groesse:LS.get('capScale'),col:LS.get('col'),paper:LS.get('paper0'),cfg,ip:LS.get('ip'),
 typ:N.ptype(),auto:N.autoConnect(),drucker:JSON.parse(N.formats()).length})"""

def verbinden(p):
    """Wie im Tab „Drucker“ mit IP-Adresse. Gibt das Ergebnis der App zurück."""
    p.js("window._r=null;window._o=window._o||window.onConnResult;window.onConnResult=r=>{window._r=r;window.onConnResult=window._o;window._o(r)};N.disconnect();N.connectHost('10.0.2.2',5556);1")
def ergebnis(p, sek=45): p.warte('window._r', sek); return p.js('window._r')
def foto(p):
    i = re.search(r'_id=(\d+)', sh('content query --uri content://media/external/images/media --projection _id:_display_name --where "_display_name=\'test.jpg\'"')).group(1)
    p.js('photoDa=false;(()=>{const f=window.onPhoto;window.onPhoto=o=>{window.onPhoto=f;f(o);window.photoDa=true}})();1')
    sh(f'am start -W -n {A}/.MainActivity -a android.intent.action.VIEW -t image/jpeg -d content://media/external/images/media/{i} --grant-read-uri-permission')
    return p.warte('window.photoDa', 15)
def drucken(p):
    n = len(drucker.auftraege)
    p.js("window._d=null;(()=>{const f=window.onPrint;window.onPrint=o=>{f(o);if(o.done){window._d=o;window.onPrint=f}}})();setStep(5);$('#printBtn').click();1"); p.warte('window._d', 40); d = p.js('window._d'); print('  Druck', d)
    if not d or not d.get('ok') or len(drucker.auftraege) != n + 1: print(p.js('N.log()')); return False
    b = Image.open(drucker.auftraege[-1]['datei']); b.load(); print('  Bild', b.size); return b.size == (1200, 1800)
def galerie(): return len(re.findall('Row:', sh('content query --uri content://media/external/images/media --projection _display_name --where "_display_name LIKE \'BildWerk_%\'"')))

weg = sys.argv[1]; drucker.starten()
adb('root'); time.sleep(3); adb('wait-for-device'); sdk = int(sh('getprop ro.build.version.sdk'))
print('Android', sh('getprop ro.build.version.release').strip(), '· API', sdk)
sh('settings put global window_animation_scale 0'); sh('svc wifi enable'); sh('svc data disable'); time.sleep(6)
Image.effect_noise((1600, 1200), 60).convert('RGB').save('test.jpg'); sh('mkdir -p /sdcard/Pictures'); adb('push', 'test.jpg', '/sdcard/Pictures/test.jpg')
sh('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/test.jpg'); sh('content call --uri content://media --method scan_volume --arg external_primary'); time.sleep(3)
install('alt'); print(version()); p = start(); p.js(ZU + ";LS.set('setupDone',true)")
p.js("""LS.set('ip','10.0.2.2');paper.pack=50;paper.left=33;savePaper();cfg.bubble=false;cfg.autoUpdate=false;saveCfg();setFrameColor(4281558681);
 (()=>{const f=FRAMES.find(f=>f.t&&f.c=='Polaroid');S.kind=f.k;LS.set('kind',f.k);S.text='Urlaub äöü';S.edited=true;LS.set('capText',S.text);S.capScale=1.4;LS.set('capScale',1.4);LS.set('col',{id:COL.id,gap:COL.gap,gapColor:COL.gapColor})})();1""")
ok('1.19: Foto öffnen', foto(p)); verbinden(p); r = ergebnis(p); print('  1.19 WLAN:', r)
if sdk < 37: ok('1.19: verbindet mit dem Drucker', r and r['ok']); ok('1.19: druckt', drucken(p)); p.js("paper.left=33;savePaper();1")
p.js("$('#sheet').hidden=true;$('#saveBtn').click();1"); time.sleep(5); bilder = galerie(); ok('1.19: Bild in der Galerie gespeichert', bilder == 1)
bild('1-alt'); vor = json.loads(p.js(STAND)); print('vorher', vor); p.ws.close()

def pruefe(name, u, erster=True):
    p = start(); print(name, version())
    if erster:
        ok(f'{name}: Fenster nach Start = Neuigkeiten', p.js(FENSTER) == 'news'); bild(f'{name}-neuigkeiten'); t = p.js("$('#newsTrack').innerText"); print('  ', t)
        ok(f'{name}: richtige Neuigkeiten', ('zieht um' in t) == u and ('kommt ab jetzt über Google Play' in t) != u)
    nach = json.loads(p.js(STAND)); print('nachher', nach); ok(f'{name}: Einstellungen, Rahmen und Papier-Zähler erhalten', nach == vor)
    p.js(ZU); time.sleep(2.5); f = p.js(FENSTER); ok(f'{name}: Umzugshinweis {"erscheint" if u else "erscheint nicht"} ({f})', ('sheet' in f) == u); bild(f'{name}-danach')
    if u:
        print('  ', p.js("$('#sheet').innerText")); l = p.js('U.playLink()'); print('  Link', l)
        ok(f'{name}: Play-Link', bool(re.fullmatch(r'https://play\.google\.com/apps/internaltest/(\d{19}|PLAYLINK)', l)))
        ok(f'{name}: Erinnerung geplant', A + '.UMZUG' in sh('dumpsys alarm'))
        p.js("$('#mvSent').click()"); ok(f'{name}: Adresse geschickt merkt sich', p.js('U.moveSent()') is True)
    ok(f'{name}: Selbst-Update {"da" if u else "weg"}', bool(p.js('!!U')) == u)
    p.js(ZU + ";show('set')"); time.sleep(1); t = p.js("$('#settings').innerText")
    ok(f'{name}: Einstellungen passen', all((x in t) == u for x in ('Apps installieren', 'Benachrichtigungen', 'Nach dem Update automatisch', 'Umzug in den Play Store', 'Jetzt nach Updates suchen')) and ('Über Google Play' in t) != u and ('lokalen Netzwerk' in t) == (sdk >= 37))
    bild(f'{name}-rechte'); p.js("[...document.querySelectorAll('.sec-t')].find(e=>e.textContent=='Updates').scrollIntoView()"); time.sleep(1); bild(f'{name}-einstellungen')
    p.js("openSheet('Datenschutz',PRIVACY)"); time.sleep(1); bild(f'{name}-datenschutz'); ok(f'{name}: Datenschutztext passt', ('GitHub' in p.js("$('#sheet').innerText")) == u); p.js(ZU + ";show('bild')")
    ok(f'{name}: Foto öffnen', foto(p))
    if sdk < 37 or not erster:
        ok(f'{name}: gemerkter Drucker verbindet sich von selbst', p.warte('conn.open', 15))
    else:
        ok(f'{name}: ohne Erlaubnis nicht verbunden', not p.js('conn.open')); verbinden(p); frage = tippen("Allow|Zulassen|Erlauben"); ok(f'{name}: fragt nach dem lokalen Netzwerk und verbindet danach', frage and (ergebnis(p) or {}).get('ok') is True)
    ok(f'{name}: druckt', drucken(p)); bild(f'{name}-gedruckt'); p.js("paper.left=33;savePaper();$('#sheet').hidden=true;$('#saveBtn').click();1"); time.sleep(4)
    global bilder; bilder += 1; ok(f'{name}: altes und neues Bild in der Galerie', galerie() == bilder); p.ws.close()
    if u: p = start(); time.sleep(3); ok(f'{name}: zweiter Start ohne Hinweis', p.js(FENSTER) == ''); p.ws.close()

def protokoll(art, wert, tb):
    print(''.join(__import__('traceback').format_exception(art, wert, tb))); print('\n'.join([l for l in sh('logcat -d').splitlines() if re.search(A + '|FATAL', l)][-60:]))
sys.excepthook = protokoll
sh('logcat -c')
if weg == 'ueber-direkt':
    install('direkt'); pruefe('direkt', True); install('play'); pruefe('play', False, erster=False)
else:
    install('play'); pruefe('play', False)
r = sh(f'dumpsys package {A}').split('requested permissions:')[1].split('User 0')[0]
ok('play: keine Update-Berechtigungen', not re.search('REQUEST_INSTALL|SYSTEM_ALERT|POST_NOTIFICATIONS|BOOT_COMPLETED', r))
abst = [l for l in sh('logcat -d').splitlines() if 'FATAL EXCEPTION' in l or (A in l and 'AndroidRuntime' in l)]
ok('keine Abstürze', not abst); print('\n'.join(abst[:20]))
print('ERGEBNIS', 'alles in Ordnung' if not fehler else f'{len(fehler)} Fehler: ' + '; '.join(fehler)); sys.exit(bool(fehler))
