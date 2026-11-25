// Style slice (#292): Ancient Ruins hall, side-view combat backdrop (640x272, spec §4.3, D-46).
// Four layers (far wall, mid props, floor strip, foreground frame), built from the ruins kit's materials.
// Neutral light: the four light tones are overlays in Godot. Luna Dust palette only.
pal({
  k: "#060707", n: "#121212", d: "#1E1E1E", g: "#232624",
  a: "#182828", A: "#284848", z: "#385858",                       // dungeon air, back light
  i: "#363636", I: "#424242", o: "#5A5A4E", O: "#727266",
  b: "#96968A", B: "#AEAEA2",
  m: "#2E3A30", M: "#4F5A3A",
  t: "#5E8F8C", T: "#8FC7C4",
})
ramps("kndgiIoO", "aAz", "bB", "mM", "tT")
const W = 640, H = 272, FLOOR = 204

scene("ruins_backdrop_hall", { w: W, h: H, bg: "a", layers: true },
  layer("far_wall", (c) => {
    // stone courses with offset joints, lit tops; darker toward the floor
    for (let r = 0; r * 12 < FLOOR; r++) {
      const y = r * 12, off = (r % 2) * 16
      for (let x = -off; x < W; x += 32) {
        c.rect(x + 1, y + 1, 30, 10, r > 12 ? "d" : "g"); c.hline(x + 1, y + 1, 30, r > 12 ? "g" : "i")
      }
    }
    // three arches open onto the dark beyond; the back light comes through them
    for (const cx of [110, 320, 530]) {
      c.ellipse(cx, 64, 53, 45, "i", true); c.ellipse(cx, 64, 52, 44, "I", true)       // voussoir rim (lower half is covered below)
      c.rect(cx - 51, 64, 102, FLOOR - 64, "n"); c.ellipse(cx, 64, 51, 43, "n")
      c.rect(cx - 40, 80, 80, FLOOR - 80, "a"); c.ellipse(cx, 80, 40, 32, "a")
      c.rect(cx - 26, 96, 52, FLOOR - 96, "A"); c.ellipse(cx, 96, 26, 20, "A"); c.ellipse(cx, 104, 12, 8, "z")
      for (let k = 0; k < 9; k++) {                                             // keystones along the arch
        const ang = Math.PI * (k / 8), x = Math.round(cx - Math.cos(ang) * 52), y = Math.round(64 - Math.sin(ang) * 44)
        c.line(x, y, Math.round(cx - Math.cos(ang) * 58), Math.round(64 - Math.sin(ang) * 50), "g")
      }
    }
    // inscription band between the arches (Lore Q12: pre-event script)
    for (const x0 of [176, 386]) {
      c.rect(x0, 70, 88, 18, "i"); c.box(x0, 70, 88, 18, "g")
      for (let x = x0 + 6; x < x0 + 82; x += 7) { c.vline(x, 74, 6, "d"); c.px(x + 1, 74, "d"); c.px(x + 2, 79, "d") }
    }
    // moss runs down from seams under the cornice
    for (const x of [40, 240, 452, 612]) { c.rect(x, 12, 6, 18, "m"); c.rect(x + 1, 12, 4, 6, "M"); c.vline(x + 3, 30, 8, "m") }
  }),
  layer("mid_props", (c) => {
    // broken pillars standing between the arches
    for (const [x, top] of [[214, 40], [424, 92]]) {
      c.rect(x, top, 36, FLOOR - top, "I"); c.rect(x, top, 8, FLOOR - top, "o"); c.rect(x + 28, top, 8, FLOOR - top, "i")
      c.poly([x - 2, top + 6, x + 10, top - 4, x + 20, top + 4, x + 30, top - 6, x + 38, top + 6], "I")
      c.rect(x - 4, FLOOR - 12, 44, 12, "o"); c.hline(x - 4, FLOOR - 12, 44, "O")
    }
    // rubble and a bone heap against the wall, a Luna Dust cluster as the one bright accent
    c.poly([20, FLOOR, 44, FLOOR - 18, 70, FLOOR - 10, 96, FLOOR], "i"); c.poly([30, FLOOR - 2, 46, FLOOR - 15, 60, FLOOR - 4], "o")
    c.poly([560, FLOOR, 584, FLOOR - 14, 606, FLOOR - 8, 624, FLOOR], "i")
    for (const [x, y] of [[300, FLOOR - 6], [310, FLOOR - 9], [322, FLOOR - 5], [332, FLOOR - 8]]) { c.ellipse(x, y, 5, 3, "b"); c.ellipse(x - 1, y - 1, 3, 1, "B") }
    c.poly([486, FLOOR, 492, FLOOR - 26, 498, FLOOR], "t"); c.poly([490, FLOOR, 492, FLOOR - 22, 493, FLOOR], "T")
    c.poly([478, FLOOR, 482, FLOOR - 14, 487, FLOOR], "t"); c.poly([497, FLOOR, 503, FLOOR - 18, 507, FLOOR], "t")
  }),
  layer("floor_strip", (c) => {
    c.rect(0, FLOOR, W, H - FLOOR, "d")
    // flagstone seams: rows get taller toward the viewer; joints offset per row
    let y = FLOOR, h = 8, r = 0
    while (y < H) {
      c.hline(0, y, W, "n")
      for (let x = (r % 2) * 24; x < W; x += 48 + r * 8) c.vline(x, y, h, "n")
      c.hline(0, y + 1, W, "g")
      y += h; h += 6; r++
    }
    c.rect(0, H - 10, W, 10, "n")
  }),
  layer("foreground_frame", (c) => {
    // dark pillar edges and hanging roots frame the stage; they never cover the 72 px rank slots
    c.rect(0, 0, 22, H, "k"); c.vline(22, 0, H, "n"); c.rect(0, 0, 30, 18, "k")
    c.rect(W - 22, 0, 22, H, "k"); c.vline(W - 23, 0, H, "n"); c.rect(W - 30, 0, 30, 18, "k")
    for (const [x, len] of [[60, 34], [72, 22], [150, 18], [470, 26], [584, 40], [596, 20]]) {
      c.line(x, 0, x + 3, len, "k", 2); c.line(x + 3, len, x + 1, len + 8, "n")
    }
  }),
)
