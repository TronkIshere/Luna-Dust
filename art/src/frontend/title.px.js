// Front end (#298, spec §5.5): title key art in parallax layers. Detail tier, 2x density: 1280x720 art px = the
// 640x360 world screen. Layers back to front: ash sky, drifting moon shards, Aeloria far and cold on the horizon,
// the dark sea with a thin teal dust line (4 frames, separate anim), and the Awakened on the cliff outcrop, casting
// no shadow. Falling dust is a particle sprite (title_dust). Light comes from the shattered moon only.
pal({
  k: "#060707", n: "#121212", f: "#1A1F1E", c: "#1C2420", g: "#232624", d: "#1E1E1E",
  s: "#363636", S: "#5A5A4E", o: "#4E4E42",
  q: "#182828", w: "#284848", z: "#385858",
  a: "#2E4A48", t: "#5E8F8C", T: "#8FC7C4", L: "#C6E6E2",
})
ramps("kndfcgsoS", "qwz", "atTL")

function grid(w, h) { return { w, h, p: new Array(w * h).fill(null) } }
function put(g, x, y, k) { if (x >= 0 && y >= 0 && x < g.w && y < g.h) g.p[y * g.w + x] = k }
function at(g, x, y) { return x < 0 || y < 0 || x >= g.w || y >= g.h ? null : g.p[y * g.w + x] }
function outline(g, k, keep) {
  const add = []
  for (let y = 0; y < g.h; y++) for (let x = 0; x < g.w; x++) {
    if (at(g, x, y)) continue
    const n = [at(g, x - 1, y), at(g, x + 1, y), at(g, x, y - 1), at(g, x, y + 1)]
    if (n.some((v) => v && (!keep || keep.includes(v)))) add.push([x, y])
  }
  for (const [x, y] of add) put(g, x, y, k)
}
function emit(c, g, ox = 0, oy = 0) {
  for (let y = 0; y < g.h; y++) {
    let x = 0
    while (x < g.w) {
      const k = g.p[y * g.w + x]
      if (!k) { x++; continue }
      let e = x + 1
      while (e < g.w && g.p[y * g.w + e] === k) e++
      if (e - x === 1) c.px(x + ox, y + oy, k); else c.hline(x + ox, y + oy, e - x, k)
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
function fillPoly(g, pts, k) {
  let x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9
  for (let i = 0; i < pts.length; i += 2) { x0 = Math.min(x0, pts[i]); x1 = Math.max(x1, pts[i]); y0 = Math.min(y0, pts[i + 1]); y1 = Math.max(y1, pts[i + 1]) }
  for (let y = Math.floor(y0); y <= y1; y++) for (let x = Math.floor(x0); x <= x1; x++) if (inPoly(pts, x + 0.5, y + 0.5)) put(g, x, y, typeof k === "function" ? k(x, y) : k)
}
const chk = (x, y) => (x + y) % 2 === 0
const quarter = (x, y) => x % 2 === 0 && y % 2 === 0
const BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]
const bayer = (x, y) => (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16     // ordered dither threshold 0..1
// a stepped vertical gradient: stops [[y, key], ...], ordered dither between neighbouring stops
function ramp(stops, x, y) {
  for (let i = 1; i < stops.length; i++) {
    const [y0, k0] = stops[i - 1], [y1, k1] = stops[i]
    if (y < y1) return bayer(x, y) < (y - y0) / (y1 - y0) ? k1 : k0
  }
  return stops[stops.length - 1][1]
}
function hash(x, y) { let h = (x * 374761393 + y * 668265263) >>> 0; h = ((h ^ (h >>> 13)) * 1274126177) >>> 0; return (h >>> 8) / 16777216 }

const W = 1280, H = 720, HORIZON = 440, MX = 800, MY = 176          // the moon's broken centre

// ---- sky: banded ash, darkest at the top; thin ash clouds near the horizon; the moon's faint halo -----------------
function sky() {
  const g = grid(W, H)
  const stops = [[0, "n"], [120, "n"], [200, "f"], [290, "c"], [380, "g"], [446, "s"]]
  for (let y = 0; y < HORIZON; y++) {
    for (let x = 0; x < W; x++) {
      let k = ramp(stops, x, y)
      const cloud = Math.sin(x * 0.011 + Math.sin(y * 0.09) * 2) + Math.sin(x * 0.027 + y * 0.31)
      if (y > 240 && cloud > 1.55 && (x + y) % 3 !== 0) k = y > 380 ? "s" : y > 320 ? "g" : "c"
      const r = Math.hypot((x - MX) * 0.9, y - MY), glow = 1 - r / 190     // the moon's halo fades out by ordered dither
      if (glow > 0 && bayer(x, y) < glow * 0.55) k = glow > 0.62 && bayer(x + 1, y + 2) < glow - 0.45 ? "a" : "q"
      put(g, x, y, k)
    }
  }
  return g
}

// ---- shards: the moon broken into drifting pieces; lit on the faces toward its centre ------------------------------
function shards() {
  const g = grid(W, H), rand = rnd(11)
  const big = []
  for (let i = 0; i < 7; i++) {                                   // a loose broken ring around the centre
    const ang = (i / 7) * Math.PI * 2 + rand() * 0.4, rr = 92 + rand() * 26
    big.push({ x: MX + Math.cos(ang) * rr, y: MY + Math.sin(ang) * rr * 0.92, s: 34 + rand() * 20, ang })
  }
  big[6].s = 62; big[6].x += 18; big[6].y -= 14                     // the largest piece, drifted off to the upper right
  for (const b of big) {
    const pts = [], n = 6
    for (let j = 0; j < n; j++) {
      const a = b.ang + (j / n) * Math.PI * 2, l = b.s * (0.55 + rand() * 0.5) * (j % 2 ? 0.7 : 1)
      pts.push(b.x + Math.cos(a) * l, b.y + Math.sin(a) * l * 0.8)
    }
    const ux = (MX - b.x) / Math.hypot(MX - b.x, MY - b.y), uy = (MY - b.y) / Math.hypot(MX - b.x, MY - b.y)
    fillPoly(g, pts, (x, y) => {                                    // lit on the side toward the centre, dark away from it
      const e = ((x - b.x) * ux + (y - b.y) * uy) / b.s
      return e > 0.36 ? "T" : e > 0.2 ? "t" : e > 0.05 && chk(x, y) ? "t" : e < -0.3 ? "w" : e < -0.15 && chk(x, y) ? "w" : "a"
    })
    const cx = Math.round(b.x), cy = Math.round(b.y)                  // a crack across each big piece
    for (let j = -Math.floor(b.s * 0.4); j < b.s * 0.4; j++) if (at(g, cx + j, cy + Math.round(j * 0.4))) put(g, cx + j, cy + Math.round(j * 0.4), "k")
  }
  outline(g, "k")
  for (let j = -9; j <= 9; j++) {                                  // the crack at the centre the light leaks from
    put(g, MX, MY + j, Math.abs(j) < 6 ? "L" : "T")
    if (Math.abs(j) < 7 && chk(MX, MY + j)) { put(g, MX - 2, MY + j, "a"); put(g, MX + 2, MY + j, "a") }
    if (Math.abs(j) < 4) { put(g, MX - 1, MY + j, "t"); put(g, MX + 1, MY + j, "t") }
  }
  for (let i = 0; i < 34; i++) {                                   // small far shards, no outline (distance)
    const a = rand() * Math.PI * 2, rr = 150 + rand() * 260, x = Math.round(MX + Math.cos(a) * rr * 1.5), y = Math.round(MY + Math.sin(a) * rr * 0.5)
    if (y < 8 || y > 320 || at(g, x, y)) continue
    const k = rand() < 0.3 ? "t" : rand() < 0.5 ? "z" : "w", sz = rand() < 0.4 ? 2 : 1
    for (let dy = 0; dy < sz; dy++) for (let dx = 0; dx < sz + 1; dx++) put(g, x + dx, y + dy, k)
  }
  return g
}

// ---- Aeloria: the floating city, far and cold, lifted on giant dust shards ------------------------------------------
function aeloria() {
  const g = grid(W, H), cx = 470, base = 380
  fillPoly(g, [cx - 92, base, cx + 96, base, cx + 50, base + 22, cx + 14, base + 46, cx - 22, base + 34, cx - 60, base + 18], (x, y) => (y < base + 3 ? "z" : "w"))
  const rand = rnd(5)
  for (let i = 0; i < 16; i++) {                                    // towers and halls, taller toward the middle
    const x = cx - 84 + i * 11 + Math.floor(rand() * 4), h = 10 + Math.floor((1 - Math.abs(i - 8) / 9) * 44 * (0.5 + rand() * 0.5)), w = 6 + Math.floor(rand() * 5)
    fillPoly(g, [x, base, x + w, base, x + w, base - h, x + w / 2, base - h - 6, x, base - h], (px) => (px >= x + w - 2 ? "z" : "w"))
    if (rand() < 0.5) put(g, x + 2, base - Math.floor(h / 2), "t")      // a lit window here and there
  }
  fillPoly(g, [cx - 14, base - 40, cx + 14, base - 40, cx + 10, base - 56, cx, base - 62, cx - 10, base - 56], "w")   // the council dome
  for (const [x, y, l] of [[cx - 40, base + 14, 10], [cx + 6, base + 40, 14], [cx + 40, base + 18, 9], [cx - 10, base + 30, 8]]) {
    for (let j = 0; j < l; j++) for (let dx = -Math.floor((l - j) / 4); dx <= Math.floor((l - j) / 4); dx++) put(g, x + dx, y + j, j > l - 3 ? "T" : "t")
  }
  outline(g, "q")
  return g
}

// ---- sea: dark water to the horizon, a thin teal dust line, wave crests that move in 4 frames ----------------------
function sea(frame) {
  const g = grid(W, H - HORIZON)
  for (let y = 0; y < g.h; y++) for (let x = 0; x < W; x++) {
    let k = ramp([[0, "c"], [70, "q"], [150, "q"], [250, "n"]], x, y)
    if (y < 2) k = (x * 7 + frame * 13) % 23 < 2 ? "T" : (x + frame) % 5 === 0 ? "a" : "t"      // the dust line
    else if (y === 2) k = chk(x, y) ? "a" : "q"
    put(g, x, y, k)
  }
  const rand = rnd(3)
  for (let row = 6; row < g.h; row += 4 + Math.floor(row / 30)) {      // crests: longer and wider apart nearer
    const len = 3 + Math.floor(row / 18), gap = 24 + row
    const off = Math.floor(rand() * gap), drift = Math.floor((frame * gap) / 4)
    for (let x = -gap + ((off + drift) % gap); x < W; x += gap) {
      const near = Math.abs(x - MX) < 70 + row * 0.6                   // the moon's reflection runs down the middle
      const k = near ? (row < 90 ? "T" : "t") : row < 120 ? "w" : "z"
      for (let j = 0; j < len; j++) put(g, x + j, row, k)
      if (near && len > 4) put(g, x + Math.floor(len / 2), row - 1, "a")
    }
  }
  return g
}

// ---- cliff and the Awakened: a dark outcrop over the sea, rim-lit teal on the faces toward the moon ----------------
function cliff() {
  const g = grid(W, H)
  const rand = rnd(21), top = [1280, 720]
  const path = [[878, 720], [868, 640], [884, 590], [874, 540], [896, 500], [906, 462], [930, 436], [962, 420], [1046, 418], [1062, 410],
    [1110, 404], [1170, 388], [1230, 393], [1280, 382]]
  for (let i = 0; i < path.length - 1; i++) {                       // jagged edge: subdivide each span with small jitter
    const [x0, y0] = path[i], [x1, y1] = path[i + 1]
    for (let j = 0; j < 4; j++) top.push(x0 + (x1 - x0) * j / 4 + (j ? rand() * 6 - 3 : 0), y0 + (y1 - y0) * j / 4 + (j ? rand() * 6 - 3 : 0))
  }
  top.push(1280, 382)
  // rock in blocky facets (hash per offset block), darkening toward the bottom by ordered dither
  fillPoly(g, top, (x, y) => {
    const sy = y - x * 0.3, by = Math.floor(sy / 13), wid = 16 + Math.floor(hash(by, 7) * 26)    // tilted strata, uneven blocks
    const sx = x + Math.floor(hash(by, 3) * 40), bx = Math.floor(sx / wid), v = hash(bx, by)
    let k = v < 0.3 ? "n" : v < 0.85 ? "d" : "g"
    if (Math.floor(sy) % 13 === 0 && hash(bx, by + 99) < 0.6) k = "n"                         // the strata seams
    return bayer(x, y) < (y - 470) / 260 ? "k" : k
  })
  // rim light: the first pixels inside the edge that faces the moon (up and to the left)
  const rim = []
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    if (!at(g, x, y)) continue
    if (!at(g, x, y - 1) || !at(g, x - 1, y)) rim.push([x, y, "t"])
    else if (!at(g, x, y - 2) || !at(g, x - 2, y)) rim.push([x, y, "a"])
  }
  for (const [x, y, k] of rim) put(g, x, y, y > 560 ? "a" : k)
  // the Awakened: hooded, cloak stirring to the right, facing the moon and the sea. Feet on the ledge, no shadow.
  const fx = 1000, fy = 417
  fillPoly(g, [fx - 9, fy, fx + 9, fy, fx + 14, fy - 14, fx + 22, fy - 30, fx + 12, fy - 34, fx + 8, fy - 58, fx - 7, fy - 58, fx - 10, fy - 30], "k")
  fillPoly(g, [fx - 9, fy - 56, fx + 7, fy - 56, fx + 8, fy - 70, fx + 2, fy - 78, fx - 6, fy - 76, fx - 10, fy - 68], "k")
  for (const [x, y] of [[fx - 10, fy - 68], [fx - 10, fy - 67], [fx - 10, fy - 66], [fx - 9, fy - 65], [fx - 9, fy - 64], [fx - 9, fy - 63], [fx - 6, fy - 76], [fx - 5, fy - 77],
    [fx - 4, fy - 77], [fx - 10, fy - 40], [fx - 10, fy - 39], [fx - 10, fy - 38], [fx - 9, fy - 20], [fx - 9, fy - 12]]) put(g, x, y, "t")
  put(g, fx - 9, fy - 69, "T"); put(g, fx - 8, fy - 74, "T"); put(g, fx - 7, fy - 75, "T")
  return g
}

const SKY = sky(), SHARDS = shards(), AEL = aeloria(), CLIFF = cliff()
scene("title_key_art", { w: W, h: H, bg: "n", layers: true },
  layer("sky", (c) => emit(c, SKY)),
  layer("shards", (c) => emit(c, SHARDS)),
  layer("aeloria", (c) => emit(c, AEL)),
  layer("sea", (c) => emit(c, sea(0), 0, HORIZON)),
  layer("cliff", (c) => emit(c, CLIFF)),
)
anim("title_sea", { w: W, h: H - HORIZON, frames: 4, fps: 4 }, (c) => emit(c, sea(c.frame)))
// falling dust for a particle emitter: a bright pixel, a dim pixel, a 2x2 cluster and a short glowing streak
anim("title_dust", { w: 4, h: 4, frames: 4, fps: 1 }, (c) => {
  if (c.frame === 0) c.px(1, 1, "T")
  if (c.frame === 1) c.px(1, 1, "t")
  if (c.frame === 2) c.rect(1, 1, 2, 2, "L")
  if (c.frame === 3) { c.px(1, 0, "a"); c.px(1, 1, "t"); c.px(1, 2, "T"); c.px(1, 3, "L") }
})
