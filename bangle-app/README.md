# Wrist Navigator — Bangle.js Watch App (Untested)

> **Status: UNTESTED** — Built for **Bangle.js 1 (`240×240`)** and **Bangle.js 2 (`176×176`)** over **Gadgetbridge** without physical hardware on hand.

## How It Works
- Needs **no localhost HTTP server** — listens directly to Gadgetbridge navigation events (`GB({t:"nav", ...})`) and draws full-color vector arrows, roundabout rings with exit numbers, distance, and ETA dynamically scaled to `g.getWidth()` × `g.getHeight()`.

## Install
1. Connect your Bangle.js to the [Espruino Web IDE](https://www.espruino.com/ide/) via Web Bluetooth.
2. Upload `wristnav.app.js` to Storage as `wristnav.app.js` (and `metadata.json` if adding to a custom App Loader).
3. In **Wrist Navigator → Settings → Band / Watch Model**, select **Bangle.js** (or **Auto-Detect**), and ensure **Gadgetbridge → Developer options → Intent API → Allow 3rd party apps** is enabled.
4. Open **Wrist Navigator** on your Bangle.js and start Google Maps!
