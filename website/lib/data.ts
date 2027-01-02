export const SITE_URL = "https://wristnav.deeptanil.in";
export const ALT_SITE_URL = "https://wristnavigator.deeptanil.in";
export const GITHUB_URL = "https://github.com/Deeptanil/WristNavigator";
export const RELEASES_URL = "https://github.com/Deeptanil/WristNavigator/releases/latest";
export const APK_DOWNLOAD_URL = "https://github.com/Deeptanil/WristNavigator/releases/latest/download/app-release.apk";
export const MIBAND5_FONT_URL = "https://github.com/Deeptanil/WristNavigator/releases/latest/download/MiBand5_Tiles_v7.ft";
export const MIBAND4_FONT_URL = "https://github.com/Deeptanil/WristNavigator/releases/latest/download/MiBand4_Tiles_3x3_UNTESTED.ft";
export const ZEPPOS_ZAB_URL = "https://github.com/Deeptanil/WristNavigator/releases/latest/download/zepp-os-miniapp-untested.zab";
export const APP_VERSION = "1.24.4";

export type WatchTier = "Full" | "High" | "Good" | "Basic";

export interface WatchEntry {
  name: string;
  brand: string;
  tier: WatchTier;
  tested: boolean;
  screen: string;
  modes: string[];
  companionApp: string;
  autoMute: string;
  customOption: string;
  notes: string;
}

