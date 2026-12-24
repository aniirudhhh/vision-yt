import { DOC_DATES } from "@/lib/site";

export type LegalBlock =
  | { type: "p"; text: string }
  | { type: "ul"; items: string[] };

export type LegalSection = {
  id: string;
  title: string;
  blocks: LegalBlock[];
};

export type LegalDoc = {
  title: string;
  version: string;
  effective: string;
  lastUpdated: string;
  /** Shown above section 1. */
  intro: string[];
  /** Rendered after the numbered sections as a distinct notice. */
  notice?: { title: string; body: string };
  sections: LegalSection[];
};

/**
 * Privacy Policy content, transcribed from the project's PRIVACY_POLICY.md
 * (Draft 1.1). Wording is preserved; formatting only is adapted for the web.
 */
export const privacyDoc: LegalDoc = {
  title: "Privacy Policy",
  version: DOC_DATES.privacy.version,
  effective: `${DOC_DATES.privacy.effective} — not effective until published`,
  lastUpdated: DOC_DATES.privacy.lastUpdated,
  intro: [
    "This draft describes data flows verified in the VISION Android application, its supplied Watch Party integration, and the VISION website. Actual third-party handling is governed by each provider's policies and the backend configuration used by a particular build.",
  ],
  sections: [
    {
      id: "collect",
      title: "Data Collection and Processing",
      blocks: [
        {
          type: "p",
          text: "VISION does not require a first-party account for playback, local recommendations, playlists, or downloads. Searches, viewing history, saved and liked items, subscriptions, playback positions, and recommendation signals are maintained on the device for the app's library and recommendations.",
        },
        {
          type: "p",
          text: "If you choose to connect a YouTube session, VISION captures session cookies from the YouTube sign-in WebView and stores the captured cookie string encrypted with Android Keystore AES-GCM. The session is optional and is used for authenticated YouTube feed and related-content requests. You can disconnect it from Settings; doing so removes the stored session and clears WebView cookies.",
        },
        {
          type: "p",
          text: "If you use Watch Party in a build configured with Supabase, the app creates or uses an anonymous service identity and sends the room code, display name, video metadata, playback state, membership information, and chat messages needed for the room. Watch Party is optional and is not required for ordinary playback.",
        },
      ],
    },
    {
      id: "storage",
      title: "Local Storage and Retention",
      blocks: [
        {
          type: "p",
          text: "VISION stores settings and local taste or library data in app-private storage. Downloaded media is also stored in app-private storage for offline playback. You can clear history and searches from Settings, remove library items or downloads in the app, disconnect the optional YouTube session, or clear all app data or uninstall through Android.",
        },
        {
          type: "p",
          text: "The Android manifest allows system app backup. Whether app data is included in a device backup depends on Android and the backup provider's settings; VISION does not control that behavior. No dedicated remote synchronization of the local history or playlists was identified.",
        },
        {
          type: "p",
          text: "The supplied Watch Party database functions give rooms an expiry and include cleanup of chat messages older than seven days. The timing and completeness of remote deletion depend on the Supabase project and its deployment and maintenance; VISION cannot verify retention settings for a project operated by someone else.",
        },
      ],
    },
    {
      id: "network",
      title: "Network Requests and Third-Party Services",
      blocks: [
        {
          type: "p",
          text: "Network requests necessarily disclose connection information such as your IP address and request metadata to the service receiving each request. Depending on features used, VISION communicates with:",
        },
        {
          type: "ul",
          items: [
            "YouTube / Google — video discovery, search, metadata, comments, playback and optional authenticated feed requests. When you connect a YouTube session, the app sends its cookies only to YouTube endpoints; the app's playback client does not send those cookies to googlevideo.com media URLs. YouTube's own privacy policy and terms apply.",
            "SponsorBlock — when enabled, the app sends the first four hexadecimal characters of the SHA-256 hash of a video ID, plus the requested segment categories. The full ID is matched locally; account cookies are not sent.",
            "LRCLIB — when lyrics are requested, the app sends a search query derived from the video title and artist metadata. The returned results are ranked locally using duration; account cookies are not sent.",
            "GitHub — the updater checks public release information and may download a release APK. Account cookies are not sent.",
            "Supabase — only when Watch Party is used in a configured build, the app uses the configured Supabase project for anonymous authentication, room, member and playback state, realtime updates, and chat.",
            "Sentry — the app initializes error diagnostics with default PII collection disabled, stack traces enabled, and performance tracing configured at a 20% sample rate. Some captured player errors include a video identifier and playback context. Diagnostic events may contain technical information from the app, device, and error; disabling default PII is not a guarantee that every event is free of personal data. No in-app diagnostics opt-out was identified.",
          ],
        },
        {
          type: "p",
          text: "Third-party providers may process request data under their own privacy policies and retention practices. VISION does not control those practices.",
        },
      ],
    },
    {
      id: "website-analytics",
      title: "Website Analytics",
      blocks: [
        {
          type: "p",
          text: "When a Google Analytics 4 measurement ID is configured for the website, the analytics script is loaded only after you choose to allow analytics. The website sends page-view events and click events for APK download links and links to the project's GitHub repository. Google Analytics may use cookies or similar browser storage and process visited page URLs, referrers, browser and device information, approximate region, and event data. No information that directly identifies you is intentionally sent. Additional events may depend on the Google Analytics property's Enhanced Measurement settings.",
        },
        {
          type: "p",
          text: "Your choice is stored in your browser's local storage. Rejecting analytics, or changing your choice to reject in Cookie settings, prevents future analytics collection through this website. Data already sent may remain with Google under the property's retention settings and Google's policies. Google Analytics is provided by Google; see Google's Privacy Policy at policies.google.com/privacy.",
        },
      ],
    },
    {
      id: "permissions",
      title: "Permissions",
      blocks: [
        {
          type: "p",
          text: "The app declares these Android permissions for its features:",
        },
        {
          type: "ul",
          items: [
            "Internet and network state — make requests to YouTube and the optional third-party services described above and detect connectivity.",
            "Wake lock — support active playback.",
            "Foreground services — maintain media playback and run background downloads.",
            "Notifications — show playback and download status and download completion where notifications are allowed by the user and Android.",
            "Request package installs — allow Android's package installer to be opened for an APK obtained through the in-app updater. Android may require the user to permit installs from this source.",
          ],
        },
        {
          type: "p",
          text: "The manifest does not declare shared-storage or media-library read permissions. Downloaded media is stored in app-private storage.",
        },
      ],
    },
    {
      id: "diagnostics",
      title: "Diagnostics and Analytics",
      blocks: [
        {
          type: "p",
          text: "Sentry is used for error reporting and sampled performance tracing as described above. The app does not initialize Firebase Analytics or an advertising SDK in the inspected application code. This statement is limited to the inspected app implementation and does not describe data collected by YouTube, Android, or other third-party providers.",
        },
      ],
    },
    {
      id: "security",
      title: "Security",
      blocks: [
        {
          type: "p",
          text: "Optional YouTube cookies are encrypted using Android Keystore AES-GCM before being written to app-private storage. Other local files use app-private storage. These measures do not guarantee that data is immune to device compromise, operating-system backup, or all security risks.",
        },
      ],
    },
    {
      id: "choices",
      title: "Your Choices and Rights",
      blocks: [
        {
          type: "p",
          text: "You can use core playback without connecting a YouTube session, turn SponsorBlock off in Playback settings, avoid Watch Party, and manage local history, searches, library entries, and downloads in the app. You can disconnect the YouTube session in Settings or clear VISION's app data in Android settings. On the website, you can reject analytics or change your choice using Cookie settings in the footer.",
        },
        {
          type: "p",
          text: "Rights relating to data held by YouTube, GitHub, SponsorBlock, LRCLIB, Sentry, or a Supabase project are governed by the relevant provider and applicable law. Contact the relevant provider or the operator of the configured Supabase project for requests concerning data they hold.",
        },
      ],
    },
    {
      id: "changes",
      title: "Changes to This Policy",
      blocks: [
        {
          type: "p",
          text: "The project may revise this policy when the app or its data flows change. A new version and effective date should be supplied by the maintainer when the document is formally published.",
        },
      ],
    },
    {
      id: "contact",
      title: "Contact",
      blocks: [
        {
          type: "p",
          text: "You can contact the maintainer at iaminsanexdev@gmail.com. The project repository is github.com/aniirudhhh/vision-yt. Public issues are not a private support channel; do not post sensitive information there.",
        },
      ],
    },
  ],
  notice: {
    title: "Maintainer Review Required",
    body: "Before treating this draft as final, the maintainer should confirm the deployed Supabase project's actual retention and operator details, configure and review the website's Google Analytics property settings, and review applicable requirements for the jurisdictions where VISION is distributed. No governing-law jurisdiction is specified. The proposed date does not make this draft effective before publication.",
  },
};

