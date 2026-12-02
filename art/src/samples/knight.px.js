// Style slice (#292): the Knight class in both views. Card: docs/canon/CANTO_I_PLAN.md §5.2.
// Silhouette "square shield, longsword, plumeless helm". Light from the upper left. Luna Dust palette only.
pal({
  k: "#060707",                                            // outline
  d: "#1E1E1E", i: "#363636", I: "#424242", m: "#727266", M: "#C6C6BA",   // plate iron, dark -> edge
  w: "#4E4E42", W: "#5A5A4E",                              // surcoat wool
  s: "#584838", S: "#685848",                              // shield oak, straps
  c: "#8A5A2B",                                            // Guild cord (one area)
  f: "#96968A", F: "#AEAEA2",                              // face, oath ribbon
  b: "#AEAEA2", e: "#D2D2C6",                              // blade, focal edge
})
ramps("diImM", "wW", "sS", "fF")

// ------------------------------------------------------------------ exploration, 32x48 cell, 3 heads
// Drawn on a 30x46 canvas; outline grows it to 32x48 with the feet on the bottom row.
// dir: "down" | "up" | "side" (faces right; left is the mirror). f: 0 idle, 1..4 walk.
function mapKnight(c, dir, f) {
  const bob = f === 2 || f === 4 ? -1 : 0           // passing frames lift the body 1 px
  const stride = f === 1 ? 2 : f === 3 ? -2 : 0     // contact frames spread the legs
  const y0 = 3 + bob
  if (dir === "side") {
    // legs (far leg darker), boots
    c.rect(12 - stride, 31 + bob, 4, 14 - bob, "i"); c.rect(11 - stride, 43, 6, 3, "s")
    c.rect(15 + stride, 31 + bob, 4, 14 - bob, "I"); c.rect(14 + stride, 43, 6, 3, "s")
    // torso and surcoat
    c.rect(10, y0 + 14, 11, 13, "I"); c.rect(11, y0 + 20, 9, 10, "W"); c.rect(11, y0 + 27, 9, 2, "w")
    c.rect(10, y0 + 14, 3, 6, "m")                  // lit back shoulder
    // head: helm with the face opening toward the right
    c.rect(10, y0, 11, 12, "I"); c.rect(10, y0, 11, 3, "m"); c.rect(17, y0 + 4, 4, 6, "f"); c.px(20, y0 + 6, "d")
    c.rect(10, y0 + 11, 10, 2, "i")
    // shield on the far arm, raised to the chin, in front of the chest
    c.rect(19, y0 + 12, 8, 12, "s"); c.rect(19, y0 + 12, 8, 1, "I"); c.rect(20, y0 + 13, 2, 10, "S"); c.rect(22, y0 + 16, 1, 6, "c")
    // sword in the near hand, tip forward and low
    c.rect(13, y0 + 23, 3, 3, "f"); c.line(15, y0 + 26, 24, y0 + 33, "b"); c.px(25, y0 + 34, "e")
    return
  }
  if (dir === "left") {
    // Facing left the shield arm (left) is the near side: sword behind the body, shield over the chest.
    c.line(14, y0 + 26, 5, y0 + 33, "b"); c.px(4, y0 + 34, "e")                       // far sword, tip forward and low
    c.rect(14 + stride, 31 + bob, 4, 14 - bob, "i"); c.rect(13 + stride, 43, 6, 3, "s")
    c.rect(11 - stride, 31 + bob, 4, 14 - bob, "I"); c.rect(10 - stride, 43, 6, 3, "s")
    c.rect(9, y0 + 14, 11, 13, "I"); c.rect(10, y0 + 20, 9, 10, "W"); c.rect(10, y0 + 27, 9, 2, "w")
    c.rect(9, y0 + 14, 3, 6, "m")
    c.rect(9, y0, 11, 12, "I"); c.rect(9, y0, 11, 3, "m"); c.rect(9, y0 + 4, 4, 6, "f"); c.px(9, y0 + 6, "d")
    c.rect(10, y0 + 11, 10, 2, "i")
    c.rect(4, y0 + 12, 9, 13, "s"); c.rect(4, y0 + 12, 9, 1, "m"); c.rect(5, y0 + 13, 2, 11, "S"); c.rect(8, y0 + 15, 1, 8, "c")
    c.px(12, y0 + 24, "F")                                                             // oath ribbon at the near wrist
    return
  }
  const back = dir === "up"
  // legs and boots (front/back views: left leg x 10..14, right leg x 16..20)
  const l = f === 1 ? -1 : f === 3 ? 1 : 0
  c.rect(10, 31 + bob + Math.max(0, l), 5, 12 - bob - Math.max(0, l), "I"); c.rect(10, 42, 5, 4, "s")
  c.rect(16, 31 + bob + Math.max(0, -l), 5, 12 - bob - Math.max(0, -l), "i"); c.rect(16, 42, 5, 4, "s")
  // torso, pauldrons, surcoat
  c.rect(8, y0 + 14, 15, 13, "I"); c.rect(7, y0 + 14, 3, 5, "m"); c.rect(21, y0 + 14, 3, 5, "i")
  c.rect(10, y0 + 19, 11, 10, back ? "w" : "W"); c.rect(10, y0 + 27, 11, 2, "w")
  // head
  c.rect(9, y0, 13, 13, "I"); c.rect(9, y0, 6, 3, "m"); c.rect(9, y0 + 11, 13, 2, "i")
  if (!back) { c.rect(12, y0 + 5, 7, 6, "f"); c.rect(12, y0 + 5, 7, 1, "d"); c.px(13, y0 + 7, "d"); c.px(17, y0 + 7, "d") }
  if (back) {
    // shield on the back of the left arm (viewer's left), sword hilt over the right hip
    c.rect(3, y0 + 14, 7, 12, "s"); c.rect(3, y0 + 14, 7, 1, "I"); c.rect(5, y0 + 15, 1, 10, "c")
    c.rect(22, y0 + 22, 2, 3, "i")
  } else {
    // shield on the left arm = viewer's right; sword in the right hand = viewer's left, tip low
    c.rect(21, y0 + 13, 8, 13, "s"); c.rect(21, y0 + 13, 8, 1, "I"); c.rect(22, y0 + 14, 2, 11, "S"); c.rect(25, y0 + 16, 1, 8, "c")
    c.rect(5, y0 + 22, 3, 3, "f"); c.rect(6, y0 + 25, 2, 13, "b"); c.px(6, y0 + 25, "e"); c.rect(4, y0 + 24, 6, 1, "i")
  }
}

