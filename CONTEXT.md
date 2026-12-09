# PodPlay Project Context

## Product direction

PodPlay is a personal Android music player with a matte-black chassis and a SUDO-style display. The four reference mockups guide Home, playlist detail, song browsing, and Now Playing. In portrait, the display and click-wheel deck use a 52/48 split. The portrait mockups use a white-dot Home selection, white track highlights, square cover artwork, and an artwork-driven glow on Now Playing.

The app supports both direct touch and wheel navigation. A menu shows up to four rows, and the window shifts one row as the selection moves past its edge. Center opens the selection or plays the highlighted track. Left and right skip tracks, the bottom button toggles playback, and Home navigates according to the current screen. On Now Playing, rotation seeks through the track.

## Architecture

- `MainActivity.kt` hosts Compose. `PodPlayApp.kt` creates the repository, local store, auth manager, and playback controller.
- `ui/screens/WheelPlayer.kt` contains the active browsing and playback UI. Its `BrowserSession` ViewModel holds the screen stack and each screen’s selection and visible window. Live search matches local liked and recent tracks by title, artist, or album and debounces queries to the selected remote source.
- `ui/components/RotaryWheelControl.kt` handles angle-based drag input, haptic steps, and the wheel tap zones.
- `player/PodPlayMediaService.kt` owns Media3 ExoPlayer and its media session. `PlaybackController.kt` owns the app queue and publishes `PlayerUiState` through StateFlow. It resolves each track when needed, which keeps remote stream URLs from being resolved far ahead of playback.
- `data/ytmusic/InnerTubeClient.kt` handles YouTube Music browsing, search, playlists, radio recommendations, and direct stream lookup. `YtMusicRepository.kt` tries `YouTubeAudioExtractor.kt`, backed by NewPipe Extractor v0.26.3, before its InnerTube audio fallback. BitChord informed this choice. PodPlay has its own resolver chain and service integration.
- `data/AudiusCatalog.kt` supplies an alternate catalog of publicly streamable tracks. Source selection is available in Settings. PodPlay connects to the providers directly.
- `LocalLibraryStore.kt` stores liked tracks and recent plays in SharedPreferences as JSON. `YtAuthManager.kt` protects optional YouTube Music session data using an Android Keystore AES-GCM key.

See [README.md](README.md) for build commands and stack versions. Gradle CLI builds on this Windows setup used Android Studio’s bundled JBR.

## Verification and handoff

- The latest `:app:assembleDebug` passed on December 9, 2026. The `:app:testDebugUnitTest` task reported `NO-SOURCE`.
- An earlier emulator check verified that moving past the fourth Home row reveals more menu entries. The current one-row window shift and ring gestures still need device verification.
- The next session starts with an Android Studio sync and a run on the USB-debugging phone. While signed out, search in YouTube Music, choose a result with both touch and the wheel, and confirm Now Playing opens with audible playback and advancing time. Then verify pause, skip, seek, and returning to the previous screen while playback continues.
- If a stream fails, record the selected source, track title, error shown in the app, and the relevant Logcat lines before changing the resolver. YouTube Music availability and optional account sign-in still need end-to-end confirmation.
- Offline caching and synced lyrics remain future work.

## Decision history

- December 9, 2026. The initial prototype used a circular frosted-glass player and dock. The current design replaced that layout with the reference-driven matte-black display and tactile wheel.
- December 9, 2026. Song selection moved to native Media3 playback. YouTube Music became the default source, with Audius available in Settings.
