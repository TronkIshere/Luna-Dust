// Canto I item PLACEHOLDERS (#297, D-50): one shared icon per item slot, replaced in Phase 6.5 (#331).
// Slots in frame order: weapon, armour, trinket, consumable, story, material. Items are told apart by name.
// Per-item art direction lives in docs/art/specs/items.md. Outline 1 px #060707.
pal({ k: "#060707", n: "#121212", P: "#34352F", i: "#727266", e: "#C6C6BA", s: "#424242", w: "#584838", y: "#B8862B",
  g: "#D9A441", T: "#8FC7C4", a: "#AEAEA2", c: "#5A5A4E" })

const ICONS = [
  (c) => { c.line(8, 23, 23, 8, "e", 2); c.line(6, 19, 12, 25, "y", 2); c.rect(4, 24, 3, 3, "w") },                      // weapon: sword
  (c) => { c.poly([8, 7, 22, 7, 24, 12, 22, 24, 8, 24, 6, 12], "s"); c.rect(11, 7, 8, 3, "n"); c.vline(15, 11, 12, "i") }, // armour: breastplate
  (c) => { c.line(9, 6, 15, 14, "a"); c.line(21, 6, 15, 14, "a"); c.circ(15, 18, 5, "y"); c.circ(15, 18, 2, "T") },     // trinket: amulet
  (c) => { c.rect(13, 6, 4, 5, "w"); c.ellipse(15, 18, 7, 7, "c"); c.ellipse(15, 20, 5, 4, "T") },                       // consumable: flask
  (c) => { c.rect(9, 7, 12, 17, "a"); c.hline(11, 11, 8, "c"); c.hline(11, 14, 8, "c"); c.hline(11, 17, 6, "c"); c.px(19, 21, "g"); c.px(20, 21, "g") }, // story: note with seal
  (c) => { c.poly([15, 5, 21, 14, 15, 25, 9, 14], "T"); c.line(15, 7, 15, 23, "e") },                                    // material: dust shard
]
anim("item_icons", { w: 30, h: 30, frames: ICONS.length, fps: 1, outline: "k" }, (c) => {
  c.rect(0, 0, 30, 30, "n"); c.box(0, 0, 30, 30, "P"); ICONS[c.frame](c)
})
