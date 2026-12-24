# Project Tasks

Use the status groups below as the single task list. Priorities: `P0` urgent, `P1` high, `P2` normal, `P3` low. Give each task a stable ID and explicit acceptance criteria. Update or remove stale entries instead of duplicating completed work.

## Pending

None currently recorded.

## In Progress

### RELEASE-0.4.0-RC1 — Prepare and verify the 0.4.0 release candidate

- **Priority:** P1
- **Status:** IN PROGRESS — candidate is committed on `release/0.4.0-rc.1`; local build/install and the Search landing screen succeeded. Remaining interactive device QA and RC publication are pending.
- **Responsible agent:** Copilot
- **Relevant files/modules:** `app/build.gradle.kts`; release workflow; Search, Home, channel, and player flows
- **Dependencies:** `SEARCH-MIXED-DEVICE`, `CHANNEL-SORT-DEVICE`, `ANR-FGS-SOAK`
- **Acceptance criteria:** Keep the candidate at `0.4.0-rc.1` / code `34`; full unit tests and optimized release build pass; install only as `com.nuvioyt.app.localtest`; complete on-device smoke checks before stable tagging; use CI release signing for any GitHub release. Build/install and initial Search results passed. Filter switching and other interactive checks remain unverified; the release branch is committed but not pushed or tagged.

### CHANNEL-SORT-DEVICE — Verify channel sort selection and compact menu on-device

- **Priority:** P2
- **Status:** IN PROGRESS
- **Responsible agent:** Unassigned
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`; isolated `.localtest` app
- **Dependencies:** `CHANNEL-SORT-001`
- **Acceptance criteria:** On an unlocked test device, inspect the final compact right-aligned sort menu, select Popular, and verify the displayed results change. Verify subsequent-page loading remains in the selected order when practical. Record device/build and actual observations; do not install the production package.

### ANR-FGS-SOAK — Verify playback service ANR mitigation beyond a short smoke test

- **Priority:** P2
- **Status:** BLOCKED — no playback flow has been tested; resume only when the test app is available in the foreground. Do not bypass keyguard or interact with another app.
- **Responsible agent:** Unassigned
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/player/PlaybackService.kt`; on-device playback and Android ANR logs
- **Dependencies:** None
- **Acceptance criteria:** On a test build, repeat playback start, pause/resume, and stop flows; verify the service reaches foreground promptly and inspect device ANR events after a meaningful observation period. Record device/build, test duration, and results in the handoff. Do not claim broad device coverage from one device.
- **Latest check:** On `SM_S921E` (`RZCY82GLMDN`), `com.nuvioyt.app.localtest` v0.4.0-rc.1/code 34 is installed and its process is alive. Device UI focus moved away from the test app during Search automation; no playback service/session or playback lifecycle flow was tested. The earlier no-ANR-since-boot baseline is not playback verification.

### SEARCH-MIXED-DEVICE — Verify global mixed search on-device

- **Priority:** P2
- **Status:** IN PROGRESS
- **Responsible agent:** Unassigned
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`
- **Dependencies:** `SEARCH-MIXED-001`
- **Acceptance criteria:** On the updated isolated `.localtest` build (`SM_S921E`), verify filter switches clear stale items immediately and cached switches are instant, scroll past 20 items to confirm infinite lazy loading appends new pages without duplicates, search a mixed query (e.g. `t-series`, `mkbhd`, `lofi playlist`) under `All`, open a channel and a playlist preview sheet, and confirm channel Videos tabs remain video-only. Note `arijit singh`-style artist queries legitimately return videos only under NewPipe `all` because YouTube emits `officialCardViewModel`. **Latest check:** `t-series` results and All/Videos/Channels/Playlists chips rendered on RC; the subsequent filter-switch UI dump failed and was stopped when focus moved away from NuvioYT.

## Completed

### AI-MEMORY-001 — Add shared repository-based agent memory and handoff

- **Priority:** P2
- **Status:** COMPLETE
- **Responsible agent:** Copilot
- **Relevant files/modules:** `AGENTS.md`; `.github/copilot-instructions.md`; `.ai/`
- **Dependencies:** None
- **Acceptance criteria:** Shared context/state/changelog/task/decision/handoff docs exist; Copilot points to the central protocol; Antigravity can discover root `AGENTS.md`; Git and test safety rules are documented; no app source behavior changed.

### CHANNEL-SORT-001 — Add native channel video sorting

- **Priority:** P2
- **Status:** COMPLETE
- **Responsible agent:** Copilot
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/data/ChannelEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/ChannelEngineTest.kt`
- **Dependencies:** None
- **Acceptance criteria:** Expose Latest and available NewPipe server sort options; selecting an option requests its sort page; show the control only for channel Videos when alternate options exist; keep the control right-aligned and compact; focused unit test and debug build pass. On-device network selection and final menu appearance are tracked separately in `CHANNEL-SORT-DEVICE`.

