// Front end (#298, spec §5.5): three loading illustrations (Ruins, Tidecaves, Sanctuary) and the dust-vial progress
// bar. Illustrations are detail tier, 2x density: 1280x576 art px = 640x288 world px, above a 72 px strip that holds
// the lore tip and the vial (text never sits over the art, spec §4.4). The vial is world tier (1 art px = 1 world px).
pal({
  k: "#060707", n: "#121212", d: "#1E1E1E", g: "#232624", s: "#363636", i: "#424242", o: "#5A5A4E", O: "#727266",
  e: "#96968A", E: "#AEAEA2",
  q: "#182828", w: "#284848", z: "#385858",
  a: "#2E4A48", t: "#5E8F8C", T: "#8FC7C4", L: "#C6E6E2",
  m: "#2E3A30", M: "#4F5A3A",
  b: "#3A2A20", B: "#6B5238", h: "#8C7A4A",
  y: "#B8862B", Y: "#D9A441", F: "#F0D58A",
  P: "#34352F",
})
ramps("kndgsioOeE", "qwz", "atTL", "mM", "bBh", "yYF")

function grid(w, h) { return { w, h, p: new Array(w * h).fill(null) } }
function put(g, x, y, k) { if (x >= 0 && y >= 0 && x < g.w && y < g.h) g.p[y * g.w + x] = k }
function at(g, x, y) { return x < 0 || y < 0 || x >= g.w || y >= g.h ? null : g.p[y * g.w + x] }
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
function fillPoly(g, pts, k) {
  let x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9
  for (let i = 0; i < pts.length; i += 2) { x0 = Math.min(x0, pts[i]); x1 = Math.max(x1, pts[i]); y0 = Math.min(y0, pts[i + 1]); y1 = Math.max(y1, pts[i + 1]) }
  for (let y = Math.floor(y0); y <= y1; y++) for (let x = Math.floor(x0); x <= x1; x++) if (inPoly(pts, x + 0.5, y + 0.5)) put(g, x, y, typeof k === "function" ? k(x, y) : k)
}
function fillRect(g, x0, y0, w, h, k) { for (let y = y0; y < y0 + h; y++) for (let x = x0; x < x0 + w; x++) put(g, x, y, typeof k === "function" ? k(x, y) : k) }
function edges(g, k, test) {                                      // outline every shape whose key passes the test
  const add = []
  for (let y = 0; y < g.h; y++) for (let x = 0; x < g.w; x++) {
    const v = at(g, x, y)
    if (v === k || (v && test(v))) continue
    for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) { const u = at(g, x + dx, y + dy); if (u && test(u) && !(v && test(v))) { add.push([x, y]); break } }
  }
  for (const [x, y] of add) put(g, x, y, k)
}
const chk = (x, y) => (x + y) % 2 === 0
const BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]
const bayer = (x, y) => (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16
function hash(x, y) { let h = (x * 374761393 + y * 668265263) >>> 0; h = ((h ^ (h >>> 13)) * 1274126177) >>> 0; return (h >>> 8) / 16777216 }
function mix(k0, k1, t, x, y) { return bayer(x, y) < t ? k1 : k0 }
const W = 1280, H = 576

// ---- Ruins: a pillared hall; a shaft of teal light through a broken vault falls on dust crystals -----------------
function ruins() {
  const g = grid(W, H), FLOOR = 400
  fillRect(g, 0, 0, W, FLOOR, (x, y) => {                          // back wall in courses, darker away from the light
    const r = Math.floor(y / 22), off = (r % 2) * 30, joint = y % 22 === 0 || (x + off) % 60 === 0
    const lit = 1 - Math.min(1, Math.abs(x - 700) / 640)
    return joint ? "n" : mix("d", "g", lit * 0.9, x, y)
  })
  for (const cx of [200, 1160]) {                                  // two dark archways
    fillRect(g, cx - 70, 150, 140, FLOOR - 150, "k")
    for (let y = 80; y < 150; y++) for (let x = cx - 70; x < cx + 70; x++) if (Math.hypot((x - cx) / 70, (y - 150) / 70) < 1) put(g, x, y, "k")
    for (let a = 0; a <= 12; a++) {                                 // voussoirs
      const ang = Math.PI + (a / 12) * Math.PI, x = Math.round(cx + Math.cos(ang) * 78), y = Math.round(150 + Math.sin(ang) * 78)
      fillRect(g, x - 5, y - 5, 10, 10, a % 2 ? "s" : "i")
    }
  }
  for (const px of [420, 980]) {                                   // standing pillars
    fillRect(g, px - 34, 40, 68, FLOOR - 40, (x) => (x < px - 20 ? "o" : x < px + 10 ? "s" : x < px + 24 ? "g" : "d"))
    fillRect(g, px - 44, 30, 88, 16, "i"); fillRect(g, px - 44, FLOOR - 18, 88, 18, "i")
    for (let y = 60; y < FLOOR - 30; y += 34) put(g, px - 10, y, "n")
  }
  fillRect(g, 0, 0, W, 34, "n")                                    // the vault, broken open above the light
  fillPoly(g, [600, 0, 820, 0, 760, 30, 700, 40, 640, 28], "a")
  fillRect(g, 0, FLOOR, W, H - FLOOR, (x, y) => {                  // floor flags in perspective, moss in the seams
    const v = (y - FLOOR) / (H - FLOOR), rowf = (yy) => Math.sqrt(yy - FLOOR + 30) * 1.6   // rows grow toward the viewer
    const row = Math.floor(rowf(y)), wdt = 60 + v * 80
    const seam = row !== Math.floor(rowf(y - 1)) || (((x - 640) * (1.4 - v) + row * 31) % wdt + wdt) % wdt < 2
    return seam ? (hash(row, Math.floor(x / 40)) < 0.3 ? "m" : "n") : mix("g", "d", v, x, y)
  })
  // the fallen column across the floor, lit on its upper side
  fillPoly(g, [180, 470, 560, 420, 576, 452, 196, 506], (x, y) => (y < 440 + (x - 180) * -0.13 + 22 ? "o" : y < 460 + (x - 180) * -0.13 + 22 ? "s" : "g"))
  for (let y = 410; y < 466; y++) for (let x = 548; x < 604; x++) if (Math.hypot(x - 576, y - 438) < 22) put(g, x, y, Math.hypot(x - 576, y - 438) < 16 ? "i" : "s")
  // the shaft of light from the vault, ordered dither, brightest at the core
  for (let y = 30; y < 520; y++) {
    const cx = 700 + (y - 30) * 0.2, half = 40 + (y - 30) * 0.18
    for (let x = Math.floor(cx - half); x < cx + half; x++) {
      const t = 1 - Math.abs(x - cx) / half, v = at(g, x, y)
      if (v === "k" || v === "n") { if (bayer(x, y) < t * 0.6) put(g, x, y, "q") } else if (bayer(x, y) < t * 0.55) put(g, x, y, t > 0.7 ? "z" : "w")
    }
  }
  const rand = rnd(9)
  for (const [cx, cy, sz] of [[760, 498, 22], [720, 506, 14], [800, 510, 12], [300, 520, 9]]) {   // Luna Dust crystals
    for (let j = 0; j < 3; j++) {
      const lean = (j - 1) * 0.35, hgt = sz * (j === 1 ? 1.4 : 0.9)
      fillPoly(g, [cx + j * 7 - 10, cy, cx + j * 7 - 4, cy, cx + j * 7 - 7 + lean * hgt, cy - hgt], (x) => (x < cx + j * 7 - 7 + lean * hgt ? "L" : "T"))
    }
    for (let y = cy - sz * 2; y < cy + 6; y++) for (let x = cx - sz * 2; x < cx + sz * 2; x++) {
      const r = Math.hypot(x - cx, (y - cy) * 1.6) / (sz * 2)
      if (r < 1 && bayer(x, y) < (1 - r) * 0.5 && at(g, x, y) !== "T" && at(g, x, y) !== "L") put(g, x, y, r < 0.4 ? "t" : "a")
    }
  }
  for (let i = 0; i < 70; i++) { const x = Math.floor(620 + rand() * 220), y = Math.floor(60 + rand() * 430); put(g, x, y, rand() < 0.3 ? "L" : "T") }
  return g
}

// ---- Tidecaves: a sea cave tunnel; pale water light at the mouth, a glowing tide pool, eyes in the dark ----------
function tidecaves() {
  const g = grid(W, H)
  fillRect(g, 0, 0, W, H, "k")
  // the cave mouth at the back: pale sea light, layered rock arches stepping out toward the viewer
  const arches = [[640, 290, 560, 330], [640, 270, 390, 262], [640, 258, 250, 196], [640, 250, 150, 130], [640, 248, 104, 96]]
  const tone = [["k", "n"], ["n", "d"], ["d", "g"], ["g", "s"]]       // rock rings, lit more toward the mouth
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    let ring = -1
    arches.forEach(([cx, cy, rx, ry], a) => {
      const wob = Math.sin(y * 0.07 + a * 2) * 9 + Math.sin(x * 0.05 + a) * 6
      if (Math.hypot((x - cx) / (rx + wob), (y - cy) / (ry + wob)) < 1 || (y > cy && Math.abs(x - cx) < rx + wob)) ring = a
    })
    if (ring === 4) {                                                 // the mouth: cold sky over a pale sea line
      put(g, x, y, y < 300 ? mix("w", "z", (y - 150) / 150, x, y) : y < 303 ? "T" : mix("t", "a", (y - 303) / 50, x, y))
      continue
    }
    const [k0, k1] = ring < 0 ? ["k", "k"] : tone[ring]
    put(g, x, y, hash(Math.floor(x / 12 + ring * 3), Math.floor(y / 8)) < 0.35 ? k1 : k0)
  }
  // stalactites hanging from the vault
  const rand = rnd(17)
  for (let i = 0; i < 26; i++) {
    const x = Math.floor(rand() * W), l = 20 + rand() * 90, w = 6 + rand() * 12
    fillPoly(g, [x - w, 0, x + w, 0, x + 1, l], (px) => (px < x - w / 3 ? "g" : "d"))
  }
  // the floor and the tide pool: dark water with teal dust glowing under the surface
  fillPoly(g, [0, 420, 380, 386, 900, 386, 1280, 430, 1280, 576, 0, 576], (x, y) => {   // wet rock floor in slabs
    const k = hash(Math.floor(x / 26), Math.floor(y / 7)) < 0.4 ? "g" : "d"
    return bayer(x, y) < (y - 386) / 190 ? (k === "g" ? "d" : "n") : k
  })
  for (let y = 430; y < 560; y++) for (let x = 200; x < 1080; x++) {
    const r = Math.hypot((x - 640) / 440, (y - 495) / 65)
    if (r < 1) {
      let k = mix("q", "w", (1 - r) * 0.7, x, y)
      if (hash(x >> 1, y >> 1) < 0.02 * (1 - r)) k = "T"
      if ((y - 430) % 9 === 0 && hash(Math.floor(x / 30), y) < 0.4) k = "z"     // ripples
      if (Math.abs(x - 640) < 60 + Math.sin(y * 0.8) * 14 && (y % 3 === 0)) k = y < 480 ? "T" : "t"   // the mouth's reflection
      put(g, x, y, k)
    }
  }
  for (let i = 0; i < 40; i++) { const x = Math.floor(260 + rand() * 760), y = Math.floor(440 + rand() * 110); if (at(g, x, y) === "q" || at(g, x, y) === "w") { put(g, x, y, "L"); put(g, x + 1, y, "T") } }
  // merfolk claw marks on the left wall: three parallel gouges, lit on one edge
  for (let j = 0; j < 3; j++) for (let t = 0; t < 60; t++) { const x = 120 + j * 12 + t * 0.5, y = 240 + t; put(g, Math.round(x), y, "o"); put(g, Math.round(x) + 1, y, "k") }
  // eyes in the dark: two pairs, one far, one close and low (glowing eyes, Q12)
  for (const [x, y] of [[1090, 300], [1104, 300], [200, 360], [210, 361]]) { put(g, x, y, "T"); put(g, x + 1, y, "L"); put(g, x, y - 1, "a"); put(g, x + 1, y + 1, "a") }
  return g
}

