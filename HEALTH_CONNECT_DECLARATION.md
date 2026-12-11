# Google Play Console Health Connect Declaration Guide — Athletimer

Use the justifications below when completing **App Content → Health apps / Health Connect** in Google Play Console for **Athletimer** (`com.luckydev.stopwatch`).

All Health Connect records remain on-device within Android Health Connect and Athletimer's private local Room database. Athletimer does not upload health or workout data to external developer servers.

---

## Summary Table (All 22 Declared Permissions)

| Category | Permission | Access | Primary Feature / Screen |
| :--- | :--- | :--- | :--- |
| Workouts & Routes | `android.permission.health.READ_EXERCISE` | Read | Stats screen & Home widgets (30-day workouts) |
| Workouts & Routes | `android.permission.health.WRITE_EXERCISE` | Write | Timing completion & Settings "Sync Past Runs" |
| Workouts & Routes | `android.permission.health.WRITE_EXERCISE_ROUTE` | Write | Outdoor Long Run & GPS Target Run route saving |
| Steps, Distance, Speed & Elevation | `android.permission.health.READ_STEPS` | Read | Stats screen & Daily Steps Tracker widget |
| Steps, Distance, Speed & Elevation | `android.permission.health.WRITE_STEPS` | Write | Saving run step counts on workout completion |
| Steps, Distance, Speed & Elevation | `android.permission.health.READ_DISTANCE` | Read | Stats screen & Weekly Run Goal widget |
| Steps, Distance, Speed & Elevation | `android.permission.health.WRITE_DISTANCE` | Write | Saving exact run distance on workout completion |
| Steps, Distance, Speed & Elevation | `android.permission.health.READ_SPEED` | Read | Stats & Health Connect performance sync |
| Steps, Distance, Speed & Elevation | `android.permission.health.WRITE_SPEED` | Write | Long Run & Target Run speed telemetry export |
| Steps, Distance, Speed & Elevation | `android.permission.health.READ_ELEVATION_GAINED` | Read | Stats & Elevation Climb widget daily totals |
| Steps, Distance, Speed & Elevation | `android.permission.health.WRITE_ELEVATION_GAINED` | Write | Saving GPS elevation climb on outdoor runs |
| Calories | `android.permission.health.READ_TOTAL_CALORIES_BURNED` | Read | Stats daily rings & Calories & Burn widget |
| Calories | `android.permission.health.WRITE_TOTAL_CALORIES_BURNED` | Write | Saving total calories burned per run |
| Calories | `android.permission.health.READ_ACTIVE_CALORIES_BURNED` | Read | Stats active energy summary & Calories widget |
| Calories | `android.permission.health.WRITE_ACTIVE_CALORIES_BURNED` | Write | Saving active workout calories per run |
| Heart & Vitals | `android.permission.health.READ_HEART_RATE` | Read | Stats vitals card & Recovery & Vitals widget |
| Heart & Vitals | `android.permission.health.READ_RESTING_HEART_RATE` | Read | Stats resting baseline & Recovery & Vitals widget |
| Sleep | `android.permission.health.READ_SLEEP` | Read | Stats sleep card & Recovery & Vitals widget |
| Body & Hydration | `android.permission.health.READ_HYDRATION` | Read | Stats hydration tracker & Hydration widget |
| Body & Hydration | `android.permission.health.WRITE_HYDRATION` | Write | Quick-log +250ml/+500ml water in Stats & Widget |
| Body & Hydration | `android.permission.health.READ_WEIGHT` | Read | Stats body weight display & Recovery & Vitals widget |
| Body & Hydration | `android.permission.health.WRITE_WEIGHT` | Write | Stats "Log Body Weight" dialog |

---

## Copy-Paste Justifications for Play Console

### 1. Workouts & Routes

**`android.permission.health.READ_EXERCISE`**
- **Feature:** Stats dashboard ("Synced Workouts" and 30-day active minutes rings) and Home screen summary widgets.
- **Justification (paste):** Athletimer reads `ExerciseSessionRecord` entries from Health Connect over the past 30 days so runners can see all their Athletimer workouts and sessions recorded by compatible wearables or other fitness apps side-by-side in the Stats screen, along with accurate daily and weekly active minutes and workout streaks.

