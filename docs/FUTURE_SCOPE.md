# Future Scope — Tile-Like & Vector Arrow Compatibility

This document outlines how **pixel-art ("Tiles")** or **native vector/bitmap arrows** could be brought to every watch in Wrist Navigator's compatibility list in the future.

---

## Summary by Watch Family

| Watch / Family | Can It Use `.ft` Tiles? | Best Future Path for Tile-Like / Graphic Arrows | Feasibility |
| :--- | :--- | :--- | :--- |
| **Mi Band 5** | **Yes (Implemented)** | Already running `96×96` (4×4) CJK `.ft` Tiles (`MiBand5_Tiles_v7.ft`). | **Done** |
| **Amazfit Band 5** | Likely | Same Huami hardware/font format as Mi Band 5; adapt/test `.ft`. | **High** |
| **Mi Band 4** | Yes (Tight) | `MiBand4_Tiles_3x3_UNTESTED.ft` in `fonts/mi-band-4/` needs real-device testing & 3×3 layout tuning. | **High** |
| **Mi Band 6** | Yes | Needs a verified Band 6 `.ft` base + 4×4 or 5×5 tile mapping (`152×486` fits cleanly). | **Medium–High** |
| **Mi Band 7** *(on Zepp App)* & **Amazfit Zepp OS** | No (Zepp OS) | Native **Zepp OS Mini-App** (`zepp-os-app/`, already prototyped) + direct Gadgetbridge BLE bridge in future. | **High** *(if on Zepp App)* / **Medium** *(Gadgetbridge BLE)* |
| **Pebble (`Time / Round / 2 / Time 2`)** | No | **Prototyped (`pebble-app/`, Untested):** Pebble C + PebbleKit JS watchapp drawing crisp vector arrows via `127.0.0.1:47892`. | **Done (Untested)** |
| **Bangle.js** | No | **Prototyped (`bangle-app/`, Untested):** Espruino JS receiver listening to Gadgetbridge `GB({t:"nav"})` events and drawing full-color vector arrows. | **Done (Untested)** |
| **PineTime (`InfiniTime`)** | No | Custom BLE navigation service / firmware PR in InfiniTime rendering bitmap arrows. | **Medium–High** |
| **Huawei Watch Fit 2 / Band / GT & Honor** | No (HarmonyOS) | **Prototyped (`Image` mode, Untested):** `BigPictureStyle` `256×256` vector bitmap notifications + HarmonyOS Lite Wearable app via Huawei Wear Engine SDK. | **Medium (Image Untested)** |
| **Mi Band 8 / 9 / Pro & Redmi Watch** | No (Protobuf/Vela) | Locked firmware/protocol; only possible if Xiaomi opens third-party Vela watch-app sideloading or via risky firmware resource mods. | **Low** |
| **Fossil Hybrid HR** | No | E-ink notification-only on stock firmware (custom bitmap alerts only via modded firmware/Gadgetbridge). | **Low** |
| **Mi Band 3 & Amazfit Neo** | No | `128×80` monochrome / segment LCD hardware cannot render multi-tile graphics (`1-Line` is the hardware limit). | **Not Possible** |

---

## Detailed Notes

### 1. Huami `.ft` Family (Mi Band 4, Mi Band 5, Mi Band 6, Amazfit Band 5)
- **Why it works:** Notification text reads CJK glyphs (`U+4E00..U+9FFF`) from the flashable `.ft` font file, letting us stitch `24×24` or `32×32` puzzle-piece tiles into sharp arrows.
- **Next steps:** Test `MiBand4_Tiles_3x3_UNTESTED.ft` on a physical Mi Band 4 and build/verify a Mi Band 6 `.ft` file from a clean `1.0.x` stock dump.

### 2. Zepp OS Family (Mi Band 7, Amazfit Band 7, GTS / GTR / Bip 5 / Balance / Active / T-Rex 2)
- **Current prototype:** `zepp-os-app/` uses `hmUI.widget.CANVAS` + `AppSideService` polling `127.0.0.1:47892` to draw full-color vector arrows.
- **Future improvements:**
  - Add a **direct Gadgetbridge BLE bridge** so Mi Band 7 users don't have to switch from Zepp Life/Gadgetbridge to the Amazfit Zepp app.
  - Auto-wake or persistent-widget improvements so incoming messages don't cover the navigation screen.

### 3. Open-Source / Developer-Friendly Watches (Pebble, PineTime, Bangle.js)
- These three platforms have **open SDKs and native Gadgetbridge data channels**, making them the easiest non-Mi-Band targets for real graphic arrows:
  - **Bangle.js:** A ~100-line `.app.js` script can receive structured turn JSON via Gadgetbridge intents and draw full-color arrows.
  - **Pebble:** A lightweight C watchapp can receive AppMessage tuples with direction + distance + exit number.
  - **PineTime (InfiniTime):** Already supports Gadgetbridge weather/music protocols; a similar BLE navigation screen could render crisp monochrome icons.

### 4. Closed Ecosystems (Mi Band 8/9/Pro, Redmi, Huawei, Honor)
- These devices neither read `.ft` bitmap fonts nor allow open third-party BLE watchapps without vendor approval. Scaled **5-Line / 6-Line `Bold` and `ASCII`** notifications remain the cleanest, safest experience for them.
