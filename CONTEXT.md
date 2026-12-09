# PodPlay — Research & Project Context

> **Purpose:** Living context document capturing all research, architecture decisions, design constraints, and environment details for **PodPlay**. Keep this file (and `README.md`) updated whenever major design or implementation changes are made.

---

## 1. Project Goals & Constraints

* **Goal:** Build a personal-use, native Android music streaming app that uses **YouTube Music** for audio streaming and personalized recommendations.
* **Zero Backend / Zero Cost:**
  * 100% free to build and run—uses free Android tooling and direct APK sideloading/ADB deployment (no Google Play Developer fee, no 7-day re-signing expiration).
  * No custom backend server; the app runs natively on the phone and only uses the network to communicate with YouTube Music (and optional lyrics/metadata services like LRCLIB).
* **Authentication:** Supports logging into the user's Google / YouTube Music account so the app surfaces real personal recommendations (Home feed, mixes, Liked Songs, Library).

---

## 2. Ecosystem & Technical Research

### Reference Clients Studied
Modern open-source third-party YouTube Music clients demonstrate that rich native clients are viable without an intermediary backend:
* **LastWave** (`Clash-Projects/LastWave-Native`, `LastWave-Desktop`): Material 3 Expressive / "Liquid Glass" UI, USB DAC bit-perfect output, EQ, LRCLIB synced lyrics.
* **BitChord** (`kushagrasinghx/BitChord`): Apple Music–inspired dynamic album-art theming / Liquid Glass UI, animated lyrics, offline downloads, gapless/crossfade playback.
* **Metrolist** (`MetrolistGroup/Metrolist`), **SimpMusic** (`maxrave-dev/SimpMusic`), **Flow** (`Flow-Tube/Flow`), **Kreate**, **Echo**, **ArchiveTune**: Community clients built around Kotlin, Jetpack Compose, and YouTube's internal **InnerTube API**.

### How YouTube Music Integration Works (InnerTube API)
Clients communicate directly with `youtubei/v1/...`:
* `/browse` — Home feed, personalized shelves/mixes, charts, moods, and user library.
* `/search` — Songs, albums, artists, playlists, videos.
* `/next` — "Up Next" / Radio queues and related tracks (core recommendation engine).
* `/player` — Direct audio stream URLs (typically Opus/WebM or AAC/M4A).

### Authentication Strategy (Personal Login)
1. Embedded Android `WebView` navigates to `music.youtube.com` / Google Sign-In.
2. User signs in normally (including 2FA).
3. App reads session cookies via Android `CookieManager` (including `SAPISID`, `SID`, `HSID`, etc.) and stores them encrypted on-device (Android Keystore / `EncryptedSharedPreferences`).
4. InnerTube requests include the stored cookies and computed `SAPISIDHASH` authorization header.
5. *Operational caution:* Avoid aggressive bulk downloading to minimize any account flag risk on unofficial API usage.

### Critical Technical Hurdle: Cipher & `poToken`
YouTube protects direct stream URLs against `HTTP 403` errors and throttling using:
1. **Signature / `n`-parameter cipher deobfuscation**
2. **`poToken` (Proof of Origin / BotGuard)** validation

**Candidate Kotlin Solutions (to evaluate during scaffolding):**
* **InnerTubeX** (`MetrolistGroup/innertubex`): Kotlin Multiplatform InnerTube client handling streams, search, playlists, and player cipher logic.
* **zemer-cipher** (`ZemerTeam/zemer-cipher`): Kotlin Android library focused on cipher deobfuscation, `n`-transform handling, and `poToken` generation.
* **Offscreen WebView / JS Evaluator approach** (used in clients like AuraMusic / Flow / InnerTune forks) to mint valid `poToken` payloads locally on-device.

---

## 3. UI / UX Design Direction

The user explicitly clarified that "iPod-style" does **not** mean a literal 2000s retro hardware replica:

* **Theme:** Cohesive **blur / frosted-glass aesthetic** across the entire app, dynamically tinted by the active track's album art (using Android 12+ `RenderEffect` / Compose `Modifier.blur` with smooth gradient scrim fallbacks for older Android versions).
* **Geometry:** Strongly **circular / round** visual language:
  * Round **Now Playing** player with circular album art and a radial progress/scrub ring.
  * Circular frosted-glass action buttons, rounded cards/pills, and a floating round mini-player dock.
* **Interaction Model (Rotary + Touch Hybrid):**
  * **Rotary / Scroll-Wheel Controls:** Circular wheel / arc dial for smooth thumb scrolling through menus, feeds, and playlists—plus radial scrubbing—paired with subtle `HapticFeedback`.
  * **Touch-First Ease:** Every list item, button, card, and slider must also work cleanly via standard direct tapping and swiping so navigation never feels slow or restrictive.

---

## 4. Implemented Architecture & Stack

