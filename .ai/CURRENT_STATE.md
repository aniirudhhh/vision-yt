# Current State

Last synchronized: 2026-12-24
Stable main remains at `f151591` (`v0.3.2`); the accumulated feature work and RC changes are committed and pushed on `release/0.4.0-rc.1`.

## Release candidate

- **IN PROGRESS** — Local VISION `0.4.0-rc.1` candidate uses version code `34`. Full JVM unit tests and `:app:assembleRelease` passed; candidate metadata was verified as `com.nuvioyt.app.localtest` and installed on `SM_S921E` (`RZCY82GLMDN`). The app process remained alive with no fresh fatal-exception log. Search loaded a `t-series` query and displayed the four filter chips/results; filter-switch automation then failed to obtain an idle UI tree and focus moved away from NuvioYT, so device interaction stopped.
- **NOT PUBLISHED** — Candidate changes are committed and pushed on `release/0.4.0-rc.1`; no RC or stable tag/release has been created. Local release-signing environment variables are absent, so the isolated local candidate uses debug signing. A GitHub release must use the configured CI signing secrets.
- **NEEDS VERIFICATION** — Search, Home tab/pagination, channel sort, and playback/ANR device checks remain outstanding. Do not publish a stable `v0.4.0` until those checks are completed; if `v0.4.0-rc.1` is published, stable should use a higher version code.

## Verified implementation and release

