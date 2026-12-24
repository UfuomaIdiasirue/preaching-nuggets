#!/usr/bin/env bash
# Manual APK build without Gradle (lightweight, no AndroidX).
# Needs: JDK 17 + Android SDK build-tools 34 + platform android-34.
# Env: JAVA_HOME, ANDROID_SDK_ROOT (or ANDROID_HOME). Optional signing env:
#   PN_KEYSTORE, PN_KEYSTORE_PASSWORD, PN_KEY_ALIAS, PN_KEY_PASSWORD
# Without PN_KEYSTORE a local debug key is generated (test installs only,
# NOT for Play Store upload).
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_SDK_ROOT}}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
OUT=build/manual
rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/res"

echo "== compile resources =="
# aapt2 manual link needs package attr (Gradle uses namespace instead)
sed 's|<manifest |<manifest package="com.bestieconnect.preachingnuggets" |' \
  app/src/main/AndroidManifest.xml > "$OUT/AndroidManifest.xml"
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$JAR" \
  --manifest "$OUT/AndroidManifest.xml" \
  --version-code 1 --version-name 1.0 --min-sdk-version 26 --target-sdk-version 34 \
  --rename-manifest-package com.bestieconnect.preachingnuggets \
  --rename-instrumentation-target-package com.bestieconnect.preachingnuggets \
  --java "$OUT/gen" "$OUT/res.zip"

echo "== compile java =="
find app/src/main/java -name '*.java' > "$OUT/sources.txt"
"$JAVAC" -encoding UTF-8 -source 17 -target 17 -cp "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"

echo "== dex =="
"$BT/d8" --release --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

echo "== package =="
cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex && cd - >/dev/null
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ -n "${PN_KEYSTORE:-}" ]; then
  KS="$PN_KEYSTORE"; KSP="$PN_KEYSTORE_PASSWORD"; ALIAS="${PN_KEY_ALIAS:-upload}"; KP="$PN_KEY_PASSWORD"
  FINAL="preaching-nuggets-release.apk"
else
  KS="$OUT/debug.keystore"; KSP="android"; ALIAS="androiddebugkey"; KP="android"
  if [ ! -f "$KS" ]; then
    "$KEYTOOL" -genkeypair -keystore "$KS" -storepass "$KSP" -keypass "$KP" \
      -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=Preaching Nuggets Debug,O=BestieConnect,C=NG" >/dev/null 2>&1
  fi
  FINAL="preaching-nuggets-debug.apk"
  echo "NOTE: debug-signed test APK. Set PN_KEYSTORE env for a release-signed build."
fi

"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KSP" --key-pass "pass:$KP" \
  --ks-key-alias "$ALIAS" --out "$FINAL" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$FINAL" > "$OUT/verify.txt"; head -5 "$OUT/verify.txt"
"$BT/aapt2" dump badging "$FINAL" > "$OUT/badging.txt"; head -8 "$OUT/badging.txt"
ls -lh "$FINAL"
echo "APK_DONE $FINAL"
