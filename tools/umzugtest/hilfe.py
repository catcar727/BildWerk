"""Gemeinsames für die Emulator-Skripte: adb, WebView-Anschluss, nachgebauter Drucker."""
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

def protokollbilder(breite=330, einzeln=False):
    """Schreibt die Bildschirmfotos als base64 ins Protokoll, damit sie sich ohne Artefakt ansehen lassen."""
    import base64, glob, io
    b = sorted(glob.glob(OUT + '/*.png'))
    if einzeln:
        for f in b: print('BILD', os.path.basename(f), base64.b64encode(open(f, 'rb').read()).decode(), flush=True)
        return
    i = [Image.open(f).convert('RGB') for f in b]; i = [x.resize((breite, x.height * breite // x.width)) for x in i]
    g = Image.new('RGB', (breite * len(i), max(x.height for x in i)))
    for n, x in enumerate(i): g.paste(x, (n * breite, 0))
    o = io.BytesIO(); g.save(o, 'JPEG', quality=70); print('BILD alle.jpg', base64.b64encode(o.getvalue()).decode(), flush=True)
