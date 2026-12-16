#!/bin/sh
set -eu
MIN_SDK=26
TARGET_SDK=35
if [ -z "${ANDROID_HOME:-}" ]; then
    ANDROID_HOME="$HOME/android-sdk"
fi
ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
VERSION_CODE=7
VERSION_NAME=1.0
rm -rf build && mkdir -p build/classes build/dex build/gen
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A assets --java build/gen --min-sdk-version "$MIN_SDK" --target-sdk-version "$TARGET_SDK" --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" -o build/base.apk build/res.zip
find src build/gen -name '*.java' > build/sources.txt
javac -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -Xlint:-options -d build/classes @build/sources.txt
jar cf build/classes.jar -C build/classes .
d8 --min-api "$MIN_SDK" --lib "$ANDROID_JAR" --output build/dex build/classes.jar
cp build/base.apk build/unsigned.apk
for dex in build/dex/classes*.dex; do
    jar --update --file build/unsigned.apk -C build/dex "$(basename "$dex")"
done

# --- التوقيع: Release بمفتاح شيعتي PDF نفسه إن وُجد، وإلا Debug ---
REL_DIR="$HOME/.android/release-keys/shiati-baqiralisistani"
KS="$HOME/.android/debug.keystore"
KEY_ALIAS="androiddebugkey"
export KS_PASS="android"
mkdir -p "$(dirname "$KS")"
if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
if [ -f "$REL_DIR/shiati-baqiralisistani-release.p12" ] && [ -f "$REL_DIR/keystore.properties" ]; then
    KS="$REL_DIR/shiati-baqiralisistani-release.p12"
    KS_PASS=$(grep '^storePassword=' "$REL_DIR/keystore.properties" | head -1 | cut -d= -f2-)
    KEY_ALIAS=$(grep '^keyAlias=' "$REL_DIR/keystore.properties" | head -1 | cut -d= -f2-)
    echo "Signing with RELEASE key (alias $KEY_ALIAS)"
else
    echo "Signing with DEBUG key (no release keys found)"
fi
apksigner sign --ks "$KS" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "build/com.shiati.baqiralisistani.apk" build/unsigned.apk
apksigner verify "build/com.shiati.baqiralisistani.apk" && echo "BUILD OK: build/com.shiati.baqiralisistani.apk"
