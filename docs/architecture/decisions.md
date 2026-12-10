# Architecture Decision Records (ADRs)

> **Domain**: Technical Decisions & Trade-offs  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Related Architecture**: [overview.md](overview.md)

## ADR 0001: Media3 ExoPlayer & Lazy Stream Resolution
- **Status**: Superseded by ADR 0002
- **Context**: PodPlay requires reliable background music streaming with support for custom remote extractors (YouTube Music / Audius) where remote stream URLs can expire quickly.
- **Decision**: Use Jetpack Media3 (`MediaSessionService` + ExoPlayer) coupled with lazy per-track stream URL resolution inside [`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt).
- **Consequences**:
  - Eliminates early stream URL expiration issues.
  - Keeps network calls lightweight by resolving streams only when playback is requested.
  - Enables seamless background playback and lockscreen controls via [`PodPlayMediaService.kt`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt).

## ADR 0002. Put the playlist in the Media3 service

**Status** — Accepted

The click wheel kept a track list while the media session exposed only a single item. Media3 now holds the full playlist, so its native next, previous, shuffle, and repeat controls apply to the queue displayed in the app. The data source resolves provider URLs as each item opens. Holding only provider IDs and metadata in the playlist avoids fetching expiring URLs for the entire list upfront.

The service accepts the app and trusted system controllers. Only the app can supply or replace playlist items. The queue lasts for the service lifetime, and a failed item stays in place for retry or skip. [Playback design](playback-engine.md)

## ADR 0003. Keep a single wheel outside the navigation host

**Accepted · 2026-12-10**

Page transitions and playback updates should leave the controls stationary. A wheel per route would duplicate gesture state and event handlers. DeviceShell owns the deck and BrowserSession retains one event stream. WheelPlayer handles transport and Home globally. Only the resumed destination handles rotation and selection, so outgoing destinations cannot also consume a step. Search hides the deck during keyboard input.
