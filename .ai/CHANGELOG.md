# Agent Changelog

Meaningful implementation and synchronization work only. This log supplements Git history; it does not replace it.

## 2026-12-24 03:03 +05:30 — Copilot — VISION v0.3.2

- **Task:** Fix missing compact recommendation counts and reduce the playback foreground-service start timeout risk.
- **Files:** `app/build.gradle.kts`; `app/src/main/java/com/nuvioyt/app/data/InnerTubeFeedClient.kt`; `app/src/main/java/com/nuvioyt/app/player/PlaybackService.kt`; `app/src/test/java/com/nuvioyt/app/data/InnerTubeFeedClientTest.kt`.
- **Changes:** Advanced version to `0.3.2` / code `33`; recognized compact lockup view-count metadata; started an immediate media foreground notification when playback is active.
- **Checks:** `:app:testDebugUnitTest` and `:app:assembleRelease` succeeded. The affected recommendation count was checked on the isolated test app. Playback service was observed foreground in a short on-device retest; no fresh ANR appeared during that check. GitHub Actions release run succeeded and published the stable release.
- **Observation:** Long-duration/device-matrix ANR verification remains open; see [TASKS.md](TASKS.md).

## 2026-12-24 16:06 +05:30 — Copilot — Shared agent memory integration

- **Task:** Establish one repository-based memory and handoff protocol for Copilot and Antigravity.
- **Files:** `AGENTS.md`; `.github/copilot-instructions.md`; `.ai/README.md`; `.ai/PROJECT_CONTEXT.md`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/TASKS.md`; `.ai/DECISIONS.md`; `.ai/HANDOFF.md`; `.ai/sessions/README.md`.
- **Changes:** Added central start/end workflow, project context, verified state snapshot, task/decision/change records, latest handoff, and agent entry points. Root `AGENTS.md` is supported by Antigravity; Copilot instructions reference the same source.
- **Checks:** Expected documentation files exist; local Markdown links and trailing-whitespace checks passed; `git diff --check` passed; `.ai/` is not ignored. No Android source changed and no Android build/test was run for this documentation-only task.

## 2026-12-24 16:40 +05:30 — Copilot — Channel video sorting

- **Task:** Add YouTube-style sort choices to channel Videos and refine the sort control/menu layout.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/ChannelEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/ChannelEngineTest.kt`; `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Carry NewPipe sort-page continuations through channel tab results; expose Latest and available choices such as Popular and Oldest; load the selected page; align and compact the themed dropdown. Added focused coverage for sort-option labels/order.
- **Checks:** `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain` succeeded. The isolated build `.\gradlew.bat -I local-test.init.gradle :app:assembleDebug --console=plain` succeeded and installed as `com.nuvioyt.app.localtest`; no production package was touched. Final on-device appearance and sort selection could not be checked because the connected phone was locked. `git diff --check` and a trailing-whitespace scan of the updated documentation and new test passed; only expected LF/CRLF conversion warnings were reported.

## 2026-12-24 16:44 +05:30 — Copilot — Channel pagination loader

- **Task:** Fix the channel list loader that could appear after a few videos and remain stuck.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`; `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Replaced a load-more effect keyed to its own loading state with a `snapshotFlow` observer of list position and page state. The fetch now continues independently of Compose recomposition and always clears the loading flag in `finally`.
- **Checks:** `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain` succeeded. No on-device retest was performed in this step.
- **About-page finding:** The cached NewPipe `ChannelInfo`/`ChannelExtractor` API exposes subscribers and description, but no total channel views, join date, or email. The request for additional About metadata is tracked as blocked pending confirmation of the desired fields.

## 2026-12-24 16:44 +05:30 — Copilot — Public channel total views

- **Task:** Display total channel views on the About tab.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/InnerTubeFeedClient.kt`; `app/src/main/java/com/nuvioyt/app/data/ChannelEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/InnerTubeFeedClientTest.kt`; `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added a no-cookie request to the channel's public YouTube About page, restricted to YouTube hosts, parsed the `aboutChannelViewModel.viewCountText`, cached the nullable result for 10 minutes, and load it only on the About tab. The screen shows loading and unavailable states. No email or other fields are fetched.
- **Checks:** `.\gradlew.bat :app:testDebugUnitTest --tests com.nuvioyt.app.data.InnerTubeFeedClientTest.parsesChannelTotalViewsFromPublicAboutMetadata --console=plain` passed; `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain` passed. A public YouTube channel About page was inspected to confirm the renderer field; no device UI retest was performed.

## 2026-12-24 19:07 +05:30 — Copilot — Rebuild private frosted-sheet release

- **Task:** Verify the translucent sheet implementation and install a fresh private release build.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/HomeScreen.kt`; temporary `local-private-release.init.gradle` (removed after build).
- **Changes:** Confirmed the Haze overlay uses a 26 dp blur, translucent tint, and edge highlight; rebuilt and installed the current app as `com.nuvioyt.app.localtest`, leaving production package untouched.
- **Checks:** `.\gradlew.bat -I local-private-release.init.gradle :app:testDebugUnitTest :app:assembleRelease --rerun-tasks --console=plain --no-daemon` succeeded in 5m 3s, including tests, R8, and `lintVitalRelease`. APK metadata reported `com.nuvioyt.app.localtest`. `adb install -r` succeeded; the app process and task were present on `SM_S921E` (`RZCY82GLMDN`). The in-call UI stayed top-resumed, so the fresh install was not visually exercised.

