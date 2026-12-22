# MiBand Navigator — Setup & Feature Guide

## 1. Quick Setup (Gadgetbridge or Zepp)
1. **Install the signed APK** from [GitHub Releases](https://github.com/Deeptanil/MiBandNavigator/releases).
   - If **Google Play Protect** blocks it (new personal signing key), tap **More details → Install anyway**, or temporarily toggle off *Scan apps with Play Protect* in Play Store → Play Protect → Settings, install, and turn it back on.
2. **Grant Permissions** in MiBand Navigator:
   - **Notification Access** (reads active Google Maps notifications)
   - **Nearby Devices** (detects connected Mi Band)
   - **Post Notifications** (relays formatted alerts)
3. **Allowlist `com.deeptanil.mibandnavigator`** in **Gadgetbridge** (recommended) or **Zepp Life / Zepp → App Alerts**.
4. **Disable Battery Optimization** for both **MiBand Navigator** and **Gadgetbridge / Zepp** so Android doesn't kill them in the background.

---

## 2. Reducing or Silencing Band Vibration
- **Built-in Anti-Spam:** By default, alerts only fire on maneuver/road changes and at `500m`, `200m`, `50m`, and `NOW` (with `25m` hysteresis and a `4s` cooldown).
- **Live Distance Updates (Settings):** Turn **ON** for silent distance refreshes between turns; keep **OFF** if your Gadgetbridge build buzzes on every update.
- **No Vibration at All:** Turn **OFF** *Vibration on turn change* in MiBand Navigator **Settings**, and in **Gadgetbridge → Mi Band 5 → Notification settings**, set vibration for **MiBand Navigator** to **None**.

---

## 3. Bold Block Arrows (Custom `.ft` Font — Mi Band 5 Only)
Stock Mi Band 5 firmware renders boxes (`□`) for Unicode blocks. To use **Bold Block Arrows**:
1. Download [`fonts/Mili_cinco_zh.ft`](../fonts/Mili_cinco_zh.ft) onto your phone.
2. Open **Gadgetbridge → Mi Band 5 → Flash `.ft` / Firmware** (or open the `.ft` file with Gadgetbridge) and wait for the band to reboot.
3. Enable **Bold Block Arrows (Custom Font)** in MiBand Navigator **Settings**.

**Precautions:**
- **Mi Band 5 only:** Never flash `Mili_cinco_zh.ft` onto a Mi Band 4, 6, 7, or 8.
- **Always test first:** Send a test alert from the home screen before riding. If you see boxes (`□`), switch back to **4-Line ASCII**.

---

## 4. In-App Auto-Updates
- MiBand Navigator checks GitHub Releases every time you open the app (and via **Settings → Check for Updates**).
- Downloaded APKs are cached per build (`cacheDir/updates/`) so you never re-download the same update twice, and are automatically deleted once the new version is installed and opened.
