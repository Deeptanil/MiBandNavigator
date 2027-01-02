"use client";

import { useState } from "react";
import { AlertTriangle, Bell, Navigation, Route } from "lucide-react";

type SimPreset = {
  id: string;
  label: string;
  screen: string;
  mode: string;
  widthClass: string;
  heightClass: string;
  radiusClass: string;
  arrowLines: string[];
  distance: string;
  eta: string;
  totalDist: string;
  road: string;
  hazard: string;
  note: string;
};

const PRESETS: SimPreset[] = [
  {
    id: "miband5",
    label: "Mi Band 5 (Pixel Tiles)",
    screen: "126×294 AMOLED",
    mode: "4×4 Pixel Tiles (.ft)",
    widthClass: "w-[172px]",
    heightClass: "h-[330px]",
    radiusClass: "rounded-[42px]",
    arrowLines: [
      "   ████   ",
      " ██████   ",
      "██████████",
      " ██████   ",
      "   ████   ",
      "   ██     ",
    ],
    distance: "150M",
    eta: "15m",
    totalDist: "3.4km",
    road: "MG Rd",
    hazard: "! CAM",
    note: "96×96 pixel-art arrows + roundabout exit digits via MiBand5_Tiles_v7.ft",
  },
  {
    id: "miband7",
    label: "Mi Band 7 / 8 / 9",
    screen: "192×490 AMOLED",
    mode: "6-Line Solid Arrow",
    widthClass: "w-[196px]",
    heightClass: "h-[348px]",
    radiusClass: "rounded-[46px]",
    arrowLines: [
      "    ▲▲    ",
      "   ▲▲▲▲   ",
      "  ▲▲▲▲▲▲  ",
      "    ██    ",
      "    ██    ",
      "    ██    ",
    ],
    distance: "150M",
    eta: "15 mins",
    totalDist: "3.4km",
    road: "100 Feet Rd",
    hazard: "⚠ CAM",
    note: "Auto-scaled 6-line arrows with extra vertical spacing and native ⚠ hazard support",
  },
  {
    id: "fit2",
    label: "Huawei Watch Fit 2",
    screen: "336×480 AMOLED",
    mode: "Wide 6-Line / Image",
    widthClass: "w-[228px]",
    heightClass: "h-[320px]",
    radiusClass: "rounded-[34px]",
    arrowLines: [
      "     ████     ",
      "   ████████   ",
      " ████████████ ",
      "     ████     ",
      "     ████     ",
    ],
    distance: "150M",
    eta: "15 mins",
    totalDist: "3.4km",
    road: "Indiranagar 100ft",
    hazard: "⚠ CAMERA",
    note: "Wide rectangular profile with 1-line lane guidance & 256×256 image support",
  },
  {
    id: "pebble",
    label: "Pebble Time",
    screen: "144×168 e-paper",
    mode: "Pure ASCII (No □)",
    widthClass: "w-[214px]",
    heightClass: "h-[256px]",
    radiusClass: "rounded-[24px]",
    arrowLines: [
      "  /\\  ",
      " /  \\ ",
      "  ||  ",
      "  ||  ",
    ],
    distance: "150M",
    eta: "15m",
    totalDist: "3.4km",
    road: "MG Rd",
    hazard: "! CAM",
    note: "Strips Unicode blocks & ideographic spaces so Pebble never renders □ boxes",
  },
  {
    id: "miband3",
    label: "Mi Band 3 / Fitbit",
    screen: "128×80 Mono",
    mode: "1-Line Ultra Compact",
    widthClass: "w-[172px]",
    heightClass: "h-[210px]",
    radiusClass: "rounded-[36px]",
    arrowLines: ["<-- 150M"],
    distance: "L",
    eta: "15m",
    totalDist: "",
    road: "MG Rd",
    hazard: "! CAM",
    note: "Automatically locks to 1-Line arrows (<--, -->, ^|) so nothing overflows",
  },
];

