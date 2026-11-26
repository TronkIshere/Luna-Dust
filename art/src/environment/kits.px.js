// Canto I environment kits (#107, spec §5.4, Lore XIII-I and XIII-J §7): four 32x32 tile kits (coast cliff, ancient
// ruins, tidecaves, Sanctuary street and guild-hall interior), five damage overlay sets, props with damage variants,
// four light masks, two fog layers and three generated rooms per kit. Close three-quarter top-down; light from the
// upper left; the four light tones are Godot overlays, so everything is drawn at neutral light.
pal({ k: "#060707" })
const T = 32

// ---- materials (Lore XIII-I §2 ramps, dark -> light) ----------------------------------------------------------------
const STONE = ["#121212", "#363636", "#5A5A4E", "#AEAEA2"]
const WOOD = ["#1E1712", "#2E2219", "#4A3626", "#6B5238"]
const CLOTH = ["#2A0808", "#580808", "#880808", "#A3463A"]
const RUST = ["#1A1512", "#3A2A20", "#6B3A22", "#8C5A38"]
const MOSS = ["#1C2420", "#2E3A30", "#4F5A3A", "#6E7A50"]
const BRASS = ["#3A2E18", "#6B5A30", "#8C7A4A", "#B8862B"]
const CANDLE = ["#6B3A22", "#A5612A", "#D9A441", "#F0D58A"]
const DUST = ["#2E4A48", "#5E8F8C", "#8FC7C4", "#C6E6E2"]
const BONE = ["#3E3A32", "#6E6A5C", "#AEAEA2", "#C9C4B0"]
const WET = ["#182828", "#284848", "#385858", "#8FA3A8"]

// a kit: floor and wall styles and its colours (each kit sheet stays within 16 colours)
const KITS = {
  cliff: { floor: "rock", wall: "rough", base: ["#121212", "#232624", "#363636", "#5A5A4E"], soil: BONE, plant: MOSS, accent: DUST, sea: ["#1C2420", "#2E4A48"] },
  ruins: { floor: "flag", wall: "course", base: ["#121212", "#1E1E1E", "#363636", "#424242"], soil: BONE, plant: MOSS, accent: DUST, edge: "#5A5A4E" },
  tidecaves: { floor: "wet", wall: "cave", base: ["#121212", "#1E1E1E", "#232624", "#363636"], soil: WET, plant: MOSS, accent: DUST, sea: ["#1C2420", "#2E4A48"] },
  sanctuary: { floor: "cobble", wall: "timber", base: ["#121212", "#232624", "#363636", "#5A5A4E"], soil: WOOD, plant: BONE, accent: CANDLE, plaster: ["#6E6A5C", "#AEAEA2"] },
}

function hash(x, y) { let h = (x * 374761393 + y * 668265263) >>> 0; h = ((h ^ (h >>> 13)) * 1274126177) >>> 0; return (h >>> 8) / 16777216 }
function rnd(seed) { let s = seed >>> 0; return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296) }

