#!/usr/bin/env python3
"""Generate fonts/Mili_cinco_deep_v6.ft by packing 96x96 (4x4 of 24x24) pixel-art
navigation icons into clean adv=24 CJK Unicode slots (U+4E00..U+9FFF) of
fonts/Mili_cinco_zh.ft.

Includes:
- 4x4 (96x96 px) arrows for all turns
- Distinct FLYOVER (overpass bridge + up arrow)
- Distinct RAMP_LEFT / RAMP_RIGHT (highway lane + off-ramp)
- ROUNDABOUT (Left/Right/Straight) with exit numbers 1-4 drawn inside the ring
"""

from __future__ import annotations
import math
import struct
from pathlib import Path

W, H = 96, 96
TILE_W, TILE_H = 24, 24
COLS, ROWS = 4, 4

FONT_DATA_START = 0x820
GLYPH_STRIDE = 73

# Crisp 5x7 pixel-art digits (scaled 3x -> 15x21 px) for roundabout center
DIGITS_5X7: dict[int, list[str]] = {
    1: [
        "..#..",
        ".##..",
        "..#..",
        "..#..",
        "..#..",
        "..#..",
        ".###.",
    ],
    2: [
        ".###.",
        "#...#",
        "....#",
        "..##.",
        ".#...",
        "#....",
        "#####",
    ],
    3: [
        ".###.",
        "#...#",
        "....#",
        "..##.",
        "....#",
        "#...#",
        ".###.",
    ],
    4: [
        "...#.",
        "..##.",
        ".#.#.",
        "#..#.",
        "#####",
        "...#.",
        "...#.",
    ],
    5: [
        "#####",
        "#....",
        "####.",
        "....#",
        "....#",
        "#...#",
        ".###.",
    ],
    6: [
        ".###.",
        "#....",
        "####.",
        "#...#",
        "#...#",
        "#...#",
        ".###.",
    ],
    7: [
        "#####",
        "....#",
        "...#.",
        "..#..",
        ".#...",
        ".#...",
        ".#...",
    ],
    8: [
        ".###.",
        "#...#",
        "#...#",
        ".###.",
        "#...#",
        "#...#",
        ".###.",
    ],
}


def new_canvas() -> list[list[int]]:
    return [[0] * W for _ in range(H)]


def mirror_x(grid: list[list[int]]) -> list[list[int]]:
    return [list(reversed(row)) for row in grid]


def dist_point_to_segment(px: float, py: float, x1: float, y1: float, x2: float, y2: float) -> float:
    dx, dy = x2 - x1, y2 - y1
    len_sq = dx * dx + dy * dy
    if len_sq == 0:
        return math.hypot(px - x1, py - y1)
    t = max(0.0, min(1.0, ((px - x1) * dx + (py - y1) * dy) / len_sq))
    return math.hypot(px - (x1 + t * dx), py - (y1 + t * dy))


def draw_segment(grid: list[list[int]], x1: float, y1: float, x2: float, y2: float, width: float, val: int = 1) -> None:
    r = width / 2.0
    min_x = max(0, int(math.floor(min(x1, x2) - r - 1)))
    max_x = min(W - 1, int(math.ceil(max(x1, x2) + r + 1)))
    min_y = max(0, int(math.floor(min(y1, y2) - r - 1)))
    max_y = min(H - 1, int(math.ceil(max(y1, y2) + r + 1)))
    for y in range(min_y, max_y + 1):
        for x in range(min_x, max_x + 1):
            if dist_point_to_segment(x + 0.5, y + 0.5, x1, y1, x2, y2) <= r:
                grid[y][x] = val


def draw_triangle(grid: list[list[int]], p1: tuple[float, float], p2: tuple[float, float], p3: tuple[float, float]) -> None:
    def sign(ax, ay, bx, by, cx, cy):
        return (ax - cx) * (by - cy) - (bx - cx) * (ay - cy)

    min_x = max(0, int(math.floor(min(p1[0], p2[0], p3[0]))))
    max_x = min(W - 1, int(math.ceil(max(p1[0], p2[0], p3[0]))))
    min_y = max(0, int(math.floor(min(p1[1], p2[1], p3[1]))))
    max_y = min(H - 1, int(math.ceil(max(p1[1], p2[1], p3[1]))))
    for y in range(min_y, max_y + 1):
        for x in range(min_x, max_x + 1):
            px, py = x + 0.5, y + 0.5
            d1 = sign(px, py, p1[0], p1[1], p2[0], p2[1])
            d2 = sign(px, py, p2[0], p2[1], p3[0], p3[1])
            d3 = sign(px, py, p3[0], p3[1], p1[0], p1[1])
            has_neg = (d1 < 0) or (d2 < 0) or (d3 < 0)
            has_pos = (d1 > 0) or (d2 > 0) or (d3 > 0)
            if not (has_neg and has_pos):
                grid[y][x] = 1