## 2026-12-24 19:30 +05:30 — Copilot — Playback soak attempt blocked by keyguard

- **Task:** Run the pending playback foreground-service/ANR device check on the user's now-free phone.
- **Files:** `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Recorded the installed private package and device lock state; left the playback task blocked pending manual unlock. No app source was changed.
- **Checks:** ADB confirmed `SM_S921E` (`RZCY82GLMDN`) connected and `com.nuvioyt.app.localtest` v0.3.2/code 33 installed. The phone was dozing and the UI hierarchy belonged to System UI/keyguard; no playback service/session was active. `dumpsys activity lastanr` reported `<no ANR has occurred since boot>`, a baseline only. No interactive playback flow or soak was performed.

## 2026-12-24 16:59 +05:30 — Copilot — Channel device smoke-check follow-up

- **Task:** Verify the new About total-view value and channel loading behavior on the isolated test app; attempt the remaining sort-menu check.
- **Files:** `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`; removed temporary `local-test.init.gradle`.
- **Changes:** Recorded the device observations and removed the temporary Gradle init script used to build the isolated `.localtest` package.
- **Checks:** The About tab displayed `3.6B views`; a separate unauthenticated public YouTube About-page request returned `3,609,491,558 views`. Scrolling the channel Videos list showed additional rows and no lingering loader after several swipes. A final attempt to inspect the sort menu found the phone at its lock screen, so Popular selection and final menu appearance remain unverified. Production package was not installed or changed.
- **Limitations:** The pagination check covered one channel and a short scroll smoke test only; it does not prove repeated page loads or sorting behavior.

## 2026-12-24 17:14 +05:30 — Antigravity — Global mixed search results

- **Task:** Implement YouTube-style mixed results (videos, channels, playlists) and type filter chips in global Search while keeping channel Videos tabs video-only.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/Models.kt`; `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/YouTubeEngineSearchTest.kt`; `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `SearchFilter` (`All`, `Videos`, `Channels`, `Playlists`) matching `YoutubeSearchQueryHandlerFactory` constants and `SearchResultItem` (`Video`, `Channel`, `Playlist`). Added `YouTubeEngine.search(query, filter)` using a single `SearchInfo.getInfo` request plus `internal fun mapSearchItems(items, filter)` that preserves provider order, deduplicates by `key`, skips blank channel/playlist entries, and defensively enforces the selected filter. Kept `YouTubeEngine.searchVideos(...)`, `ChannelEngine.kt`, and `ChannelScreen.kt` untouched. Updated `SearchScreen.kt` with a compact `NuvioChip` filter row under the search input when searching, immediate filter switching (350ms debounce only on query changes), `waiting` guard against stale results across filter switches, existing `VideoFeedCard` for videos, monochrome `SearchChannelRow` navigating via `onOpenChannel`, and `SearchPlaylistRow` matching `ChannelScreen` opening a `NuvioFloatingBottomSheet` powered by `ChannelEngine.loadPlaylistVideos`.
- **Checks:** `.\gradlew.bat :app:testDebugUnitTest --tests com.nuvioyt.app.data.YouTubeEngineSearchTest :app:assembleDebug --console=plain --no-daemon` passed; `git diff --check` exited 0 (only LF/CRLF notices on existing files). Live YouTube network responses and on-device Search UI/navigation were not tested.

## 2026-12-24 17:32 +05:30 — Antigravity — Fix search filter lag and add infinite lazy loading

- **Task:** Fix stale previous-tab items flashing during global Search filter switches, add infinite scroll pagination to global Search, and investigate why `All` showed video-only results on some queries.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/YouTubeEngineSearchTest.kt`; `.ai/CURRENT_STATE.md`; `.ai/TASKS.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `YouTubeEngine.SearchPage`, `searchPage(query, filter, page)` using `SearchInfo.getInfo`/`getMoreItems`, `mergeSearchResults` deduplicating appended pages while preserving order, and compact `Log.d` counts (`V/C/P`, `next`). Updated `SearchScreen.kt` with synchronous `selectFilter()` clearing uncached tabs immediately (eliminating stale previous-tab items during fetch), per-query in-memory `filterPages` cache for instant switches back to loaded tabs, and `snapshotFlow`-driven lazy loading with a spinner footer and empty-new-page stop guard. Added `mergeSearchResultsAppendsNewItemsWithoutDuplicatesInOrder` unit test.
- **Live probe finding:** Running `NewPipeExtractor-894ae97` directly confirmed `contentFilter = "all"` returns mixed items when YouTube emits `channelRenderer`/`playlistRenderer`/`lockupViewModel` (`t-series`: `V=19, C=1`; `mkbhd`: `V=14, C=1`; `mrbeast`: `V=18, C=2`; `lofi playlist`: `V=19, P=1`), and confirmed page 2 pagination works (`t-series [all]`, `t-series [channels]`, `lofi playlist [playlists]` all returned `p2=20, next2=true`). For queries like `arijit singh`, YouTube wraps the artist card in `officialCardViewModel`, which NewPipe does not extract, so `All` returns videos only (`V=19, C=0, P=0`). Separate type-specific searches were not concatenated.
- **Checks:** `.\gradlew.bat -I local-test.init.gradle :app:testDebugUnitTest --tests com.nuvioyt.app.data.YouTubeEngineSearchTest :app:assembleDebug --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 45s`); installed and launched `com.nuvioyt.app.localtest` on `RZCY82GLMDN` (`SM_S921E`) without touching production `com.nuvioyt.app`.

## 2026-12-24 17:34 +05:30 — Antigravity — Fix search placeholder wrapping

- **Task:** Keep the Search input placeholder on a single line so it doesn't expand the box height.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`; `.ai/CHANGELOG.md`.
- **Changes:** Shortened placeholder to `"Search videos, channels..."` and set `maxLines = 1`, `softWrap = false`, `overflow = TextOverflow.Ellipsis`.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 38s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`); production `com.nuvioyt.app` untouched.

## 2026-12-24 17:37 +05:30 — Antigravity — Remove Discover section from Search screen

- **Task:** Remove the redundant Discover section from Search so the idle screen is focused on the search box and recent searches.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Removed Discover catalog/length filter state, `NuvioDropdownChip`, `DiscoverPosterCard`, `SkeletonGridRow`, animated Discover header switch, and unused imports (~300 lines). Kept `feeds: TasteStore.FeedData? = null` for caller compatibility (`MainActivity.kt` untouched). Shows up to 8 recent searches when unfocused (all when focused) or a minimal empty prompt (`Search videos, channels, or playlists`) when history is empty.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 39s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`); production `com.nuvioyt.app` untouched. `git diff --check` passed.

