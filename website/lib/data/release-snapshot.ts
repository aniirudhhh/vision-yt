import type { Release } from "@/lib/github";

/**
 * A verified snapshot of the latest published GitHub Release.
 *
 * This is real, published release metadata captured from the GitHub Releases API.
 * It is only used as a graceful fallback when the live GitHub API cannot be reached
 * (for example in restricted/offline build or runtime environments) so the website
 * never has to render placeholder or fabricated version numbers.
 *
 * Source of truth: https://github.com/aniirudhhh/vision-yt/releases
 */
export const RELEASE_SNAPSHOT: Release = {
  tag: "v0.2.9",
  name: "VISION v0.2.9",
  publishedAt: "2026-12-23T12:40:25Z",
  htmlUrl: "https://github.com/aniirudhhh/vision-yt/releases/tag/v0.2.9",
  prerelease: false,
  source: "snapshot",
  assets: [
    {
      name: "VISION-v0.2.9.apk",
      sizeBytes: 10035886,
      downloadUrl:
        "https://github.com/aniirudhhh/vision-yt/releases/download/v0.2.9/VISION-v0.2.9.apk",
      sha256:
        "82f950f2f57f46ead1191149a6d21b5d4dbd01329317be6b9578021838de56d5",
      isUnminified: false,
    },
    {
      name: "VISION-v0.2.9-unminified.apk",
      sizeBytes: 28333036,
      downloadUrl:
        "https://github.com/aniirudhhh/vision-yt/releases/download/v0.2.9/VISION-v0.2.9-unminified.apk",
      sha256:
        "83b32a9323f64f41f8d65dc87f7274ff84a7875b72900eaa35670596eac1630c",
      isUnminified: true,
    },
  ],
  body: `## VISION v0.2.9

### Beta testing: Watch Party
Join by code from the Home profile menu under **Watch Party**. To host, open a video and select **More > Watch Party**. Guest playback continues locally when the host ends the party; drift is corrected gradually to avoid repeated seeking. Anonymous sign-in and the Watch Party SQL setup are required. Install this APK manually; beta releases are excluded from the in-app stable updater.

Native Android YouTube client built with Jetpack Compose, Media3 ExoPlayer, Hugeicons, and on-device NewPipeExtractor.

### Highlights
- Cinematic Home with a full-bleed hero and dynamic YouTube filter pills
- Morphing single-surface player (portrait, landscape, floating mini-player, PiP, background audio)
- Always-visible interactive bottom-edge progress bar with preview timestamp
- SponsorBlock segment markers and privacy-preserving auto-skip with a floating Undo pill
- On-device, zero-login recommendation engine with topic maturity gating and anti-repetition
- Local playlists, an interactive Up Next queue, and video chapters parsed from descriptions
- In-app offline Downloads (audio only or 360p to 4K) with parallel chunked transfers
- In-app GitHub Releases updater with SHA-256 verification
- Related Videos with dynamic Watch-Next filter pills and smooth transitions
- Description sheet with clickable timestamps and URLs, comments with replies, and synced LRCLIB lyrics
- Channel profiles, Subscriptions, live Search, and preserved tab state
- Fail-fast stream recovery with client rotation and a mid-playback stall watchdog

**Full Changelog**: https://github.com/aniirudhhh/vision-yt/compare/v0.2.8...v0.2.9`,
};
