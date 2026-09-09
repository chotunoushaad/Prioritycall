# Developer Setup Guide

This guide provides instructions for setting up a local development environment for **PriorityCall**, configuring local properties, and managing signing configurations securely.

---

## 1. Prerequisites

Before building the project, ensure you have installed:
- **JDK 17**: OpenJDK 17 LTS (e.g., Eclipse Temurin, Amazon Corretto, or Android Studio's bundled JBR 17).
- **Android Studio**: Iguana (2023.2.1) or newer.
- **Android SDK Platform**: API Level 34 (Android 14).
- **Android SDK Build-Tools**: 34.0.0.

---

## 2. Setting Up `local.properties`

The `local.properties` file is machine-specific and is strictly excluded from version control by `.gitignore`.

Create a file named `local.properties` in the root of the project:

```properties
# Path to your local Android SDK installation
# macOS default:
sdk.dir=/Users/<username>/Library/Android/sdk

# Linux default:
# sdk.dir=/home/<username>/Android/Sdk

# Windows default:
# sdk.dir=C:\\Users\\<username>\\AppData\\Local\\Android\\Sdk
```

---

## 3. Debug Builds (No Signing Configuration Required)

For day-to-day development, debugging, and running unit tests, no signing configuration is needed. The Android Gradle Plugin automatically generates and utilizes the default debug keystore (`~/.android/debug.keystore`):

```bash
# Build the debug APK
./gradlew assembleDebug

# Output location:
# app/build/outputs/apk/debug/app-debug.apk
```

---

## 4. Release Signing Configuration (Optional / Production)

For building signed release bundles (`.aab`) or release APKs, credentials must **never** be hardcoded or committed to version control.

### Option A: Environment Variables (Recommended for CI/CD)
Configure the following environment variables in your shell or CI/CD secrets manager:

```bash
export RELEASE_STORE_FILE="/absolute/path/to/your/release.jks"
export RELEASE_STORE_PASSWORD="your_keystore_password"
export RELEASE_KEY_ALIAS="your_key_alias"
export RELEASE_KEY_PASSWORD="your_key_password"
```

### Option B: Local Override in `local.properties` (Development Only)
You may optionally define these values locally in your private, gitignored `local.properties`:

```properties
RELEASE_STORE_FILE=keystore/release.jks
RELEASE_STORE_PASSWORD=your_keystore_password
RELEASE_KEY_ALIAS=your_key_alias
RELEASE_KEY_PASSWORD=your_key_password
```

### Generating a Custom Release Keystore (If Needed)
To generate a personal 4096-bit RSA release signing key:

```bash
mkdir -p keystore
keytool -genkeypair \
  -v \
  -keystore keystore/release.jks \
  -alias your_alias \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -storetype JKS
```

> [!CAUTION]
> Back up your `release.jks` in a secure, off-site location (such as a hardware key, password manager, or secure enterprise vault). If this key is lost, you cannot submit app updates to existing Google Play users.

---

## 5. Verification Commands

Verify your build and environment with the following commands:

```bash
# Clean and run all 146 unit tests
./gradlew clean test

# Run Android Lint static analysis
./gradlew lint

# Build release bundle
./gradlew bundleRelease
```
