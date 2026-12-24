export type FaqItem = {
  q: string;
  a: string;
};

export type FaqCategory = {
  id: string;
  title: string;
  items: FaqItem[];
};

/**
 * FAQ content sourced directly from the project's FAQ.md.
 * Answers are kept non-technical and never expose internal APIs,
 * schemas, tokens, or credentials.
 */
export const faqCategories: FaqCategory[] = [
  {
    id: "general",
    title: "General",
    items: [
      {
        q: "What is VISION?",
        a: "VISION is an open-source Android video client. The app source code is licensed under GPL-3.0; the source-code license is separate from application terms and third-party content rights.",
      },
      {
        q: "Is VISION an official YouTube app?",
        a: "No. VISION is an independent project and is not affiliated with, endorsed by, or connected to YouTube or Google.",
      },
      {
        q: "Do I need an account to use VISION?",
        a: "No account is required for ordinary browsing and playback. You may optionally connect a YouTube session for additional feed features, or use an anonymous identity for Watch Party.",
      },
    ],
  },
  {
    id: "playback",
    title: "Playback",
    items: [
      {
        q: "Why might a video fail to play?",
        a: "Playback depends on network access, device compatibility, and third-party availability. Check your connection, retry the video, and make sure VISION is up to date.",
      },
      {
        q: "Can I choose playback quality?",
        a: "Yes. Choose a default starting quality in Settings → Playback. You can also change quality from the player controls when available.",
      },
      {
        q: "Does VISION send my YouTube cookies to video streams?",
        a: "No. Optional YouTube session cookies are used for YouTube requests and are not sent to googlevideo.com media URLs by the playback client.",
      },
    ],
  },
  {
    id: "playlists",
    title: "Playlists",
    items: [
      {
        q: "Are my playlists synced to an online account?",
        a: "No. Playlists created in VISION are stored locally in the app's private storage.",
      },
      {
        q: "Can I add or remove videos from a playlist?",
        a: "Use the playlist screen's add and remove controls. Changes are saved on this device.",
      },
    ],
  },
  {
    id: "downloads",
    title: "Downloads",
    items: [
      {
        q: "Where are downloads stored?",
        a: "Downloads are kept in VISION's app-private storage and are available through the app's Downloads library.",
      },
      {
        q: "Can I download any video?",
        a: "Only download or retain content when you have the necessary rights or permission and your use complies with applicable law and service terms. VISION does not grant rights to third-party content.",
      },
      {
        q: "Do downloads continue in the background?",
        a: "The app uses Android background work and a foreground notification to report download progress and completion. Android notification settings and power or network restrictions can affect what you see or when work runs.",
      },
    ],
  },
  {
    id: "library",
    title: "Library & History",
    items: [
      {
        q: "Is my watch history stored online?",
        a: "VISION's app history and recommendation data are stored locally. You can clear history and searches from Settings or remove individual items from the Library.",
      },
      {
        q: "How do I remove a downloaded item?",
        a: "Open Library → Downloads and use the item's delete action. This removes its local download.",
      },
    ],
  },
  {
    id: "continue-watching",
    title: "Continue Watching",
    items: [
      {
        q: "Why is a video shown in Continue Watching?",
        a: "VISION saves a local resume point for an interrupted video. It is removed when you finish the video or remove or clear the corresponding local item.",
      },
      {
        q: "Does Continue Watching sync across devices?",
        a: "No. Resume positions are stored locally on this device.",
      },
    ],
  },
  {
    id: "related",
    title: "Related Content",
    items: [
      {
        q: "How is related content loaded?",
        a: "Related videos are requested from YouTube as you browse the watch page. Results and availability may vary by video and network connection.",
      },
      {
        q: "Do I need to sign in to see related content?",
        a: "No. Some feeds may use an optional connected YouTube session when enabled in Settings; basic playback and discovery do not require one.",
      },
    ],
  },
  {
    id: "troubleshooting",
    title: "Troubleshooting",
    items: [
      {
        q: "The app is stuck loading. What should I try?",
        a: "Check your connection, wait briefly, and retry the screen or video. If the problem continues, update VISION and report the issue in the project repository without posting cookies, tokens, or other sensitive information.",
      },
      {
        q: "A download or notification did not appear. Why?",
        a: "Check Android's notification permission and VISION's notification settings. Background work can also be delayed by Android battery, network, or storage restrictions.",
      },
    ],
  },
  {
    id: "privacy",
    title: "Privacy",
    items: [
      {
        q: "What information stays on my device?",
        a: "Settings, local history, searches, playlists, downloads, and resume positions are stored in app-private storage. Android system backup may include app data depending on the device and backup provider.",
      },
      {
        q: "What happens if I connect a YouTube session?",
        a: "The optional session cookies are encrypted with Android Keystore and used for authenticated YouTube feed requests. You can disconnect the session in Settings.",
      },
      {
        q: "Does VISION use diagnostics?",
        a: "Yes. Sentry is configured for error reporting and sampled performance tracing. The app disables default PII collection, but diagnostic events may contain technical context; see the Privacy Policy for details.",
      },
      {
        q: "Where can I read more about data handling?",
        a: "Open Settings → About & Legal → Privacy Policy. The policy describes local storage, permissions, diagnostics, and third-party requests.",
      },
    ],
  },
];

export const faqItemCount = faqCategories.reduce(
  (n, c) => n + c.items.length,
  0,
);