## 2026-12-24 17:40 +05:30 — Antigravity — Add YouTube-style search autosuggestions

- **Task:** Add live autocomplete suggestions to global Search using NewPipe's `suggestionExtractor`.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/YouTubeEngineSearchTest.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `SearchSuggestion`, `searchSuggestions(query)` backed by `service.suggestionExtractor.suggestionList`, and pure `mergeSearchSuggestions(...)` prioritizing up to 3 matching recent searches with case-insensitive deduplication (limit 10). Updated `SearchScreen.kt` to show suggestions while `isSearchFocused && query.isNotBlank()` (180ms debounce, diagonal arrow to insert query into box without losing focus), submit search explicitly via keyboard Search / tapping a suggestion / tapping a recent search (`submitSearch`), hide filter chips during suggestion typing, and keep cached results intact if focus is dismissed. Added two unit tests for `mergeSearchSuggestions`.
- **Checks:** `.\gradlew.bat -I local-test.init.gradle :app:testDebugUnitTest --tests com.nuvioyt.app.data.YouTubeEngineSearchTest :app:assembleDebug --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 43s`); installed and launched `com.nuvioyt.app.localtest` on `RZCY82GLMDN` (`SM_S921E`). On-device live suggestion fetching and UX remain pending user verification.

## 2026-12-24 17:55 +05:30 — Antigravity — Fast cached universal Home feed

