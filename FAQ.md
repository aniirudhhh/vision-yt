# Frequently Asked Questions

## General

### What is VISION?
VISION is an open-source Android video client. The app source code is licensed under GPL-3.0; the source-code license is separate from application terms and third-party content rights.

### Is VISION an official YouTube app?
No. VISION is an independent project and is not affiliated with, endorsed by, or connected to YouTube or Google.

### Do I need an account to use VISION?
No account is required for ordinary browsing and playback. You may optionally connect a YouTube session for additional feed features, or use an anonymous identity for Watch Party.

## Playback

### Why might a video fail to play?
Playback depends on network access, device compatibility, and third-party availability. Check your connection, retry the video, and make sure VISION is up to date.

### Can I choose playback quality?
Yes. Choose a default starting quality in Settings → Playback. You can also change quality from the player controls when available.

### Does VISION send my YouTube cookies to video streams?
No. Optional YouTube session cookies are used for YouTube requests and are not sent to `googlevideo.com` media URLs by the playback client.

## Playlists

### Are my playlists synced to an online account?
No. Playlists created in VISION are stored locally in the app's private storage.

### Can I add or remove videos from a playlist?
Use the playlist screen's add/remove controls. Changes are saved on this device.

## Downloads

### Where are downloads stored?
Downloads are kept in VISION's app-private storage and are available through the app's Downloads library.

### Can I download any video?
Only download or retain content when you have the necessary rights or permission and your use complies with applicable law and service terms. VISION does not grant rights to third-party content.

### Do downloads continue in the background?
The app uses Android background work and a foreground notification to report download progress and completion. Android notification settings and power/network restrictions can affect what you see or when work runs.

## Library and History

### Is my watch history stored online?
VISION's app history and recommendation data are stored locally. You can clear history and searches from Settings or remove individual items from the Library.

### How do I remove a downloaded item?
Open Library → Downloads and use the item's delete action. This removes its local download.

## Continue Watching

### Why is a video shown in Continue Watching?
VISION saves a local resume point for an interrupted video. It is removed when you finish the video or remove/clear the corresponding local item.

### Does Continue Watching sync across devices?
No. Resume positions are stored locally on this device.

## Related Content

### How is related content loaded?
Related videos are requested from YouTube as you browse the watch page. Results and availability may vary by video and network connection.

### Do I need to sign in to see related content?
No. Some feeds may use an optional connected YouTube session when enabled in Settings; basic playback and discovery do not require one.

## Troubleshooting

### The app is stuck loading. What should I try?
Check your connection, wait briefly, and retry the screen or video. If the problem continues, update VISION and report the issue in the project repository without posting cookies, tokens, or other sensitive information.

### A download or notification did not appear. Why?
Check Android's notification permission and VISION's notification settings. Background work can also be delayed by Android battery, network, or storage restrictions.

## Privacy

### What information stays on my device?
Settings, local history, searches, playlists, downloads, and resume positions are stored in app-private storage. Android system backup may include app data depending on the device and backup provider.

### What happens if I connect a YouTube session?
The optional session cookies are encrypted with Android Keystore and used for authenticated YouTube feed requests. You can disconnect the session in Settings.

### Does VISION use diagnostics?
Yes. Sentry is configured for error reporting and sampled performance tracing. The app disables default PII collection, but diagnostic events may contain technical context; see the Privacy Policy for details.

### Where can I read more about data handling?
Open Settings → About & Legal → Privacy Policy. The policy describes local storage, permissions, diagnostics, and third-party requests.
