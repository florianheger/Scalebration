# Coffee Brewing App – Requirements

Native Android app for logging coffee brews, similar to Beanconqueror. It adds automatic timer control through vibration detection and a Bluetooth scale. This document describes the full scope; what goes into the first release is decided separately.

## 1. Tech Stack

| Area | Choice |
|---|---|
| Platform | Android only, min. Android 12 (API 31) |
| Language | Kotlin (code in English, UI in German) |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | ViewModel + `StateFlow`, Coroutines/Flow |
| Database | Room (SQLite), local only |
| Dependency injection | Hilt |
| Bluetooth | `BluetoothGatt` behind a `Scale` interface |
| Vibration | `SensorManager`, accelerometer at up to 200 Hz |
| Charts | Vico or custom Compose `Canvas` |

No backend, login or built-in cloud sync.

## 2. Master Data

The user can add any number of each:

| Entity | Fields |
|---|---|
| **Grinder** | name, note |
| **Machine / brewing device** | name, preparation method, note, vibration calibration (espresso only) |
| **Coffee** | name, roastery, roast date, roast type, bag size (g), note |

- The preparation method is `ESPRESSO` (portafilter) or `POUR_OVER` (e.g. AeroPress). It determines how brew mode behaves.
- Entries already used in a brew are archived, not deleted, so old brews stay complete.

**Image or symbol:** Every coffee, machine and grinder has either an image or a symbol. An image is picked with the Android file picker and copied into the app, so it stays available if the original is deleted. Symbols come from a fixed selection in the app. A new entry starts with the default symbol of its kind.

**Bean stock:** Each coffee entry stands for one bag. Used amount = sum of the doses of its brews; remaining amount = bag size − used amount. Buying the same coffee again creates a new entry copied from the old one, with a new roast date. Empty bags can be archived.

**Statistics:** Calculated from the saved brews, not stored separately.

| Entity | Shown |
|---|---|
| **Coffee** | number of brews, used and remaining amount |
| **Machine / brewing device** | number of brews, coffee used (g), coffee made (l), number of different coffees, last used |
| **Grinder** | number of brews, coffee ground (g), number of different coffees, last used |

**Target weight alert:** For each machine/coffee combination, the user can set an optional target weight (e.g. 36 g). Coffee keeps flowing after the pump stops, so the phone beeps before the target is reached: once per brew, when the weight reaches target weight − offset. The offset is a global setting (default 2 g, so the beep comes at 34 g for a 36 g target). Requires a scale.

## 3. Brew Mode – General

**Recorded per brew:** machine, grinder, coffee, grind size, dose (g), time, final weight (g), brew ratio, weight curve, date, rating, note.

- For espresso, the final weight is the beverage weight.
- For pour over, it is stored as the amount of water poured.

**Prefilling**
- A new brew starts with the values of the most recent brew.
- When the machine or coffee is changed, the values of the last brew with the selected machine/coffee combination are inserted.
- If that combination has no previous brew, grinder and dose are taken from the last brew with the selected machine, and the grind size stays empty. If the machine has no previous brew either, all of these fields stay empty.

**Live view:** timer, current weight and weight curve.

**History:** list of all brews; the detail view includes the saved weight curve.

## 4. Brew Mode – Espresso

The phone lies on the machine.

1. The user places the cup on the scale and taps **Ready**. Vibration is ignored before that, so the grinder cannot start the timer.
2. Pump vibration is detected: the scale is tared and the timer starts.
3. No vibration for about 1 s: the timer stops. The stop time is backdated to the actual end of the vibration.
4. The weight keeps updating after the timer has stopped.
5. The extraction is complete once the weight has changed by no more than 0.1 g over 2 s. There is no maximum waiting time.

**Manual control**
- Start and stop are always available as buttons.
- If the app stopped the timer, the user can tap **Continue** to correct a false stop. The time since the stop is counted, as if the timer had never stopped. After that, the timer is only stopped with the button, no longer automatically.

**Vibration detection**
- Calibrated once per machine; the threshold is stored with the machine.
- The start time is also backdated to the actual start of the vibration, using `SensorEvent.timestamp`.
- Implemented as a pure Kotlin class (samples in, start/stop events out), so it can be unit-tested with recorded data.

## 5. Brew Mode – Pour Over

1. The user taps **Start**: the scale is tared.
2. The timer starts automatically once the weight after taring reaches the threshold (default 0.5 g, configurable).
3. The user taps **Stop**: timer and weight recording end immediately.

## 6. Bluetooth Scale

- Initially supported: Bookoo Themis Mini. Other scales can be added through the `Scale` interface.
- The app detects automatically whether a scale is connected.
- **No scale connected:** the app shows an error message and disables only the functions that need a scale (taring, live weight, weight curve, weight-based timer start, target weight alert). Timer and manual weight entry remain available. Vibration detection does not need a scale.
- **Connection lost during a brew:** the timer keeps running, the app shows a warning and reconnects automatically.
- The app's own timer is authoritative, not the timer on the scale.

### Bookoo Themis Mini protocol

Official documentation: <https://github.com/BooKooCode/OpenSource/blob/main/bookoo_mini_scale/protocols.md>

- Service `0x0FFE`, commands `0xFF12`, notifications `0xFF11`
- Checksum: XOR of all preceding bytes
- Tare command: `03 0A 01 00 00 08`
- Weight packet: 20 bytes, big endian, header `03 0B`

| Byte (1-based) | Content |
|---|---|
| 3–5 | scale timer (ms) |
| 7 | weight sign (+/-) |
| 8–10 | weight × 100 (g) |
| 11 | flow rate sign (+/-) |
| 12–13 | flow rate × 100 |
| 14 | battery (%) |

## 7. Backup (Export / Import)

- The user chooses a local folder once, so that another app (e.g. Nextcloud) can sync it.
- **Export:** runs automatically after every data change.
- **Import:** started manually; replaces all existing data after a confirmation prompt. No merging.
- The backup contains **all** data: master data including images, brews including weight curves, target weights, calibration and settings.
- Implementation: Storage Access Framework, versioned file format.

## 8. Out of Scope

Water profiles, recipes, pressure sensors.

## 9. Suggested First Step

Build a small prototype that records accelerometer data to CSV while brewing, grinding and steaming. Reliable pump detection is the main technical risk and should be confirmed before building the rest.