def draw_arrowhead(grid: list[list[int]], tip: tuple[float, float], base_center: tuple[float, float], half_width: float) -> None:
    dx = tip[0] - base_center[0]
    dy = tip[1] - base_center[1]
    length = math.hypot(dx, dy)
    if length == 0:
        return
    nx, ny = -dy / length, dx / length
    p2 = (base_center[0] + nx * half_width, base_center[1] + ny * half_width)
    p3 = (base_center[0] - nx * half_width, base_center[1] - ny * half_width)
    draw_triangle(grid, tip, p2, p3)


def draw_arc(grid: list[list[int]], cx: float, cy: float, radius: float, width: float, start_deg: float, end_deg: float) -> None:
    steps = 64
    pts = []
    for i in range(steps + 1):
        ang = math.radians(start_deg + (end_deg - start_deg) * (i / steps))
        pts.append((cx + radius * math.cos(ang), cy + radius * math.sin(ang)))
    for i in range(len(pts) - 1):
        draw_segment(grid, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], width)


def draw_ring(grid: list[list[int]], cx: float, cy: float, r_outer: float, r_inner: float) -> None:
    for y in range(H):
        for x in range(W):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if r_inner <= d <= r_outer:
                grid[y][x] = 1


def draw_circle(grid: list[list[int]], cx: float, cy: float, r: float, val: int = 1) -> None:
    for y in range(H):
        for x in range(W):
            if math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r:
                grid[y][x] = val


def draw_digit(grid: list[list[int]], digit: int, cx: int, cy: int, scale: int = 3) -> None:
    bitmap = DIGITS_5X7.get(digit)
    if not bitmap:
        return
    bw = 5 * scale
    bh = 7 * scale
    x0 = cx - bw // 2
    y0 = cy - bh // 2
    for r, row in enumerate(bitmap):
        for c, ch in enumerate(row):
            if ch == "#":
                for dy in range(scale):
                    for dx in range(scale):
                        yy, xx = y0 + r * scale + dy, x0 + c * scale + dx
                        if 0 <= yy < H and 0 <= xx < W:
                            grid[yy][xx] = 1