### CHANNEL-LAZY-001 — Prevent channel pagination loader from cancelling its own fetch

- **Priority:** P2
- **Status:** COMPLETE
- **Responsible agent:** Copilot
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`
- **Dependencies:** None
- **Acceptance criteria:** Load-more observation does not key/cancel itself on `isLoadingMore`; pages are requested as the list approaches its end, results append without duplicates, and the loading flag resets even if a request is cancelled. Debug unit tests/build pass. On one channel in the isolated `.localtest` app, several scrolls showed additional video rows with no lingering loader; repeated pagination across channels/sorts remains unverified.

### CHANNEL-ABOUT-METRICS — Add public channel total views to About

- **Priority:** P2
- **Status:** COMPLETE
- **Responsible agent:** Copilot
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/data/ChannelEngine.kt`; `app/src/main/java/com/nuvioyt/app/data/InnerTubeFeedClient.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/ChannelScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/InnerTubeFeedClientTest.kt`
- **Dependencies:** None
- **Acceptance criteria:** Fetch only public YouTube About HTML when About is opened; validate YouTube host before requesting; parse only total view count; cache for 10 minutes; show loading and unavailable states; parser and host validation tests pass. No contact email is fetched. On the isolated app, the displayed `3.6B views` matched the public channel page's `3,609,491,558 views`.

### SEARCH-MIXED-001 — Add YouTube-style mixed results to global Search

- **Priority:** P2
- **Status:** COMPLETE
- **Responsible agent:** Antigravity
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/data/Models.kt`; `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SearchScreen.kt`; `app/src/test/java/com/nuvioyt/app/data/YouTubeEngineSearchTest.kt`
- **Dependencies:** None
- **Acceptance criteria:** Global Search `All` queries NewPipe once (`contentFilter = "all"`) and preserves interleaved provider order of videos, channels, and playlists; `Videos`, `Channels`, and `Playlists` chips filter via provider query plus defensive mapper filtering; videos use `VideoFeedCard`, channels navigate via `onOpenChannel`, playlists open a `NuvioFloatingBottomSheet` via `ChannelEngine.loadPlaylistVideos`; `YouTubeEngine.searchVideos` and channel pages stay video-only; focused JVM tests and `:app:assembleDebug` pass. Live/device verification tracked in `SEARCH-MIXED-DEVICE`.

### HOME-FAST-UNIVERSAL-001 — Fast disk-cached universal Home feed

- **Priority:** P2
- **Status:** COMPLETE
- **Responsible agent:** Antigravity
- **Relevant files/modules:** `app/src/main/java/com/nuvioyt/app/data/AppSettingsStore.kt`; `app/src/main/java/com/nuvioyt/app/data/YouTubeEngine.kt`; `app/src/main/java/com/nuvioyt/app/data/TasteStore.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/HomeScreen.kt`; `app/src/main/java/com/nuvioyt/app/ui/screens/SettingsScreen.kt`; `app/src/main/java/com/nuvioyt/app/MainActivity.kt`; `app/src/test/java/com/nuvioyt/app/data/TasteStoreFeedTest.kt`
- **Dependencies:** None
- **Acceptance criteria:** Removed hardcoded `Bhojpuri` / `90s Jhankar` / `Arijit & Hindi` defaults in favor of `HomeTabs` (`For You`, `Trending`, `Music`, `Gaming`, `Podcasts`, `Tech`) with legacy normalization; startup loads only the active tab (1–2 calls instead of 8); `home_cache.json` provides instant cached Home rendering with silent background refresh; `cleanCandidates` drops the 15-min cap and `OFF_TOPIC_RE` while keeping `skipShortsInFeed` and `SPAM_RE`; full `:app:testDebugUnitTest` and `:app:assembleDebug` pass.

## Blocked

None currently recorded.
