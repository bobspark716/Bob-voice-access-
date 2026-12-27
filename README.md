# BOB Voice Access — Android source project

This is a native Kotlin Android starter project for BOB Voice Access. Package: `com.bob.voiceaccess`.

## Included
- Home dashboard and tap-to-talk voice assistant.
- Speech recognition with on-device recognition preference where Android supports it.
- Text-to-speech replies using the device's installed TTS voice.
- Voice commands for time/date, Wi-Fi, Bluetooth, mobile network, display, sound, battery, location, camera, YouTube, WhatsApp and settings.
- Phone Control Centre with shortcuts to Android's official settings activities.
- Separate subscription, themes, updates and help activities.
- Android manifest and runtime microphone permission handling.

## Build the APK on Android
1. Install a maintained Android IDE/build environment that supports Android Gradle Plugin 8.7.3 and Kotlin 2.0.21, or use Android Studio on a computer.
2. Extract this ZIP into a folder named `BOBVoiceAccess`.
3. Open that folder as an existing Gradle project.
4. Use JDK 17 and install Android SDK Platform 35 and Build Tools through the IDE's SDK manager.
5. Sync Gradle, then choose **Build > Build APK(s)** (or the IDE's equivalent).
6. The debug APK should be produced at `app/build/outputs/apk/debug/app-debug.apk`.
7. Transfer it to the phone and install it. Android may ask you to allow installation from that file manager.

This environment did not compile or test the APK. If Gradle reports a plugin/SDK download issue, resolve that in the IDE while connected to Wi-Fi/mobile data.

## Important implementation status
- **Voice recognition:** Android on-device recognition is selected when available. `EXTRA_PREFER_OFFLINE` is only a preference; it does not guarantee offline recognition. For guaranteed offline use, bundle a tested Vosk or sherpa-onnx model for the intended language and add an offline TTS voice. No speech model is bundled in this project.
- **Phone controls:** BOB opens official Android settings screens. Android/TECNO controls whether a setting can be changed directly. BOB does not silently toggle protected settings, read a lock-screen credential, or bypass the lock screen.
- **Subscription:** the screen is currently a UI placeholder. Phone OTP sign-in, monthly code issuing and secure server-side redemption must be connected to a real Firebase project before release. Do not ship a local-only activation check as paid-access security.
- **Updates:** the screen is currently a UI placeholder. A trusted HTTPS release feed, SHA-256 verification, download-size approval and Android's user-confirmed APK installer flow must be implemented before automatic updates are enabled.
- **Themes:** built-in theme selection is a UI placeholder; external skin-file importing is not implemented yet.
- **Wake word:** not included. The microphone starts only after the user taps the button, to avoid continuous background recording and battery/privacy issues.

## Device permissions
The app requests microphone permission when voice recognition is first used. Android speech recognition and TTS engines/language packs must be installed and configured on the phone. The app does not require accessibility permission for the included shortcuts.

## Before publishing
Set a real app signing key, test on the target TECNO model, add privacy policy and support contact, connect Firebase Auth/Functions/Firestore, implement secure entitlement verification and signed updates, and test all commands in airplane mode and on each supported Android version.