**`android.permission.health.WRITE_EXERCISE`**
- **Feature:** Automatic post-run sync across 100M/200M/400M Sprints, Target Runs, and Long Runs, plus manual "Sync Past Runs" in Settings and Stats.
- **Justification (paste):** When a user saves a completed sprint or distance run, Athletimer writes an `ExerciseSessionRecord` (`EXERCISE_TYPE_RUNNING`) containing the exact start/end timestamps, distance title, and session notes so the workout is available across the user's Android Health Connect ecosystem without manual re-entry.

**`android.permission.health.WRITE_EXERCISE_ROUTE`**
- **Feature:** Outdoor GPS Long Run and GPS-enabled Target Run tracking.
- **Justification (paste):** When GPS route tracking is active during an outdoor Long Run or Target Run, Athletimer attaches filtered GPS latitude/longitude/altitude waypoints as an `ExerciseRoute` inside the written `ExerciseSessionRecord` so users can review their outdoor running path inside Health Connect and connected health apps.

---

### 2. Steps, Distance, Speed & Elevation

**`android.permission.health.READ_STEPS`**
- **Feature:** Stats "Today's Activity Rings", 7/30-day Activity Trends, and the **Daily Steps Tracker** home screen widget.
- **Justification (paste):** Athletimer reads daily and aggregated `StepsRecord` counts from Health Connect to display the user's total daily steps alongside their running training volume and configurable daily step goal on the Stats dashboard and Daily Steps widget.

**`android.permission.health.WRITE_STEPS`**
- **Feature:** Step counting during timed runs using Android hardware step/motion sensors.
- **Justification (paste):** During active runs, Athletimer counts running steps via device hardware sensors and writes a deduplicated `StepsRecord` when the workout is saved so the run's steps accurately contribute to the user's daily step count in Health Connect.

**`android.permission.health.READ_DISTANCE`**
- **Feature:** Stats "Today's Activity Rings", Activity Trends, and the **Weekly Run Goal** home screen widget.
- **Justification (paste):** Athletimer reads daily aggregated `DistanceRecord` values from Health Connect so athletes see combined daily and weekly distance totals from Athletimer runs and any connected watches or trackers against their fitness goals.

**`android.permission.health.WRITE_DISTANCE`**
- **Feature:** Sprint (100M/200M/400M), Target Run, and outdoor GPS Long Run completion.
- **Justification (paste):** After finishing a sprint or GPS run, Athletimer writes the exact run distance (`DistanceRecord`) measured via stopwatch preset or GPS+IMU fusion to Health Connect so total distance logs remain complete and accurate.

**`android.permission.health.READ_SPEED`**
- **Feature:** Stats performance analytics and Health Connect telemetry reconciliation.
- **Justification (paste):** Athletimer requests read access for `SpeedRecord` alongside write access to keep pace and running velocity metrics consistent when reviewing and reconciling Health Connect exercise telemetry in performance summaries.

**`android.permission.health.WRITE_SPEED`**
- **Feature:** Outdoor Long Run and Target Run telemetry recording.
- **Justification (paste):** When saving runs with valid distance and duration, Athletimer writes `SpeedRecord` samples (average and peak speed in m/s) linked to the run window so users can view speed metrics alongside their workout inside Health Connect.

**`android.permission.health.READ_ELEVATION_GAINED`**
- **Feature:** Stats daily metric aggregation and **Elevation Climb** analytics.
- **Justification (paste):** Athletimer reads aggregated `ElevationGainedRecord` totals from Health Connect to surface daily vertical climb gained from outdoor workouts in the Stats summary and elevation tracking cards.

**`android.permission.health.WRITE_ELEVATION_GAINED`**
- **Feature:** Outdoor GPS Long Run and GPS Target Run completion.
- **Justification (paste):** When an outdoor GPS run records positive altitude gain, Athletimer writes an `ElevationGainedRecord` in metres so hill climb telemetry is preserved in Health Connect with the session.

---

### 3. Calories

