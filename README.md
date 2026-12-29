<div align="center">

![MiBandNavigator](.github/social-preview.png)

**Google Maps, Waze, OsmAnd & Mappls turn-by-turn navigation for smart bands & watches (Mi Band, Amazfit, Huawei, Honor, Redmi, Pebble, PineTime & more)**

[![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?style=flat&logo=github)](https://github.com/Deeptanil/WristNavigator)
[![Release](https://img.shields.io/badge/Release-v1.18.1-success?style=flat)](https://github.com/Deeptanil/WristNavigator/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://github.com/Deeptanil/WristNavigator)

*Personal fork of [satvikpandurangi/MiBandNavigator](https://github.com/satvikpandurangi/MiBandNavigator) (`com.deeptanil.mibandnavigator`).*

</div>

---

## Demo

<table>
  <tr>
    <th align="center">Mi Band Navigation</th>
    <th align="center">App &amp; Test Bench</th>
  </tr>
  <tr>
    <td align="center"><img src=".github/demo-band.webp" alt="Wrist Navigator Band Demo" height="480" /></td>
    <td align="center"><img src=".github/demo.webp" alt="Wrist Navigator App Demo" height="480" /></td>
  </tr>
</table> 
---

## Overview

**What does Wrist Navigator do?**
Most budget smart bands and fitness trackers — like the **Xiaomi Mi Band**, **Amazfit**, **Huawei Watch Fit**, **Honor Band**, **Redmi Watch**, **Pebble**, and **PineTime** — don't have a built-in Google Maps app. When you're riding a bike, scooter, or walking, you normally have to pull out your phone just to see the next turn.

**Wrist Navigator** (formerly *MiBand Navigator*) fixes that in a simple, battery-friendly way:
1. **Start navigation on your phone** in **Google Maps**, **Waze**, **OsmAnd**, **Organic Maps**, **Mappls (MapmyIndia)**, **HERE WeGo**, **Sygic**, or **TomTom**.
2. **Wrist Navigator reads the live turn notification** on your Android phone (100% locally — no internet, no cloud account, no ads, and no tracking).
3. **Your watch shows a clear, centered turn arrow, distance, and exit number** via **Gadgetbridge**, **Zepp Life**, **Zepp**, **Mi Fitness**, or **Huawei Health**.

### Why Use Wrist Navigator?
- **Made for riding & walking:** Big glanceable arrows (`1-Line`, `ASCII`, `Bold`, or crisp `96×96` **Pixel Tiles** on Mi Band 5) so you don't have to mount or unlock your phone.
- **Auto-detects your watch:** Automatically adjusts arrow size, line spacing, and screen width for small bands (`120×240`, `126×294`), tall bands (`152×486`, `192×490`), and wider smartwatches (`336×480`+) — and hides settings your watch doesn't support.
- **Smart vibration & night mode (Gadgetbridge):** Stays quiet between turns, vibrates gently far away, pulses stronger when you're close (`<= 50m` / `NOW`), and keeps normal messages (like WhatsApp) vibrating normally.
- **Privacy-first & open source:** Zero telemetry. Everything runs offline on your phone (the internet permission is only used to check GitHub Releases for updates).

> *Note: App package ID `com.deeptanil.mibandnavigator` is preserved so existing MiBand Navigator users receive updates seamlessly without reinstalling.*

## How Every Feature Works (Plain English)

- **Arrow Modes (`Settings → DISPLAY & PREVIEW`):**
  - **1-Line:** Ultra-short arrows (`<--`, `-->`, `^|`) for tiny monochrome screens (`Mi Band 3`, `Fitbit Charge/Inspire`, `Withings`, `Suunto/Coros`).
  - **Classic (Default):** Clean 4–6 line text arrows that work on **every** watch without flashing custom fonts.
  - **Solid Arrow:** Crisp solid block arrows — works natively on Mi Band 5 `1.0.2.78` stock font and most modern watches.
  - **HD Icons (`Mi Band 5`):** Sharp **96×96 px (4×4)** pixel-art arrows, roundabout exit digits (`1–8`), flyovers, and highway ramps using [`fonts/mi-band-5/MiBand5_Tiles_v7.ft`](fonts/mi-band-5/MiBand5_Tiles_v7.ft).
  - **Image Alerts (`Huawei / Honor / Redmi / Tizen / Wear OS` — *Untested*):** Sends a `256×256` vector arrow image on watches whose companion apps support notification pictures.
  - **Watch Apps (`Zepp OS` / `Pebble` / `Bangle.js` / `Garmin` / `Wear OS` — *Untested*):** Companion watchapps (`zepp-os-app/`, `pebble-app/`, `bangle-app/`, `garmin-app/`, `wear-os-app/`) plus optional **Direct Watch Connection** for Bangle.js & PineTime without Gadgetbridge.
- **Home Ride Summary, Live GPX GPS, Spoken Voice Prompts & Reroute Alerts:** View total rides, turns, and distance on the **Navigate** tab; navigate `.gpx` routes via phone GPS; enable **Spoken Voice Prompts** and **Rerouting** alerts.
- **Developer Options Suite:** Toggle **Enable Developer Options** in Settings for **Debug Mode**, `.txt` log export, one-tap GitHub Issue reporting with logs, **Custom Watch Screen Tuner** sliders, **Tasker/Automation Intents**, and test simulators.
- **Customizable Zero-Battery Home Widget & Quick Settings:** Add the Wrist Navigator widget (`Disable/Enable`, `Test Alert`, optional watch info & compact layout) or Android Quick Settings tiles, plus optional **Auto-Resume on Bluetooth Device** (bike intercom / car BT).
- **Speed Camera / Hazard Alerts & Total Distance (Optional):** Enable 1-line `! CAMERA`/`! POLICE`/`! TOLL` warnings and remaining trip distance — keeping strict center alignment within each watch's notification header height.
- **Daily Background Updates & Skip Version:** Checks GitHub Releases once a day, downloads in the background, notifies when ready to tap-and-install, and lets you **Skip** any version (removing cached APKs).
- **Gadgetbridge Native Nav Broadcast (*Untested*):** Emits `nodomain.freeyourgadget.gadgetbridge.NAVIGATION_INFO` alongside notifications for watches with native Gadgetbridge nav support (PineTime, Bangle.js, Fossil Hybrid HR, Huawei).
- **Auto-Detect & Adaptive UI:** Detects your connected Bluetooth watch automatically (or pick one manually in **Settings → Band / Watch Model**), scales arrow size (`4` / `5` / `6` lines) and spacing so nothing scrolls off-screen, and **hides settings your watch doesn't support**.
- **First-App Lock, Multi-Language & Lane Guidance:** Watches only the first active navigation app (Google Maps including `.apps.maps` patched builds, Waze, OsmAnd, Organic Maps, Mappls, HERE WeGo, Sygic, TomTom, Magic Earth) across English, Spanish, German, French, Portuguese, Italian, Russian, and Hindi, supports `m`/`km`/`mi`/`ft`/`yd`, and shows width-aware **1-line lane guidance / highway exits** so riders can read at a glance without wrapping.
- **Tiered & Custom Vibration + Auto-Mute (Gadgetbridge):** On supported Huami bands, automatically sets `0x` vibration on routine refreshes, `4x` for normal messages like WhatsApp, and lets you customize pulse counts (`Off`–`3x`) separately for turns, roundabouts, close (`<=50m`/`NOW`), and arrivals.
- **Quick Settings Tiles & Smart Keep-Awake (`6s`):** Toggle **Wrist Nav (Active/Paused)** or **Watch Awake (`6s`)** right from Android's Quick Settings shade, optionally restrict Keep-Awake to `<= 300m` before turns to save battery, and export/restore settings via **JSON Backup**.

## Quick Start

### New Users
1. Download `app-release.apk` from [Releases](https://github.com/Deeptanil/WristNavigator/releases) and install it *(if Play Protect asks, tap **More details → Install anyway**)*.
2. Open **Wrist Navigator** → **Setup** tab and grant **Notification Access** and **Nearby Devices**.
3. Connect your watch in **Gadgetbridge** (recommended for Mi Band 4/5/6/7) or your watch's companion app (**Zepp Life**, **Zepp**, **Mi Fitness**, **Huawei Health**) and allow **Wrist Navigator** notifications.
4. *(Optional for Mi Band 5 Pixel Tiles)* Flash [`MiBand5_Tiles_v7.ft`](fonts/mi-band-5/MiBand5_Tiles_v7.ft) in Gadgetbridge and pick **Tiles** in Settings.
5. Open the **Navigate** tab and tap **Send Test Alert** to preview on your watch before riding!

### Existing Users (Upgrading from MiBand Navigator)
- Install the new APK directly over your existing **MiBand Navigator** install — your settings, traffic side, and Gadgetbridge allowlist stay intact (`com.deeptanil.mibandnavigator`).

### Build from Source
```bash
git clone https://github.com/Deeptanil/WristNavigator.git
cd WristNavigator
./gradlew test assembleRelease
```

See:
- [docs/GUIDE.md](docs/GUIDE.md) — Full step-by-step setup guide, watch compatibility matrix, & app-switching / data-loss warnings
- [docs/HELP.md](docs/HELP.md) — Help, troubleshooting & how-it-works FAQ
- [docs/FUTURE_SCOPE.md](docs/FUTURE_SCOPE.md) — Future plans for getting Tile-like / vector arrows on every watch
- [docs/UNTESTED_AND_KNOWN_ISSUES.md](docs/UNTESTED_AND_KNOWN_ISSUES.md) — Current untested watches/features and known limitations

## Watch Compatibility

| Tier | Watches | Layout & Arrows | Extra Features |
| :--- | :--- | :--- | :--- |
| **Full** *(tested)* | **Mi Band 5** | `1-Line`, `ASCII`, `Bold`, **4×4 Pixel Tiles** | Auto-Mute, Tiered Vibration, Night Mode |
| **High** | **Amazfit Band 5**, **Mi Band 6**, **Mi Band 4** | `1-Line`, scaled `4–5 Line` `ASCII` / `Bold` *(untested `.ft` in `fonts/`)* | Auto-Mute, Tiered Vibration, Night Mode |
| **Good** | **Mi Band 7 / 8 / 9 / 10+ / Pro**, **Amazfit Band 7 / GTS / GTR / Bip**, **Huawei Watch Fit 2 / Band / GT**, **Honor Band / Watch**, **Redmi / Xiaomi Watch**, **Pebble (Classic/Time/Round/2/T2)**, **PineTime**, **Bangle.js**, **Fossil Hybrid** | `1-Line`, auto-scaled `4–6 Line` `ASCII` / `Bold` | **Zepp OS & Pebble Watch Apps** *(untested)*; Huami-only Auto-Mute hidden |
| **Basic** | **Mi Band 3** | `1-Line` only | Huami Auto-Mute |
| **Universal** | **Other Watches** *(Skip BT Check)* | `1-Line`, `ASCII`, `Bold` | Works with any notification-capable watch |

> **Not Compatible / Not Needed:** **Mi Band 1/1S/2** (no text display), **Redmi Band 1** (closed protocol), and **Wear OS / Apple Watch / Galaxy Watch 4+ / Garmin** (already have native Google Maps).  
> See the detailed [Watch Compatibility Matrix](docs/GUIDE.md#6-watch-compatibility-matrix) for per-device notes.

## Custom Font (`MiBand5_Tiles_v7.ft` — Mi Band 5 Only)

This repo includes [`fonts/mi-band-5/MiBand5_Tiles_v7.ft`](fonts/mi-band-5/MiBand5_Tiles_v7.ft) for **Mi Smart Band 5**, which adds **96×96 px (4×4)** pixel-art turn arrows, roundabout exit digits (`1–4`), flyovers, and highway off-ramps.

### How to Flash `MiBand5_Tiles_v7.ft` (Mi Band 5 Only)
1. Download [`fonts/mi-band-5/MiBand5_Tiles_v7.ft`](fonts/mi-band-5/MiBand5_Tiles_v7.ft) onto your phone.
2. Open **Gadgetbridge**, tap your **Mi Band 5**, and flash the `.ft` file (or tap the `.ft` file in your file manager and open with **Gadgetbridge**).
3. Keep your phone and band on the charger until the transfer finishes and the band reboots.
4. In **MiBand Navigator -> Settings -> DISPLAY STYLE**, select **Tiles**.

**What to be aware of:**
- **Mi Band 5 only:** Do **not** flash `MiBand5_Tiles_v7.ft` onto a Mi Band 4, 6, 7, 8, or 9.
- **Test first:** Fire a test notification from the Preview & Test Bench before riding. If your band shows boxes (`□`), switch back to **ASCII** in Settings.
- **No vibration in Gadgetbridge:** Enable **Auto-Mute Band (Gadgetbridge)** in Settings (requires Gadgetbridge Intent API) or set `MiBand Navigator` alert repeats to `0`.

## Architecture

```
Google Maps Notification
   -> NavigationService (NotificationListenerService)
   -> NavigationParser (maneuver, distance in m, exit #, road name)
   -> NavigationUpdatePolicy (thresholds, hysteresis, cooldown, live ticks)
   -> ArrowArt + NotificationHelper (nav_channel, CATEGORY_NAVIGATION)
   -> Gadgetbridge / Zepp -> Mi Band
```

## Privacy

Navigation data stays on your device and is never uploaded. The `INTERNET` permission is used solely to check GitHub Releases for app updates.

---
*Originally by [satvikpandurangi/MiBandNavigator](https://github.com/satvikpandurangi/MiBandNavigator) — customized for Mi Band & Gadgetbridge by Deeptanil.*
