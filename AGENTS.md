# PodPlay AI Agent Guidelines (`AGENTS.md`)

This document describes the product direction and repository conventions. See the [architecture overview](docs/architecture/overview.md) for implementation details, the [current sprint](docs/tracking/current-sprint.md) and [milestones](docs/roadmap/milestones.md) for verification status, and the [alpha release guide](docs/guides/alpha-release-guide.md) for publishing steps.

## 1. Product Direction & Aesthetics
- PodPlay is a personal Android music player with a matte-black chassis and a rounded near-black display.
- In portrait, display and click-wheel deck use a 55/45 split.
- Features white-dot Home selection, white track highlights, square cover artwork, and artwork-driven glow on Now Playing.
- Supports dual interaction: direct touch and wheel navigation (25 degrees per step, center to select or toggle seek, left/right skip, bottom toggle play/pause, Home navigation).

## 2. Tech Stack & Dependencies
- **Build** — Kotlin 2.5.0, Gradle 9.6.0 on JDK 25, AGP 9.5.3, and Java 17 source and target compatibility.
- **Android**: Min SDK 26, Compile & Target SDK 37.
- **UI**: Jetpack Compose BOM 2026.08.00, Material 3, Coil 3.4.0.
- **Playback**: Media3 1.11.0, ExoPlayer, CastPlayer, MediaSessionService, `OkHttpDataSource.Factory`.
- **Data**: YouTube Music InnerTube, NewPipe Extractor v0.26.3 (`YouTubeAudioExtractor`), Audius (`AudiusCatalog`), OkHttp 4.12.0.
- **State & Storage**: Coroutines & StateFlow, kotlinx.serialization, Room for history, SharedPreferences for likes, Android Keystore AES-GCM (`YtAuthManager`).

## 3. Architecture & Core Package Map
- `MainActivity.kt`: Hosts Jetpack Compose.
- `PodPlayApp.kt`: Initializes global store, repositories, auth manager, and playback controller.
- `ui/screens/WheelPlayer.kt`: Navigation Compose host. `BrowserSession.kt` holds selection, search state and the shared wheel controller.
- `ui/components/RotaryWheelControl.kt`: Angle-based drag input, haptics, and click-wheel touch zones.
- `player/PodPlayMediaService.kt` owns the ExoPlayer playlist and resolves streams as tracks load.
- `player/PlaybackController.kt` sends playback commands and exposes the session state through `PlayerUiState`.
- `data/ytmusic/InnerTubeClient.kt` & `YtMusicRepository.kt`: YouTube Music streaming and search.
- `data/AudiusCatalog.kt`: Audius catalog integration with JSON exception safety guards.
- `data/local/LocalLibraryStore.kt`: Local library and recent play history persistence.
- `data/auth/YtAuthManager.kt`: Secure Keystore token persistence and sign-out cookie clearing.

## 4. Agent Operational Rules & Documentation Sync
- Follow the **`podplay-doc-sync`** skill protocol whenever modifying code:
  1. Update `docs/roadmap/backlog.md` when resolving bugs.
  2. Update `docs/tracking/current-sprint.md` for active tasks.
  3. Reference the Component Change Matrix in `docs/architecture/overview.md` when altering core packages.
