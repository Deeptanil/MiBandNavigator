# MiBand Navigator — Setup & Feature Guide

## 1. Setting Up Gadgetbridge (Mi Smart Band 5)
If you haven't set up Gadgetbridge yet:
1. **Install Gadgetbridge** from [F-Droid](https://f-droid.org/packages/nodomain.freeyourgadget.gadgetbridge/) or [GitHub/Codeberg](https://codeberg.org/Freeyourgadget/Gadgetbridge/releases).
2. **Pair your Mi Band** (requires the Huami BLE Auth Key):
   - Follow the official [Gadgetbridge Huami/Xiaomi Server Pairing Guide](https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/) and [Xiaomi Band Docs](https://gadgetbridge.org/gadgets/wearables/xiaomi/).
   - You can also use the [XiaomiKey online tool by melianmiko](https://xiaomikey.mmk.pw/) to retrieve your auth key.
   - Once paired, tap your band in Gadgetbridge to verify it says **Connected**.
3. **Allowlist MiBand Navigator in Gadgetbridge:**
   - Open Gadgetbridge **Menu → Settings → Notifications → Applications list** (or **Blacklist/Whitelist**).
   - Make sure **`MiBand Navigator`** (`com.deeptanil.mibandnavigator`) is **allowed** (not blacklisted).
4. **Enable Smart Vibration Control (Recommended):**
   - Open Gadgetbridge **Menu → Settings → Developer options → Intent API**.
   - Enable **Allow 3rd party apps to change settings**, then **force-close and reopen Gadgetbridge** once.
   - In MiBand Navigator **Settings → ALERTS & BAND**, turn ON **Auto-Mute Band (Gadgetbridge)** and/or **Disable Night Mode on Trip** (restores **Scheduled** or **Sunset** when navigation ends).
5. **Disable Battery Optimization** for both **Gadgetbridge** and **MiBand Navigator** so Android doesn't kill them in the background.

---

## 2. Quick Setup in MiBand Navigator
1. **Install the signed APK** from [GitHub Releases](https://github.com/Deeptanil/MiBandNavigator/releases).
   - If **Google Play Protect** blocks it (new personal signing key), tap **More details → Install anyway**, or temporarily toggle off *Scan apps with Play Protect* in Play Store → Play Protect → Settings, install, and turn it back on.
2. **Grant Permissions** in MiBand Navigator:
   - **Notification Access** (reads active navigation notifications)
   - **Nearby Devices** (detects connected Mi Band)
   - **Post Notifications** (relays formatted alerts)
3. **Pick your Display Style & Traffic Side** in **Settings** (`4-Line ASCII` / `Bold Block` / `1-Line`, `Left-Hand` / `Right-Hand` roundabouts, **Show Road Name**, **Keep Display Awake (6s)**).

---

## 3. Tiered Vibration & Silencing
- **With Auto-Mute Band (Gadgetbridge) ON:**
  - `500m`, `Live Distance`, and `Keep Display Awake (6s)` refreshes run with **0 vibration**.
  - Far turn changes / `200m` give **1x light pulse**.
  - Very close (`<= 50m`, `NOW`, `ARRIVE`) gives **3x strong pulses**.
  - Other apps (like WhatsApp) briefly unmute for **4x pulses** so you can tell messages apart from turns.
- **Without Auto-Mute:** Alerts only fire on maneuver/road changes and `200m`, `50m`, and `NOW` (with `25m` hysteresis and a `4s` cooldown).

---

## 4. Custom `.ft` Fonts (Bold Block & Pixel Tiles — Mi Band 5 Only)
Stock Mi Band 5 firmware renders boxes (`□`) for Unicode blocks and custom tiles.
- **For Pixel Tiles (Recommended — 96×96 px pixel-art arrows, roundabouts with exit numbers 1–8, flyovers, ramps, pins):**
  1. Download [`fonts/mi-band-5/MiBand5_Tiles_v7.ft`](../fonts/mi-band-5/MiBand5_Tiles_v7.ft) onto your phone.
  2. Open **Gadgetbridge → Mi Band 5 → Flash `.ft` / Firmware** (or open the `.ft` file with Gadgetbridge) and wait for the band to reboot.
  3. Select **Tiles** under **Settings → DISPLAY STYLE → Arrow Mode**.
  4. *(Reversible: re-flash [`fonts/Mili_cinco_zh.ft`](../fonts/Mili_cinco_zh.ft) anytime to revert.)*
- **For Bold Block Arrows:**
  1. Download [`fonts/Mili_cinco_zh.ft`](../fonts/Mili_cinco_zh.ft) and flash via Gadgetbridge.
  2. Select **Bold** under **Settings → DISPLAY STYLE → Arrow Mode**.

**Precautions:**
- **Mi Band 5 only:** Never flash `Mili_cinco_zh.ft` onto a Mi Band 4, 6, 7, or 8.
- **Always test first:** Send a test alert from the home screen before riding. If you see boxes (`□`), switch back to **4-Line ASCII**.

---

## 5. In-App Auto-Updates
- MiBand Navigator checks GitHub Releases every time you open the app (and via **Settings → APP UPDATES → Check**) in the background.
- Downloaded APKs are cached per version until installed (showing **Install Now**), and are automatically deleted once the new version opens.

---

## 6. Watch Compatibility Matrix

Devices are ordered from **highest compatibility** to **lowest**. When **Band Screen Size** is set to **Auto** in Settings, the app detects your band over Bluetooth and adjusts arrow size, centering, and line spacing to fit without scrolling.

### Compatible Devices

| Tier | Watch | Screen | Modes That Work | Auto-Mute / Night Mode | Custom `.ft` (`Tiles`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Full** | **Mi Band 5** *(tested)* | 126×294 | 1-Line, ASCII, Bold, **Tiles** | Yes (Huami Intent API) | **Yes** (`MiBand5_Tiles_v7.ft`) |
| **High** | **Amazfit Band 5** | 126×294 | 1-Line, ASCII, Bold, Tiles | Yes (Huami Intent API) | Same hardware family (untested) |
| **High** | **Mi Band 6** | 152×486 | 1-Line, 5-Line ASCII, 5-Line Bold | Yes (Huami Intent API) | Untested `.ft` in `fonts/mi-band-6/` |
| **High** | **Mi Band 4** | 120×240 | 1-Line, 4-Line ASCII, 4-Line Bold | Yes (Huami Intent API) | Untested `.ft` in `fonts/mi-band-4/` |
| **Good** | **Mi Band 7** | 192×490 | 1-Line, 6-Line ASCII, 6-Line Bold | Yes (via Gadgetbridge / Zepp Life) | **No** (Zepp OS — falls back to Bold) |
| **Good** | **Amazfit Band 7** | 198×368 | 1-Line, 6-Line ASCII, 6-Line Bold | Limited (Zepp OS) | **No** (Zepp OS — falls back to Bold) |
| **Good** | **Mi Band 8 / 9** | 192×490 | 1-Line, 6-Line ASCII, 6-Line Bold | No (Xiaomi Protobuf protocol) | **No** (falls back to Bold) |
| **Good** | **Mi Band 7 / 8 / 9 Pro** | Wide | 1-Line, 6-Line ASCII, 6-Line Bold | Limited / No | **No** (falls back to Bold) |
| **Basic** | **Mi Band 3** | 128×80 | 1-Line only | Yes (Huami Intent API) | **No** (tiny monochrome OLED) |

### Not Compatible (and Why)

| Watch / Platform | Why It Is Not Compatible |
| :--- | :--- |
| **Mi Band 1 / 1S / 2** | No text notification display (LED-only or 0.42" icon-only OLED). |
| **Redmi Band / Redmi Watch** | Uses Xiaomi Wear / Vela protocol without Huami Gadgetbridge intent hooks or `.ft` font support. |
| **Wear OS (Pixel Watch, Galaxy Watch 4+)** | Runs full Android Wear OS — Google Maps already has a native on-watch navigation app. |
| **Apple Watch (watchOS)** | Closed iOS ecosystem; incompatible with Android `NotificationListenerService` and Gadgetbridge. |
| **Garmin / Fitbit / Polar** | Proprietary notification/companion protocols not targeted by Gadgetbridge Huami intents. |
