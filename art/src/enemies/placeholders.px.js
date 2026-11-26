// Canto I enemy and boss PLACEHOLDERS (#295, D-50): one shared enemy and one shared boss, replaced in Phase 6.5 (#329).
// Every enemy type reuses the enemy sheets and every boss the boss sheet; they are told apart by name and intent markers.
// The boss phase change is a runtime tint (game/assets/art/enemies/enemy_art.json "phase_tint"), not extra frames.
// Per-enemy art direction lives in docs/art/specs/enemies.md. Enemies face left. Outline 1 px #060707.
pal({ k: "#060707", d: "#232624", b: "#363636", m: "#4E4E42", l: "#727266", T: "#8FC7C4", r: "#880808", e: "#AEAEA2" })

// a hunched blob on legs: body w x h, feet on the bottom row. pose: 0 idle, 1 idle bob, 2 attack, 3 hit, 4 death
function foe(c, W, H, pose) {
  if (pose === 4) { c.ellipse(W / 2, H - 9, W / 2 - 4, 8, "b"); c.ellipse(W / 2 - 6, H - 11, 5, 3, "m"); return }
  const lean = pose === 2 ? -6 : pose === 3 ? 4 : 0, bob = pose === 1 ? 2 : 0
  const bw = Math.round(W * 0.38), bh = Math.round(H * 0.36), cx = Math.round(W / 2) + lean, cy = Math.round(H * 0.5) + bob
  c.rect(cx - bw / 2 + 4, cy + bh - 8, 6, H - (cy + bh - 8), "d"); c.rect(cx + bw / 2 - 10, cy + bh - 8, 6, H - (cy + bh - 8), "d")
  c.ellipse(cx, cy, bw, bh, pose === 3 ? "l" : "b")
  c.ellipse(cx + 4, cy + 6, bw - 8, bh - 10, "m")
  c.ellipse(cx - bw + 8, cy - bh + 12, 10, 8, "b")                                // head, facing left
  c.rect(cx - bw + 2, cy - bh + 10, 3, 3, "T")                                     // eye
  if (pose === 2) c.line(cx - bw, cy, cx - bw - 10 > 1 ? cx - bw - 10 : 1, cy + 8, "e", 2)   // claw out
  if (pose === 3) c.rect(cx - 2, cy - 4, 4, 4, "r")
}
anim("enemy_combat", { w: 78, h: 158, frames: 5, fps: 6, outline: "k" }, (c) => foe(c, 78, 158, c.frame))
anim("boss_combat", { w: 158, h: 206, frames: 5, fps: 6, outline: "k" }, (c) => foe(c, 158, 206, c.frame))
// map sprite 32x48: idle 0, idle 1, step, lunge
anim("enemy_map", { w: 30, h: 46, frames: 4, fps: 6, outline: "k" }, (c) => foe(c, 30, 46, [0, 1, 0, 2][c.frame]))