// ---- Sanctuary: the poor quarter at night; the guild hall door open on a teal hearth fire; one lamp ------------
function sanctuary() {
  const g = grid(W, H)
  fillRect(g, 0, 0, W, H, (x, y) => mix("n", "q", Math.max(0, 1 - y / 300) * 0.35, x, y))          // night sky
  const rand = rnd(31)
  for (let i = 0; i < 40; i++) put(g, Math.floor(rand() * W), Math.floor(rand() * 120), rand() < 0.3 ? "t" : "a")
  // shacks on both sides: leaning planks and patched roofs
  for (const [x0, x1, top, lean] of [[0, 260, 230, 1], [250, 420, 280, -1], [880, 1040, 270, 1], [1030, 1280, 210, -1]]) {
    fillPoly(g, [x0, 470, x1, 470, x1, top + 30, (x0 + x1) / 2 + lean * 20, top, x0, top + 40], (x, y) => {
      if (y < top + 44) return (x + y) % 7 === 0 ? "b" : "B"
      return (x - x0) % 18 === 0 ? "k" : hash(Math.floor((x - x0) / 18), 3) < 0.4 ? "b" : "n"
    })
    if (rand() < 0.8) fillRect(g, Math.floor((x0 + x1) / 2) - 12, top + 80, 24, 20, (x, y) => (chk(x, y) ? "y" : "b"))   // a dim window
  }
  // the guild hall: stone base, timber upper floor, the sign still blank
  fillRect(g, 470, 200, 360, 270, (x, y) => (y < 300 ? ((x - 470) % 30 === 0 || y % 34 === 0 ? "b" : "B") : (y % 20 === 0 || (x + (Math.floor(y / 20) % 2) * 15) % 30 === 0 ? "d" : "s")))
  fillPoly(g, [450, 204, 850, 204, 760, 120, 540, 120], (x, y) => ((y + x) % 9 === 0 ? "g" : "d"))   // roof
  fillRect(g, 600, 176, 100, 44, "b"); fillRect(g, 604, 180, 92, 36, "B")                               // the blank sign
  put(g, 620, 170, "o"); put(g, 680, 170, "o"); for (let y = 165; y < 176; y++) { put(g, 620, y, "o"); put(g, 680, y, "o") }
  // the open door: teal hearth fire inside, its light spilling out onto the street
  fillRect(g, 610, 340, 80, 130, "k")
  for (let y = 400; y < 470; y++) for (let x = 620; x < 680; x++) {
    const flame = Math.abs(x - 650) < (470 - y) * 0.3 * (0.7 + 0.3 * Math.sin(y * 0.5))
    if (flame) put(g, x, y, y > 450 ? "L" : y > 430 ? "T" : "t")
    else if (bayer(x, y) < 0.3) put(g, x, y, "a")
  }
  fillRect(g, 616, 456, 68, 14, (x, y) => (chk(x, y) ? "s" : "i"))                                     // hearth stones
  // street cobbles; the door's teal light and the lamp's warm light pool on them
  fillRect(g, 0, 470, W, H - 470, (x, y) => {
    const row = Math.floor((y - 470) / 10), cx = Math.floor((x + row * 11) / (22 + row * 2))
    const seam = (y - 470) % 10 === 0 || (x + row * 11) % (22 + row * 2) === 0
    let k = seam ? "k" : hash(cx, row) < 0.5 ? "d" : "g"
    const teal = 1 - Math.hypot((x - 650) / 260, (y - 470) / 80), warm = 1 - Math.hypot((x - 980) / 160, (y - 500) / 60)
    if (!seam && teal > 0 && bayer(x, y) < teal * 0.6) k = teal > 0.6 ? "t" : "a"
    if (!seam && warm > 0 && bayer(x, y) < warm * 0.5) k = warm > 0.6 ? "y" : "h"
    return k
  })
  // the lamp on its post, candle-warm
  fillRect(g, 978, 300, 4, 170, "k")
  fillRect(g, 966, 280, 28, 26, "k"); fillRect(g, 970, 284, 20, 18, (x, y) => (y < 290 ? "F" : y < 296 ? "Y" : "y"))
  for (let y = 250; y < 340; y++) for (let x = 930; x < 1030; x++) {
    const r = Math.hypot(x - 980, y - 293) / 50
    if (r < 1 && r > 0.3 && !["k", "F", "Y", "y"].includes(at(g, x, y)) && bayer(x, y) < (1 - r) * 0.35) put(g, x, y, "h")
  }
  // two figures at the hall door, small and dark, rim-lit teal from inside
  for (const fx of [560, 742]) {
    fillPoly(g, [fx - 9, 470, fx + 9, 470, fx + 7, 420, fx + 5, 404, fx - 5, 404, fx - 7, 420], "k")
    for (let y = 408; y < 468; y++) put(g, fx < 650 ? fx + 8 : fx - 8, y, "a")
    for (let y = 392; y < 406; y++) for (let x = fx - 6; x < fx + 6; x++) if (Math.hypot(x - fx, y - 399) < 6.5) put(g, x, y, "k")
  }
  return g
}

