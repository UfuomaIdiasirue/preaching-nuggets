# Preaching Nuggets — Android app

Native Android app (Java, no heavy frameworks, ~37 KB APK). Same product as the
website, built for phone in church.

## What it does
- **Preaching / Choir mode** big toggle.
- **Audio input picker** — phone mic, wired headset, USB, Bluetooth, line-in
  (Find inputs lists what is plugged in). Recording uses your pick.
- **Start listening / Pause / Stop**, timer, screen kept awake while live.
- **Voice-to-text live** in big words (Android speech service; English-Nigeria,
  Yorùbá, Hausa, Igbo, French). Auto-restarts when the service pauses.
- **Nuggets release live** with score + Bible references while preaching goes on.
  Summary builds as words come in.
- **Choir mode** — sung lines collect and search the song (LRCLIB, then
  MusicBrainz). Song names and singers only, never full copyrighted lyrics.
- **Record** (AAC .m4a on the phone) and **upload** old audio/video.
- **Post + picture card** (4 styles, platform captions, X capped at 280).
  **Approve tick unlocks share / copy / save picture; editing locks them again.
  Nothing posts by itself.**
- **Message library** on the phone: play, delete. Draft autosaves.

Honest limits: uploaded audio is not auto-transcribed yet (needs a transcription
service later). Live writing quality depends on the phone speech service, internet
and how clear the mic / line-in feed is. Test before service. On some phones the
speech service and recorder share the mic well; if recording is silent on your
phone, live words still work — tell us the phone model.

## Build
Option A — Android Studio / Gradle (canonical):
open this `android/` folder in Android Studio, let it sync, then
Build > Generate Signed App Bundle. Or with Gradle installed:
`gradle bundleRelease` (set signing env vars below first).

Option B — lightweight manual scripts (no Gradle):
needs JDK 17 + Android SDK build-tools 34 + platform android-34 (+ bundletool
jar for AAB).

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK_ROOT=/path/to/android-sdk
bash build-apk.sh                      # test APK (debug-signed if no keystore env)
export BUNDLETOOL_JAR=/path/to/bundletool-all.jar
bash build-aab.sh                      # Play bundle (debug-signed if no keystore env)
```

Release signing (owner's upload key — never commit it):
```bash
export PN_KEYSTORE=/safe/path/upload-keystore.jks
export PN_KEYSTORE_PASSWORD=... PN_KEY_ALIAS=upload PN_KEY_PASSWORD=...
bash build-aab.sh   # -> preaching-nuggets-release.aab
```

Create the upload key once (owner keeps the file + passwords safe):
```bash
keytool -genkeypair -keystore upload-keystore.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

## Test
Logic test on desktop:
```bash
javac -encoding UTF-8 -d /tmp/pntest \
  app/src/main/java/com/bestieconnect/preachingnuggets/Nuggets.java \
  app/src/test/java/com/bestieconnect/preachingnuggets/NuggetsTest.java
java -cp /tmp/pntest com.bestieconnect.preachingnuggets.NuggetsTest
```
On a real phone before service: plug in, Find inputs, pick input,
Start listening, speak/sing one line, watch words + nugget appear, Stop,
play the recording from the library.

Package: `com.bestieconnect.preachingnuggets` · versionCode 1 · versionName 1.0
· minSdk 26 · targetSdk 34.
Play Store listing pack: see `PLAY_STORE.md`.
