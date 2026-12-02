// Style slice (#292): Ancient Ruins tile kit (32x32, three-quarter top-down) and one room in 3 layouts.
// Light tones are overlays in Godot (spec §4.1), so the art is drawn at neutral light. Luna Dust palette only.
pal({
  k: "#060707", n: "#121212", d: "#1E1E1E", g: "#232624",        // void, shadow, coal, back-wall stone
  i: "#363636", I: "#424242", o: "#5A5A4E", O: "#727266",        // stone ramp
  b: "#96968A", B: "#AEAEA2", e: "#C6C6BA",                      // bone, dust
  m: "#2E3A30", M: "#4F5A3A",                                    // moss
  s: "#584838", S: "#685848",                                    // old wood
  t: "#5E8F8C", T: "#8FC7C4",                                    // Luna Dust crystal
})
ramps("kndiIoO", "bBe", "mM", "sS", "tT")
const T = 32

// ------------------------------------------------------------------ floor: flagstones in offset courses
function flags(c, seed, damaged) {
  c.rect(0, 0, T, T, "d")
  const rows = [[0, 10], [10, 11], [21, 11]]
  rows.forEach(([y, h], r) => {
    let x = (r % 2) * -7 - (seed * 5) % 9
    let n = 0
    while (x < T) {
      const w = 10 + ((seed + r * 3 + n) * 7) % 7
      c.rect(x + 1, y + 1, w - 1, h - 1, "i")
      c.hline(x + 1, y + 1, w - 2, "I")                  // lit top edge (light from the upper left)
      c.vline(x + 1, y + 1, h - 2, "I")
      x += w; n++
    }
  })
  if (seed === 3) { c.line(6, 4, 13, 12, "d"); c.line(13, 12, 12, 19, "d"); c.px(14, 13, "n") }   // crack from a corner
  if (damaged === 1) {                                                                                // rubble
    c.ellipse(10, 20, 5, 3, "o"); c.ellipse(9, 19, 3, 2, "O"); c.ellipse(21, 24, 3, 2, "I"); c.px(20, 23, "O")
    c.hline(5, 23, 11, "n")
  }
  if (damaged === 2) {                                                                                // bones and settled dust
    c.line(6, 22, 16, 18, "b", 2); c.px(6, 21, "B"); c.px(16, 17, "B"); c.ellipse(22, 12, 3, 2, "B"); c.px(21, 11, "e")
    c.hline(4, 27, 22, "o")
  }
}
for (let v = 0; v < 4; v++) sprite("ruins_floor_" + v, { w: T, h: T }, (c) => flags(c, v, 0))
sprite("ruins_floor_rubble", { w: T, h: T }, (c) => flags(c, 1, 1))
sprite("ruins_floor_bones", { w: T, h: T }, (c) => flags(c, 2, 2))

// ------------------------------------------------------------------ walls: top (seen from above) and face
sprite("ruins_wall_top", { w: T, h: T }, (c) => { c.rect(0, 0, T, T, "n"); c.hline(0, 0, T, "d"); c.hline(0, T - 1, T, "i") })
function face(c, v) {
  c.rect(0, 0, T, T, "g")
  for (let r = 0; r < 4; r++) {
    const y = r * 8, off = (r % 2) * 8 + v * 3
    for (let x = -off; x < T; x += 16) {
      c.rect(x + 1, y + 1, 14, 6, "I")
      c.hline(x + 1, y + 1, 14, "o")                     // lit top of each block
      c.hline(x + 1, y + 6, 14, "i")
    }
  }
  c.rect(0, T - 3, T, 3, "n")                            // contact shadow where the wall meets the floor
  if (v === 1) { c.line(20, 2, 24, 14, "g"); c.line(24, 14, 22, 22, "g") }                   // crack
  if (v === 2) { c.rect(4, 9, 9, 13, "m"); c.rect(5, 9, 7, 4, "M"); c.vline(8, 22, 5, "m") }  // moss run from a seam
}
for (let v = 0; v < 3; v++) sprite("ruins_wall_face_" + v, { w: T, h: T }, (c) => face(c, v))
sprite("ruins_wall_inscribed", { w: T, h: T }, (c) => {                 // pre-event inscription (Lore Q12)
  face(c, 0); c.rect(6, 9, 20, 13, "i")
  for (const [x, y] of [[8, 11], [12, 11], [17, 11], [22, 11], [9, 16], [14, 17], [19, 16]]) { c.vline(x, y, 3, "d"); c.px(x + 1, y, "d") }
})
sprite("ruins_door", { w: T, h: T }, (c) => {                           // door frame in a wall face
  face(c, 0); c.rect(6, 4, 20, 28, "k"); c.box(5, 3, 22, 29, "o"); c.hline(5, 3, 22, "O"); c.rect(8, 6, 16, 26, "n")
})
// Rounded inner corner: the wall top curves into the face so rooms do not read as a square grid.
sprite("ruins_corner_round", { w: T, h: T }, (c) => {
  face(c, 1)
  for (let y = 0; y < T; y++) for (let x = 0; x < T; x++) if ((x - T) ** 2 + (y - T) ** 2 > 30 * 30) c.px(x, y, "n")
  c.ring(T, T, 30, "i")
})
sprite("ruins_pillar_top", { w: T, h: T }, (c) => {
  c.rect(0, 0, T, T, "d"); c.ellipse(16, 18, 12, 10, "o"); c.ellipse(15, 16, 9, 7, "O"); c.ellipse(16, 18, 12, 10, "i", true)
})
sprite("ruins_pillar_base", { w: T, h: T }, (c) => {
  flags(c, 0, 0); c.rect(5, 0, 22, 26, "I"); c.rect(5, 0, 5, 26, "o"); c.rect(22, 0, 5, 26, "i")
  c.rect(3, 24, 26, 5, "o"); c.hline(3, 24, 26, "O"); c.hline(3, 29, 26, "n")
})

