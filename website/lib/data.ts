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
  aliases?: string[];
}

export interface IncompatibleWatch {
  name: string;
  aliases: string[];
  status: string;
  reason: string;
}

function normalizeSearchText(text: string): string {
  return text
    .toLowerCase()
    .replace(/\bmiband\b/g, "mi band")
    .replace(/[\/()+,._-]+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

export function matchesWatchQuery(rawQuery: string, fields: string[]): boolean {
  const normQuery = normalizeSearchText(rawQuery);
  if (!normQuery) return true;

  const normalizedFields = fields.map(normalizeSearchText).filter(Boolean);
  if (normalizedFields.some((f) => f.includes(normQuery))) {
    return true;
  }

  const combined = normalizedFields.join(" ");
  const combinedTokens = new Set(combined.split(" "));
  const queryTokens = normQuery.split(" ");

  return queryTokens.every((token) => {
    if (/^\d+$/.test(token)) {
      return combinedTokens.has(token);
    }
    return combinedTokens.has(token) || combined.includes(token);
  });
}

const WATCH_WORD_DICTIONARY = [
  "xiaomi",
  "mi",
  "band",
  "smart",
  "amazfit",
  "huawei",
  "watch",
  "fit",
  "honor",
  "redmi",
  "poco",
  "pebble",
  "time",
  "round",
  "steel",
  "classic",
  "pinetime",
  "infinitime",
  "bangle",
  "banglejs",
  "espruino",
  "fossil",
  "hybrid",
  "skagen",
  "fitbit",
  "versa",
  "sense",
  "charge",
  "inspire",
  "luxe",
  "cmf",
  "nothing",
  "pro",
  "samsung",
  "galaxy",
  "active",
  "tizen",
  "gear",
  "garmin",
  "forerunner",
  "instinct",
  "venu",
  "fenix",
  "vivoactive",
  "wear",
  "os",
  "pixel",
  "ticwatch",
  "oneplus",
  "apple",
  "ultra",
  "neo",
  "gts",
  "gtr",
  "bip",
  "balance",
  "trex",
  "cheetah",
  "lite",
  "gt",
  "es",
  "gs",
  "gadgetbridge",
  "zepp",
  "fitness",
  "health",
];

const WATCH_DICT_SET = new Set(WATCH_WORD_DICTIONARY);

function levenshtein(a: string, b: string): number {
  const m = a.length;
  const n = b.length;
  if (m === 0) return n;
  if (n === 0) return m;
  const dp = Array.from({ length: n + 1 }, (_, j) => j);
  for (let i = 1; i <= m; i++) {
    let prev = dp[0];
    dp[0] = i;
    for (let j = 1; j <= n; j++) {
      const temp = dp[j];
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      dp[j] = Math.min(dp[j] + 1, dp[j - 1] + 1, prev + cost);
      prev = temp;
    }
  }
  return dp[n];
}

function hasAnyWatchMatch(query: string): boolean {
  const compat = WATCH_MATRIX.some(
    (w) =>
      !w.name.startsWith("Other Watches") &&
      matchesWatchQuery(query, [
        w.name,
        w.brand,
        w.companionApp,
        w.notes,
        ...(w.aliases ?? []),
      ])
  );
  if (compat) return true;
  return INCOMPATIBLE_WATCHES.some((w) =>
    matchesWatchQuery(query, [w.name, w.reason, ...w.aliases])
  );
}

export function getDidYouMeanSuggestion(rawQuery: string): string | null {
  const norm = normalizeSearchText(rawQuery);
  if (!norm || norm.length < 3) return null;

  const gluedFixes: Record<string, string> = {
    mibnd: "mi band",
    myband: "mi band",
    miban: "mi band",
    smartbnd: "smart band",
    applewatch: "apple watch",
    galaxywatch: "galaxy watch",
    watchfit: "watch fit",
  };

  const tokens = norm.split(" ").flatMap((tok) => (gluedFixes[tok] ? gluedFixes[tok].split(" ") : [tok]));
  let changed = false;

  const correctedTokens = tokens.map((token) => {
    if (/^\d+$/.test(token) || WATCH_DICT_SET.has(token) || token.length < 3) {
      return token;
    }
    const maxDist = token.length <= 4 ? 1 : 2;
    let bestWord = token;
    let bestDist = maxDist + 1;
    for (const dictWord of WATCH_WORD_DICTIONARY) {
      if (Math.abs(dictWord.length - token.length) > maxDist) continue;
      const d = levenshtein(token, dictWord);
      if (d < bestDist) {
        bestDist = d;
        bestWord = dictWord;
      }
    }
    if (bestWord !== token) {
      changed = true;
    }
    return bestWord;
  });

  const tokenCandidate = correctedTokens.join(" ");
  if (changed && tokenCandidate !== norm && hasAnyWatchMatch(tokenCandidate)) {
    return tokenCandidate;
  }

  const allAliases = [
    ...WATCH_MATRIX.flatMap((w) => w.aliases ?? []),
    ...INCOMPATIBLE_WATCHES.flatMap((w) => w.aliases),
  ];

  const maxPhraseDist = Math.min(3, Math.floor(norm.length * 0.4));
  let bestPhrase: string | null = null;
  let bestPhraseDist = maxPhraseDist + 1;

  for (const alias of allAliases) {
    const normAlias = normalizeSearchText(alias);
    if (Math.abs(normAlias.length - norm.length) > maxPhraseDist) continue;
    const d = levenshtein(norm, normAlias);
    if (d > 0 && d < bestPhraseDist) {
      bestPhraseDist = d;
      bestPhrase = alias;
    }
  }

  if (bestPhrase && hasAnyWatchMatch(bestPhrase)) {
    return bestPhrase;
  }

  return null;
}

export const WATCH_MATRIX: WatchEntry[] = [
  {
    name: "Xiaomi Mi Band 5",
    brand: "Xiaomi / Mi Band",
    tier: "Full",
    tested: true,
    screen: "126×294 AMOLED",
    modes: ["1-Line", "Classic", "Solid Arrow", "Pixel Tiles (96×96)"],
    companionApp: "Gadgetbridge (recommended) or Zepp Life",
    autoMute: "Yes (via Gadgetbridge)",
    customOption: "MiBand5_Tiles_v7.ft",
    aliases: ["mi band 5", "smart band 5", "xiaomi band 5"],
    notes: "Fully tested on real hardware. Supports sharp 96×96 pixel arrows, roundabout exit numbers (1 to 8), silent distance updates, Night Mode override, and stronger vibrations near turns.",
  },
  {
    name: "Amazfit Band 5",
    brand: "Amazfit",
    tier: "High",
    tested: false,
    screen: "126×294 AMOLED",
    modes: ["1-Line", "Classic", "Solid Arrow", "Pixel Tiles"],
    companionApp: "Gadgetbridge or Zepp",
    autoMute: "Yes (via Gadgetbridge)",
    customOption: "Same hardware family (untested)",
    aliases: ["amazfit band 5"],
    notes: "Shares the same screen and hardware family as Mi Band 5, with automatic silent updates and Night Mode support via Gadgetbridge.",
  },
  {
    name: "Xiaomi Mi Band 6",
    brand: "Xiaomi / Mi Band",
    tier: "High",
    tested: false,
    screen: "152×486 AMOLED",
    modes: ["1-Line", "5-Line Classic", "5-Line Solid Arrow"],
    companionApp: "Gadgetbridge or Zepp Life",
    autoMute: "Yes (via Gadgetbridge)",
    customOption: "Untested font in fonts/mi-band-6/",
    aliases: ["mi band 6", "smart band 6", "xiaomi band 6"],
    notes: "Automatically scales to a 5-line layout with wider text centering (up to 13 characters for road names) and extra spacing so nothing scrolls.",
  },
  {
    name: "Xiaomi Mi Band 4",
    brand: "Xiaomi / Mi Band",
    tier: "High",
    tested: false,
    screen: "120×240 AMOLED",
    modes: ["1-Line", "4-Line Classic", "4-Line Solid Arrow"],
    companionApp: "Gadgetbridge or Zepp Life",
    autoMute: "Yes (via Gadgetbridge)",
    customOption: "MiBand4_Tiles_3x3_UNTESTED.ft",
    aliases: ["mi band 4", "smart band 4", "xiaomi band 4"],
    notes: "Compact 4-line layout with silent updates and Night Mode support. Do not install the Mi Band 5 font file on Mi Band 4.",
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
    aliases: ["mi band 7", "smart band 7", "xiaomi band 7"],
    notes: "Runs Zepp OS, so it uses 6-line Bold or Classic arrows automatically instead of font files. Also supports the optional Zepp OS Mini-App when paired with Amazfit Zepp.",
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
    aliases: ["amazfit band 7"],
    notes: "Works right away with 6-line notifications, or full vector arrows using the optional Zepp OS Mini-App.",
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
    aliases: [
      "amazfit gts 3",
      "amazfit gts 4",
      "amazfit gtr 3",
      "amazfit gtr 4",
      "amazfit bip 5",
      "amazfit balance",
      "amazfit active",
      "amazfit trex 2",
      "amazfit cheetah",
    ],
    notes: "The optional Zepp OS Mini-App automatically adjusts margins for both square and circular Amazfit screens so nothing gets cut off.",
  },
  {
    name: "Xiaomi Smart Band 8 / 9 / 10+",
    brand: "Xiaomi / Mi Band",
    tier: "Good",
    tested: false,
    screen: "192×490+ AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow"],
    companionApp: "Mi Fitness or Gadgetbridge",
    autoMute: "No",
    customOption: "None",
    aliases: [
      "mi band 8",
      "mi band 9",
      "mi band 10",
      "mi band 11",
      "xiaomi band 8",
      "xiaomi band 9",
      "xiaomi band 10",
      "smart band 8",
      "smart band 9",
      "smart band 10",
    ],
    notes: "Uses clean standard spacing and scaled 6-line arrows. Unsupported toggles are hidden automatically in Settings.",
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
    aliases: ["mi band 7 pro", "mi band 8 pro", "mi band 9 pro", "smart band 8 pro", "smart band 9 pro"],
    notes: "Wide rectangular screen profile with centered arrows and single-line lane guidance.",
  },
  {
    name: "Huawei Watch Fit 2",
    brand: "Huawei & Honor",
    tier: "Good",
    tested: false,
    screen: "336×480 AMOLED",
    modes: ["1-Line", "6-Line Classic", "6-Line Solid Arrow", "Image Alerts"],
    companionApp: "Gadgetbridge or Huawei Health",
    autoMute: "No",
    customOption: "256×256 Image Notification",
    aliases: ["huawei watch fit 2", "watch fit 2", "huawei fit 2"],
    notes: "Supports 6-line arrows and experimental picture notifications for turn arrows.",
  },
  {
    name: "Huawei Band 6 / 7 / 8 / 9 & Watch GT",
    brand: "Huawei & Honor",
    tier: "Good",
    tested: false,
    screen: "194×368+ AMOLED",
    modes: ["1-Line", "5-Line Classic", "5-Line Solid Arrow", "Image Alerts"],
    companionApp: "Gadgetbridge or Huawei Health",
    autoMute: "No",
    customOption: "256×256 Image Notification",
    aliases: ["huawei band 6", "huawei band 7", "huawei band 8", "huawei band 9", "huawei band 10", "huawei watch gt"],
    notes: "Scaled 5-line layout with clean spacing and optional picture arrow alerts.",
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
    aliases: ["honor band 5", "honor band 6", "honor band 7", "honor band 9", "honor watch es", "honor watch gs"],
    notes: "Clean 5-line turn layout with automatic road name shortening so you can read at a glance.",
  },
  {
    name: "Redmi Watch 2 / 3 / 4 & Xiaomi Watch S1 / S3",
    brand: "Xiaomi / Mi Band",
    tier: "Good",
    tested: false,
    screen: "320×380+ AMOLED",
    modes: ["1-Line", "6-Line Classic", "Image Alerts"],
    companionApp: "Mi Fitness or Gadgetbridge",
    autoMute: "No",
    customOption: "256×256 Image Notification",
    aliases: ["redmi watch 2", "redmi watch 2 lite", "redmi watch 3", "redmi watch 4", "redmi watch 5", "redmi smart band 2", "xiaomi watch s1", "xiaomi watch s3", "poco watch"],
    notes: "Uses standard spaces so Redmi watches never show asterisks or missing-character boxes.",
  },
  {
    name: "Pebble (Classic / Time / Round / 2 / Time 2)",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "144×168 / 180×180 / 200×228",
    modes: ["1-Line", "Classic", "Pebble Watchapp"],
    companionApp: "Gadgetbridge or Rebble",
    autoMute: "No",
    customOption: "pebble-app-untested.zip",
    aliases: ["pebble classic", "pebble steel", "pebble time", "pebble time round", "pebble 2", "pebble time 2"],
    notes: "Automatically uses pure text characters so Pebble watches never show missing-glyph boxes.",
  },
  {
    name: "PineTime (InfiniTime)",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "240×240 IPS",
    modes: ["1-Line", "5-Line Classic", "Direct Bluetooth / Nav Broadcast"],
    companionApp: "Gadgetbridge or Direct Bluetooth",
    autoMute: "No",
    customOption: "Compact 96-byte messages",
    aliases: ["pinetime", "pine64", "infinitime"],
    notes: "Keeps every turn message short enough to fit inside PineTime's notification limit without cutting off.",
  },
  {
    name: "Bangle.js",
    brand: "Open Source & Retro",
    tier: "Good",
    tested: false,
    screen: "176×176 LCD",
    modes: ["1-Line", "4-Line Classic", "Bangle.js Watchapp"],
    companionApp: "Gadgetbridge or Direct Bluetooth",
    autoMute: "No",
    customOption: "bangle-app-untested.zip",
    aliases: ["bangle js", "banglejs", "espruino"],
    notes: "Includes a prototype watch app and optional direct Bluetooth connection without Gadgetbridge.",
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
    customOption: "Native Gadgetbridge nav broadcast",
    aliases: ["fossil hybrid", "fossil hr", "skagen hybrid"],
    notes: "Monochrome e-ink layout with clean text spacing.",
  },
  {
    name: "Fitbit Versa / Sense / Charge / Inspire / Luxe",
    brand: "Fitbit & Others",
    tier: "Basic",
    tested: false,
    screen: "Tracker / 336×336",
    modes: ["1-Line (Trackers)", "Classic (Versa / Sense)"],
    companionApp: "Fitbit Android App",
    autoMute: "No",
    customOption: "None",
    aliases: ["fitbit versa", "fitbit versa 2", "fitbit versa 3", "fitbit sense", "fitbit charge 3", "fitbit charge 4", "fitbit charge 5", "fitbit inspire 2", "fitbit inspire 3", "fitbit luxe"],
    notes: "Charge 3 to 5, Inspire 2 to 3, and Luxe lock to 1-Line arrows (<--, -->, ^|) for narrow screens. Charge 6, Versa 4, and Sense 2 already have Google Maps built in.",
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
    aliases: ["cmf watch", "cmf watch pro", "cmf watch pro 2", "nothing watch"],
    notes: "Large screen profile with 6-line centered arrows and hazard alerts.",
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
    aliases: ["galaxy watch 3", "galaxy watch active 2", "galaxy watch active", "samsung tizen", "gear s3"],
    notes: "Brings turn-by-turn Google Maps and Waze alerts to older Tizen Galaxy Watches.",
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
    aliases: ["garmin forerunner", "garmin instinct", "garmin venu", "garmin fenix", "garmin vivoactive"],
    notes: "Notification mirroring plus an experimental Connect IQ watch app bundle.",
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
    aliases: ["wear os", "pixel watch", "ticwatch", "oneplus watch"],
    notes: "Useful when riding with Waze, OsmAnd, Mappls, or offline GPX routes on Wear OS.",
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
    aliases: ["mi band 3", "smart band 3", "amazfit neo"],
    notes: "Automatically locked to 1-Line mode so directions fit cleanly on small screens.",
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
    notes: "Skips Bluetooth name checks and lets you tune line width, road length, and line count for any watch.",
  },
];

export const INCOMPATIBLE_WATCHES: IncompatibleWatch[] = [
  {
    name: "Xiaomi Mi Band 1 / 1S / 2",
    aliases: ["mi band 1", "mi band 1s", "mi band 2", "miband 1", "miband 2", "xiaomi band 1", "xiaomi band 2"],
    status: "Not Compatible",
    reason: "These bands only have LED lights or a tiny icon-only OLED that cannot display multi-line text notifications.",
  },
  {
    name: "Redmi Band 1",
    aliases: ["redmi band 1", "redmi band"],
    status: "Not Compatible",
    reason: "Uses a locked firmware protocol that restricts custom formatted notification layouts.",
  },
  {
    name: "Apple Watch (All Models)",
    aliases: ["apple watch", "apple watch ultra", "apple watch se", "watchos"],
    status: "Not Compatible",
    reason: "Apple Watch requires an iPhone (Wrist Navigator is Android-only), and Apple Watch already has built-in Apple Maps and Google Maps.",
  },
  {
    name: "Fitbit Charge 6 / Versa 4 / Sense 2",
    aliases: ["fitbit charge 6", "fitbit versa 4", "fitbit sense 2"],
    status: "Not Needed (Native Maps)",
    reason: "These newer Fitbit models already include official Google Maps turn-by-turn navigation built into the watch.",
  },
  {
    name: "Samsung Galaxy Watch 4 / 5 / 6 / 7 / Ultra",
    aliases: ["galaxy watch 4", "galaxy watch 5", "galaxy watch 6", "galaxy watch 7", "galaxy watch ultra"],
    status: "Native Google Maps Built In",
    reason: "Runs Wear OS with native Google Maps built in. If you want Waze, OsmAnd, Mappls, or offline GPX turns, select the Wear OS profile above.",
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
      "Because Wrist Navigator is downloaded directly from GitHub instead of the Google Play Store, Play Protect may show an 'Unrecognized app' warning. Tap 'More details' and then 'Install anyway'. All source code is public on GitHub and the app has zero ads or tracking.",
  },
  {
    category: "Setup",
    question: "Do I have to uninstall Zepp Life or Mi Fitness to use Wrist Navigator?",
    answer:
      "No for basic turn alerts. You can simply allow Wrist Navigator notifications inside Zepp Life, Zepp, Mi Fitness, or Huawei Health. However, for Mi Band 4, 5, 6, or 7 silent updates, custom turn vibrations, Night Mode override, and Mi Band 5 Pixel Tiles without overwrites, Gadgetbridge is recommended.",
  },
  {
    category: "Display",
    question: "Which Arrow Mode should I use on my smart band?",
    answer:
      "Use Classic for universal compatibility out of the box, Solid Arrow for bolder arrows on Mi Band 5 and newer stock fonts, Pixel Tiles on Mi Band 5 with MiBand5_Tiles_v7.ft installed via Gadgetbridge, and 1-Line for tiny screens like Mi Band 3, Amazfit Neo, or Fitbit Charge and Inspire.",
  },
  {
    category: "Display",
    question: "Why do I see Chinese characters or boxes in Pixel Tiles mode?",
    answer:
      "Pixel Tiles relies on a custom font file (MiBand5_Tiles_v7.ft) to draw sharp arrow graphics. If you see Chinese letters or empty boxes, either the custom font is not installed on your Mi Band 5 yet, or Zepp Life replaced it with the stock font. Switch to Classic or Solid Arrow, or re-install MiBand5_Tiles_v7.ft in Gadgetbridge.",
  },
  {
    category: "Display",
    question: "Why did Zepp Life overwrite my Mi Band 5 Pixel Tiles font?",
    answer:
      "Whenever you open the official Zepp Life app, it checks the band and automatically restores the stock font. To keep Pixel Tiles working permanently, use Gadgetbridge for daily sync and avoid opening Zepp Life.",
  },
  {
    category: "Display",
    question: "Why does Hazard Symbol show :warning: on Mi Band 5?",
    answer:
      "Gadgetbridge converts the warning triangle emoji into the text ':warning:' on watches that cannot display emojis. Keep Hazard Symbol set to Auto (or Text (!)) on Mi Band 5 so alerts appear cleanly as '! CAM' or '! TOLL'.",
  },
  {
    category: "Vibration",
    question: "How does smart vibration and Auto-Mute work?",
    answer:
      "When connected through Gadgetbridge on supported bands, Wrist Navigator silences routine distance countdowns (0x buzz), keeps normal chats like WhatsApp vibrating normally, buzzes gently far from a turn, and pulses stronger when you are within 50 meters.",
  },
  {
    category: "Display",
    question: "Roundabout exits show the wrong left or right turn direction.",
    answer:
      "Open Settings, go to Navigation, then Driving Side, and switch between Left hand drive and Right hand drive. Wrist Navigator uses your driving side to pick the right exit arrow when Google Maps leaves out left or right details.",
  },
  {
    category: "Compatibility",
    question: "Which navigation apps and languages are supported?",
    answer:
      "Wrist Navigator works with Google Maps, Waze, OsmAnd, Organic Maps, Mappls (MapmyIndia), HERE WeGo, Sygic, TomTom, and Magic Earth across English, Spanish, German, French, Portuguese, Italian, Russian, and Hindi, plus offline GPX route files.",
  },
  {
    category: "Setup",
    question: "Does Wrist Navigator drain phone or watch battery?",
    answer:
      "No. Wrist Navigator only reacts when your navigation app updates a turn, with zero background polling, zero ads, and zero cloud syncing. You can also pause the service anytime from the home screen widget or Android Quick Settings.",
  },
];
