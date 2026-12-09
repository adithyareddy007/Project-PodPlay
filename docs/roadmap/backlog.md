# Code Review Backlog & Source Deep-Links

> **Domain**: Code Quality & Technical Backlog  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Active Execution Checklist**: [tracking/current-sprint.md](../tracking/current-sprint.md)

This document tracks all known bugs, security items, and code debt from commit `8b04c8b` with direct links to target source files.

## 1. Functional Bugs
- `[x]` **[BUG] Audius List Failure**: `AudiusCatalog.track()` in [`AudiusCatalog.kt`](../../app/src/main/java/com/podplay/app/data/AudiusCatalog.kt) uses un-guarded `getString`, failing the entire list on malformed items. (Fixed in Alpha 1)
- `[x]` **[BUG] Recently Played Records Failed Tracks**: `recordPlay` in [`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt) runs before playback is confirmed. (Fixed in Alpha 1)
- `[x]` **[BUG] Sign-out Session Persistence**: `signOut()` in [`YtAuthManager.kt`](../../app/src/main/java/com/podplay/app/data/auth/YtAuthManager.kt) only clears app preferences; WebView cookies persist. (Fixed in Alpha 1)
- `[x]` **[BUG] Stream 403 Errors**: Stream requests in [`InnerTubeClient.kt`](../../app/src/main/java/com/podplay/app/data/ytmusic/InnerTubeClient.kt) through shared OkHttpClient lack required client User-Agent headers. (Fixed via OkHttpDataSource.Factory in Alpha 1)
- `[ ]` **[BUG] Google Sign-in WebView Restriction**: Embedded WebViews in [`LoginWebViewScreen.kt`](../../app/src/main/java/com/podplay/app/ui/screens/LoginWebViewScreen.kt) trigger `disallowed_useragent`.
- `[x]` **[BUG] Infinite Shuffle Loop**: Shuffle logic in [`PlaybackController.kt`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt) picks random tracks indefinitely with repeat off. (Fixed with played shuffle tracking in Alpha 1)
- `[x]` **[BUG] Login Callback Multi-firing**: `LoginWebViewScreen` fires callback on every page finish. (Fixed via `captured` flag in Alpha 1)
- `[ ]` **[PERF] Repeated Network Calls**: `InnerTubeClient` re-fetches full feeds with no caching layer.

## 2. Security & Privacy
- `[x]` **[SECURITY] Backup Configuration Risk**: `android:allowBackup="false"` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) configured to prevent Keystore decryption failure on restore. (Fixed in Alpha 1)
- `[ ]` **[SECURITY] Plain String Cookies**: Cookie headers held in memory as unencrypted strings in `AuthState`.
- `[ ]` **[SECURITY] Exported Media3 Service**: `PodPlayMediaService` in [`PodPlayMediaService.kt`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt) is `exported="true"` with open controller acceptance (`onGetSession`).
- `[ ]` **[SECURITY] Supply Chain**: JitPack dependency and Gradle wrapper missing SHA checksums in [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml).

## 3. Dead Code & Hygiene
- `[ ]` **[DEBT] Unreferenced Screens**: `GuestPlaybackScreen`, `HomeScreen`, `LibraryScreen`, `NowPlayingScreen`, `SearchScreen`.
- `[ ]` **[DEBT] Unused Components**: `CircularPlayerComponents` (`PlayerNavigation`, `MiniPlayer`).
- `[ ]` **[DEBT] Quality**: Hardcoded client versions (`WEB_REMIX`), CancellationException swallowing in `runCatching`, and missing `contentDescription` for accessibility.
