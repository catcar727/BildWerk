#!/bin/bash
# Baut bildwerk.jar: gemeinsamer Rahmen-/Druckercode aus dem Android-Projekt + Desktop-Teile
set -e
cd "$(dirname "$0")"
APP=/home/claude/bildwerk
VER=${1:-1.0}; CODE=${2:-1}
rm -rf build && mkdir -p build/cls build/res/web build/src/de/hitzler/bildwerk
cp -r src/* build/src/
for f in Rahmen Weihnacht Schriften TextEbene Wetter PrinterLink Texte; do cp $APP/src/de/hitzler/bildwerk/$f.java build/src/de/hitzler/bildwerk/; done
javac -encoding UTF-8 -nowarn --release 21 -cp /home/claude/test/cls -d build/cls $(find build/src -name '*.java') 2>&1 | grep -v "Picked up\|^Note" || true
cp -r /home/claude/test/cls/org build/cls/
cp -r $APP/assets/* build/res/web/
cp web/* build/res/web/
echo "$VER $CODE" > build/res/web/version.txt
printf 'Main-Class: de.hitzler.bildwerk.Main\n' > build/manifest.txt
(cd build && jar cfm bildwerk.jar manifest.txt -C cls . -C res .)
ls -la build/bildwerk.jar
