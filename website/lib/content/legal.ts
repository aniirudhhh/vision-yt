import { DOC_DATES } from "@/lib/site";

export interface LegalSection {
  id: string;
  heading: string;
  paragraphs?: string[];
  list?: string[];
}

export interface LegalDoc {
  title: string;
  effective: string;
  updated: string;
  intro: string[];
  sections: LegalSection[];
}

/**
 * The VISION project does not ship a separate legal document in its repository,
 * so this Privacy Policy is written strictly from the application's verified,
 * documented behaviour: the Android manifest permissions, the README privacy
 * section, the release notes, and the in-app feature set. No data practice is
 * claimed that is not evidenced by the code.
 */
export const privacyPolicy: LegalDoc = {
  title: "Privacy Policy",
  effective: DOC_DATES.effective,
  updated: DOC_DATES.updated,
  intro: [
    "This Privacy Policy explains how the VISION Android application (“VISION”, “the app”) handles information. It is intended to be read alongside the project's source code, which is open for inspection under the GNU General Public License v3.0.",
    "VISION is an independent, open-source project. It is not affiliated with, endorsed by, or connected to YouTube or Google.",
  ],
  sections: [
    {
      id: "summary",
      heading: "1. Summary",
      paragraphs: [
        "VISION is built to work without an account and without a VISION-operated backend. The key points of this policy are summarised below and explained in full in the following sections.",
      ],
      list: [
        "There is no VISION account system and no VISION analytics or advertising.",
        "Video stream extraction and recommendations run on your device.",
        "Signing in with YouTube is optional; if used, cookies are encrypted on-device.",
        "Optional third-party services are contacted directly and only for the feature you use.",
        "You can delete downloaded videos and, by uninstalling the app, remove all locally stored data.",
      ],
    },
    {
      id: "information-vision-does-not-collect",
      heading: "2. Information VISION does not collect",
      paragraphs: [
        "VISION does not require you to create an account, and it does not operate a server that receives your viewing activity. The app does not include advertising SDKs, and it does not build an advertising profile of you.",
        "Because recommendations are computed on your device, your viewing history and taste profile are not transmitted to the project's maintainers.",
      ],
    },
    {
      id: "on-device-processing",
      heading: "3. Information processed on your device",
      paragraphs: [
        "The following information is created and stored locally on your device, and is used only to make the app work:",
      ],
      list: [
        "Your watch history, saved and liked videos, and local playlists.",
        "Downloaded videos and audio, together with their watch positions.",
        "Your on-device recommendation profile, which is generated locally from your activity.",
        "App preferences such as theme, accent colour and playback settings.",
      ],
    },
    {
      id: "optional-sign-in",
      heading: "4. Optional YouTube sign-in",
      paragraphs: [
        "Signing in with a YouTube account is optional and is used only to help curate your feed (for example, to show your subscriptions). It is not required to watch videos or to use recommendations.",
        "When you sign in, the resulting cookies are encrypted on the device using the Android Keystore with AES-256-GCM. These credentials are used for feed curation only. They are never attached to video playback URLs, and they are never sent to SponsorBlock, LRCLIB, or the update-check service.",
      ],
    },
    {
      id: "third-party-services",
      heading: "5. Third-party services",
      paragraphs: [
        "Some optional features contact third-party services directly from your device. In each case, only the minimum information needed for that feature is shared:",
      ],
      list: [
        "SponsorBlock — to skip sponsor segments, VISION sends only a short, 4-character hash prefix of the video. The full video identifier and your account are not sent.",
        "LRCLIB — to display synced lyrics, VISION requests lyrics for the track being played.",
        "GitHub Releases — to check for app updates, VISION requests release metadata from the project's public GitHub repository.",
        "Watch Party — to synchronise a viewing session, the app connects to a hosted realtime service. Watch Party uses anonymous sign-in and does not require an email address or password. Room membership and room data are limited to the people in that room.",
      ],
    },
    {
      id: "diagnostics",
      heading: "6. Diagnostics and error reporting",
      paragraphs: [
        "VISION uses error and playback diagnostics to help maintain reliability and fix bugs. This reporting is configured with personally identifiable information disabled, and signed stream URLs are scrubbed before any diagnostic data leaves the device. Diagnostic information is used only to understand and resolve defects in the application.",
      ],
    },
    {
      id: "permissions",
      heading: "7. Permissions the app requests",
      paragraphs: [
        "VISION requests a small set of Android permissions, each of which is used only for its stated purpose:",
      ],
      list: [
        "Internet and network state — to load videos, thumbnails and optional services, and to detect when you are offline.",
        "Foreground service and media playback — to keep audio playing in the background and to show playback controls.",
        "Data-sync foreground service and wake lock — to complete downloads and playback reliably while the device is busy.",
        "Notifications — to display playback and download notifications.",
        "Install packages — to let you update the app from inside VISION by installing the APK you choose to download.",
      ],
    },
    {
      id: "storage-and-retention",
      heading: "8. Data storage and retention",
      paragraphs: [
        "Downloads, history, playlists and preferences are stored in VISION's private app storage on your device, and are removed when you delete them or uninstall the app.",
        "Watch Party rooms are transient by design: inactive participants are removed, and idle rooms expire automatically. Content you download is not stored on any VISION-operated server, because none exists.",
      ],
    },
    {
      id: "children",
      heading: "9. Children's privacy",
      paragraphs: [
        "VISION is a general-purpose media client and is not directed at children. It does not knowingly collect personal information from children, and it does not operate an account system that would collect such information.",
      ],
    },
    {
      id: "changes",
      heading: "10. Changes to this policy",
      paragraphs: [
        "As the application evolves, this policy may be updated to reflect new features. The “Last updated” date at the top of this page will change whenever it does, and you can always compare it against the project's public commit history.",
      ],
    },
    {
      id: "contact",
      heading: "11. Contact",
      paragraphs: [
        "Questions or concerns about privacy can be raised through the project's public issue tracker on GitHub, linked in the footer of this site.",
      ],
    },
  ],
};

