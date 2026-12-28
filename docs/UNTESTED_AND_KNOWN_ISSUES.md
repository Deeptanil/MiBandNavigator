# Untested Features & Known Issues

> **Transparency Note:** The maintainer only owns a **Mi Smart Band 5** (`FW 1.0.2.78`). Everything listed as **Untested** below was built from device specs, Gadgetbridge source/docs, and Zepp OS SDK documentation, and needs community feedback on real hardware.

---

## 1. Tested vs. Untested Status

### Verified on Real Hardware
- **Mi Band 5 (`FW 1.0.2.78` + Gadgetbridge):**
  - `1-Line`, `4-Line ASCII`, `Bold Block`, and `4×4 Pixel Tiles` (`MiBand5_Tiles_v7.ft`).
  - All 26 maneuver presets including Slight/Sharp roundabout angles and exit numbers `1–8`.
  - Gadgetbridge Intent API **Auto-Mute** (`0x` / `1x` / `3x` / `4x` for other apps) and **Night Mode Override** (`Scheduled` / `Sunset` restore).
  - **Keep Display Awake (`6s` / `5.5s` interval)**, **Live Distance Updates**, and **In-App GitHub Auto-Updater**.

### Untested Devices & Features
- **Mi Band 4 (`120×240`):** `MiBand4_Tiles_3x3_UNTESTED.ft` and tight `120px` width padding.
- **Mi Band 6 (`152×486`):** 5-line scaled `ASCII` / `Bold` layout (`fonts/mi-band-6/` currently has no verified `.ft` file).
- **Amazfit Band 5 (`126×294`):** Assumed identical to Mi Band 5, untested on physical hardware.
- **Zepp OS Mini-App (`zepp-os-app/`), Pebble Watchapp (`pebble-app/`), Bangle.js App (`bangle-app/`), & Localhost Bridge (`127.0.0.1:47892`):** Entirely untested on **Mi Band 7**, **Amazfit Band 7 / GTS / GTR / Bip 5 / Balance / Active / T-Rex 2**, **Pebble (Classic / Time / Round / 2 / Time 2)**, and **Bangle.js**.
- **Image Notifications (`BigPictureStyle`) & Gadgetbridge `NAVIGATION_INFO` Broadcast:** Untested on **Huawei Watch Fit 2 / Band / GT**, **Honor**, **Redmi / Xiaomi Watch**, **PineTime**, **Bangle.js**, and **Fossil Hybrid HR**.
- **6-Line / 5-Line Notification Scaling on Newer Watches:** Untested on **Mi Band 7 / 8 / 9 / Pro**, **Huawei Watch Fit 2 / Band / GT**, **Honor Band / Watch**, **Redmi / Xiaomi Watch**, **Pebble**, **PineTime**, **Bangle.js**, **Fossil Hybrid HR**, **Amazfit Neo**, **Mi Band 3**, and **Other Watch (Skip BT Check)**.

---

## 2. Known Issues & Limitations

### Mi Band 5 & `.ft` Custom Fonts
- **Zepp Life / Zepp App overwrites `MiBand5_Tiles_v7.ft`:** Opening the official Zepp Life app while connected over Bluetooth causes it to detect a font mismatch and reflash the stock font. **Workaround:** Use **Gadgetbridge** as your daily app, or turn Bluetooth off before opening Zepp Life.
- **Thin black grid lines in Pixel Tiles:** Mi Band 5's native text renderer adds slight spacing between adjacent `24×24` CJK characters, leaving faint seams in `4×4` arrows. This is a band firmware limitation.
- **Cannot force band brightness to 100%:** Gadgetbridge does not expose brightness over BLE/Intent API. Use **Disable Night Mode on Trip** in Settings instead.

### Zepp OS Mini-App (Untested)
- **Manual launch required:** Unlike notifications (which pop up automatically), you must open the **Navigator** app on the watch before riding; incoming messages or calls may cover it.
- **Higher watch battery drain:** Keeping the watch screen awake and polling BLE every `1.5s` uses more battery than passive notifications.
- **Cleartext `http://127.0.0.1`:** Some Android / Amazfit Zepp App builds may block cleartext HTTP inside `AppSideService` `fetch()`.

### General & Android Quirks
- **BLE-only watches with hidden Bluetooth names (`device.name == null`):** Watches paired solely through Mi Fitness / Zepp without classic Bluetooth bonding may not report a name in GATT, causing `Auto-Detect` to think no watch is connected. **Workaround:** Choose **Other Watch (Skip BT Check)** in **Settings → Band / Watch Model**.
- **No Auto-Mute / Night Mode on non-Huami watches:** Mi Band 8/9, Huawei, Honor, Redmi, Pebble, etc. do not support Huami Gadgetbridge intents, so those toggles are automatically hidden in Settings.
- **Google Play Protect & Android 13+ Restricted Settings:** Sideloaded APKs show a Play Protect prompt (**More details → Install anyway**). On Android 13+, if **Notification Access** is grayed out, go to **Android Settings → Apps → Wrist Navigator → ⋮ (top right) → Allow restricted settings**.
- **Non-English Google Maps phrasing:** Parser patterns are tuned for English navigation text (e.g. `"Turn left"`, `"At the roundabout, take the 2nd exit"`); other languages may fall back to `STRAIGHT` or `UNKNOWN`.

---

Found a bug or tested one of the untested watches? Please open an issue using our [Bug Report](https://github.com/Deeptanil/WristNavigator/issues/new?template=bug_report.yml) or [Watch Compatibility](https://github.com/Deeptanil/WristNavigator/issues/new?template=device_request.yml) form!
