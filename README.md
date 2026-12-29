<div align="center">
  <br />
  <img src="assets/vision-wordmark.png" alt="VISION" width="260" />
  <p><strong>VISION (vision-yt)</strong> — A calm, open-source YouTube client for Android built with Jetpack Compose, Media3, and NewPipeExtractor.</p>
  <p>
    <img src="https://img.shields.io/github/v/release/aniirudhhh/vision-yt?style=flat-square&color=1a1a1a&labelColor=0d0d0d&label=release" alt="Release" />
    <img src="https://img.shields.io/badge/Android-8.0%2B-1a1a1a?style=flat-square&labelColor=0d0d0d" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-Compose-1a1a1a?style=flat-square&labelColor=0d0d0d" alt="Kotlin and Compose" />
    <img src="https://img.shields.io/badge/Media3-1.9.2-1a1a1a?style=flat-square&labelColor=0d0d0d" alt="Media3 1.9.2" />
  </p>
  <p>
    <a href="https://vision-yt.netlify.app/">Website</a>
    &nbsp;&middot;&nbsp;
    <a href="#download">Download APK</a>
    &nbsp;&middot;&nbsp;
    <a href="https://github.com/aniirudhhh/vision-music">VISION Music</a>
    &nbsp;&middot;&nbsp;
    <a href="#features">Features</a>
    &nbsp;&middot;&nbsp;
    <a href="#privacy">Privacy</a>
    &nbsp;&middot;&nbsp;
    <a href="#build">Build</a>
  </p>
  <br />
</div>

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="assets/screen-home.jpg" alt="Home" width="205" /></td>
      <td align="center"><img src="assets/screen-player.jpg" alt="Player" width="205" /></td>
      <td align="center"><img src="assets/screen-search.jpg" alt="Search" width="205" /></td>
      <td align="center"><img src="assets/screen-library.jpg" alt="Library" width="205" /></td>
    </tr>
    <tr>
      <td align="center"><sub>Home</sub></td>
      <td align="center"><sub>Player</sub></td>
      <td align="center"><sub>Search</sub></td>
      <td align="center"><sub>Library</sub></td>
    </tr>
  </table>
</div>

<br />

<table>
  <tr>
    <td width="33%" valign="top">
      <strong>On-device playback</strong><br />
      <sub>Streams are extracted directly on your phone and recommendations are local. Optional sign-in, diagnostics, and Watch Party use third-party services.</sub>
    </td>
    <td width="33%" valign="top">
      <strong>Fluid 120 FPS player</strong><br />
      <sub>A single GPU-transformed TextureView morphs seamlessly between fullscreen, portrait, floating mini-player, and Android PiP.</sub>
    </td>
    <td width="33%" valign="top">
      <strong>Silent stream recovery</strong><br />
      <sub>Refused googlevideo.com byte-range requests are swapped in place using byte-identical streams before ExoPlayer stalls.</sub>
    </td>
  </tr>
</table>

<br />

<h2 id="download">Download</h2>

