#!/usr/bin/env python3
"""Generate fonts/Mili_cinco_nav.ft by packing 72x66 (3x3 of 24x22) pixel-art
navigation icons into unused Box Drawing Unicode slots (U+2500..U+2573) of
fonts/Mili_cinco_zh.ft.

Because it only replaces 73-byte glyph bitmaps in-place (preserving the exact
NEZK header, file size, and range table), it is safe to flash and reversible by
re-flashing fonts/Mili_cinco_zh.ft.
"""

from __future__ import annotations
import math
import struct
from pathlib import Path

W, H = 72, 66
TILE_W, TILE_H = 24, 22
COLS, ROWS = 3, 3

# 152 contiguous BMP slots present in Mili_cinco_zh.ft:
# U+2474..U+249B (40 slots, idx 402..441) + U+2500..U+254B (76 slots, idx 442..517) + U+2550..U+2573 (36 slots, idx 518..553)
AVAILABLE_CODEPOINTS = list(range(0x2474, 0x249C)) + list(range(0x2500, 0x254C)) + list(range(0x2550, 0x2574))

FONT_DATA_START = 0x826
GLYPH_STRIDE = 73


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


def draw_segment(grid: list[list[int]], x1: float, y1: float, x2: float, y2: float, width: float) -> None:
    r = width / 2.0
    min_x = max(0, int(math.floor(min(x1, x2) - r - 1)))
    max_x = min(W - 1, int(math.ceil(max(x1, x2) + r + 1)))
    min_y = max(0, int(math.floor(min(y1, y2) - r - 1)))
    max_y = min(H - 1, int(math.ceil(max(y1, y2) + r + 1)))
    for y in range(min_y, max_y + 1):
        for x in range(min_x, max_x + 1):
            if dist_point_to_segment(x + 0.5, y + 0.5, x1, y1, x2, y2) <= r:
                grid[y][x] = 1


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
    steps = 48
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


def build_icons() -> dict[str, list[list[int]]]:
    icons: dict[str, list[list[int]]] = {}

    # 1. TURN_LEFT & TURN_RIGHT
    g = new_canvas()
    draw_segment(g, 42, 62, 42, 24, 10)
    draw_segment(g, 42, 24, 22, 24, 10)
    draw_arrowhead(g, (4, 24), (24, 24), 16)
    icons["TURN_LEFT"] = g
    icons["TURN_RIGHT"] = mirror_x(g)

    # 2. SLIGHT_LEFT & SLIGHT_RIGHT
    g = new_canvas()
    draw_segment(g, 46, 62, 46, 38, 10)
    draw_segment(g, 46, 38, 22, 16, 10)
    draw_arrowhead(g, (10, 5), (26, 20), 15)
    icons["SLIGHT_LEFT"] = g
    icons["SLIGHT_RIGHT"] = mirror_x(g)

    # 3. SHARP_LEFT & SHARP_RIGHT
    g = new_canvas()
    draw_segment(g, 48, 62, 48, 14, 10)
    draw_segment(g, 48, 14, 20, 42, 10)
    draw_arrowhead(g, (7, 55), (23, 39), 15)
    icons["SHARP_LEFT"] = g
    icons["SHARP_RIGHT"] = mirror_x(g)

    # 4. STRAIGHT
    g = new_canvas()
    draw_segment(g, 36, 62, 36, 22, 11)
    draw_arrowhead(g, (36, 3), (36, 24), 18)
    icons["STRAIGHT"] = g

    # 5. U_TURN_LEFT & U_TURN_RIGHT
    g = new_canvas()
    draw_segment(g, 52, 62, 52, 26, 10)
    draw_arc(g, 35, 26, 17, 10, 180, 360)
    draw_segment(g, 18, 26, 18, 42, 10)
    draw_arrowhead(g, (18, 60), (18, 40), 15)
    icons["U_TURN_LEFT"] = g
    icons["U_TURN_RIGHT"] = mirror_x(g)

    # 6. ROUNDABOUT_LEFT / RIGHT / STRAIGHT
    def roundabout_base() -> list[list[int]]:
        rg = new_canvas()
        draw_ring(rg, 36, 38, 19, 10)
        draw_segment(rg, 36, 63, 36, 52, 9)
        return rg

    g = roundabout_base()
    draw_segment(g, 22, 38, 16, 38, 9)
    draw_arrowhead(g, (2, 38), (18, 38), 13)
    icons["ROUNDABOUT_LEFT"] = g
    icons["ROUNDABOUT_RIGHT"] = mirror_x(g)

    g = roundabout_base()
    draw_segment(g, 36, 24, 36, 18, 9)
    draw_arrowhead(g, (36, 2), (36, 19), 13)
    icons["ROUNDABOUT_STRAIGHT"] = g

    # 7. MERGE
    g = new_canvas()
    draw_segment(g, 16, 62, 36, 36, 8)
    draw_segment(g, 56, 62, 36, 36, 8)
    draw_segment(g, 36, 36, 36, 21, 10)
    draw_arrowhead(g, (36, 3), (36, 23), 16)
    icons["MERGE"] = g

    # 8. KEEP_LEFT & KEEP_RIGHT
    g = new_canvas()
    draw_segment(g, 36, 62, 36, 40, 10)
    draw_segment(g, 36, 40, 56, 18, 5)  # subtle non-taken branch
    draw_segment(g, 36, 40, 18, 18, 10)  # bold taken branch
    draw_arrowhead(g, (8, 6), (22, 22), 14)
    icons["KEEP_LEFT"] = g
    icons["KEEP_RIGHT"] = mirror_x(g)

    # 9. ARRIVE_LEFT / ARRIVE_RIGHT / ARRIVE_CENTER
    def arrive_pin(cx: float) -> list[list[int]]:
        ag = new_canvas()
        draw_circle(ag, cx, 24, 17, 1)
        draw_triangle(ag, (cx, 62), (cx - 14, 32), (cx + 14, 32))
        draw_circle(ag, cx, 24, 7, 0)
        return ag

    icons["ARRIVE_LEFT"] = arrive_pin(22)
    icons["ARRIVE_RIGHT"] = arrive_pin(50)
    icons["ARRIVE"] = arrive_pin(36)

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
    buf[66] = advance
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
        if data[off + 66] == 24 and data[off + 67 : off + 73] == b"\x00" * 6:
            slots.append(cp)
    return slots