export const WATCH_MATRIX: WatchEntry[] = [
  {
    name: "Xiaomi Mi Band 5",
    brand: "Xiaomi / Mi Band",
    tier: "Full",
    tested: true,
    screen: "126×294 AMOLED",
    modes: ["1-Line", "Classic (ASCII)", "Solid Arrow", "Pixel Tiles (96×96)"],
    companionApp: "Gadgetbridge (recommended) or Zepp Life",
    autoMute: "Yes (Huami Intent API)",
    customOption: "MiBand5_Tiles_v7.ft",
    notes: "Reference hardware. Supports 4×4 Pixel Tiles, roundabout exit digits (1–8), Auto-Mute, Night Mode override, and tiered turn escalation.",
  },
  {
    name: "Amazfit Band 5",
    brand: "Amazfit",
    tier: "High",
    tested: false,
    screen: "126×294 AMOLED",
    modes: ["1-Line", "Classic (ASCII)", "Solid Arrow", "Pixel Tiles"],
    companionApp: "Gadgetbridge or Zepp",
    autoMute: "Yes (Huami Intent API)",
    customOption: "Same Huami font family (untested)",
    notes: "Same hardware family as Mi Band 5; auto-detected as Band 4/5 with Auto-Mute & Night Mode support.",
  },
  {
    name: "Xiaomi Mi Band 6",
    brand: "Xiaomi / Mi Band",
    tier: "High",
    tested: false,
    screen: "152×486 AMOLED",
    modes: ["1-Line", "5-Line Classic", "5-Line Solid Arrow"],
    companionApp: "Gadgetbridge or Zepp Life",
    autoMute: "Yes (Huami Intent API)",
    customOption: "Untested .ft in fonts/mi-band-6/",
    notes: "Auto-scaled 5-line layout with wider centering (13-char road names) and extra vertical spacing without scrolling.",
  },
  {
    name: "Xiaomi Mi Band 4",
    brand: "Xiaomi / Mi Band",
    tier: "High",
    tested: false,
    screen: "120×240 AMOLED",
    modes: ["1-Line", "4-Line Classic", "4-Line Solid Arrow"],
    companionApp: "Gadgetbridge or Zepp Life",
    autoMute: "Yes (Huami Intent API)",
    customOption: "MiBand4_Tiles_3x3_UNTESTED.ft",
    notes: "Compact 4-line layout with Huami Auto-Mute & Night Mode. Do not flash the Mi Band 5 .ft file onto Band 4.",
  },
  {
    name: "Xiaomi Mi Band 7",
    brand: "Xiaomi / Mi Band",
    tier: "Good",
    tested: false,
    screen: "192×490 AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow", "Zepp OS Mini-App"],
    companionApp: "Gadgetbridge / Zepp Life (or Amazfit Zepp for Mini-App)",
    autoMute: "Via Gadgetbridge",
    customOption: "zepp-os-miniapp-untested.zab",
    notes: "Runs Zepp OS (no .ft files). Automatically scales to 6-line Bold/ASCII arrows, or uses the Zepp OS Mini-App when paired with Amazfit Zepp.",
  },
  {
    name: "Amazfit Band 7",
    brand: "Amazfit",
    tier: "Good",
    tested: false,
    screen: "198×368 AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow", "Zepp OS Mini-App"],
    companionApp: "Amazfit Zepp or Gadgetbridge",
    autoMute: "No (Zepp App)",
    customOption: "zepp-os-miniapp-untested.zab",
    notes: "Works out of the box with 6-line notifications or full vector arrows via the Zepp OS Mini-App.",
  },
  {
    name: "Amazfit GTS / GTR / Bip 5 / Balance / Active / T-Rex 2",
    brand: "Amazfit",
    tier: "Good",
    tested: false,
    screen: "368×448 to 480×480",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow", "Zepp OS Mini-App"],
    companionApp: "Amazfit Zepp",
    autoMute: "No",
    customOption: "zepp-os-miniapp-untested.zab",
    notes: "Responsive Zepp OS Mini-App dynamically computes safe insets for both square and round screens so nothing gets cut off.",
  },
  {
    name: "Xiaomi Smart Band 8 / 9 / 10+",
    brand: "Xiaomi / Mi Band",
    tier: "Good",
    tested: false,
    screen: "192×490+ AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow"],
    companionApp: "Mi Fitness or Gadgetbridge",
    autoMute: "No (Xiaomi Protobuf)",
    customOption: "None",
    notes: "Uses standard ASCII spaces and scaled 6-line arrows. Huami-only Auto-Mute toggles are hidden automatically.",
  },
  {
    name: "Xiaomi Smart Band 7 / 8 / 9 Pro",
    brand: "Xiaomi / Mi Band",
    tier: "Good",
    tested: false,
    screen: "280×456+ Wide",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow"],
    companionApp: "Mi Fitness or Gadgetbridge",
    autoMute: "No",
    customOption: "None",
    notes: "Wide rectangular AMOLED profile with generous horizontal centering and 1-line lane guidance.",
  },
  {
    name: "Huawei Watch Fit 2",
    brand: "Huawei & Honor",
    tier: "Good",
    tested: false,
    screen: "336×480 AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow", "Image Alerts"],
    companionApp: "Gadgetbridge or Huawei Health",
    autoMute: "No (HarmonyOS)",
    customOption: "256×256 Image Notification",
    notes: "Supports 6-line arrows, experimental 256×256 vector image notifications, and Gadgetbridge NAVIGATION_INFO.",
  },
  {
    name: "Huawei Band 6/7/8/9 & Watch GT",
    brand: "Huawei & Honor",
    tier: "Good",
    tested: false,
    screen: "194×368+ AMOLED",
    modes: ["1-Line", "5-Line Classic", "5-Line Solid Arrow", "Image Alerts"],
    companionApp: "Gadgetbridge or Huawei Health",
    autoMute: "No (HarmonyOS)",
    customOption: "256×256 Image Notification",
    notes: "Scaled 5-line layout with HarmonyOS-safe spacing and optional notification picture arrows.",
  },
  {
    name: "Honor Band / Honor Watch",
    brand: "Huawei & Honor",
    tier: "Good",
    tested: false,
    screen: "194×368+ AMOLED",
    modes: ["1-Line", "5-Line Classic", "5-Line Solid Arrow", "Image Alerts"],
    companionApp: "Honor Health or Gadgetbridge",
    autoMute: "No",
    customOption: "256×256 Image Notification",
    notes: "Clean 5-line turn layout with automatic road name truncation for riding glanceability.",
  },
  {
    name: "Redmi Watch 2/3/4 & Xiaomi Watch S1/S3",
    brand: "Xiaomi / Mi Band",
    tier: "Good",
    tested: false,
    screen: "320×380+ AMOLED",
    modes: ["1-Line", "6-Line Classic", "Image Alerts"],
    companionApp: "Mi Fitness or Gadgetbridge",
    autoMute: "No",
    customOption: "256×256 Image Notification",
    notes: "Replaces tabs/ideographic spaces with standard spaces so Redmi watches never render asterisks or boxes.",
  },
  {
    name: "Pebble (Classic / Time / Round / 2 / Time 2)",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "144×168 / 180×180 / 200×228",
    modes: ["1-Line", "Classic (Pure ASCII)", "Pebble Watchapp"],
    companionApp: "Gadgetbridge or Rebble",
    autoMute: "No",
    customOption: "pebble-app-untested.zip",
    notes: "Automatically strips Unicode Bold blocks and ideographic spaces so Pebble never shows □ boxes.",
  },
  {
    name: "PineTime (InfiniTime)",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "240×240 IPS",
    modes: ["1-Line", "5-Line Classic (Pure ASCII)", "Direct BLE / Nav Broadcast"],
    companionApp: "Gadgetbridge or Direct BLE",
    autoMute: "No",
    customOption: "96-byte payload cap",
    notes: "Automatically caps UTF-8 payload <= 96 bytes for InfiniTime's notification buffer and emits Gadgetbridge NAVIGATION_INFO.",
  },
  {
    name: "Bangle.js",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "176×176 LCD",
    modes: ["1-Line", "4-Line Classic", "Bangle.js Watchapp"],
    companionApp: "Gadgetbridge or Direct BLE",
    autoMute: "No",
    customOption: "bangle-app-untested.zip",
    notes: "Includes Espruino watchapp prototype and optional direct BLE connection without Gadgetbridge.",
  },
  {
    name: "Fossil Hybrid HR",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "240×240 E-Ink",
    modes: ["1-Line", "4-Line Classic"],
    companionApp: "Gadgetbridge",
    autoMute: "No",
    customOption: "Gadgetbridge NAVIGATION_INFO",
    notes: "Monochrome e-ink profile with pure ASCII spacing.",
  },
  {
    name: "Fitbit Versa / Sense / Charge / Inspire / Luxe",
    brand: "Fitbit & Others",
    tier: "Basic",
    tested: false,
    screen: "Tracker / 336×336",
    modes: ["1-Line (Trackers)", "Classic (Versa/Sense)"],
    companionApp: "Fitbit Android App",
    autoMute: "No",
    customOption: "None",
    notes: "Charge 3–5, Inspire 2–3, and Luxe lock to 1-Line (<--, -->, ^|) for narrow screens. (Charge 6, Versa 4 & Sense 2 have Google Maps built in.)",
  },
  {
    name: "CMF Watch Pro (Nothing)",
    brand: "Fitbit & Others",
    tier: "Good",
    tested: false,
    screen: "410×502 AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow"],
    companionApp: "CMF Watch App",
    autoMute: "No",
    customOption: "None",
    notes: "Large AMOLED profile with 6-line centered arrows and hazard alerts.",
  },
  {
    name: "Samsung Galaxy Watch 3 / Active 2 (Tizen)",
    brand: "Fitbit & Others",
    tier: "Good",
    tested: false,
    screen: "360×360 Circular",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow", "Image Alerts"],
    companionApp: "Galaxy Wearable",
    autoMute: "No",
    customOption: "256×256 Image Notification",
    notes: "Brings turn-by-turn Google Maps & Waze alerts to older Tizen Galaxy Watches.",
  },
  {
    name: "Garmin (Forerunner / Instinct / Venu)",
    brand: "Fitbit & Others",
    tier: "Basic",
    tested: false,
    screen: "Various",
    modes: ["1-Line", "Classic", "Connect IQ Prototype"],
    companionApp: "Garmin Connect",
    autoMute: "No",
    customOption: "garmin-app-untested.zip",
    notes: "Notification mirroring plus experimental Connect IQ app bundle.",
  },
  {
    name: "Wear OS (for Waze / OsmAnd / Mappls)",
    brand: "Fitbit & Others",
    tier: "Good",
    tested: false,
    screen: "Circular / Square",
    modes: ["1-Line", "Classic", "Solid Arrow", "Image Alerts", "Wear OS App"],
    companionApp: "Wear OS Companion",
    autoMute: "No",
    customOption: "wear-os-app-untested.zip",
    notes: "Ideal when riding with Waze, OsmAnd, Mappls, or GPX routes on Wear OS.",
  },
  {
    name: "Xiaomi Mi Band 3 & Amazfit Neo",
    brand: "Xiaomi / Mi Band",
    tier: "Basic",
    tested: false,
    screen: "128×80 / Segment LCD",
    modes: ["1-Line only"],
    companionApp: "Gadgetbridge / Zepp",
    autoMute: "Yes (Mi Band 3)",
    customOption: "None",
    notes: "Automatically locked to 1-Line mode so directions fit without overflowing.",
  },
  {
    name: "Other Watches (Universal Mode)",
    brand: "Fitbit & Others",
    tier: "Good",
    tested: false,
    screen: "Custom / Universal",
    modes: ["1-Line", "Classic", "Solid Arrow"],
    companionApp: "Any Watch Companion App",
    autoMute: "No",
    customOption: "Custom Watch Screen Tuner",
    notes: "Skips Bluetooth device name checks and lets you tune line width, road length, and line count for any watch.",
  },
];

