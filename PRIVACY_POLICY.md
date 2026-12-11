# Athletimer Privacy Policy

**Effective Date:** TODO: Insert effective date  
**App Name:** Athletimer (`com.luckydev.stopwatch`)

Athletimer is a sprint stopwatch, GPS run tracker, and workout metrics application for Android. This Privacy Policy explains what data Athletimer accesses, how it is stored, what third-party services are used, and how you can delete your data.

---

## 1. Local Storage & No Developer Backend

Athletimer does **not** operate a developer-owned cloud account system or remote analytics server. Your workout records and preferences are stored locally on your device:

- **Workout History (Room Database):** Run durations, sprint distances, timestamps, notes, distance in metres/centimetres, pace, speed, elevation gain, estimated calories, cadence, step counts, and GPS route coordinates are stored in a local SQLite/Room database (`athletimer_database`) on your device.
- **App Settings & Goals (Jetpack DataStore):** Theme, audio/haptic toggles, custom target settings, daily/weekly fitness goals, hydration logs, active run recovery checkpoints, and unlocked home-screen widget states are stored locally in Jetpack DataStore (`athletimer_preferences`).
- **Offline Satellite Map Tiles:** If you view the satellite map or download the optional 10 km offline map pack, tile images and metadata (`offline_map_meta`) are stored locally in app internal storage (`filesDir/offline_satellite_tiles`). Map tile downloads request geographic tile imagery (zoom/X/Y coordinates) from Esri World Imagery servers without sending any account or personal profile data.
- **Share Cards & CSV Exports:** Generated highlight images and CSV workout exports are temporarily written to app cache (`cacheDir/shared_highlights` and `cacheDir/shared_exports`). Images are only saved to your device gallery (`Pictures/Athletimer`) or shared to other apps when you explicitly choose **Save** or **Share**.
- **Android Auto Backup:** Standard Android backup/restore backs up your Room database and DataStore preferences while excluding offline satellite map tile caches and temporary share/cache folders.

---

## 2. Permissions Used and Why

Athletimer declares the following permissions in `AndroidManifest.xml`, each used only for the described purpose:

### Location & Background Run Tracking
- `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`: Measure real-time outdoor GPS distance, pace, speed, elevation, and route trace during GPS-tracked runs (Long Run and outdoor Target Run), and center the optional offline satellite map download.
- `ACCESS_BACKGROUND_LOCATION`: Continue recording accurate GPS route points and splits when your screen is off or you switch apps during an active run.
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_LOCATION`: Keep the live run tracking service active with a persistent notification while a GPS workout is in progress.
- `POST_NOTIFICATIONS`: Display the live run notification on Android 13+.
- `WAKE_LOCK` & `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: Prevent the operating system from interrupting active GPS run timing when requested by the user.

### Motion, Sensors & Feedback
- `ACTIVITY_RECOGNITION`: Read step counter / step detector hardware sensors on Android 10+ for cadence, step counts, and auto-pause/auto-resume motion detection.
- `VIBRATE`: Provide haptic feedback for stopwatch controls, interval countdowns, and target-pace alerts.

### Network & Advertising
- `INTERNET` & `ACCESS_NETWORK_STATE`: Check connectivity, fetch satellite map tiles when online, request Google UMP privacy consent information, and load Google AdMob ads.

---

## 3. Health Connect Data

Athletimer integrates optionally with Android **Health Connect** (`androidx.health.connect.client`). You control whether any Health Connect permission is granted, and you can grant or revoke permissions at any time in Android Health Connect settings.

All 22 declared Health Connect permissions (`android.permission.health.*`):
- **Workouts & Routes:** `READ_EXERCISE`, `WRITE_EXERCISE`, `WRITE_EXERCISE_ROUTE` — Read recent workouts and write completed Athletimer runs and GPS routes to Health Connect.
- **Steps, Distance, Speed & Elevation:** `READ_STEPS`, `WRITE_STEPS`, `READ_DISTANCE`, `WRITE_DISTANCE`, `READ_SPEED`, `WRITE_SPEED`, `READ_ELEVATION_GAINED`, `WRITE_ELEVATION_GAINED` — Read daily activity totals for the Stats dashboard/widgets and save run telemetry.
- **Calories:** `READ_TOTAL_CALORIES_BURNED`, `WRITE_TOTAL_CALORIES_BURNED`, `READ_ACTIVE_CALORIES_BURNED`, `WRITE_ACTIVE_CALORIES_BURNED` — Display daily energy burn and record workout calories.
- **Vitals, Sleep, Hydration & Body Weight:** `READ_HEART_RATE`, `READ_RESTING_HEART_RATE`, `READ_SLEEP`, `READ_HYDRATION`, `WRITE_HYDRATION`, `READ_WEIGHT`, `WRITE_WEIGHT` — Display readiness/recovery metrics on Stats/widgets and let you log hydration or body weight into Health Connect.

Health Connect data stays strictly on your device between Athletimer and Android's Health Connect service. It is never uploaded to Athletimer servers or shared with advertisers.

---

## 4. Google AdMob & User Consent (UMP)

Athletimer displays banner, native, app-open, interstitial, rewarded, and rewarded-interstitial ads served by **Google AdMob** (Google Mobile Ads SDK).

- **Consent Before Ad Initialization:** At app startup, Athletimer uses the **Google User Messaging Platform (UMP) SDK** to check regional consent requirements and display a consent form where required **before** initializing the Google Mobile Ads SDK or loading any ad.
- **Data Google AdMob May Collect:** Depending on your consent choices and device settings, Google AdMob may collect device identifiers (such as the Android Advertising ID), IP address, app interaction events, and diagnostic information to serve, personalize (if consented), limit frequency, and measure ads. See [Google's Privacy Policy](https://policies.google.com/privacy).
- **Managing Privacy Choices:** Where consent regulations apply (such as the EEA, UK, or US states), you can reopen the consent dialog anytime from **Settings -> About Athletimer -> Privacy Options**.

---

## 5. Data Retention

- **On-Device App Data:** Your workout history, settings, offline satellite map tiles, and temporary share exports remain on your device until you delete them or uninstall Athletimer.
- **Health Connect Data:** Records written to Health Connect remain managed by Android Health Connect under your system retention settings.
- **AdMob Data:** Any advertising/diagnostic data processed by Google AdMob is retained according to Google's policies.

---

## 6. How to Delete Your Data

You can delete all app-stored data directly inside Athletimer or via Android system controls:

1. **Delete All My Data (In-App):** Open **Settings -> Data Management -> Delete All My Data** and confirm. This permanently deletes your Room workout history, resets all DataStore preferences and widget unlocks, clears the offline satellite map tile cache, removes cached share images/CSVs (and app-created gallery highlights in `Pictures/Athletimer` where permitted), and returns Athletimer to its first-launch state.
2. **Delete Health Connect Records:** Open Android **Health Connect settings** to revoke permissions or delete synced exercise/hydration/weight records.
3. **Uninstall the App:** Uninstalling Athletimer removes its internal database, preferences, map tiles, and cache files from your device.

---

## 7. Contact

If you have questions about this Privacy Policy or your data, contact:

- **Email:** `TODO: privacy@yourdomain.example`
