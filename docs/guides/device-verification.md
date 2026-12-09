# Physical Device Verification Protocol

> **Domain**: Quality Assurance & Manual Testing  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Code Review Reference**: [roadmap/backlog.md](../roadmap/backlog.md)

This protocol provides step-by-step instructions for verifying PodPlay features on a physical Android device connected via USB debugging.

## Prerequisites
1. Android physical device (API 26+) with USB debugging enabled.
2. Build and install debug APK:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat :app:assembleDebug
   ```

---

## Test Suite

### Test 1: Click-Wheel & 4-Row Menu Window Shifting
- **Action**: Rotate the click wheel clockwise and counter-clockwise on the Home menu.
- **Expected Result**: 
  - Selection moves up and down smoothly.
  - When selection moves past the 4th row, the menu window shifts by exactly one row.
  - Haptic feedback triggers on each step.

### Test 2: Audio Playback & Media3 Service Continuity
- **Action**: Select a track from YouTube Music search results. Tap center or Play on the click-wheel.
- **Expected Result**:
  - Track opens in Now Playing. Audio starts playing within 1-2 seconds.
  - Media notification appears with track metadata and playback controls.
  - Pressing Home button allows background playback while browsing other screens.

### Test 3: Rotary Seeking & Now Playing Controls
- **Action**: On Now Playing, rotate the wheel clockwise to seek forward.
- **Expected Result**: Progress bar advances proportionally. Remaining/elapsed timestamps update.

### Test 4: Catalog Source Switching (Audius Fallback)
- **Action**: Open Settings, switch catalog source from YouTube Music to Audius, and search for a track.
- **Expected Result**: Search results refresh with Audius tracks and play successfully without crashing.

### Test 5: Sign-Out Session Cleanup
- **Action**: Log into YouTube Music via WebView screen. Then trigger `signOut()`.
- **Expected Result**: User session is fully cleared; reopening login does not auto-sign-in without credentials.
