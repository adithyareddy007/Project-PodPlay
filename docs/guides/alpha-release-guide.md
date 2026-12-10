# PodPlay APK release guide

The workflow publishes signed alpha APKs and SHA-256 checksums to GitHub Releases. It accepts tags such as `v0.1.0-alpha` and `v0.1.0-alpha.2` on commits already in `main`. The exact tag `v0.1.1-alpha` publishes a prerelease using its section of [CHANGELOG.md](../../CHANGELOG.md). Only alpha tags trigger this workflow. [Workflow](../../.github/workflows/alpha-release.yml)

## Verify the candidate

Run Gradle with JDK 25 and Android SDK platform `platforms;android-37.0`.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

For a signed candidate, set `PODPLAY_KEYSTORE_FILE` to the local keystore path and supply `PODPLAY_KEYSTORE_PASSWORD`, `PODPLAY_KEY_ALIAS`, and `PODPLAY_KEY_PASSWORD` through your local secrets manager. Run `./gradlew :app:assembleRelease` with `-PpodplayVersionName` and a `-PpodplayVersionCode` greater than the APK used for the update test. [Device verification](device-verification.md)

## Configure signing

Create the GitHub environment `alpha-release`. Add the base64-encoded distribution keystore as `PODPLAY_KEYSTORE_BASE64`, plus `PODPLAY_KEYSTORE_PASSWORD`, `PODPLAY_KEY_ALIAS`, and `PODPLAY_KEY_PASSWORD`. Keep a protected backup of the keystore and credentials and record the public signer SHA-256 fingerprint with the release evidence. Preserve this signing identity for every update to the same package.

## Publish from main

1. After candidate verification, tag the reviewed commit on `main`.
   ```powershell
   git tag -a v0.1.1-alpha -m "PodPlay v0.1.1-alpha"
   git push origin v0.1.1-alpha
   ```
2. The workflow runs the Android checks and verifies the signed APK. It uses the workflow run number as the Android version code. Publish tags in release order to keep version codes increasing.
3. Verify the APK and its `.sha256` file under GitHub Releases. Compare the signer with the recorded fingerprint and attach the Actions and device evidence to the roadmap.
