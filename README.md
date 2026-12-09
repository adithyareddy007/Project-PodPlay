# PodPlay

A personal, native Android music streaming app powered by **YouTube Music** as the audio and recommendation source—designed around a **modern frosted-glass, circular UI** with **hybrid rotary-wheel and touch controls**.

> **Status:** Initial Android App Built & Verified (`.\gradlew.bat assembleDebug` passes with `Gradle 9.6.0` / `AGP 9.5.0`)

---

## Vision & Design

PodPlay blends the tactile joy of a rotary wheel music player with a modern, effortless smartphone touch interface:

* **Frosted Glass & Dynamic Blur Theme:** Full-screen, dynamically tinted blurred album-art backdrops across every screen with translucent glass surfaces.
* **Round Player & Circular Elements:** Circular album art centerpiece surrounded by a radial scrub/progress ring, orbiting round controls, floating round mini-player, and rounded UI elements throughout.
* **Hybrid Rotary + Touch Controls:** A thumb-friendly rotary scroll wheel / arc dial with subtle haptic ticks for scrolling and scrubbing—while every list, card, and control also supports standard direct tapping and swiping.
* **Personal & Local-First:** Runs natively on your Android phone with no custom backend server. Network traffic goes directly to YouTube Music (plus optional lyrics sources).

---

## Features Implemented (Current Build)

* **Google / YouTube Music Sign-In:** In-app `WebView` login (`LoginWebViewScreen`) capturing `SAPISID` / session cookies via `CookieManager` and encrypting them on-device via Android Keystore AES-GCM (`YtAuthManager`).
* **YT Music Feed, Search & Radio Recommendations:** Direct `InnerTubeClient` supporting `/browse` (Home & Library), `/search` (filtered by Songs, Videos, Albums, Playlists), `/next` (automatic Up Next radio queue), and `/player` stream lookup.
* **Native Background Playback:** AndroidX Media3 (`ExoPlayer` + `MediaSessionService` + `OkHttpDataSource`) with notification/lock-screen controls, audio focus handling, shuffle, and repeat modes.
* **Circular Frosted-Glass UI & Hybrid Rotary Wheel:**
  * `DynamicBlurredBackdrop` across all screens using active album art.
  * `CircularScrubDisc` with rotating circular artwork and radial drag/tap-to-seek ring.
  * Collapsible `RotaryWheelControl` with haptic ticks (`12°` steps) for one-handed scrolling & transport, paired with standard touch tapping/swiping.
  * `FloatingRoundMiniPlayer` and `CircularNavDock` (`Home`, `Search`, `Library`).
* **On-Device Library & History:** `LocalLibraryStore` tracking liked songs and recently played tracks locally.

### Upcoming / Not Yet Implemented
* Live physical-device verification of InnerTube stream URLs (add offscreen WebView `poToken` minter via `InnerTubeClient.poTokenProvider` if YouTube returns `403`).
* Offline track caching (`SimpleCache`) and synced lyrics (e.g., LRCLIB).

---

## Tech Stack & Project Structure

* **Language & UI:** Kotlin (`2.5.0`) + Jetpack Compose (`2026.08.00` BOM) + Coil 3 (`3.4.0`) + `RenderEffect` blur & custom `Canvas` rotary/scrub controls
* **Audio Engine:** AndroidX Media3 (`1.11.0`: `ExoPlayer` + `MediaSessionService` + `OkHttpDataSource`)
* **YT Music Integration:** Direct `InnerTubeClient` (`OkHttp` + `kotlinx.serialization`) + embedded `WebView` `CookieManager` (`SAPISIDHASH`) login
* **Local Storage:** On-device Keystore AES-GCM encrypted session storage (`YtAuthManager`) + JSON-backed `LocalLibraryStore`

### Key Files
* `app/src/main/java/com/podplay/app/MainActivity.kt` — Root Compose navigation, floating round mini-player, circular dock, and collapsible rotary wheel
* `app/src/main/java/com/podplay/app/PodPlayApp.kt` — App dependency container
* `app/src/main/java/com/podplay/app/ui/theme/GlassPrimitives.kt` & `Theme.kt` — Blurred album-art backdrop and frosted-glass modifiers
* `app/src/main/java/com/podplay/app/ui/components/RotaryWheelControl.kt` — Tactile frosted-glass rotary wheel with haptic ticks
* `app/src/main/java/com/podplay/app/ui/components/CircularPlayerComponents.kt` — Radial scrub disc, floating mini-player, and circular nav dock
* `app/src/main/java/com/podplay/app/ui/screens/` — `HomeScreen`, `SearchScreen`, `NowPlayingScreen`, `LibraryScreen`, `LoginWebViewScreen`
* `app/src/main/java/com/podplay/app/data/ytmusic/InnerTubeClient.kt` & `YtMusicRepository.kt` — YouTube Music InnerTube client & radio recommendations
* `app/src/main/java/com/podplay/app/data/auth/YtAuthManager.kt` — Keystore-encrypted YouTube Music cookie & `SAPISIDHASH` manager
* `app/src/main/java/com/podplay/app/data/local/LocalLibraryStore.kt` — Local favorites & play history
* `app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt` & `PlaybackController.kt` — Background Media3 playback service & controller

---

## How to Build & Run on Your Phone

### Option A: Run from Android Studio *(Recommended)*
1. **Gradle JDK Setting:** If Android Studio prompts to download a JDK, close the prompt and set **File → Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** to the bundled **`jbr-25` (`25.0.4.1`)** (avoid JDK `26` for Gradle `9.6.0`).
2. **Enable Phone Debugging:** On your Android phone, go to **Settings → About phone** → tap **Build number** 7 times, then enable **USB debugging** (or **Wireless debugging**) under **Developer options**.
3. **Run:** Connect your phone, tap **Allow USB debugging**, let Gradle Sync finish, select your phone in the top toolbar, and click **Run ▶** (`Shift + F10`).

### Option B: Install the Built APK Directly
* Build from terminal (`$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat assembleDebug`), then copy `app/build/outputs/apk/debug/app-debug.apk` to your phone and tap it to install (or run `adb install -r app\build\outputs\apk\debug\app-debug.apk`).

*(See [CONTEXT.md](CONTEXT.md) for the full research notes, architecture decisions, and environment details.)*
