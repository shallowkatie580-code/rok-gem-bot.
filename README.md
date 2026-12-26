# GemScout — Android prototype

Android prototype for a Rise of Kingdoms gem-mine assistant.

## Included
- User-approved Android MediaProjection screen capture while a session is active.
- On-device ML Kit OCR and conservative gem-deposit popup parsing.
- Mine ranking logic prioritizing free Level 2 deposits, then Level 1.
- Experimental red-region map proposals.
- An explicit, user-started 3×3 serpentine map sweep using AccessibilityService drag gestures, with 45% viewport overlap, progress broadcasts, and a stop control. The sweep request is queued from the app, then GemScout returns to Rise of Kingdoms and starts the gestures once the game is foregrounded. The map must already be open manually.
- Popup OCR must identify a Level 1/2 gem deposit, known-free gatherer and positive reserves before the service attempts Gather; it then attempts the exact March control.
- Unit tests for OCR parsing, mine ranking, map planning, march assignment and synthetic image proposals.

## Not ready for unattended farming
This is **not an Ardega equivalent and is not a verified hands-off farming bot**.

The current map detector looks for red pixel regions. Public guides describe a small white gem marker in zoomed-out/dot map mode, so this red-region detector is not a reliable match for the real map marker. It can propose unrelated red UI or map objects. The AccessibilityService may therefore tap the wrong map object, and Unity game controls may not be exposed as accessibility nodes. The popup OCR gate reduces the chance of dispatching from an unrelated popup, but it does not make map recognition reliable.

The map sweep now waits after each Android-accepted drag for a coherent global translation match between consecutive 48×28 grayscale samples from the central screen region. It estimates horizontal/vertical displacement and direction, compares each shifted match against a baseline over the same overlap, rejects weak or low-overlap matches, and stops if no acceptable match appears within 6.5 seconds. This is stronger than a simple changed-pixel count, but animations or repeated textures may still fool it, and the thresholds have only synthetic unit-test coverage—not validation on a real Rise of Kingdoms screen. It does not identify map landmarks, derive world coordinates, or prove full map coverage. It must be tested on the target device and game UI. The app still lacks validated map-marker recognition across zoom levels, reliable mine identification, live five-march state tracking, troop/commander selection, reliable march availability checks, and gathering-chain management. The interaction attempt has not been tested on a real device/game session. Do not treat a successful APK build or unit tests as proof that in-game automation works.

A real completion requires representative in-game map samples across zoom levels and device layouts, then device-level validation of each tap and dispatch step. Public popup screenshots alone are not enough to train or validate map-marker detection.

## Android permissions and privacy
- Android requires the user to approve MediaProjection screen capture for each session; capture cannot be silently enabled.
- AccessibilityService must be explicitly enabled in Android Settings by the user.
- No game password or account credentials are requested. OCR and image analysis run locally.
- The user can stop monitoring in the app or through Android system controls.

## Build
Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, Android SDK 35.
Run `gradle testDebugUnitTest assembleDebug` in an Android SDK environment.


## Explicit interaction arming
Accessibility interaction is disarmed by default, including after service restart. Enabling Android Accessibility alone does not permit taps. The user must separately press the in-app experimental arming button; the app's Stop action disarms it again. This is a safety guard, not proof that the experimental detector is accurate or that automated gathering is ready.
