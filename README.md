# RnBStar

Mobile-first Bandcamp-style free R&B music streaming, local playback, and lossless FLAC download platform styled with the **1K Theme**.

## Web App Features
- **Online + Local Music Playback:** Stream published lossless FLAC tracks from RnBStar and play local audio files directly with a full-width inline **Search** & **Shuffle** bar.
- **Home Feed Spotlights (Poll, Notes, Promos & Videos):** Display **Music Video Vote** polls alongside admin-managed **Notes**, **Promotions**, **Announcements**, and **YouTube / External Videos** right at the top of the home feed (with optional pinning and auto-expiry).
- **1-Tap Music Video Vote:** Compact two-option poll card at the top of the Music feed — signed-in listeners tap once to vote and check back to see the winner.
- **Curated Playlists:** **`Playlists`** page under **Browse** featuring the 11 YT Creator mood playlists (`For moving on`, `Asking Forgiveness`, `When You Feel Lonely`, `When You Feel Sad`, `When Someone Dies`, `When You Feel Heartbroken`, `When You Have Doubts`, `Late-Night R&B`, `Forever Love / Dedication`, `Toxic / Savage R&B`, `Love & Romance`).
- **Shareable Lyric Card:** Tap 1–6 lyric lines in Now Playing (or tap **Share Card** on Release Detail) to generate a dark 1K Theme 9:16 card with the bottom-left **`RnBStar.`** logo box ready for WhatsApp Status or Instagram Stories.
- **100% Free Lossless FLAC Downloads:** No cover art uploads, carts, pricing, or checkout flows — releases display lyrics previews directly and download in lossless **FLAC** only (logged to **Downloads**).
- **Simple Navigation:** **`Music`**, **`Playlists`**, **`Downloads`**, and **`Contact`** in the slide-out drawer (messages saved to D1 and managed in Admin Studio), plus a sticky bottom mini-player, full-screen Lyrics Now Playing overlay, and Release Detail view with interactive waveform scrubber.

## Hosting & Deployment (Cloudflare Pages)
- **Web App:** `https://rnbstar.elfumoja.com` (Cloudflare Pages fallback: `https://rnbstar.pages.dev`)
- **Latest APK:** `https://rnbstar.elfumoja.com/RnBStar.apk` (`https://rnbstar.pages.dev/RnBStar.apk`)
- **Deploy:** `/home/onekdesktop/.local/bin/deploy_cf_pages.sh rnbstar`

## Native Android App (`android/`)
Built with Kotlin, Jetpack Compose Material 3, Media3 ExoPlayer, and OkHttp — connected directly to `https://rnbstar-api.1archarisma.workers.dev/api/catalog`.

- **Latest APK:** [Download RnBStar.apk](https://rnbstar.elfumoja.com/RnBStar.apk)
- **Features:**
  - Plays both online RnBStar FLAC streams (150 MiB disk cache, 64 MiB buffer target, network wake lock, auto-recovery) and **local device music** (`MediaStore` + app-scoped Downloads folder)
  - Embedded lyrics reader for local FLAC, MP3 (ID3v2), M4A, and OGG/Opus tracks plus online lyrics preview
  - Clean **`Music`**, **`Playlists`**, **`Downloads`**, and **`Contact`** navigation drawer (offline downloaded playback when available)
  - Compact 1-tap **Music Video Vote** poll card at the top of the feed
  - Shareable 9:16 dark 1K Theme **Lyric Card** generator (bottom-left **`RnBStar.`** logo box, native share sheet for WhatsApp Status & Instagram Stories)
  - **Weekday 15:00 EAT Drop Alert** (max one notification per weekday Mon–Fri, skipped on weekends; toggleable in the navigation drawer)
  - Full-screen Lyrics Now Playing view (strips LRC timestamps automatically) with Up Next queue
  - Interactive 48-bar waveform scrubber & album tracklists
  - Direct 1-tap `DownloadManager` lossless **FLAC** downloads
  - Styled strictly with the 1K Theme

### Build & Test Android App
```bash
cd android
JAVA_HOME="/home/onekdesktop/.local/jdks/jdk-17.0.21.1+2" PATH="$JAVA_HOME/bin:$PATH" ./gradlew testDebugUnitTest assembleDebug
```
Debug APK output: `android/app/build/outputs/apk/debug/app-debug.apk`

## Run Web App Locally
```bash
python3 -m http.server 8787
```
Then open `localhost:8787` in your browser.
