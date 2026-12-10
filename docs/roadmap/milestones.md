# Product Milestones and Roadmap

[Documentation hub](../README.md) · [Detailed backlog](backlog.md)

## Alpha release

- [x] Implement malformed-item handling in Audius, record actual playback in history, and use the Media3 playlist for the queue.
- [x] Add pull-request checks and a gated workflow for signed alpha APKs.
- [ ] Record the first successful GitHub Actions run for the updated workflow.
- [ ] Verify playback, sign-in behavior, system controls, and upgrade with the distribution APK on a supported device. [Device checklist](../guides/device-verification.md)
- [ ] Publish the first signed alpha and record its checksum and signer. [Release guide](../guides/alpha-release-guide.md)

## Follow-ups

- Confirm a provider-supported account flow that provides the library features PodPlay uses.
- Extend automated coverage for session and device controls, storage changes, and accessibility.
- Profile startup, catalog fetches, and playback before adding caching or performance changes.
- Revisit offline tracks and synced lyrics after the alpha baseline.
