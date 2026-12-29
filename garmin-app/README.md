# Wrist Navigator — Garmin Connect IQ Companion (Untested)

> **Status: Untested Prototype.** Built from the Garmin Connect IQ Monkey C SDK specification for budget/older Garmin watches that lack built-in maps (e.g., Forerunner 55, Instinct 2, Venu Sq, Vivoactive 4).

## How to Build
1. Install the [Garmin Connect IQ SDK](https://developer.garmin.com/connect-iq/sdk/) and VS Code Monkey C extension.
2. Open `garmin-app/` and build `WristNavApp.prg` for your target product ID in `manifest.xml`.
3. Sideload the `.prg` onto your watch (`GARMIN/APPS/`) or use standard **1-Line / ASCII** notification mirroring via Garmin Connect without compiling anything.
