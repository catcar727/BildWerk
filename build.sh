#!/bin/bash
# Baut BildWerk ohne Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner
set -e
cd "$(dirname "$0")"
BT=/opt/sdk/android-16
AJ=/opt/sdk/android-37.0/android.jar
VER=$(grep -o 'versionName="[^"]*"' AndroidManifest.xml | cut -d'"' -f2)
rm -rf out && mkdir -p out/gen out/classes out/dex
$BT/aapt2 compile --dir res -o out/res.zip
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --java out/gen -A assets \
  --min-sdk-version 29 --target-sdk-version 37 --auto-add-overlay out/res.zip
javac -encoding UTF-8 -nowarn -Xlint:-options -source 17 -target 17 -XDstringConcat=inline -cp $AJ -d out/classes \
  $(find src out/gen -name '*.java')
$BT/d8 --release --min-api 29 --lib $AJ --output out/dex $(find out/classes -name '*.class')
cp out/base.apk out/unsigned.apk
(cd out && zip -qj unsigned.apk dex/classes.dex)
$BT/zipalign -f -p 4 out/unsigned.apk out/aligned.apk
if [ ! -f /home/claude/keys/bildwerk.jks ]; then
  mkdir -p /home/claude/keys
  keytool -genkeypair -keystore /home/claude/keys/bildwerk.jks -storepass bildwerk -keypass bildwerk -alias bildwerk \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Christian Hitzler, O=Werk-Apps, C=DE"
fi
$BT/apksigner sign --ks /home/claude/keys/bildwerk.jks --ks-pass pass:bildwerk --key-pass pass:bildwerk \
  --out out/bildwerk-$VER-release.apk out/aligned.apk
echo "OK out/bildwerk-$VER-release.apk"