export function WatchPreviewSimulator() {
  const [selectedId, setSelectedId] = useState("miband5");
  const [showRoad, setShowRoad] = useState(true);
  const [showTotal, setShowTotal] = useState(true);
  const [showHazard, setShowHazard] = useState(false);

  const preset = PRESETS.find((p) => p.id === selectedId) ?? PRESETS[0];

  return (
    <div className="rounded-2xl border border-white/[0.06] bg-[#162033] p-5 sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/[0.06] pb-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-[#22D3EE]">
            Live Interactive Watch Simulator
          </p>
          <p className="text-xs text-[#94A3B8]">
            Preview how Wrist Navigator adapts layout, spacing, and arrows per screen
          </p>
        </div>
        <span className="rounded-full border border-[#10B981]/30 bg-[#10B981]/10 px-2.5 py-1 text-[11px] font-semibold text-[#10B981]">
          {preset.mode}
        </span>
      </div>

      <div className="mt-4 flex flex-wrap gap-1.5">
        {PRESETS.map((p) => (
          <button
            key={p.id}
            type="button"
            onClick={() => setSelectedId(p.id)}
            className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
              p.id === selectedId
                ? "bg-[#22D3EE] text-[#0B1120]"
                : "border border-white/10 bg-[#0B1120] text-[#94A3B8] hover:text-[#F8FAFC]"
            }`}
          >
            {p.label}
          </button>
        ))}
      </div>

      <div className="mt-6 flex flex-col items-center gap-6 lg:flex-row lg:items-center lg:justify-between">
        <div className="flex flex-1 justify-center">
          <div
            className={`relative flex flex-col items-center justify-between border-[5px] border-[#334155] bg-black p-4 shadow-2xl shadow-cyan-500/10 transition-all duration-300 ${preset.widthClass} ${preset.heightClass} ${preset.radiusClass}`}
          >
            <div className="flex w-full items-center justify-between text-[10px] font-semibold text-[#22D3EE]">
              <span className="inline-flex items-center gap-1">
                <Navigation className="h-3 w-3" />
                {showHazard ? "WARN" : "TURN"}
              </span>
              <span className="font-mono text-[#64748B]">22:15</span>
            </div>

            <div className="my-auto flex flex-col items-center text-center">
              <pre className="font-mono text-[13px] leading-[1.15] font-bold tracking-wider text-[#22D3EE]">
                {preset.arrowLines.join("\n")}
              </pre>
              <p className="mt-3 font-mono text-xl font-extrabold tracking-tight text-[#F8FAFC]">
                {preset.distance}
              </p>
              {showHazard ? (
                <p className="mt-1.5 inline-flex items-center gap-1 rounded bg-amber-500/20 px-2 py-0.5 font-mono text-xs font-bold text-amber-300">
                  <AlertTriangle className="h-3 w-3" />
                  {preset.hazard}
                </p>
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
            </div>

            <div className="text-[10px] font-mono text-[#475569]">{preset.screen}</div>
          </div>
        </div>

        <div className="w-full space-y-3 lg:w-56">
          <p className="text-xs font-bold uppercase tracking-wider text-[#94A3B8]">
            Toggle Preview Layers
          </p>
          <button
            type="button"
            onClick={() => setShowRoad((v) => !v)}
            className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-xs font-semibold transition ${
              showRoad
                ? "border-[#22D3EE]/50 bg-[#22D3EE]/10 text-[#F8FAFC]"
                : "border-white/10 bg-[#0B1120] text-[#94A3B8]"
            }`}
          >
            <span className="inline-flex items-center gap-2">
              <Route className="h-3.5 w-3.5 text-[#22D3EE]" />
              Road Name
            </span>
            <span>{showRoad ? "ON" : "OFF"}</span>
          </button>

          <button
            type="button"
            onClick={() => setShowTotal((v) => !v)}
            className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-xs font-semibold transition ${
              showTotal
                ? "border-[#22D3EE]/50 bg-[#22D3EE]/10 text-[#F8FAFC]"
                : "border-white/10 bg-[#0B1120] text-[#94A3B8]"
            }`}
          >
            <span className="inline-flex items-center gap-2">
              <Navigation className="h-3.5 w-3.5 text-[#22D3EE]" />
              Total Distance
            </span>
            <span>{showTotal ? "ON" : "OFF"}</span>
          </button>

          <button
            type="button"
            onClick={() => setShowHazard((v) => !v)}
            className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-xs font-semibold transition ${
              showHazard
                ? "border-amber-400/50 bg-amber-400/10 text-[#F8FAFC]"
                : "border-white/10 bg-[#0B1120] text-[#94A3B8]"
            }`}
          >
            <span className="inline-flex items-center gap-2">
              <Bell className="h-3.5 w-3.5 text-amber-400" />
              Speed Cam Alert
            </span>
            <span>{showHazard ? "ON" : "OFF"}</span>
          </button>

          <p className="rounded-xl border border-white/[0.06] bg-[#0B1120] p-3 text-[11px] leading-relaxed text-[#94A3B8]">
            {preset.note}
          </p>
        </div>
      </div>
    </div>
  );
}
