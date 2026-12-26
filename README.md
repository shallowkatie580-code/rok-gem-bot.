# GemScout — read-only Android assistant

GemScout is a user-consented, local-only visual assistant prototype for Rise of Kingdoms.

## Safety changes in this build
- Removed the AccessibilityService declaration from the installed app.
- Removed all game-clicking, map-swipe, automation-arming, and march-dispatch controls from the app UI.
- No game input is sent. The app only samples the screen after the Android MediaProjection consent prompt and analyzes captured text/images locally.
- Android's MediaProjection consent is required for each capture session.
- No game password or account credentials are requested.

## Current analysis capabilities
- On-device ML Kit OCR for visible text and gem-deposit popup parsing.
- Experimental red-region map proposals. These are NOT confirmed gem mines and can match unrelated red UI/map objects.
- The intended ranking policy is Level 2 gem mines first, then Level 1 when no Level 2 option is available. Reliable map marker recognition across zoom levels is not yet validated.
- The app does not read reliable live march availability or dispatch marches. The player chooses and sends a march manually in the game.

## Important limitations
This is a read-only assistant prototype, not an unattended farming bot and not an Ardega equivalent. A successful build or unit tests do not prove that OCR or map proposals work reliably in the live game. It still needs representative in-game validation on the target HONOR Android 14 device.

## Google Play Protect
Removing Accessibility-based game interaction reduces the app's requested capability and attack surface, but does not guarantee Play Protect will stop warning. Play Protect may warn about sideloaded or unrecognized APKs independently. Do not disable Play Protect or bypass its warning. If a warning persists, use Play Protect's details/report flow and distribute through a trusted, reviewed channel. This repository's CI debug APK is a test build, not a Play-distributed release.

## Build
Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, Android SDK 35.
Run `gradle testDebugUnitTest assembleDebug` in an Android SDK environment.