// ---- floors -------------------------------------------------------------------------------------------------------
function floor(c, K, seed, alt) {
  const [n, d, m, l] = K.base
  c.rect(0, 0, T, T, d)
  if (K.floor === "rock") {                                    // packed dirt with rock slabs breaking through, tufts of grass
    c.rect(0, 0, T, T, K.soil[0])
    for (let y = 0; y < T; y++) for (let x = 0; x < T; x++) if (hash(x + seed * 13, y) < 0.08) c.px(x, y, K.soil[1])
    const r = rnd(seed + 5)
    for (let i = 0; i < 2 + (seed % 2); i++) {
      const x = Math.floor(r() * 22), y = Math.floor(r() * 22), w = 7 + Math.floor(r() * 8), h = 5 + Math.floor(r() * 5)
      c.poly([x + 2, y, x + w, y + 1, x + w - 1, y + h, x, y + h - 1], m); c.hline(x + 2, y, w - 3, l)
    }
  }
  if (K.floor === "flag") {                                    // flagstones in offset courses
    const rows = K.floor === "flag" ? [[0, 10], [10, 11], [21, 11]] : [[0, 13], [13, 9], [22, 10]]
    rows.forEach(([y, h], r) => {
      let x = (r % 2) * -7 - (seed * 5) % 9, i = 0
      while (x < T) {
        const w = (K.floor === "flag" ? 10 : 8) + ((seed + r * 3 + i) * 7) % (K.floor === "flag" ? 7 : 11)
        const jag = K.floor === "rock" ? Math.floor(hash(seed + r, i) * 3) : 0
        c.rect(x + 1, y + 1 + jag, w - 1, h - 1 - jag, m)
        c.hline(x + 1, y + 1 + jag, w - 2, K.edge || l); c.vline(x + 1, y + 1 + jag, h - 2 - jag, K.floor === "flag" ? (K.edge || l) : m)
        x += w; i++
      }
    })
  } else if (K.floor === "wet") {                             // wet rock with shallow puddles catching the light
    for (let y = 0; y < T; y += 4) for (let x = 0; x < T; x += 4) if (hash(x + seed * 31, y) < 0.45) c.rect(x, y, 4, 4, m)
    for (let y = 0; y < T; y++) for (let x = 0; x < T; x++) if (hash(x * 3 + seed, y * 5) < 0.03) c.px(x, y, l)
    if (seed % 2 === 0) { c.ellipse(10 + seed * 3, 20, 7, 3, K.soil[0]); c.hline(6 + seed * 3, 19, 6, K.soil[2]) }
  } else if (K.floor === "cobble") {                          // round cobbles in rows, dark joints
    for (let r = 0; r < 4; r++) for (let i = -1; i < 5; i++) {
      const x = i * 8 + (r % 2) * 4 + Math.floor(hash(i, r + seed) * 2), y = r * 8
      c.ellipse(x + 4, y + 4, 3, 3, hash(i + 9, r + seed) < 0.5 ? m : K.base[2]); c.px(x + 3, y + 2, l)
    }
  }
  if (alt === 1) {                                            // kit-specific floor detail
    if (K.floor === "rock") { for (const [x, y] of [[6, 8], [20, 14], [12, 24], [26, 26]]) { c.vline(x, y, 3, K.plant[2]); c.px(x + 1, y + 1, K.plant[3]) } }
    if (K.floor === "flag") { c.ellipse(10, 20, 5, 3, K.base[3]); c.ellipse(9, 19, 3, 2, K.edge); c.hline(5, 23, 11, n) }
    if (K.floor === "wet") { c.ellipse(16, 16, 10, 5, K.soil[0]); c.ellipse(16, 16, 8, 3, K.soil[1]); c.hline(12, 14, 6, K.soil[2]); c.px(18, 15, K.accent[2]) }
    if (K.floor === "cobble") { c.rect(0, 0, T, T, K.soil[1]); for (let x = 0; x < T; x += 8) { c.vline(x, 0, T, K.soil[0]); c.vline(x + 1, 0, T, K.soil[2]) } c.hline(0, 15, T, K.soil[0]) }
  }
  if (alt === 2) {                                            // a second detail: bones and dust / shells / a glowing chip / a worn plank
    if (K.floor === "cobble") { c.rect(0, 0, T, T, K.soil[1]); for (let x = 0; x < T; x += 8) c.vline(x, 0, T, K.soil[0]); c.rect(9, 9, 6, 2, K.soil[3]); c.hline(0, 23, T, K.soil[0]) }
    else { c.line(6, 22, 16, 18, K.soil[2], 2); c.px(6, 21, K.soil[3]); c.ellipse(22, 12, 2, 1, K.soil[3]); c.px(25, 24, K.accent[1]) }
  }
}

// ---- walls --------------------------------------------------------------------------------------------------------
function wallFace(c, K, v) {
  const [n, d, m, l] = K.base
  c.rect(0, 0, T, T, d)
  if (K.wall === "course") {
    for (let r = 0; r < 4; r++) for (let x = -((r % 2) * 8) - v * 3; x < T; x += 16) { c.rect(x + 1, r * 8 + 1, 14, 6, m); c.hline(x + 1, r * 8 + 1, 14, l) }
  } else if (K.wall === "rough" || K.wall === "cave") {
    for (let y = 0; y < T; y += 3) for (let x = 0; x < T; x += 5) {
      const h = hash(x + v * 17, y)
      if (h < 0.55) c.rect(x + Math.floor(h * 3), y, 5, 3, h < 0.2 ? l : m)
    }
    if (K.wall === "cave") { for (const [x, y] of [[5, 22], [20, 26], [26, 12]]) { c.ellipse(x, y, 2, 1, K.soil[3]); c.px(x, y - 1, K.base[0]) } if (v === 1) c.vline(16, 0, 10, K.soil[2]) }
  } else if (K.wall === "timber") {
    c.rect(0, 0, T, T, K.plaster[0]); c.dither(0, 0, T, T, K.plaster[0], K.plaster[1], 0.12)
    c.rect(0, 0, T, 3, K.soil[1]); c.rect(0, T - 3, T, 3, K.soil[1]); c.rect(v === 1 ? 14 : 2, 3, 3, T - 6, K.soil[2])
    if (v === 2) c.line(4, 4, 27, 27, K.soil[2], 2)
  }
  c.hline(0, T - 1, T, n)
}
function wallTop(c, K) { c.rect(0, 0, T, T, K.base[0]); c.hline(0, 0, T, K.base[1]); c.hline(0, T - 1, T, K.base[2]) }
function decor(c, K, kit) {
  wallFace(c, K, 0)
  if (kit === "ruins") { for (const [x, y] of [[6, 10], [12, 10], [18, 11], [24, 10], [9, 18], [17, 18]]) { c.rect(x, y, 3, 4, K.base[0]); c.px(x + 1, y + 1, K.accent[0]) } }  // pre-event inscription
  if (kit === "tidecaves") for (let j = 0; j < 3; j++) c.line(8 + j * 6, 6, 12 + j * 6, 24, K.base[0], 1)                                           // merfolk claw marks
  if (kit === "cliff") { c.line(4, 4, 14, 20, K.base[0]); c.line(14, 20, 12, 30, K.base[0]); c.px(10, 12, K.accent[1]) }                            // a crack with a dust glint
  if (kit === "sanctuary") { c.rect(8, 6, 16, 12, K.soil[1]); c.rect(9, 7, 14, 10, BONE[2]); for (let y = 9; y < 16; y += 2) c.hline(11, y, 9, BONE[0]) } // the contract board
}
function door(c, K) { wallFace(c, K, 0); c.rect(7, 4, 18, 28, K.base[0]); c.rect(8, 5, 16, 27, "#060707"); c.hline(6, 3, 20, K.edge || K.base[3]) }
function corner(c, K, type) {
  if (type === "outer_l" || type === "outer_r") { wallTop(c, K); const x = type === "outer_l" ? 0 : T - 4; c.rect(x, 0, 4, T, K.base[1]) }
  else if (type === "inner_l" || type === "inner_r") { floor(c, K, 0, 0); const x = type === "inner_l" ? 0 : T - 8; c.rect(x, 0, 8, 8, K.base[0]) }
  else { floor(c, K, 1, 0); c.ellipse(T, T, 22, 22, K.base[0]); c.ellipse(T, T, 21, 21, K.base[1], true) }
}
function pillar(c, K, part) {
  if (part === "top") { floor(c, K, 2, 0); c.ellipse(16, 18, 11, 6, K.base[1]); c.ellipse(15, 17, 9, 4, K.base[2]); c.px(12, 15, K.edge || K.base[3]) }
  else { floor(c, K, 3, 0); c.rect(7, 0, 18, 26, K.base[2]); c.rect(7, 0, 4, 26, K.edge || K.base[3]); c.rect(21, 0, 4, 26, K.base[1]); c.rect(5, 24, 22, 4, K.base[1]) }
}
function edge(c, K) { floor(c, K, 0, 0); c.rect(0, 0, T, 4, K.base[0]); c.dither(0, 4, T, 3, K.base[0], K.base[1], 0.5) }

