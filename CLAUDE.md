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

`requirements.md` is up to date with all decisions, and its design link shows the screens. Steps 2 and 3 of section 10 (navigation; coffees, methods and grinders) are done. The code still differs from the requirements:

- Brews are not stored, so their list is always empty, and coffees, methods and grinders show no statistics, stock or latest brews.
- Coffees, methods and grinders can always be deleted. As soon as brews are stored, only unused ones may be.
- `Coffee.previousBagId` is saved but not used yet. It is meant for carrying values over to a new bag.
- Entries have a symbol, but no image yet.
- "+ Brühung" opens the prototype's timer directly, without preparation or rating. After a shot it waits for "Neue Brühung" or for closing the screen.
- The settings contain only the vibration recording.
- After the stop, the weight just keeps updating; the settled weight is not detected.
- The target alert comes at a fixed 34 g (`ShotAlerts.TARGET_GRAMS`), without target weight or offset.
- The scale connects to the first device named `BOOKOO…`, without a way to disconnect.
- Every shot is saved as a vibration CSV, without a switch.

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
