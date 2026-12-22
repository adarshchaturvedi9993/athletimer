# DeltaRun Privacy Policy (Reference Copy)

> **Note:** The authoritative Privacy Policy is built directly into the DeltaRun app under **Settings → Legal → Privacy Policy** and **Settings → About DeltaRun → Privacy Policy**, and is readable offline without requiring a website. This file is kept only as a reference copy matching the in-app text.

**Last updated:** December 11, 2026  
**App Name:** DeltaRun (`com.virgees.deltarun`)

---

## 1. Data DeltaRun Handles

DeltaRun handles your workout and run history (durations, sprint distances, timestamps, splits, pace, speed, elevation gain, estimated calories, cadence, steps, and notes), outdoor GPS routes, optional Android Health Connect records (workouts, routes, steps, distance, speed, elevation, calories, heart rate, resting heart rate, sleep, hydration, and body weight), and your app preferences, daily/weekly goals, and unlocked widget states.

---

## 2. Stored Only on Your Device

DeltaRun does not run a developer server or user account system. All run history, GPS route traces, settings, goals, optional offline map regions, and the local crash file (`last_crash.txt`) stay strictly on your device. Generated share images and temporary share CSVs are written to app cache only when you choose to share them. Exported GPX routes, CSV spreadsheets, and full backup files are written directly to the location you pick and go only where you save them; they are not sent anywhere by the app.

---

## 3. Permissions & Why They Are Used

- **Location (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`):** Measures real-time outdoor GPS distance, pace, speed, elevation, and route traces during Long Runs and GPS Target Runs, and centers optional offline map downloads.
- **Background Location (`ACCESS_BACKGROUND_LOCATION`):** Continues GPS route and split tracking while your screen is off or you switch apps during an active run.
- **Foreground Service & Notifications (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `POST_NOTIFICATIONS`):** Keeps the active run tracker running reliably with a visible ongoing notification.
- **Wake Lock & Battery Exemption (`WAKE_LOCK`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`):** Prevents Android power management from interrupting active GPS run timing.
- **Activity Recognition (`ACTIVITY_RECOGNITION`):** Reads hardware step sensors for cadence, step counts, and auto-pause/auto-resume.
- **Vibrate (`VIBRATE`):** Provides tactile stopwatch and target-pace haptics.
- **Network (`INTERNET`, `ACCESS_NETWORK_STATE`):** Checks connectivity, loads OpenFreeMap map tiles when online, fetches Google UMP consent forms, and loads Google AdMob ads.
- **Health Connect (`android.permission.health.*`):** Optionally reads and writes workouts, GPS routes, steps, distance, speed, elevation, calories, heart rate, resting heart rate, sleep, hydration, and weight locally with Android Health Connect.

---

## 4. Google AdMob & Privacy Options

DeltaRun uses Google AdMob to display ads and Google User Messaging Platform (UMP) to request consent before initializing ads where required. Google AdMob may collect device identifiers (such as the Android Advertising ID), IP address, app interaction events, and diagnostic data to serve, limit, and measure ads. Where consent applies, you can review or change your ad consent choices anytime in **Settings → About DeltaRun → Privacy Options**.

---

## 5. OpenFreeMap Map Tiles

When you open the live terrain map or download an optional offline map area, map styles and vector tiles are fetched directly from OpenFreeMap (using OpenStreetMap data). As part of standard internet requests, the map tile provider can see your IP address and the geographic map area being requested.

---

## 6. Local Crash Reports

If the app crashes, technical details are written only to the local `last_crash.txt` file on your device; the crash file stays on your device and is shared only if you choose to send it when sending feedback or sharing a report.

---

## 7. How to Delete All Your Data

You can permanently erase all locally stored runs, preferences, unlocked widgets, offline map caches, the local crash file (`last_crash.txt`), and cached share exports anytime using the **Settings → Data → Delete All My Data** button. Health Connect records can be managed or deleted in Android Health Connect settings, and uninstalling DeltaRun removes all internal app files. Any GPX, CSV, or backup files you previously saved to external storage remain where you saved them until you delete them.

---

## 8. Children's Privacy

DeltaRun is not directed at children under the age of 13 (or the minimum age required in your region) and does not knowingly collect personal information from children.

---

## 9. Contact

If you have any questions about this Privacy Policy or your data, contact:

- **Email:** `info@deltarunapp.com`
- **Website:** `https://deltarunapp.com`
- **Instagram:** `@deltarunapp`
- **X:** `@deltarunapp`