- **Task:** Cut cold-start Home feed load time (8 parallel searches → 1–2 + disk cache), remove hardcoded personal taste niches (`Bhojpuri`, `90s Jhankar`, `Arijit & Hindi`), and replace Settings → Home & Feed default tabs with universal categories.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/AppSettingsStore.kt`; `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/data/TasteStore.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/HomeScreen.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SettingsScreen.kt`; `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `app/src/test/java/com/nuvioyt/app/data/TasteStoreFeedTest.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/TASKS.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `HomeTabs` (`For You`, `Trending`, `Music`, `Gaming`, `Podcasts`, `Tech`) and normalized legacy saved values to `For You`. Added `YouTubeEngine.loadKioskVideos(kioskId)` using live-verified NewPipe kiosks (`trending_gaming`: 50 items, `trending_podcasts_episodes`: 100 items) with search fallbacks. Made `TasteStore.FeedData` `@Serializable` with `filesDir/home_cache.json` atomic disk caching; `loadFeeds` now loads only the active tab (1–2 calls, no redundant background category fetches on startup or signed-in Home). Relaxed `cleanCandidates` to remove the 15-minute duration ceiling and `OFF_TOPIC_RE` while keeping `skipShortsInFeed`, `SPAM_RE`, live filtering, blocked channels, and dedup. Updated `MainActivity` to display cached Home immediately and refresh silently in the background; updated `SettingsScreen` to trigger `onFeedSourceChanged()` when switching default tab; updated `HomeScreen` to read `feeds?.forYou` and pass `defaultHomeTab` into `loadMoreHomeVideos`.
- **Checks:** Full `.\gradlew.bat -I local-test.init.gradle :app:testDebugUnitTest :app:assembleDebug --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 1m 17s`, including new `TasteStoreFeedTest`); installed and launched `com.nuvioyt.app.localtest` on `RZCY82GLMDN` (`SM_S921E`). On-device live verification pending.

## 2026-12-24 18:07 +05:30 — Antigravity — Library header dropdown and Watch Later rename

- **Task:** Replace the horizontal Library pill strip with a compact right-aligned section dropdown (`History` default) and rename `Saved` to `Watch Later` to match `VideoOptionsSheet`.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/LibraryScreen.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Replaced the scrolling `NuvioChip` strip with a compact themed `DropdownMenu` (`History`, `Downloads`, `Watch Later`, `Liked`, `Playlists`) matching `ChannelScreen`'s sort menu styling, with item counts inside the menu and a slim contextual sub-row for counts/`Clear`/`New`/`All playlists`. Updated the empty-state message for tab 2 to `"No videos in Watch Later yet"`.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 36s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed. On-device visual check pending.

## 2026-12-24 18:12 +05:30 — Antigravity — Redesign Library header dropdown

- **Task:** Replace the plain Material `DropdownMenu` look in `LibraryScreen` with a sleek Nuvio/Linear-style floating menu and pill trigger.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/LibraryScreen.kt`; `.ai/CHANGELOG.md`.
- **Changes:** Updated the trigger to a rounded pill with leading section icon and animated rotating chevron (`0° -> 180°`). Used Material3 `DropdownMenu`'s native `shape` (`18.dp`), `containerColor`, `border` (`NuvioSurfaceEdge`), `tonalElevation = 0.dp`, `shadowElevation = 16.dp`, and `offset = DpOffset(0.dp, 8.dp)` to eliminate the outer square surface box. Added rounded icon chips per section, pill count badges, hairline divider grouping `History`/`Downloads`/`Watch Later` from `Liked`/`Playlists`, and aligned active check indicator.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 33s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed.

