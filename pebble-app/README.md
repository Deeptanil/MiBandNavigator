# Wrist Navigator — Pebble Watchapp (Untested)

> **Status: UNTESTED** — Built against the Pebble SDK 3 (`aplite`, `basalt`, `chalk`, `diorite`, `emery`) without physical Pebble hardware on hand.

## Supported Pebble Screens
- **Pebble Classic / Steel / Time / Time Steel / Pebble 2** (`144×168` monochrome & color)
- **Pebble Time Round** (`180×180` circular, using `PBL_IF_ROUND_ELSE` safe insets)
- **Pebble Time 2 / Core Time 2** (`200×228`)

## How It Works
1. In **Wrist Navigator → Settings → DISPLAY STYLE**, pick your Pebble watch, turn ON **Watch App Bridge (Untested)**, and choose **Watch App** as Arrow Mode.
2. When navigation starts, Wrist Navigator runs its lightweight `127.0.0.1:47892/nav` server (completely off when unused).
3. `src/pkjs/index.js` polls `http://127.0.0.1:47892/nav` via PebbleKit JS and sends `AppMessage` updates to `src/c/main.c`, which draws crisp vector arrows (including roundabout rings + exit numbers) and pulses vibrations (`1x` far, `2x` close).

## Build & Install
1. Install the [Pebble SDK / Rebble Pebble Tool](https://developer.rebble.io/developer.pebble.com/sdk/index.html) (or use the Docker Pebble SDK image).
2. Inside `pebble-app/`:
   ```bash
   pebble build
   pebble install --phone <YOUR_PHONE_IP>
   ```
3. Open **Wrist Navigator** on your Pebble, then start Google Maps or tap **Send Test Alert** in the Android app.

## Limitations
- Requires **Pebble / Rebble app** (with PebbleKit JS enabled); Gadgetbridge standalone does not run `pkjs/index.js`.
- Untested on physical Pebble hardware.
