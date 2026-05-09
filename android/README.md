# SoftwareEdu Android build

This module is a small native Android APK scaffold for the software education progression experience.

## Reproducible build path

The repo now includes a Gradle wrapper generated with Gradle 8.10.2. To build the debug APK on a machine with Android SDK platform 35 installed:

```bash
cd android
./gradlew :app:assembleDebug
```

The debug APK is produced at:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

## Toolchain used for verification

The main workspace verified the build with:

- JDK 17
- Android SDK command-line tools
- Android SDK Platform 35
- Android SDK Build Tools 35.0.0
- Gradle wrapper 8.10.2

Local SDK paths belong in `android/local.properties`, which is intentionally ignored by git:

```properties
sdk.dir=/opt/android-sdk
```

## Backend API base URL

`BuildConfig.PROGRESSION_API_BASE_URL` defaults to `http://10.0.2.2:5166`, which reaches the host backend from the Android emulator. Override the `buildConfigField` in `app/build.gradle` or add a build flavor when using a physical device or deployed API.

## Runtime behavior

The app renders demo progression data immediately, then attempts to hydrate from the backend progression API. API failures fall back to the demo repository so designers/testers can still inspect the UI while backend services are down.
