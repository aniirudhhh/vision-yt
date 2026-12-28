import type { Release } from "./release-snapshot";

/**
 * Last-known stable release for VISION Music, used only when the GitHub API
 * cannot be reached. Values mirror the published v0.2.0 release asset.
 */
export const MUSIC_RELEASE_SNAPSHOT: Release = {
  tag: "v0.2.0",
  version: "0.2.0",
  name: "VISION Music v0.2.0",
  publishedAt: "2026-12-28T15:03:51Z",
  htmlUrl: "https://github.com/aniirudhhh/vision-music/releases/tag/v0.2.0",
  prerelease: false,
  source: "snapshot",
  body: `### Highlights
- Added single-copy Downloads (In-app or Music/VISION Music) and automatic Smart Downloads with Wi-Fi-only scheduling
- Added Light theme with translucent Liquid Glass navbar and miniplayer
- Added optional on-demand downloadable ONNX beat and vocal models for AutoMix
- Redesigned Settings into a compact 2-level hub with rounded 24dp cards
- Added Videos search filter, infinite lazy-loading search results, and circular voice search button
- Fixed content region switching, semantic-version update detection, video availability state, smooth context menu animations, search skeleton loading, wake-up socket recovery, and instant fullscreen artwork loading`,
  assets: [
    {
      name: "VISION-Music-v0.2.0.apk",
      size: 53856060,
      contentType: "application/vnd.android.package-archive",
      downloadUrl:
        "https://github.com/aniirudhhh/vision-music/releases/download/v0.2.0/VISION-Music-v0.2.0.apk",
      sha256:
        "15ef115020b124ccff1c97a3cbba592d0e1268936e59473e91c3916d6f41b7cc",
      recommended: true,
    },
  ],
};
