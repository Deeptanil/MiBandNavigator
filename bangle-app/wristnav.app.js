/**
 * Wrist Navigator — Bangle.js 1 & 2 Watch App (Untested)
 * Intercepts Wrist Navigator Gadgetbridge notifications (no localhost server needed)
 * and renders crisp full-color vector arrows dynamically scaled to the screen.
 */
let lastNav = null;

function drawArrow(dir, rndDir, exitNum) {
  const W = g.getWidth();
  const H = g.getHeight();
  const cx = W / 2;
  const cy = Math.round(H * 0.44);
  const sz = Math.round(Math.min(W, H) * 0.42);
  const r = Math.round(sz * 0.48);

  g.setColor(1, 1, 1);
  if (dir === "ROUNDABOUT") {
    g.drawCircle(cx, cy, r);
    g.drawCircle(cx, cy, r - 1);
    g.drawLine(cx, cy + r, cx, cy + r + Math.round(sz * 0.35));
    g.setColor(0, 0.85, 1);
    const angleMap = {
      SHARP_LEFT: 135, TURN_LEFT: 180, SLIGHT_LEFT: 225,
      STRAIGHT: 270, SLIGHT_RIGHT: 315, TURN_RIGHT: 0, SHARP_RIGHT: 45
    };
    const deg = angleMap[rndDir] !== undefined ? angleMap[rndDir] : 270;
    const rad = (deg * Math.PI) / 180;
    const sx = cx + Math.cos(rad) * r;
    const sy = cy + Math.sin(rad) * r;
    const ex = cx + Math.cos(rad) * (r + sz * 0.45);
    const ey = cy + Math.sin(rad) * (r + sz * 0.45);
    g.drawLine(sx, sy, ex, ey);
    if (exitNum) {
      g.setColor(1, 1, 1);
      g.setFont("Vector", Math.round(r * 0.95));
      g.setFontAlign(0, 0);
      g.drawString(String(exitNum), cx, cy);
    }
    return;
  }

  const head = Math.round(sz * 0.36);
  const drawHead = (tx, ty, rad) => {
    const spread = 0.72;
    g.fillPoly([
      tx, ty,
      tx - Math.cos(rad - spread) * head, ty - Math.sin(rad - spread) * head,
      tx - Math.cos(rad + spread) * head, ty - Math.sin(rad + spread) * head
    ]);
  };

  if (dir.indexOf("LEFT") >= 0 && dir.indexOf("U_TURN") < 0) {
    const tx = cx - r;
    g.fillRect(cx + 2, cy - 3, cx + 8, cy + r);
    g.fillRect(tx + 8, cy - 3, cx + 8, cy + 3);
    drawHead(tx, cy, Math.PI);
  } else if (dir.indexOf("RIGHT") >= 0 && dir.indexOf("U_TURN") < 0) {
    const tx = cx + r;
    g.fillRect(cx - 8, cy - 3, cx - 2, cy + r);
    g.fillRect(cx - 8, cy - 3, tx - 8, cy + 3);
    drawHead(tx, cy, 0);
  } else if (dir.indexOf("U_TURN") >= 0) {
    const isRight = dir === "U_TURN_RIGHT";
    const s = isRight ? -1 : 1;
    g.fillRect(cx + s * 14, cy - r, cx + s * 20, cy + r);
    g.fillRect(cx - 18, cy - r, cx + 18, cy - r + 6);
    g.fillRect(cx - s * 20, cy - r, cx - s * 14, cy + 8);
    drawHead(cx - s * 17, cy + 18, Math.PI / 2);
  } else {
    g.fillRect(cx - 3, cy - r + 8, cx + 3, cy + r);
    drawHead(cx, cy - r, -Math.PI / 2);
  }
}

function renderNav() {
  const W = g.getWidth();
  const H = g.getHeight();
  g.clear(true);
  g.setColor(0, 0, 0);
  g.fillRect(0, 0, W, H);

  if (!lastNav) {
    g.setColor(0, 0.85, 1);
    g.setFont("Vector", 18);
    g.setFontAlign(0, 0);
    g.drawString("NAVIGATOR", W / 2, H * 0.38);
    g.setColor(0.7, 0.75, 0.85);
    g.setFont("6x8", 2);
    g.drawString("Waiting...", W / 2, H * 0.56);
    return;
  }

  g.setColor(0, 0.85, 1);
  g.setFont("Vector", Math.round(H * 0.1));
  g.setFontAlign(0, -1);
  g.drawString(lastNav.action || "NAV", W / 2, 8);

  drawArrow(lastNav.dir, lastNav.rndDir, lastNav.exitNum);

  g.setColor(1, 1, 1);
  g.setFont("Vector", Math.round(H * 0.15));
  g.setFontAlign(0, 1);
  g.drawString(lastNav.dist || "", W / 2, H - Math.round(H * 0.14));

  g.setColor(0.7, 0.75, 0.85);
  g.setFont("6x8", 1);
  g.setFontAlign(0, 1);
  g.drawString(lastNav.meta || "", W / 2, H - 6);
}

const origGB = global.GB;
global.GB = function (event) {
  if (event && event.t === "nav") {
    lastNav = {
      action: event.instr || "NAV",
      dir: event.action || "STRAIGHT",
      rndDir: event.rnd || "",
      exitNum: event.exit || 0,
      dist: event.distance || "",
      meta: event.eta || ""
    };
    renderNav();
    Bangle.buzz(150);
    return;
  }
  if (origGB) origGB(event);
};

Bangle.loadWidgets();
renderNav();
