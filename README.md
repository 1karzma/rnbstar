# RnBStar

Mobile-first Bandcamp-style free R&B music streaming, local playback, and lossless FLAC download platform styled with the **1K Theme**.

## Web App Features
- **Online + Local Music Playback:** Stream published lossless FLAC tracks from RnBStar and play local audio files directly from your device via the **`All / RnBStar / Local / Search`** filter bar (`+ Local` picker).
- **100% Free Lossless FLAC Downloads:** No cover art uploads, carts, pricing, or checkout flows — releases display lyrics previews directly and download in lossless **FLAC** only (logged to **Downloads**).
- **Simple Navigation:** **`Music`**, **`Downloads`**, and **`Contact`** in the slide-out drawer (messages saved to D1 and managed in Admin Studio), plus a sticky bottom mini-player, full-screen Lyrics Now Playing overlay, and Release Detail view with interactive waveform scrubber.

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
  - Clean **`Music`**, **`Downloads`**, and **`Contact`** navigation drawer (offline downloaded playback when available)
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