## 2026-12-24 18:14 +05:30 — Antigravity — Replace Library DropdownMenu with NuvioFloatingBottomSheet

- **Task:** Replace the anchored Material `DropdownMenu` in `LibraryScreen` with the app's native floating bottom sheet for consistent styling and cleaner header balance.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/LibraryScreen.kt`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Replaced `DropdownMenu` with `NuvioFloatingBottomSheet` + `NuvioSheetActionRow` + `NuvioSheetDivider` (`History`, `Downloads`, `Watch Later`, divider, `Liked`, `Playlists`) with subtitles and check indicator. Simplified the header trigger to a quiet `surface`-filled `10.dp` rounded pill (`History ▾`) and tightened the contextual sub-row spacing by replacing `TextButton` with compact clickable `Text`.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 30s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed. Screenshot attempt saw screen off / AOD (`61%` charging), so visual verification remains with user.

## 2026-12-24 18:16 +05:30 — Antigravity — Auto-switch Library to Downloads when offline

- **Task:** Keep `History` as default online, auto-select `Downloads` when offline, and restore `History` on reconnect unless user manually picked another section.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/LibraryScreen.kt`; `.ai/CHANGELOG.md`.
- **Changes:** Initialized `tab` to `1` (`Downloads`) when offline or `openDownloadsToken > 0`, else `0` (`History`). Added `LaunchedEffect(isOnline)` with `autoSwitchedOffline` tracking; manual selection in the sheet clears the flag so user choice is never overridden.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 40s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed.

## 2026-12-24 18:22 +05:30 — Antigravity — Fix Home Hero touch bleed on other tabs and overlays

- **Task:** Fix bug where tapping empty header areas on Search, Subs, Library, or overlays opened Home's Hero video underneath.
- **Files:** `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Hidden tabs used `drawWithContent { if (isActive) drawContent() }`, which skipped drawing without blocking hit-testing. Added `blockAllPointers()` (`PointerEventPass.Initial`) to inactive tabs and the tabs container whenever Settings/Login/Channel/Playlist/Player overlays are open, plus `consumeUnhandledTaps()` on the active tab wrapper so unhandled header/empty-space taps never leak to hidden tabs underneath.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 50s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed. On-device check pending user verification.

## 2026-12-24 18:26 +05:30 — Antigravity — Fix false offline flash after returning from background

- **Task:** Stop the app from briefly showing offline when resumed from background/Doze while internet is connected.
- **Files:** `app/src/main/java/com/nuvioyt/app/data/NetworkMonitor.kt`; `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `NetworkMonitor.refresh()` call in `MainActivity.onResume()`. In `NetworkMonitor`, kept online transitions immediate (0ms), debounced offline transitions by 1.5s (`scheduleOfflineConfirm`), ignored `onLost` for stale networks when a newer `activeNetwork` exists, classified fresh `NetworkCapabilities` directly in `onCapabilitiesChanged`, added `TRANSPORT_VPN` fallback, and made `mainHandler` lazy for JVM unit tests.
- **Checks:** Full `.\gradlew.bat -I local-test.init.gradle :app:testDebugUnitTest :app:assembleDebug --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 40s`); installed and launched `com.nuvioyt.app.localtest` on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed. On-device background/resume verification pending.

## 2026-12-24 18:32 +05:30 — Antigravity — Set popup sheets to 60% opacity

- **Task:** Make all popup sheets translucent at 60% opacity.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/WatchPartySheet.kt`; `.ai/CHANGELOG.md`.
- **Changes:** Changed `NuvioFloatingBottomSheet` background and the landscape `WatchPartySideSheet` surface color from `palette.surfaceSheet` to `palette.surfaceSheet.copy(alpha = 0.60f)`.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 32s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed.

