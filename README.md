# GemScout — Android prototype

Independent Android prototype for a Rise of Kingdoms gem-mine assistant.

## Current version: 0.3.0
- Android app shell and opt-in AccessibilityService foundation.
- One-shot screen capture using Android MediaProjection after explicit user consent.
- On-device ML Kit text recognition for the captured screen.
- Conservative popup parser for gem deposit level, reserves, and gatherer status.
- A mine-ranking module that prioritizes level 2 before level 1 and filters occupied or low-confidence candidates.
- Unit tests for ranking and popup parsing.
- GitHub Actions debug APK build.

## Current capability boundary
This is **not an Ardega-equivalent yet**. It can capture one screen after the Android consent prompt and OCR a gem-deposit information popup when it is already open. It does not yet scan the world map, locate map tiles autonomously, pan/zoom the map, read available marches, select commanders, or send gather commands. Do not leave it running unattended or assume it farms automatically.

The parser only marks a mine free when the popup text explicitly says `Gatherer None`; unclear OCR is treated as unknown, not free. Its displayed confidence is a heuristic, not a calibrated model score.

## Visual references
See [docs/gem-mine-visual-reference.md](docs/gem-mine-visual-reference.md) for the public Level 1 and Level 2 popup screenshots and the exact text signals used.

## Build
Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, Android SDK 35.
Run `gradle testDebugUnitTest assembleDebug` in an Android SDK environment.

## Privacy and control
No game password or account credentials are requested. Screen capture requires Android's own consent flow and the image stays in the app's private storage. Accessibility access is optional; the service currently observes event types only and does not click or control the game.
