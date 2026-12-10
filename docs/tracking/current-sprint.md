# Alpha reliability sprint

[Documentation hub](../README.md) · [Backlog](../roadmap/backlog.md) · [Harsha’s review](https://github.com/adithyareddy007/Project-PodPlay/issues/2)

- [x] Keep the Gradle daemon on JDK 25 and add build, unit-test, and lint jobs.
- [x] Add unit coverage for playback history, provider cancellation, and malformed Audius responses.
- [x] Use Media3 as the playlist owner and restrict external controller commands.
- [x] Constrain the account WebView and document the Google sign-in limitation.
- [x] Record the maintainer’s USB phone smoke test and the passing GitHub Actions build, test, and lint checks. [Alpha milestones](../roadmap/milestones.md)
- [x] Verify an in-place upgrade between local candidates signed with the distribution key. [Alpha milestones](../roadmap/milestones.md)
- [x] Configure GitHub signing and verify the first signed alpha release, its checksum, and its signing certificate. [Alpha release](https://github.com/adithyareddy007/Project-PodPlay/releases/tag/v0.1.0-alpha)
- [ ] Finish the device checklist for both catalogs, Bluetooth, and sign-in. [Device verification](../guides/device-verification.md)

## Unreleased player redesign

- [x] Build the portrait Home, Search and Now Playing screens with one shared wheel.
- [ ] Check haptics, artwork, media volume and five-second seeking on a physical phone.
- [x] Add Library, Queue, Room history, cached YouTube Music shelves and output selection.
- [ ] Verify USB and Bluetooth route changes, Cast transfer in both directions and receiver failure recovery with physical hardware.
- [x] Center menus, add accelerated scrubbing, artwork backdrops, predictive navigation and launcher assets.
- [x] Implement task removal cleanup, active output naming, pipeline diagnostics and a session-scoped Cast proxy.
- [x] Prepare the v0.1.1-alpha README, changelog, version name and signed release workflow.
