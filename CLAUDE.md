# Scalebration

Native Android app for espresso brewing: a timer that starts and stops by itself from pump vibration, plus a Bluetooth scale. Full scope: `requirements/requirements.md`. The current code is a **prototype**, so keep it simple and don't build ahead of what is asked.

Code, comments and commits are in English; the UI (`res/values/strings.xml`) is in German.

## Build and test

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
~/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

New machine: JDK 21, Android SDK with `platforms;android-37.0` and `build-tools;37.0.0`, and a `local.properties` containing `sdk.dir=/path/to/Android/Sdk` (not in git). Compose BOM releases after 2026.09.00 need platform 37.1 or later.

## Where the prototype differs from the requirements

These were decided by the user or follow from measurements; `requirements.md` is not updated yet.

- No "Ready" button: the app listens for the pump as soon as it is open. After a shot it waits for "Neue Brühung", so that rinsing doesn't overwrite the result.
- The accelerometer runs at its maximum rate (about 400 Hz on the test phone), not 200 Hz. At 200 Hz a 150 Hz grinder looks exactly like the 50 Hz pump.
- No microphone. It was tried and removed: vibration alone is clear enough, and the grinder is louder than the pump.
- The scale connects to the first device named `BOOKOO…`. The final app gets a device picker, so don't refine this.
- Two sounds per shot: when the weight (g) overtakes the time (s), and at 34 g (fixed for now).

Not built yet: master data, history, Room, Hilt, weight curve, per-machine calibration, pour over, backup.

## Pump detection

- The user's machine has a vibration pump at 50 Hz (mains), about 1,200–1,800 mm/s² RMS. Everything else recorded stays below 400, mostly below 30. The threshold is 600.
- The user's grinder is a separate device at about 140–156 Hz. The machine is a single boiler, so brewing and steaming never overlap.
- `recordings/` holds real recordings from a Pixel 10 Pro. `RecordingsTest` replays all of them: a `*_brewing.csv` must contain exactly one brew, every other file none. `*_audio.csv` files are leftovers of the microphone trial and are ignored.
- `2026-12-29_07-36-01_idle.csv` was recorded with a kettle running.
- Analyse recordings with a script; never read the raw CSV into the context.

## Bookoo Themis Mini

Protocol: <https://github.com/BooKooCode/OpenSource/blob/main/bookoo_mini_scale/protocols.md>. Two details are missing there and come from the open-source project aiobookoo: the Bluetooth name prefix `BOOKOO`, and the sign bytes being ASCII `+`/`-`. Connection, weight and manual tare were confirmed on the real scale.

## Testing in the emulator

The emulator's accelerometer is limited to 100 Hz and there is no scale, so a shot cannot be simulated with the real build. For a UI check, make a temporary build with `PumpDetector.Config.frequencyHz = 5.0` and a fake `Scale`, then toggle `sensor set acceleration` on the emulator console every 100 ms. Revert both afterwards and rebuild.
