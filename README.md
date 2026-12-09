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

## Core Features (Planned)

* **Google / YouTube Music Sign-In:** In-app `WebView` login to unlock personalized Home feeds, Supermix, Liked Songs, and Library playlists.
* **YT Music Recommendations & Radio:** Powered by InnerTube `/browse` and `/next` ("Up Next" / Radio) endpoints.
* **Native Background Playback:** Powered by AndroidX **Media3 (ExoPlayer)** with lock-screen controls, Bluetooth/headset media buttons, gapless playback, and optional offline caching.
* **Local Library & Stats:** On-device Room (SQLite) database for cached tracks, custom playlists, play counts, and listening history.
* **100% Free Personal Build:** Built with free open-source tools and sideloaded directly to your phone—no Play Store account or subscription fees required.

---

## Tech Stack & Project Structure

* **Language & UI:** Kotlin (`2.5.0`) + Jetpack Compose (`2026.08.00` BOM) + Coil 3 (`3.4.0`) + `RenderEffect` blur & custom `Canvas` rotary/scrub controls
* **Audio Engine:** AndroidX Media3 (`ExoPlayer` + `MediaSessionService` + `OkHttpDataSource`)
* **YT Music Integration:** Direct `InnerTubeClient` (`OkHttp` + `kotlinx.serialization`) with `/browse`, `/search`, `/next`, and `/player` endpoints + embedded `WebView` `CookieManager` (`SAPISIDHASH`) login
* **Local Storage:** On-device Keystore AES-GCM encrypted session storage (`YtAuthManager`) + JSON-backed `LocalLibraryStore` (liked songs & play history)

### Key Files
* `app/src/main/java/com/podplay/app/MainActivity.kt` — Root Compose navigation, floating round mini-player, circular dock, and collapsible rotary wheel
* `app/src/main/java/com/podplay/app/ui/components/RotaryWheelControl.kt` — Tactile frosted-glass rotary wheel with haptic ticks
* `app/src/main/java/com/podplay/app/ui/components/CircularPlayerComponents.kt` — Radial scrub disc, floating mini-player, and circular nav dock
* `app/src/main/java/com/podplay/app/data/ytmusic/InnerTubeClient.kt` — YouTube Music InnerTube client & radio recommendations
* `app/src/main/java/com/podplay/app/data/auth/YtAuthManager.kt` — Keystore-encrypted YouTube Music cookie & `SAPISIDHASH` manager
* `app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt` — Background Media3 playback service

---

## Development Setup

1. Install **Android Studio** (includes JDK, Android SDK, Build-Tools, and `adb`).
2. Enable **Developer Options** and **USB Debugging** (or Wireless Debugging) on your Android phone.
3. Open `c:\Project PodPlay` in Android Studio, let Gradle sync, and click **Run ▶** to install directly onto your phone.

*(See [CONTEXT.md](CONTEXT.md) for the full research notes, architecture decisions, and environment details.)*
