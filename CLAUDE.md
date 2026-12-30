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

All steps of section 10 in `requirements.md` are done; its last paragraph lists what comes later. The design link there shows the screens. Known gap: the scale connects to the first device named `BOOKOO…`.

Packages: `brew` (steps of a brew, history, statistics), `entries` (coffees, methods, grinders), `data` (database), `backup`, `settings`, `scale`, `timer`, `detection` and `recording`. The rules worth testing are in plain Kotlin classes without Android: `PumpDetector`, `EspressoTimer`, `ShotAlerts`, `ShotWeight`, `Prefill`, `Usage`, `BackupFormat`.

## Look

Material 3 Expressive, in light and dark. Colours and text styles are in `Theme.kt`; use its roles instead of fixed colours. `MainButton` is for the one main action of a screen, `Group` and `groupRow` for rows that belong together, `ShotPanel` for the states of a shot. Everything else stays calm. Animations use `MaterialTheme.motionScheme`.

## Database

Room, `data/AppDatabase.kt`. The user has real data on the phone, so every change of the tables needs a new version and a migration; never use a destructive fallback. `app/schemas` holds one file per version and belongs in git.

The entities are also the backup format (`backup/BackupFormat.kt`): new fields need a default value, and field names and enum names must not change.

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

The emulator's accelerometer is limited to 100 Hz and there is no scale, so a shot cannot be simulated with the real build. Never put fake parts into this project: copy it to a temporary folder, set `PumpDetector.Config.frequencyHz = 5.0` there, let `ScaleModule` provide a fake `Scale`, and build the copy. Then toggle `adb emu sensor set acceleration` every 100 ms.

`uiautomator dump` reports `[0,0][0,0]` for everything in the lowest strip of the screen, such as the floating menu. Tap those by position.
