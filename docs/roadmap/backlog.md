# Code Review Backlog & Source Deep-Links

> **Domain**: Code Quality & Technical Backlog  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Active Execution Checklist**: [tracking/current-sprint.md](../tracking/current-sprint.md)

This document tracks all known bugs, security items, and code debt from commit `8b04c8b` with direct links to target source files.

## 1. Functional Bugs
- [x] Audius skips malformed entries and distinguishes an invalid response from an empty catalog. [Parser tests](../../app/src/test/java/com/podplay/app/data/AudiusCatalogTest.kt)
- [x] Recently Played records actual playback in the service. [History tests](../../app/src/test/java/com/podplay/app/player/PlaybackHistoryTest.kt)
- [x] Sign-out removes the stored account and clears WebView cookies. Verify sign-out on a supported device. [Account storage](../../app/src/main/java/com/podplay/app/data/auth/YtAuthManager.kt)
- [x] Restore the missing Settings control for switching Search between YouTube Music and Audius. [Settings](../../app/src/main/java/com/podplay/app/ui/screens/SettingsScreen.kt) · [Search tests](../../app/src/test/java/com/podplay/app/ui/screens/BrowserSessionTest.kt)
- [ ] Verify that the configured media data source User-Agent resolves the previously reported stream 403 errors. [Device checklist](../guides/device-verification.md)
- `[ ]` **[BUG] Google Sign-in WebView Restriction**: Embedded WebViews in [`LoginWebViewScreen.kt`](../../app/src/main/java/com/podplay/app/ui/screens/LoginWebViewScreen.kt) trigger `disallowed_useragent`.
- [x] The wheel and system controls share the Media3 queue and use its shuffle and repeat modes. [Playback design](../architecture/playback-engine.md)
- `[x]` **[BUG] Login Callback Multi-firing**: `LoginWebViewScreen` fires callback on every page finish. (Fixed via `captured` flag in Alpha 1)
- `[ ]` **[PERF] Repeated Network Calls**: `InnerTubeClient` re-fetches full feeds with no caching layer.

## 2. Security & Privacy
- `[x]` **[SECURITY] Backup Configuration Risk**: `android:allowBackup="false"` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) configured to prevent Keystore decryption failure on restore. (Fixed in Alpha 1)
- `[ ]` **[SECURITY] Plain String Cookies**: Cookie headers held in memory as unencrypted strings in `AuthState`.
- [x] Media3 admits the app and trusted system controllers. Queue modification is reserved for the app. Verify notification and Bluetooth controls on a device. [Media session](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt)
- [x] Verify the Gradle distribution against its published SHA-256 and pin GitHub Actions to commit SHAs. [Gradle wrapper](../../gradle/wrapper/gradle-wrapper.properties)
- [ ] Evaluate dependency verification for JitPack and the rest of the build classpath. [Version catalog](../../gradle/libs.versions.toml)

## 3. Dead Code & Hygiene
- `[ ]` **[DEBT] Unreferenced Screens**: `GuestPlaybackScreen`, `HomeScreen`, `LibraryScreen`, `NowPlayingScreen`, `SearchScreen`.
- `[ ]` **[DEBT] Unused Components**: `CircularPlayerComponents` (`PlayerNavigation`, `MiniPlayer`).
- [x] Provider requests propagate coroutine cancellation to OkHttp. [Cancellation tests](../../app/src/test/java/com/podplay/app/data/ProviderRequestsTest.kt)
- [ ] Review hardcoded provider client versions and check TalkBack, touch targets, and contrast on a supported device.
- [x] Improve output sheet readability by blurring the moving track title behind it on Android 12 and newer.
