# Voice Universe

A standalone native Android voice-effects studio and call-audio project.

## Included in this build

- Native Android app (Kotlin).
- On-device live microphone monitor with selectable original voice effects.
- Presets: Natural, Deep Narrator, Bright Pop, Classic Robot, Alien Radio, Vintage Radio, Monster, and Digital Glitch.
- Microphone permission flow and immediate stop control.
- Experimental Shizuku call-uplink route probe for devices whose OEM audio stack permits it.
- GitHub Actions debug APK build.

## Call compatibility: important distinction

Android does not provide an ordinary public API for replacing the microphone stream in arbitrary cellular or third-party VoIP apps. Shizuku can provide a privileged shell process on a non-rooted phone, but that does not override Samsung's modem, audio HAL, or OEM call-routing policy. The experimental call injection route must be tested on the target phone and must never be described as working just because an AudioTrack was created.

The dependable software workaround is an **in-app Voice Universe call**: Voice Universe owns the call's microphone capture and outgoing media, applies the selected effect before encoding, and sends that processed audio to the other participant. This requires a real-time media engine plus a signaling service to connect two users. It is a separate calling feature, not a hidden override of the Samsung Phone app. It is not included as a functioning two-party call in this version yet.

## Build

GitHub Actions runs on pushes to main and manual dispatches. The workflow builds the debug APK and uploads it as the voice-universe-debug-apk artifact.

## Privacy and responsible use

- Voice processing should remain on-device by default.
- Presets in this app are original sound effects, not exact copies of named real people.
- Real-person voice models may only be added when the voice owner has explicitly authorized their use.
- Clearly disclose voice effects to call participants; do not use them to deceive or impersonate.
- Emergency calls must bypass all audio processing.
- Provide an immediate natural-microphone bypass and a persistent indication whenever call routing is active.

## Platform target

- Android 12+ (API 31+)
- Java 17 / Kotlin
- Shizuku optional for experimental call routing
