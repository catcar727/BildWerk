#!/usr/bin/env python3
"""Nimmt die fünf Store-Bilder der Play-Fassung im Emulator auf (1080 x 2160). Aufruf: bilder.py <apk>"""
import os, re, subprocess, sys, time
W = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, W + '/../umzugtest')
from hilfe import *
drucker.starten()
adb('root'); time.sleep(3); adb('wait-for-device')
sh('wm size 1080x2160'); sh('wm density 420'); sh('settings put global sysui_demo_allowed 1'); sh('settings put secure navigation_mode 2')
subprocess.run([sys.executable, W + '/fotos.py', 'fotos']); sh('mkdir -p /sdcard/Pictures')
for f in ('abend', 'tag', 'winter'): adb('push', f'fotos/{f}.jpg', f'/sdcard/Pictures/{f}.jpg'); sh(f'am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/{f}.jpg')
sh('content call --uri content://media --method scan_volume --arg external_primary'); time.sleep(3)
print(adb('install', '-r', '-g', sys.argv[1])); p = start(); p.js("LS.set('setupDone',true);newsFirst=false;$('#news').hidden=true;LS.set('newsSeen',VER);cfg.bubble=false;saveCfg();1")
for c in ('enter', 'clock -e hhmm 1000', 'battery -e level 100 -e plugged false', 'network -e wifi show -e level 4 -e mobile hide', 'notifications -e visible false'): sh('am broadcast -a com.android.systemui.demo -e command ' + c)
p.js("N.connectHost('10.0.2.2',5556)"); print('verbunden', p.warte('conn.open', 20))
def foto(n):
    i = re.search(r'_id=(\d+)', sh(f'content query --uri content://media/external/images/media --projection _id:_display_name --where "_display_name=\'{n}.jpg\'"')).group(1)
    p.js('window.photoDa=false;(()=>{const f=window.onPhoto;window.onPhoto=o=>{window.onPhoto=f;f(o);window.photoDa=true}})();1')
    sh(f'su shell am start -W -n {A}/.MainActivity -a android.intent.action.VIEW -t image/jpeg -d content://media/external/images/media/{i} --grant-read-uri-permission'); print(n, p.warte('window.photoDa', 20))
def rahmen(name, kat, text):
    print(name, p.js(f"(()=>{{const f=FRAMES.find(f=>f.n=='{name}'&&f.c=='{kat}');S.kind=f.k;S.cat=CATS.indexOf('{kat}');S.text='{text}';S.edited=true;S.cx=S.cy=.5;renderAll();renderThumbs(true);return f.k}})()"))
def auf(n, schritt): p.js(f'setStep({schritt});1'); time.sleep(4); bild(f'screenshot-{n}')
foto('abend'); rahmen('Polaroid', 'Polaroid', 'Abend am See'); auf(1, 3)
foto('winter'); rahmen('Winterzauber · rundum', 'Weihnachten', 'Frohe Weihnachten'); auf(2, 3)
foto('tag'); rahmen('Ohne Rahmen', 'Klassisch', '')
p.js("S.layers=[{text:'Urlaub 2026',font:FONTS.findIndex(f=>/pacifico/.test(f[1])),color:4294967295,effect:1,size:13,x:.5,y:.16,rot:-4},{text:'Berge & See',font:FONTS.findIndex(f=>/caveat/.test(f[1])),color:4294967295,effect:1,size:8,x:.5,y:.86,rot:0}];renderAll();1"); auf(3, 4)
p.js('S.layers=[];1'); rahmen('WetterWerk', 'Wetter', ''); p.js("N.setWeather(47.56,10.75,'2026-07-18T14:00','Füssen');1"); time.sleep(8); p.js('S.text=N.defaultText(S.kind);S.edited=false;renderAll();1'); auf(4, 3)
foto('abend'); rahmen('Passepartout', 'Elegant', ''); p.js('paper.pack=36;paper.left=28;savePaper();S.copies=2;renderPrint();1'); auf(5, 5)
protokollbilder(einzeln=True)
