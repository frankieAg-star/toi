# Toi

A lean-angle meter for a phone mounted on a motorbike.

`Toi` shows the current lean in real time, records each ride, and keeps the
maximum lean to the left and right, so you can look back at how far the bike
actually went over.

- **Live gauge** — 240° arc, colour banded (calm / near the limit / too far).
- **Ride recording** — duration, max lean left, max lean right, average lean.
- **History** — every saved ride with a lean trace sparkline, delete one or all.
- **CSV export** — send the ride table anywhere (mail, Drive, chat).
- **No permissions, no network** — everything stays on the phone.

## Sensor: why gyroscope + accelerometer

A raw gyroscope measures *rotation speed*, not angle. Integrating it to get an
angle drifts by degrees per minute, so a gyro-only lean meter is wrong within
about a minute of riding.

Toi uses `TYPE_ROTATION_VECTOR`, the fused sensor that combines the gyroscope
(fast, smooth, vibration-resistant) with the accelerometer (absolute gravity
reference, no drift). The result is the "world up" vector in device
coordinates, and the lean angle is that vector projected onto the correct plane.
On devices without the fused sensor it falls back to a filtered accelerometer,
which is still absolute, just slower.

## Build the APK in the cloud (no Android SDK needed)

1. Create a GitHub repository and push this folder:
   ```bash
   cd toi
   git init
   git add .
   git commit -m "Toi: lean angle meter"
   git branch -M main
   git remote add origin https://github.com/<your-user>/toi.git
   git push -u origin main
   ```
2. GitHub runs `.github/workflows/build.yml` automatically (Actions tab).
3. After ~4 min, open the finished run and download the **toi-debug-apk**
   artifact. Unzip it — inside is `app-debug.apk`.
4. Copy the APK to the phone, tap it, allow "install unknown apps" when asked.

Alternative one-liner to get the APK on the phone: open the run page on the
phone's browser, download the artifact zip, extract with the Files app, install.

Builds are free: public repositories have unlimited Actions minutes, private
repositories get 2,000 minutes/month on the free plan (a build uses 3–6).

## Build locally (optional)

With Android Studio (Ladybug or newer) or a JDK 17 + Android SDK:

```bash
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest    # angle maths unit tests
```

## Mounting and calibration

1. Mount the phone, start the bike, hold it **upright** (both wheels down).
2. Open Toi. With *Auto zero on start* enabled it zeroes itself; otherwise tap
   **Set zero**.
3. Tap **Start recording** and ride.
4. Choose the mount type in Settings:
   - **Upright (screen to you)** — handlebar / windshield mount, screen facing
     the rider. Most common.
   - **Flat (screen up)** — tank bag or flat dash mount.
5. If left and right read swapped (for example the phone is mounted screen-out),
   turn on **Invert direction**.

Tuning tips:

- Engine vibration showing on the gauge: raise **Smoothing** to 80–85%.
- Angle lagging behind the bike: lower smoothing to 55–65%.
- Keep the phone rigid. A loose mount adds its own wobble to the numbers.

## What is measured

`0°` is whatever the bike was doing when you zeroed it. Positive values are a
right-hand lean, negative values a left-hand lean. The arc is scaled to ±60°;
beyond that the needle pins but the recorded number keeps growing.

For reference, a road bike at normal pace uses 15–30°, a spirited ride 35–45°,
and past 50° you are usually on a track or picking the bike up.

## Layout

```
app/src/main/java/app/toi/
├── MainActivity.kt          entry point
├── ToiApp.kt                scaffold, tabs, sensor lifecycle, CSV share
├── LeanViewModel.kt         sensor pipeline, recording, persistence, state
├── model/                   AppSettings, Session
├── sensor/LeanMath.kt       pure angle maths (unit tested)
├── sensor/LeanSensor.kt     rotation-vector / accelerometer source
├── data/                    SharedPreferences + JSON ride storage
└── ui/                      gauge, ride screen, history, settings sheet
app/src/test/java/app/toi/LeanMathTest.kt
.github/workflows/build.yml  cloud build -> APK artifact
```

## Notes

- The APK from CI is debug-signed. Fine for personal use; publishing to Play
  needs a release keystore.
- Recording stops collecting while the app is in the background (Android stops
  sensor delivery), and the elapsed time pauses with it. Keep Toi in front
  (`Keep screen on` is on by default).
- Rides autosave every 5 seconds, so a crash or a dead battery keeps everything
  up to the last few seconds.