Signed APKs are published on [GitHub Releases](https://github.com/aniirudhhh/vision-yt/releases/latest). Both share the same `CN=VISION` key and update in place.

| Build | Size | Notes |
| --- | :---: | --- |
| `VISION-vX.Y.Z.apk` | ~5 MB | Recommended. R8-optimized for fast installs and in-app updates. |
| `VISION-vX.Y.Z-unminified.apk` | ~20 MB | Unminified release build for testing and comparison. |

In-app updates run automatically from v0.1.9 onward (Settings &rarr; About &rarr; Check for updates).

<br />

<h2 id="features">Features</h2>

<details>
<summary>Home, Discovery &amp; Offline Mode</summary>
<br />

- Full-bleed 50% Hero banner with native 1:1 YouTube Music artwork fallback to face-aware framing.
- Zero-login `LocalTasteEngine` with topic maturity gating, staleness rotation, time-of-day buckets, and impression suppression.
- Dynamic YouTube filter pills loaded from `FEwhat_to_watch` with `All` pinned first.
- Infinite scroll, pull-to-refresh, collapsing header, and frosted glass bottom navigation.
- Full-length inline previews with a slim bottom-edge seek bar; unfinished videos reopen paused in the existing floating mini-player with a Continue Watching badge.
- Members-only videos filtered out from Home, chips, infinite scroll, Subscriptions, and Related feeds.
- Preserved tab state across Home, Search, Subs, and Library with no reload on tab switch.
- Live offline detection with a clear Home state, floating offline pill, auto-open Downloads, and auto-reload on reconnect.

</details>

<details>
<summary>Player &amp; Playback Engine</summary>
<br />

- Single-surface morphing player across portrait, landscape, floating mini-player, and Android PiP.
- Always-visible bottom-edge progress bar that expands with a thumb and timestamp preview on scrub.
- Color-coded SponsorBlock segment markers on the timeline with auto-skip and a floating Undo pill.
- Built-in sleep timer (10m&ndash;60m or end of video) and resumable watch positions.
- Ambient mode glow, edge swipe gestures for brightness and volume, hold-for-2x speed, and LockKeyhole screen lock.
- Media3 background audio with Control Panel, Lock Screen, and Samsung One UI Now Bar controls; stops cleanly when cleared from Recents.
- Download icon directly inside portrait and fullscreen player controls.

</details>

<details>
<summary>Offline Downloads &amp; Library</summary>
<br />

- Private in-app downloads for audio only or 360p&ndash;4K with codec labels and estimated sizes.
- Parallel chunked downloads (4 workers &times; 2 MB Range requests) with live MB/s speed readout.
- Instant offline playback directly from local disk with resumable watch positions.
- Library tabs for History, Saved, Liked, and Downloads with storage usage readout and one-tap delete.

</details>

<details>
<summary>Watch Page, Channels &amp; Search</summary>
<br />

- Dynamic Watch-Next related filter pills with crossfading video-switch transitions.
- Tappable video title opening a floating description sheet with clickable timestamps and URLs.
- Threaded comments sheet with replies, pinned/hearted badges, and clickable timestamps.
- Synced LRCLIB lyrics panel with smooth line-shift animation and tap-to-seek.
- Full channel profiles with banners, avatars, section tabs, playlists, infinite scroll, and Subscribe feedback.
- Live debounced search with voice search, double-tap Search tab to open the keyboard, always-visible recent searches, and mixed results (`All`, `Videos`, `Channels`, `Playlists`).
- Opens `youtu.be`, `youtube.com`, and `music.youtube.com` links via Share or Android App Links — playing shared videos/Shorts/Live links directly and opening shared playlists & channels in full-screen views.

</details>

<details>
<summary>Updates, Themes &amp; Recovery</summary>
<br />

- In-app GitHub Releases updater with 12-hour cooldown, manual check, SHA-256 verification, and version skip.
- Nuvio-inspired AMOLED pure black theme with 8 accent presets, JetBrains Sans, Roboto Condensed player titles, and Lucide Icons.
- Client rotation across VISIONOS, ANDROID_VR, IOS, ANDROID, TVHTML5_SIMPLY, TVHTML5_SIMPLY_EMBEDDED_PLAYER, and WEB_EMBEDDED_PLAYER.
- Fail-fast HTTP 403/410/416 recovery, proactive stream pre-warming, and a mid-playback stall watchdog.

</details>

<br />

<h2 id="privacy">Privacy</h2>

- Playback extraction and recommendations run locally on device; optional features use third-party services.
- Optional WebView YouTube sign-in stores cookies encrypted with Android Keystore AES-256-GCM strictly for read-only feed curation.
- Account cookies are never sent to `googlevideo.com` playback URLs, SponsorBlock, LRCLIB, or GitHub update checks.
- SponsorBlock lookups send only a 4-character SHA-256 hash prefix.
- Optional Watch Party uses the Supabase project configured for the build; Sentry is configured for error reporting and sampled performance tracing.
- See [PRIVACY_POLICY.md](PRIVACY_POLICY.md), [TERMS_AND_CONDITIONS.md](TERMS_AND_CONDITIONS.md), and [FAQ.md](FAQ.md) for user-facing details.

<br />

<h2 id="tech-stack">Tech Stack</h2>

| Layer | Libraries |
| --- | --- |
| UI &amp; Typography | Kotlin, Jetpack Compose, Material 3, Haze, Lucide Icons, JetBrains Sans, Roboto Condensed |
| Playback | AndroidX Media3 1.9.2 (ExoPlayer, DASH, HLS, OkHttp DataSource, Session, UI) |
| Extraction &amp; Data | NewPipeExtractor 894ae97, OkHttp 5, Coil 3, kotlinx.serialization, Coroutines |
| Services | SponsorBlock (hashed prefix), LRCLIB (synced lyrics), GitHub Releases API |

<br />

<h2 id="build">Build</h2>

Requires JDK 17 and Android SDK (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).

```bash
git clone https://github.com/aniirudhhh/vision-yt.git
cd vision-yt
./gradlew assembleRelease
```

Use `-PdisableMinify=true` for an unminified build. Output: `app/build/outputs/apk/release/app-release.apk`.

<br />

## Credits

Recommendations inspired by [Flow Android Client](https://github.com/Flow-Tube/Flow) (`FlowNeuroEngine`) &middot; UI language inspired by [NuvioMobile](https://github.com/NuvioMedia/NuvioMobile) &middot; Icons by [Lucide](https://lucide.dev/) &middot; Lyrics by [LRCLIB](https://lrclib.net/) &middot; Segments by [SponsorBlock](https://sponsor.ajay.app/) &middot; Built with assistance from [Google Antigravity](https://antigravity.google/).

<br />

<div align="center">
  <sub>Licensed under <a href="LICENSE">GNU GPL v3.0</a>.</sub><br />
  <sub>VISION is not affiliated with, endorsed by, or connected to YouTube or Google.</sub>
</div>