for (const dir of ["down", "up", "side"])
  anim("knight_map_" + dir, { w: 30, h: 46, frames: 5, fps: 6, outline: "k" }, (c) => mapKnight(c, dir, c.frame))
anim("knight_map_left", { w: 30, h: 46, frames: 5, fps: 6, outline: "k" }, (c) => mapKnight(c, "left", c.frame))

// ------------------------------------------------------------------ combat, 160 px tall, 6.5 heads, faces right
// Paper-doll parts (translate only, Lore XIII-J §4). The idle has two breathing frames: the upper body sinks 1 px.
sprite("knight_doll_legs", { w: 78, h: 158 }, (c) => {
  // far leg (left), stepped forward; near leg (right) behind. Thigh, knee cop, greave, sabaton.
  c.poly([44, 100, 55, 100, 56, 122, 53, 126, 46, 126, 44, 120], "i")
  c.ellipse(50, 127, 5, 4, "I"); c.poly([45, 130, 55, 130, 54, 150, 46, 150], "i"); c.rect(46, 131, 2, 18, "I")
  c.poly([44, 149, 56, 149, 64, 153, 65, 158, 44, 158], "s"); c.hline(45, 150, 10, "S")
  c.poly([27, 100, 40, 100, 41, 120, 39, 125, 30, 125, 28, 118], "I")
  c.ellipse(34, 127, 6, 4, "m"); c.px(31, 125, "M")
  c.poly([29, 130, 40, 130, 39, 150, 30, 150], "I"); c.rect(29, 131, 3, 18, "m"); c.vline(38, 131, 18, "i")
  c.poly([27, 149, 41, 149, 48, 153, 49, 158, 27, 158], "s"); c.hline(28, 150, 12, "S")
})
sprite("knight_doll_torso", { w: 78, h: 158 }, (c) => {
  c.rect(34, 28, 16, 8, "i"); c.dither(34, 28, 16, 8, "i", "I", 0.35)                  // mail at the neck
  c.poly([27, 36, 55, 36, 58, 50, 56, 68, 51, 76, 31, 76, 26, 62], "I")                 // breastplate
  c.light([27, 36, 38, 36, 36, 60, 30, 72, 26, 62], 1)                                   // lit left curve
  c.shade([50, 36, 58, 50, 56, 68, 51, 76, 46, 76, 49, 52], 1)                           // shaded right
  c.line(33, 44, 34, 66, "M"); c.line(42, 40, 41, 74, "i")                               // ridge highlight, centre crease
  c.rect(28, 74, 26, 4, "s"); c.rect(39, 74, 4, 4, "m")                                  // belt and buckle
  c.poly([28, 78, 54, 78, 57, 106, 25, 106], "W")                                        // surcoat
  c.shade([46, 78, 54, 78, 57, 106, 47, 106], 1); c.line(34, 80, 31, 104, "w"); c.line(41, 80, 41, 104, "w")
  c.hline(26, 105, 31, "w")
})
sprite("knight_doll_arm", { w: 78, h: 158 }, (c) => {
  // near (right) arm: pauldron, upper arm, elbow, forearm down to the sword hand at the hip
  c.ellipse(31, 42, 11, 8, "I"); c.ellipse(30, 40, 9, 5, "m"); c.hline(22, 48, 18, "i")
  c.poly([24, 48, 34, 48, 33, 68, 25, 68], "I"); c.vline(25, 49, 18, "m")
  c.ellipse(29, 70, 5, 4, "m")
  c.poly([26, 72, 33, 71, 42, 86, 36, 90], "I"); c.line(27, 73, 36, 88, "m")
  c.poly([35, 84, 44, 84, 45, 93, 36, 93], "i"); c.hline(36, 85, 8, "I")                // gauntlet on the grip
})
sprite("knight_doll_head", { w: 78, h: 158 }, (c) => {
  c.ellipse(40, 17, 13, 14, "I")                                                         // plumeless helm dome
  c.rect(27, 17, 26, 13, "I")
  c.light([28, 6, 38, 4, 36, 14, 30, 20], 1); c.px(34, 6, "M"); c.px(33, 7, "M")         // lit top-left
  c.shade([48, 8, 54, 16, 53, 30, 47, 30], 1)
  c.poly([44, 13, 54, 13, 55, 29, 44, 29], "f")                                          // open face, looking right
  c.hline(43, 12, 12, "i"); c.hline(44, 13, 10, "d")                                     // brow rim and its shadow
  c.px(50, 17, "d"); c.px(51, 17, "d"); c.px(49, 18, "w")                                // eye
  c.poly([54, 17, 57, 21, 54, 22], "f"); c.px(55, 19, "F")                               // nose with the broken bend
  c.hline(49, 25, 5, "w"); c.poly([44, 26, 54, 26, 52, 30, 45, 30], "F")                 // mouth line, lit jaw
  c.rect(41, 13, 3, 17, "i")                                                             // cheek guard edge
  c.rect(28, 29, 25, 2, "i")                                                             // helm skirt over the mail
})
sprite("knight_doll_shield", { w: 78, h: 158 }, (c) => {
  c.rect(52, 30, 24, 50, "s"); c.box(52, 30, 24, 50, "i")                                // square oak shield at the chin
  c.hline(53, 30, 22, "m"); c.vline(52, 31, 48, "m")                                     // rim lit from the upper left
  c.rect(53, 31, 5, 48, "S"); c.vline(58, 31, 48, "s")                                   // planks
  c.rect(62, 31, 4, 48, "c"); c.vline(62, 31, 48, "S")                                   // Guild cord
  c.rect(70, 31, 5, 48, "d")
  c.ellipse(64, 55, 4, 4, "I"); c.px(63, 53, "M")                                        // iron boss
  c.line(55, 40, 59, 46, "d"); c.line(67, 68, 71, 72, "d")                               // gouges
  c.poly([54, 80, 58, 80, 57, 90, 55, 88], "F")                                          // oath ribbon below the wrist
})
sprite("knight_doll_sword", { w: 78, h: 158 }, (c) => {
  c.ellipse(33, 84, 2, 2, "I")                                                           // pommel behind the hand
  c.line(34, 86, 38, 89, "s", 2)                                                         // grip
  c.line(40, 88, 46, 96, "i", 2); c.px(41, 88, "m")                                      // cross-guard
  c.line(45, 94, 75, 122, "b", 3)                                                        // blade, tip forward and low
  c.line(46, 93, 76, 120, "e"); c.line(45, 97, 73, 123, "f")                             // focal top edge, shaded lower edge
})
anim("knight_combat_idle", { w: 78, h: 158, outline: "k", fps: 3 },
  stamp("knight_doll_legs", 0, 0),
  frame(...["torso", "head", "sword", "arm", "shield"].map((p) => stamp("knight_doll_" + p, 0, 0))),
  frame(...["torso", "head", "sword", "arm", "shield"].map((p) => stamp("knight_doll_" + p, 0, 1))))

sheet("knight_map", ["knight_map_down", "knight_map_left", "knight_map_side", "knight_map_up"], { cols: 5, pad: 0 })
