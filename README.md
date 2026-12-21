<div align="center">

  <img src="assets/vision-wordmark.png" alt="VISION" width="280" />

  <p>
    A clean, minimalist YouTube client for Android.
    <br />
    On-device extraction, a 120 FPS morphing player, and zero backend servers — just your videos in a calm, monochrome interface.
  </p>

  <p>
    <a href="https://github.com/aniirudhhh/vision-yt/releases/latest"><strong>Download Latest APK</strong></a>
    &nbsp;·&nbsp;
    <a href="#features">Features</a>
    &nbsp;·&nbsp;
    <a href="#build-from-source">Build from source</a>
    &nbsp;·&nbsp;
    <a href="#privacy">Privacy</a>
  </p>

  <p>
    <img src="https://img.shields.io/github/v/release/aniirudhhh/vision-yt?style=flat-square&color=1a1a1a&labelColor=0d0d0d&label=release" alt="Latest release" />
    <img src="https://img.shields.io/badge/Android-8.0%2B-1a1a1a?style=flat-square&labelColor=0d0d0d" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-Compose-1a1a1a?style=flat-square&labelColor=0d0d0d" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Media3-1.9.2-1a1a1a?style=flat-square&labelColor=0d0d0d" alt="Media3 ExoPlayer 1.9.2" />
  </p>

</div>

---

## Download

