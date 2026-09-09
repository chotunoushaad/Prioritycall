# PriorityCall

[![Android CI](https://img.shields.io/badge/Platform-Android-3DDC84.svg?logo=android)](https://www.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-7F52FF.svg?logo=kotlin)](https://kotlinlang.org)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-34%20(Android%2014)-green.svg)](https://developer.android.com)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-blue.svg)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-Proprietary-lightgrey.svg)](#license)

**PriorityCall** is an Android communication application engineered for life-critical and emergency call management. It provides prioritized call filtering, carrier-grade active in-call controls, emergency automated answering for whitelisted contacts, strict E.164 phone number normalization, and on-device event logging.

---

## Key Features

- **Emergency Auto-Answer**: Configurable auto-answer delay and schedules for whitelisted emergency contacts.
- **Telecom In-Call Screen**: Carrier-grade Jetpack Compose in-call screen featuring real-time duration timer, hardware mute control, speakerphone/earpiece audio routing, Bluetooth headset discovery, and an interactive 12-key DTMF dialpad.
- **Telecom Lifecycle Fidelity**: Sole source of truth bound directly to Android's `InCallService` and `Call.Callback` (zero naive UI polling loops).
- **Strict E.164 Matching**: Powered by Google's `libphonenumber` for international format parsing and matching.
- **Priority Call History**: Encrypted, local Room database tracking call outcomes (`AUTO_ANSWERED`, `MISSED`, `REJECTED`, `LOCK_CONFLICT`) with multi-criteria filtering.
- **Default Dialer Integration**: Compliant with Android's `RoleManager.ROLE_DIALER` workflow, with prominent in-app rationales and OEM sideload assistance.

---

## Technical Stack & Architecture

- **Language**: Kotlin 1.9.22
- **UI Framework**: Jetpack Compose with Material 3
- **Android Telecom**: Android `InCallService`, `Call`, `CallAudioState`
- **Concurrency & State**: Kotlin Coroutines & `StateFlow`
- **Persistence**: Android Jetpack Room with custom migrations
- **Phone Number Parsing**: Google `libphonenumber` (8.13.39)
- **Unit Testing**: JUnit 4, Mockito, Robolectric

---

## System Requirements

- **Android Studio**: Iguana (2023.2.1) / Koala / Ladybug or newer
- **JDK**: OpenJDK 17 (LTS)
- **Android SDK**:
  - `compileSdk`: **34** (Android 14)
  - `minSdk`: **26** (Android 8.0 Oreo)
  - `targetSdk`: **34** (Android 14)
- **Gradle**: 8.7+ with Android Gradle Plugin 8.3.0

---

## Quick Start & Build Instructions

### 1. Clone the Repository
```bash
git clone <REPOSITORY_URL>
cd PriorityCall
```

### 2. Configure Local Environment
Follow the instructions in [SETUP.md](SETUP.md) to configure your `local.properties` file with your Android SDK path:
```properties
sdk.dir=/path/to/your/android-sdk
```

### 3. Build with Bundled or System JDK 17
```bash
# Run unit test suite (146 tests)
./gradlew test

# Run Android Lint analysis
./gradlew lint

# Build installable Debug APK
./gradlew assembleDebug

# Build Google Play Release App Bundle (.aab)
./gradlew bundleRelease
```

---

## Installation & Deployment

### Installing Debug APK via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Granting Default Phone App Role
PriorityCall requires the Default Phone app role (`ROLE_DIALER`) to manage incoming calls and display the in-call interface:
1. Open **PriorityCall** on your physical device.
2. Tap the **Set as Default Phone App** prompt and select PriorityCall.
3. **Samsung One UI 6+ / Android 14+ Sideload Notice**: If sideloading via APK rather than Google Play, Android restricts sensitive permissions by default. Navigate to:
   *Settings > Apps > PriorityCall > ⋮ (top right) > Allow restricted settings*.

---

## Hardware Validation Status

- **Automated Tests**: 100% passing (146 unit tests across decision engine, arbitration lock, audio controller, and lifecycle callback suites).
- **Static Analysis**: 0 Android Lint errors.
- **Physical Device Testing**: Validation protocol documented in `device_validation_checklist.md`. Testing on physical Samsung Galaxy (One UI 6) and Google Pixel devices is underway.

---

## Security & Privacy

PriorityCall operates with strict privacy principles:
- **Zero Remote Data Collection**: No user audio, contact lists, or call events are ever transmitted off the device.
- **Credential Protection**: Release signing keys, passwords, and private configurations are strictly decoupled and never committed to Git. See [SECURITY.md](SECURITY.md) for details.

---

## License

Copyright © 2026 PriorityCall Project. All rights reserved.