* **Build System:** Gradle `9.6.0` wrapper (`gradlew` / `gradlew.bat`), AGP `9.5.0` (built-in Kotlin `2.5.0`), `compileSdk = 37`, `minSdk = 26`, `targetSdk = 37`.
* **UI:** Kotlin + Jetpack Compose (`2026.08.00` BOM) + Coil 3 (`3.4.0`) + `DynamicBlurredBackdrop` (`Modifier.blur` on Android 12+) + custom `RotaryWheelControl` and `CircularScrubDisc` (`Canvas` + `pointerInput` angle tracking + `HapticFeedback`).
* **Media Playback:** AndroidX Media3 (`1.11.0`) `ExoPlayer` + `MediaSessionService` (`PodPlayMediaService`) + `PlaybackController` with automatic YT Music `/next` radio queueing.
* **YT Music & Auth:** Direct `OkHttp` + `kotlinx.serialization` `InnerTubeClient` (`PoTokenProvider` hook ready for WebView BotGuard minting if streams return 403), `LoginWebViewScreen` capturing cookies via `CookieManager`, and `YtAuthManager` encrypting cookies via Android Keystore AES-GCM + generating `SAPISIDHASH` headers.
* **Local Persistence:** `LocalLibraryStore` (SharedPreferences + JSON) for liked tracks and recently played history (can be upgraded to Room/SQLite later if needed).

---

## 5. Verified Development Environment

* **OS:** Windows 11 (`10.0.26300.0`)
* **CPU:** AMD Ryzen 7 5800U with Radeon Graphics (8 cores / 16 logical processors)
* **Memory:** 16 GB DDR4-3200 SODIMM (~13.9 GB Windows-usable, 2.1 GB hardware-reserved for iGPU)
* **Storage:** ~313 GB free on `C:\` (476 GB total)
* **Toolchain Status:**
  * **Android Studio:** Installed (`C:\Program Files\Android\Android Studio`, build `2026.2.3`), bundled JBR **OpenJDK 25.0.4.1** (`jbr-25`). *Note: Do not use JDK 26 in Android Studio's Download JDK dialog; point Gradle JDK to the bundled `jbr-25` (or JDK 25/21).*
  * **Android SDK:** Installed at `%LOCALAPPDATA%\Android\Sdk` (Android 17 / `android-37.0`, Build-Tools `36.0.0`, Platform-Tools/`adb`).
  * **System PATH Java:** Not installed globally; Gradle CLI builds use Android Studio's JBR (`JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`).
  * **Build Status:** `.\gradlew.bat assembleDebug` verified passing (`BUILD SUCCESSFUL`), producing `app/build/outputs/apk/debug/app-debug.apk`.
  * **Workflow:** Edit/generate code with Antigravity; compile and deploy directly to a physical Android phone via USB/Wireless Debugging in Android Studio (or via Gradle + `adb` CLI to save RAM instead of running an emulator).

---

## 6. Next Milestones & Runtime Notes

* **On-Device Runtime Verification (Pending):** Test `LoginWebViewScreen` cookie capture, `HomeScreen` personalized feeds, `SearchScreen`, `RotaryWheelControl` haptics, and `PodPlayMediaService` live audio playback on a physical Android phone.
* **Stream Protection Contingency:** If InnerTube `/player` stream URLs return `HTTP 403` on-device, implement an offscreen `WebView` BotGuard / `poToken` minter and wire it into `InnerTubeClient.poTokenProvider` (or integrate `InnerTubeX` / `zemer-cipher`).
* **Planned Enhancements:** Media3 `SimpleCache` for offline track caching, Room/SQLite upgrade for larger local libraries/play stats, and synced lyrics via LRCLIB.

---

## 7. Decision & Change Log

* **2026-12-09:** Initialized `README.md` and `CONTEXT.md` from architecture research and UI/UX direction. Target platform finalized as **Android** (with Google account login) using a **modern circular frosted-glass UI** with hybrid rotary + touch controls.
* **2026-12-09:** Added standard Android `.gitignore` (including `.idea/`, `.kotlin/`, `.navigation/`, `*.hprof`) and verified Android Studio + SDK (`android-37.0`, Build-Tools `36.0.0`, OpenJDK 25 JBR) installation.
* **2026-12-09:** Scaffolded the initial **PodPlay** Android project (`Gradle 9.6.0` wrapper, `AGP 9.5.0`, `compileSdk 37`), Media3 background service, `InnerTubeClient`, `WebView` cookie auth, circular frosted-glass screens, and tactile `RotaryWheelControl`. Aligned Compose BOM (`2026.08.00`) and Coil 3 (`3.4.0`) with `android-37.0` and verified `.\gradlew.bat assembleDebug` passes (`BUILD SUCCESSFUL`).
* **2026-12-09:** Updated `README.md` and `CONTEXT.md` with full implemented feature inventory, `jbr-25` Gradle JDK setup guidance, phone run/APK install steps, and pending on-device runtime milestones.
