# Coffee Brewing App – Requirements

Native Android app for logging coffee brews, similar to Beanconqueror. It adds automatic timer control through vibration detection and a Bluetooth scale. This document describes the full scope; section 10 says what comes first and what comes later.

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
| Vibration | `SensorManager`, accelerometer at its maximum rate (about 400 Hz on the test phone). At 200 Hz, a 150 Hz grinder looks exactly like the 50 Hz pump. |
| Charts | Vico or custom Compose `Canvas` |

No backend, login or built-in cloud sync.

## 2. Master Data

The user can add any number of each:

| Entity | Fields |
|---|---|
| **Grinder** | name, image or symbol, note |
| **Brewing method** | name, type, default temperature (optional), image or symbol, note |
| **Coffee** | name, roastery, roast date, roast type, bag size (g), image or symbol, note |

- A brewing method is a machine or a device, e.g. a portafilter machine, an AeroPress or a Phin.
- Its type determines how brew mode behaves: `ESPRESSO`, `POUR_OVER` or `OTHER` (shown as "Andere", e.g. Phin or moka pot).
- Entries already used in a brew are archived, not deleted, so old brews stay complete. Unused entries can be deleted.

**Image or symbol:** Every coffee, brewing method and grinder has either an image or a symbol. An image is picked with the Android file picker and copied into the app, so it stays available if the original is deleted. Symbols come from a fixed selection in the app. A new entry starts with the default symbol of its kind.

**Bean stock:** Each coffee entry stands for one bag. Used amount = sum of the doses of its brews; remaining amount = bag size − used amount. Buying the same coffee again creates a new entry copied from the old one, with a new roast date. Prefilled values and target weights carry over from the old bag. Empty bags can be archived.

**Statistics:** Calculated from the saved brews, not stored separately. Bags with the same name and roastery count as one coffee.

| Entity | Shown |
|---|---|
| **Coffee** | number of brews, used and remaining amount |
| **Brewing method** | number of brews, coffee used (g), coffee made (l), number of different coffees, last used |
| **Grinder** | number of brews, coffee ground (g), number of different coffees, last used |

**Target weight alert:** The user can set an optional target weight (e.g. 36 g) when preparing a brew. It is remembered for the combination of brewing method and coffee. Coffee keeps flowing after the pump stops, so the phone beeps before the target is reached: once per brew, when the weight reaches target weight − offset. The offset is a global setting (default 2 g, so the beep comes at 34 g for a 36 g target). Requires a scale.

## 3. Brewing – General

A new brew has three steps: preparation, brewing and rating.

**Recorded per brew:** brewing method, grinder, coffee, grind setting, dose (g), temperature (optional), target weight (optional), time, final weight (g), weight and flow curve, date, rating, note. The brew ratio is calculated.

- For espresso, the final weight is the beverage weight.
- For pour over, it is stored as the amount of water poured.

### Preparation

The user selects coffee, dose, grinder, grind setting, brewing method, temperature and target weight. Methods whose type cannot be brewed yet are shown as "noch nicht verfügbar" and cannot be selected.

