/**
 * Pure vector arrow renderer for Zepp OS hmUI.widget.CANVAS.
 * Scales cleanly to any canvas width/height with zero external image assets.
 */
const COLOR_WHITE = 0xffffff
const COLOR_CYAN = 0x22d3ee
const COLOR_DIM = 0x475569
const COLOR_BG = 0x000000

function drawThickLine(canvas, x1, y1, x2, y2, width, color) {
  canvas.drawLine({
    x1: Math.round(x1),
    y1: Math.round(y1),
    x2: Math.round(x2),
    y2: Math.round(y2),
    color,
    line_width: Math.max(3, Math.round(width))
  })
}

function drawArrowHead(canvas, tipX, tipY, angleRad, headLen, stroke, color) {
  const spread = Math.PI / 4.2
  const lx = tipX - headLen * Math.cos(angleRad - spread)
  const ly = tipY - headLen * Math.sin(angleRad - spread)
  const rx = tipX - headLen * Math.cos(angleRad + spread)
  const ry = tipY - headLen * Math.sin(angleRad + spread)
  drawThickLine(canvas, tipX, tipY, lx, ly, stroke, color)
  drawThickLine(canvas, tipX, tipY, rx, ry, stroke, color)
}

export function drawNavigationArrow(canvas, size, direction, roundaboutDir) {
  canvas.clear({ x: 0, y: 0, w: size, h: size })
  canvas.drawRect({ x1: 0, y1: 0, x2: size, y2: size, color: COLOR_BG })

  const cx = size * 0.5
  const cy = size * 0.5
  const pad = size * 0.16
  const stroke = Math.max(6, size * 0.09)
  const head = size * 0.24

  if (direction === 'ROUNDABOUT') {
    const r = size * 0.24
    // Entry stem from bottom
    drawThickLine(canvas, cx, size - pad * 0.6, cx, cy + r, stroke * 0.85, COLOR_DIM)
    // Roundabout ring
    canvas.drawCircle({
      center_x: Math.round(cx),
      center_y: Math.round(cy),
      radius: Math.round(r),
      color: COLOR_WHITE,
      line_width: Math.max(4, Math.round(stroke * 0.75))
    })

    const exitAngleDeg = {
      SHARP_LEFT: 135,
      TURN_LEFT: 180,
      SLIGHT_LEFT: 225,
      STRAIGHT: 270,
      SLIGHT_RIGHT: 315,
      TURN_RIGHT: 0,
      SHARP_RIGHT: 45,
      U_TURN_LEFT: 90,
      U_TURN_RIGHT: 90
    }[roundaboutDir || 'STRAIGHT'] ?? 270

    const rad = (exitAngleDeg * Math.PI) / 180
    const sx = cx + r * Math.cos(rad)
    const sy = cy + r * Math.sin(rad)
    const ex = cx + (r + size * 0.22) * Math.cos(rad)
    const ey = cy + (r + size * 0.22) * Math.sin(rad)
    drawThickLine(canvas, sx, sy, ex, ey, stroke, COLOR_CYAN)
    drawArrowHead(canvas, ex, ey, rad, head * 0.75, stroke, COLOR_CYAN)
    return
  }

  switch (direction) {
    case 'TURN_LEFT':
    case 'KEEP_LEFT':
    case 'RAMP_LEFT': {
      drawThickLine(canvas, cx + size * 0.14, size - pad, cx + size * 0.14, cy - size * 0.04, stroke, COLOR_WHITE)
      drawThickLine(canvas, cx + size * 0.14, cy - size * 0.04, pad, cy - size * 0.04, stroke, COLOR_WHITE)
      drawArrowHead(canvas, pad, cy - size * 0.04, Math.PI, head, stroke, COLOR_WHITE)
      break
    }
    case 'TURN_RIGHT':
    case 'KEEP_RIGHT':
    case 'RAMP_RIGHT': {
      drawThickLine(canvas, cx - size * 0.14, size - pad, cx - size * 0.14, cy - size * 0.04, stroke, COLOR_WHITE)
      drawThickLine(canvas, cx - size * 0.14, cy - size * 0.04, size - pad, cy - size * 0.04, stroke, COLOR_WHITE)
      drawArrowHead(canvas, size - pad, cy - size * 0.04, 0, head, stroke, COLOR_WHITE)
      break
    }
    case 'SLIGHT_LEFT': {
      drawThickLine(canvas, cx + size * 0.1, size - pad, cx + size * 0.1, cy + size * 0.08, stroke, COLOR_WHITE)
      drawThickLine(canvas, cx + size * 0.1, cy + size * 0.08, pad + size * 0.06, pad + size * 0.04, stroke, COLOR_WHITE)
      drawArrowHead(canvas, pad + size * 0.06, pad + size * 0.04, (-3 * Math.PI) / 4, head, stroke, COLOR_WHITE)
      break
    }
    case 'SLIGHT_RIGHT': {
      drawThickLine(canvas, cx - size * 0.1, size - pad, cx - size * 0.1, cy + size * 0.08, stroke, COLOR_WHITE)
      drawThickLine(canvas, cx - size * 0.1, cy + size * 0.08, size - pad - size * 0.06, pad + size * 0.04, stroke, COLOR_WHITE)
      drawArrowHead(canvas, size - pad - size * 0.06, pad + size * 0.04, -Math.PI / 4, head, stroke, COLOR_WHITE)
      break
    }
    case 'SHARP_LEFT': {
      drawThickLine(canvas, cx + size * 0.18, size - pad, cx + size * 0.18, pad + size * 0.12, stroke, COLOR_WHITE)
      drawThickLine(canvas, cx + size * 0.18, pad + size * 0.12, pad + size * 0.04, size - pad - size * 0.1, stroke, COLOR_WHITE)
      drawArrowHead(canvas, pad + size * 0.04, size - pad - size * 0.1, (3 * Math.PI) / 4, head, stroke, COLOR_WHITE)
      break
    }
    case 'SHARP_RIGHT': {
      drawThickLine(canvas, cx - size * 0.18, size - pad, cx - size * 0.18, pad + size * 0.12, stroke, COLOR_WHITE)
      drawThickLine(canvas, cx - size * 0.18, pad + size * 0.12, size - pad - size * 0.04, size - pad - size * 0.1, stroke, COLOR_WHITE)
      drawArrowHead(canvas, size - pad - size * 0.04, size - pad - size * 0.1, Math.PI / 4, head, stroke, COLOR_WHITE)
      break
    }
    case 'U_TURN':
    case 'U_TURN_LEFT': {
      const rx = cx + size * 0.18
      const lx = cx - size * 0.18
      const topY = pad + size * 0.12
      drawThickLine(canvas, rx, size - pad, rx, topY, stroke, COLOR_WHITE)
      drawThickLine(canvas, rx, topY, lx, topY, stroke, COLOR_WHITE)
      drawThickLine(canvas, lx, topY, lx, cy + size * 0.22, stroke, COLOR_WHITE)
      drawArrowHead(canvas, lx, cy + size * 0.22, Math.PI / 2, head * 0.85, stroke, COLOR_WHITE)
      break
    }
    case 'U_TURN_RIGHT': {
      const lx = cx - size * 0.18
      const rx = cx + size * 0.18
      const topY = pad + size * 0.12
      drawThickLine(canvas, lx, size - pad, lx, topY, stroke, COLOR_WHITE)
      drawThickLine(canvas, lx, topY, rx, topY, stroke, COLOR_WHITE)
      drawThickLine(canvas, rx, topY, rx, cy + size * 0.22, stroke, COLOR_WHITE)
      drawArrowHead(canvas, rx, cy + size * 0.22, Math.PI / 2, head * 0.85, stroke, COLOR_WHITE)
      break
    }
    case 'ARRIVE':
    case 'ARRIVE_LEFT':
    case 'ARRIVE_RIGHT': {
      canvas.drawCircle({
        center_x: Math.round(cx),
        center_y: Math.round(cy - size * 0.06),
        radius: Math.round(size * 0.2),
        color: COLOR_CYAN,
        line_width: Math.max(5, Math.round(stroke))
      })
      drawThickLine(canvas, cx, cy + size * 0.14, cx, size - pad, stroke, COLOR_CYAN)
      break
    }
    default: {
      // STRAIGHT / MERGE / FLYOVER
      drawThickLine(canvas, cx, size - pad, cx, pad, stroke, COLOR_WHITE)
      drawArrowHead(canvas, cx, pad, -Math.PI / 2, head, stroke, COLOR_WHITE)
      break
    }
  }
}
