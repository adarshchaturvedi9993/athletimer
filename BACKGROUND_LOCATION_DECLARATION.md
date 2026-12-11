# Google Play Console Background Location Declaration — Athletimer

Use this guide when filling out **App Content → Sensitive permissions and APIs → Location permissions** for **Athletimer** (`com.luckydev.stopwatch`).

---

## 1. Does your app meet the location permission policy?

- **Declared Permissions**: `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `FOREGROUND_SERVICE_LOCATION`
- **Answer**: **Yes** — Background location is required to deliver Athletimer's core outdoor GPS run tracking functionality when the runner turns off their screen, places the phone in a pocket/armband, or switches to another app (such as music or messages) during an active run.

---

## 2. Core Feature Description (Copy-Paste)

**How Athletimer uses location in the foreground and background:**
> Athletimer is a sprint stopwatch and outdoor GPS run tracker. Its core feature—**Long Run** and **GPS Target Run**—records the runner's outdoor GPS route, distance, live pace (min/km), 500m/1km splits, elevation gain, and pace alerts in real time. Once a user explicitly taps **START** on a GPS run, the `RunTrackingService` foreground service (`foregroundServiceType="location"`) begins tracking location updates and displays a persistent, ongoing notification stating *"Athletimer is tracking your run"* with live elapsed duration, distance, pace, and Pause/Stop controls.

---

## 3. Why Foreground-Only Location Is Insufficient (Copy-Paste)

> Runners almost always lock their phone screen, put their device into a pocket or running armband, or switch to a music or navigation app while running outdoors for 10 to 60+ minutes. Without `ACCESS_BACKGROUND_LOCATION`, Android throttles or pauses continuous GPS location updates when the activity moves out of the foreground, causing straight-line route gaps, inaccurate distance/pace calculations, missed 500m/1km splits, and broken haptic target-pace alerts. Background location is **only** active while an explicit user-started GPS run session is running or paused; as soon as the runner taps Stop/Finish or resets the run, the foreground service and all location listeners terminate immediately. No location tracking occurs in the background at idle, at app launch, or for ads/analytics.

---

## 4. Prominent Disclosure & Consent Flow

Before any Android system location prompt (`ACCESS_FINE_LOCATION` or `ACCESS_BACKGROUND_LOCATION`) is shown, Athletimer presents a dedicated in-app **Location Access Disclosure** dialog (`LocationPermissionDisclosureDialog`) detailing:
1. **During Runs (Precise GPS Location)** — why location is needed to record outdoor GPS route, distance, pace, splits, elevation climb, and terrain map centering.
2. **In the Background (Allow All The Time)** — why background location is needed so tracking continues seamlessly when the screen is off or when switching apps during an active run.
3. **Ongoing Notification & User Control** — confirming that tracking runs only during an active GPS run, always shows *"Athletimer is tracking your run"*, and keeps run data locally on the device (and optionally in Health Connect if enabled by the user).

Users can tap **Not Now** to decline without triggering any system dialog, or inspect/manage permissions anytime via **Settings → App Permissions**.

---

## 5. Step-by-Step Demo Video Script (For Play Console Review)

Google Play review requires a short, unedited screen recording (usually under 2 minutes, no audio required) showing the in-app prominent disclosure, permission grant flow, and actual background location tracking behavior on a real device or emulator with simulated movement.

### Pre-Recording Checklist
- Uninstall & reinstall Athletimer (or revoke Location & Notification permissions in Android Settings) so permissions start **Denied**.
- Ensure Notifications permission is allowed (or grant it when prompted) so the foreground notification is clearly visible.
- Set a GPX/GPS route replay on the device/emulator if testing indoors so location coordinates move continuously.

### Shot-by-Shot Script (~60–90 Seconds)

1. **[0:00–0:10] Cold Launch & Select GPS Run Mode**
   - Open **Athletimer**.
   - On the Home screen, tap **LONG RUN** (or navigate to **Settings → App Permissions** to show initial `DENIED` status, then return Home).
   - If the Warm-Up screen opens, tap **Skip Warm-Up** to reach the Long Run GPS workspace.

2. **[0:10–0:25] Prominent In-App Location Disclosure (Foreground)**
   - Tap **Enable GPS** (top GPS status pill) or **START**.
   - Pause briefly (3–4 seconds) on the **LOCATION ACCESS DISCLOSURE** dialog so the reviewer can clearly read both the *During Runs* and *In the Background* explanations and the notification statement.
   - Tap **Continue**.
   - In the Android system location prompt, choose **Precise** and tap **While using the app**.

3. **[0:25–0:45] Prominent Disclosure & Background Location Grant ("Allow all the time")**
   - Open **Settings** (bottom navigation bar) → tap **Allow** on **Location Access All The Time** (or open the **Required Permissions** dialog → **Location Always**).
   - Pause briefly (2–3 seconds) on the **LOCATION ACCESS DISCLOSURE** dialog highlighting *In the Background (Allow All The Time)*.
   - Tap **Continue** → Android opens the App Location Permission screen (or system prompt) → select **Allow all the time**.
   - Return to Athletimer Settings and optionally tap **App Permissions** to show `Location` and `Background Location` both marked **GRANTED**.

4. **[0:45–1:05] Start Run & Show Background Tracking Notification**
   - Navigate back to **Home** (**LONG RUN**).
   - Tap **START** to begin tracking an outdoor run.
   - Pull down the Android notification shade to clearly show the persistent foreground service notification titled **"Athletimer is tracking your run"** updating with live duration, distance, and pace.

5. **[1:05–1:25] Switch Apps / Lock Screen & Verify Continuous Route Tracking**
   - Press the Android Home button (or open another app like Calculator/Settings, and optionally turn the screen off for 5–10 seconds while moving/replaying GPS).
   - Wait 8–12 seconds while Athletimer remains in the background, then pull down the notification shade again to show elapsed time and distance continuing to increment in *"Athletimer is tracking your run"*.
   - Tap the notification (or reopen Athletimer) to return to Long Run and show the updated GPS distance, pace, and continuous terrain route line.
   - Tap **STOP** → **Save Record** to show tracking stops cleanly and the ongoing notification disappears.
