# Preaching Nuggets — Play Store listing pack

Ready to paste when the developer account is opened. Nothing here is submitted yet.

## App details
- App name: **Preaching Nuggets**
- Package: `com.bestieconnect.preachingnuggets`
- Category: Tools (or Lifestyle)
- Contact email: ufuoma@bestieconnect.com
- Website: https://ufuomaidiasirue.github.io/preaching-nuggets/
- Privacy policy URL: https://ufuomaidiasirue.github.io/preaching-nuggets/privacy.html
- Icon: `play-icon-512.png` (512×512)
- Feature graphic: `play-feature-graphic-1024x500.png` (1024×500)
- Screenshots: still needed — take 4–8 on a real phone (live screen, nuggets,
  choir search, post approve, library). Minimum 2, phone size.

## Short description (80 chars max)
Hear preaching live, jot words, release nuggets, name the choir song.

## Full description
Preaching Nuggets is the church media helper that listens with you.

Put the phone near the speaker, plug in line-in or a mixer, or use the phone
microphone. Tap Start listening: the words jot themselves down live, big and
clear, and strong lines — nuggets — release by themselves while the preaching
is still going on, with Bible references tagged.

When the choir sings, switch to Choir mode. Sung lines collect and search the
song by themselves, showing the likely song name and singer.

After the service you have the recording, the full words, a summary, and
ready nuggets. Pick one, get a caption and picture card, tick approve, then
share to Facebook, Instagram, X, WhatsApp, LinkedIn or TikTok. Nothing posts
by itself — you approve every post.

Features
- Live preaching and choir listening, phone mic / line-in / USB / Bluetooth
- Live voice-to-text (English-Nigeria, Yorùbá, Hausa, Igbo, French)
- Nuggets released live with scores and Bible references
- Choir song identification from a lyric line
- Record the message; upload old audio/video
- Caption + picture card maker, approve before sharing
- Message library and service notes on your phone
- Recordings stay on your phone

## Data safety answers (Play Console form)
- Data collected: **None** by the developer. Recordings, transcripts and
  library stay on the device; there is no developer server.
- Data shared: lyric line text is sent to public music catalogues
  (LRCLIB / MusicBrainz) only when searching for a song. Live speech
  recognition audio is processed by the phone's speech service provider
  (e.g. Google) under their policy.
- Permissions: Microphone (live listening/recording), Internet (song search
  and speech service).
- Data encrypted in transit: Yes (HTTPS for song search).
- Users can delete data: Yes — delete recordings in the library, clear app
  storage, or uninstall.

## Release checklist for the owner
1. Open Google Play developer account (one-time $25) — owner does this.
2. Create the upload keystore (see README) and keep it + passwords safe.
   Losing it means losing the ability to update the app.
3. Build release AAB: `bash build-aab.sh` with PN_KEYSTORE env set
   (or Android Studio > Generate Signed App Bundle).
4. Play Console: create app, paste listing above, upload icon + feature
   graphic + phone screenshots, privacy URL, data safety answers.
5. Upload AAB to Internal testing first, install on your phone from Play,
   test live in a real service, then promote to Production.
6. Note: new personal developer accounts may need 12 testers for 14 days
   before production access (Google rule) — plan testers early.