def main() -> None:
    repo = Path(__file__).resolve().parent.parent
    src_font = repo / "fonts" / "Mili_cinco_zh.ft"
    dst_font = repo / "fonts" / "Mili_cinco_deep_v4.ft"

    data = bytearray(src_font.read_bytes())
    data[4] = 10  # FONT 10 so Mi Band 5 applies over stock/FONT 9
    cp_to_idx = build_codepoint_index(data)
    available_slots = find_clean_cjk_slots(data, cp_to_idx)
    icons = build_icons()

    tile_to_cp: dict[tuple[tuple[int, ...], ...], int] = {}
    # Reserve first slot for 24px-wide blank tile so rows align identically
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

    print(f"Unique 24x22 tiles used: {len(tile_to_cp)} / {len(available_slots)} slots")

    for tile, cp in tile_to_cp.items():
        idx = cp_to_idx[cp]
        off = FONT_DATA_START + idx * GLYPH_STRIDE
        # Write only the 66 bitmap bytes (preserving original adv=24 and tail=0)
        encoded = encode_tile(tile, advance=24)
        data[off : off + 66] = encoded[:66]

    dst_font.write_bytes(data)
    print(f"Wrote {dst_font} ({len(data)} bytes)")

    print("\n=== KOTLIN TILE MAP ===")
    for name, rows_out in icon_strings.items():
        escaped = ["".join(f"\\u{ord(ch):04X}" for ch in row) for row in rows_out]
        print(f'{name}: listOf("{escaped[0]}", "{escaped[1]}", "{escaped[2]}")')

    print("\n=== VISUAL PREVIEW (TURN_LEFT, SLIGHT_LEFT, U_TURN_LEFT, ROUNDABOUT_LEFT, ARRIVE) ===")
    for sample in ["TURN_LEFT", "SLIGHT_LEFT", "SHARP_LEFT", "U_TURN_LEFT", "ROUNDABOUT_LEFT", "ARRIVE"]:
        print(f"\n--- {sample} ---")
        for row in icons[sample][::2]:
            print("".join("#" if px else "." for px in row[::2]))


if __name__ == "__main__":
    main()
