# PodPlay AI Agent Guidelines (`AGENTS.md`)

This document serves as the single source of truth for AI coding agents working within the PodPlay codebase, consolidating all technical context, product direction, and conventions.

## 1. Product Direction & Aesthetics
- PodPlay is a personal Android music player with a matte-black chassis and a SUDO-style display.
- In portrait, display and click-wheel deck use a 52/48 split.
- Features white-dot Home selection, white track highlights, square cover artwork, and artwork-driven glow on Now Playing.
- Supports dual interaction: direct touch and wheel navigation (4-row menu window shift, center to select/play, left/right skip, bottom toggle play/pause, Home navigation).

## 2. Tech Stack & Dependencies
- **Build**: Kotlin 2.5.0, Gradle 9.6.0, AGP 9.5.3, Java 17 source/target compatibility.
- **Android**: Min SDK 26, Compile & Target SDK 37.
- **UI**: Jetpack Compose BOM 2026.08.00, Material 3, Coil 3.4.0.
- **Playback**: Media3 1.11.0, ExoPlayer, MediaSessionService, `OkHttpDataSource.Factory`.
- **Data**: YouTube Music InnerTube, NewPipe Extractor v0.26.3 (`YouTubeAudioExtractor`), Audius (`AudiusCatalog`), OkHttp 4.12.0.
- **State & Storage**: Coroutines & StateFlow, kotlinx.serialization, SharedPreferences (`LocalLibraryStore`), Android Keystore AES-GCM (`YtAuthManager`).

## 3. Architecture & Core Package Map
- `MainActivity.kt`: Hosts Jetpack Compose.
- `PodPlayApp.kt`: Initializes global store, repositories, auth manager, and playback controller.
- `ui/screens/WheelPlayer.kt`: Screen stack coordinator & `BrowserSession` ViewModel.
- `ui/components/RotaryWheelControl.kt`: Angle-based drag input, haptics, and click-wheel touch zones.
- `player/PodPlayMediaService.kt`: Media3 ExoPlayer background audio service.
- `player/PlaybackController.kt`: Manages playback queue, `PlayerUiState` StateFlow, and lazy per-track stream resolution.
- `data/ytmusic/InnerTubeClient.kt` & `YtMusicRepository.kt`: YouTube Music streaming and search.
- `data/AudiusCatalog.kt`: Audius catalog integration with JSON exception safety guards.
- `data/local/LocalLibraryStore.kt`: Local library and recent play history persistence.
- `data/auth/YtAuthManager.kt`: Secure Keystore token persistence and sign-out cookie clearing.

## 4. Agent Operational Rules & Documentation Sync
- Follow the **`podplay-doc-sync`** skill protocol whenever modifying code:
  1. Update `docs/roadmap/backlog.md` when resolving bugs.
  2. Update `docs/tracking/current-sprint.md` for active tasks.
  3. Reference the Component Change Matrix in `docs/architecture/overview.md` when altering core packages.
