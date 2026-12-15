# DeltaRun

**DeltaRun** is a native Android athletic stopwatch, sprint timer, and outdoor GPS run tracker built with Kotlin and Jetpack Compose. Designed for track sprinters, distance runners, and everyday athletes, it pairs physical volume-button timing controls with real-time GPS telemetry, 3D warm-up/cool-down coaching, Health Connect integration, and custom home-screen widgets—while keeping your performance history stored locally on your device.

## Features

- **Precision Sprint Stopwatch (`100M`, `200M`, `400M`)**: Centisecond (`.CC`) chronograph with hardware `Volume Up` (start/pause/resume) and `Volume Down` (stop) controls, tactile haptics, and personal best tracking.
- **Target Run Mode**: Configure custom distance (metres) and target finish time with live target-pace evaluation, haptic pacing cues, and optional GPS or indoor chronograph tracking.
- **Outdoor GPS Long Run Tracker**: Foreground service (`RunTrackingService`) with filtered GPS distance, live/average pace, speed, cadence via step sensors, elevation gain, 500M/1KM splits, auto-pause/auto-resume, and an offline-capable terrain map view.
- **Guided 3D Warm-Up & 10-Min Cool-Down**: Interactive 360° animated 3D stretch guides (5 warm-up stretches, 7 cool-down stretches) with optional spoken voice coach cues (`TextToSpeech`).
- **Health Connect & Fitness Dashboard**: Reads/writes workouts, GPS routes, steps, distance, speed, calories, elevation, heart rate, resting heart rate, sleep, hydration, and weight alongside daily activity rings and trend charts.
- **Home Screen Widgets**: 16 Burgundy & Cream widgets including quick-start stopwatch, live run telemetry, trophy board, weekly goal, daily steps, hydration tracker, race predictor, and recovery vitals.
- **Pro Highlight Sharing & CSV Export**: Render shareable route posters, sprint cards, transparent Story stickers, and fitness stat highlights, or export training logs to CSV.
- **Local-First Storage**: Room database (`deltarun_database`) and Jetpack DataStore (`deltarun_preferences`) with interrupted-session recovery.

## Screenshots

> _Screenshots coming soon. Add app screenshots under `docs/screenshots/` and link them below._

| Home & Sprint Timer | GPS Long Run & Terrain Map | Fitness & Stats | History & Highlights |
| --- | --- | --- | --- |
| _Placeholder_ | _Placeholder_ | _Placeholder_ | _Placeholder_ |

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Architecture**: MVVM with `StateFlow`, Kotlin Coroutines, Navigation Compose
- **Local Persistence**: Room (with KSP), Jetpack DataStore Preferences
- **Location, Sensors & Health**: Google Play Services Location, Android Hardware Step Sensors, Android Health Connect (`androidx.health.connect`)
- **Monetization**: Google Mobile Ads SDK (AdMob)
- **Build & Tooling**: Gradle (Kotlin DSL) with Version Catalogs (`gradle/libs.versions.toml`), `minSdk 24`, `targetSdk 36`
- **Testing**: JUnit 4, Kotlin Coroutines Test, Robolectric

## Build Steps

1. **Prerequisites**:
   - Android Studio (or JDK 17/21 with Android SDK 36 installed).
   - Ensure `ANDROID_SDK_ROOT` / `ANDROID_HOME` is configured (or configure SDK path in Android Studio).
2. **Clone & Open**:
   ```bash
   git clone https://github.com/YOUR_GITHUB_USERNAME/YOUR_REPO_NAME.git
   cd YOUR_REPO_NAME
   ```
3. **Build Debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
4. **Build Release APK**:
   ```bash
   ./gradlew assembleRelease
   ```
   Release signing reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (defaulting to `${rootDir}/my-upload-key.jks` with alias `upload`). No `PRIVACY_POLICY_URL` or website URL is required; Privacy Policy, Terms of Use, Health & Safety Disclaimer, and Open-Source Licenses are built into the app for offline reading.

## Distribution channels

DeltaRun is built with a `-Pdistribution` Gradle property (`oppo`, `play`, or `github`), with **`oppo` as the default**. GitHub is used only to build artifacts—store distribution happens through the OPPO developer console and Google Play.

- **`oppo`** (default): Builds a release APK (`app-release-oppo.apk` in CI) for the OPPO developer console. GitHub update-checker UI, background checks, and `api.github.com` references are omitted.
  ```bash
  ./gradlew :app:assembleRelease -Pdistribution=oppo --no-daemon
  ```
- **`play`**: Builds an Android App Bundle (`app-release-play.aab` in CI) for Google Play. GitHub update-checker UI, background checks, and `api.github.com` references are omitted.
  ```bash
  ./gradlew :app:clean
  ./gradlew :app:bundleRelease -Pdistribution=play --no-daemon
  ```
- **`github`**: Builds the release APK (`app-release.apk`) and publishes it to GitHub Releases automatically on `push` to `main`/`v*` tags and by default on `workflow_dispatch` (unless `publish_github_release=false`), with in-app GitHub Releases update checking enabled.
  ```bash
  ./gradlew :app:clean
  ./gradlew :app:assembleRelease -Pdistribution=github --no-daemon
  ```

All distribution channels use the same release keystore/signing secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) and share a single monotonically increasing `versionCode` in `app/build.gradle.kts`.

## CI/CD Signing Secrets

No third-party API keys or `PRIVACY_POLICY_URL` are required to build debug or release APKs.

For persistent release signing in `.github/workflows/build-release-apk.yml`, you may optionally configure the following GitHub Actions repository secrets (otherwise the workflow uses an ephemeral runner keystore):

- `RELEASE_KEYSTORE_BASE64` — Base64-encoded `.jks` release keystore (if using persistent upload signing)
- `STORE_PASSWORD` — Keystore password
- `KEY_PASSWORD` — Upload key password (`upload` alias)

## Running Tests

Run all local JVM unit and Robolectric tests:

```bash
./gradlew testDebugUnitTest
```

## License

```text
Copyright (c) LuckyDev. All rights reserved.

License details to be added here (e.g., MIT, Apache-2.0, or Proprietary).
```