export interface FaqItem {
  question: string;
  answer: string;
  category: "Setup" | "Display" | "Vibration" | "Compatibility";
}

export const FAQ_ITEMS: FaqItem[] = [
  {
    category: "Setup",
    question: "How do I install Wrist Navigator if Google Play Protect warns about it?",
    answer:
      "Wrist Navigator is an open-source sideloaded APK signed by the developer rather than distributed on Google Play, so Play Protect may show an 'Unrecognized app' prompt. Tap 'More details' and then 'Install anyway'. All source code is public on GitHub and the app uses zero analytics or cloud tracking.",
  },
  {
    category: "Setup",
    question: "Do I have to uninstall Zepp Life or Mi Fitness to use Wrist Navigator?",
    answer:
      "No for basic notification mirroring: you can allow Wrist Navigator notifications inside Zepp Life, Zepp, Mi Fitness, or Huawei Health. However, for Mi Band 4/5/6/7 Auto-Mute, Tiered Vibration, Night Mode override, and custom .ft Pixel Tiles flashing without overwrites, Gadgetbridge is strongly recommended.",
  },
  {
    category: "Display",
    question: "Which Arrow Mode should I use on my smart band?",
    answer:
      "Use Classic (ASCII) for universal compatibility out of the box, Solid Arrow for bolder arrows on Mi Band 5+ stock fonts, Pixel Tiles (96x96) on Mi Band 5 with MiBand5_Tiles_v7.ft flashed via Gadgetbridge, and 1-Line for tiny monochrome trackers like Mi Band 3, Amazfit Neo, or Fitbit Charge/Inspire.",
  },
  {
    category: "Display",
    question: "Why do I see Chinese characters or boxes in Pixel Tiles mode?",
    answer:
      "Pixel Tiles maps 24x24 arrow tiles into CJK Unicode slots inside MiBand5_Tiles_v7.ft. If you see Chinese glyphs or boxes, either the custom .ft font is not flashed onto your Mi Band 5 yet, or Zepp Life re-flashed the stock font when you opened it. Switch to Classic/Solid Arrow or re-flash MiBand5_Tiles_v7.ft in Gadgetbridge.",
  },
  {
    category: "Display",
    question: "Why did Zepp Life overwrite my Mi Band 5 Pixel Tiles font?",
    answer:
      "Whenever the official Zepp Life app connects, it checks the watch's font table and automatically restores the stock font. To keep Pixel Tiles permanently, stay on Gadgetbridge for daily sync and avoid opening Zepp Life.",
  },
  {
    category: "Display",
    question: "Why does Hazard Symbol show :warning: on Mi Band 5?",
    answer:
      "Gadgetbridge's notification transliterator converts the Unicode warning emoji (U+26A0) into the text ':warning:' on watches without native emoji support. Keep Hazard Symbol set to Auto (or Text (!)) on Mi Band 5 so hazards render cleanly as '! CAM' or '! TOLL'.",
  },
  {
    category: "Vibration",
    question: "How does Tiered Vibration and Auto-Mute work?",
    answer:
      "Using Gadgetbridge's Huami Intent API, Wrist Navigator silences routine distance countdown updates (0x), keeps normal messages like WhatsApp vibrating normally (4x), pulses gently far from a turn, and escalates vibration pulses when you are within 50 meters or at NOW.",
  },
  {
    category: "Display",
    question: "Roundabout exits show the wrong left or right turn direction.",
    answer:
      "Go to Settings -> Navigation -> Driving Side and switch between Left hand drive and Right hand drive. Wrist Navigator uses your driving side to infer Exit 1 vs Exit 3 arrow geometry whenever Google Maps omits an explicit left/right tag.",
  },
  {
    category: "Compatibility",
    question: "Which navigation apps and languages are supported?",
    answer:
      "Wrist Navigator supports Google Maps (including patched .apps.maps builds), Waze, OsmAnd, Organic Maps, Mappls (MapmyIndia), HERE WeGo, Sygic, TomTom, and Magic Earth across English, Spanish, German, French, Portuguese, Italian, Russian, and Hindi, plus offline .gpx routes.",
  },
  {
    category: "Setup",
    question: "Does Wrist Navigator drain phone or watch battery?",
    answer:
      "No. Wrist Navigator uses Android's event-driven NotificationListenerService with zero background polling, zero ads, and zero cloud sync. The Zepp OS HTTP bridge stays completely off unless you enable it for a Zepp OS watch, and you can pause the service anytime via the home widget or Quick Settings tile.",
  },
];