const TILE_NAMES = ["floor_0", "floor_1", "floor_2", "floor_3", "floor_detail_1", "floor_detail_2", "wall_top", "wall_face_0", "wall_face_1",
  "wall_face_2", "wall_decor", "door", "corner_outer_l", "corner_outer_r", "corner_inner_l", "corner_inner_r", "corner_round", "pillar_top",
  "pillar_base", "edge"]
function drawTile(c, K, kit, name) {
  if (name.startsWith("floor_detail")) return floor(c, K, 1, +name.slice(-1))
  if (name.startsWith("floor_")) return floor(c, K, +name.slice(-1), 0)
  if (name === "wall_top") return wallTop(c, K)
  if (name.startsWith("wall_face")) return wallFace(c, K, +name.slice(-1))
  if (name === "wall_decor") return decor(c, K, kit)
  if (name === "door") return door(c, K)
  if (name.startsWith("corner_")) return corner(c, K, name.slice(7))
  if (name.startsWith("pillar_")) return pillar(c, K, name.slice(7))
  return edge(c, K)
}
for (const [kit, K] of Object.entries(KITS)) {
  for (const name of TILE_NAMES) sprite(kit + "_" + name, { w: T, h: T }, (c) => drawTile(c, K, kit, name))
  sheet(kit + "_tiles", TILE_NAMES.map((n) => kit + "_" + n), { cols: 10, pad: 0 })
}

// ---- damage overlays: 5 sets of 7 tiles, transparent except the damage --------------------------------------------
const OVERLAYS = {
  cracks: (c, v) => { const r = rnd(v + 1); let x = 4 + v * 3, y = 2; for (let i = 0; i < 6; i++) { const nx = x + Math.floor(r() * 9) - 3, ny = y + 5; c.line(x, y, nx, ny, "#121212"); x = nx; y = ny } if (v > 3) c.line(20, 4, 26, 18, "#121212") },
  rubble: (c, v) => { const r = rnd(v + 11); for (let i = 0; i < 3 + v; i++) { const x = 4 + Math.floor(r() * 24), y = 6 + Math.floor(r() * 22); c.ellipse(x, y, 2 + Math.floor(r() * 2), 1 + Math.floor(r() * 2), STONE[1]); c.px(x - 1, y - 1, STONE[2]) } },
  roots: (c, v) => { const r = rnd(v + 21); for (let i = 0; i < 2 + (v % 3); i++) { let x = Math.floor(r() * 32), y = 0; while (y < 32) { const nx = x + Math.floor(r() * 5) - 2; c.line(x, y, nx, y + 4, MOSS[1]); x = nx; y += 4 } } if (v > 4) { c.px(16, 16, DUST[1]); c.px(17, 16, DUST[2]) } },
  tide: (c, v) => { c.ellipse(16, 18, 6 + v, 3 + (v % 3), WET[0]); c.hline(12, 17, 6 + v, WET[2]); for (let i = 0; i < v; i++) c.px(6 + i * 4, 6 + (i % 3) * 5, BONE[2]) },
  soot: (c, v) => { c.dither(4, 4 + v, 24 - v * 2, 20 - v, "#1E1E1E", "#121212", 0.35); if (v % 2) c.ellipse(20, 22, 3, 2, CLOTH[1]) },
}
for (const [set, draw] of Object.entries(OVERLAYS)) anim("overlay_" + set, { w: T, h: T, frames: 7, fps: 1 }, (c) => draw(c, c.frame))

