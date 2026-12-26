# GemScout — Android prototype

Independent Android prototype for a Rise of Kingdoms gem-mine assistant.

## Current version: 0.4.0-development
- Android app shell with explicit, user-approved MediaProjection screen capture.
- Foreground capture service samples the screen while the approved session is active.
- On-device ML Kit text recognition and conservative gem-deposit popup parsing.
- Mine ranking prioritizes free level 2 deposits, then level 1.
- New map viewport sweep planner: creates a resumable center-out grid of map cells.
- New march assignment planner: proposes one-to-one assignments for marches explicitly marked AVAILABLE, prioritizing level 2 and rejecting occupied, uncertain, or invalid mine observations.
- Unit tests cover OCR parsing, mine ranking, map-grid coverage/resume, and march assignment.

## Important capability boundary
This build is **not an Ardega equivalent and does not yet autonomously farm**.

The map sweep module only plans which viewport cells should be inspected. It does not recognize gem-mine icons from map pixels, pan/zoom the game camera, infer map coordinates, or verify path accessibility. The march module only produces proposed assignments from trusted observations; it does not read live march states or tap the Gather button. Those capabilities need a validated game-screen visual detector and a carefully guarded Android interaction controller, tested against real game screens and UI states.

No real-game map screenshot dataset or trained gem-marker detector is included, so claiming reliable map discovery would be misleading. Android screen capture requires the system consent flow for each projection session. Any AccessibilityService interaction must be explicitly enabled by the device owner and must stop when the UI state is uncertain. Do not leave this prototype unattended or assume it farms automatically.

## Privacy and control
No game password or account credentials are requested. Screen capture is performed locally after Android's consent prompt. The user can stop the capture service in the app or from Android's system UI.
 
## Build
Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, Android SDK 35.
Run `gradle testDebugUnitTest assembleDebug` in an Android SDK environment.
