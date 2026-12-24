# System Architecture Overview

> **Domain**: System Architecture  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Key Source Packages**: [`ui/`](../../app/src/main/java/com/podplay/app/ui/), [`player/`](../../app/src/main/java/com/podplay/app/player/), [`data/`](../../app/src/main/java/com/podplay/app/data/)

PodPlay is a native Android music player with a matte-black hardware click-wheel interface. It streams audio primarily via YouTube Music (with Audius as an alternate catalog) and leverages Jetpack Media3 for robust background playback.

## 1. Tech Stack
| Layer | Technologies |
| --- | --- |
| **Build & Tooling** | Kotlin 2.5.0, Gradle 9.6.0 on JDK 25, Android Gradle Plugin 9.5.3, version catalog, Java 17 source and target compatibility |
| **Platform** | Minimum API 26 (Android 8.0), Compile & Target API 37 |
| **UI & Layout** | Jetpack Compose BOM 2026.08.00, Material 3, Coil 3.4.0 |
| **Playback** | Jetpack Media3 1.11.0, ExoPlayer, MediaSessionService |
| **Data & Networking** | YouTube Music InnerTube, NewPipe Extractor v0.26.3, Audius, OkHttp 4.12.0 |
| **State & Storage** | Coroutines & StateFlow, kotlinx.serialization, SharedPreferences, Android Keystore (AES-GCM), `AppContainer` manual DI |

## 2. Component Change Matrix (Agent Quick Reference)

| Type of Change | Primary Source Files to Modify | Required Doc Updates |
| :--- | :--- | :--- |
| **Simple Bug Fix (Data Parsing)** | [`AudiusCatalog.kt`](../../app/src/main/java/com/podplay/app/data/AudiusCatalog.kt) | [`roadmap/backlog.md`](../roadmap/backlog.md), [`tracking/current-sprint.md`](../tracking/current-sprint.md) |
| **UI Screen / Wheel Gesture Change** | [`WheelPlayer.kt`](../../app/src/main/java/com/podplay/app/ui/screens/WheelPlayer.kt), [`RotaryWheelControl.kt`](../../app/src/main/java/com/podplay/app/ui/components/RotaryWheelControl.kt) | [`architecture/overview.md`](overview.md) |
| **Audio Playback Engine Refactor** | [`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt), [`PodPlayMediaService.kt`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt) | [`architecture/decisions.md`](decisions.md) |
| **YouTube Music Extractor Update** | [`InnerTubeClient.kt`](../../app/src/main/java/com/podplay/app/data/ytmusic/InnerTubeClient.kt), [`YouTubeAudioExtractor.kt`](../../app/src/main/java/com/podplay/app/data/ytmusic/YouTubeAudioExtractor.kt) | [`roadmap/backlog.md`](../roadmap/backlog.md) |
| **Auth / Storage Hardening** | [`LocalLibraryStore.kt`](../../app/src/main/java/com/podplay/app/data/local/LocalLibraryStore.kt), [`YtAuthManager.kt`](../../app/src/main/java/com/podplay/app/data/auth/YtAuthManager.kt) | [`roadmap/backlog.md`](../roadmap/backlog.md) |

## 3. Playback Controller State Machine

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> ResolvingStream : Track Selected
    ResolvingStream --> Playing : Stream Resolved
    ResolvingStream --> Error : Stream Fetch Failed
    Playing --> Paused : Pause Clicked / System Intercept
    Paused --> Playing : Resume Clicked
    Playing --> ResolvingStream : Next / Previous Track
    Error --> Idle : Reset / User Navigation
```

## 4. Display and wheel

`DeviceShell` keeps the wheel outside the Navigation Compose host. Its portrait layout gives the display 55% of the available height and the deck 45%. Search expands while the keyboard is visible.

```mermaid
graph LR
    Ring[RotaryWheelControl] --> Wheel[WheelController]
    Wheel -->|Home and transport| Host[WheelPlayer]
    Wheel -->|Rotate and Center| Page[Resumed destination]
    Page -->|Settings and Search| Session[BrowserSession]
    Session -->|Search catalog| Prefs[SharedPreferences]
    Page -->|Seek| Player[PlaybackController]
    Page -->|Volume| Audio[AudioManager]
```

Each 25 degrees advances one step. Home and Library share MenuList. Search replaces the queue with one song. Feed queues the selected shelf. Queue reads the Media3 timeline. A 450 ms center hold opens Queue or song actions. Output uses the active media route on API 33+, with a device-priority fallback on older phones. The LCD sheet routes wheel events to local volume, Cast discovery or pipeline inspection. Navigation Compose animates the LCD independently of the wheel.

[Settings](../../app/src/main/java/com/podplay/app/ui/screens/SettingsScreen.kt) lets the user choose a search catalog by touch or with the wheel. [BrowserSession](../../app/src/main/java/com/podplay/app/ui/screens/BrowserSession.kt) uses the saved `browser/use_audius` preference, defaulting to YouTube Music. A change cancels the pending search and clears its results while keeping the query for manual submission. Search filters likes and history by catalog before merging remote matches. Feed stays on YouTube Music, and queued tracks keep their original providers.

## 5. Data & DI Architecture

```mermaid
graph TD
    App[PodPlayApp] --> Container[AppContainer / DefaultAppContainer]
    UI[Jetpack Compose UI & WheelPlayer] --> Container
    Container --> Repo[YtMusicRepository / AudiusCatalog]
    Container --> Controller[PlaybackController]
    Container --> Auth[YtAuthManager]
    Container --> LocalStore[LocalLibraryStore]
    Repo --> InnerTube[InnerTubeClient & YouTubeAudioExtractor]
    Controller -->|select and control| MediaService[PodPlayMediaService and ExoPlayer playlist]
    MediaService -->|queue and playback state| Controller
    MediaService -->|resolve stream at load| Repo
    MediaService -->|qualified plays| LocalStore
    LocalStore --> History[Room HistoryDatabase]
    MediaService --> Cast[CastPlayback and CastPlayer]
```
