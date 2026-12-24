export type ReleaseAsset = {
  name: string;
  size: number;
  contentType: string;
  downloadUrl: string;
  /** SHA-256 hex digest when the API provides one. */
  sha256: string | null;
  /** True for the recommended (R8-optimised) build. */
  recommended: boolean;
};

export type Release = {
  tag: string;
  version: string;
  name: string;
  publishedAt: string;
  htmlUrl: string;
  body: string;
  prerelease: boolean;
  assets: ReleaseAsset[];
  /** Where this record came from. */
  source: "github" | "snapshot";
};

/**
 * Last-known stable release, used only when the GitHub API cannot be reached
 * (offline builds, rate limits, network failures). Values mirror the real
 * v0.4.0 release assets and GitHub-provided digests.
 */
export const RELEASE_SNAPSHOT: Release = {
  tag: "v0.4.0",
  version: "0.4.0",
  name: "VISION v0.4.0",
  publishedAt: "2026-12-24T15:07:01Z",
  htmlUrl: "https://github.com/aniirudhhh/vision-yt/releases/tag/v0.4.0",
  prerelease: false,
  source: "snapshot",
  body: `## VISION v0.4.0

### Beta testing: Watch Party
Join by code from the Home profile menu under **Watch Party**. To host, open a video and select **More > Watch Party**. Guest playback continues locally when the host ends the party; drift is corrected gradually to avoid repeated seeking. Anonymous sign-in and the Watch Party SQL setup are required. Install this APK manually; beta releases are excluded from the in-app stable updater.

Native Android YouTube client built with Jetpack Compose, Media3 ExoPlayer, Hugeicons, and on-device NewPipeExtractor.

### Downloads
- **\`VISION-v0.4.0.apk\`** *(R8-optimized)*
- **\`VISION-v0.4.0-unminified.apk\`** *(unminified build for testing)*

Configure the GitHub release signing secrets before publishing. Without a release keystore, the workflow falls back to Android debug signing and the APK will not update an existing release-signed installation.

> **OnePlus / OxygenOS tip:** If scrolling feels capped at 60 Hz, check **Settings → Display & brightness → Screen refresh rate → App-specific refresh rate → VISION → 120 Hz**.

### Highlights
- Added an offline About & Legal section with categorized FAQs, draft Terms and Privacy documents, and dependency attributions.
- Improved Watch Party synchronization, playback recovery, and guest behavior when the host disconnects. A configured Supabase project with the Watch Party SQL migration is required.
- Improved stream recovery to reduce stale playback state and repeated seeking.

**Full Changelog**: https://github.com/aniirudhhh/vision-yt/compare/v0.3.2...v0.4.0`,
  assets: [
    {
      name: "VISION-v0.4.0.apk",
      size: 10189126,
      contentType: "application/vnd.android.package-archive",
      downloadUrl:
        "https://github.com/aniirudhhh/vision-yt/releases/download/v0.4.0/VISION-v0.4.0.apk",
      sha256:
        "552b9d568047af581371d2e4c2db79711e7b7def95a376b7834b47a80f9fe492",
      recommended: true,
    },
    {
      name: "VISION-v0.4.0-unminified.apk",
      size: 28535424,
      contentType: "application/vnd.android.package-archive",
      downloadUrl:
        "https://github.com/aniirudhhh/vision-yt/releases/download/v0.4.0/VISION-v0.4.0-unminified.apk",
      sha256:
        "065a8d90bcce2b32605188490ccbcdd6f9fe496109fdc9d589a54cc1b1befe0a",
      recommended: false,
    },
  ],
};
