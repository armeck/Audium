<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Audium app icon" width="96" height="96" />
</p>

<h1 align="center">Audium</h1>

<p align="center">
  A clean, folder-first Android podcast player with offline downloads and built-in Android Auto support.
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/Android-API%2024%2B-2F586A?style=flat-square" />
  <img alt="Target SDK" src="https://img.shields.io/badge/Target%20SDK-37-2F586A?style=flat-square" />
  <img alt="Language" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-F15D51?style=flat-square" />
  <img alt="Media" src="https://img.shields.io/badge/Media3-1.6.1-EDECE8?style=flat-square&labelColor=2F586A" />
  <a href="LICENSE"><img alt="License: GPL v3" src="https://img.shields.io/badge/License-GPLv3-F15D51?style=flat-square" /></a>
</p>

---

## Features

### Library & Organization
- **Home feed** with quick access to continue listening, latest episodes, and podcast discovery suggestions based on your subscriptions.
- **Custom topic folders** with icons and color swatches (e.g., News, History, Sports) mirrored directly to Android Auto.
- **OPML import & export** that preserves custom folders and show groupings in both directions.
- **Directory search & direct RSS feed URLs** to subscribe to any podcast feed.
- **Customizable bottom navigation bar** — show, hide, and reorder tabs in Settings.

### Playback
- **Configurable skip intervals** — customize skip back (default **10s**) and skip forward (default **30s**) across both phone and Android Auto controls.
- **Per-podcast intro skip** — skip recurring intros or opening ads automatically on unstarted episodes (configured per show).
- **Playback speed control** — **0.75x, 1.0x, 1.25x, 1.5x, 1.75x, and 2.0x**, synced live between the phone player, Settings, and Android Auto.
- **Auto-play next episode** toggle (defaults to **off**).
- **One-tap Mark Listened & Remove** action on phone and in the car.
- **Listening statistics** in Settings tracking total listening time, subscriptions, and library activity, with a reset option.

### Offline Downloads & Appearance
- **Offline episode downloads** powered by WorkManager, with optional **Wi-Fi auto-download** and **auto-delete listened downloads**.
- **Material 3 theming** with System, Light, Dark, and **True Black (OLED)** modes, plus optional Material You dynamic color (or Audium's Slate `#2F586A`, Cream `#EDECE8`, and Coral `#F15D51` palette).

### Android Auto
- **Grid-first car layout** with **Podcasts** as the first tab across the top, followed by your custom folders and **Downloads**, each displaying cover-art grids of subscribed shows.
- **High-contrast monochrome PNG tab icons** for crisp rendering across head units.
- **Now Playing controls** for skip back, play/pause, skip forward, mark listened & remove, and live **playback speed cycling** matching mobile increments.

---

## Downloading an APK

### Latest Release (Recommended)
1. Go to the [**Releases**](https://github.com/armeck/Audium/releases/latest) page in this repository.
2. Download **`audium-v<version>.apk`** directly under **Assets** (no GitHub account or unzipping needed).
3. Install the `.apk` on your Android device (allowing **Install unknown apps** when prompted).

### Development Builds (Latest Commit)
Every push to `main` or `master` (or a manual run) also builds a preview APK via [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):

1. Open the **Actions** tab and select the latest **Build APK** run.
2. Under **Artifacts**, download **`audium-dev-<run>-<sha>`**.
3. Extract the zip and install the `.apk` file on your Android device.

---

## Enabling Audium in Android Auto (Sideloaded APKs)

When installing Audium from a sideloaded APK rather than the Play Store:

1. On your phone, open **Settings → Connected devices → Connection preferences → Android Auto** (or search **Android Auto** in Settings).
2. Scroll to the bottom and tap **Version** **10 times**, then confirm **OK** to enable development settings.
3. Tap the **three-dot menu (⋮)** in the top-right corner and select **Developer settings**.
4. Check **Unknown sources**.
5. Reconnect your phone to your car—**Audium** will appear in the Android Auto app launcher.

---

## Building Locally

### Requirements
- Android Studio with **JDK 21**
- Android SDK **Platform 37** (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)

### Build commands
```bash
# Ensure Gradle wrapper is executable (Linux/macOS)
chmod +x gradlew

# Generate a debug keystore if you don't already have one
# (or decode debug.keystore.base64 if present)
./gradlew :app:assembleDebug
```

The built APK will be written to:
```
app/build/outputs/apk/debug/app-debug.apk
```

---

## Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Audio & Car:** AndroidX Media3 (`ExoPlayer`, `MediaLibraryService`, `MediaSession`)
- **Storage:** Room (SQLite with KSP migrations), DataStore Preferences
- **Networking & Images:** Retrofit, OkHttp, Moshi, Coil
- **Background Work:** WorkManager
- **CI:** GitHub Actions

---

## Project Structure

```text
app/src/main/java/com/example/
├── AudiumApplication.kt      # App initialization & dependencies
├── MainActivity.kt           # Compose host & navigation
├── data/                     # Room database, DAO, preferences, repository
├── playback/                 # MediaLibraryService, Android Auto browse/controls, PlaybackController
├── ui/                       # Screens, reusable components, ViewModel, Material 3 theme
└── workers/                  # Offline download & background refresh workers
```

---

## Versioning & Releases

Audium follows **Semantic Versioning** (`MAJOR.MINOR.PATCH`) driven by Git tags, with a strictly increasing `versionCode` injected automatically by GitHub Actions (`100 + github.run_number`) so updates always install cleanly over older builds:

- **Push to `main` / `master`:** builds a preview artifact named `audium-v<latestTag>-dev.<run>.<sha>.apk` (e.g., `audium-v1.0.0-dev.12.a1b2c3d.apk`).
- **Push a version tag (e.g., `v1.1.0`):** builds `audium-v1.1.0.apk` and automatically publishes a **GitHub Release** with auto-generated release notes. Pre-release tags containing a hyphen (e.g., `v1.2.0-beta.1`) are automatically marked as pre-releases.

To publish a new release, either create a tag on GitHub (**Releases → Draft a new release → create tag `v1.0.0` → Publish**) or push one from the terminal:

```bash
git tag v1.0.0
git push origin v1.0.0
```

---

## License

This project is licensed under the **GNU General Public License v3.0** — see the [LICENSE](LICENSE) file for details.