**Numbers** are set with [Material 3 scroll fields](https://m3.material.io/components/scroll-fields/overview). A button switches them to typing.

| Value | Range | Step |
|---|---|---|
| Dose (g) | 5–40 | 0.1 |
| Grind setting | 0–100 | 0.1 |
| Temperature (°C) | 50–100 | 1 |
| Target weight (g) | 5–150 | 1 |

A value that is not on its scale, such as 92.5 °C or a grind setting that is a word, is shown as text and never rounded.

**Prefilling**
- A new brew starts with the values of the most recent brew.
- When the brewing method or coffee is changed, the values of the last brew with the selected combination are inserted.
- If that combination has no previous brew, grinder and dose are taken from the last brew with the selected method, the temperature is the method's default, and the grind setting stays empty. If the method has no previous brew either, grinder and dose stay empty too.
- "Wiederholen" on a saved brew opens the preparation with the values of that brew.

### Rating

- "Ungenießbar" (stored as -1, for a failed brew) or 1 to 5 stars, plus a note. Everything is optional; no selection means "not rated".
- The final weight can be corrected here.
- Rating and note can be changed later.

## 4. Brewing – Espresso

The phone lies on the machine. Opening the brew screen makes the app listen for the pump. Vibration is ignored everywhere else, so grinding or rinsing before and after cannot start a brew. If rinsing on this screen does start one, "Verwerfen" removes it.

**The screen shows** time and weight, large enough to read from a distance, a live diagram, the scale's connection status and a button to tare the scale. Each state has its own colour and shape. The diagram has time on the horizontal axis, weight (g) on the left and flow rate (g/s) on the right. It marks the target weight and the point of the alert.

| State | What happens | Buttons |
|---|---|---|
| Waiting | The app listens for the pump. | Start |
| Running | The scale was tared at the start; the timer runs. | Stopp |
| Weight settling | The timer has stopped; the weight still updates. | Gewicht übernehmen, Timer fortsetzen |
| Finished | The final weight is frozen. | Weiter, Timer fortsetzen |

- **Start:** when pump vibration is detected, or with the button. A detected start is backdated to the actual start of the vibration.
- **Stop:** when there was no vibration for about 1 s, or with the button. A detected stop is backdated to the actual end of the vibration.
- **Settled:** the weight has changed by no more than 0.1 g over 2 s. There is no maximum waiting time, but "Gewicht übernehmen" takes the current weight at once.
- **Cup lifted before that:** the last weight before the sudden drop is the final weight.
- **"Timer fortsetzen"** corrects a false stop and is only offered after an automatic one. The time since the stop counts, as if the timer had never stopped. After that, only the button stops the timer.
- **Without a scale,** the brew is finished right after the stop. The user enters the final weight by hand.
- **The cup's weight** from before the tare takes effect must not appear in the curve or trigger an alert.

**Saving:** the brew is saved when the timer stops, so closing the app does not lose it. The final weight is added as soon as it is known. "Verwerfen" deletes the brew. Leaving the screen while the timer runs asks for confirmation.

**Alerts:** two different sounds, each at most once per brew and each can be switched off. Both require a scale.
- The weight (g) overtakes the time (s) while the timer runs.
- The target weight is close (see section 2).

The sounds are played as alarms and only on the phone's own speaker, never on a connected Bluetooth speaker. Their volume is a setting of the app (default 80%) and does not depend on the phone's volume.

**Vibration detection**
- Uses only the vibration at the pump's frequency (50 Hz). The threshold is the same for all machines for now; calibration per machine comes later.
- Uses `SensorEvent.timestamp`, which is also the clock for the backdated times.
- Implemented as a pure Kotlin class (samples in, start/stop events out), so it can be unit-tested with recorded data.
- No microphone: vibration alone is clear enough, and the grinder is louder than the pump.

## 5. Brewing – Pour Over and Andere (later)

**Pour over**

1. The user taps **Start**: the scale is tared.
2. The timer starts automatically once the weight after taring reaches the threshold (default 0.5 g, configurable).
3. The user taps **Stop**: timer and weight recording end immediately.

**Andere:** a timer that is only started and stopped by hand.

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
- **Folder with an existing backup:** the app asks whether to import or overwrite it, so that a new installation can't destroy the backup.
- The backup contains **all** data: master data including images, brews including curves, target weights and settings. Vibration recordings are not part of it.
- Implementation: Storage Access Framework, versioned file format.

## 8. Screens

Design: <https://claude.ai/artifact/9xRmCxsobD1ieaiMRf1Qyy> (private to the project owner). Where the design and this document differ, this document applies.

**Look:** Material 3 Expressive, planned in these [mockups](https://claude.ai/artifact/VqmPyadr4KFNN469E1UzWt) (private to the project owner). Petrol with copper for the weight, light or dark as set on the phone. Only the brew screen, the rating and the main button of a screen are bold; lists, forms and settings stay calm.

**Navigation**
- Floating bar at the bottom ([Material 3 floating toolbar](https://m3.material.io/components/toolbars/overview)) with an icon each: Bezüge (start screen), Bohnen, Methoden, Mühlen, Einstellungen. Only the selected one shows its name. The screens scroll beneath the bar. The bar stays in place while a pill slides to the newly selected icon.
- Top right: a prominent button that adds an entry to the open list ("+ Brühung", "+ Bohne", "+ Methode", "+ Mühle").
- The bar is hidden outside these five screens.

**Lists:** tapping an entry opens a screen with everything known about it. Coffees, methods and grinders show their image or symbol.

| List | Each entry shows |
|---|---|
| **Bezüge** (newest first) | coffee and roastery; dose, final weight and ratio, e.g. "18 g / 36 g (1 : 2)"; time; date and time; method; grinder; grind setting |
| **Bohnen** | name, roastery, roast date, roast type, number of brews, stock, e.g. "55 g von 250 g (195 g)" |
| **Methoden** | name, type and the statistics from section 2 |
| **Mühlen** | name and the statistics from section 2 |

**Details**
- Everything can be edited. Coffees, methods and grinders can be archived; the lists give access to archived entries.
- Brew: also shows the diagram. It can be repeated and deleted.
- Coffee: "Neue Packung" creates the next bag.
- Coffee, method and grinder: also show their latest brews.
- Method: also shows the target weights remembered for each coffee.

**Settings**
- Scale: status, connect and disconnect
- Sounds: weight overtakes time on/off, target weight on/off, offset before the target weight, volume
- Vibration: save a recording of every brew on/off (default on), record without a brew
- Backup: folder, export, import

**Vibration recording:** records the accelerometer to a CSV file in Download/Scalebration without saving a brew. The user chooses what is recorded: Ruhe, Brühen, Mahlen or Dampf.

## 9. Out of Scope

Water profiles, recipes, pressure sensors.

## 10. Order of Implementation

Done: a prototype with vibration recording, reliable pump detection, espresso timer, Bookoo scale and alerts.

Each step leaves a working app:

1. Decisions written down (done)
2. Theme and navigation; the existing timer and vibration recording stay usable (done)
3. Database; coffees, methods and grinders with lists, forms, details, archive and symbols (done)
4. Preparation and the espresso brew screen, including settled weight, brewing without a scale, and saving (done)
5. Live diagram and saved curves (done)
6. Rating, brew list and details, "Wiederholen", statistics (done)
7. Settings; images from files (done)
8. Backup (done)

Later: home screen, brewing with Pour Over and Andere, vibration calibration per machine.

Known limitations are listed in [TODO.md](TODO.md).