**`android.permission.health.READ_TOTAL_CALORIES_BURNED`**
- **Feature:** Stats daily activity rings, Settings today summary pills, and **Calories & Burn** widget.
- **Justification (paste):** Athletimer reads `TotalCaloriesBurnedRecord` totals from Health Connect to display the user's daily combined energy expenditure against their customizable daily calorie target.

**`android.permission.health.WRITE_TOTAL_CALORIES_BURNED`**
- **Feature:** Sprint and Long Run workout completion.
- **Justification (paste):** After each finished run with estimated calorie expenditure, Athletimer writes a `TotalCaloriesBurnedRecord` for the workout time range so the user's daily energy summary in Health Connect reflects their session.

**`android.permission.health.READ_ACTIVE_CALORIES_BURNED`**
- **Feature:** Stats energy breakdown and Health Connect summary metrics.
- **Justification (paste):** Athletimer reads `ActiveCaloriesBurnedRecord` aggregations from Health Connect so runners can separate active workout calorie burn from baseline daily expenditure in the Stats dashboard.

**`android.permission.health.WRITE_ACTIVE_CALORIES_BURNED`**
- **Feature:** Sprint and Long Run workout completion.
- **Justification (paste):** Whenever Athletimer saves a completed run with workout calories, it writes an `ActiveCaloriesBurnedRecord` for the active run interval so other connected health apps accurately account for exercise burn.

---

### 4. Heart & Vitals

**`android.permission.health.READ_HEART_RATE`**
- **Feature:** Stats "Body, Heart & Recovery" card and **Recovery & Vitals** widget.
- **Justification (paste):** Athletimer reads `HeartRateRecord` samples from today (typically recorded by a user's smartwatch or chest strap) to display average, minimum, and peak heart rate BPM in the Stats recovery panel and Recovery & Vitals widget. Athletimer never modifies or writes heart rate data.

**`android.permission.health.READ_RESTING_HEART_RATE`**
- **Feature:** Stats "Body, Heart & Recovery" card and **Recovery & Vitals** widget.
- **Justification (paste):** Athletimer reads the user's latest `RestingHeartRateRecord` from the last 7 days to show their resting heart rate baseline alongside recent training load for overtraining awareness and recovery monitoring.

---

### 5. Sleep

**`android.permission.health.READ_SLEEP`**
- **Feature:** Stats "Body, Heart & Recovery" sleep readout and **Recovery & Vitals** widget.
- **Justification (paste):** Athletimer reads `SleepSessionRecord` durations over the past 30 hours to display last night's sleep duration next to running workload and heart vitals so athletes can gauge recovery before intense sprint or long-run sessions.

---

### 6. Body & Hydration

**`android.permission.health.READ_HYDRATION`**
- **Feature:** Stats "Daily Hydration" card, Settings today pills, and **Hydration Tracker** widget.
- **Justification (paste):** Athletimer reads daily `HydrationRecord` intake totals from Health Connect to show millilitres consumed today against the runner's customizable daily hydration goal.

**`android.permission.health.WRITE_HYDRATION`**
- **Feature:** Stats quick-log water buttons (`+250 ml` / `+500 ml`) and interactive **Hydration Tracker** home screen widget buttons.
- **Justification (paste):** When the user taps `+250 ml` or `+500 ml` in the Stats dashboard or directly on the Hydration home screen widget to log post-run hydration, Athletimer writes a `HydrationRecord` entry for that timestamp to Health Connect.

**`android.permission.health.READ_WEIGHT`**
- **Feature:** Stats "Body Weight" card and **Recovery & Vitals** widget.
- **Justification (paste):** Athletimer reads the latest `WeightRecord` from the past 30 days to display the user's current body weight in kg inside the Stats body metrics panel and Recovery & Vitals widget (and uses accurate user weight when computing run calorie estimates).

**`android.permission.health.WRITE_WEIGHT`**
- **Feature:** Stats "Log Body Weight" dialog (`Log Weight` button).
- **Justification (paste):** When a user explicitly enters and confirms their body weight in kg in the Stats Log Weight dialog, Athletimer writes a `WeightRecord` directly to Health Connect so their weight history stays up to date across connected health apps.