def build_icons() -> dict[str, list[list[int]]]:
    icons: dict[str, list[list[int]]] = {}

    # 1. TURN_LEFT & TURN_RIGHT (96x96)
    g = new_canvas()
    draw_segment(g, 58, 90, 58, 34, 14)
    draw_segment(g, 58, 34, 30, 34, 14)
    draw_arrowhead(g, (4, 34), (32, 34), 22)
    icons["TURN_LEFT"] = g
    icons["TURN_RIGHT"] = mirror_x(g)

    # 2. SLIGHT_LEFT & SLIGHT_RIGHT
    g = new_canvas()
    draw_segment(g, 62, 90, 62, 54, 14)
    draw_segment(g, 62, 54, 30, 22, 14)
    draw_arrowhead(g, (11, 5), (33, 25), 21)
    icons["SLIGHT_LEFT"] = g
    icons["SLIGHT_RIGHT"] = mirror_x(g)

    # 3. SHARP_LEFT & SHARP_RIGHT
    g = new_canvas()
    draw_segment(g, 66, 90, 66, 20, 14)
    draw_segment(g, 66, 20, 28, 58, 14)
    draw_arrowhead(g, (9, 77), (31, 55), 21)
    icons["SHARP_LEFT"] = g
    icons["SHARP_RIGHT"] = mirror_x(g)

    # 4. STRAIGHT
    g = new_canvas()
    draw_segment(g, 48, 90, 48, 30, 15)
    draw_arrowhead(g, (48, 4), (48, 33), 24)
    icons["STRAIGHT"] = g

    # 5. FLYOVER (overpass bridge arch + bold up arrow)
    g = new_canvas()
    draw_arc(g, 48, 86, 38, 8, 205, 335)  # curved overpass deck
    draw_segment(g, 48, 90, 48, 30, 14)
    draw_arrowhead(g, (48, 4), (48, 33), 23)
    icons["FLYOVER"] = g

    # 6. RAMP_LEFT & RAMP_RIGHT (main lane + branching exit ramp)
    g = new_canvas()
    draw_segment(g, 66, 90, 66, 12, 8)   # straight highway lane
    draw_segment(g, 66, 66, 26, 26, 13)  # exit ramp branching off
    draw_arrowhead(g, (8, 8), (30, 30), 19)
    icons["RAMP_LEFT"] = g
    icons["RAMP_RIGHT"] = mirror_x(g)

    # 7. U_TURN_LEFT & U_TURN_RIGHT
    g = new_canvas()
    draw_segment(g, 70, 90, 70, 36, 14)
    draw_arc(g, 47, 36, 23, 14, 180, 360)
    draw_segment(g, 24, 36, 24, 60, 14)
    draw_arrowhead(g, (24, 86), (24, 57), 21)
    icons["U_TURN_LEFT"] = g
    icons["U_TURN_RIGHT"] = mirror_x(g)

    # 8. ROUNDABOUT (7 angles) x (None, 1..8)
    def roundabout_icon(exit_dir: str, exit_num: int | None) -> list[list[int]]:
        rg = new_canvas()
        cx, cy = 48, 52
        draw_ring(rg, cx, cy, 29, 20)
        draw_segment(rg, 48, 92, 48, 79, 11)
        if exit_dir == "LEFT":
            draw_segment(rg, 22, cy, 18, cy, 11)
            draw_arrowhead(rg, (2, cy), (21, cy), 16)
        elif exit_dir == "RIGHT":
            draw_segment(rg, 74, cy, 78, cy, 11)
            draw_arrowhead(rg, (94, cy), (75, cy), 16)
        elif exit_dir == "SLIGHT_LEFT":
            draw_segment(rg, 30, 34, 21, 25, 11)
            draw_arrowhead(rg, (8, 12), (24, 28), 15)
        elif exit_dir == "SLIGHT_RIGHT":
            draw_segment(rg, 66, 34, 75, 25, 11)
            draw_arrowhead(rg, (88, 12), (72, 28), 15)
        elif exit_dir == "SHARP_LEFT":
            draw_segment(rg, 30, 70, 21, 79, 11)
            draw_arrowhead(rg, (8, 92), (24, 76), 15)
        elif exit_dir == "SHARP_RIGHT":
            draw_segment(rg, 66, 70, 75, 79, 11)
            draw_arrowhead(rg, (88, 92), (72, 76), 15)
        else:  # STRAIGHT
            draw_segment(rg, 48, 25, 48, 20, 11)
            draw_arrowhead(rg, (48, 2), (48, 23), 16)
        if exit_num in range(1, 9):
            draw_digit(rg, exit_num, cx, cy, scale=3)
        return rg

    for ed in ("LEFT", "SLIGHT_LEFT", "SHARP_LEFT", "RIGHT", "SLIGHT_RIGHT", "SHARP_RIGHT", "STRAIGHT"):
        icons[f"ROUNDABOUT_{ed}"] = roundabout_icon(ed, None)
        for ex in range(1, 9):
            icons[f"ROUNDABOUT_{ed}_{ex}"] = roundabout_icon(ed, ex)

    # 9. MERGE
    g = new_canvas()
    draw_segment(g, 20, 90, 48, 50, 11)
    draw_segment(g, 76, 90, 48, 50, 11)
    draw_segment(g, 48, 50, 48, 30, 14)
    draw_arrowhead(g, (48, 4), (48, 33), 22)
    icons["MERGE"] = g

    # 10. KEEP_LEFT & KEEP_RIGHT
    g = new_canvas()
    draw_segment(g, 48, 90, 48, 56, 13)
    draw_segment(g, 48, 56, 76, 24, 7)   # subtle non-taken branch
    draw_segment(g, 48, 56, 22, 24, 13)  # bold taken branch
    draw_arrowhead(g, (8, 8), (27, 29), 19)
    icons["KEEP_LEFT"] = g
    icons["KEEP_RIGHT"] = mirror_x(g)

    # 11. ARRIVE_LEFT / ARRIVE_RIGHT / ARRIVE
    def arrive_pin(cx: float) -> list[list[int]]:
        ag = new_canvas()
        draw_circle(ag, cx, 34, 24, 1)
        draw_triangle(ag, (cx, 90), (cx - 20, 45), (cx + 20, 45))
        draw_circle(ag, cx, 34, 10, 0)
        return ag

    icons["ARRIVE_LEFT"] = arrive_pin(28)
    icons["ARRIVE_RIGHT"] = arrive_pin(68)
    icons["ARRIVE"] = arrive_pin(48)

    return icons


