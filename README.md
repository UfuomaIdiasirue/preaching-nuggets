# Preaching Nuggets — Live Church Media

Separate church media software, live first. Phone or laptop, any device.

## Live screen (the core)
- **Preaching / Choir mode** big toggle.
- **Audio input picker** — microphone, line-in, mixer or USB input (`Find inputs` lists devices). Recording and the sound-level meter use the picked input. Live writing uses the browser mic, so set the same input as default in Chrome / phone settings if words do not match.
- **Start listening / Pause / Stop** big buttons, timer, live sound level, screen kept awake while live, big-screen button.
- **Voice-to-text live** (Chrome, internet, clear audio; language picker incl. English-Nigeria, Yorùbá, Hausa, Igbo). Auto-restarts when Chrome pauses recognition.
- **Nuggets release live** — strong lines appear by themselves with time and score while preaching is still going on. Summary builds as words come in.
- **Choir mode** — sung lines collect and search the song by themselves (lyric catalogue, then MusicBrainz, then Google / YouTube / Genius / Hymnary / CCLI links). Song names and singers only, never full copyrighted lyrics.

## After / around the service
- Upload old audio/video (drag and drop too), paste or upload transcript text, try sample words.
- Nuggets with Bible references, summary, clip ideas, downloadable service notes.
- Post and picture card (4 styles, platform captions). **Approve tick unlocks share / copy / picture; editing locks them again. Nothing posts by itself.**
- Message library and draft autosave on this device (IndexedDB / localStorage), searchable.

## Honest limits
- Uploaded audio/video is **not auto-transcribed yet**; that needs a transcription service later. Live Chrome writing and paste work now.
- Live writing quality depends on browser, internet, and how clear the mic / line-in feed is. Test before service.
- Library is per-device, not synced. Clip time marks are estimates unless recording duration is known.

## Test
`node test.mjs` — pure-logic tests (nugget scoring, live release, verses, captions, choir ranking without lyrics).

## Deploy
GitHub Pages from this repo root (`index.html`). Repo: `preaching-nuggets` (separate from Lead Agent).
Live: https://ufuomaidiasirue.github.io/preaching-nuggets/
