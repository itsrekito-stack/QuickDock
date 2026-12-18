#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-../sdk}"
B="${BUILD_TOOLS:-$SDK/android-15}"
J="$SDK/android-35/android.jar"
[ -f "$J" ] || J="$SDK/platforms/android-35/android.jar"
rm -rf out/classes
mkdir -p out/classes
java -jar "$SDK/ecj.jar" -8 -proc:none -nowarn -bootclasspath "$J:$B/core-lambda-stubs.jar" -d out/classes src/*.java
"$B/d8" --min-api 30 --lib "$J" --output out out/classes/dev/quickdock/island/*.class
"$B/aapt2" compile --dir res -o out/res.zip
package="${QUICKDOCK_PACKAGE:-dev.quickdock.island}"
"$B/aapt2" link -I "$J" --manifest AndroidManifest.xml --rename-manifest-package "$package" -o out/raw.apk out/res.zip
(cd out && zip -q raw.apk classes.dex)
"$B/zipalign" -f 4 out/raw.apk out/aligned.apk
key="${QUICKDOCK_KEYSTORE:-preview.jks}"
output="${QUICKDOCK_OUTPUT:-QuickDock.apk}"
export QUICKDOCK_STOREPASS="${QUICKDOCK_STOREPASS:-android}"
export QUICKDOCK_KEYPASS="${QUICKDOCK_KEYPASS:-$QUICKDOCK_STOREPASS}"
alias="${QUICKDOCK_KEY_ALIAS:-dock}"
if [ ! -f "$key" ]; then
 if [ -n "${QUICKDOCK_KEYSTORE:-}" ]; then echo "Missing configured signing key" >&2; exit 1; fi
 keytool -genkeypair -keystore "$key" -storepass android -alias dock -keyalg RSA -keysize 2048 -validity 10000 -dname CN=QuickDock
fi
"$B/apksigner" sign --ks "$key" --ks-key-alias "$alias" --ks-pass env:QUICKDOCK_STOREPASS --key-pass env:QUICKDOCK_KEYPASS --out "$output" out/aligned.apk
"$B/apksigner" verify --verbose "$output"
