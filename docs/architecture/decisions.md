# Architecture Decision Records (ADRs)

> **Domain**: Technical Decisions & Trade-offs  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Related Architecture**: [overview.md](overview.md)

## ADR 0001: Media3 ExoPlayer & Lazy Stream Resolution
- **Status**: Accepted
- **Context**: PodPlay requires reliable background music streaming with support for custom remote extractors (YouTube Music / Audius) where remote stream URLs can expire quickly.
- **Decision**: Use Jetpack Media3 (`MediaSessionService` + ExoPlayer) coupled with lazy per-track stream URL resolution inside [`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt).
- **Consequences**:
  - Eliminates early stream URL expiration issues.
  - Keeps network calls lightweight by resolving streams only when playback is requested.
  - Enables seamless background playback and lockscreen controls via [`PodPlayMediaService.kt`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt).