// ---- props: 3 states each (intact, damaged, broken); sizes in tiles --------------------------------------------------
// box: a shaded block lit from the upper left; mat = a 4-tone ramp
function box(c, x, y, w, h, mat, top = 3) { c.rect(x, y, w, h, mat[1]); c.rect(x, y, w, top, mat[3]); c.rect(x, y + top, 2, h - top, mat[2]); c.rect(x + w - 2, y + top, 2, h - top, mat[0]) }
function cracks(c, x, y, w, h, v) { if (v >= 1) { c.line(x + w / 3, y + 2, x + w / 2, y + h - 3, "#121212"); c.px(x + w / 2 + 1, y + h / 2, "#121212") } if (v >= 2) c.line(x + 2, y + h / 2, x + w - 3, y + h / 3, "#121212") }
function debris(c, x, y, w, mat, n) { for (let i = 0; i < n; i++) { c.rect(x + ((i * 7) % w), y + (i % 2) * 2, 3, 2, mat[1]); c.px(x + ((i * 7) % w), y + (i % 2) * 2, mat[3]) } }
const PROPS = {
  // Lore XVIII §11 (prologue) and the Sanctuary set pieces
  ember_pile: [1, 1, (c, v) => { c.ellipse(16, 24, 12, 5, STONE[1]); c.ellipse(16, 23, 8, 3, v === 2 ? STONE[2] : CANDLE[0]); if (v < 2) { c.px(14, 22, CANDLE[2]); c.px(18, 22, CANDLE[3 - v]) } }],
  fallen_altar: [2, 1, (c, v) => { box(c, 6, 10, 52, 16, STONE); c.rect(10, 6, 12, 6, STONE[2]); cracks(c, 6, 10, 52, 16, v); if (v === 2) debris(c, 8, 27, 48, STONE, 6) }],
  chest: [1, 1, (c, v) => { box(c, 5, 10, 22, 16, WOOD); c.rect(5, 15, 22, 2, RUST[2]); c.rect(14, 15, 4, 5, v ? RUST[1] : BRASS[3]); if (v === 2) { c.rect(5, 6, 22, 5, WOOD[2]); c.rect(7, 11, 18, 4, "#060707") } }],
  trapdoor: [1, 1, (c, v) => { c.rect(3, 3, 26, 26, WOOD[1]); for (let x = 5; x < 28; x += 6) c.vline(x, 3, 26, WOOD[0]); c.rect(10, 12, 12, 8, RUST[1]); c.line(11, 13, 20, 18, DUST[1]); if (v) cracks(c, 3, 3, 26, 26, v) }],
  cart: [2, 1, (c, v) => { box(c, 6, 6, 44, 14, WOOD); c.ellipse(14, 24, 6, 6, WOOD[0]); c.ellipse(14, 24, 4, 4, WOOD[2], true); c.ellipse(42, 24, 6, 6, WOOD[0]); if (v) cracks(c, 6, 6, 44, 14, v); if (v === 2) debris(c, 50, 22, 12, WOOD, 3) }],
  carved_rock: [1, 1, (c, v) => { c.ellipse(16, 18, 12, 11, STONE[1]); c.ellipse(14, 15, 9, 7, STONE[2]); for (const y of [12, 16, 20]) c.hline(10, y, 10, STONE[0]); c.px(18, 14, DUST[2]); cracks(c, 6, 8, 20, 20, v) }],
  sign: [1, 1, (c, v) => { c.rect(15, 14, 2, 18, WOOD[0]); box(c, 3, 2, 26, 14, WOOD, 2); if (v === 1) { for (const x of [7, 11, 15, 19, 23]) c.rect(x, 7, 2, 5, BRASS[3]) } if (v === 2) c.line(4, 4, 27, 14, "#121212") }],
  fireplace: [3, 2, (c, v) => { box(c, 4, 6, 88, 54, STONE); c.rect(28, 26, 40, 30, "#060707"); if (v === 0) { c.ellipse(48, 52, 14, 4, STONE[1]); c.ellipse(48, 51, 10, 2, BONE[1]) } if (v >= 1) { c.ellipse(48, 50, 12, 6, DUST[0]); c.poly([38, 54, 48, 30, 58, 54], DUST[1]); c.poly([43, 54, 48, 38, 53, 54], DUST[2]); c.px(48, 44, DUST[3]) } if (v === 2) cracks(c, 4, 6, 88, 20, 2) }],
  table_broken: [2, 1, (c, v) => { box(c, 4, 6, 56, 12, WOOD); c.rect(8, 18, 3, 10, WOOD[0]); if (v < 2) c.rect(52, 18, 3, 10, WOOD[0]); cracks(c, 4, 6, 56, 12, v) }],
  chair: [1, 1, (c, v) => { if (v === 2) { c.rect(4, 22, 22, 5, WOOD[1]); c.rect(4, 16, 4, 8, WOOD[2]); return } box(c, 8, 4, 16, 14, WOOD, 2); c.rect(8, 18, 16, 4, CLOTH[1]); c.rect(9, 22, 2, 8, WOOD[0]); c.rect(21, 22, 2, 8, WOOD[0]); if (v) c.rect(8, 18, 6, 4, CLOTH[0]) }],
  // Lore XIII-I §3 (furniture)
  long_table: [4, 2, (c, v) => { box(c, 4, 10, 120, 34, WOOD); for (let x = 14; x < 120; x += 22) { c.ellipse(x, 22, 4, 2, BONE[2]); c.px(x, 21, BONE[3]) } c.rect(60, 14, 2, 6, CANDLE[2]); cracks(c, 4, 10, 120, 34, v); if (v === 2) debris(c, 10, 48, 100, WOOD, 8) }],
  bed: [2, 3, (c, v) => { box(c, 4, 4, 56, 88, WOOD); c.rect(8, 10, 48, 76, CLOTH[1]); c.rect(8, 10, 48, 14, BONE[2]); if (v) c.ellipse(32, 54, 8, 5, CLOTH[0]); if (v === 2) c.rect(8, 40, 48, 46, CLOTH[2]) }],
  bookshelf: [2, 3, (c, v) => { box(c, 4, 4, 56, 88, WOOD); for (let y = 14; y < 88; y += 18) { c.rect(8, y, 48, 12, "#060707"); for (let x = 9; x < 54; x += 4) c.rect(x, y + 2 + ((x * 3) % 3), 3, 10 - ((x * 3) % 3), [CLOTH[1], BONE[1], MOSS[2], WOOD[3]][x % 4]) } if (v) debris(c, 6, 90, 50, BONE, 4); if (v === 2) c.dither(6, 6, 52, 40, WOOD[1], "#121212", 0.4) }],
  portrait: [1, 2, (c, v) => { box(c, 4, 4, 24, 40, BRASS, 2); c.rect(7, 8, 18, 32, BONE[0]); c.ellipse(16, 20, 5, 7, BONE[1]); if (v === 1) c.line(10, 14, 22, 32, CLOTH[1]); if (v === 2) c.rect(7, 8, 18, 32, CLOTH[0]) }],
  carpet: [3, 4, (c, v) => { c.rect(4, 4, 88, 120, CLOTH[1]); c.box(8, 8, 80, 112, CLOTH[3]); c.box(12, 12, 72, 104, CLOTH[2]); if (v) c.ellipse(48, 70, 16, 10, CLOTH[0]); if (v === 2) c.rect(4, 4, 88, 22, CLOTH[0]) }],
  candelabra: [1, 2, (c, v) => { if (v === 2) { c.rect(2, 52, 28, 4, BRASS[2]); c.px(28, 51, CANDLE[0]); return } c.rect(14, 16, 4, 44, BRASS[2]); c.rect(8, 56, 16, 4, BRASS[1]); c.hline(6, 18, 20, BRASS[3]); for (const x of [6, 15, 25]) { c.rect(x, 10, 2, 8, BONE[3]); if (v === 0) c.px(x, 8, CANDLE[3]) } }],
  hanging_lamp: [1, 2, (c, v) => { c.vline(16, 0, 20, RUST[1]); c.rect(10, 20, 12, 14, RUST[2]); c.rect(12, 23, 8, 8, v === 0 ? CANDLE[2] : "#121212"); if (v === 2) c.line(10, 34, 22, 20, "#121212") }],
  strongbox: [2, 1, (c, v) => { box(c, 4, 8, 56, 20, WOOD); c.rect(4, 14, 56, 3, RUST[2]); c.rect(28, 14, 6, 6, v ? RUST[1] : BRASS[3]); if (v === 2) { c.rect(6, 4, 52, 5, WOOD[2]); c.rect(8, 9, 48, 4, "#060707") } }],
  door_wood: [1, 2, (c, v) => { box(c, 2, 2, 28, 60, WOOD, 2); for (let x = 7; x < 28; x += 6) c.vline(x, 4, 56, WOOD[0]); c.rect(22, 32, 3, 3, v === 0 ? BRASS[3] : RUST[2]); if (v === 1) c.rect(2, 2, 6, 60, "#060707"); if (v === 2) { c.line(4, 10, 26, 50, "#060707", 3) } }],
  stairs: [3, 3, (c, v) => { for (let i = 0; i < 6; i++) box(c, 4 + i * 2, 8 + i * 14, 88 - i * 4, 14, STONE, 3); if (v) debris(c, 20, 80, 50, STONE, 6); if (v === 2) c.rect(40, 30, 30, 40, "#060707") }],
  window: [2, 2, (c, v) => { box(c, 4, 4, 56, 56, STONE); c.rect(12, 10, 40, 44, v === 2 ? WOOD[1] : DUST[0]); if (v === 0) { c.line(12, 10, 52, 54, DUST[1]); c.vline(32, 10, 44, STONE[1]) } if (v === 1) { c.line(14, 12, 24, 30, DUST[2]); c.line(40, 20, 50, 40, DUST[2]) } if (v === 2) for (let y = 14; y < 52; y += 9) c.hline(12, y, 40, WOOD[0]) }],
  // ruins and the dust
  fallen_column: [2, 2, (c, v) => { c.poly([4, 40, 52, 16, 60, 26, 12, 50], STONE[2]); c.poly([4, 40, 52, 16, 54, 20, 6, 44], STONE[3]); c.ellipse(56, 22, 6, 8, STONE[1]); cracks(c, 10, 20, 40, 24, v); if (v === 2) debris(c, 10, 52, 44, STONE, 7) }],
  crystal_cluster: [1, 1, (c, v) => { for (const [x, h] of [[10, 14], [16, 22 - v * 4], [22, 12]]) { c.poly([x - 3, 30, x + 3, 30, x, 30 - h], DUST[1]); c.vline(x, 31 - h, h - 1, DUST[3 - (v === 2 ? 1 : 0)]) } if (v === 2) debris(c, 4, 28, 24, DUST, 3) }],
  bone_pile: [1, 1, (c, v) => { c.ellipse(16, 24, 12, 5, BONE[1]); for (let i = 0; i < 4 + v; i++) c.line(6 + i * 4, 26 - (i % 2) * 4, 12 + i * 4, 20 + (i % 3), BONE[2], 2); c.ellipse(12, 18, 4, 3, BONE[3]) }],
  stele: [1, 2, (c, v) => { box(c, 6, 6, 20, 52, STONE); for (let y = 14; y < 50; y += 6) c.hline(10, y, 12, STONE[0]); c.px(16, 10, DUST[2]); cracks(c, 6, 6, 20, 52, v); if (v === 2) debris(c, 4, 58, 24, STONE, 3) }],
  root_bed: [2, 2, (c, v) => { c.ellipse(32, 44, 28, 14, MOSS[0]); for (let i = 0; i < 7; i++) c.line(10 + i * 7, 52, 20 + i * 4, 30 - (i % 3) * 6, MOSS[1 + (i % 2)], 2); c.ellipse(32, 40, 6, 5, v === 0 ? DUST[1] : MOSS[2]); if (v === 2) c.px(32, 40, DUST[3]) }],
  urn: [1, 1, (c, v) => { c.ellipse(16, 20, 9, 10, STONE[2]); c.rect(12, 6, 8, 5, STONE[2]); c.ellipse(13, 17, 3, 5, STONE[3]); if (v) cracks(c, 8, 10, 16, 20, v); if (v === 2) debris(c, 4, 28, 24, STONE, 4) }],
  well: [2, 2, (c, v) => { c.ellipse(32, 36, 24, 18, STONE[2]); c.ellipse(32, 34, 18, 12, "#060707"); c.ellipse(32, 34, 20, 14, STONE[3], true); if (v === 0) c.ellipse(32, 38, 10, 5, DUST[0]); if (v) cracks(c, 10, 22, 44, 30, v) }],
  // tidecaves
  barnacle_rock: [1, 1, (c, v) => { c.ellipse(16, 20, 13, 10, WET[1]); c.ellipse(13, 17, 8, 5, WET[2]); for (const [x, y] of [[9, 22], [20, 24], [24, 16], [12, 26]]) { c.ellipse(x, y, 2, 2, BONE[2]); c.px(x, y, BONE[0]) } cracks(c, 6, 12, 20, 16, v) }],
  tide_pool: [2, 2, (c, v) => { c.ellipse(32, 34, 28, 18, WET[1]); c.ellipse(32, 34, 24, 14, "#1C2420"); c.ellipse(32, 34, 20, 10, WET[0]); for (let i = 0; i < 3; i++) c.px(22 + i * 9, 30 + (i % 2) * 6, DUST[2 + (v === 0 ? 1 : 0)]); if (v === 2) c.hline(16, 34, 30, WET[3]) }],
  rotten_boat: [3, 2, (c, v) => { c.poly([6, 30, 90, 30, 80, 54, 16, 54], WOOD[1]); c.poly([6, 30, 90, 30, 88, 34, 8, 34], WOOD[3]); for (let x = 20; x < 80; x += 12) c.vline(x, 34, 18, WOOD[0]); if (v) c.rect(40, 36, 14, 12, "#060707"); if (v === 2) c.poly([60, 30, 90, 30, 84, 44], WOOD[0]) }],
  net: [2, 1, (c, v) => { for (let x = 4; x < 60; x += 6) c.line(x, 4, x + 4, 28, BONE[1]); for (let y = 6; y < 28; y += 6) c.hline(4, y, 56, BONE[1]); if (v === 2) c.rect(24, 8, 16, 14, "#060707") }],
  shell_heap: [1, 1, (c, v) => { for (let i = 0; i < 6 + v; i++) { const x = 6 + (i * 5) % 20, y = 16 + (i * 7) % 12; c.ellipse(x, y, 3, 2, BONE[2 + (i % 2)]); c.px(x, y, BONE[0]) } }],
  driftwood: [2, 1, (c, v) => { c.line(4, 22, 58, 14, WOOD[2], 4); c.line(4, 22, 58, 14, WOOD[3]); c.line(20, 18, 28, 8, WOOD[2], 2); if (v === 2) c.rect(28, 12, 4, 10, "#060707") }],
  coral_shard: [1, 1, (c, v) => { for (const [x, h] of [[9, 14], [15, 20], [22, 16]]) c.line(x, 30, x + 2, 30 - h, DUST[v === 2 ? 0 : 1], 2); c.px(17, 10, DUST[3]) }],
  // Sanctuary street and guild hall
  market_stall: [3, 2, (c, v) => { c.rect(6, 10, 84, 10, CLOTH[1]); for (let x = 6; x < 90; x += 12) c.rect(x, 10, 6, 10, CLOTH[3]); box(c, 10, 28, 76, 22, WOOD); c.rect(10, 20, 3, 30, WOOD[0]); c.rect(83, 20, 3, 30, WOOD[0]); if (v) c.rect(40, 10, 20, 10, "#060707"); if (v === 2) debris(c, 14, 54, 60, WOOD, 6) }],
  barrel: [1, 1, (c, v) => { c.ellipse(16, 18, 10, 12, WOOD[2]); c.ellipse(16, 8, 9, 4, WOOD[3]); for (const y of [12, 22]) c.hline(7, y, 18, RUST[2]); if (v) cracks(c, 8, 8, 16, 20, v) }],
  crate: [1, 1, (c, v) => { box(c, 4, 6, 24, 22, WOOD); c.line(6, 8, 26, 26, WOOD[0]); c.line(26, 8, 6, 26, WOOD[0]); if (v === 2) { c.rect(4, 6, 24, 6, "#060707"); debris(c, 4, 28, 24, WOOD, 3) } else cracks(c, 4, 6, 24, 22, v) }],
  bench: [2, 1, (c, v) => { box(c, 4, 12, 56, 8, WOOD, 2); c.rect(8, 20, 3, 8, WOOD[0]); c.rect(53, 20, 3, 8, WOOD[0]); if (v === 2) c.rect(30, 12, 6, 8, "#060707"); else cracks(c, 4, 12, 56, 8, v) }],
  counter: [3, 1, (c, v) => { box(c, 4, 4, 88, 24, WOOD); c.rect(20, 8, 4, 6, BONE[2]); c.rect(60, 6, 6, 8, CANDLE[1]); cracks(c, 4, 4, 88, 24, v) }],
  notice_board: [2, 2, (c, v) => { box(c, 4, 4, 56, 40, WOOD); for (const [x, y] of [[10, 10], [28, 12], [44, 9], [16, 26], [36, 28]]) c.rect(x, y, 10, 12, BONE[2 + (v === 2 ? -1 : 0)]); c.rect(14, 44, 4, 16, WOOD[0]); c.rect(46, 44, 4, 16, WOOD[0]) }],
  candle_rack: [2, 1, (c, v) => { box(c, 4, 18, 56, 10, WOOD); for (let x = 8; x < 58; x += 7) { c.rect(x, 8, 3, 10, BONE[3]); if (v < 2 && (x + v) % 2) c.px(x + 1, 6, CANDLE[3]) } }],
  lantern_post: [1, 2, (c, v) => { c.rect(15, 12, 3, 52, RUST[1]); c.rect(10, 2, 13, 12, RUST[2]); c.rect(12, 4, 9, 8, v === 0 ? CANDLE[2] : "#121212"); if (v === 2) c.line(10, 14, 22, 2, "#121212") }],
  memorial_stone: [1, 2, (c, v) => { box(c, 6, 10, 20, 48, STONE); for (let y = 16; y < 52; y += 5) c.hline(9, y, 14, STONE[0]); c.px(16, 13, CANDLE[2]); cracks(c, 6, 10, 20, 48, v) }],
  sack: [1, 1, (c, v) => { c.ellipse(16, 20, 10, 10, BONE[1]); c.rect(13, 6, 6, 6, BONE[1]); c.hline(12, 10, 8, RUST[1]); if (v) c.ellipse(20, 26, 3, 2, BONE[0]); if (v === 2) debris(c, 4, 28, 24, BONE, 4) }],
  recruit_table: [2, 1, (c, v) => { box(c, 4, 8, 56, 14, WOOD); c.rect(12, 10, 12, 6, BONE[3]); c.rect(36, 10, 4, 6, BRASS[2]); c.rect(8, 22, 3, 8, WOOD[0]); c.rect(53, 22, 3, 8, WOOD[0]); cracks(c, 4, 8, 56, 14, v) }],
}
const PROP_KIT = {
  cliff: ["ember_pile", "fallen_altar", "chest", "trapdoor", "cart", "carved_rock", "table_broken", "chair", "driftwood", "urn", "bone_pile"],
  ruins: ["fallen_column", "crystal_cluster", "bone_pile", "stele", "root_bed", "urn", "well", "stairs", "window", "portrait", "candelabra", "bookshelf"],
  tidecaves: ["barnacle_rock", "tide_pool", "rotten_boat", "net", "shell_heap", "driftwood", "coral_shard", "crystal_cluster", "hanging_lamp"],
  sanctuary: ["sign", "fireplace", "market_stall", "barrel", "crate", "bench", "counter", "notice_board", "candle_rack", "lantern_post", "memorial_stone",
    "sack", "recruit_table", "long_table", "bed", "carpet", "door_wood", "strongbox"],
}
for (const [name, [tw, th, draw]] of Object.entries(PROPS))
  anim("prop_" + name, { w: tw * T, h: th * T, frames: 3, fps: 1, outline: "k" }, (c) => draw(c, c.frame))