/**
 * Terms & Conditions for using the VISION application. These terms are distinct
 * from the software license (GPL-3.0) that governs the source code. No copyright
 * ownership is claimed beyond what the repository states.
 */
export const termsAndConditions: LegalDoc = {
  title: "Terms & Conditions",
  effective: DOC_DATES.effective,
  updated: DOC_DATES.updated,
  intro: [
    "These Terms & Conditions (“Terms”) govern your use of the VISION Android application. By downloading, installing or using VISION, you agree to these Terms.",
    "These Terms are separate from, and do not replace, the software license that governs VISION's source code. That license is the GNU General Public License v3.0, and it is described in the “License” section below.",
  ],
  sections: [
    {
      id: "about",
      heading: "1. About VISION",
      paragraphs: [
        "VISION is an independent, open-source media client for Android. It is not affiliated with, endorsed by, sponsored by, or otherwise connected to YouTube or Google. “YouTube” and other marks are the property of their respective owners.",
      ],
    },
    {
      id: "license",
      heading: "2. License",
      paragraphs: [
        "VISION's source code is distributed under the GNU General Public License v3.0 (GPL-3.0). That license grants you the freedom to run, study, share and modify the software, subject to its conditions, and it is the authoritative document for how the code may be used, copied, modified and redistributed.",
        "Where these Terms and the GPL-3.0 conflict regarding the software itself, the GPL-3.0 governs your rights in the software. These Terms additionally describe the expectations for using the application as a product or service.",
      ],
    },
    {
      id: "acceptable-use",
      heading: "3. Acceptable use",
      paragraphs: [
        "You agree to use VISION in compliance with all laws and regulations that apply to you, and to respect the rights of content owners and service providers. You are responsible for how you use the application and for any content you access with it.",
      ],
    },
    {
      id: "third-party",
      heading: "4. Third-party services and content",
      paragraphs: [
        "VISION accesses third-party services such as video sources, SponsorBlock, LRCLIB and GitHub in order to provide its features. These services are operated by third parties, are outside the project's control, and may change, be interrupted, or become unavailable at any time. VISION does not host or own the videos you watch.",
      ],
    },
    {
      id: "no-warranty",
      heading: "5. No warranty",
      paragraphs: [
        "VISION is provided “as is”, without warranty of any kind, express or implied, including but not limited to the implied warranties of merchantability and fitness for a particular purpose. This mirrors the disclaimer in sections 15 and 16 of the GNU General Public License v3.0. The entire risk as to the quality and performance of the application is with you.",
      ],
    },
    {
      id: "liability",
      heading: "6. Limitation of liability",
      paragraphs: [
        "To the maximum extent permitted by applicable law, the project's contributors are not liable for any damages arising out of the use or inability to use VISION, including loss of data or interruptions to playback. Because the application streams content from third-party sources, availability is not guaranteed.",
      ],
    },
    {
      id: "updates-and-beta",
      heading: "7. Updates and early-access features",
      paragraphs: [
        "VISION is under active development. Features marked as beta or early access — such as Watch Party — may change, behave unexpectedly, or be removed. Release builds may be signed and distributed through the project's public GitHub Releases; you are responsible for verifying that you obtain the application from an official source.",
      ],
    },
    {
      id: "trademarks",
      heading: "8. Trademarks and attribution",
      paragraphs: [
        "Third-party names, logos and trademarks referenced by VISION or this website belong to their respective owners and are used for identification and attribution only. This includes the open-source libraries and services listed on the About page.",
      ],
    },
    {
      id: "changes-to-terms",
      heading: "9. Changes to these Terms",
      paragraphs: [
        "These Terms may be updated as the application evolves. The “Last updated” date above will reflect any change. Continued use of the application after an update constitutes acceptance of the revised Terms.",
      ],
    },
    {
      id: "contact",
      heading: "10. Contact",
      paragraphs: [
        "Questions about these Terms can be raised through the project's public issue tracker on GitHub, linked in the footer of this site.",
      ],
    },
  ],
};
