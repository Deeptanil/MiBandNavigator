# Wrist Navigator — Help, Troubleshooting & How It Works

Everything you need to know about how **Wrist Navigator** (formerly *MiBand Navigator*) works, how to configure it, and how to fix common issues.

---

## 1. How It Works Under the Hood

```
Navigation App (Google Maps, Waze, OsmAnd, Mappls, etc.)
   │  Posts Android navigation notification
   ▼
NavigationService (NotificationListenerService)
   ├─ MapsPackageMatcher: Locks onto the first active navigation app
   ├─ NavigationParser: Extracts maneuver, distance (m), exit #, ETA, road name
   ├─ NavigationUpdatePolicy: Anti-spam thresholds (500m / 200m / 50m / NOW) + hysteresis
   ├─ ArrowArt: Formats title, 1-Line / ASCII / Bold / 4×4 Pixel Tiles, & centered footer
   └─ NotificationHelper: Posts on nav_channel (CATEGORY_NAVIGATION)
   │
   ▼
Gadgetbridge (Intent API: Auto-Mute 0x/1x/3x/4x + Night Mode off/restore)
   │
   ▼
Mi Band
```

### Key Behaviors
- **First-App Lock:** If two navigation apps run at the same time, MiBand Navigator locks onto the first active app until its navigation notification is dismissed.
- **Anti-Spam Filtering:** Instead of buzzing every 1-second GPS tick, alerts fire on maneuver/road changes or threshold crossings (`500m`, `200m`, `50m`, `NOW`) with `25m` hysteresis and a `4s` cooldown.
- **Keep Display Awake (6s):** Optional silent re-send every 6 seconds so the band screen stays lit while riding.
- **Custom CJK Pixel Tiles (`MiBand5_Tiles_v7.ft`):** Mi Band 5 renders built-in symbols (`■`, `▲`, `⑴⑵⑶`) from internal firmware, but reads CJK (`U+4E00..U+9FFF`) from the `.ft` file. `MiBand5_Tiles_v7.ft` maps `24×24` pixel-art tiles into 215 clean CJK slots to draw **96×96 px (4×4)** arrows, roundabout exit digits (`1–8`), overpass flyovers, and off-ramps.

---

## 2. Display Modes & Layout FAQ

### Which Arrow Mode should I use?
- **1-Line:** Ultra-compact single-line ASCII (`<--`, `-->`, `^|`). Works on every watch.
- **ASCII:** 3–4 line pure ASCII arrows. Works on every watch with stock firmware.
- **Bold:** Block/triangle arrows (`█ ◢ ◣ ◤ ◥`). Works natively on Mi Band 5 `1.0.2.78` stock firmware and most Mi Band 4/5/6/7 watches.
- **Tiles (Mi Band 5):** 4×4 (`96×96 px`) pixel-art icons. Requires flashing [`fonts/mi-band-5/MiBand5_Tiles_v7.ft`](../fonts/mi-band-5/MiBand5_Tiles_v7.ft) via Gadgetbridge.

### Why do I see Chinese characters (`一丁...`) or `□` boxes in Tiles mode?
- **Chinese characters:** You selected **Tiles** in the app, but haven't flashed `MiBand5_Tiles_v7.ft` to the watch yet (the watch is rendering normal CJK characters). Flash `MiBand5_Tiles_v7.ft` in Gadgetbridge, or switch Arrow Mode to **ASCII** / **Bold**.
- **`□` / `?` boxes:** Your band's current font doesn't contain those characters. Switch to **ASCII** (works on every firmware).

### Why does the spacing below the arrow change when I toggle Road Name or ETA?
- When **both** **Show ETA** and **Show Road Name** are ON, the blank line between the 4×4 arrow and distance is removed so everything fits on the Mi Band 5 screen without scrolling.
- When either **Show Road Name** or **Show ETA** is OFF, the blank line below the arrow is kept, and the hidden line is replaced with a blank line so the vertical layout stays consistent.

### Roundabout exits show the wrong left/right direction
- Google Maps sometimes omits whether an exit is left or right (especially Exit 1 or Exit 3).
- Go to **Settings → TRAFFIC SIDE → Roundabout Exit Direction** and choose **Left-Hand (IN/UK)** or **Right-Hand (US/EU)** to match your country.

---

## 3. Vibration, Auto-Mute & Night Mode FAQ

### Auto-Mute or Night Mode Override isn't working
1. Open **Gadgetbridge → Menu → Settings → Developer options → Intent API**.
2. Enable **Allow 3rd party apps to change settings**.
3. **Force-close and reopen Gadgetbridge** (the setting only takes effect after a full restart).
4. Make sure **Nearby Devices** permission is granted to MiBand Navigator so it can read your connected band's MAC address.
5. Note: Gadgetbridge's Intent API for `huami_vibration_count_app_alerts` and `night_mode` works on Huami/Zepp Life bands (Mi Band 4/5/6, Amazfit Band 5) — **not** Mi Band 7 (Zepp OS) or Mi Band 8/9 (Mi Fitness).

### How does Tiered Vibration work?
When **Auto-Mute Band (Gadgetbridge)** is ON:
- **0x (Silent):** `500m`, Live Distance ticks, and Keep Display Awake (`6s`) refreshes.
- **1x (Light):** Far turn changes and `200m` alerts.
- **3x (Strong):** Urgent close alerts (`<= 50m`, `NOW`, `ARRIVE`).
- **4x (Distinct):** Non-navigation notifications (e.g. WhatsApp/SMS) briefly unmute for 4 pulses so you can tell messages apart from turns without looking.

