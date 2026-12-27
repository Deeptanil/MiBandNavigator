<div align="center">

![MiBandNavigator](.github/social-preview.png)

**Google Maps, Waze, OsmAnd & Mappls turn-by-turn navigation for smart bands & watches (Mi Band, Amazfit, Huawei, Honor, Redmi, Pebble, PineTime & more)**

[![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?style=flat&logo=github)](https://github.com/Deeptanil/WristNavigator)
[![Release](https://img.shields.io/badge/Release-v1.16.1-success?style=flat)](https://github.com/Deeptanil/WristNavigator/releases)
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
    <td align="center"><img src=".github/demo-band.gif" alt="MiBandNavigator Band Demo" height="480" /></td>
    <td align="center"><img src=".github/demo.gif" alt="MiBandNavigator App Demo" height="480" /></td>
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

## Features

- **4 Arrow Modes (`ArrowArt.kt`)**
  - **1-Line:** Ultra-short single-line ASCII arrows (`<--`, `-->`, `^|`).
  - **4-Line Pure ASCII (default):** `< 11` chars/line, no tabs or trailing spaces—works on stock Mi Band firmware with zero missing-glyph boxes.
  - **Bold Block (`█ ◢ ◣ ◤ ◥`):** Solid 4-line block/triangle arrows (works natively on Mi Band 5 `1.0.2.78` stock font and most Huami bands).
  - **Pixel Tiles (`fonts/mi-band-5/MiBand5_Tiles_v7.ft`):** Crisp **96×96 px (4×4 tile)** pixel-art turn arrows, roundabout rings with exit numbers `1–8` inside, overpass flyover, highway off-ramps, U-turns, merges, and arrival pins.
- **Maneuver Coverage:** Left/Right, Sharp Left/Right, Slight Left/Right, Straight, U-Turn (left/right), Roundabout (with exit number + Left/Right-Hand traffic awareness), Merge, Keep Left/Right, Flyover, Ramp Left/Right, and Arrive (Left/Right/Center).
- **Customizable Centered Riding Layout:** Uppercase maneuver header (`TURN`, `SLIGHT`, `ROUNDABOUT`), arrow block, centered distance (`50M`, `500M`), centered time-left (`15 mins`, `1h 20m`), and optional road name (`<= 10` chars). Toggle **Show Road Name** and **Show ETA** independently (hidden lines insert blank lines to preserve layout height; removes the arrow-to-distance gap when both are enabled).
- **Smart Vibration, Auto-Mute & Night Mode (Gadgetbridge):** Optionally auto-mutes Gadgetbridge app-alert repeats (`0x` on refresh/500m), pulses `1x` for far turns/`200m`, `3x` when very close (`<= 50m`/`NOW`/`ARRIVE`), and `4x` for other apps (like WhatsApp). Can also disable band **Night Mode** during trips and restore your **Scheduled** or **Sunset** setting when navigation ends.
- **Keep Display Awake & In-App Updates:** Optional `6s` refresh while navigating, plus background GitHub Release checks with auto-download, cached **Install Now**, and automatic stale-cache cleanup.
- **Watch Preview & Test Bench:** True-to-scale watch simulator with 26 maneuver presets (including slight/sharp roundabout angles and live Pixel Tiles rendering) and 1-tap test notifications.
- **Multi-App Navigation Detection:** Automatically detects Google Maps (including patched `.apps.maps` variants), Waze, OsmAnd, Organic Maps, Mappls/MapmyIndia, HERE WeGo, Sygic, TomTom, Magic Earth, and `CATEGORY_NAVIGATION` apps (locking onto the first active app).

## Installation

### Option 1: Install from GitHub Releases (Recommended)
1. Open the [Releases page](https://github.com/Deeptanil/WristNavigator/releases) on your phone.
2. Download the latest `app-release.apk` and install it (allow "Install unknown apps" if prompted).
3. Future updates signed with the same key install directly on top without losing your settings.

### Option 2: Build from Source
```bash
git clone https://github.com/Deeptanil/WristNavigator.git
cd WristNavigator
./gradlew test assembleRelease
```

## Setup & Usage

1. **Connect your watch/band** in **Gadgetbridge** (or Zepp Life / Zepp / Mi Fitness / Huawei Health) and keep it running in the background.
2. **Grant permissions** when opening Wrist Navigator (Notification Access, Nearby Devices, Post Notifications).
3. **Allowlist `com.deeptanil.mibandnavigator`** in Gadgetbridge (or your companion app's App Alerts).
   - *Optional (Auto-Mute & Tiered Vibration):* In **Gadgetbridge -> Developer options -> Intent API**, enable **Allow 3rd party apps to change settings**, restart Gadgetbridge, and turn on **Auto-Mute Band (Gadgetbridge)** in Wrist Navigator **Settings**.
4. **Configure Display & Traffic Side** in **Settings** (`Auto-Detect` or pick your watch, `1-Line` / `ASCII` / `Bold` / `Tiles` / `Mini-App`, **Show Road Name**, **Show ETA**, `Left-Hand` / `Right-Hand` roundabouts, **Keep Display Awake**, and **Disable Night Mode on Trip**).
5. **Disable Battery Optimization** (if your phone kills background apps) for both Wrist Navigator and Gadgetbridge / Zepp.
6. **Test before riding:** Use the **Watch Preview & Test Bench** on the home screen to send a test alert and check alignment.

See [docs/GUIDE.md](docs/GUIDE.md) for the setup guide and [docs/HELP.md](docs/HELP.md) for the full Help, Troubleshooting & How-It-Works FAQ.

## Watch Compatibility

- **Full (Tested) — Mi Band 5:** `1-Line`, `ASCII`, `Bold`, **4×4 Pixel Tiles (`MiBand5_Tiles_v7.ft`)**, Auto-Mute, Tiered Vibration, and Night Mode Override.
- **High — Amazfit Band 5, Mi Band 6, Mi Band 4:** `1-Line`, scaled `ASCII` / `Bold`, and Huami Auto-Mute / Night Mode (untested `.ft` fonts in `fonts/`).
- **Good — Mi Band 7 / 8 / 9 / Pro, Amazfit Band 7 / GTS / GTR, Huawei Watch Fit 2 / Band / GT, Honor Band / Watch, Redmi / Xiaomi Watch, Pebble, PineTime, Bangle.js, Fossil Hybrid:** Auto-scaled `1-Line`, `ASCII`, `Bold` (plus optional **Zepp OS Mini-App** in `zepp-os-app/`).
- **Basic — Mi Band 3, Amazfit Neo:** `1-Line` mode for compact monochrome screens.
- **Universal:** Select **Other Watch (Skip BT Check)** for any other notification-capable watch without built-in Google Maps navigation.

See the full [Watch Compatibility Matrix](docs/GUIDE.md#6-watch-compatibility-matrix) (including incompatible watches and why).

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
