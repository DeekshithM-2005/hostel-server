# HostelCare Android App

Modern Android application for the HostelCare college hostel complaint, facility, and mess management platform.

## Tech Stack & Architecture
- **Language:** Kotlin 2.0 (`JvmTarget.JVM_21`)
- **UI Framework:** Jetpack Compose with Material 3 + Light Glassmorphism
- **Architecture:** MVVM + Clean Architecture (`data`, `domain`, `presentation`, `service`, `util`)
- **Dependency Injection:** Dagger Hilt
- **Networking:** Retrofit 2 + OkHttp 4 + Certificate Pinning (`CertificatePinner`)
- **Local Storage:** Room Database (offline cache) + DataStore Preferences + `EncryptedSharedPreferences` (AES-256)
- **Messaging:** Firebase Cloud Messaging (`HostelCareFirebaseMessagingService`) + `hostelcare://complaints/{id}` deep links
- **Security Hardening:** R8/ProGuard minification, debug log stripping, `FLAG_SECURE`, root/emulator detection, and 15-minute inactivity session timeout

---

## Security Architecture
1. **Network Security & Certificate Pinning**:
   - Release builds enforce strict HTTPS-only via `app/src/main/res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`).
   - Debug builds selectively isolate emulator/localhost cleartext overrides inside `app/src/debug/res/xml/network_security_config.xml`.
   - `CertificatePinnerProvider` pins both primary and backup SPKI SHA-256 hashes on the main API `OkHttpClient` and the `TokenAuthenticator` refresh client.
2. **Screen Protection (`FLAG_SECURE`)**:
   - `SecureScreenEffect` enables `WindowManager.LayoutParams.FLAG_SECURE` on `LoginScreen` and `ProfileScreen` to prevent screenshots, screen recording, and recents thumbnails.
3. **Device Integrity & Session Timeout**:
   - `DeviceSecurityChecker` checks root binaries/test-keys and emulator fingerprints off the UI thread (`Dispatchers.IO`) at launch and surfaces an advisory/warning dialog.
   - `SessionTimeoutManager` tracks user touch activity and foreground resume timestamps, revoking remote refresh/access tokens and wiping the local cache after 15 minutes of inactivity.
4. **R8 & Debug Log Stripping**:
   - `proguard-rules.pro` strips `android.util.Log` and `timber.log.Timber` calls via `-assumenosideeffects` in release builds, and `HttpLoggingInterceptor` is omitted outside `BuildConfig.DEBUG`.

---

## Release Build & Signing Guide

### 1. Prerequisites
- JDK 21 (configured via `JAVA_HOME`)
- Android SDK (API 35)

### 2. Extract Production TLS Certificate Pins
Extract the SPKI SHA-256 pins (primary + backup intermediate/next key) from your production API server:
```bash
openssl s_client -servername api.hostelcare.edu -connect api.hostelcare.edu:443 </dev/null 2>/dev/null \
  | openssl x509 -pubkey -noout \
  | openssl pkey -pubin -outform der \
  | openssl dgst -sha256 -binary \
  | openssl enc -base64
```

### 3. Configure Keystore Signing (`keystore.properties`)
Generate a release keystore (if creating a new key):
```bash
keytool -genkeypair -v -keystore keystore/hostelcare-release.jks \
  -alias hostelcare_release -keyalg RSA -keysize 2048 -validity 10000
```
Copy `keystore.properties.example` to `keystore.properties` (never commit `keystore.properties` or `*.jks`):
```properties
storeFile=../keystore/hostelcare-release.jks
storePassword=<YOUR_STORE_PASSWORD>
keyAlias=hostelcare_release
keyPassword=<YOUR_KEY_PASSWORD>
```
Or provide credentials via CI environment variables: `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

### 4. Build Signed Release APK & Play Store AAB
Run unit tests, Android Lint, and build signed release artifacts:
```powershell
cd hostelcare-android
.\gradlew.bat testDebugUnitTest lintDebug
.\gradlew.bat assembleRelease bundleRelease `
  -PRELEASE_BASE_URL="https://api.hostelcare.edu/api/v1/" `
  -PPINNED_HOST="api.hostelcare.edu" `
  -PCERT_PIN_PRIMARY="sha256/<PRIMARY_PIN_BASE64>" `
  -PCERT_PIN_BACKUP="sha256/<BACKUP_PIN_BASE64>"
```

### 5. Output Artifacts & ProGuard Mapping
- **Signed Release APK:** `app/build/outputs/apk/release/app-release.apk`
- **Signed Release App Bundle (AAB):** `app/build/outputs/bundle/release/app-release.aab`
- **R8 Mapping File (save for crash symbolication):** `app/build/outputs/mapping/release/mapping.txt`

Verify the APK signature with Android SDK `apksigner`:
```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

---

## Automatic Backend Connectivity (Emulator & Cloud)
- **Local Emulator (`debug` default `http://10.0.2.2:3000/api/v1/`):** When running/installing the `debug` variant in Android Studio on Windows, `app/build.gradle.kts` (`ensureLocalBackendRunning`) checks port `3000` automatically and starts `../hostelcare-backend/scripts/start-backend-service.ps1` if needed.
- **24/7 Cloud Backend (Render / Railway):** To point `debug` builds at your deployed HTTPS backend instead of `localhost`, pass `-PDEBUG_BASE_URL="https://<your-api-domain>/api/v1/"` (or set `DEBUG_BASE_URL` in `gradle.properties`).
