# PodPlay

PodPlay is a native Android music player with a matte-black interface inspired by hardware click-wheel players. It streams through YouTube Music by default and offers Audius as an alternate catalog. Playback runs in the app through Media3.

## Features

- **Home and click wheel.** Rotate to move through a four-row menu that shifts by one row at a time. Press the center to select, and use the wheel’s Home and playback buttons to navigate and control audio.
- **Browse and search.** Open playlists, artists, albums, and songs. Live search combines matching liked and recently played tracks with results from the selected online catalog. Tap a song or select it with the wheel to open Now Playing.
- **Now Playing.** See cover art, track metadata, elapsed and remaining time, the queue, and playback controls. Rotate the wheel to seek. The format label reflects the audio format reported by Media3.
- **Library and account.** Liked songs and play history are stored on the device. Optional YouTube Music sign-in supports personalized library requests.

## Tech stack

| Layer | Tools |
| --- | --- |
| Build | Kotlin 2.5.0, Gradle 9.6.0, Android Gradle Plugin 9.5.3, Java 17 source and target compatibility |
| Android | Minimum API 26, compile and target API 37 |
| UI | Jetpack Compose BOM 2026.08.00, Material 3, Coil 3.4.0 |
| Playback | Media3 1.11.0, ExoPlayer, MediaSessionService |
| Data | YouTube Music InnerTube, NewPipe Extractor v0.26.3, Audius, OkHttp 4.12.0 |
| State and storage | Coroutines and StateFlow, kotlinx.serialization, SharedPreferences, Android Keystore |

See [the version catalog](gradle/libs.versions.toml) and [the app build file](app/build.gradle.kts) for dependency declarations.

## Build and run

1. Open the project in Android Studio and sync Gradle. Use Android Studio’s bundled JBR as the Gradle JDK if local Java is unavailable.
2. Enable USB debugging, connect the phone, and accept the debugging prompt.
3. Select the phone in Android Studio and click **Run**.

On Windows, build with PowerShell from the project root:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The latest debug build passed. The updated screens, wheel gestures, and end-to-end playback still need a physical-device check. See [CONTEXT.md](CONTEXT.md) for the architecture and handoff notes.
