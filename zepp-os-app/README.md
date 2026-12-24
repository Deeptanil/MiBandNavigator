# MiBandNavigator — Zepp OS Mini-App (Untested)

> **Status: UNTESTED** — Built from Zepp OS 1.0/2.0 SDK APIs (`@zeppos/zml`, `hmUI.widget.CANVAS`, `AppSideService`) without physical Mi Band 7 / Amazfit hardware on hand.

## Supported Targets
- **Mi Band 7** (`192×490`, requires pairing with the **Amazfit Zepp app** masked as an Amazfit Band 7)
- **Amazfit Band 7** (`198×368`)
- **Amazfit GTS 3 / GTS 4 / GTS 4 Mini / GTR 3 / GTR 4**
- **Amazfit Bip 5 / Balance / Active / T-Rex 2** (and other Zepp OS watches with responsive layout)

## How It Works
1. In **MiBandNavigator** on Android, go to **Settings → Display Style** and enable **Zepp OS Mini-App Bridge (Untested)** (only shown/active when using a Band 7 / Amazfit profile; completely disabled and zero-overhead on Mi Band 5).
2. When navigation starts, MiBandNavigator starts a lightweight localhost-only HTTP server on `http://127.0.0.1:47892/nav` and shuts it down immediately when navigation ends.
3. Open **Navigator** on your watch. `AppSideService` polls `http://127.0.0.1:47892/nav` over localhost (1.5s while navigating, 4s while waiting) and sends updates over Zepp's built-in BLE bridge.
4. `page/index.js` draws responsive vector arrows on `hmUI.widget.CANVAS` sized dynamically to your watch's screen dimensions so nothing gets cut off.

## Build & Sideload
1. Install [Zeus CLI](https://docs.zepp.com/docs/guides/tools/cli/) (`npm i -g @zeppos/zeus-cli`).
2. Inside `zepp-os-app/`, install `@zeppos/zml`:
   ```bash
   npm init -y
   npm install @zeppos/zml
   ```
3. Build or preview:
   ```bash
   zeus build
   zeus preview
   ```
4. Enable **Developer Mode** in the **Amazfit Zepp app** and scan the QR code from `zeus preview` (or sideload the built `.zab`/`.bin`).

## Battery Impact & Limitations
- **Phone battery:** Negligible — the localhost server only runs while navigation is active and stops immediately when navigation ends. Completely off on Mi Band 5.
- **Watch battery:** Keeping the watch screen awake + polling BLE every 1.5s uses noticeably more watch battery than passive notification popups (expect higher drain on long rides).
- **Manual launch:** Unlike Mi Band 5 notifications (which auto-popup), you must open the **Navigator** mini-app on the watch before riding. Incoming calls/messages may cover it.
- **Cleartext localhost:** Some Android/Zepp app versions may restrict cleartext `http://127.0.0.1` inside `AppSideService` `fetch()`.
