# PodPlay changelog

## Unreleased

- Choose YouTube Music or Audius in Settings by tapping a row or pressing the wheel center. Search remembers the catalog and shows matching songs from that catalog in likes and history.

## v0.1.1-alpha

### Added

- Browse YouTube Music shelves in Feed and revisit the last 100 tracks in Recently Played.
- Hold the center button on a song to add it to the queue or play it next. Open Queue from Library or by holding the center button in Now Playing.
- Use the Audio output sheet for volume, Cast discovery and live codec, decoder and output details.
- Added adaptive launcher artwork, themed icons and a matching notification icon.

### Changed

- Centered the Home and Library menus and redesigned Now Playing around square artwork, scrolling titles and a blurred background.
- Turn the wheel to adjust volume. Press the center to seek in 5-second steps, or turn quickly for 15-second steps. Touch scrubbing is also available.
- Search starts playback with a single song. Feed and Recently Played build queues from the selected list.
- Added sliding back navigation and a playback shutdown request when PodPlay is cleared from Recents.

### Fixed

- Use the active media route and device name for audio output. Previously the speaker label always read “Phone speaker”.
- Blur artwork and text beneath the output sheet to keep its controls readable.
- Relay Cast audio through the phone over Wi-Fi, with byte-range support and local playback fallback.

### Known limitations

- Cast handoff and recovery still need verification on a physical receiver. Some providers may reject playback.
- Settings, the four library browsing categories and non-song Feed entries are placeholders.

## v0.1.0-alpha

First public Android alpha with click-wheel navigation, YouTube Music and Audius playback, background controls and signed APK downloads.

[Original release](https://github.com/adithyareddy007/Project-PodPlay/releases/tag/v0.1.0-alpha)
