#!/bin/bash
# Baut bildwerk-<ver>-windows.exe: Kern-JAR + Windows-Java-Laufzeit eingebettet in den Go-Starter
set -e
VER=${1:-1.0}; CODE=${2:-1}
W=/home/claude/win
$W/core/build-core.sh $VER $CODE >/dev/null 2>&1
ls -la $W/core/build/bildwerk.jar | awk '{print "JAR", $5}'
python3 - <<PY
import zipfile, os
rt='/home/claude/win/jw/jdk4py/java-runtime'
with zipfile.ZipFile('/home/claude/win/launcher/payload.zip','w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for root,_,files in os.walk(rt):
        for f in files:
            full=os.path.join(root,f); z.write(full,'runtime/'+os.path.relpath(full,rt).replace(os.sep,'/'))
    z.write('/home/claude/win/core/build/bildwerk.jar','bildwerk.jar')
print('payload', os.path.getsize('/home/claude/win/launcher/payload.zip')//1048576, 'MB')
PY
cd $W/launcher
GOOS=windows GOARCH=amd64 CGO_ENABLED=0 GOFLAGS=-mod=mod go build -trimpath -ldflags="-H windowsgui -s -w -X main.version=$VER" -o $W/bildwerk-$VER-windows.exe .
ls -la $W/bildwerk-$VER-windows.exe
