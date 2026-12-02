// Front end (#298, spec §4.4 and §5.5): the UI kit. World tier (1 art px = 1 world px at 640x360).
// Every component is a 5-frame strip in the state order normal, hover, pressed, focus, disabled, using the spec §4.4
// colour tokens. Panels look like carved stone and dark iron with small dust motifs; decoration stays on the frame.
// 9-slice margins live in tools/art/ui_theme.py, which writes the Godot theme (game/assets/ui/ui_kit_theme.tres).
pal({
  k: "#060707",                                   // outline
  n: "#121212", P: "#34352F", O: "#727266", d: "#1E1E1E", y: "#B8862B", o: "#5A5A4E",   // panel, frame, hover, pressed, focus, disabled
  x: "#D2D2C6", e: "#96968A", R: "#880808", T: "#8FC7C4", t: "#5E8F8C", a: "#2E4A48",  // text, text-dim, danger, dust/info
  g: "#232624", Y: "#D9A441", F: "#F0D58A",
})
ramps("knPOdyo", "ea", "atT", "yYF")
const STATES = ["normal", "hover", "pressed", "focus", "disabled"]
// per state: frame colour, fill, bevel (the lit top-left line inside the frame), dust motif colour, content offset
const ST = [
  { frame: "P", fill: "n", bevel: "g", dust: "t", dy: 0 },
  { frame: "O", fill: "n", bevel: "P", dust: "T", dy: 0 },
  { frame: "P", fill: "d", bevel: null, dust: "t", dy: 1 },
  { frame: "y", fill: "n", bevel: "g", dust: "T", dy: 0 },
  { frame: "o", fill: "n", bevel: null, dust: null, dy: 0 },
]

// a carved frame: outline, 2 px iron band with notched corners, bevel, dust rivets at the inner corners
function carved(c, w, h, s, opts = {}) {
  const top = opts.openBottom ? 0 : 1
  c.rect(0, 0, w, h, "k")
  c.rect(1, 1, w - 2, h - 1 - top, s.frame)
  c.rect(3, 3, w - 6, h - 5 - (opts.openBottom ? -2 : 0), s.fill)
  if (s.bevel) { c.hline(3, 3, w - 6, s.bevel); c.vline(3, 3, h - 6 - (opts.openBottom ? -2 : 0), s.bevel) }
  if (s.dy) { c.hline(3, 3, w - 6, "k") }                                 // pressed: the face sinks into the frame
  for (const [cx, cy] of [[0, 0], [w - 1, 0]].concat(opts.openBottom ? [] : [[0, h - 1], [w - 1, h - 1]])) c.px(cx, cy, "n")   // notched corners
  if (s.dust) for (const [cx, cy] of [[2, 2], [w - 3, 2]].concat(opts.openBottom ? [] : [[2, h - 3], [w - 3, h - 3]])) c.px(cx, cy, s.dust)
  if (opts.openBottom) c.rect(1, h - 1, w - 2, 1, s.fill)
}
function strip(name, w, h, draw) { anim("ui_" + name, { w, h, frames: 5, fps: 1 }, (c) => draw(c, ST[c.frame], c.frame)) }

