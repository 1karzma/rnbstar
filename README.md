# RnBStar

Mobile-first Bandcamp-style free R&B, Neo-Soul, and Ambient R&B music streaming and download platform styled with the **1K Theme**.

## Web App Features
- **100% Free Lossless FLAC Streaming & Downloads:** No cover art uploads, carts, pricing, or checkout flows — releases display lyrics previews directly and stream/download in lossless **FLAC** only (logged to Download History).
- **Views:** Music, Artists, Singles & Albums, Saved Releases, Download History, and dedicated Album & Single Detail Views with interactive waveform scrubber.
- **Persistent Shell:** Top header bar with slide-out navigation drawer, plus a sticky bottom mini-player and full-screen Lyrics Now Playing overlay.

## Hosting & Deployment (Cloudflare Pages)
- **Web App:** `https://rnbstar.elfumoja.com` (Cloudflare Pages fallback: `https://rnbstar.pages.dev`)
- **Latest APK:** `https://rnbstar.elfumoja.com/RnBStar.apk` (`https://rnbstar.pages.dev/RnBStar.apk`)
- **Deploy:** `/home/onekdesktop/.local/bin/deploy_cf_pages.sh rnbstar`

## Native Android App (`android/`)
Built with Kotlin, Jetpack Compose Material 3, Media3 ExoPlayer, and OkHttp — connected directly to `https://rnbstar-api.1archarisma.workers.dev/api/catalog`.

- **Latest APK:** [Download RnBStar.apk](https://rnbstar.elfumoja.com/RnBStar.apk)
- **Features:**
  - Live catalog sync with offline JSON caching & manual refresh
  - Background audio streaming with `mediaPlayback` foreground service & Prev / Play-Pause / Next / Stop notification controls
  - Lyrics-first release previews & full-screen Lyrics Now Playing view (strips LRC timestamps automatically) with Up Next queue
  - Interactive 48-bar waveform scrubber & album tracklists
  - Direct 1-tap `DownloadManager` lossless **FLAC** downloads with persistent Download History & Saved Releases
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
