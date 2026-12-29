# Scalebration

Native Android app for espresso brewing: a timer that starts and stops by itself from pump vibration, plus a Bluetooth scale. Full scope: `requirements/requirements.md`. The app is being built step by step from a prototype, in the order of section 10 there. Keep it simple and build only the step that is asked for.

Code, comments and commits are in English; the UI (`res/values/strings.xml`) is in German.

## Build and test

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
~/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

New machine: JDK 21, Android SDK with `platforms;android-37.0` and `build-tools;37.0.0`, and a `local.properties` containing `sdk.dir=/path/to/Android/Sdk` (not in git). Compose BOM releases after 2026.09.00 need platform 37.1 or later.

## Current state

`requirements.md` is up to date with all decisions, and its design link shows the screens. Steps 2 to 4 of section 10 are done. The code still differs from the requirements:

- Brews are stored, but the list of brews is empty, and there is no rating, diagram, "Wiederholen" or statistics.
- The offset of the target alert is fixed (`BrewViewModel.TARGET_OFFSET_GRAMS`), and the sounds can't be switched off.
- The scale connects to the first device named `BOOKOO…`, without a way to disconnect.
- Every shot is saved as a vibration CSV, without a switch.
- Entries have a symbol, but no image yet. There is no backup.

Update this section after each step.

## Database

Room, `data/AppDatabase.kt`. The user has real data on the phone, so every change of the tables needs a new version and a migration; never use a destructive fallback. `app/schemas` holds one file per version and belongs in git.

## Icons

The icons in `res/drawable` come from Nodo Icons (cup, bean, hand grinder, moka pot, French press, kettle) and UIX Icons (espresso machine, coffee maker); all others are our own. Both sets are MIT-licensed, so their licence texts in `assets/licenses` must stay in the app.

## Decided by measurement

Don't undo these:

- The accelerometer runs at its maximum rate, not at 200 Hz.
- No microphone. It was tried and removed.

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
