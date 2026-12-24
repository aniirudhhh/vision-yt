# Project Context

## Overview

VISION is a native Android YouTube client focused on on-device stream extraction and playback. The repository is a single Android application, not a multi-app project. Product overview and user-facing feature claims live in the root [`README.md`](../README.md); verify behavior in source and tests before relying on those claims.

## Technology and build

- Android application module: `:app`; root project name: `NuvioYT`.
- Kotlin with Gradle Kotlin DSL, Android Gradle Plugin, JDK 17, and Android SDK 37.
- `minSdk = 26`, `targetSdk = 36`; release metadata is set in `app/build.gradle.kts`.
- UI: Jetpack Compose, Material 3, Haze, Coil 3, and Hugeicons.
- Playback: AndroidX Media3 ExoPlayer with DASH, HLS, OkHttp data source, session, and UI modules.
- Extraction/network/data: NewPipeExtractor, InnerTube clients, OkHttp, kotlinx.serialization, and coroutines.
- Optional integrations include Supabase-backed Watch Party, Sentry, SponsorBlock, LRCLIB, and GitHub Releases for app updates.
- Release builds are automated by [`.github/workflows/release.yml`](../.github/workflows/release.yml) on `v*` tags or manual dispatch. The workflow expects release-signing secrets to publish installable upgrade APKs; never copy those secrets into the repository.

Build and test from the repository root:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

On Windows, use `gradlew.bat` with the same task names. Release builds require the Android SDK and use the configured release credentials when available.

## Architecture

- `MainActivity.kt` hosts the Compose app root and Android lifecycle/PiP behavior. `NuvioYTApp.kt` owns top-level screen/tab/player/modal state and composes screen destinations; navigation is state-driven rather than a Navigation Compose `NavHost`.
- `ui/screens/` contains major screens; `ui/components/` contains shared app components. `ui/nuvio/` contains the app's theme, jelly navigation, glass, and related visual components.
- `data/` contains feed, extraction, search-related, settings, download, update, and other data clients/stores. `data/party/` holds Watch Party code.
- `YouTubeEngine` handles stream extraction and fallback clients. `InnerTubeFeedClient` parses feed responses. `RelatedVideosClient` fetches watch-next related content.
- `PlayerHost` coordinates playback for the UI, `PlayerBridge` provides shared player state/control, and `PlaybackService` integrates Media3's background media session and foreground notification.
- `DownloadStore` and `VideoDownloadWorker` implement private offline downloads.

## Persistence and external services

- Settings and taste data are JSON files in app-private storage (`settings.json`, `taste.json`).
- Download metadata is a private JSON index alongside app-private media files. The reviewed source does not use Room or another relational app database.
- Optional YouTube cookies are stored in app-private storage encrypted with Android Keystore AES-GCM; code documents them as read-only feed-curation credentials, not playback credentials.
- Some update state uses `SharedPreferences`. Inspect the specific store before assuming its persistence behavior.
- Watch Party uses Supabase when configured. Sentry and other integrations are optional/network-dependent; follow the privacy and security behavior in their implementations.

## UI and navigation

The root UI retains Home, Search, Subscriptions, and Library tab state in Compose. Player, channel, playlist, settings, login, and modal-sheet surfaces are driven by state in the app root and relevant screen composables. Preserve this existing structure unless a task explicitly calls for navigation redesign.

## Conventions and constraints

- Follow existing Kotlin/Compose and Gradle Kotlin DSL patterns; keep changes scoped to the task.
- Prefer focused JVM unit tests in `app/src/test/` for parser and pure logic behavior. The repository currently has JVM unit tests; do not imply that these replace device/integration verification.
- Read relevant source and tests before making changes. The implementation and tests take precedence over this summary.
- Do not assume network extraction, YouTube response shapes, device behavior, release signing, or optional backend availability without testing the relevant path.
- Keep secrets and local configuration out of tracked files. `local.properties` and keystores are ignored by Git.

## Key paths

| Area | Path |
| --- | --- |
| Android entry point and app state | `app/src/main/java/com/nuvioyt/app/MainActivity.kt`, `NuvioYTApp.kt` |
| Data and extraction | `app/src/main/java/com/nuvioyt/app/data/` |
| Playback | `app/src/main/java/com/nuvioyt/app/player/` |
| UI screens and components | `app/src/main/java/com/nuvioyt/app/ui/` |
| JVM tests | `app/src/test/java/com/nuvioyt/app/` |
| App build configuration | `app/build.gradle.kts` |
| Release automation | `.github/workflows/release.yml` |
