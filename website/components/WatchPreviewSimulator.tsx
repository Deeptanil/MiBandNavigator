"use client";

import { useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { AlertTriangle, Bell, Navigation, Route } from "lucide-react";

type ManeuverId = "turn_left" | "roundabout" | "flyover" | "lane";

type SimPreset = {
  id: string;
  label: string;
  screen: string;
  mode: string;
  widthClass: string;
  heightClass: string;
  radiusClass: string;
  bezelClass: string;
  screenBgClass: string;
  kind: "pixel" | "solid" | "ascii" | "oneline";
  road: string;
  eta: string;
  totalDist: string;
  hazard: string;
  note: string;
};

const PRESETS: SimPreset[] = [
  {
    id: "miband5",
    label: "Mi Band 5",
    screen: "126×294 AMOLED",
    mode: "4×4 Pixel Tiles",
    widthClass: "w-[168px]",
    heightClass: "h-[336px]",
    radiusClass: "rounded-[44px]",
    bezelClass: "border-[#334155]",
    screenBgClass: "bg-black",
    kind: "pixel",
    road: "MG Rd",
    eta: "15m",
    totalDist: "3.4km",
    hazard: "! CAM",
    note: "Sharp 96×96 pixel-art arrows, flyovers, and roundabout exit numbers using the custom Mi Band 5 font.",
  },
  {
    id: "miband7",
    label: "Mi Band 7 / 8 / 9",
    screen: "192×490 AMOLED",
    mode: "6-Line Solid Arrow",
    widthClass: "w-[192px]",
    heightClass: "h-[352px]",
    radiusClass: "rounded-[48px]",
    bezelClass: "border-[#334155]",
    screenBgClass: "bg-black",
    kind: "solid",
    road: "100 Feet Rd",
    eta: "15 mins",
    totalDist: "3.4km",
    hazard: "⚠ CAM",
    note: "Scaled 6-line arrows with extra vertical spacing and warning icon support.",
  },
  {
    id: "fit2",
    label: "Huawei Watch Fit 2",
    screen: "336×480 AMOLED",
    mode: "Wide 6-Line / Image",
    widthClass: "w-[224px]",
    heightClass: "h-[322px]",
    radiusClass: "rounded-[34px]",
    bezelClass: "border-[#334155]",
    screenBgClass: "bg-black",
    kind: "solid",
    road: "Indiranagar 100ft",
    eta: "15 mins",
    totalDist: "3.4km",
    hazard: "⚠ CAMERA",
    note: "Wide rectangular screen with single-line lane guidance and optional picture alerts.",
  },
  {
    id: "pebble",
    label: "Pebble Time",
    screen: "144×168 e-paper",
    mode: "Pure Text (No Boxes)",
    widthClass: "w-[214px]",
    heightClass: "h-[258px]",
    radiusClass: "rounded-[24px]",
    bezelClass: "border-[#64748B]",
    screenBgClass: "bg-[#0F172A]",
    kind: "ascii",
    road: "MG Rd",
    eta: "15m",
    totalDist: "3.4km",
    hazard: "! CAM",
    note: "Uses clean text characters so Pebble watches never show missing-glyph boxes.",
  },
  {
    id: "miband3",
    label: "Mi Band 3 / Fitbit",
    screen: "128×80 Mono",
    mode: "1-Line Compact",
    widthClass: "w-[172px]",
    heightClass: "h-[214px]",
    radiusClass: "rounded-[38px]",
    bezelClass: "border-[#475569]",
    screenBgClass: "bg-black",
    kind: "oneline",
    road: "MG Rd",
    eta: "15m",
    totalDist: "",
    hazard: "! CAM",
    note: "Automatically switches to ultra-short 1-Line arrows (<--, -->, ^|) so nothing overflows.",
  },
];

const MANEUVERS: { id: ManeuverId; label: string; dist: string; tag: string; lane?: string }[] = [
  { id: "turn_left", label: "Turn Left", dist: "150M", tag: "TURN" },
  { id: "roundabout", label: "Roundabout 2", dist: "220M", tag: "EXIT 2" },
  { id: "flyover", label: "Flyover", dist: "400M", tag: "FLYOVER" },
  { id: "lane", label: "2L Lanes", dist: "300M", tag: "KEEP", lane: "2L LANES" },
];

function WatchArrowGraphic({
  kind,
  maneuver,
}: {
  kind: SimPreset["kind"];
  maneuver: ManeuverId;
}) {
  if (kind === "oneline") {
    const text =
      maneuver === "roundabout"
        ? "(2)^ 220M"
        : maneuver === "flyover"
          ? "^^ 400M"
          : maneuver === "lane"
            ? "<< 300M"
            : "<-- 150M";
    return (
      <div className="my-2 rounded-lg border border-white/10 bg-white/5 px-3 py-2 font-mono text-base font-extrabold tracking-wider text-[#F8FAFC]">
        {text}
      </div>
    );
  }

  if (kind === "ascii") {
    const lines =
      maneuver === "roundabout"
        ? ["   .--.  ", " <-(2 )  ", "   '--'  ", "    ||   "]
        : maneuver === "flyover"
          ? ["   /\\    ", "  /||\\   ", " ==||==  ", "   ||    "]
          : maneuver === "lane"
            ? ["  /| /|  ", " / |/ |  ", "   ||    ", "   ||    "]
            : ["  /---   ", " <----   ", "  \\ ||   ", "    ||   "];
    return (
      <pre className="font-mono text-[15px] leading-[1.15] font-bold text-[#F8FAFC]">
        {lines.join("\n")}
      </pre>
    );
  }

  const isPixel = kind === "pixel";
  const color = "#F8FAFC";
  const accent = "#22D3EE";

  if (maneuver === "roundabout") {
    return (
      <svg
        viewBox="0 0 64 64"
        className="h-20 w-20"
        shapeRendering={isPixel ? "crispEdges" : "geometricPrecision"}
        aria-hidden="true"
      >
        <circle cx="32" cy="34" r="15" fill="none" stroke={color} strokeWidth="6" />
        <line x1="32" y1="59" x2="32" y2="49" stroke={color} strokeWidth="6" strokeLinecap="square" />
        <line x1="17" y1="34" x2="6" y2="34" stroke={accent} strokeWidth="6" strokeLinecap="square" />
        <polygon points="4,34 15,24 15,44" fill={accent} />
        <text
          x="32"
          y="39"
          textAnchor="middle"
          fill={accent}
          fontSize="16"
          fontWeight="800"
          fontFamily="monospace"
        >
          2
        </text>
      </svg>
    );
  }

  if (maneuver === "flyover") {
    return (
      <svg
        viewBox="0 0 64 64"
        className="h-20 w-20"
        shapeRendering={isPixel ? "crispEdges" : "geometricPrecision"}
        aria-hidden="true"
      >
        <polygon points="32,6 16,22 48,22" fill={accent} />
        <rect x="28" y="21" width="8" height="37" fill={color} />
        <path d="M8 42 Q32 28 56 42" fill="none" stroke={color} strokeWidth="5" />
      </svg>
    );
  }

  if (maneuver === "lane") {
    return (
      <svg
        viewBox="0 0 64 64"
        className="h-20 w-20"
        shapeRendering={isPixel ? "crispEdges" : "geometricPrecision"}
        aria-hidden="true"
      >
        <polygon points="18,8 8,22 28,22" fill={accent} />
        <rect x="15" y="21" width="6" height="35" fill={accent} />
        <polygon points="44,12 35,24 53,24" fill="#475569" />
        <rect x="41" y="23" width="6" height="33" fill="#475569" />
      </svg>
    );
  }

  return (
    <svg
      viewBox="0 0 64 64"
      className="h-20 w-20"
      shapeRendering={isPixel ? "crispEdges" : "geometricPrecision"}
      aria-hidden="true"
    >
      <polygon points="8,24 24,10 24,38" fill={color} />
      <path
        d="M23 24 H40 Q46 24 46 30 V56"
        fill="none"
        stroke={color}
        strokeWidth="8"
        strokeLinejoin={isPixel ? "miter" : "round"}
      />
    </svg>
  );
}

export function WatchPreviewSimulator() {
  const [selectedId, setSelectedId] = useState("miband5");
  const [maneuverId, setManeuverId] = useState<ManeuverId>("turn_left");
  const [showRoad, setShowRoad] = useState(true);
  const [showTotal, setShowTotal] = useState(true);
  const [showHazard, setShowHazard] = useState(false);

  const preset = PRESETS.find((p) => p.id === selectedId) ?? PRESETS[0];
  const maneuver = MANEUVERS.find((m) => m.id === maneuverId) ?? MANEUVERS[0];

  return (
    <div className="rounded-2xl border border-white/[0.06] bg-[#162033] p-5 sm:p-6">
      <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-white/[0.06] pb-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
            Live Watch Preview
          </p>
          <p className="mt-0.5 text-xs text-[#94A3B8]">
            See how layouts and arrows adapt to each watch screen
          </p>
        </div>
        <span className="font-mono text-xs font-medium text-[#10B981]">
          {preset.mode}
        </span>
      </div>

      {/* Watch Model Tabs */}
      <div className="mt-4 flex flex-wrap gap-1.5">
        {PRESETS.map((p) => {
          const active = p.id === selectedId;
          return (
            <button
              key={p.id}
              type="button"
              onClick={() => setSelectedId(p.id)}
              className={`relative rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                active ? "text-[#0B1120]" : "text-[#94A3B8] hover:text-[#F8FAFC]"
              }`}
            >
              {active && (
                <motion.span
                  layoutId="sim-watch-tab"
                  transition={{ type: "spring", stiffness: 420, damping: 32 }}
                  className="absolute inset-0 rounded-lg bg-[#22D3EE]"
                />
              )}
              <span className="relative z-10">{p.label}</span>
            </button>
          );
        })}
      </div>

      {/* Maneuver Selector */}
      <div className="mt-3 flex flex-wrap items-center gap-2 border-b border-white/[0.06] pb-4">
        <span className="text-[11px] font-medium text-[#64748B]">Turn type:</span>
        {MANEUVERS.map((m) => {
          const active = m.id === maneuverId;
          return (
            <button
              key={m.id}
              type="button"
              onClick={() => setManeuverId(m.id)}
              className={`rounded-md px-2.5 py-1 text-[11px] font-semibold transition ${
                active
                  ? "bg-white/10 text-[#F8FAFC]"
                  : "text-[#94A3B8] hover:text-[#F8FAFC]"
              }`}
            >
              {m.label}
            </button>
          );
        })}
      </div>

      <div className="mt-6 flex flex-col items-center gap-6 lg:flex-row lg:items-center lg:justify-between">
        <div className="flex flex-1 justify-center">
          <motion.div
            layout
            transition={{ type: "spring", stiffness: 320, damping: 28 }}
            className={`relative flex flex-col items-center justify-between border-[5px] p-4 ${preset.bezelClass} ${preset.screenBgClass} ${preset.widthClass} ${preset.heightClass} ${preset.radiusClass}`}
          >
            <div className="flex w-full items-center justify-between text-[10px] font-semibold text-[#22D3EE]">
              <span className="inline-flex items-center gap-1">
                <Navigation className="h-3 w-3" />
                {showHazard ? "WARN" : maneuver.tag}
              </span>
              <span className="font-mono text-[#64748B]">22:15</span>
            </div>

            <AnimatePresence mode="wait">
              <motion.div
                key={`${preset.id}-${maneuverId}-${showHazard}-${showRoad}-${showTotal}`}
                initial={{ opacity: 0, scale: 0.96 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.96 }}
                transition={{ duration: 0.18 }}
                className="my-auto flex flex-col items-center text-center"
              >
                <WatchArrowGraphic kind={preset.kind} maneuver={maneuverId} />

                {preset.kind !== "oneline" && (
                  <p className="mt-2 font-mono text-2xl font-extrabold tracking-tight text-[#F8FAFC]">
                    {maneuver.dist}
                  </p>
                )}

                {showHazard ? (
                  <p className="mt-1.5 inline-flex items-center gap-1 rounded bg-amber-500/15 px-2 py-0.5 font-mono text-xs font-bold text-amber-300">
                    <AlertTriangle className="h-3 w-3" />
                    {preset.hazard}
                  </p>
                ) : maneuver.lane ? (
                  <p className="mt-1 font-mono text-xs font-bold text-[#22D3EE]">{maneuver.lane}</p>
                ) : (
                  <p className="mt-1 font-mono text-xs text-[#94A3B8]">
                    {showTotal && preset.totalDist
                      ? `${preset.eta}/${preset.totalDist}`
                      : preset.eta}
                  </p>
                )}

                {showRoad && (
                  <p className="mt-1 font-mono text-[11px] font-medium text-[#CBD5E1]">
                    {preset.road}
                  </p>
                )}
              </motion.div>
            </AnimatePresence>

            <div className="font-mono text-[10px] text-[#475569]">{preset.screen}</div>
          </motion.div>
        </div>

        <div className="w-full space-y-2.5 lg:w-56">
          <p className="text-xs font-bold uppercase tracking-wider text-[#94A3B8]">
            Display Options
          </p>
          <button
            type="button"
            onClick={() => setShowRoad((v) => !v)}
            className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-xs font-semibold transition ${
              showRoad
                ? "border-[#22D3EE]/40 bg-[#0B1120] text-[#F8FAFC]"
                : "border-white/[0.06] bg-[#0B1120]/60 text-[#94A3B8]"
            }`}
          >
            <span className="inline-flex items-center gap-2">
              <Route className="h-3.5 w-3.5 text-[#22D3EE]" />
              Road Name
            </span>
            <span className={showRoad ? "text-[#22D3EE]" : ""}>{showRoad ? "ON" : "OFF"}</span>
          </button>

          <button
            type="button"
            onClick={() => setShowTotal((v) => !v)}
            className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-xs font-semibold transition ${
              showTotal
                ? "border-[#22D3EE]/40 bg-[#0B1120] text-[#F8FAFC]"
                : "border-white/[0.06] bg-[#0B1120]/60 text-[#94A3B8]"
            }`}
          >
            <span className="inline-flex items-center gap-2">
              <Navigation className="h-3.5 w-3.5 text-[#22D3EE]" />
              Total Distance
            </span>
            <span className={showTotal ? "text-[#22D3EE]" : ""}>{showTotal ? "ON" : "OFF"}</span>
          </button>

          <button
            type="button"
            onClick={() => setShowHazard((v) => !v)}
            className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-xs font-semibold transition ${
              showHazard
                ? "border-amber-400/40 bg-[#0B1120] text-[#F8FAFC]"
                : "border-white/[0.06] bg-[#0B1120]/60 text-[#94A3B8]"
            }`}
          >
            <span className="inline-flex items-center gap-2">
              <Bell className="h-3.5 w-3.5 text-amber-400" />
              Speed Cam Alert
            </span>
            <span className={showHazard ? "text-amber-300" : ""}>{showHazard ? "ON" : "OFF"}</span>
          </button>

          <p className="rounded-xl border border-white/[0.06] bg-[#0B1120] p-3 text-[11px] leading-relaxed text-[#94A3B8]">
            {preset.note}
          </p>
        </div>
      </div>
    </div>
  );
}
