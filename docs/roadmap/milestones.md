# Product Milestones and Roadmap

[Documentation hub](../README.md) · [Detailed backlog](backlog.md)

## Alpha release

- [x] Implement malformed-item handling in Audius, record actual playback in history, and use the Media3 playlist for the queue.
- [x] Add pull-request checks and a gated workflow for signed alpha APKs.
- [x] Verify debug and release assembly, unit tests, and lint on GitHub Actions. [Passing run on PR #1](https://github.com/adithyareddy007/Project-PodPlay/actions/runs/48444762226)
- [x] Confirm the updated app runs on a USB-connected phone. The maintainer reported the app working on December 10, 2026. On an Android 17 emulator, Audius playback and background next-track control worked, and an upgrade between two APKs signed with the same test key preserved the selected catalog.
- [ ] Verify playback, sign-in behavior, system controls, and upgrade with the distribution APK on a supported device. [Device checklist](../guides/device-verification.md)
- [ ] Publish the first signed alpha and record its checksum and signer. [Release guide](../guides/alpha-release-guide.md)

## Follow-ups

- Confirm a provider-supported account flow that provides the library features PodPlay uses.
- Extend automated coverage for session and device controls, storage changes, and accessibility.
- Profile startup, catalog fetches, and playback before adding caching or performance changes.
- Revisit offline tracks and synced lyrics after the alpha baseline.