Grab the latest signed APK from [**GitHub Releases**](https://github.com/aniirudhhh/vision-yt/releases/latest):

| Build | Size | Notes |
| --- | :---: | --- |
| **`VISION-vX.Y.Z.apk`** | `~5 MB` | **Recommended.** R8-optimized for faster downloads, installs, and smooth 120 Hz scrolling. |
| **`VISION-vX.Y.Z-unminified.apk`** | `~20 MB` | Unminified build published alongside every release for testing & comparison. |

- Both builds are signed with the same `CN=VISION` release key and update in place with zero data loss.
- **In-app updates:** Starting from **`v0.1.9`**, VISION checks GitHub Releases automatically and updates right inside the app (`Settings → About → Check for updates`).
- **OnePlus / OxygenOS tip:** If scrolling feels locked to 60 Hz, go to *Settings → Display & brightness → Screen refresh rate → App-specific refresh rate → VISION → 120 Hz*.

---

## Screenshots

> Add your phone screenshots into `assets/` and uncomment the table below to display them side by side:
>
> `assets/home.png` · `assets/player.png` · `assets/search.png` · `assets/channel.png`

<!--
<div align="center">
  <table>
    <tr>
      <td align="center"><img src="assets/home.png" alt="Cinematic Home" width="220" /><br /><sub><b>Home</b></sub></td>
      <td align="center"><img src="assets/player.png" alt="Morphing Player" width="220" /><br /><sub><b>Player</b></sub></td>
      <td align="center"><img src="assets/search.png" alt="Search" width="220" /><br /><sub><b>Search</b></sub></td>
      <td align="center"><img src="assets/channel.png" alt="Channel Profile" width="220" /><br /><sub><b>Channel</b></sub></td>
    </tr>
  </table>
</div>
-->

---

## Features

### Home & Discovery
- **Cinematic 50% Hero** — full-bleed top banner that automatically borrows native `1:1` album artwork from YouTube Music when available, falling back to face-aware framing.
- **Real YouTube filter pills** — dynamic chips loaded straight from `FEwhat_to_watch` (`All` pinned first), never hardcoded.
- **Infinite scroll** — seamless continuation paging with pull-to-refresh, collapsing top bar, and a frosted liquid-glass floating bottom navigation bar.
- **Preserved tab state** — switching between Home, Search, Subs, and Library never reloads feeds or loses scroll position.

### Morphing Player
- **Single-surface GPU morph** — `TextureView`-backed ExoPlayer smoothly transitions between full portrait/landscape, a floating rounded YouTube-style mini-player, and Android PiP without resizing decoders.
- **Always-visible interactive timeline** — slim bottom-edge progress bar that expands with a circular thumb and timestamp preview while scrubbing.
- **Background & system controls** — full `MediaSessionService` integration for Control Panel, Lock Screen, and Samsung One UI Now Bar; stops cleanly when swiped from Recents.
- **Gestures & ambience** — optional Ambient Mode glow, swipe brightness/volume, hold-for-2x speed, lock mode, quality picker, and resumable watch positions.

### Silent Stream Recovery
- **Zero-interruption HTTP `403`/`410` swapping** — intercepts refused `googlevideo.com` byte-range requests inside the `DataSource` and silently reopens the exact byte range using a byte-identical alternate stream (`itag + lmt + clen`).
- **Smart client rotation** — cycles across `VISIONOS`, `ANDROID_VR`, `IOS`, `ANDROID`, `TVHTML5_SIMPLY`, `TVHTML5_SIMPLY_EMBEDDED_PLAYER`, and `WEB_EMBEDDED_PLAYER` with per-client cooldown tracking.
- **Stall watchdog & pre-warming** — refreshes stream bundles proactively before YouTube's per-visitor wall hits, with fail-fast error policies and one-tap retry.

### Watch Page, Channels & Search
- **Related videos & Watch-Next pills** — dynamic filter chips (`All`, `From <Channel>`, topics, `For you`, `Recently uploaded`) with crossfading video-switch transitions.
- **Description, Comments & Lyrics** — floating description sheet with clickable timestamps & URLs, threaded comments with Pinned/Hearted badges, and synced [LRCLIB](https://lrclib.net/) lyrics with animated line shifts.
- **Channel profiles & Subscriptions** — full channel pages with banner, avatar, dynamic section tabs, playlists, infinite scroll, and confetti feedback on Like/Subscribe.
- **Live Search** — debounced results, `16:9` Discover grid, and always-visible Recent Searches with per-item remove and clear all.

### Built-in Updater & Themes
- **In-app GitHub Releases updater** — checks every 12 hours (or manually in *Settings → About*), verifies GitHub's SHA-256 asset digest when present, and installs via Android's native installer.
- **Nuvio-inspired monochrome themes** — AMOLED pure black, White default accent, plus Graphite, Arctic, Jade, Gold, Crimson, Violet, and Rose Gold presets, paired with `JetBrains Sans` and `Hugeicons`.

---

## Privacy

- **Zero backend servers** — stream extraction happens directly on your device via `NewPipeExtractor`.
- **Optional read-only account sync** — signing in through the in-app WebView stores session cookies encrypted with **Android Keystore AES-256-GCM** (`yt_session.bin`) strictly to curate Home, Subscriptions, and Related feeds.
- **Isolated playback traffic** — YouTube account cookies are **never** sent to `googlevideo.com` media playback URLs or GitHub update checks.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language & UI** | Kotlin · Jetpack Compose · Material 3 · Hugeicons · Haze |
| **Typography** | JetBrains Sans |
| **Playback** | AndroidX Media3 (`exoplayer`, `dash`, `hls`, `datasource-okhttp`, `session`, `ui`) |
| **Extraction** | `NewPipeExtractor` (`com.github.libre-tube:NewPipeExtractor:894ae97`) |
| **Networking & Data** | OkHttp 5 · Coil 3 · kotlinx.serialization · Coroutines |
| **Lyrics** | [LRCLIB](https://lrclib.net/) |

---

## Build from source

Requires **JDK 17** and **Android SDK** (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).

```bash
git clone https://github.com/aniirudhhh/vision-yt.git
cd vision-yt

# R8-optimized release APK (~5 MB)
./gradlew assembleRelease

# Unminified release APK (~20 MB)
./gradlew assembleRelease -PdisableMinify=true
```

Output: `app/build/outputs/apk/release/app-release.apk`

---

## Credits

- **On-device recommendation design** (`LocalTasteEngine`) inspired by [**Flow Android Client (`FlowNeuroEngine`)**](https://github.com/Flow-Tube/Flow) — topic maturity gating, staleness-weighted interest rotation, and impression suppression.
- **UI design language** inspired by [**NuvioMobile**](https://github.com/NuvioMedia/NuvioMobile).
- **Icons** by [Hugeicons](https://hugeicons.com/) · **Lyrics** by [LRCLIB](https://lrclib.net/) · **Sponsor segments** by [SponsorBlock](https://sponsor.ajay.app/).
