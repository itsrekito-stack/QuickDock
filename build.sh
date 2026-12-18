#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-../sdk}"
B="${BUILD_TOOLS:-$SDK/android-15}"
J="$SDK/android-35/android.jar"
[ -f "$J" ] || J="$SDK/platforms/android-35/android.jar"
mkdir -p out/classes
java -jar "$SDK/ecj.jar" -8 -proc:none -nowarn -bootclasspath "$J:$B/core-lambda-stubs.jar" -d out/classes src/*.java
"$B/d8" --min-api 30 --lib "$J" --output out out/classes/dev/quickdock/island/*.class
"$B/aapt2" compile --dir res -o out/res.zip
"$B/aapt2" link -I "$J" --manifest AndroidManifest.xml -o out/raw.apk out/res.zip
(cd out && zip -q raw.apk classes.dex)
"$B/zipalign" -f 4 out/raw.apk out/aligned.apk
if [ ! -f preview.jks ]; then keytool -genkeypair -keystore preview.jks -storepass android -alias dock -keyalg RSA -keysize 2048 -validity 10000 -dname CN=QuickDock; fi
"$B/apksigner" sign --ks preview.jks --ks-pass pass:android --out QuickDock.apk out/aligned.apk
"$B/apksigner" verify --verbose QuickDock.apk
