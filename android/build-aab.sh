#!/usr/bin/env bash
# Manual AAB build (Play Store bundle) without Gradle.
# Needs JDK 17, Android SDK build-tools 34 + platform 34, bundletool jar.
# Env: JAVA_HOME, ANDROID_SDK_ROOT, BUNDLETOOL_JAR.
# Signing: PN_KEYSTORE/PN_KEYSTORE_PASSWORD/PN_KEY_ALIAS/PN_KEY_PASSWORD for
# the owner's upload key; otherwise a local debug key (structure test only,
# Play will reject it — re-sign with the upload key before upload).
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_SDK_ROOT}}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
JARSIGNER="${JAVA_HOME:+$JAVA_HOME/bin/}jarsigner"
BUNDLETOOL="${BUNDLETOOL_JAR:?Set BUNDLETOOL_JAR to bundletool-all jar path}"
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
OUT=build/aab
rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/module/base/dex" "$OUT/module/base/manifest"

sed 's|<manifest |<manifest package="com.bestieconnect.preachingnuggets" |' \
  app/src/main/AndroidManifest.xml > "$OUT/AndroidManifest.xml"

echo "== proto resources =="
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link --proto-format -o "$OUT/base.apk" -I "$JAR" \
  --manifest "$OUT/AndroidManifest.xml" \
  --version-code 1 --version-name 1.0 --min-sdk-version 26 --target-sdk-version 34 \
  "$OUT/res.zip"
(cd "$OUT" && python3 -c "import zipfile;zipfile.ZipFile('base.apk').extractall('proto')")
cp "$OUT/proto/AndroidManifest.xml" "$OUT/module/base/manifest/AndroidManifest.xml"
cp "$OUT/proto/resources.pb" "$OUT/module/base/resources.pb"
cp -r "$OUT/proto/res" "$OUT/module/base/res"

echo "== compile + dex =="
find app/src/main/java -name '*.java' > "$OUT/sources.txt"
"$JAVAC" -encoding UTF-8 -source 17 -target 17 -cp "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --release --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cp "$OUT/dex/classes.dex" "$OUT/module/base/dex/classes.dex"

echo "== bundle =="
(cd "$OUT/module/base" && zip -qr ../base.zip .)
"$JAVA" -jar "$BUNDLETOOL" build-bundle --modules="$OUT/module/base.zip" --output="$OUT/unsigned.aab"

if [ -n "${PN_KEYSTORE:-}" ]; then
  KS="$PN_KEYSTORE"; KSP="$PN_KEYSTORE_PASSWORD"; ALIAS="${PN_KEY_ALIAS:-upload}"; KP="$PN_KEY_PASSWORD"
  FINAL="preaching-nuggets-release.aab"
else
  KS="$OUT/debug.keystore"; KSP="android"; ALIAS="androiddebugkey"; KP="android"
  "$KEYTOOL" -genkeypair -keystore "$KS" -storepass "$KSP" -keypass "$KP" \
    -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Preaching Nuggets Debug,O=BestieConnect,C=NG" >/dev/null 2>&1
  FINAL="preaching-nuggets-debug.aab"
  echo "NOTE: debug-signed AAB for structure testing. Re-sign with upload key for Play."
fi
cp "$OUT/unsigned.aab" "$FINAL"
"$JARSIGNER" -keystore "$KS" -storepass "$KSP" -keypass "$KP" "$FINAL" "$ALIAS" >/dev/null
"$JAVA" -jar "$BUNDLETOOL" validate --bundle="$FINAL"
ls -lh "$FINAL"
echo "AAB_DONE $FINAL"
