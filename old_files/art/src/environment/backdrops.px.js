// Canto I combat backdrops (#107, spec §4.3, D-46): 11 side-view layered stages, 640x272 above the decision bar.
// Each has four layers (far wall, mid props, floor strip, foreground frame) built from its region's kit, drawn at
// neutral light: the four light tones are Godot overlays (BackdropStage). Luna Dust palette only.
pal({ k: "#060707" })
const W = 640, H = 272, FLOOR = 204
const STONE = ["#121212", "#1E1E1E", "#232624", "#363636", "#424242", "#5A5A4E", "#727266"]
const ROCK = ["#121212", "#1E1E1E", "#232624", "#363636", "#424242"]
const WET = ["#182828", "#284848", "#385858"]
const DUST = ["#2E4A48", "#5E8F8C", "#8FC7C4", "#C6E6E2"]
const MOSS = ["#2E3A30", "#4F5A3A"]
const BONE = ["#6E6A5C", "#AEAEA2"]
const SEA = ["#1C2420", "#2E4A48"]

function hash(x, y) { let h = (x * 374761393 + y * 668265263) >>> 0; h = ((h ^ (h >>> 13)) * 1274126177) >>> 0; return (h >>> 8) / 16777216 }

// far wall styles
function courses(c, dark) {
  for (let r = 0; r * 12 < FLOOR; r++) {
    const y = r * 12, off = (r % 2) * 16
    for (let x = -off; x < W; x += 32) { c.rect(x + 1, y + 1, 30, 10, r > 12 ? STONE[1] : STONE[2]); c.hline(x + 1, y + 1, 30, r > 12 ? STONE[2] : STONE[3]) }
  }
  if (dark) c.dither(0, 0, W, FLOOR, STONE[1], STONE[0], 0.35)
}
function rockface(c, base, seed) {
  c.rect(0, 0, W, FLOOR, base[1])
  for (let y = 0; y < FLOOR; y += 4) for (let x = 0; x < W; x += 6) {
    const h = hash(x + seed * 97, y)
    if (h < 0.5) c.rect(x, y, 6, 4, h < 0.15 ? base[3] : base[2])
  }
}
function arch(c, cx, top, r, inner) {
  c.ellipse(cx, top + r, r + 3, r + 3, STONE[4], true); c.rect(cx - r, top + r, r * 2, FLOOR - top - r, STONE[0]); c.ellipse(cx, top + r, r, r, STONE[0])
  if (inner) { c.rect(cx - r + 10, top + r + 8, r * 2 - 20, FLOOR - top - r - 8, inner); c.ellipse(cx, top + r + 8, r - 10, r - 10, inner) }
}
function cave(c, cx, top, w, inner) {                     // an irregular cave mouth
  for (let y = top; y < FLOOR; y++) {
    const t = (y - top) / (FLOOR - top), half = w * Math.sqrt(Math.min(1, t * 1.4)) + Math.sin(y * 0.2) * 4
    c.hline(Math.round(cx - half), y, Math.round(half * 2), inner)
  }
}
function glow(c, cx, cy, rx, ry, a, b, amount) {      // an elliptical dithered glow, thinning toward its edge
  for (let y = cy - ry; y < cy + ry; y++) for (let x = cx - rx; x < cx + rx; x++) {
    const d = Math.hypot((x - cx) / rx, (y - cy) / ry)
    if (d < 1 && hash(x, y) < (1 - d) * amount) c.px(x, y, (x + y) % 2 ? a : b)
  }
}
function crystals(c, x, y, n) { for (let i = 0; i < n; i++) { const px = x + i * 9, h = 10 + ((i * 7) % 14); c.poly([px - 3, y, px + 3, y, px, y - h], DUST[1]); c.vline(px, y - h + 1, h - 2, DUST[2]) } }
function column(c, x, top) { c.rect(x - 14, top, 28, FLOOR - top, STONE[3]); c.rect(x - 14, top, 6, FLOOR - top, STONE[5]); c.rect(x + 8, top, 6, FLOOR - top, STONE[1]); c.rect(x - 18, top - 8, 36, 8, STONE[4]); c.rect(x - 18, FLOOR - 10, 36, 10, STONE[4]) }
function water(c, y0, cols) { for (let y = y0; y < H; y++) for (let x = 0; x < W; x++) c.px(x, y, (y + Math.floor(x / 23)) % 9 === 0 ? cols[1] : cols[0]) }

