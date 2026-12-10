# Product Milestones and Roadmap

[Documentation hub](../README.md) · [Detailed backlog](backlog.md)

## Alpha release

- [x] Implement malformed-item handling in Audius, record actual playback in history, and use the Media3 playlist for the queue.
- [x] Add pull-request checks and a gated workflow for signed alpha APKs.
- [x] Verify debug and release assembly, unit tests, and lint on GitHub Actions. [Passing run on PR #1](https://github.com/adithyareddy007/Project-PodPlay/actions/runs/48444762226)
- [x] Confirm the updated app runs on a USB-connected phone. The maintainer reported the app working on December 10, 2026. On an Android 17 emulator, Audius playback and background next-track control worked, and an upgrade between two APKs signed with the same test key preserved the selected catalog.
- [x] Verify an in-place upgrade from local candidate version code 101 to 102 with the distribution key. The maintainer reported the install and upgrade checks passed.
- [x] Publish `v0.1.0-alpha` as a signed GitHub prerelease on December 10, 2026. Its signing certificate matched both local candidate APKs, and the published checksum matched the GitHub APK asset digest. [Release](https://github.com/adithyareddy007/Project-PodPlay/releases/tag/v0.1.0-alpha) · [Actions run](https://github.com/adithyareddy007/Project-PodPlay/actions/runs/48454086301)
- [ ] Record remaining device checks for both catalogs, Bluetooth controls, and provider sign-in behavior. [Device checklist](../guides/device-verification.md)

Published APK SHA-256 — `1a5e3f6ab99306617a28fb1770159d6a88729e914e5fe1b62e702ebd68327860`

Distribution signing certificate SHA-256 — `a2786991dc2e5d4d8b263f73c2252092a2be2c32b83c213875db5fd46bc8d795`

## Follow-ups

- Confirm a provider-supported account flow that provides the library features PodPlay uses.
- Extend automated coverage for session and device controls, storage changes, and accessibility.
- Profile startup, catalog fetches, and playback before adding caching or performance changes.
- Revisit offline tracks and synced lyrics after the alpha baseline.

## Unreleased click-wheel interface

Home, Library, Feed, Queue, Recently Played and Output share the click-wheel shell with Search and Now Playing. Physical route changes and Cast handoff still need device testing.

The LCD now supports predictive navigation, artwork backdrops, touch and wheel scrubbing, and an audio output sheet. Cast relay and hardware-specific output routing require physical device verification.
The v0.1.1-alpha candidate and [release notes](../../CHANGELOG.md) are prepared. Publication and signed upgrade verification are pending.
