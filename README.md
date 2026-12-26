# GemScout — Android prototype

GemScout is an independent Android assistant prototype for Rise of Kingdoms. This repository currently builds a debug APK with an accessibility-service foundation and a local status screen.

## Current scope (0.1.0)
- Android app shell and accessibility-service registration.
- Explicit user-controlled enablement through Android Accessibility settings.
- Local event/text observation only; no account login, credential collection, network upload, or unattended game actions.

## Important limitation
Rise of Kingdoms renders much of its world map as game graphics. Accessibility events alone cannot reliably identify gem mines, their levels, occupancy, or march state. Automated mine recognition and reliable march control are **not implemented** in this prototype and require a separately validated on-device vision workflow.

## Build
Open with Android Studio (AGP 8.7.3, JDK 17, compile SDK 35), or run `gradle assembleDebug` in an environment with Android SDK installed.

## Permissions
The accessibility service is optional and must be enabled manually by the device owner in Android Settings. It does not start automatically.