strip("panel", 24, 24, (c, s) => carved(c, 24, 24, s))
strip("button", 32, 16, (c, s) => carved(c, 32, 16, s))
strip("tab", 32, 14, (c, s) => carved(c, 32, 14, s, { openBottom: true }))
strip("tooltip", 16, 16, (c, s) => {                                      // dust/info border, flat: tooltips are lighter
  c.rect(0, 0, 16, 16, "k"); c.rect(1, 1, 14, 14, s.dust ? (s.frame === "y" ? "y" : "a") : "o"); c.rect(2, 2, 12, 12, s.fill)
  if (s.frame === "O") c.hline(2, 2, 12, "a")
})
strip("dialog", 32, 32, (c, s) => {                                       // a panel with a title band across the top
  carved(c, 32, 32, s)
  c.rect(3, 3, 26, 10, s.frame === "y" ? "g" : "d"); c.hline(3, 13, 26, s.frame)
  if (s.dust) { c.px(15, 8, s.dust); c.px(16, 8, s.dust) }               // a small dust mote at the band's centre
})
strip("list_row", 32, 14, (c, s, i) => {
  c.rect(0, 0, 32, 14, i === 2 ? "d" : "n"); c.hline(0, 13, 32, "g")     // divider
  if (i === 1) { c.rect(0, 0, 32, 13, "d"); c.vline(0, 1, 11, "O") }     // hover: lifted with a frame-hover mark
  if (i === 3) { c.box(0, 0, 32, 14, "y"); c.vline(1, 2, 10, "y") }       // focus / selection: gold frame
  if (i === 4) c.hline(0, 13, 32, "d")
})
strip("focus_frame", 16, 16, (c, s, i) => {                              // crescent-shard brackets at the corners, open centre
  const k = ["y", "Y", "y", "F", "o"][i], o = i === 2 ? 1 : 0
  for (const [x, y, sx, sy] of [[o, o, 1, 1], [15 - o, o, -1, 1], [o, 15 - o, 1, -1], [15 - o, 15 - o, -1, -1]]) {
    c.px(x, y + sy, k); c.px(x, y + 2 * sy, k); c.px(x, y + 3 * sy, k); c.px(x + sx, y, k); c.px(x + 2 * sx, y, k); c.px(x + 3 * sx, y, k)
    c.px(x + sx, y + sy, k)
  }
})
strip("slider_track", 16, 6, (c, s) => { c.rect(0, 0, 16, 6, "k"); c.rect(1, 1, 14, 4, s.frame); c.rect(2, 2, 12, 2, s.frame === "o" ? "n" : "d") })
strip("slider_fill", 16, 6, (c, s, i) => {
  c.rect(0, 0, 16, 6, "k"); c.rect(1, 1, 14, 4, i === 4 ? "o" : "t"); c.hline(1, 1, 14, i === 4 ? "e" : "T")
  if (i !== 4) for (const x of [3, 9, 13]) c.px(x, 3, "a")
})
strip("slider_grabber", 8, 12, (c, s) => {
  c.rect(0, 0, 8, 12, "k"); c.rect(1, 1, 6, 10, s.frame === "P" ? "O" : s.frame); c.rect(2, 2 + s.dy, 4, 7, s.frame === "o" ? "d" : "P")
  c.px(0, 0, "n"); c.px(7, 0, "n"); c.px(0, 11, "n"); c.px(7, 11, "n")
  if (s.dust) c.px(3, 5 + s.dy, s.dust)
})
function arrow(c, s, mirror) {                                          // a selector arrow; mirror points it right
  const k = s.frame === "P" ? "e" : s.frame === "O" ? "x" : s.frame, o = s.dy, X = (x) => (mirror ? 7 - x : x)
  for (let j = 0; j < 4; j++) c.vline(X(2 + j + o), 6 - j, 1 + j * 2, k)
  c.vline(X(1 + o), 6, 1, "k")
  for (let j = 0; j < 4; j++) { c.px(X(2 + j + o), 5 - j, "k"); c.px(X(2 + j + o), 7 + j, "k") }
}
strip("selector_left", 8, 12, (c, s) => arrow(c, s, false))
strip("selector_right", 8, 12, (c, s) => arrow(c, s, true))
function box(c, s) { c.rect(0, 0, 12, 12, "k"); c.rect(1, 1, 10, 10, s.frame); c.rect(2, 2 + s.dy, 8, 8 - s.dy, s.fill) }
strip("toggle_off", 12, 12, (c, s) => box(c, s))
strip("toggle_on", 12, 12, (c, s, i) => {                                 // a dust crescent fills the box when on
  box(c, s)
  const k = i === 4 ? "e" : "T", o = s.dy
  c.rect(4, 3 + o, 4, 6, k); c.vline(3, 4 + o, 4, k); c.vline(8, 4 + o, 4, k); c.rect(6, 4 + o, 2, 4, s.fill); c.px(5, 4 + o, i === 4 ? "o" : "t")
})
strip("cursor", 12, 12, (c, s, i) => {                                    // a pointed shard; disabled carries a bar
  const fill = ["x", "T", "e", "y", "o"][i], o = i === 2 ? 1 : 0
  const rows = [1, 2, 3, 4, 5, 6, 7, 8, 5, 3, 2]
  rows.forEach((w, y) => { c.hline(o, y + o, w + 1, "k"); if (w > 1) c.hline(o + 1, y + o, w - 1, fill) })
  c.px(o + 3, 9 + o, "k"); c.px(o + 4, 10 + o, "k")
  if (i === 4) { c.hline(6, 9, 6, "k"); c.hline(7, 10, 4, "R") }
})