## 2026-12-24 18:35 +05:30 — Antigravity — Match popup sheet frosted glass blur to FloatingNavigationBar

- **Task:** Give all popup sheets the same frosted translucent blur effect as `FloatingNavigationBar` / `GlassBarSurface` instead of plain opacity.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/WatchPartySheet.kt`; `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `NavbarGlassBase` (`#1C1C1E`), `NavbarGlassEdge` (`0.27f -> 0.04f` white vertical gradient), and `LocalHazeState`. Applied real Android 12+ cross-window frosted blur (`FLAG_BLUR_BEHIND`, `blurBehindRadius = 24.dp`) on `NuvioFloatingBottomSheet`'s Dialog window with `55%` tint and `28%` scrim (`82%` fallback when blur is unavailable/disabled). Provided `hazeState` via `LocalHazeState` in `MainActivity.kt` so the in-window landscape `WatchPartySideSheet` uses Haze `hazeEffect(blurRadius = 24.dp)`.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 39s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed.

## 2026-12-24 18:55 +05:30 — Antigravity — Smooth sheet drag-dismiss exit and install private R8 release APK

- **Task:** Fix the ~30% slowdown pause right before sheets disappear during drag-dismiss, then build and install a private R8 release APK on the connected phone.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Replaced default decelerating `tween(160)` on drag-dismiss with `FastOutLinearInEasing` (`150ms`) targeting the sheet's actual measured height (`onSizeChanged`), and skipped the redundant `slideOutVertically` (`ExitTransition.None`) when `isDismissingByDrag` is true.
- **Checks:** `.\gradlew.bat -I <scratch>\local-test.init.gradle :app:testDebugUnitTest :app:assembleRelease --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 4m 8s`, including `lintVitalRelease` and R8 minification; only pre-existing `NuvioYTApp.kt:33` deprecation and Rhino `META-INF/services/javax.script.ScriptEngineFactory` warning). Verified `applicationId: com.nuvioyt.app.localtest` (`variantName: release`), installed over `com.nuvioyt.app.localtest`, and launched on `RZCY82GLMDN` (`SM_S921E`). Production `com.nuvioyt.app` untouched. On-device visual verification pending.

## 2026-12-24 18:40 +05:30 — Antigravity — Switch popup sheets to in-window Haze frosted glass blur

- **Task:** Fix unblurred transparency seen on live screenshot of `ModalBottomSheet` (`FLAG_BLUR_BEHIND` had no effect on One UI dialog windows).
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Added `NuvioSheetOverlayHost`, `NuvioSheetOverlayLayer`, and `LocalSheetOverlayHost` so `NuvioFloatingBottomSheet` renders inside the same Compose window as a full-screen `sheetHazeState` `hazeSource` wrapping tabs, navbar, overlays, and `PlayerScreen`. Uses real Haze `hazeEffect(blurRadius = 26.dp, backgroundColor = #1C1C1E, tints = [HazeTint(#1C1C1E @ 0.58f)], noiseFactor = 0f)` plus `NavbarGlassEdge`, `BackHandler`, scrim dismiss, `imePadding()`, `navigationBarsPadding()`, and slide/fade animations (retaining `lastEntry` during exit). Kept `LocalHazeState` pointing to `hazeState` (tabs) so `WatchPartySideSheet` avoids any self-blur cycle.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 50s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed. Post-install screenshot attempt hit AOD/screen-off (`23 KB`), so visual verification of the new Haze blur remains pending user check.

## 2026-12-24 18:44 +05:30 — Antigravity — Blur inline preview video behind sheets and add drag-to-dismiss

- **Task:** Fix playing inline preview video appearing unblurred behind frosted glass sheets and restore smooth slide-down-to-dismiss on `NuvioSheetOverlayLayer`.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/screens/HomeScreen.kt`; `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Replaced raw `PlayerView(ctx)` (`SurfaceView`, which punches a hardware hole beneath Compose so Haze cannot blur it) in `HomeScreen.kt` with `R.layout.vision_player_view` (`app:surface_type="texture_view"`), matching `PlayerScreen.kt`. Added vertical drag-to-dismiss (`Animatable` offset, `draggable`, and `NestedScrollConnection` so inner scrollable sheets still scroll normally and pull down once at top; dismisses past `96.dp` or `650.dp/s` flick, springs back otherwise).
- **Checks:** Prior live Library screenshot confirmed real Haze frosted blur renders cleanly over static UI. Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 36s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed. On-device check over playing inline video and drag-to-dismiss pending user confirmation.

