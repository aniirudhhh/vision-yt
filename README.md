# VISION (`vision-yt`)

A native Android YouTube client built with **Jetpack Compose**, **Media3 ExoPlayer**, **Hugeicons**, and on-device **NewPipeExtractor** — designed around a clean monochrome cinematic UI with zero backend server required.

## Features

- **Cinematic Home**
  - Full-bleed edge-to-edge Hero banner (`50%` height) with native `1:1` YouTube Music album artwork fallback to face-aware framing
  - Dynamic YouTube filter pills (`All` first) loaded directly from `FEwhat_to_watch` (`feedFilterChipBarRenderer`)
  - Pull-to-refresh + collapsing header + floating frosted glass bottom navigation bar
- **Morphing Player & Playback Engine**
  - Single-surface `TextureView`-backed ExoPlayer morphing smoothly between full player, floating rounded YouTube-style mini-player, and Android PiP
  - Always-visible interactive bottom-edge progress bar (slim when controls hide, expands with circular thumb and preview timestamp on scrub)
  - Optional Ambient Mode glow, fullscreen swipe gestures (brightness/volume/seek), hold-to-2x speed, lock mode, and background audio (`MediaSessionService`, stops cleanly when swiped from Recents)
  - Fail-fast HTTP `403`/`410`/`416` recovery, client rotation (`VISIONOS` → `ANDROID_VR` → `IOS` → `ANDROID` → `TVHTML5_SIMPLY_EMBEDDED_PLAYER` → `WEB_EMBEDDED_PLAYER`), 90s URL cache TTL, mid-playback stall watchdog, and HLS/non-DASH fallback
  - Resumable playback positions (`watchPositions`) across cards
- **Related Videos & Watch Page**
  - Dynamic YouTube Watch-Next filter chips (`All`, `From <Channel>`, topic chips, `For you`, `Recently uploaded`) with smart fallbacks
  - Smooth crossfading video-switch transitions and scroll-to-top
  - Tappable video title → floating Description sheet with clickable timestamps and URLs
  - Comments bottom sheet with expandable replies, Pinned/Hearted badges, and clickable timestamps
  - Synced lyrics via [LRCLIB](https://lrclib.net/) with smooth line-shift animation and tap-to-seek
- **Channel Profile, Subscriptions & Search**
  - Full Channel Profile screen (banner, avatar, bio, `Subscribe` + confetti burst, dynamic section tabs, playlists, infinite scroll)
  - Subscriptions tab (`Local` & optional read-only YouTube `FEsubscriptions`)
  - Live debounced Search with always-visible Recent Searches (`Clear all` + per-item remove) and 16:9 Discover grid
  - Preserved tab state across Home, Search, Subs, and Library
- **Optional YouTube Account Sync**
  - In-app WebView login stores session cookies encrypted via Android Keystore AES-256-GCM (`yt_session.bin`) strictly for read-only Home/Subscriptions/Related curation
  - Account cookies are **never** sent to `googlevideo.com` media playback URLs

## Tech Stack

- Kotlin + Jetpack Compose (Material 3)
- AndroidX Media3 (`exoplayer`, `dash`, `hls`, `datasource-okhttp`, `session`, `ui`)
- `NewPipeExtractor` (`com.github.libre-tube:NewPipeExtractor:894ae97`)
- `OkHttp 5`, `Coil 3`, `Haze`, `kotlinx-serialization`, `hugeicons-compose`

## Build

Requires **JDK 17** and **Android SDK** (`compileSdk = 37`, `minSdk = 26`).

```bash
./gradlew assembleRelease
```

Release APK output: `app/build/outputs/apk/release/app-release.apk`.
