# PodPlay

A personal, native Android music streaming app powered by **YouTube Music** as the audio and recommendation source—designed around a **modern frosted-glass, circular UI** with **hybrid rotary-wheel and touch controls**.

> **Status:** Planning & Pre-Scaffold (Android Studio SDK setup in progress)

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

## Planned Tech Stack

* **Language & UI:** Kotlin + Jetpack Compose (Material 3 base + custom Compose `Canvas` / `RenderEffect` blur & rotary gestures)
* **Audio Engine:** AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)
* **YT Music Integration:** InnerTube API client (`InnerTubeX` / `zemer-cipher` or equivalent + `WebView` `CookieManager` & `poToken` handling)
* **Local Storage:** Room (SQLite) + Android Keystore (`EncryptedSharedPreferences`)

---

## Development Setup

1. Install **Android Studio** (includes JDK, Android SDK, Build-Tools, and `adb`).
2. Enable **Developer Options** and **USB Debugging** (or Wireless Debugging) on your Android phone.
3. Open `c:\Project PodPlay` in Android Studio, let Gradle sync, and click **Run ▶** to install directly onto your phone.

*(See [CONTEXT.md](CONTEXT.md) for the full research notes, architecture decisions, and environment details.)*
