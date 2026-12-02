// Style slice (#292): detail-tier piece. Knight expression portrait "steady" (D-47), authored at 2x density:
// 96x96 art px = a 48x48 world-px slot at the left of the decision bar. Up to 32 colours, Luna Dust palette.
pal({
  k: "#060707", n: "#121212", d: "#1E1E1E", g: "#232624",
  i: "#363636", I: "#424242", m: "#727266", M: "#C6C6BA", e: "#D2D2C6",
  w: "#4E4E42", W: "#5A5A4E", x: "#7E7E72",
  f: "#685848", F: "#96968A", h: "#AEAEA2", H: "#C9C4B0",          // skin: shadow -> highlight
  s: "#584838", S: "#685848", c: "#8A5A2B",
  r: "#580808", a: "#182828", A: "#284848",
})
ramps("kndiImMe", "fFhH", "wWx", "sS", "aA")
const S = 96

sprite("knight_portrait_steady", { w: S, h: S }, (c) => {
  c.rect(0, 0, S, S, "a"); c.ellipse(30, 30, 40, 40, "A", false)                     // back light, upper left
  c.dither(0, 60, S, 36, "a", "n", 0.5)
  // shoulders: pauldrons, surcoat at the chest, the shield rim and Guild cord at the right edge
  c.poly([4, 96, 10, 76, 30, 66, 66, 66, 86, 76, 92, 96], "I")
  c.ellipse(18, 80, 16, 10, "I"); c.ellipse(16, 77, 12, 6, "m"); c.hline(4, 86, 26, "i")
  c.ellipse(78, 80, 16, 10, "i"); c.hline(66, 86, 26, "d")
  c.poly([34, 96, 36, 76, 60, 76, 62, 96], "W"); c.poly([50, 76, 60, 76, 62, 96, 50, 96], "w")
  c.rect(84, 70, 12, 26, "s"); c.rect(84, 70, 2, 26, "S"); c.rect(89, 70, 3, 26, "c"); c.vline(84, 70, 26, "m")
  c.rect(36, 62, 24, 10, "i"); c.dither(36, 62, 24, 10, "i", "I", 0.4)                // mail at the neck
  // helm: plumeless open-faced dome, lit from the upper left
  c.ellipse(48, 30, 26, 27, "I"); c.rect(22, 30, 52, 30, "I")
  c.shade([60, 8, 74, 28, 74, 60, 62, 60], 1, 0.5); c.shade([68, 26, 74, 32, 74, 60, 68, 60], 1)   // turned away from the light
  for (const [x, y] of [[30, 16], [31, 15], [32, 14], [33, 13], [34, 12], [36, 11], [38, 10], [29, 18], [28, 20]]) c.px(x, y, "m")
  c.px(33, 14, "M"); c.px(34, 13, "M")                                                  // small specular on the dome
  c.hline(26, 24, 44, "i"); c.hline(26, 25, 44, "m")                                    // brow band
  for (const x of [30, 40, 56, 66]) c.px(x, 27, "x")                                    // rivets
  c.rect(22, 56, 52, 6, "i"); c.hline(22, 56, 52, "m")                                  // helm skirt
  // face in the opening: jaw under the rim, one broken-nose bend
  c.poly([32, 30, 64, 30, 64, 46, 58, 56, 38, 56, 32, 46], "F")
  c.shade([54, 30, 64, 30, 64, 46, 58, 56, 52, 50], 1, 0.5)                             // soft shade on the far cheek
  c.hline(32, 30, 32, "d"); c.hline(32, 31, 32, "f"); c.dither(32, 32, 32, 2, "F", "f", 0.5)   // brow shadow under the rim
  c.hline(35, 34, 9, "f"); c.hline(52, 34, 9, "f")                                      // brows
  c.rect(36, 36, 7, 3, "h"); c.rect(39, 36, 3, 3, "n"); c.px(40, 36, "x")               // eyes: steady, level gaze
  c.rect(53, 36, 6, 3, "F"); c.rect(55, 36, 3, 3, "n")
  c.hline(36, 39, 7, "f"); c.hline(53, 39, 6, "f")                                      // tired lower lids
  c.hline(34, 42, 6, "h"); c.px(35, 41, "H")                                            // lit cheekbone
  c.poly([46, 36, 49, 36, 51, 43, 50, 46, 45, 46], "h"); c.px(47, 39, "H"); c.px(48, 40, "H")   // nose, lit side
  c.px(49, 41, "f"); c.px(50, 42, "f"); c.hline(45, 46, 6, "f")                         // the bend, nostril shadow
  c.dither(38, 48, 22, 8, "F", "f", 0.2)                                                // stubble on the jaw only
  c.hline(42, 50, 12, "f"); c.hline(43, 51, 10, "d")                                    // closed, set mouth
  c.hline(45, 54, 6, "h")                                                               // lit chin
  c.rect(28, 30, 4, 26, "i"); c.vline(28, 30, 26, "m"); c.rect(64, 30, 4, 26, "d")     // cheek guards
  c.px(36, 45, "r")                                                                     // old scar nick
  // frame: 1 px outline colour around the slot
  c.box(0, 0, S, S, "k")
})