### Can the app set my band's brightness to 100% while navigating?
- **No** — Gadgetbridge does not expose a brightness-level setting over BLE/Intent API for Mi Band 5. Brightness levels (1–5) can only be changed on the band itself (`More → Settings → Brightness`).
- **Workaround:** Enable **Disable Night Mode on Trip** in **Settings → ALERTS & BAND**. It forces band Night Mode `off` when navigation starts and restores your **Scheduled** or **Sunset** setting when navigation ends (keeping your existing Gadgetbridge schedule times intact).

---

## 4. Setup, Permissions & Play Protect FAQ

### How do I pair my Mi Band with Gadgetbridge?
1. Temporarily pair with **Zepp Life** so the band registers with your account.
2. Fetch your BLE Auth Key using [XiaomiKey](https://xiaomikey.mmk.pw/) or the [Gadgetbridge Server Pairing Guide](https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/).
3. Uninstall/force-stop Zepp Life, open Gadgetbridge, discover your band, and enter the Auth Key.
4. Allowlist **MiBand Navigator** (`com.deeptanil.mibandnavigator`) under **Gadgetbridge → Settings → Notifications → Applications list**.

### Google Play Protect warns "Unrecognized app / developer"
- This is normal for sideloaded APKs signed with a personal keystore that also use `REQUEST_INSTALL_PACKAGES` (for the in-app updater).
- Tap **More details → Install anyway** (and **Send app for scan** if prompted — once Google's scanner clears your certificate, future updates signed with the same key usually stop warning).

### Why did Zepp Life / Zepp overwrite my Mi Band 5 Pixel Tiles font?
- The official **Zepp Life / Zepp** app checks your band's font version against the stock firmware font whenever it connects and automatically reflashes the stock font if it sees a custom `.ft` file.
- **Fix:** Use **Gadgetbridge** as your daily companion app (it never overwrites custom `.ft` fonts), or keep Bluetooth off when opening Zepp Life just to view history.

### Why are Auto-Mute, Night Mode, or Tiles hidden in Settings?
- **Wrist Navigator** adapts **Settings** to the watch you selected (or auto-detected):
  - **Tiles (`.ft`)** is hidden on watches that don't support `.ft` fonts (Mi Band 7/8/9, Huawei, Honor, Redmi, Pebble, etc.).
  - **Auto-Mute** and **Disable Night Mode** are hidden on watches that don't support Huami Gadgetbridge intents.
  - **Zepp OS Mini-App Bridge** only appears on Zepp OS watches (`Mi Band 7`, `Amazfit Band 7`, `Amazfit GTS/GTR`).

### My watch isn't listed — can I still use it?
- Yes! In **Settings → Band / Watch Model**, select **Other Watch (Skip BT Check)** and make sure your watch's companion app (or Gadgetbridge) forwards **Wrist Navigator** notifications.

### Why are Wrist Navigator notifications in Android's Silent / Minimized section?
- Wrist Navigator intentionally posts on a **Silent / Minimized** (`IMPORTANCE_MIN`) channel so your phone's status bar and lock screen aren't cluttered while riding.
- Companion apps like Gadgetbridge still receive and forward them normally — just make sure **Ignore min-priority notifications** is turned **OFF** in Gadgetbridge's notification settings if alerts stop appearing on your watch.

### My patched Google Maps isn't detected
- MiBand Navigator detects `com.google.android.apps.maps`, any `.apps.maps` suffix variant, Waze, OsmAnd, Organic Maps, Mappls/MapmyIndia, HERE WeGo, Sygic, TomTom, Magic Earth, and any app posting `CATEGORY_NAVIGATION` ongoing notifications.
- Make sure **Notification Access** is granted and **Battery Optimization** is set to **Unrestricted** for both MiBand Navigator and Gadgetbridge.

---

## 5. Flashing Custom `.ft` Fonts & Recovery

### Safe Flashing Checklist
- **Mi Band 5 only:** Flash [`fonts/mi-band-5/MiBand5_Tiles_v7.ft`](../fonts/mi-band-5/MiBand5_Tiles_v7.ft). Never flash a Mi Band 5 `.ft` onto a Mi Band 6/7/8/9.
- **Keep the band on its charger** while flashing (`~1–2 min` transfer over BLE) so it doesn't disconnect mid-write.
- **How to download from GitHub:** Open the `.ft` file on GitHub → tap `•••` → **Download** (or **Raw**) and verify the file size is `~1.81 MB` (not a few KB HTML page).

### Stuck on "Connect to Mi Fit / Zepp Life to update"?
This happens if a `.ft` transfer drops partway or fails verification. Your band is **not** bricked:
1. **Force-stop Gadgetbridge** (Android Settings → Apps → Gadgetbridge → Force stop).
2. **Reboot your phone** (clears stuck BLE GATT handles) and keep the band on its **charger**.
3. Open **Zepp Life** (same account). If it doesn't connect automatically, **Forget** the band in Android Bluetooth settings, **Unpair** it inside Zepp Life, and tap **+ Add device → Band** — Zepp Life will reconnect and restore the stock font/resources.
4. Once restored, reconnect Gadgetbridge (re-fetch the Auth Key from [XiaomiKey](https://xiaomikey.mmk.pw/) if Zepp Life re-paired) and re-flash `MiBand5_Tiles_v7.ft`.

---

## 6. In-App Updates FAQ

- MiBand Navigator checks GitHub Releases automatically on launch and when tapping **Check** under **Settings → APP UPDATES**.
- When a new version is found, any older cached APK is deleted immediately and the newer APK downloads in the background.
- Once cached, tap **Install Now** (remember to allow *Install unknown apps* for MiBand Navigator if Android prompts).
- After updating, the new version automatically deletes the cached APK on startup.