## 2026-12-24 18:47 +05:30 — Antigravity — Fix sheet drag-dismiss snap-back animation

- **Task:** Stop `NuvioSheetOverlayLayer` from snapping back up before closing when dragged down to dismiss.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `.ai/CHANGELOG.md`.
- **Changes:** Only reset `dragOffsetY.snapTo(0f)` when a new sheet opens (`if (active != null)`), never when `active` becomes `null`. On dismiss drag/flick, animate `dragOffsetY` smoothly downward off screen (`160ms`) before invoking `onDismiss`.
- **Checks:** Isolated `com.nuvioyt.app.localtest` `:app:assembleDebug` (`BUILD SUCCESSFUL in 39s`), installed and launched on `RZCY82GLMDN` (`SM_S921E`). `git diff --check` passed.

## 2026-12-24 18:55 +05:30 — Antigravity — Smooth sheet drag-dismiss exit and install private R8 release APK

- **Task:** Fix the ~30% slowdown pause right before sheets disappear during drag-dismiss, then build and install a private R8 release APK on the connected phone.
- **Files:** `app/src/main/java/com/nuvioyt/app/ui/nuvio/components/NuvioPrimitives.kt`; `.ai/CURRENT_STATE.md`; `.ai/CHANGELOG.md`; `.ai/HANDOFF.md`.
- **Changes:** Replaced default decelerating `tween(160)` on drag-dismiss with `FastOutLinearInEasing` (`150ms`) targeting the sheet's actual measured height (`onSizeChanged`), and skipped the redundant `slideOutVertically` (`ExitTransition.None`) when `isDismissingByDrag` is true.
- **Checks:** `.\gradlew.bat -I <scratch>\local-test.init.gradle :app:testDebugUnitTest :app:assembleRelease --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 4m 8s`, including `lintVitalRelease` and R8 minification; only pre-existing `NuvioYTApp.kt:33` deprecation and Rhino `META-INF/services/javax.script.ScriptEngineFactory` warning). Verified `applicationId: com.nuvioyt.app.localtest` (`variantName: release`), installed over `com.nuvioyt.app.localtest`, and launched on `RZCY82GLMDN` (`SM_S921E`). Production `com.nuvioyt.app` untouched.

## 2026-12-24 19:49 +05:30 — Copilot — Prepare VISION 0.4.0-rc.1

- **Task:** Prepare an isolated release candidate from the current unreleased feature set and improve handling/diagnostics for YouTube `LOGIN_REQUIRED`.
- **Files:** `app/build.gradle.kts`; `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/player/PlayerHost.kt`; `app/src/test/java/com/nuvioyt/app/data/YouTubeEnginePlaybackFailureTest.kt`; `.ai/`.
- **Changes:** Set candidate metadata to `0.4.0-rc.1` / version code `34`. The player now shows actionable sign-in/network guidance for the verification challenge while Sentry keeps the original exception, adds a searchable challenge tag, and records fallback trigger, cookie availability as a boolean, attempt count, and client outcomes. No cookie values, IPs, or SSIDs are recorded.
- **Checks:** `.\gradlew.bat -I local-private-rc.init.gradle :app:testDebugUnitTest :app:assembleRelease --rerun-tasks --console=plain --no-daemon` passed (`BUILD SUCCESSFUL in 4m 36s`, including R8 and `lintVitalRelease`). APK metadata confirmed `com.nuvioyt.app.localtest`, `0.4.0-rc.1`, code `34`; installation and launch succeeded on `SM_S921E` (`RZCY82GLMDN`) without changing production. The app process remained alive and no fresh fatal-exception line appeared in the checked log tail.
- **Pending:** Local signing credentials were unavailable, so this isolated APK used debug signing. Search loaded a `t-series` query and showed all four filters; filter-switch automation then failed to obtain an idle UI tree and focus moved away from NuvioYT, so the test stopped. The RC branch is pushed, but no stable or RC GitHub tag has been created.
