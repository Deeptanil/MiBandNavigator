# Wrist Navigator — Setup & Feature Guide

> **Upgrading from MiBand Navigator?** Install the latest APK directly on top — your settings and Gadgetbridge allowlist carry over automatically (`com.deeptanil.mibandnavigator`).

## 1. Setting Up Gadgetbridge (Recommended for Mi Band 4/5/6/7)
If you haven't set up Gadgetbridge yet *(for Huawei, Redmi, Mi Band 8/9, or Zepp App users, you can also use your watch's official companion app for basic notifications)*:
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
1. **Install the signed APK** from [GitHub Releases](https://github.com/Deeptanil/WristNavigator/releases).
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

Devices are ordered from **highest compatibility** to **lowest**. When **Band / Watch Model** is set to **Auto-Detect** in Settings, the app detects your watch over Bluetooth, scales arrow size and spacing so nothing scrolls off-screen, and **automatically hides settings your watch does not support**.

### What the Tiers Mean
- **Full (Tested):** Every feature verified on real hardware — `1-Line`, `ASCII`, `Bold`, **4×4 Pixel Tiles (`.ft`)**, Auto-Mute, Tiered Vibration, and Night Mode Override.
- **High:** Supports Huami Gadgetbridge intents (Auto-Mute & Night Mode) and `.ft` custom fonts (`.ft` files for Band 4/6 are included but untested).
- **Good:** Clean notification-based turn-by-turn navigation with auto-scaled `4–6 Line` `ASCII` / `Bold` arrows (plus optional **Zepp OS Mini-App** for Zepp App watches). Huami-only Auto-Mute / Night Mode toggles are automatically hidden.
- **Basic:** Tiny monochrome display (`128×80`) — locks to **1-Line** mode so directions fit cleanly.

### Compatible Devices

| Tier | Watch | Screen | Modes That Work | Auto-Mute / Night Mode | Custom `.ft` (`Tiles`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Full** | **Mi Band 5** *(tested)* | 126×294 | 1-Line, ASCII, Bold, **Tiles** | Yes (Huami Intent API) | **Yes** (`MiBand5_Tiles_v7.ft`) |
| **High** | **Amazfit Band 5** | 126×294 | 1-Line, ASCII, Bold, Tiles | Yes (Huami Intent API) | Same hardware family (untested) |
| **High** | **Mi Band 6** | 152×486 | 1-Line, 5-Line ASCII, 5-Line Bold | Yes (Huami Intent API) | Untested `.ft` in `fonts/mi-band-6/` |
| **High** | **Mi Band 4** | 120×240 | 1-Line, 4-Line ASCII, 4-Line Bold | Yes (Huami Intent API) | Untested `.ft` in `fonts/mi-band-4/` |
| **Good** | **Mi Band 7** | 192×490 | 1-Line, 6-Line ASCII, 6-Line Bold, **Zepp OS Mini-App** *(untested)* | Yes (via Gadgetbridge / Zepp Life) | **No** (Zepp OS — falls back to Bold) |
| **Good** | **Amazfit Band 7** | 198×368 | 1-Line, 6-Line ASCII, 6-Line Bold, **Zepp OS Mini-App** *(untested)* | Limited (Zepp OS) | **No** (Zepp OS — falls back to Bold) |
| **Good** | **Amazfit Zepp OS Watches** *(GTS / GTR / Bip / Balance)* | Various | 1-Line, 6-Line ASCII, 6-Line Bold, **Zepp OS Mini-App** *(untested)* | No (Zepp App) | **No** (Zepp OS — falls back to Bold) |
| **Good** | **Mi Band 8 / 9 / 10+** | 192×490+ | 1-Line, 6-Line ASCII, 6-Line Bold | No (Xiaomi Protobuf protocol) | **No** (falls back to Bold) |
| **Good** | **Mi Band 7 / 8 / 9 Pro** | Wide | 1-Line, 6-Line ASCII, 6-Line Bold | Limited / No | **No** (falls back to Bold) |
| **Good** | **Huawei Watch Fit 2** | 336×480 | 1-Line, 6-Line ASCII, 6-Line Bold | No (HarmonyOS) | **No** (falls back to Bold) |
| **Good** | **Huawei Band / Watch GT** | 194×368+ | 1-Line, 5-Line ASCII, 5-Line Bold | No (HarmonyOS) | **No** (falls back to Bold) |
| **Good** | **Honor Band / Watch** | 194×368+ | 1-Line, 5-Line ASCII, 5-Line Bold | No | **No** (falls back to Bold) |
| **Good** | **Redmi / Xiaomi Watch** | 320×380+ | 1-Line, 6-Line ASCII, 6-Line Bold | No | **No** (falls back to Bold) |
| **Good** | **Pebble (Time / Round / 2 / Time 2)** | 144×168 / 180×180 / 200×228 | 1-Line, ASCII, Bold, **Pebble Watchapp** *(untested)* | No (Gadgetbridge / Rebble) | **No** (Pebble vector watchapp in `pebble-app/`) |
| **Good** | **PineTime (InfiniTime)** | 240×240 | 1-Line, 5-Line ASCII, 5-Line Bold | No (Gadgetbridge) | **No** (falls back to Bold) |
| **Good** | **Bangle.js** | 176×176 | 1-Line, 4-Line ASCII, 4-Line Bold | No (Gadgetbridge) | **No** (falls back to Bold) |
| **Good** | **Fossil Hybrid HR** | 240×240 | 1-Line, 4-Line ASCII | No (Gadgetbridge) | **No** (monochrome, pure ASCII) |
| **Basic** | **Mi Band 3 / Fitbit / Polar / Withings / Suunto / Coros / Noise / Garmin** | Various | 1-Line / Classic (notification mirroring) | Huami only (Band 3) | **No** |
| **Good** | **Galaxy Watch Tizen / Haylou / Mibro / CMF Watch Pro / Wear OS** | Various | 1-Line, Classic, Solid Arrow, Image | No | **No** |
| **Good** | **Other Watches (Universal)** | Any | 1-Line, Classic, Solid Arrow | No | **No** (skips BT name check) |

### Device Details

#### Mi Band 5
- **Tier: Full (Verified & Tested)** — `126×294` AMOLED.
- Supports all 4 arrow modes (`1-Line`, `ASCII`, `Bold`, and 4×4 `Pixel Tiles` via `fonts/mi-band-5/MiBand5_Tiles_v7.ft`), Gadgetbridge Auto-Mute, Auto Night Mode, and sudden-escalation vibrations.
- The Zepp OS localhost bridge is **completely disabled and unused** on Mi Band 5 (zero background threads, zero extra battery).

#### Amazfit Band 5
- **Tier: High** — `126×294` AMOLED (same Huami hardware family as Mi Band 5).
- Auto-detected as `Band 4/5`. Supports Gadgetbridge notifications, Auto-Mute, and Night Mode; `.ft` Pixel Tiles is untested on physical Amazfit Band 5 hardware.

#### Mi Band 6
- **Tier: High** — `152×486` AMOLED.
- Auto-detected as `Band 6` with scaled **5-line** `ASCII` / `Bold` arrows, wider centering, longer road names (13 chars), and extra vertical spacing without scrolling.
- An **untested** `.ft` font is available in `fonts/mi-band-6/` (do **not** flash the Mi Band 5 `.ft` file).

#### Mi Band 4
- **Tier: High** — `120×240` AMOLED.
- Auto-detected as `Band 4/5`. Supports Gadgetbridge notifications, Auto-Mute, and Night Mode. An **untested** `.ft` font is in `fonts/mi-band-4/`.

#### Mi Band 7
- **Tier: Good** — `192×490` AMOLED (Zepp OS).
- **Recommended (Gadgetbridge / Zepp Life):** Auto-detected as `Band 7/8/9` with scaled **6-line** `Bold` / `ASCII` arrows and extra vertical spacing. Cannot use `.ft` files (automatically falls back from `Pixel Tiles` to `Bold`).
- **Optional (Amazfit Zepp App — Untested):** If your Mi Band 7 is paired with the **Amazfit Zepp app** (masked as an Amazfit Band 7), you can use the **Zepp OS Mini-App** below for full vector arrows.

#### Amazfit Band 7
- **Tier: Good** — `198×368` AMOLED (Zepp OS).
- Works out of the box with notifications via the **Amazfit Zepp app** (scaled 6-line `Bold` / `ASCII`), or with the optional **Zepp OS Mini-App (Untested)** below for full vector arrows.

#### Amazfit Zepp OS Watches
- **Tier: Good** — Amazfit GTS 3 / GTS 4 / GTS 4 Mini, GTR 3 / GTR 4, Bip 5, Balance, Active, T-Rex 2, Cheetah.
- Auto-detected as `Band 7/8/9` for notifications, and supported by the responsive **Zepp OS Mini-App (Untested)** in `zepp-os-app/`, which computes safe insets dynamically for both square and round screens so nothing gets cut off.

#### Mi Band 8 / 9 / 10+
- **Tier: Good (Untested)** — `192×490`+ AMOLED (Xiaomi Protobuf protocol).
- Auto-detected as `Band 7/8/9` (`Mi Band 8 / 9 / 10+`) with scaled **6-line** `Bold` / `ASCII` arrows and standard ASCII spaces via Gadgetbridge or Mi Fitness. No `.ft` fonts and no Zepp OS mini-apps; Huami-only Auto-Mute / Night Mode settings are automatically hidden. If BLE-only pairing hides the Bluetooth name, select **Mi Band 8 / 9 / 10+** manually in Settings to force-enable sending.

#### Mi Band 7 / 8 / 9 Pro
- **Tier: Good** — Wide rectangular AMOLED.
- Uses the `Band 7/8/9` wide 6-line layout via Gadgetbridge or Mi Fitness notifications. No `.ft` fonts; Huami-only Auto-Mute / Night Mode settings are automatically hidden.

#### Huawei Watch Fit 2
- **Tier: Good (Untested)** — `336×480` AMOLED (HarmonyOS).
- Works via **Gadgetbridge** ("Mostly supported") or **Huawei Health** notification mirroring with the scaled **6-line** `Bold` / `ASCII` layout, **Image** (`BigPictureStyle` vector arrow, untested), and Gadgetbridge native `NAVIGATION_INFO` broadcast (untested).
- No `.ft` Pixel Tiles and no Huami Auto-Mute / Night Mode (those toggles are automatically hidden in Settings).

#### Huawei Band / Watch GT
- **Tier: Good (Untested)** — Huawei Band 6/7/8/9 & Watch GT series (HarmonyOS).
- Works via **Gadgetbridge** or **Huawei Health** notification mirroring with the scaled **5-line** `Bold` / `ASCII` layout, **Image** (`BigPictureStyle`, untested), and Gadgetbridge native `NAVIGATION_INFO` broadcast (untested). Huami-only Auto-Mute / Night Mode settings are automatically hidden.

#### Honor Band / Watch
- **Tier: Good (Untested)** — Honor Band 5/6/7/9, Honor Watch ES / GS / MagicWatch.
- Uses the **5-line** `Bold` / `ASCII` layout or **Image** (`BigPictureStyle`, untested) via Gadgetbridge or Honor Health notifications.

#### Redmi / Xiaomi Watch
- **Tier: Good (Untested)** — Redmi Watch 2/3/4, Redmi Smart Band 2/Pro, Xiaomi Watch S1/S3, Poco Watch.
- Uses the **6-line** `ASCII` layout or **Image** (`BigPictureStyle`, untested) via Mi Fitness or Gadgetbridge Protobuf notifications.

#### Pebble (Time / 2)
- **Tier: Good (Untested)** — Supports **Pebble Classic / Steel / Time / Time Steel / Pebble 2** (`144×168`), **Pebble Time Round** (`180×180` circular), and **Pebble Time 2** (`200×228`).
- **Option 1 — Notification Mode (Gadgetbridge or Rebble):** Uses pure **ASCII** or **1-Line** (Unicode `Bold` blocks & `\u3000` are automatically hidden/replaced so you never get `□` or `*`). Best for **Gadgetbridge** Pebble users who want Google Maps / Waze / Mappls without Rebble.
- **Option 2 — Native Pebble Watchapp (Untested, Rebble/Pebble App):** Build [`pebble-app/`](../pebble-app/README.md), enable **Watch App Bridge (Untested)** in Settings, and select **Watch App** for crisp vector arrows. *(Note: On Rebble, dedicated watchapps like **Nav Me** / **PebbleNavi** also exist.)*

#### PineTime (InfiniTime)
- **Tier: Good (Untested)** — `240×240` open-source smartwatch via Gadgetbridge.
- Automatically enforces **pure ASCII** (hides Unicode `Bold` blocks), strips leading/trailing blank lines, and caps payloads to **<= 96 UTF-8 bytes** to stay safely inside InfiniTime's ~100-byte notification buffer.

#### Bangle.js
- **Tier: Good (Untested)** — `176×176` open-source JS smartwatch via Gadgetbridge.
- Uses the **4-line** `ASCII` layout, Gadgetbridge native `NAVIGATION_INFO` broadcast, and includes a prototype Espruino watch receiver in [`bangle-app/`](../bangle-app/README.md) (untested).

#### Fossil Hybrid HR
- **Tier: Good (Untested)** — `240×240` monochrome e-ink hybrid watch via Gadgetbridge.
- Uses the **4-line** `Bold` / `ASCII` layout (rendered monochrome in preview).

#### Fitbit (Versa / Sense / Charge / Inspire / Luxe)
- **Tier: Basic (Untested)** — Notification mirroring via the official Fitbit Android app (**App Notifications → Wrist Navigator**).
- **Fitbit Charge 3/4/5, Inspire 2/3, Luxe:** Automatically locked to **`1-Line`** (`<--`, `-->`, `^|`) for narrow proportional-font tracker screens.
- **Fitbit Versa 1/2/3, Sense 1:** Supports **`1-Line`** and **`ASCII`** on `336×336` square screens.
- *Note: Fitbit Charge 6, Versa 4, and Sense 2 already include built-in Google Maps turn-by-turn navigation.*

#### CMF Watch Pro (Nothing)
- **Tier: Good (Untested)** — `410×502` AMOLED via CMF Watch app notification mirroring (`6-Line` `Bold` / `ASCII`).

#### Garmin (Forerunner / Instinct / Venu)
- **Tier: Basic (Untested)** — `1-Line` / `ASCII` notification mirroring via Garmin Connect, plus an experimental Connect IQ prototype in [`garmin-app/`](../garmin-app/README.md).

#### Wear OS (Waze / OsmAnd / Mappls)
- **Tier: Good (Untested)** — For Wear OS watches that have Google Maps natively, lets you mirror **Waze, OsmAnd, Mappls, or `.gpx`** turns via `Image`, `Solid Arrow`, or `Classic` alerts (plus `wear-os-app/` prototype).

#### Samsung Galaxy Watch 3 / Active 2 (Tizen)
- **Tier: Good (Untested)** — `360×360` circular AMOLED via Galaxy Wearable notification mirroring (`6-Line` `Classic`, `Solid Arrow`, or `Image`).

#### Haylou / Mibro / Zeblaze & Noise / boAt / Fire-Boltt
- **Tier: Good / Basic (Untested)** — Clean `4-Line` / `5-Line` `Classic` or `1-Line` notification mirroring via each watch's companion app or Gadgetbridge.

#### Polar / Withings ScanWatch / Suunto / Coros
- **Tier: Basic (Untested)** — Uses `1-Line` (and `Classic` on Polar `240×240`) notification mirroring; Withings payloads are capped to `<= 64` bytes for its subdial OLED.

#### Amazfit Neo
- **Tier: Basic (Untested)** — Retro monochrome segment LCD.
- Automatically locks to **1-Line** mode so turn directions fit cleanly.

#### Other Watches (Universal)
- **Tier: Good (Untested)** — Any other watch/band without built-in Google Maps navigation.
- Select **Other Watch (Skip BT Check)** in **Settings → Band / Watch Model** to bypass Bluetooth name matching and relay notifications to any paired wearable.

#### Mi Band 3
- **Tier: Basic** — `128×80` monochrome OLED.
- Auto-detected as `Band 3` and automatically forced to **1-Line** mode so turn alerts fit on the tiny screen without overflowing.

### Zepp OS Mini-App (Amazfit Zepp App — Untested)

> **Important: UNTESTED** — Built against official Zepp OS SDK APIs (`@zeppos/zml`, `hmUI.widget.CANVAS`, `AppSideService`) without physical Mi Band 7 / Amazfit hardware on hand.

For users who already run the **Amazfit Zepp app** (on **Amazfit Band 7**, **Amazfit GTS/GTR/Bip**, or a **Mi Band 7** paired to Zepp), this repo includes a native Zepp OS Mini-App in [`zepp-os-app/`](../zepp-os-app/README.md) that draws crisp, full-screen vector arrows (including roundabout rings + exit numbers) dynamically scaled to your watch screen so nothing is ever cut off.

- **Zero overhead on Mi Band 5 (and non-Zepp bands):**
  - The local HTTP bridge (`127.0.0.1:47892`) is **completely disabled by default**, hidden in Settings unless a Band 7 / Amazfit profile is active, and **only starts while Google Maps navigation is actively running** — stopping immediately when navigation ends.
- **How to enable:**
  1. Build and sideload [`zepp-os-app/`](../zepp-os-app/README.md) via `zeus preview` / Developer Mode in the **Amazfit Zepp app**.
  2. In **Wrist Navigator → Settings → DISPLAY STYLE**, select **Mi Band 7** (or **Auto-Detect** while connected), turn ON **Zepp OS Mini-App Bridge (Untested)**, and choose **Mini-App** as Arrow Mode.
  3. Start Google Maps navigation and open **Navigator** on your watch.
- **Battery Impact & Limitations:**
  - **Phone battery:** Minimal — the localhost server only runs during active navigation and uses pre-serialized JSON with zero polling on the phone side.
  - **Watch battery:** Higher drain than notification popups because the mini-app keeps the screen awake (`hmSetting.setBrightScreen`) and polls BLE every `1.5s` while active (`4s` while waiting, skipping redraws when unchanged).
  - **Manual launch:** Unlike Mi Band 5 notifications (which auto-popup on every turn), you must open the **Navigator** mini-app on your watch while riding, and incoming notifications/calls may temporarily cover it.
  - **Cleartext localhost:** Some Android / Zepp app builds may restrict cleartext `http://127.0.0.1` calls inside `AppSideService`.

### Not Compatible (and Why)

| Watch / Platform | Why It Is Not Compatible |
| :--- | :--- |
| **Mi Band 1 / 1S / 2** | No text notification display (LED-only or 0.42" icon-only OLED). |
| **Amazfit Neo** | Physical segmented STN LCD — can only beep and show a generic notification icon (`+1`), cannot display text. |
| **Redmi Band / Redmi Watch** | Uses Xiaomi Wear / Vela protocol without Huami Gadgetbridge intent hooks or `.ft` font support. |
| **Wear OS (Pixel Watch, Galaxy Watch 4+)** | Runs full Android Wear OS — Google Maps already has a native on-watch navigation app. |
| **Apple Watch (watchOS)** | Closed iOS ecosystem; incompatible with Android `NotificationListenerService` and Gadgetbridge. |
| **Garmin / Polar** | Proprietary notification/companion protocols not targeted by Gadgetbridge Huami intents. |

---

## 7. Switching Apps: Steps, Drawbacks & Data-Loss Warnings

### Do You Even Need to Switch Your Primary App?
- **No, if you just want `1-Line`, `ASCII`, or `Bold` turn notifications:** Keep using your current app (**Zepp Life**, **Zepp**, **Mi Fitness**, **Huawei Health**, **Honor Health**, or **Gadgetbridge**) and simply enable notifications for **Wrist Navigator**. **Zero data loss, zero re-pairing.**
- **Yes, only if you want:**
  - **Mi Band 5 Pixel Tiles (`.ft`) + Auto-Mute + Night Mode Override** → switch from **Zepp Life** to **Gadgetbridge**.
  - **Mi Band 7 Zepp OS Mini-App *(Untested)*** → switch from **Zepp Life / Gadgetbridge** to the **Amazfit Zepp App**.

---

### A. Switching Zepp Life / Mi Fitness → Gadgetbridge (Mi Band 4–10+)

#### Data-Loss & Drawbacks
- **Unsynced daily stats on the band:** Unpairing or factory-resetting wipes *today's* unsynced steps/PAI on the band. **Always sync in Zepp Life / Mi Fitness first** so your history is saved in the cloud.
- **No Xiaomi/Zepp cloud sync:** Gadgetbridge stores health data locally on your phone (offline/privacy-first) and does not upload to Zepp Life or Mi Fitness.
- **Zepp Life overwrites `.ft` fonts (Mi Band 5):** If you open Zepp Life later with Bluetooth on, it will reflash the stock font over `MiBand5_Tiles_v7.ft`.
- **No Huami Auto-Mute on Band 8/9/10+:** Band 8/9/10+ work in Gadgetbridge for notifications, but Huami Intent API features (Auto-Mute & Night Mode Override) only work on Band 4/5/6/7.

#### Step-by-Step
1. Open **Zepp Life / Mi Fitness** and let it **sync completely** so no workout/step data is lost.
2. Get your **BLE Auth Key**:
   - Mi Band 4/5/6/7: use [XiaomiKey](https://xiaomikey.mmk.pw/) or the [Gadgetbridge Huami Guide](https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/).
   - Mi Band 8/9/10+: extract `encryptKey` from Mi Fitness (see [Gadgetbridge Xiaomi Docs](https://gadgetbridge.org/gadgets/wearables/xiaomi/)).
3. Unpair (or force-stop/disable Bluetooth access for) Zepp Life / Mi Fitness so two apps don't fight over the band.
4. Pair your band in **Gadgetbridge** with the Auth Key, allowlist **Wrist Navigator** (`com.deeptanil.mibandnavigator`), and *(for Band 4/5/6)* enable **Gadgetbridge → Developer options → Intent API → Allow 3rd party apps** and restart Gadgetbridge.

---

### B. Switching Mi Band 7 (Zepp Life / Gadgetbridge) → Amazfit Zepp App *(for Mini-App — Untested)*

#### Data-Loss & Drawbacks
- **On-band daily stats reset:** Unpairing from Zepp Life resets active daily counters on the band (historical cloud data stays on your Huami/Zepp account if you sign in with the same account).
- **Lose Mi Band 7 watchface store:** The Amazfit Zepp app only serves Amazfit Band 7 watchfaces, which may fail to install or scale awkwardly on Mi Band 7.
- **Lose official Xiaomi firmware updates** for Mi Band 7.
- **Lose Gadgetbridge features:** No Auto-Mute or Night Mode Override.
- **Finicky setup & higher watch battery drain:** Requires pairing masked as an Amazfit Band 7 (sometimes needing specific Zepp APK versions), manually opening **Navigator** on the watch before riding, and higher battery drain from `1.5s` BLE polling + screen-awake.

#### Step-by-Step
1. Sync your Mi Band 7 in **Zepp Life** first, then unpair it.
2. Pair it in the **Amazfit Zepp app** (masked as an *Amazfit Band 7*).
3. Enable **Developer Mode** in Zepp and sideload [`zepp-os-app/`](../zepp-os-app/README.md) via `zeus preview`.
4. In **Wrist Navigator → Settings**, pick **Mi Band 7**, turn ON **Zepp OS Mini-App Bridge (Untested)**, select **Mini-App** in Arrow Mode, and open **Navigator** on your band before starting Maps.
