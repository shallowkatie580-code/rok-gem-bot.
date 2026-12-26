# GemScout — Android prototype

Independent Android prototype for a Rise of Kingdoms gem-mine assistant.

## Current version: 0.2.0
- Android app shell and opt-in AccessibilityService foundation.
- A deterministic mine-ranking module that accepts externally detected candidates.
- Unit tests for level priority, occupancy filtering, confidence threshold, and distance tie-breaking.
- GitHub Actions workflow intended to build and upload a debug APK.

## Important status
**This is not an Ardega-equivalent yet.** The app does not currently capture the game screen, visually detect gem mines, read march status, or issue game commands. The ranking module only processes candidate observations supplied by another component. These capabilities need implementation and validation on a real device before describing this as an automatic bot.

## Build
Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, Android SDK 35.
Run gradle testDebugUnitTest assembleDebug in an Android SDK environment.

## Privacy and control
No game password or account credentials are requested. Accessibility access is optional and user-enabled in Android Settings. The service currently logs event types only.
