# Privacy Policy

**Document version:** Draft 1.1
**Proposed effective date:** 2026-12-25; this draft is not effective until published.

This draft describes data flows verified in the VISION Android application, its supplied Watch Party integration, and the VISION website. Actual third-party handling is governed by each provider's policies and the backend configuration used by a particular build.

## 1. Data Collection and Processing

VISION does not require a first-party account for playback, local recommendations, playlists, or downloads. Searches, viewing history, saved and liked items, subscriptions, playback positions, and recommendation signals are maintained on the device for the app's library and recommendations.

If you choose to connect a YouTube session, VISION captures session cookies from the YouTube sign-in WebView and stores the captured cookie string encrypted with Android Keystore AES-GCM. The session is optional and is used for authenticated YouTube feed and related-content requests. You can disconnect it from Settings; doing so removes the stored session and clears WebView cookies.

If you use Watch Party in a build configured with Supabase, the app creates or uses an anonymous service identity and sends the room code, display name, video metadata, playback state, membership information, and chat messages needed for the room. Watch Party is optional and is not required for ordinary playback.

## 2. Local Storage and Retention

VISION stores settings and local taste/library data in app-private storage. Downloaded media is also stored in app-private storage for offline playback. You can clear history and searches from Settings, remove library items or downloads in the app, disconnect the optional YouTube session, or clear all app data/uninstall through Android.

The Android manifest allows system app backup. Whether app data is included in a device backup depends on Android and the backup provider's settings; VISION does not control that behavior. No dedicated remote synchronization of the local history or playlists was identified.

The supplied Watch Party database functions give rooms an expiry and include cleanup of chat messages older than seven days. The timing and completeness of remote deletion depend on the Supabase project and its deployment/maintenance; VISION cannot verify retention settings for a project operated by someone else.

## 3. Network Requests and Third-Party Services

Network requests necessarily disclose connection information such as your IP address and request metadata to the service receiving each request. Depending on features used, VISION communicates with:

- **YouTube / Google:** video discovery, search, metadata, comments, playback and optional authenticated feed requests. When you connect a YouTube session, the app sends its cookies only to YouTube endpoints; the app's playback client does not send those cookies to `googlevideo.com` media URLs. YouTube's own privacy policy and terms apply.
- **SponsorBlock:** when enabled, the app sends the first four hexadecimal characters of the SHA-256 hash of a video ID, plus the requested segment categories. The full ID is matched locally; account cookies are not sent.
- **LRCLIB:** when lyrics are requested, the app sends a search query derived from the video title and artist metadata. The returned results are ranked locally using duration; account cookies are not sent.
- **GitHub:** the updater checks public release information and may download a release APK. Account cookies are not sent.
- **Supabase:** only when Watch Party is used in a configured build, the app uses the configured Supabase project for anonymous authentication, room/member/playback state, realtime updates, and chat.
- **Sentry:** the app initializes error diagnostics with default PII collection disabled, stack traces enabled, and performance tracing configured at a 20% sample rate. Some captured player errors include a video identifier and playback context. Diagnostic events may contain technical information from the app, device, and error; disabling default PII is not a guarantee that every event is free of personal data. No in-app diagnostics opt-out was identified.

Third-party providers may process request data under their own privacy policies and retention practices. VISION does not control those practices.

## 4. Website Analytics

When a Google Analytics 4 measurement ID is configured for the website, the analytics script is loaded only after you choose to allow analytics. The website sends page-view events and click events for APK download links and links to the project's GitHub repository. Google Analytics may use cookies or similar browser storage and process visited page URLs, referrers, browser and device information, approximate region, and event data. No information that directly identifies you is intentionally sent. Additional events may depend on the Google Analytics property's Enhanced Measurement settings.

Your choice is stored in your browser's local storage. Rejecting analytics, or changing your choice to reject in Cookie settings, prevents future analytics collection through this website. Data already sent may remain with Google under the property's retention settings and Google's policies. Google Analytics is provided by Google; see [Google's Privacy Policy](https://policies.google.com/privacy).

## 5. Permissions

The app declares these Android permissions for its features:

- **Internet and network state:** make requests to YouTube and the optional third-party services described above and detect connectivity.
- **Wake lock:** support active playback.
- **Foreground services:** maintain media playback and run background downloads.
- **Notifications:** show playback/download status and download completion where notifications are allowed by the user and Android.
- **Request package installs:** allow Android's package installer to be opened for an APK obtained through the in-app updater. Android may require the user to permit installs from this source.

The manifest does not declare shared-storage or media-library read permissions. Downloaded media is stored in app-private storage.

## 6. Diagnostics and Analytics

Sentry is used for error reporting and sampled performance tracing as described above. The app does not initialize Firebase Analytics or an advertising SDK in the inspected application code. This statement is limited to the inspected app implementation and does not describe data collected by YouTube, Android, or other third-party providers.

## 7. Security

Optional YouTube cookies are encrypted using Android Keystore AES-GCM before being written to app-private storage. Other local files use app-private storage. These measures do not guarantee that data is immune to device compromise, operating-system backup, or all security risks.

## 8. Your Choices and Rights

You can use core playback without connecting a YouTube session, turn SponsorBlock off in Playback settings, avoid Watch Party, and manage local history, searches, library entries, and downloads in the app. You can disconnect the YouTube session in Settings or clear VISION's app data in Android settings. On the website, you can reject analytics or change your choice using Cookie settings in the footer.

Rights relating to data held by YouTube, GitHub, SponsorBlock, LRCLIB, Sentry, or a Supabase project are governed by the relevant provider and applicable law. Contact the relevant provider or the operator of the configured Supabase project for requests concerning data they hold.

## 9. Changes to This Policy

The project may revise this policy when the app or its data flows change. A new version and effective date should be supplied by the maintainer when the document is formally published.

## 10. Contact

You can contact the maintainer at [iaminsanexdev@gmail.com](mailto:iaminsanexdev@gmail.com). The project repository is [github.com/aniirudhhh/vision-yt](https://github.com/aniirudhhh/vision-yt). Public issues are not a private support channel; do not post sensitive information there.

## Maintainer Review Required

Before treating this draft as final, the maintainer should confirm the deployed Supabase project's actual retention and operator details, configure and review the website's Google Analytics property settings, and review applicable requirements for the jurisdictions where VISION is distributed. No governing-law jurisdiction is specified. The proposed date does not make this draft effective before publication.
