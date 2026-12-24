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
 * Last-known release, used only when the GitHub API cannot be reached
 * (offline builds, rate limits, network failures). Values mirror the real
 * v0.3.2 release assets and digests.
 */
export const RELEASE_SNAPSHOT: Release = {
  tag: "v0.3.2",
  version: "0.3.2",
  name: "VISION v0.3.2",
  publishedAt: "2026-12-23T21:40:53Z",
  htmlUrl: "https://github.com/aniirudhhh/vision-yt/releases/tag/v0.3.2",
  prerelease: false,
  source: "snapshot",
  body: `## VISION v0.3.2

Native Android YouTube client built with Jetpack Compose, Media3 ExoPlayer, Hugeicons, and on-device NewPipeExtractor.

### Highlights
- Added an offline About & Legal section with categorized FAQs, draft Terms and Privacy documents, and dependency attributions.
- Improved Watch Party synchronization, playback recovery, and guest behavior when the host disconnects. A configured Supabase project with the Watch Party SQL migration is required.
- Improved stream recovery to reduce stale playback state and repeated seeking.`,
  assets: [
    {
      name: "VISION-v0.3.2.apk",
      size: 10156358,
      contentType: "application/vnd.android.package-archive",
      downloadUrl:
        "https://github.com/aniirudhhh/vision-yt/releases/download/v0.3.2/VISION-v0.3.2.apk",
      sha256:
        "170217d40780fa7ea6623246f50057d583abc4b683a3ef19e23fb8b4f877286a",
      recommended: true,
    },
    {
      name: "VISION-v0.3.2-unminified.apk",
      size: 28486268,
      contentType: "application/vnd.android.package-archive",
      downloadUrl:
        "https://github.com/aniirudhhh/vision-yt/releases/download/v0.3.2/VISION-v0.3.2-unminified.apk",
      sha256:
        "249b61e52660aed7940c74d3e1a29643ba6bed96596ae7799dc7030f966a3d83",
      recommended: false,
    },
  ],
};
