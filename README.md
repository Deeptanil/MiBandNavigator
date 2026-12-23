<div align="center">

<img src="MiBand-Navigator-Logo.png" alt="MiBand Navigator Logo" width="110"/>

# MiBand Navigator

**Google Maps turn-by-turn navigation for Mi Band (via Gadgetbridge / Zepp)**

[![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?style=flat&logo=github)](https://github.com/Deeptanil/MiBandNavigator)
[![Release](https://img.shields.io/badge/Release-v1.9.0-success?style=flat)](https://github.com/Deeptanil/MiBandNavigator/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://github.com/Deeptanil/MiBandNavigator)

*Personal fork of [satvikpandurangi/MiBandNavigator](https://github.com/satvikpandurangi/MiBandNavigator) (`com.deeptanil.mibandnavigator`).*

</div>

---

## Overview

MiBand Navigator reads active navigation notifications and relays compact, glanceable turn-by-turn alerts to your Mi Band over standard Android notifications (`nav_channel`), without needing a custom BLE connection.

## Features

- **4 Arrow Modes (`ArrowArt.kt`)**
  - **4-Line Pure ASCII (default):** `< 11` chars/line, no tabs or trailing spaces—works on stock Mi Band firmware with zero missing-glyph boxes.
  - **Bold Block Arrows (Custom Font):** Solid 4-line block/triangle arrows (`█ ◢ ◣ ◤ ◥ ▲ ▼ ◎`) for bands running `fonts/Mili_cinco_zh.ft`.
  - **Pixel Tiles (`fonts/Mili_cinco_deep_v6.ft`):** Crisp **96×96 px (4×4 tile)** pixel-art turn arrows, roundabout rings with exit numbers `1–4` inside, overpass flyover, highway off-ramps, U-turns, merges, and arrival pins.
  - **Compact 1-Line:** Ultra-short single-line ASCII arrows.
- **Maneuver Coverage:** Left/Right, Sharp Left/Right, Slight Left/Right, Straight, U-Turn (left/right), Roundabout (with exit number), Merge, Keep Left/Right, Flyover, Ramp Left/Right, and Arrive.
- **Compact Riding Layout:** Uppercase title (`150M  LEFT`, `NOW   U-TURN`), arrow block, road name truncated to `<= 16` chars, and optional `ETA | KM` footer.
- **Smart Vibration & Auto-Mute (Gadgetbridge):** Optionally auto-mutes Gadgetbridge app-alert repeats (`0`) while navigating, pulses `1x` for far turns/`200m`, `3x` when very close (`<= 50m`/`NOW`/`ARRIVE`), and `4x` for other apps (like WhatsApp). Can also disable band **Night Mode** during trips and restore your **Scheduled** or **Sunset** setting when navigation ends.
- **Keep Display Awake & In-App Updates:** Optional 6s refresh while navigating, plus background GitHub Release checks with inline download progress and cached **Install Now** support.
- **Multi-App Navigation Detection:** Automatically detects Google Maps (including patched `.apps.maps` variants), Waze, OsmAnd, Organic Maps, Mappls/MapmyIndia, HERE WeGo, Sygic, TomTom, Magic Earth, and `CATEGORY_NAVIGATION` apps.

## Installation

### Option 1: Install from GitHub Releases (Recommended)
1. Open the [Releases page](https://github.com/Deeptanil/MiBandNavigator/releases) on your phone.
2. Download the latest `app-release.apk` and install it (allow "Install unknown apps" if prompted).
3. Future updates signed with the same key install directly on top without losing your settings.

### Option 2: Build from Source
```bash
git clone https://github.com/Deeptanil/MiBandNavigator.git
cd MiBandNavigator
./gradlew test assembleRelease
```

## Setup & Usage

1. **Connect your band** in **Gadgetbridge** (or Zepp Life / Zepp) and keep it running in the background.
2. **Grant permissions** when opening MiBand Navigator (Notification Access, Nearby Devices, Post Notifications).
3. **Allowlist `com.deeptanil.mibandnavigator`** in Gadgetbridge (or Zepp Life App Alerts).
   - *Optional (Auto-Mute & Tiered Vibration):* In **Gadgetbridge -> Developer options -> Intent API**, enable **Allow 3rd party apps to change settings**, restart Gadgetbridge, and turn on **Auto-Mute Band (Gadgetbridge)** in MiBand Navigator **Settings**.
4. **Configure Display & Traffic Side** in **Settings** (`4-Line ASCII` / `Bold Block` / `1-Line`, `Left-Hand` / `Right-Hand` roundabouts, **Show Road Name**, **Keep Display Awake**).
5. **Disable Battery Optimization** for both MiBand Navigator and Gadgetbridge / Zepp.
6. **Test before riding:** Use the **Mi Band Preview & Test Bench** on the home screen to send a test alert and check line wrapping.

See [docs/GUIDE.md](docs/GUIDE.md) for the full setup, vibration-silencing, and custom `.ft` font guide.

## Bold Block Arrows (Custom `.ft` Font Guide)

Stock Mi Band firmware renders boxes (`□`) for Unicode block characters. This repo includes [`fonts/Mili_cinco_zh.ft`](fonts/Mili_cinco_zh.ft) for **Mi Smart Band 5**, which adds Unicode block and arrow glyph support.

### How to Flash `Mili_cinco_zh.ft` (Mi Smart Band 5 Only)
1. Download [`fonts/Mili_cinco_zh.ft`](fonts/Mili_cinco_zh.ft) onto your phone.
2. Open **Gadgetbridge**, tap your **Mi Smart Band 5**, and open **Flash `.ft` / Firmware** (or tap the `.ft` file in your file manager and open with **Gadgetbridge**).
3. Keep your phone and band close together until the transfer finishes and the band reboots.
4. In **MiBand Navigator -> Settings**, enable **Bold Block Arrows (Custom Font)**.

**What to be aware of:**
- **Mi Smart Band 5 only:** Do **not** flash `Mili_cinco_zh.ft` onto a Mi Band 4, 6, 7, or 8—flashing the wrong band's font file can break the watch UI until you re-flash the correct stock font.
- **Test first:** Fire a test notification from the Preview & Test Bench before riding. If your band shows boxes (`□`), switch back to **4-Line ASCII** in Settings.
- **Backup:** Keep a copy of your stock `.ft` / firmware file in case you ever want to revert.
- **No vibration in Gadgetbridge:** If you want silent visual alerts on your wrist, set Gadgetbridge's notification vibration for `MiBand Navigator` to **None**.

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