// the 11 stages: [id, far(c), mid(c), floor colours, foreground(c)]
const STAGES = {
  prologue_ruin: {
    far: (c) => { c.rect(0, 0, W, FLOOR, SEA[0]); c.dither(0, 0, W, 90, SEA[0], "#121212", 0.5); c.hline(0, 120, W, DUST[1]); rockface(c, ROCK, 1); c.rect(0, 0, W, 118, SEA[0]); c.dither(0, 60, W, 58, SEA[0], SEA[1], 0.18); arch(c, 470, 40, 50, SEA[1]) },
    mid: (c) => { column(c, 150, 70); c.poly([250, FLOOR, 300, 150, 360, 160, 330, FLOOR], STONE[3]); crystals(c, 540, FLOOR - 2, 3) },
    floor: [ROCK[2], ROCK[3], BONE[0]],
    front: (c) => { c.poly([0, 0, 60, 0, 30, 70, 0, 110], ROCK[0]); c.poly([W, 0, W - 40, 0, W - 20, 60, W, 90], ROCK[0]) },
  },
  ruins_hall: {
    far: (c) => { courses(c); for (const x of [110, 320, 530]) arch(c, x, 30, 50, "#182828") },
    mid: (c) => { column(c, 215, 40); column(c, 425, 40); c.poly([60, FLOOR, 120, 170, 170, 176, 140, FLOOR], STONE[3]) },
    floor: [STONE[2], STONE[3], STONE[4]],
    front: (c) => { c.rect(0, 0, 26, H, STONE[0]); c.rect(W - 26, 0, 26, H, STONE[0]); c.rect(0, 0, W, 14, STONE[0]) },
  },
  ruins_corridor: {
    far: (c) => { courses(c, true); c.rect(250, 40, 140, FLOOR - 40, STONE[0]); c.rect(270, 60, 100, FLOOR - 60, "#182828") },
    mid: (c) => { c.poly([0, 60, 200, 110, 210, FLOOR, 0, FLOOR], STONE[3]); c.poly([W, 50, 430, 120, 420, FLOOR, W, FLOOR], STONE[2]); for (let i = 0; i < 9; i++) c.rect(150 + i * 40, FLOOR - 10 - (i % 3) * 4, 16, 10, STONE[4]) },
    floor: [STONE[1], STONE[3], BONE[0]],
    front: (c) => { c.poly([0, 0, W, 0, W, 30, 400, 22, 240, 40, 0, 24], STONE[0]) },
  },
  ruins_shrine: {
    far: (c) => { courses(c); arch(c, 320, 20, 80, "#121212"); c.ellipse(320, 100, 26, 26, DUST[0]); c.ellipse(320, 100, 18, 18, DUST[1], true) },
    mid: (c) => { c.rect(250, 150, 140, 54, STONE[4]); c.rect(250, 150, 140, 8, STONE[5]); c.poly([140, FLOOR, 170, 120, 200, FLOOR], MOSS[0]); for (let i = 0; i < 5; i++) c.line(150 + i * 10, FLOOR, 180 + i * 6, 130 + i * 5, MOSS[1], 2); crystals(c, 470, FLOOR - 2, 4) },
    floor: [STONE[2], STONE[3], MOSS[0]],
    front: (c) => { c.rect(0, 0, 30, H, STONE[0]); c.rect(W - 30, 0, 30, H, STONE[0]); for (let i = 0; i < 6; i++) c.line(30, 40 + i * 30, 50, 60 + i * 30, MOSS[1], 2) },
  },
  tidecaves_tunnel: {
    far: (c) => { rockface(c, ROCK, 3); cave(c, 330, 50, 70, WET[0]); cave(c, 330, 90, 40, WET[1]) },
    mid: (c) => { for (let i = 0; i < 12; i++) { const x = 20 + i * 52; c.poly([x - 8, 0, x + 8, 0, x, 30 + (i * 13) % 50], ROCK[2]) } c.poly([0, 120, 120, 150, 140, FLOOR, 0, FLOOR], ROCK[3]) },
    floor: [WET[0], WET[1], ROCK[2]],
    front: (c) => { c.poly([0, 0, 90, 0, 40, 80, 0, 160], ROCK[0]); c.poly([W, 0, W - 80, 0, W - 30, 100, W, 140], ROCK[0]) },
  },
  tidecaves_pool: {
    far: (c) => { rockface(c, ROCK, 4); cave(c, 200, 70, 60, WET[0]) },
    mid: (c) => { c.ellipse(420, 196, 150, 18, SEA[0]); c.ellipse(420, 196, 140, 12, SEA[1]); for (let i = 0; i < 8; i++) c.px(320 + i * 25, 192 + (i % 3) * 3, DUST[2]); for (const [x, y] of [[120, 180], [560, 170]]) { c.ellipse(x, y, 20, 14, ROCK[3]); c.ellipse(x - 4, y - 4, 2, 2, BONE[1]) } },
    floor: [WET[0], WET[1], SEA[1]],
    front: (c) => { c.rect(0, 0, W, 18, ROCK[0]); for (let i = 0; i < 16; i++) c.poly([i * 40, 18, i * 40 + 20, 18, i * 40 + 10, 40 + (i % 3) * 10], ROCK[0]) },
  },
  tidecaves_grotto: {
    far: (c) => { rockface(c, ROCK, 5); cave(c, 320, 30, 140, "#121212"); glow(c, 320, 130, 120, 70, DUST[0], "#121212", 0.5) },
    mid: (c) => { crystals(c, 200, FLOOR - 2, 5); crystals(c, 400, FLOOR - 2, 4); c.ellipse(320, 140, 12, 12, DUST[1]); c.ellipse(320, 140, 6, 6, DUST[3]) },
    floor: [ROCK[1], WET[0], DUST[0]],
    front: (c) => { c.poly([0, 0, 120, 0, 60, 120, 0, 200], ROCK[0]); c.poly([W, 0, W - 120, 0, W - 60, 120, W, 200], ROCK[0]) },
  },
  // boss arenas: the Root-Mother's ossuary well and the Moonwatch temple (Ruins); the Matriarch's tide pool and the
  // Tidewarden's grotto (Tidecaves). Bosses take two ranks, so the centre stays open.
  boss_ossuary_well: {
    far: (c) => { courses(c, true); c.ellipse(320, 60, 200, 40, STONE[0]); for (let i = 0; i < 30; i++) c.ellipse(140 + (i * 47) % 360, 40 + (i * 13) % 50, 4, 3, BONE[0]) },
    mid: (c) => { c.ellipse(320, 190, 120, 20, STONE[4]); c.ellipse(320, 188, 104, 14, STONE[0]); for (let i = 0; i < 9; i++) c.line(230 + i * 22, 190, 240 + i * 18, 120 - (i % 4) * 14, MOSS[i % 2], 3) },
    floor: [STONE[1], BONE[0], MOSS[0]],
    front: (c) => { for (let i = 0; i < 10; i++) c.line(i * 70, H, i * 70 + 30, H - 60 - (i % 3) * 20, MOSS[0], 4) },
  },
  boss_moonwatch: {
    far: (c) => { courses(c); c.ellipse(320, 70, 64, 64, "#121212"); c.ellipse(320, 70, 64, 64, STONE[5], true); c.ellipse(320, 70, 40, 40, DUST[0]); c.ellipse(320, 70, 24, 24, DUST[2], true); for (const x of [120, 520]) column(c, x, 20) },
    mid: (c) => { c.rect(220, 176, 200, 28, STONE[4]); c.rect(220, 176, 200, 5, STONE[6]); for (let i = 0; i < 4; i++) c.rect(240 + i * 46, 160, 10, 16, STONE[5]) },
    floor: [STONE[2], STONE[4], DUST[0]],
    front: (c) => { c.rect(0, 0, W, 20, STONE[0]); c.rect(0, 0, 22, H, STONE[0]); c.rect(W - 22, 0, 22, H, STONE[0]) },
  },
  boss_tide_matriarch: {
    far: (c) => { rockface(c, ROCK, 7); cave(c, 320, 60, 180, SEA[0]); glow(c, 320, 150, 170, 50, SEA[1], SEA[0], 0.45) },
    mid: (c) => { c.ellipse(320, 200, 220, 26, SEA[0]); c.ellipse(320, 200, 200, 18, SEA[1]); for (let i = 0; i < 12; i++) c.px(140 + i * 30, 196 + (i % 2) * 4, DUST[2]); for (const x of [90, 550]) { c.ellipse(x, 170, 26, 34, ROCK[3]); c.ellipse(x - 6, 150, 3, 3, BONE[1]) } },
    floor: [SEA[0], WET[1], ROCK[2]],
    front: (c) => { c.poly([0, 0, 100, 0, 30, 140, 0, 220], ROCK[0]); c.poly([W, 0, W - 100, 0, W - 30, 140, W, 220], ROCK[0]) },
  },
  boss_tidewarden_grotto: {
    far: (c) => { rockface(c, ROCK, 9); arch(c, 320, 10, 110, "#121212"); c.rect(300, 40, 40, 164, SEA[0]); c.dither(300, 40, 40, 164, SEA[0], SEA[1], 0.3) },
    mid: (c) => { c.rect(250, 186, 140, 18, STONE[4]); for (const x of [220, 420]) { c.rect(x - 8, 120, 16, 66, STONE[3]); c.ellipse(x, 116, 10, 6, DUST[1]) } },
    floor: [ROCK[1], STONE[3], SEA[1]],
    front: (c) => { c.rect(0, 0, W, 16, ROCK[0]); c.poly([0, 16, 80, 16, 20, 120], ROCK[0]); c.poly([W, 16, W - 80, 16, W - 20, 120], ROCK[0]) },
  },
}
function floorStrip(c, cols, id) {
  for (let y = FLOOR; y < H; y++) for (let x = 0; x < W; x++) {
    const d = (y - FLOOR) / (H - FLOOR), h = hash(x >> 2, y >> 1)
    c.px(x, y, h < 0.12 ? cols[2] : d < 0.12 || (h < 0.5 && (x + y) % 3 === 0) ? cols[1] : cols[0])
  }
  c.hline(0, FLOOR, W, cols[1])
  if (id.startsWith("tide") || id === "boss_tide_matriarch") water(c, H - 20, [cols[0], cols[2]])
}
for (const [id, S] of Object.entries(STAGES))
  scene("backdrop_" + id, { w: W, h: H, bg: "k", layers: true },
    layer("far_wall", (c) => S.far(c)),
    layer("mid_props", (c) => S.mid(c)),
    layer("floor_strip", (c) => floorStrip(c, S.floor, id)),
    layer("foreground_frame", (c) => S.front(c)))
