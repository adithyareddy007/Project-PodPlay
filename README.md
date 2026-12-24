# PodPlay 🎵

[![Android checks](https://github.com/adithyareddy007/Project-PodPlay/actions/workflows/android-checks.yml/badge.svg)](https://github.com/adithyareddy007/Project-PodPlay/actions/workflows/android-checks.yml)
[![Android Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-blue.svg)](https://developer.android.com/)
[![Android Target SDK](https://img.shields.io/badge/Target%20SDK-37-orange.svg)](https://developer.android.com/)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.5.0-purple.svg)](https://kotlinlang.org)

PodPlay is a portrait Android music player with a click wheel, a matte-black display and backgrounds drawn from album artwork. Search uses YouTube Music by default.

## Download

[Get PodPlay for Android](https://github.com/adithyareddy007/Project-PodPlay/releases) · [Changelog](CHANGELOG.md)

Requires Android 8.0 or newer. Expand **Assets** on the release you want and download the `.apk` file. Open it on your phone to install or update PodPlay. The accompanying `.sha256` file contains its checksum.

## Using PodPlay

In the development build, open **Settings** to choose YouTube Music or Audius for Search. Tap a catalog or highlight it with the wheel and press the center. The checkmark shows the saved choice. Switching catalogs keeps the query text so you can submit it again.

| Control | Action |
| --- | --- |
| Turn the wheel | Move the highlight in a list or adjust volume in Now Playing |
| Press the center | Open the highlighted item or toggle timeline selection |
| Hold the center | Open Queue from Now Playing or show actions for a song |
| Turn with the timeline selected | Seek 5 seconds per step, or 15 seconds when turning quickly |
| Press HOME | Close the current overlay or return to Home |
| Press left, right or bottom | Previous track, next track or play/pause |

Tap rows to open them, drag the timeline to scrub, or swipe back from the left edge of the display. Timeline selection ends after four seconds of inactivity.

- **Search** starts a new queue with the selected song. Hold the center to play it next or append it instead.
- **Feed** shows YouTube Music shelves. It opens the saved feed first and refreshes data older than 15 minutes. Selecting a song queues the songs from its shelf.
- **Library** opens Queue and Recently Played. A song counts after 30 seconds or half its duration, whichever comes first. PodPlay keeps the latest 100 tracks on the device.
- **Now Playing** shows the current output. Tap its name or the Cast icon to adjust volume, inspect the audio pipeline or look for Cast devices. Connect both devices to the same Wi-Fi and grant local network access when prompted.

Playback continues when you switch apps. Clearing PodPlay from Recents requests a playback stop and ends the Cast session.

### Current limitations

Playlists, Artists, Albums, Songs and non-song Feed items show “Coming soon”. Settings is also a placeholder in v0.1.1-alpha. Cast handoff and playback depend on the receiver and stream provider. Physical receiver testing is pending.

## Built with

Kotlin, Jetpack Compose, Material 3, Coil, AndroidX Palette, Media3 ExoPlayer and CastPlayer, Room, OkHttp and NanoHTTPD.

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