/**
 * Terms & Conditions content, transcribed from the project's
 * TERMS_AND_CONDITIONS.md (Draft 1.0).
 */
export const termsDoc: LegalDoc = {
  title: "Terms & Conditions",
  version: DOC_DATES.terms.version,
  effective: `${DOC_DATES.terms.effective} — not effective until published`,
  lastUpdated: DOC_DATES.terms.lastUpdated,
  intro: [],
  sections: [
    {
      id: "acceptance",
      title: "Acceptance of Terms",
      blocks: [
        {
          type: "p",
          text: "These terms describe the conditions for using VISION, an open-source Android application. By installing or using VISION, you agree to these terms to the extent permitted by applicable law. If you do not agree, do not use the application.",
        },
        {
          type: "p",
          text: "The current application does not present an in-app acceptance gate. The project maintainer should review whether additional notice or consent is required before treating these terms as accepted.",
        },
      ],
    },
    {
      id: "use",
      title: "Application Use and Limitations",
      blocks: [
        {
          type: "p",
          text: "VISION is an independent client that can display and play content provided by third-party services. VISION does not own, host, or control that content or the availability of those services. Features may change, be unavailable, or stop working when a third party changes or restricts its service.",
        },
        {
          type: "p",
          text: "Use the application only in ways permitted by applicable law and the terms that apply to the services and content you access. Do not misuse the application, interfere with its operation, or attempt to access systems or data without authorization.",
        },
      ],
    },
    {
      id: "responsibilities",
      title: "Your Responsibilities",
      blocks: [
        {
          type: "p",
          text: "You are responsible for your use of VISION, for safeguarding any credentials or session you choose to connect, and for ensuring that your use of content complies with applicable law and third-party terms. Do not share personal or confidential information in public project issues.",
        },
      ],
    },
    {
      id: "license",
      title: "Intellectual Property and Open-Source License",
      blocks: [
        {
          type: "p",
          text: "VISION's source code is licensed under the GNU General Public License, Version 3, 29 June 2007 (GPL-3.0). The LICENSE file in the source repository contains the applicable license text. The GPL governs rights to the covered source code; it is not a substitute for these application-use terms and does not grant rights to third-party content.",
        },
        {
          type: "p",
          text: "Third-party software and content remain subject to their own copyright notices and license terms. The in-app Open Source Licenses screen provides dependency attributions; retain required notices when redistributing applicable software.",
        },
      ],
    },
    {
      id: "third-party",
      title: "Third-Party Content and Services",
      blocks: [
        {
          type: "p",
          text: "VISION may communicate with YouTube and other third-party services, including SponsorBlock, LRCLIB, GitHub, Sentry, and (when configured and used for Watch Party) Supabase. Those services are governed by their own terms and privacy practices. VISION is not affiliated with, endorsed by, or connected to YouTube or Google.",
        },
        {
          type: "p",
          text: "The project does not control third-party content, service availability, service decisions, or third-party policies. A link or integration does not imply endorsement.",
        },
      ],
    },
    {
      id: "downloads",
      title: "Downloads",
      blocks: [
        {
          type: "p",
          text: "VISION can save selected media for offline playback in the app's private storage. You may download or retain content only when you have the necessary rights or permission and your use complies with applicable law and service terms. Availability of a download feature does not grant permission to copy, distribute, or otherwise use any content.",
        },
        {
          type: "p",
          text: "You are responsible for managing downloaded files and deleting them when appropriate. Downloaded files are stored locally and may be removed by you, by uninstalling the app, or by device storage-management actions.",
        },
      ],
    },
    {
      id: "availability",
      title: "Service Availability and Changes",
      blocks: [
        {
          type: "p",
          text: "VISION is provided as-is as an open-source project. The maintainer does not promise that the application, any feature, or any third-party service will be available, uninterrupted, secure, or compatible with every device. The project may be changed, suspended, or discontinued.",
        },
      ],
    },
    {
      id: "warranty",
      title: "Warranty Disclaimer",
      blocks: [
        {
          type: "p",
          text: "To the maximum extent permitted by applicable law, VISION is provided without warranties of any kind, express or implied, including warranties of merchantability, fitness for a particular purpose, and non-infringement. Nothing in these terms excludes a warranty or right that applicable law does not allow to be excluded.",
        },
      ],
    },
    {
      id: "liability",
      title: "Limitation of Liability",
      blocks: [
        {
          type: "p",
          text: "To the maximum extent permitted by applicable law, the project maintainer and contributors will not be liable for indirect, incidental, special, consequential, or punitive damages, or for loss of data, profits, or access arising from use of or inability to use VISION. This section does not limit liability that cannot lawfully be limited.",
        },
      ],
    },
    {
      id: "termination",
      title: "Termination",
      blocks: [
        {
          type: "p",
          text: "You may stop using VISION at any time and may uninstall it or clear its local data using Android settings. Optional Watch Party data may be processed by the configured service under its retention and deletion behavior; uninstalling VISION does not itself delete remote service data.",
        },
      ],
    },
    {
      id: "changes",
      title: "Changes to These Terms",
      blocks: [
        {
          type: "p",
          text: "The project may update these terms by publishing a revised document with an updated version and effective date. The maintainer should provide any additional notice required by applicable law.",
        },
      ],
    },
    {
      id: "law",
      title: "Governing Law",
      blocks: [
        {
          type: "p",
          text: "No governing-law jurisdiction is specified in these terms.",
        },
      ],
    },
    {
      id: "contact",
      title: "Contact",
      blocks: [
        {
          type: "p",
          text: "You can contact the maintainer at iaminsanexdev@gmail.com. The project repository is github.com/aniirudhhh/vision-yt. Public issues are not a private support channel; do not post sensitive information there.",
        },
      ],
    },
  ],
};
