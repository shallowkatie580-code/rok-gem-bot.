# GemScout — Android prototype

Independent Android prototype for a Rise of Kingdoms gem-mine assistant.

## Current version: 0.4.0-development
- Android app shell with explicit, user-approved MediaProjection screen capture.
- Foreground capture service samples the screen while the approved session is active.
- On-device ML Kit text recognition and conservative gem-deposit popup parsing.
- Mine ranking prioritizes free level 2 deposits, then level 1.
- Resumable center-out map viewport scan planner.
- Experimental red-pixel marker proposal detector, run on downscaled frames and surfaced in the app as unverified candidates.
- March assignment planner proposes unique assignments for marches marked AVAILABLE.
- Sun Tzu-inspired custom vector launcher icon and in-app emblem.
- Unit tests cover OCR parsing, mine ranking, map-grid planning, march assignment and synthetic marker proposals.

## Public visual research
Public Rise of Kingdoms guides provide examples of Level 1 and Level 2 gem-deposit popups, including the gem symbol, level, reserves and Gatherer fields. A public community bot repository documents template matching and snake-pattern map scanning as one approach. Its unlicensed image assets and source code are not copied into this project.

## Important capability boundary
This build is **not an Ardega equivalent and does not yet autonomously farm**.

The current pixel detector only proposes red regions. It is not a trained or validated gem-icon classifier; red UI elements and map decorations can be false positives. It does not yet identify the small white gem marker in every zoom mode, tap candidate locations, or pan/zoom the world map. The march planner only proposes assignments from supplied observations; it does not read live march availability or press Gather/March in the game.

The remaining work is a validated multi-scale map marker recognizer, camera navigation and coverage tracking, live march-state recognition, and a guarded Android interaction controller. Those must be validated against the actual game UI before unattended dispatch can be called reliable. Android MediaProjection requires the system consent flow for each session; AccessibilityService interaction, if enabled, also requires explicit user approval.

## Privacy and control
No game password or account credentials are requested. Screen capture and OCR run locally after Android's consent prompt. The user can stop the capture service in the app or from Android's system UI.

## Build
Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, Android SDK 35.
Run `gradle testDebugUnitTest assembleDebug` in an Android SDK environment.
