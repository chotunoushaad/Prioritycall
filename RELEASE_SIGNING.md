# PriorityCall Release Signing & Distribution

This guide covers generating a release keystore, configuring local or CI signing without committing secrets, building signed release artifacts, and distributing builds via Google Play Internal Testing so Play Protect recognizes and trusts the app across devices.

## 1. Generate a Release Keystore

Store your keystore **outside** the Git repository (for example, `~/keystores/prioritycall-release.jks`) and back it up securely in a password manager.

```bash
mkdir -p ~/keystores

keytool -genkeypair -v \
  -keystore ~/keystores/prioritycall-release.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias prioritycall-upload
```

- Keep your keystore file, store password, key alias, and key password backed up safely.

## 2. Configure Signing Credentials

### Local Development (`local.properties`)

Add these four properties to the root `local.properties` file (already excluded by `.gitignore`):

```properties
PRIORITYCALL_STORE_FILE=/Users/apple/keystores/prioritycall-release.jks
PRIORITYCALL_STORE_PASSWORD=your_store_password
PRIORITYCALL_KEY_ALIAS=prioritycall-upload
PRIORITYCALL_KEY_PASSWORD=your_key_password
```

### CI / Environment Variables

If `local.properties` does not define a property, `app/build.gradle.kts` falls back to environment variables with the exact same names:

- `PRIORITYCALL_STORE_FILE`
- `PRIORITYCALL_STORE_PASSWORD`
- `PRIORITYCALL_KEY_ALIAS`
- `PRIORITYCALL_KEY_PASSWORD`

If any variable is missing or the keystore file does not exist, the `release` signing config is skipped so unsigned local builds still succeed.

## 3. Build Signed Release Artifacts

Run from the project root (using JDK 17 or 21):

```bash
# Signed Android App Bundle (.aab) — required for Google Play
./gradlew clean bundleRelease

# Signed APK (.apk) — for local/direct testing
./gradlew clean assembleRelease
```

Outputs:
- **AAB:** `app/build/outputs/bundle/release/app-release.aab`
- **APK:** `app/build/outputs/apk/release/app-release.apk`

Optional signature verification (requires Android SDK Build-Tools `apksigner`):

```bash
apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
```

Confirm that **v1** is `false` and **v2** / **v3** are `true` (compatible with `minSdk = 26`).

## 4. Distribute via Google Play Internal Testing

Sideloaded APKs signed with a new local key often trigger Google Play Protect or OEM security warnings on other devices—especially for apps holding `ROLE_DIALER` / `InCallService`. Distributing through **Google Play Internal Testing** establishes trust across test devices:

1. In [Google Play Console](https://play.google.com/console), create or open the **PriorityCall** app.
2. Enable **Play App Signing** (Google manages the final app signing key; your local keystore acts as the upload key).
3. Go to **Test and release → Testing → Internal testing → Create new release**.
4. Upload `app/build/outputs/bundle/release/app-release.aab`, add release notes, and roll out to the internal track.
5. Under the **Testers** tab, add tester Google accounts and share the opt-in link so testers install PriorityCall directly from Google Play.
