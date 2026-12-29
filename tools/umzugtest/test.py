#!/usr/bin/env python3
"""Prüft im Emulator den Umstieg 1.19 (GitHub) -> Direkt 1.20 -> Play bzw. 1.19 -> Play samt Druck auf einen nachgebauten Drucker (drucker.py).
Aufruf: test.py ueber-direkt|direkt-play   (apks/: alt.apk, direkt.apk, play.apk)"""
import json, os, re, subprocess, sys, time
from PIL import Image
from hilfe import *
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
    sh(f'su shell am start -W -n {A}/.MainActivity -a android.intent.action.VIEW -t image/jpeg -d content://media/external/images/media/{i} --grant-read-uri-permission')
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
def protokoll(art, wert, tb):
    print(''.join(__import__('traceback').format_exception(art, wert, tb))); print('\n'.join([l for l in sh('logcat -d').splitlines() if re.search(A + '|FATAL', l)][-60:]))
sys.excepthook = protokoll
# 1.19 stürzt unter Android 10 beim Start immer ab (in 1.20 behoben). Dort deshalb 1.20 in 1.19 einspielen und die Beispieldaten danach setzen.
install('alt'); print(version()); KAPUTT = sdk < 30
if KAPUTT: sh(f'am start -W -n {A}/.MainActivity'); time.sleep(6); ok('1.19 stürzt wie bekannt ab', 'FATAL EXCEPTION' in sh('logcat -d')); install('direkt' if sys.argv[1] == 'ueber-direkt' else 'play')
p = start(); p.ws.close(); time.sleep(12); p = start()  # zweimal: Kurz nach dem ersten Hochfahren ändert Android 14 die Konfiguration und baut die Seite neu auf
p.js(ZU + ";LS.set('setupDone',true)")
p.js("""LS.set('ip','10.0.2.2');paper.pack=50;paper.left=33;savePaper();cfg.bubble=false;cfg.autoUpdate=false;saveCfg();setFrameColor(4281558681);
 (()=>{const f=FRAMES.find(f=>f.t&&f.c=='Polaroid');S.kind=f.k;LS.set('kind',f.k);S.text='Urlaub äöü';S.edited=true;LS.set('capText',S.text);S.capScale=1.4;LS.set('capScale',1.4);LS.set('col',{id:COL.id,gap:COL.gap,gapColor:COL.gapColor})})();1""")
ok('vorher: Foto öffnen', foto(p)); verbinden(p); r = ergebnis(p); print('  1.19 WLAN:', r)
if sdk < 37: ok('vorher: verbindet mit dem Drucker', r and r['ok']); ok('vorher: druckt', drucken(p)); p.js("paper.left=33;savePaper();1")
p.js("$('#sheet').hidden=true;$('#saveBtn').click();1"); time.sleep(5); bilder = galerie(); ok('vorher: Bild in der Galerie gespeichert', bilder == 1)
bild('1-alt'); vor = json.loads(p.js(STAND)); print('vorher', vor); p.ws.close()

def pruefe(name, u, erster=True):
    p = start(); print(name, version())
    if erster:
        KAPUTT or ok(f'{name}: Fenster nach Start = Neuigkeiten', p.js(FENSTER) == 'news'); bild(f'{name}-neuigkeiten'); t = p.js("$('#newsTrack').innerText"); print('  ', t)
        KAPUTT or ok(f'{name}: richtige Neuigkeiten', ('zieht um' in t) == u and ('kommt ab jetzt über Google Play' in t) != u)
    nach = json.loads(p.js(STAND)); print('nachher', nach); ok(f'{name}: Einstellungen, Rahmen und Papier-Zähler erhalten', nach == vor)
    p.warte("!$('#splash')", 10)
    if not KAPUTT: p.js(ZU)  # sonst waren die Neuigkeiten schon zu und der Hinweis ist von selbst da
    time.sleep(2.5); f = p.js(FENSTER); ok(f'{name}: Umzugshinweis {"erscheint" if u else "erscheint nicht"} ({f})', ('sheet' in f) == u); bild(f'{name}-danach')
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

sh('logcat -c')
if weg == 'ueber-direkt':
    install('direkt'); pruefe('direkt', True); install('play'); pruefe('play', False, erster=False)
else:
    install('play'); pruefe('play', False)
r = sh(f'dumpsys package {A}').split('requested permissions:')[1].split('User 0')[0]
ok('play: keine Update-Berechtigungen', not re.search('REQUEST_INSTALL|SYSTEM_ALERT|POST_NOTIFICATIONS|BOOT_COMPLETED', r))
abst = [l for l in sh('logcat -d').splitlines() if 'FATAL EXCEPTION' in l or (A in l and 'AndroidRuntime' in l)]
ok('keine Abstürze', not abst); print('\n'.join(abst[:20]))
if fehler: print('\n'.join([l for l in sh('logcat -b events -d').splitlines() if A in l and re.search('relaunch|destroy|kill|died|crash|anr', l)][-25:]))
print('ERGEBNIS', 'alles in Ordnung' if not fehler else f'{len(fehler)} Fehler: ' + '; '.join(fehler)); protokollbilder(); sys.exit(bool(fehler))
