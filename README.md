<div align="center">

<img src="MiBand-Navigator-Logo.png" alt="MiBand Navigator Logo" width="120"/>

# 🧭 MiBand Navigator

### Seamless Google Maps turn-by-turn navigation for Xiaomi & Amazfit smart bands

[![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?style=flat&logo=github)](https://github.com/Deeptanil/MiBandNavigator)
[![Release](https://img.shields.io/badge/Release-v1.3.0-success?style=flat)](https://github.com/Deeptanil/MiBandNavigator/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://github.com/Deeptanil/MiBandNavigator)
[![Open Source](https://img.shields.io/badge/Open%20Source-100%25-blue?style=flat)](https://github.com/Deeptanil/MiBandNavigator)

*Personal fork of [satvikpandurangi/MiBandNavigator](https://github.com/satvikpandurangi/MiBandNavigator), tailored for **Mi Smart Band 5** + **Gadgetbridge** (`com.deeptanil.mibandnavigator`).*

</div>

---

## 📖 Overview

**MiBand Navigator** is a lightweight, background-driven Android application that bridges Google Maps and legacy fitness trackers. Using Android's notification listener service, it intercepts live navigation data from Google Maps, parses it, and reformats it into optimized visual alerts forwarded directly to a Xiaomi Mi Band or Amazfit band through Zepp Life or Zepp.

## ❓ Problem Statement

Most legacy smart bands lack native map integration or turn-by-turn navigation support. This is a hardware limitation that MiBand Navigator solves entirely through software: instead of relying on generic, unreadable text notifications, the app parses raw, high-frequency Google Maps notification payloads, extracts distances and directions, and injects custom ASCII arrows or compact emojis before pushing the result to the watch.

## ✨ Features

- **3 Arrow Modes (`ArrowArt.kt`)**
  - **Big 4-Line Pure ASCII** (default): `< 11` chars/line, no tabs/trailing spaces, 100% compatible with stock Mi Band 5 firmware.
  - **Bold Block Arrows (Custom Font)**: solid-filled 4-line block/triangle arrows (`█ ◢ ◣ ◤ ◥ ▲ ▼ ◎`) for bands running a custom `.ft` font with Unicode block & arrow support.
  - **Compact 1-Line**: ultra-short single-line ASCII arrows.
- **Versatile Maneuver Support** — `TURN_LEFT/RIGHT`, `SHARP_LEFT/RIGHT`, `SLIGHT_LEFT/RIGHT`, `STRAIGHT`, `U_TURN` (left/right), `ROUNDABOUT` (with `EXIT N`), `MERGE`, `KEEP_LEFT/RIGHT`, `FLYOVER`, `RAMP_LEFT/RIGHT`, and `ARRIVE`.
- **Compact Riding Layout** — Uppercase title (`150M  LEFT`, `NOW   U-TURN`), ASCII arrow block, smartly abbreviated road name (`<= 16` chars, e.g. `NH 44`, `MG Rd`, `100 Feet Rd`), and optional `ETA | KM` footer.
- **Anti-Spam Threshold Alerting** — Alerts only on maneuver/road changes or when crossing `500m`, `200m`, `50m`, and `NOW` with `25m` GPS-jitter hysteresis and a `4s` cooldown, plus an optional **Live Distance Updates** toggle for silent `50m`/`5s` refreshes.
- **Connection-Aware Delivery** — Navigation alerts are emitted on `nav_channel` (`CATEGORY_NAVIGATION`) only while a supported band is connected over BLE.
- **In-App Preview & Test Bench** — Narrow Mi Smart Band 5–proportioned preview frame with maneuver cycling and direct `nav_channel` test alerts.

## ⚙️ System Architecture / Workflow

```
Google Maps Notification
        │
        ▼
NotificationListenerService (intercepts & filters)
        │
        ▼
Parser (extracts distance & direction data)
        │
        ▼
Formatter (ASCII arrows / compact text / progress bar)
        │
        ▼
Gadgetbridge / Zepp Life / Zepp (forwards `nav_channel` via BLE)
        │
        ▼
Mi Band / Amazfit Display
```

**Compatible Devices:** Mi Band 4, 5, 6, 7, 8; future Mi Bands; Amazfit Band Series — all bridged through the Zepp Life / Zepp app.

## 🛠️ Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Kotlin |
| UI Framework | Jetpack Compose (Material Design 3) |
| Graphics | Native Compose Canvas API |
| Architecture | Event-driven background processing with real-time UI state observation |
| Build | Gradle (Kotlin DSL) |

## 📂 Project Structure

```
MiBandNavigator/
├── app/                     # Main Android application module
├── gradle/                  # Gradle wrapper files
├── build.gradle.kts         # Project build configuration
├── settings.gradle.kts      # Gradle settings
├── gradlew / gradlew.bat    # Gradle wrapper scripts
└── MiBand-Navigator-Logo.png
```

## 🚀 Installation

1. Clone the repository:
   ```bash
   git clone https://github.com/Deeptanil/MiBandNavigator.git
   ```
2. Open the project in Android Studio (or run `./gradlew test assembleRelease`).
3. Releases are built automatically via GitHub Actions (`.github/workflows/release.yml`) whenever `versionCode` in `app/build.gradle.kts` is incremented.

## 📱 Usage

1. **Install & open Gadgetbridge (or Zepp Life / Zepp)** — ensure it's connected to your Mi Smart Band 5 and running in the background.
2. **Allow Nearby Devices and Notifications** — accept the Android permission prompts when the app first opens.
3. **Enable Notification Access** — tap **Grant Notification Access** in MiBand Navigator and enable the service.
4. **Allowlist `com.deeptanil.mibandnavigator`** — in Gadgetbridge (or Zepp Life → App Alerts), enable notifications for **MiBand Navigator**. *(To silence band vibration, set Gadgetbridge's notification vibration for this app to None.)*
5. **Disable Battery Optimization** — for both this app and Gadgetbridge / Zepp, to keep them alive in the background.
6. **Test & Ride** — use the in-app **Mi Band 5 Preview & Test Bench** to cycle between `4-Line ASCII`, `Bold Block`, and `1-Line`, then start navigation in Google Maps.

## 🔤 Using Bold Block Arrows on Your Watch (Custom `.ft` Font Guide)

Stock Mi Band / Amazfit firmware only includes basic ASCII and strips or renders boxes (`□`) for Unicode block elements (`█ ◢ ◣ ◤ ◥ ▲ ▼`). If you want **Bold Block Arrows**:

1. **Check or flash a custom `.ft` font** (e.g., a community Mi Band emoji/unicode font such as `Mili_cinco_zh.ft` for Mi Band 5) using **Gadgetbridge → Flash `.ft` file**.
2. **Enable "Bold Block Arrows (Custom Font)"** in `MiBandNavigator` → **Settings** (or cycle to `Bold Block` in the preview bench).
3. **What to be aware of:**
   - **Test before riding:** Send a test notification from the app first. If you see boxes (`□`) or `?` on your band, your current firmware font doesn't have Unicode block glyphs—switch back to **4-Line ASCII** in Settings.
   - **Flashing precautions:** Only flash `.ft` files built specifically for your exact watch model (`Mi Band 5` ≠ `Mi Band 4/6`) from a trusted source, keep a backup of your original `.ft` file, and avoid repacking `.ft` files manually unless you know how to recover via Gadgetbridge/Zepp Life.
   - **No vibration in Gadgetbridge:** If you want silent visual alerts on your wrist, set Gadgetbridge's notification vibration for `MiBand Navigator` to **None**.

## 🔐 Permissions & Privacy

- **Notification access** is used only to read active Google Maps navigation notifications.
- **Nearby devices** is used only to verify that a supported band is currently connected over Bluetooth LE.
- **Post notifications** is used to provide the formatted navigation alert that Zepp forwards to the band.
- Navigation data stays on the phone; the app has no internet permission and does not upload route information.

## 📸 Screenshots

<table align="center">
  <tr>
    <td align="center">
      <img src="App_Home_Screen.png" width="220"><br>
      <b>App Home Screen</b>
    </td>
    <td align="center">
      <img src="Setup_Guide.png" width="220"><br>
      <b>Setup Guide</b>
    </td>
    <td align="center">
      <img src="Band_Notification_Preview.jpeg" width="220"><br>
      <b>Notification Preview</b>
    </td>
  </tr>
</table>

## 🔮 Future Improvements

- Further battery optimization for the `NotificationListenerService`
- Expanded device support, including custom ASCII parsers for newer Mi Band screen sizes
- Code and Canvas-math review/refinement for the Compose UI

## 🤝 Contributing & Forking
This project is 100% open-source. I built this to solve a personal hardware limitation, but there is always room for optimization! 

Whether you want to use this code as a base for your own wearable projects, or you want to help make MiBand Navigator better, you are highly encouraged to fork this repository. 

**Areas where I'd love some help:**
* **Battery Optimization:** Ideas to make the `NotificationListenerService` even more lightweight.
* **Device Support:** Expanding the custom ASCII parsers for different screen sizes (like the newer Mi Band 8/9 standard).
* **Code Review:** If you are an experienced Android dev and see a way to make the Compose UI or Canvas math cleaner, open a Pull Request!

Feel free to open an Issue, submit a Pull Request, or just fork the repo to experiment.

---
> *Originally engineered by Satvik ([satvikpandurangi/MiBandNavigator](https://github.com/satvikpandurangi/MiBandNavigator)) — customized for Mi Band 5 & Gadgetbridge by Deeptanil.*