// ------------------------------------------------------------------ props
sprite("ruins_crystal", { w: T, h: T }, (c) => {                         // a small Luna Dust cluster: the only bright accent
  flags(c, 2, 0)
  c.poly([14, 26, 17, 8, 20, 26], "t"); c.poly([15, 25, 17, 10, 17, 25], "T"); c.poly([8, 27, 10, 17, 13, 27], "t")
  c.poly([19, 27, 23, 15, 25, 27], "t"); c.px(22, 17, "T"); c.hline(7, 28, 19, "n")
})
// Landmark (Lore XIII-J §7: one large piece per room): a fallen column, 2x2 tiles.
sprite("ruins_fallen_column", { w: 64, h: 64 }, (c) => {
  c.poly([10, 50, 58, 26, 62, 34, 16, 58], "n")                                           // contact shadow, down-right
  c.poly([4, 40, 52, 16, 60, 30, 12, 54], "I"); c.poly([4, 40, 52, 16, 54, 20, 6, 44], "o")
  c.line(6, 44, 54, 20, "O"); c.line(12, 54, 60, 30, "n", 2)
  for (const x of [18, 30, 42]) c.line(x, 47 - (x - 18) / 2, x + 4, 36 - (x - 18) / 2, "i")   // drums
  c.ellipse(56, 23, 5, 7, "i"); c.ellipse(56, 23, 3, 5, "o")                               // broken end
  c.ellipse(10, 48, 4, 3, "o"); c.ellipse(24, 56, 3, 2, "I")                               // chips
})

// ------------------------------------------------------------------ one room, three layouts (20x11 tiles)
const map = {
  W: "ruins_wall_top", F: "ruins_wall_face_0", G: "ruins_wall_face_1", H: "ruins_wall_face_2", R: "ruins_wall_inscribed",
  D: "ruins_door", C: "ruins_corner_round", P: "ruins_pillar_top", Q: "ruins_pillar_base", X: "ruins_crystal",
  f: "ruins_floor_0", g: "ruins_floor_1", h: "ruins_floor_2", j: "ruins_floor_3", r: "ruins_floor_rubble", u: "ruins_floor_bones",
}
const layouts = {
  // A: the hall. North door, the fallen column as landmark, inscriptions either side.
  a: `WWWWWWWWWWWWWWWWWWWW
WFGRFHFGFDFHGFRFGFHW
WfghjfghfghjfgfhjgfW
WgfPhgfhjfgfhgPfghjW
WhjQfjghfgjhfjQjfguW
WfghjfhgjfghfhgfjhgW
WjgfhgjfhgfjghfjgfgW
WgfPhfgjfhgjfhPgjhfW
WhjQjhfgjXhfghQhfgjW
WfgrhgjfhgfjhgfhjgrW
WWWWWWWWWWDWWWWWWWWW`,
  // B: L-shaped, a rounded corner breaks the square, the way out runs east.
  b: `WWWWWWWWWWWWWWWWWWWW
WFGHFRFGWWWWWWWWWWWW
WfghjfghCFGFHFRFGFDW
WgfhjgfhfghjfghjfgfW
WhjfgjhfgjhfjgXfhgjW
WfgrjfhgjfghfhgfjhgW
WjgfhgjfhWWWWWWWWWWW
WgfuhfgjhWWWWWWWWWWW
WhjfjhfgjWWWWWWWWWWW
WfgjhgjXhWWWWWWWWWWW
WWWWDWWWWWWWWWWWWWWW`,
  // C: a pillared gallery, narrow and long, inscriptions on the north wall.
  c: `WWWWWWWWWWWWWWWWWWWW
WWWWWWWWWWWWWWWWWWWW
WRFGRFHRFGDFRHGFRFGW
WfPhjfPhjfgPhjfPhjfW
WgQfgjQfgjhQfgjQfguW
WhjfgjhfgjXfgjhfgjhW
WfPhjfPhjfgPhjfPhjfW
WgQrgjQfgjhQfgjQfgrW
WWWWWWWWWWWWWWWWWWDW
WWWWWWWWWWWWWWWWWWWW
WWWWWWWWWWWWWWWWWWWW`,
}
for (const [id, rows] of Object.entries(layouts))
  scene("ruins_room_" + id, { w: 640, h: 352, bg: "k" },
    tilemap(rows, { map, size: T }),
    stamp("ruins_fallen_column", ...{ a: [288, 160], b: [64, 96], c: [224, 160] }[id]))   // one landmark per room

sheet("ruins_tiles", ["ruins_floor_*", "ruins_wall_*", "ruins_door", "ruins_corner_round", "ruins_pillar_*", "ruins_crystal"], { cols: 8, pad: 0 })
