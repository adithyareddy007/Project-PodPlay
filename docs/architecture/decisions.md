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

## ADR 0004. Record listening time in the service and switch the session player

**Accepted · 2026-12-10**

The UI can close while audio continues. The service measures elapsed playing time across pauses and buffering. At half the duration or 30 seconds, whichever comes first, Room increments the track count and trims history to 100 entries in a transaction. Legacy rows retain their relative order and start with one play.

The same MediaSession exposes the local ExoPlayer or remote CastPlayer. The receiver needs HTTPS URLs, so Cast resolves the playlist before transfer. Long queues and expiring provider URLs can cause failures. The local player remains available for fallback.

## ADR 0005. Relay receiver requests through the playback service

**Accepted · 2026-12-10**

Signed provider URLs can depend on the requesting client. The service now relays audio through a session-scoped Wi-Fi endpoint and prefers AAC for casting. This keeps provider URLs off the receiver and requires the phone to remain on Wi-Fi. Local playback continues to resolve streams on demand.
