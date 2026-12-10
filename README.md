# PodPlay 🎵

[![Android checks](https://github.com/adithyareddy007/Project-PodPlay/actions/workflows/android-checks.yml/badge.svg)](https://github.com/adithyareddy007/Project-PodPlay/actions/workflows/android-checks.yml)
[![Android Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-blue.svg)](https://developer.android.com/)
[![Android Target SDK](https://img.shields.io/badge/Target%20SDK-37-orange.svg)](https://developer.android.com/)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.5.0-purple.svg)](https://kotlinlang.org)

PodPlay is a native Android music player with a matte-black hardware click-wheel interface inspired by classic click-wheel media players. It streams music seamlessly through YouTube Music by default, with Audius available as an alternate public catalog. Playback runs locally via Jetpack Media3.

## Download the alpha

[Download PodPlay v0.1.0-alpha for Android](https://github.com/adithyareddy007/Project-PodPlay/releases/download/v0.1.0-alpha/PodPlay-v0.1.0-alpha.apk)

Requires Android 8.0 or newer. Open the downloaded APK on your phone to install it. [Release notes and SHA-256 checksum](https://github.com/adithyareddy007/Project-PodPlay/releases/tag/v0.1.0-alpha)

---

## Unreleased interface

The portrait player opens on Home. Tap Search or select it with the wheel, enter a query, and submit it with the keyboard. Tap a result or press the center button to start playback. On Now Playing, turn the wheel for volume. Press the center to scrub in five-second steps, or turn quickly for 15-second steps. Drag the timeline to seek by touch. Clearing PodPlay from Recents stops playback. HOME returns to the menu.

Open Library for Queue and Recently Played. Hold the center button on Now Playing to open Queue, or hold it on a song for actions. Feed refreshes YouTube Music shelves after 15 minutes. Tap the device name to adjust volume, view the audio pipeline or select a Cast device on the same Wi-Fi. Settings and the four browsing categories in Library are placeholders.

## Features in v0.1.0-alpha

- **Home & Click Wheel Navigation**: Rotate to move through a four-row menu that shifts by one row at a time. Press the center to select, and use the wheel’s Home and playback buttons to navigate and control audio.
- **Browse & Search**: Open playlists, artists, albums, and songs. Live search combines matching liked and recent tracks with results from the selected online catalog. Tap a song or select it with the wheel to open Now Playing.
- **Now Playing Experience**: View cover art, track metadata, elapsed/remaining time, queue, and playback controls. Rotate the wheel to seek through tracks.
- **Local library and account.** Liked songs and history are stored in app-private preferences. Optional YouTube Music session cookies are encrypted on-device using Android Keystore. Google may block embedded sign-in, and both catalogs can be used without signing in.
- **Dual Catalogs**: YouTube Music (default) and Audius (alternate public catalog).

---

## 🛠️ Tech Stack At-a-Glance

| Layer | Technologies |
| --- | --- |
| **UI & Layout** | Jetpack Compose BOM, Material 3, Coil 3.4.0 |
| **Audio Playback** | Jetpack Media3 1.11.0, ExoPlayer, MediaSessionService |
| **Data & Networking** | YouTube Music InnerTube, NewPipe Extractor v0.26.3, Audius, OkHttp 4.12.0 |
| **State & Storage** | Coroutines & StateFlow, kotlinx.serialization, SharedPreferences, Android Keystore (AES-GCM) |

---

## 🚀 Quick Start & Building

1. Install Android SDK platform `platforms;android-37.0` and use JDK 25 for Gradle. The source and target compatibility remain Java 17.
2. Open the project in Android Studio and sync Gradle. In a terminal with JDK 25 configured, run the same checks as CI from the project root.
   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
   ```
   On macOS or Linux, run the same tasks with `bash ./gradlew`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.
3. Run on an emulator or connect an Android device with USB debugging enabled. Follow the device checklist before tagging a release. [Device verification](docs/guides/device-verification.md)

---

## 📚 Documentation & Developer Resources

For detailed architecture, decision records (ADRs), execution backlogs, and agent workflows, please consult the [PodPlay Documentation Hub](docs/README.md). For AI agent integration guidelines, see [AGENTS.md](AGENTS.md).