const SCENES = { ruins, tidecaves, sanctuary }
for (const [id, fn] of Object.entries(SCENES)) {
  const G = fn()
  scene("loading_" + id, { w: W, h: H, bg: "k" }, (c) => emit(c, G))
}

// ---- the dust vial progress bar (world tier): a glass vial, its empty inside, and the dust that fills it ----------
// Godot TextureProgressBar: under = loading_vial_under, progress = loading_vial_fill, over = loading_vial_over.
const VW = 160, VH = 16
sprite("loading_vial_over", { w: VW, h: VH }, (c) => {
  // glass walls only: the inside (x 6..145, y 6..10) stays transparent so the under and fill layers show through
  c.hline(4, 3, VW - 16, "k"); c.hline(5, 4, VW - 18, "P"); c.hline(6, 5, VW - 20, "z")   // top wall and its glint
  c.hline(5, 11, VW - 18, "P"); c.hline(4, 12, VW - 16, "k")                              // bottom wall
  c.vline(4, 3, 10, "k"); c.vline(5, 4, 8, "P")                                           // the closed end
  c.rect(VW - 14, 3, 2, 10, "k"); c.rect(VW - 12, 4, 4, 8, "k"); c.rect(VW - 11, 5, 2, 6, "o")   // shoulder and neck
  c.rect(VW - 8, 2, 7, 12, "k"); c.rect(VW - 7, 3, 5, 10, "B"); c.vline(VW - 7, 3, 10, "h")    // cork
  c.rect(0, 5, 4, 6, "k"); c.rect(1, 6, 3, 4, "P")                                        // the rounded base
})
sprite("loading_vial_under", { w: VW, h: VH }, (c) => { c.rect(6, 6, VW - 20, 5, "n"); c.dither(6, 6, VW - 20, 5, "n", "q", 0.25) })
sprite("loading_vial_fill", { w: VW, h: VH }, (c) => {
  c.rect(6, 6, VW - 20, 5, "t"); c.hline(6, 6, VW - 20, "T")
  for (let x = 6; x < VW - 14; x += 7) c.px(x + ((x * 3) % 5), 8, "L")             // sparkling grains
  c.dither(6, 9, VW - 20, 2, "t", "a", 0.5)
})