// ---- light masks (stepped rings, no smooth alpha) and fog layers ---------------------------------------------------
const MASK = 128
const MASKS = {
  lantern: (x, y) => Math.hypot(x - 64, y - 64) / 62,
  torch: (x, y) => Math.hypot(x - 64, y - 64) / (52 + Math.sin(Math.atan2(y - 64, x - 64) * 5) * 6),
  shaft: (x, y) => Math.max(Math.abs((x - y * 0.5) - 32) / 26, Math.abs(y - 64) / 64),
  dust_glow: (x, y) => Math.hypot(x - 64, y - 64) / 48,
}
const STEPS = ["#D2D2C6", "#AEAEA2", "#727266", "#4E4E42", "#232624"]
for (const [name, f] of Object.entries(MASKS)) sprite("light_" + name, { w: MASK, h: MASK }, (c) => {
  for (let y = 0; y < MASK; y++) for (let x = 0; x < MASK; x++) {
    const d = f(x, y)
    if (d >= 1) continue
    const band = Math.min(STEPS.length - 1, Math.floor(d * STEPS.length + ((x + y) % 2) * 0.35))   // checker at the band edges
    c.px(x, y, name === "dust_glow" && band < 2 ? DUST[3 - band] : STEPS[band])
  }
})
for (const [name, cols, density] of [["fog_low", ["#1A1F1E", "#232624"], 0.35], ["fog_high", ["#1C2420", "#2E3A30"], 0.2]])
  sprite(name, { w: 320, h: 180 }, (c) => {                   // tileable: a wavy band of dithered fog, transparent elsewhere
    for (let y = 0; y < 180; y++) for (let x = 0; x < 320; x++) {
      const wave = Math.sin((x / 320) * Math.PI * 4) * 12 + Math.sin((x / 320) * Math.PI * 2) * 8
      const t = 1 - Math.abs(y - 120 - wave) / 50
      if (t > 0 && hash(x, y) < t * density * 2) c.px(x, y, cols[hash(x + 7, y) < 0.5 ? 0 : 1])
    }
  })

