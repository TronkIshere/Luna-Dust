// Front end (#298, spec §5.5 and §7): the Luna Dust logo, from the owner's brief (spec §7, verbatim).
// Detail tier, 2x density: 400x272 art px = a 200x136 world-px logo. A 64x64 emblem icon reads at 64x64.
// Only the brief's colours: outline, background, four teal glow steps, two stone greys, one dried-blood crack, fog.
pal({
  k: "#060707", n: "#121212", f: "#1A1F1E",
  a: "#2E4A48", t: "#5E8F8C", T: "#8FC7C4", L: "#C6E6E2",
  s: "#363636", S: "#5A5A4E", r: "#580808",
})
ramps("kn", "atTL", "sS")

// ---- a tiny per-pixel canvas: shapes are computed per pixel, then emitted as horizontal runs -------------------
function grid(w, h) { return { w, h, p: new Array(w * h).fill(null) } }
function put(g, x, y, k) { if (x >= 0 && y >= 0 && x < g.w && y < g.h) g.p[y * g.w + x] = k }
function at(g, x, y) { return x < 0 || y < 0 || x >= g.w || y >= g.h ? null : g.p[y * g.w + x] }
function outline(g, k) {                                    // 1 px outline around every shape (4-neighbour)
  const add = []
  for (let y = 0; y < g.h; y++) for (let x = 0; x < g.w; x++) {
    if (at(g, x, y)) continue
    if (at(g, x - 1, y) || at(g, x + 1, y) || at(g, x, y - 1) || at(g, x, y + 1)) add.push([x, y])
  }
  for (const [x, y] of add) put(g, x, y, k)
}
function emit(c, g) {
  for (let y = 0; y < g.h; y++) {
    let x = 0
    while (x < g.w) {
      const k = g.p[y * g.w + x]
      if (!k) { x++; continue }
      let e = x + 1
      while (e < g.w && g.p[y * g.w + e] === k) e++
      if (e - x === 1) c.px(x, y, k); else c.hline(x, y, e - x, k)
      x = e
    }
  }
}
function rnd(seed) { let s = seed >>> 0; return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296) }
function inPoly(pts, x, y) {
  let ins = false
  for (let i = 0, j = pts.length - 2; i < pts.length; j = i, i += 2) {
    const xi = pts[i], yi = pts[i + 1], xj = pts[j], yj = pts[j + 1]
    if ((yi > y) !== (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) ins = !ins
  }
  return ins
}
const chk = (x, y) => (x + y) % 2 === 0                                    // checkerboard dither
const quarter = (x, y) => x % 2 === 0 && y % 2 === 0                       // 25 % dither

// ---- the emblem: a thick moon ring in 5 drifting fragments; the negative space between them is a vertical eye ----
// Angles in degrees, counter-clockwise from the right (screen y is down). The largest fragment drifts upper right.
const FRAGS = [
  { a0: -16, a1: 92, dx: 9, dy: -8 },     // largest, upper right
  { a0: 99, a1: 172, dx: -5, dy: -5 },
  { a0: 179, a1: 241, dx: -7, dy: 3 },
  { a0: 248, a1: 291, dx: -1, dy: 7 },
  { a0: 298, a1: 337, dx: 6, dy: 4 },
]
// cracks in fragment space (before the drift), as segments [x0, y0, x1, y1, colour] relative to the moon centre
const CRACKS = [
  [40, -40, 60, -46, "k"], [52, -20, 74, -28, "k"], [62, 10, 76, 4, "k"],
  [-30, -50, -42, -62, "k"], [-60, -6, -76, -12, "k"], [-46, 40, -58, 52, "k"],
  [8, 62, 6, 76, "k"], [44, 46, 52, 60, "k"],
  [36, -46, 46, -58, "L"],                                        // the sharpest crack, at the light
  [-56, 26, -61, 30, "r"],                                        // the one dried-blood crack, very small
]
function segDist(px, py, s) {
  const [x0, y0, x1, y1] = s, vx = x1 - x0, vy = y1 - y0
  const t = Math.max(0, Math.min(1, ((px - x0) * vx + (py - y0) * vy) / (vx * vx + vy * vy)))
  return Math.hypot(px - x0 - t * vx, py - y0 - t * vy)
}
function angleIn(a, f) {
  let d = a
  while (d < f.a0) d += 360
  return d <= f.a1
}
// Draws the emblem centred at (cx, cy) with scale s into: ring (fragments), glow (light inside the moon), eye.
function emblem(ring, glow, cx, cy, s, detail) {
  const R = 78 * s, r = 58 * s, slitH = 40 * s, slitW = 5 * s
  const bandIn = Math.max(1, 3 * s), bandMid = Math.max(2, 7 * s)
  const span = Math.ceil(R + 12 * s)
  for (let y = Math.floor(cy - span); y <= cy + span; y++) for (let x = Math.floor(cx - span); x <= cx + span; x++) {
    // fragments
    for (const f of FRAGS) {
      const bx = x - f.dx * s - cx, by = y - f.dy * s - cy, d = Math.hypot(bx, by)
      // the cut edges wander a little with the radius, so the breaks look torn
      const a = Math.atan2(-by, bx) * 180 / Math.PI + Math.sin(d * 0.35) * 2.2
      if (d < r || d > R || !angleIn(a, f)) continue
      const inner = d - r
      let k = inner < bandIn ? "T" : inner < bandMid ? "t" : inner < bandMid + 2 * s && chk(x, y) ? "t" : "a"
      if (inner < 1 && f === FRAGS[0]) k = "L"                     // the edge nearest the eye catches the most light
      if (detail) for (const cr of CRACKS) {
        if (segDist(bx, by, cr.map((v, i) => (i < 4 ? v * s : v))) < 0.7) k = cr[4]
      }
      put(ring, x, y, k)
    }
    // inside the ring: the eye, a narrow almond slit with one tiny pale pupil, and the light leaking from it
    const ex = x - cx, ey = y - cy
    if (Math.hypot(ex, ey) >= r - 1) continue
    const half = Math.abs(ey) < slitH ? slitW * Math.sqrt(1 - (ey / slitH) ** 2) : -1
    const edge = Math.abs(ex) - half
    if (edge <= 0) {
      const pupil = Math.abs(ex) <= Math.max(0.5, 1.5 * s) && Math.abs(ey) <= Math.max(1, 2.5 * s)
      put(glow, x, y, pupil ? "L" : edge > -1.2 ? "t" : "k")
      continue
    }
    const fade = Math.abs(ey) / slitH                                  // the leak is strongest at the middle of the crack
    if (edge < 1.5 && fade < 0.8) put(glow, x, y, "a")
    else if (edge < 5 * s * (1 - fade) && chk(x, y)) put(glow, x, y, "a")
    else if (edge < 12 * s * (1 - fade) && quarter(x, y)) put(glow, x, y, "a")
  }
}

// ---- the title: chiselled angular capitals, uneven strokes, a few chips replaced by floating dust ---------------
// Each glyph is a list of polygons in a 44 px tall box; [outer, hole] pairs cut a counter.
const GLYPHS = {
  L: { w: 26, p: [[0, 1, 8, 0, 7, 44, 0, 44], [0, 37, 25, 38, 26, 44, 0, 44]] },
  U: { w: 30, p: [[0, 0, 7, 1, 7, 36, 0, 37], [23, 1, 30, 0, 30, 36, 23, 35],
    [0, 34, 7, 34, 11, 38, 19, 38, 23, 34, 30, 34, 30, 38, 24, 44, 6, 44, 0, 38]] },
  N: { w: 32, p: [[0, 1, 7, 0, 7, 44, 0, 44], [25, 0, 32, 1, 32, 44, 25, 44], [0, 0, 8, 0, 32, 44, 24, 44]] },
  A: { w: 34, p: [[13, 0, 21, 0, 34, 44, 26, 44, 17, 12, 8, 44, 0, 44], [8, 28, 26, 28, 27, 33, 7, 33]] },
  D: { w: 30, p: [[0, 1, 7, 0, 7, 44, 0, 44]], holed: [[0, 0, 20, 0, 30, 10, 30, 34, 20, 44, 0, 44], [7, 6, 18, 6, 23, 12, 23, 32, 18, 38, 7, 38]] },
  S: { w: 30, p: [[4, 0, 30, 1, 30, 6, 4, 6], [0, 4, 4, 0, 7, 6, 7, 19, 0, 19], [0, 19, 26, 19, 30, 23, 30, 25, 4, 25, 0, 23],
    [23, 23, 30, 23, 30, 40, 26, 44, 23, 38], [0, 38, 23, 38, 26, 44, 0, 43]] },
  T: { w: 30, p: [[0, 1, 30, 0, 30, 6, 0, 7], [11, 6, 19, 6, 18, 44, 12, 44]] },
}
// chips: [letter index, polygon in letter space]; the dust that replaced each chip floats a little above it
const CHIPS = [
  [3, [2, 36, 9, 30, 9, 38]],            // A, left leg
  [6, [24, -1, 31, -1, 31, 7, 27, 7]],   // S, top bar end
  [7, [24, -1, 31, -1, 31, 8]],          // T, right of the bar
  [4, [0, 14, 8, 11, 8, 17, 0, 19]],     // D, stem
]
function titleGlyphs(word, x0, y0, gap, wordGap) {
  const out = []
  let x = x0
  for (const ch of word) {
    if (ch === " ") { x += wordGap - gap; continue }
    out.push({ ch, x, y: y0, g: GLYPHS[ch] })
    x += GLYPHS[ch].w + gap
  }
  return out
}
function inGlyph(gl, lx, ly) {
  for (const p of gl.g.p) if (inPoly(p, lx, ly)) return true
  return gl.g.holed ? inPoly(gl.g.holed[0], lx, ly) && !inPoly(gl.g.holed[1], lx, ly) : false
}

// ---- the logo -------------------------------------------------------------------------------------------------
const W = 400, H = 272, CX = 200, CY = 96, TY = 200
const letters = titleGlyphs("LUNA DUST", 30, TY, 12, 26)

function build() {
  const back = grid(W, H), ring = grid(W, H), glow = grid(W, H), title = grid(W, H), dust = grid(W, H)
  // background, low fog in the bottom corners (sparse checkerboard), and the glow spilling down onto the title
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    put(back, x, y, "n")
    const corner = Math.min(x, W - 1 - x) + (H - 1 - y)
    if (corner < 56 && chk(x, y) && (corner < 30 || quarter(x, y))) put(back, x, y, "f")
    const spread = 10 + (y - (CY + 44)) * 0.9                    // a cone from the bottom of the eye
    if (y > CY + 40 && y < TY + 12 && Math.abs(x - CX) < spread) {
      const edge = Math.abs(x - CX) / spread                         // thinner toward the edges of the cone
      if (quarter(x, y) && (edge < 0.45 || (edge < 0.8 && (x + 2 * y) % 8 === 0))) put(back, x, y, "a")
    }
  }
  emblem(ring, glow, CX, CY, 1, true)
  outline(ring, "k")
  // title letters: stone body, lit faces toward the moon, thin glow rim only on the edges facing it
  const chipped = (i, lx, ly) => CHIPS.some(([j, p]) => j === i && inPoly(p, lx, ly))
  letters.forEach((gl, i) => {
    for (let ly = -1; ly <= 45; ly++) for (let lx = -1; lx <= gl.g.w + 1; lx++) {
      if (!inGlyph(gl, lx, ly) || chipped(i, lx, ly)) continue
      const x = gl.x + lx, y = gl.y + ly
      const up = !inGlyph(gl, lx, ly - 1) || chipped(i, lx, ly - 1)
      const toward = gl.x + gl.g.w / 2 < CX ? 1 : -1                // the side that faces the moon
      const side = !inGlyph(gl, lx + toward, ly)
      const lit = Math.abs(x - CX) < 140
      let k = ly < 22 ? (chk(x, y) ? "S" : "s") : "s"
      if (ly < 10) k = "S"
      if (up && lit) k = "T"
      else if (up) k = "S"
      else if (side && lit && ly < 30) k = "T"
      put(title, x, y, k)
    }
  })
  outline(title, "k")
  // moon dust: single pixels and 2x2 clusters drifting from the fragments, some dim, some bright, falling to the
  // letters and dissolving into short glowing streaks where they touch them
  const rand = rnd(7)
  for (let i = 0; i < 70; i++) {
    const x = Math.floor(CX - 120 + rand() * 240), y = Math.floor(CY + 30 + rand() * (TY - CY - 34))
    if (at(ring, x, y) || at(glow, x, y) || Math.hypot(x - CX, y - CY) < 84) continue
    const bright = rand() < 0.4, k = bright ? (rand() < 0.3 ? "L" : "T") : (rand() < 0.5 ? "t" : "a")
    put(dust, x, y, k)
    if (rand() < 0.22) { put(dust, x + 1, y, k); put(dust, x, y + 1, k); put(dust, x + 1, y + 1, k) }
  }
  letters.forEach((gl, i) => {                                     // a few streaks just above the lit tops
    if (Math.abs(gl.x + gl.g.w / 2 - CX) > 120 || i % 2) return
    const x = Math.floor(gl.x + gl.g.w * (0.25 + rand() * 0.5)), top = gl.y - 2, n = 2 + Math.floor(rand() * 3)
    for (let j = 0; j < n; j++) put(dust, x, top - j, j === 0 ? "L" : j === n - 1 ? "t" : "T")
    put(dust, x, top - n - 2, "a")
  })
  CHIPS.forEach(([i, p]) => {                                      // the missing strokes, floating as dust
    const gl = letters[i], x = gl.x + p[0] + 2, y = gl.y + p[1] - 4
    put(dust, x, y, "T"); put(dust, x + 3, y - 3, "t"); put(dust, x + 1, y - 7, "a"); put(dust, x + 4, y + 1, "L")
  })
  return { back, ring, glow, title, dust }
}
const L = build()
// layers: the title screen uses emblem, title and dust over its own sky; the composite is the brief's logo on #121212
scene("logo", { w: W, h: H, bg: "n", layers: true },
  layer("back", (c) => emit(c, L.back)),
  layer("glow", (c) => emit(c, L.glow)),
  layer("emblem", (c) => emit(c, L.ring)),
  layer("title", (c) => emit(c, L.title)),
  layer("dust", (c) => emit(c, L.dust)),
)

// 64x64 icon: the emblem alone, drawn natively at that size (the brief's "clean readable silhouette at 64x64")
sprite("logo_icon", { w: 64, h: 64 }, (c) => {
  const ring = grid(64, 64), glow = grid(64, 64)
  emblem(ring, glow, 31, 33, 0.34, false)
  outline(ring, "k")
  c.rect(0, 0, 64, 64, "n"); emit(c, glow); emit(c, ring)
})
