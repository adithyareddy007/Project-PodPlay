# PodPlay Alpha Release Guide

> **Domain**: CI/CD & Release Operations  
> **Parent Hub**: [docs/README.md](../README.md)  
> **Workflow File**: [../../.github/workflows/alpha-release.yml](../../.github/workflows/alpha-release.yml)

This guide outlines how to tag, build, and publish the 1st Alpha release (`v0.1.0-alpha`) of PodPlay to GitHub Releases.

---

## 1. Local Verification Before Release
Before tagging a release, ensure the app compiles and passes unit tests cleanly:
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```
The debug APK will be compiled at `app/build/outputs/apk/debug/app-debug.apk`.

---

## 2. Tagging & Publishing via GitHub Actions
GitHub Actions automates compiling and uploading the APK when a version tag is pushed:

1. Create and push an annotated release tag:
   ```powershell
   git tag -a v0.1.0-alpha -m "PodPlay 1st Alpha Release v0.1.0-alpha"
   git push origin v0.1.0-alpha
   ```
2. Navigate to your GitHub repository under **Actions** to watch the build pipeline run.
3. Once completed successfully, check **Releases** on GitHub. You will find `PodPlay-v0.1.0-alpha.apk` attached automatically with generated release notes.