- **COMPLETE** — VISION `v0.3.2` is the current stable release. The tag-triggered GitHub Actions workflow completed successfully and published optimized and unminified APKs. See [release workflow](../.github/workflows/release.yml) and [changelog](CHANGELOG.md).
- **COMPLETE** — Compact lockup view counts with `PLAY_ARROW_OUTLINED` metadata are parsed, with a focused regression test in `InnerTubeFeedClientTest.kt`. The test suite and release build passed; the previously blank recommendation was smoke-tested on the isolated local test app.
- **NEEDS VERIFICATION** — Playback foreground-service promotion was changed to issue an immediate notification when video playback is active. The service was observed foreground on-device and no new ANR appeared during the brief retest; this is not a long-duration or broad device-matrix validation.
- **COMPLETE** — Channel Videos can use Latest and the sort choices exposed by NewPipe, including Popular and Oldest. The selected sort page is used to fetch server-provided results; the right-aligned app-themed dropdown and focused sort-option unit test are implemented.
- **NEEDS VERIFICATION** — Verify the final compact dropdown appearance and actual sort selection on-device. A final check found the connected phone at its lock screen, so the sort menu could not be inspected or selected. An earlier test build showed the right-aligned control and available choices, but preceded the final compact styling.
- **COMPLETE** — Channel list pagination now observes scroll/page state without restarting its own fetch when the loading flag changes; the loading flag is cleared in `finally`.
- **COMPLETE** — The About tab lazily fetches the channel's publicly displayed total-view count from YouTube's public About page. The request validates the YouTube host, sends no account cookies, caches the result for 10 minutes, and shows loading/unavailable feedback. On the isolated test app, the About tab displayed `3.6B views`, matching the public page's `3,609,491,558 views`.
- **NEEDS VERIFICATION** — A short on-device scroll smoke test on the isolated app showed additional channel videos and no lingering loader after several swipes. This confirms the observed UI did not remain stuck, but does not establish repeated pagination behavior across channels or sorts.
- **COMPLETE** — Global Search now provides a clean Search screen (redundant Discover section removed, single-line placeholder), YouTube-style autosuggestions (matching recent searches + live NewPipe `suggestionExtractor` suggestions with insert-into-box arrow), submit-triggered mixed results (`All`, `Videos`, `Channels`, `Playlists`) from a single NewPipe `SearchInfo` query, instant per-query filter caching with immediate skeleton clear on uncached switches, and infinite lazy-loading pagination via `SearchInfo.getMoreItems`. Videos reuse `VideoFeedCard`, channels navigate via `onOpenChannel`, and playlists open the existing floating sheet backed by `ChannelEngine.loadPlaylistVideos`. `YouTubeEngine.searchVideos` and channel pages/Videos tabs remain video-only and untouched. Focused unit tests and `:app:assembleDebug` passed; updated `com.nuvioyt.app.localtest` build installed and launched on `SM_S921E`.
- **NEEDS VERIFICATION** — Live on-device verification of autosuggestions, filter switches, infinite scroll pagination, and channel/playlist tapping in `com.nuvioyt.app.localtest` is pending user check.
- **Note (live NewPipe probe):** Direct probing with `NewPipeExtractor-894ae97` confirmed `contentFilter = "all"` returns mixed items when YouTube emits `channelRenderer`/`playlistRenderer`/`lockupViewModel` (e.g., `t-series`: `V=19, C=1`, `mkbhd`: `V=14, C=1`, `mrbeast`: `V=18, C=2`, `lofi playlist`: `V=19, P=1`), whereas for queries like `arijit singh` YouTube wraps the artist card inside `officialCardViewModel` (ignored by NewPipe), so `All` legitimately returns video-only (`V=19, C=0, P=0`). Separate type-specific searches are intentionally not concatenated per project constraints.
- **COMPLETE** — Home feed startup was redesigned for speed and universal discovery: `HomeTabs` (`For You`, `Trending`, `Music`, `Gaming`, `Podcasts`, `Tech`) replaces the hardcoded personal niches (`Bhojpuri`, `90s Jhankar`, `Arijit & Hindi`, mapped back to `For You` on load); `TasteStore.loadFeeds` fetches only the active tab (1–2 calls instead of 8 parallel searches), caches the last feed to `filesDir/home_cache.json` for instant returning-user rendering with background refresh, and `cleanCandidates` drops the 15-minute duration ceiling and `OFF_TOPIC_RE` while keeping `skipShortsInFeed` and `SPAM_RE`. `Gaming` and `Podcasts` use NewPipe's live `trending_gaming` and `trending_podcasts_episodes` kiosks via `YouTubeEngine.loadKioskVideos` with search fallback. Full `:app:testDebugUnitTest` (including `TasteStoreFeedTest`) and `:app:assembleDebug` passed; isolated `com.nuvioyt.app.localtest` installed and launched on `SM_S921E`.
- **NEEDS VERIFICATION** — Live on-device cold-start cache rendering, category tab switching in Settings → Home & Feed, `Gaming`/`Podcasts` kiosk loads, and infinite scrolling on the updated `com.nuvioyt.app.localtest` build are pending user check.
- **COMPLETE** — Library header now uses a compact right-aligned dropdown (`History ▾` by default, with counts inside the menu: `History`, `Downloads`, `Watch Later` [renamed from `Saved`], `Liked`, `Playlists`), removing the horizontal pill row and placing contextual counts/`Clear`/`New`/`All playlists` in a slim sub-row. Isolated `com.nuvioyt.app.localtest` built and launched on `SM_S921E`.
- **COMPLETE** — Fixed inactive-tab and overlay touch bleed in `MainActivity.kt` (tapping headers/empty space on Search/Subs/Library/overlays previously fell through `drawWithContent` to Home's Hero video). Added `blockAllPointers()` (`PointerEventPass.Initial`) on inactive tabs and when overlays are open, plus `consumeUnhandledTaps()` on the active tab container. Isolated `com.nuvioyt.app.localtest` built and launched on `SM_S921E`.
- **COMPLETE** — Fixed false offline flashes after backgrounding/Doze in `NetworkMonitor.kt` and `MainActivity.kt` (added `onResume()` refresh, 1.5s debounce before emitting offline, stale-network guard in `onLost`, direct `onCapabilitiesChanged` inspection, `TRANSPORT_VPN` handling, and lazy `mainHandler`). Full `:app:testDebugUnitTest` and `:app:assembleDebug` passed; isolated `com.nuvioyt.app.localtest` installed and launched on `SM_S921E`.
- **COMPLETE** — Popup sheets use an in-window Haze frosted glass overlay (`NuvioSheetOverlayLayer`, `blurRadius = 26.dp`, `#1C1C1E` @ `58%` tint, white specular vertical edge highlight) with smooth drag-down-to-dismiss (`FastOutLinearInEasing` straight to measured `sheetHeightPx`, zero snap-back, `ExitTransition.None` when drag-dismissed). Verified frosted blur visually on a live `SM_S921E` Library screenshot. Switched `HomeScreen` inline preview `PlayerView` from `SurfaceView` to `TextureView` (`R.layout.vision_player_view`) so playing preview videos blur cleanly behind sheets. Fresh forced `:app:testDebugUnitTest` and `:app:assembleRelease` passed at 19:07; rebuilt package metadata was verified as `com.nuvioyt.app.localtest`, then installed successfully on `SM_S921E` without replacing production. Android's in-call UI remained top-resumed during the launch check, so no new visual sheet interaction was performed.
- **COMPLETE** — Root build is a single `:app` Android module with JVM unit tests under `app/src/test/`. No Room database or instrumentation-test source set was found in the repository inventory.

## Product feature status

The README documents Home/discovery, player, downloads/library, watch-page recommendations, channels/search, updates/themes, and optional Watch Party. These features exist in the product scope, but this synchronization did not audit every feature path or run a comprehensive device test. Treat detailed feature behavior as **NEEDS VERIFICATION** when it matters to a task.

## Known issues and limitations

- **IN PROGRESS** — Complete a longer playback/foreground-service ANR verification on a device. The immediate foreground-state check passed, but the observation window was short.
- **BLOCKED** — The requested playback soak could not run on 2026-12-24: the connected `SM_S921E` was at Android's keyguard/lock screen, and no playback service/session was active. The installed test package is `com.nuvioyt.app.localtest` v0.3.2 (code 33). `dumpsys activity lastanr` reported no ANR since boot; this is only a baseline and does not verify playback behavior. Resume after the user unlocks the phone.
- **NEEDS VERIFICATION** — Channel sort selection and final dropdown compactness remain unconfirmed on-device; the phone was at its lock screen during the final sort-menu check.
- **NEEDS VERIFICATION** — Global mixed search (`SEARCH-MIXED-001`) is verified by JVM unit tests and debug assembly only; live YouTube mixed-search responses and on-device UI/navigation have not been exercised.
- **NEEDS VERIFICATION** — Repeated pagination and ordering across additional channels/sorts have not been verified. The current-device scroll was a limited smoke test on one channel.
- The app did not receive a comprehensive issue audit during this sync; absence of additional entries is not evidence that no other bugs exist.

## Important recent modules

- `app/src/main/java/com/nuvioyt/app/data/InnerTubeFeedClient.kt` — InnerTube feed and lockup response parsing; compact count handling.
- `app/src/main/java/com/nuvioyt/app/player/PlaybackService.kt` — Media3 service notification and foreground lifecycle.
- `app/src/test/java/com/nuvioyt/app/data/InnerTubeFeedClientTest.kt` — parser regression coverage.
- `app/src/main/java/com/nuvioyt/app/data/ChannelEngine.kt` — Channel tab sort-page propagation and sort-option labels.
- `app/src/main/java/com/nuvioyt/app/data/InnerTubeFeedClient.kt` — Public channel About-page total-view parsing.
- `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt` — Channel sort state, compact menu, and selection flow.
- `app/src/test/java/com/nuvioyt/app/data/ChannelEngineTest.kt` — Available sort-option ordering test.
- `app/src/test/java/com/nuvioyt/app/data/InnerTubeFeedClientTest.kt` — Public About total-view parser and URL validation tests.
- `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt` — Scroll-driven channel pagination and About view-count presentation.
- `app/src/main/java/com/nuvioyt/app/data/Models.kt` — `SearchFilter` and `SearchResultItem` models for global mixed search.
- `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt` — `search(query, filter)` single-query NewPipe search and pure `mapSearchItems` mapper/filter.
- `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt` — Global search filter chips, channel/playlist result rows, and remote playlist preview sheet.
- `app/src/test/java/com/nuvioyt/app/data/YouTubeEngineSearchTest.kt` — Mixed search ordering, mapping, filtering, deduplication, and constant tests.
- `app/src/main/java/com/nuvioyt/app/data/AppSettingsStore.kt` — `HomeTabs` universal tabs and legacy `defaultHomeTab` normalization.
- `app/src/main/java/com/nuvioyt/app/data/TasteStore.kt` — Disk-cached `home_cache.json`, fast active-tab-only Home loader, universal category queries/kiosks, and `cleanCandidates` without 15-min/off-topic caps.
- `app/src/test/java/com/nuvioyt/app/data/TasteStoreFeedTest.kt` — `HomeTabs.normalize` and `cleanCandidates` unit tests.
- `app/build.gradle.kts` — app version and build/signing configuration.

## Priorities

1. Perform the longer on-device ANR verification recorded in [TASKS.md](TASKS.md).
2. Verify Popular selection and the final compact menu on an unlocked test device, using the isolated `.localtest` package.
3. Update this file only when new implementation or test evidence changes the status.

This file is a snapshot, not a promise that uncommitted work exists. Always inspect Git status and source before continuing.
