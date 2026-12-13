# Voice Universe

A standalone native Android project for a consent-based voice effects studio.

## Current status

This is the initial Android scaffold. It includes the app shell, microphone permission flow, Shizuku provider declaration, and a GitHub Actions debug-APK workflow.

**Live cellular-call and third-party VoIP microphone routing are not implemented or verified yet.** Android does not provide an ordinary public API for replacing the microphone stream in arbitrary call apps. Shizuku can grant elevated shell access on a non-rooted device, but call routing still depends on Android version, OEM audio policy and hardware. The app must show a verified compatibility result before claiming that a call is being processed.

## Build

GitHub Actions runs on pushes to `main` and manual dispatches. The workflow builds the debug APK and uploads it as the `voice-universe-debug-apk` artifact.

## Safety and privacy

- Voice processing should remain on-device by default.
- Only use voice models you own or have explicit permission to use.
- Do not use the app to impersonate someone or deceive call participants.
- Emergency calls must bypass all audio processing.
- Provide an immediate natural-microphone bypass and a persistent indication when call routing is active.

## Platform target

- Android 12+ (API 31+)
- Java 17 / Kotlin
- Shizuku integration scaffold
