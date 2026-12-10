# Physical Device Verification Protocol

> **Domain**: Quality Assurance & Manual Testing  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Code Review Reference**: [roadmap/backlog.md](../roadmap/backlog.md)

This protocol provides step-by-step instructions for verifying PodPlay features on a physical Android device connected via USB debugging.

## Prerequisites
1. Android physical device (API 26+) with USB debugging enabled.
2. Build and install the debug APK using JDK 25.
   ```powershell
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
  - Leaving the app with Android Home keeps playback running. Notification, lock-screen, and supported Bluetooth transport controls follow the same queue as the wheel.

### Test 3: Rotary Seeking & Now Playing Controls
- **Action**: On Now Playing, rotate the wheel clockwise to seek forward.
- **Expected Result**: Progress bar advances proportionally. Remaining/elapsed timestamps update.

### Test 4: Catalog Source Switching (Audius Fallback)
- **Action**: Open Settings, switch catalog source from YouTube Music to Audius, and search for a track.
- **Expected Result**: Search results refresh with Audius tracks and play successfully without crashing.

### Test 5. Account and session cleanup

Try YouTube Music sign-in. If Google accepts it, sign out and reopen sign-in to check that the previous session is cleared. If Google blocks the embedded browser, record the result and verify that guest playback still works on both catalogs. Keep account information and cookies out of the test evidence.

### Test 6. Queue and playback history

Select a middle item in a multi-item queue. Check next, previous, shuffle, and repeat through the wheel and Android transport controls. Check that a track paused during loading appears in Recently Played only after it starts. An unavailable stream should show a retry message and leave other entries available.

### Test 7. APK install and upgrade

Verify the release APK signature and checksum. Clean-install a signed candidate, add a liked track and play a song, then install a higher-version APK signed with the same key over it. Check that likes and history remain available. Record the device, Android API, commit, APK versions, and result for each test.