// ---- status icons, 12x12, told apart by shape (spec §4.4). Buffs: raised top edge; debuffs: notched bottom edge. --
const STATUS = [
  // id, buff?, colour, colour-blind colour, shape
  ["bleed", false, "#880808", "#D9A441", (c, k) => { c.px(6, 2, k); c.vline(5, 3, 2, k); c.vline(6, 3, 2, k); c.rect(4, 5, 4, 3, k); c.hline(5, 8, 2, k); c.px(5, 5, "x") }],
  ["blight", false, "#3FA9A0", "#6F7FB8", (c, k) => { c.poly([6, 2, 8, 5, 7, 9, 5, 9, 4, 5], k); c.vline(6, 3, 5, "x"); c.px(3, 7, k); c.px(9, 7, k) }],
  ["stun", false, "#C9B26A", "#F0D58A", (c, k) => { c.hline(2, 2, 8, k); c.vline(9, 2, 7, k); c.hline(4, 8, 6, k); c.vline(4, 4, 5, k); c.hline(4, 4, 4, k); c.vline(7, 4, 3, k); c.px(6, 6, k) }],
  ["mark", false, "#B5483A", "#B5651D", (c, k) => { c.vline(6, 1, 9, k); c.hline(2, 5, 9, k); c.box(4, 3, 5, 5, k); c.px(6, 5, "x") }],
  ["weaken", false, "#96968A", "#AEAEA2", (c, k) => { c.line(3, 9, 6, 6, k); c.line(7, 5, 9, 3, k); c.px(2, 9, k); c.px(3, 8, "x"); c.px(8, 2, k) }],
  ["blind", false, "#6F7FB8", "#9A6FB5", (c, k) => { c.hline(3, 5, 7, k); c.px(2, 4, k); c.px(10, 4, k); c.px(4, 6, k); c.px(6, 7, k); c.px(8, 6, k) }],
  ["guard", true, "#8FA3A8", "#8FC7C4", (c, k) => { c.rect(3, 3, 7, 4, k); c.rect(4, 7, 5, 2, k); c.px(6, 9, k); c.vline(6, 4, 4, "x") }],
  ["taunt", true, "#B5651D", "#C9B26A", (c, k) => { c.ellipse(6, 6, 3, 3, k); c.rect(5, 5, 3, 3, "k"); c.px(6, 8, "x") }],
]
function statusIcon(c, i, cb) {
  const [, buff, col, cbCol, shape] = STATUS[i], k = cb ? cbCol : col
  c.rect(0, 1, 12, 10, "k"); c.rect(1, 2, 10, 8, "n")
  if (buff) { c.rect(2, 0, 8, 1, "k"); c.hline(3, 0, 6, k); c.hline(1, 1, 10, k) }   // raised top edge
  else { c.hline(1, 10, 10, k); c.rect(5, 10, 2, 2, "k") }                           // notched bottom edge
  shape(c, k)
}
anim("ui_status_icons", { w: 12, h: 12, frames: 8, fps: 1 }, (c) => statusIcon(c, c.frame, false))
anim("ui_status_icons_cb", { w: 12, h: 12, frames: 8, fps: 1 }, (c) => statusIcon(c, c.frame, true))

// ---- rarity glyphs, 8x8: Common ●, Uncommon ◆, Rare ★, Story ✦ (drawn, since the body font lacks ✦) ------------
const RARITY = [["#AEAEA2", ["..kkkk..", ".kxxxxk.", "kxxxxxxk", "kxxxxxxk", "kxxxxxxk", "kxxxxxxk", ".kxxxxk.", "..kkkk.."]],
  ["#B9B07A", ["...kk...", "..kxxk..", ".kxxxxk.", "kxxxxxxk", "kxxxxxxk", ".kxxxxk.", "..kxxk..", "...kk..."]],
  ["#6F7FB8", ["...x....", "...x....", "..xxx...", "xxxxxxx.", ".xxxxx..", "..xxx...", ".xx.xx..", ".x...x.."]],
  ["#D9A441", ["...k....", "...x....", "..kxk...", "kxxxxxk.", "..kxk...", "...x....", "...k....", "........"]]]
anim("ui_rarity", { w: 8, h: 8, frames: 4, fps: 1 }, (c) => {
  const [col, rows] = RARITY[c.frame]
  rows.forEach((r, y) => [...r].forEach((ch, x) => { if (ch === "k") c.px(x, y, "k"); else if (ch === "x") c.px(x, y, col) }))
})