// ---- generated rooms: 3 per kit from a seeded layout generator (20 x 11 tiles) -------------------------------------
const MAPCH = { W: "wall_top", F: "wall_face_0", G: "wall_face_1", H: "wall_face_2", R: "wall_decor", D: "door", f: "floor_0", g: "floor_1",
  h: "floor_2", j: "floor_3", u: "floor_detail_1", r: "floor_detail_2", P: "pillar_top", Q: "pillar_base", E: "edge" }
function generate(seed) {
  const r = rnd(seed * 7919), W = 20, H = 11, g = []
  for (let y = 0; y < H; y++) g.push(new Array(W).fill("W"))
  const carve = (x0, y0, w, h) => { for (let y = y0; y < y0 + h; y++) for (let x = x0; x < x0 + w; x++) if (x > 0 && y > 1 && x < W - 1 && y < H - 1) g[y][x] = "f" }
  const rooms = []
  for (let i = 0; i < 3 + Math.floor(r() * 2); i++) {         // overlapping chambers joined by corridors
    const w = 5 + Math.floor(r() * 7), h = 3 + Math.floor(r() * 4), x = 1 + Math.floor(r() * (W - w - 1)), y = 2 + Math.floor(r() * (H - h - 2))
    carve(x, y, w, h); rooms.push([x + Math.floor(w / 2), y + Math.floor(h / 2)])
  }
  for (let i = 1; i < rooms.length; i++) {
    const [ax, ay] = rooms[i - 1], [bx, by] = rooms[i]
    for (let x = Math.min(ax, bx); x <= Math.max(ax, bx); x++) carve(x, ay, 1, 2)
    for (let y = Math.min(ay, by); y <= Math.max(ay, by); y++) carve(bx, y, 2, 1)
  }
  for (let y = 1; y < H; y++) for (let x = 0; x < W; x++) {   // wall faces under floor-facing walls, floor variety, edges
    if (g[y][x] === "W" && y + 1 < H && g[y + 1][x] !== "W" && "fghjur".includes(g[y + 1][x])) g[y][x] = "FGHR"[Math.floor(r() * 4)]
  }
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) if (g[y][x] === "f") {
    const above = g[y - 1][x]
    g[y][x] = "FGHRD".includes(above) ? "E" : "fghjfghjur"[Math.floor(r() * 10)]
  }
  let doors = 0
  for (let x = 2; x < W - 2 && doors < 2; x++) if ("FGH".includes(g[2]?.[x] || "") && r() < 0.15) { g[2][x] = "D"; doors++ }
  for (let i = 0; i < 2; i++) {                                // a pillar pair where the floor allows it
    const x = 3 + Math.floor(r() * (W - 6)), y = 4 + Math.floor(r() * (H - 6))
    if ("fghjur".includes(g[y][x]) && "fghjur".includes(g[y + 1]?.[x] || "")) { g[y][x] = "P"; g[y + 1][x] = "Q" }
  }
  const props = []
  for (let i = 0; i < 6; i++) {
    const x = 1 + Math.floor(r() * (W - 2)), y = 3 + Math.floor(r() * (H - 4))
    if ("fghjur".includes(g[y][x])) props.push([x, y, Math.floor(r() * 3)])
  }
  return { rows: g.map((row) => row.join("")).join("\n"), props }
}
Object.keys(KITS).forEach((kit, k) => [1, 2, 3].forEach((seed, i) => {
  const room = generate(seed + k * 13), map = {}
  for (const [ch, name] of Object.entries(MAPCH)) map[ch] = kit + "_" + name
  const list = PROP_KIT[kit]
  scene(kit + "_room_" + "abc"[i], { w: 640, h: 352, bg: "k" }, (c) => {
    c.tilemap(room.rows, { map, size: T })
    room.props.forEach(([x, y, v], n) => {
      const name = list[(n + i * 3) % list.length], [tw, th] = PROPS[name]
      if (tw * T + x * T <= 640 && th * T + y * T <= 352) c.stamp("prop_" + name, x * T, y * T)   // rooms place props intact; the damage states are in each prop sheet
    })
  })
}))
