// Canto I skill PLACEHOLDERS (#294, D-50): one shared asset per function, replaced in Phase 6.5 (#331).
// Icons: one per skill type (melee, spell, support, defence). VFX: one strip per effect category.
// The caster pose is not drawn here: every skill reuses the caster's own rig "ready" frame (#293).
// Per-skill art direction lives in docs/art/specs/skills.md. Outline 1 px #060707.
pal({ k: "#060707", n: "#121212", P: "#34352F", i: "#727266", e: "#C6C6BA", w: "#D2D2C6", T: "#8FC7C4", t: "#385858",
  y: "#B8862B", g: "#C9B26A", r: "#880808", b: "#580808", v: "#9A6FB5", s: "#363636" })

// icons 32x32: a dark plate with one symbol
const ICONS = [
  (c) => { c.line(7, 23, 22, 8, "e", 2); c.line(6, 18, 12, 24, "y", 2); c.rect(4, 24, 3, 3, "s") },             // melee: blade
  (c) => { c.ring(15, 15, 8, "T"); c.ring(15, 15, 4, "t"); c.circ(15, 15, 2, "w") },                             // spell: dust ring
  (c) => { c.rect(13, 6, 4, 18, "g"); c.rect(6, 13, 18, 4, "g"); c.px(15, 15, "w") },                            // support: cross
  (c) => { c.poly([7, 6, 23, 6, 23, 16, 15, 25, 7, 16], "i"); c.vline(15, 8, 15, "y"); c.hline(9, 11, 13, "y") }, // defence: shield
]
anim("skill_icons", { w: 30, h: 30, frames: ICONS.length, fps: 1, outline: "k" }, (c) => {
  c.rect(0, 0, 30, 30, "n"); c.box(0, 0, 30, 30, "P"); ICONS[c.frame](c)
})

// VFX strips 32x32 x 4 frames: grow, peak, fade
const VFX = {
  hit: (c, f) => { const r = 3 + f * 3; for (const [dx, dy] of [[1, 0], [0, 1], [-1, 0], [0, -1], [1, 1], [-1, -1], [1, -1], [-1, 1]]) c.line(15, 15, 15 + dx * r, 15 + dy * r, f < 3 ? "r" : "b") },
  heal: (c, f) => { c.ring(15, 15, 4 + f * 3, "T"); if (f < 3) { c.px(15, 12 - f * 2, "w"); c.px(11, 16 - f * 2, "w"); c.px(19, 17 - f * 2, "w") } },
  buff_debuff: (c, f) => { c.vline(15, 22 - f * 4, 6, "g"); c.line(12, 25 - f * 4, 15, 22 - f * 4, "g"); c.line(18, 25 - f * 4, 15, 22 - f * 4, "g") },
  status: (c, f) => { for (let j = 0; j < 3; j++) { const a = (f + j * 4) * 0.52; c.rect(15 + Math.round(Math.cos(a) * 9), 15 + Math.round(Math.sin(a) * 9), 2, 2, j ? "v" : "T") } },
}
for (const [id, draw] of Object.entries(VFX)) anim("skill_vfx_" + id, { w: 30, h: 30, frames: 4, fps: 8, outline: "k" }, (c) => draw(c, c.frame))