def encode_tile(tile_rows: list[tuple[int, ...]], advance: int = 24) -> bytes:
    buf = bytearray(GLYPH_STRIDE)
    for r in range(TILE_H):
        row = tile_rows[r]
        val = 0
        for c in range(TILE_W):
            val = (val << 1) | row[c]
        buf[r * 3] = (val >> 16) & 0xFF
        buf[r * 3 + 1] = (val >> 8) & 0xFF
        buf[r * 3 + 2] = val & 0xFF
    buf[72] = advance
    return bytes(buf)


def build_codepoint_index(data: bytes) -> dict[int, int]:
    num_ranges = struct.unpack_from("<H", data, 0x20)[0]
    cp_to_idx: dict[int, int] = {}
    for i in range(num_ranges):
        s, e, idx = struct.unpack_from("<HHH", data, 0x28 + i * 6)
        if s == 0 and e == 0 and idx == 0:
            continue
        for cp in range(s, e + 1):
            cp_to_idx[cp] = idx + (cp - s)
    return cp_to_idx


def find_clean_cjk_slots(data: bytes, cp_to_idx: dict[int, int]) -> list[int]:
    slots: list[int] = []
    for cp in range(0x4E00, 0xA000):
        if cp == 0x4E2D:  # keep '中' intact as a canary glyph
            continue
        gi = cp_to_idx.get(cp)
        if gi is None:
            continue
        off = FONT_DATA_START + gi * GLYPH_STRIDE
        if data[off + 72] == 24:
            slots.append(cp)
    return slots


def main() -> None:
    repo = Path(__file__).resolve().parent.parent
    src_font = repo / "fonts" / "Mili_cinco_zh.ft"
    dst_font = repo / "fonts" / "mi-band-5" / "MiBand5_Tiles_v7.ft"
    dst_font.parent.mkdir(parents=True, exist_ok=True)

    data = bytearray(src_font.read_bytes())
    data[4] = 13  # FONT 13 so Mi Band 5 applies over FONT 12
    cp_to_idx = build_codepoint_index(data)
    available_slots = find_clean_cjk_slots(data, cp_to_idx)
    icons = build_icons()

    tile_to_cp: dict[tuple[tuple[int, ...], ...], int] = {}
    blank_tile = tuple(tuple(0 for _ in range(TILE_W)) for _ in range(TILE_H))
    slot_iter = iter(available_slots)
    blank_cp = next(slot_iter)
    tile_to_cp[blank_tile] = blank_cp

    icon_strings: dict[str, list[str]] = {}
    for name, grid in icons.items():
        rows_out = []
        for tr in range(ROWS):
            line_chars = []
            for tc in range(COLS):
                tile = tuple(
                    tuple(grid[tr * TILE_H + r][tc * TILE_W : (tc + 1) * TILE_W])
                    for r in range(TILE_H)
                )
                if tile not in tile_to_cp:
                    tile_to_cp[tile] = next(slot_iter)
                line_chars.append(chr(tile_to_cp[tile]))
            rows_out.append("".join(line_chars))
        icon_strings[name] = rows_out

    print(f"Unique 24x24 tiles used: {len(tile_to_cp)} / {len(available_slots)} slots")

    for tile, cp in tile_to_cp.items():
        idx = cp_to_idx[cp]
        off = FONT_DATA_START + idx * GLYPH_STRIDE
        encoded = encode_tile(tile, advance=24)
        data[off : off + 72] = encoded[:72]

    dst_font.write_bytes(data)
    print(f"Wrote {dst_font} ({len(data)} bytes)")

    print("\n=== KOTLIN TILE MAP ===")
    for name, rows_out in icon_strings.items():
        escaped = ["".join(f"\\u{ord(ch):04X}" for ch in row) for row in rows_out]
        print(f'{name}: listOf("{escaped[0]}", "{escaped[1]}", "{escaped[2]}", "{escaped[3]}")')

    print("\n=== VISUAL PREVIEW ===")
    for sample in ["FLYOVER", "RAMP_LEFT", "ROUNDABOUT_LEFT_2", "TURN_LEFT"]:
        print(f"\n--- {sample} ---")
        for row in icons[sample][::3]:
            print("".join("#" if px else "." for px in row[::2]))


if __name__ == "__main__":
    main()
