# Privacy Policy for Audium

**Effective Date:** December 30, 2026  
**Application:** Audium (`com.aistudio.audium.qtxvmk`)  
**Source Repository:** https://github.com/armeck/Audium

Audium is an open-source, local-first podcast player for Android. This policy explains what information Audium handles, where it goes, and how you can control or delete it.

## 1. Summary

- **No accounts required:** Audium does not ask you to create an account or sign in.
- **No developer-operated servers:** The developer does not operate a backend server that collects, stores, or sells your personal data.
- **No ads or tracking SDKs:** Audium contains no advertising SDKs, third-party analytics trackers, or crash-reporting telemetry services.

## 2. Data Stored Locally on Your Device

To function as a podcast player, Audium stores the following data locally on your device inside app-private storage:

- Your podcast subscriptions (feed URLs, show metadata, and episode lists)
- Custom folders, folder colors/icons, and show-to-folder assignments
- Playback progress, listened status, per-show intro skip settings, and playback speed
- App preferences (theme, navigation layout, skip intervals, download settings, and listening time totals)
- Podcast audio files you choose to download for offline listening

### Android Auto Backup & Device Transfer

If you have Android Backup enabled on your device, Android may back up your local database and preferences (subscriptions, folders, playback progress, and settings) to your personal Google account backup storage or transfer them directly between devices. Bulky downloaded episode audio files are excluded from backup and transfer.

## 3. Network Requests & Third-Party Services

Because podcasts and casting rely on external media servers, your device makes direct requests to the following services when you use those features. Those services may receive standard technical request data (such as your IP address and HTTP user-agent) under their own privacy policies:

- **Apple iTunes Search API (`itunes.apple.com`):** Used when you search the podcast directory or load discovery suggestions. Search queries are sent directly from your device to Apple.
- **Podcast RSS Feeds, Audio Hosts, and Artwork CDNs:** Used when you subscribe to a show, refresh feeds (including periodic background refreshes), load cover art, stream audio, or download episodes. Some podcast publishers serve feeds or audio over standard HTTP or embed their own dynamic ad insertion on their servers.
- **Google Cast / Play Services:** Used only if you tap the Cast button to stream an episode to a Chromecast, Google TV, Nest, or Cast-enabled speaker on your local network. When casting, Audium passes the episode's public online audio URL and playback position to your Cast device.

Audium does not send your library, subscriptions, or listening history to the developer.

## 4. Permissions Used

Audium requests only the permissions required for core playback and downloads:

- **Internet & Network State (`INTERNET`, `ACCESS_NETWORK_STATE`):** To search podcasts, fetch RSS feeds, stream audio, download episodes, and check Wi-Fi availability for auto-downloads.
- **Foreground Service & Media Playback (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`):** To continue audio playback reliably in the background and with Android Auto.
- **Notifications (`POST_NOTIFICATIONS`, optional):** To show download progress, completion, and failure notifications. You can deny or disable this permission at any time in Android Settings.
- **Local Network (`ACCESS_LOCAL_NETWORK`, Android 17+, optional):** Used only if you open the Cast picker to discover Chromecast, Google TV, Nest, or Cast-enabled speakers on your local Wi-Fi network.

## 5. OPML Import & Export

When you export your subscriptions to an OPML file or open/share an OPML file with Audium, file access is handled strictly through Android's standard file picker and sharing intents. Audium does not request broad access to your device storage or media library.

## 6. Deleting Your Data

Because all library data lives on your device, you can delete it at any time by:

- Removing individual downloads, shows, or folders inside the app
- Resetting listening statistics in **Settings**
- Clearing app storage in Android **Settings → Apps → Audium → Storage**, or uninstalling Audium

You may also manage or delete Android device backups directly in your Google Account / Android Backup settings.

## 7. Children's Privacy

Audium does not knowingly collect personal information from children. Because podcast content comes from third-party public RSS feeds chosen by the user, parents and guardians should supervise podcast subscriptions as appropriate.

## 8. Changes to This Policy

Updates to this policy will be posted in the repository at `PRIVACY_POLICY.md` with an updated effective date.

## 9. Contact

If you have questions about this privacy policy or Audium's data practices, please open an issue at:  
https://github.com/armeck/Audium/issues

*(Before submitting to Google Play Console, you may also add a dedicated public developer support email address here.)*
