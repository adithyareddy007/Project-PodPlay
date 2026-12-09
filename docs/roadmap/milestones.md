# Product Milestones & Roadmap

> **Domain**: Product Roadmap  
> **Parent Hub**: [docs/README.md](../docs/README.md)  
> **Detailed Backlog**: [backlog.md](backlog.md)

## Phase 1: Stability & Bug Fixes (`v0.1.0-alpha`) — [COMPLETED & VERIFIED]
- `[x]` Guard Audius catalog JSON parsing against malformed items ([`AudiusCatalog.kt`](../../app/src/main/java/com/podplay/app/data/AudiusCatalog.kt)).
- `[x]` Fix recently played recording logic to require confirmed playback state ([`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt)).
- `[x]` Implement proper WebView sign-out session cookie clearing ([`YtAuthManager.kt`](../../app/src/main/java/com/podplay/app/data/auth/YtAuthManager.kt)).
- `[x]` Refine shuffle and repeat loop conditions to prevent infinite shuffle loops ([`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt)).
- `[x]` Configure network User-Agent headers (`OkHttpDataSource.Factory`) and backup security settings (`allowBackup="false"`).
- `[x]` Establish automated GitHub CI/CD release workflow (`.github/workflows/alpha-release.yml`).

## Phase 2: Testing, Security Hygiene & Dead Code Cleanup (Upcoming)
- **Unit & UI Testing**: Set up JUnit, MockK, and Coroutines test dispatchers to test `PlaybackController` and repositories.
- **Physical Device Verification**: Execute manual test protocol on a connected device ([Device Verification Protocol](../guides/device-verification.md)).
- **Security Audit (Remaining Items)**: Review exported Media3 service (`PodPlayMediaService`) permissions and supply chain dependencies.
- **Dead Code Purge**: Clean up unreferenced legacy screens (`GuestPlaybackScreen`, `HomeScreen`, etc.) and unused components.

## Phase 3: Feature Enhancements (Future)
- **Catalog Feed Caching**: Implement in-memory/disk caching for InnerTube browse responses to avoid redundant network calls.
- **Offline Track Caching**: Local caching of audio stream chunks.
- **Synced Lyrics**: Lyrics retrieval and synchronization support during Now Playing.
