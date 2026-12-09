# PodPlay 🎵

[![Build Status](https://github.com/adithyareddy007/Project-PodPlay/actions/workflows/alpha-release.yml/badge.svg)](https://github.com/adithyareddy007/Project-PodPlay/actions/workflows/alpha-release.yml)
[![Android Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-blue.svg)](https://developer.android.com/)
[![Android Target SDK](https://img.shields.io/badge/Target%20SDK-37-orange.svg)](https://developer.android.com/)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.5.0-purple.svg)](https://kotlinlang.org)

PodPlay is a native Android music player with a matte-black hardware click-wheel interface inspired by classic click-wheel media players. It streams music seamlessly through YouTube Music by default, with Audius available as an alternate public catalog. Playback runs locally via Jetpack Media3.

---

## ✨ Core Features

- **Home & Click Wheel Navigation**: Rotate to move through a four-row menu that shifts by one row at a time. Press the center to select, and use the wheel’s Home and playback buttons to navigate and control audio.
- **Browse & Search**: Open playlists, artists, albums, and songs. Live search combines matching liked and recent tracks with results from the selected online catalog. Tap a song or select it with the wheel to open Now Playing.
- **Now Playing Experience**: View cover art, track metadata, elapsed/remaining time, queue, and playback controls. Rotate the wheel to seek through tracks.
- **Library & Account Storage**: Liked songs and play history are stored securely on-device. Optional YouTube Music sign-in supports personalized library requests protected via Android Keystore.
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

1. Open the project in Android Studio and sync Gradle (use bundled JBR if local Java is unavailable).
2. Connect your Android device with USB debugging enabled.
3. Build and run via Android Studio, or build the debug APK via PowerShell from the project root:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat :app:assembleDebug
   ```
   The debug APK will be built at `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📚 Documentation & Developer Resources

For detailed architecture, decision records (ADRs), execution backlogs, and agent workflows, please consult the [PodPlay Documentation Hub](docs/README.md). For AI agent integration guidelines, see [AGENTS.md](AGENTS.md).
