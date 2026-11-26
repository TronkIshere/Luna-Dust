// Canto I characters (#293, spec §5.1): exploration sets (32x48) and combat rigs (80x160) from one spec per
// character, so both views share the identity card (docs/canon/CANTO_I_PLAN.md §5; Lore XIII-H §4).
// Combat rigs are paper dolls: limbs, torso, head and kit are drawn from a joint skeleton per key frame
// (Lore XIII-J §2); the parts only move, flip or swap. Light from the upper left. Outline 1 px #060707.
pal({ k: "#060707" })

// ---- character specs ------------------------------------------------------------------------------------------
// colours: skin/skinS, hair, top/topS/topL (torso), arm (sleeves), leg/legS, boot, robe/robeS (long garment), extra
// head: helm | hood | cap | veil | hair | hat | none. hair: short | messy | tied | long | grey | bun
// near: item in the character's RIGHT hand; far: LEFT hand. build: normal | crouch | hunch | tall | child | stoop | broad
const SKIN = { skin: "#AEAEA2", skinS: "#96968A" }
const SKIN_LIGHT = { skin: "#C9C4B0", skinS: "#96968A" }
const SKIN_DARK = { skin: "#6B5238", skinS: "#4A3626" }
const C = {
  awakened: { ...SKIN, hair: "#232624", top: "#424242", topS: "#363636", topL: "#727266", arm: "#4E4E42", leg: "#4E4E42", legS: "#363636",
    boot: "#584838", strap: "#584838", eye: "#8FC7C4", blade: "#AEAEA2", edge: "#C6C6BA", head: "hair", hairStyle: "messy",
    near: "sword_hug", far: "none", build: "normal", plate: true, brokenPauldron: true },
  knight: { ...SKIN, top: "#424242", topS: "#363636", topL: "#C6C6BA", arm: "#424242", leg: "#424242", legS: "#363636", boot: "#584838",
    surcoat: "#727266", surcoatS: "#5A5A4E", wood: "#584838", woodL: "#685848", cord: "#8A5A2B", blade: "#AEAEA2", edge: "#D2D2C6",
    head: "helm", near: "sword", far: "shield", build: "broad", plate: true },
  rogue: { ...SKIN, top: "#584838", topS: "#3A2A20", topL: "#685848", arm: "#584838", leg: "#3A2A20", legS: "#2E2219", boot: "#2E2219",
    hood: "#4E4E42", hoodS: "#363636", blade: "#96968A", edge: "#C6C6BA", head: "hood", near: "knife", far: "knife", build: "crouch", strap: "#2E2219" },
  barber: { ...SKIN_LIGHT, top: "#584838", topS: "#3A2A20", topL: "#685848", arm: "#C9C4B0", leg: "#3A2A20", legS: "#2E2219", boot: "#2E2219",
    robe: "#AEAEA2", robeS: "#96968A", stain: "#580808", strap: "#685848", cap: "#4E4E42", blade: "#C6C6BA", wood: "#8C7A4A",
    head: "cap", hair: "#4A3626", hairStyle: "short", near: "saw", far: "open", build: "hunch", apron: true },
  dustreader: { ...SKIN, top: "#5A5A4E", topS: "#4E4E42", topL: "#727266", arm: "#5A5A4E", leg: "#4E4E42", legS: "#363636", boot: "#3A2A20",
    robe: "#5A5A4E", robeS: "#4E4E42", hood: "#4E4E42", hoodS: "#363636", wrap: "#96968A", glow: "#8FC7C4", core: "#C6E6E2", rim: "#685848",
    strap: "#8C7A4A", head: "hood", near: "open", far: "lens", build: "tall", robeLong: true },
  priestess: { ...SKIN_LIGHT, top: "#C6C6BA", topS: "#AEAEA2", topL: "#D2D2C6", arm: "#C6C6BA", leg: "#AEAEA2", legS: "#96968A", boot: "#3A2A20",
    robe: "#C6C6BA", robeS: "#AEAEA2", stole: "#121212", trim: "#D2D2C6", bead: "#385858", veil: "#AEAEA2", veilS: "#96968A",
    wood: "#6B5238", metal: "#727266", head: "veil", near: "rod", far: "none", build: "straight", robeLong: true },
  julian: { ...SKIN, hair: "#7E7E72", top: "#363636", topS: "#232624", topL: "#727266", arm: "#363636", leg: "#363636", legS: "#232624",
    boot: "#3A2A20", soot: "#1E1E1E", strap: "#685848", wood: "#3A2A20", woodL: "#584838", metal: "#424242", blade: "#AEAEA2", edge: "#C6C6BA",
    stubble: "#7E7E72", head: "hair", hairStyle: "grey", near: "sword_broken", far: "shield_low", build: "broad", plate: true, heavyLeft: true },
  alice: { ...SKIN_LIGHT, hair: "#4A3626", top: "#C6C6BA", topS: "#AEAEA2", topL: "#D2D2C6", arm: "#C6C6BA", leg: "#AEAEA2", legS: "#96968A",
    boot: "#3A2A20", robe: "#C6C6BA", robeS: "#AEAEA2", stain: "#685848", stole: "#121212", trim: "#D2D2C6", bead: "#385858", wood: "#6B5238", metal: "#727266",
    head: "hair", hairStyle: "tied", near: "rod_short", far: "beads", build: "straight", robeLong: true, back: 2 },
  merchant: { ...SKIN, top: "#6B5A30", topS: "#584838", topL: "#8C7A4A", arm: "#584838", leg: "#3A2A20", legS: "#2E2219", boot: "#2E2219",
    robe: "#584838", robeS: "#3A2A20", scarf: "#96968A", hat: "#2E2219", hatL: "#3A2A20", glow: "#8FC7C4", wood: "#6B5238",
    lamp: "#D9A441", ledger: "#6B3A22", head: "hat", near: "open", far: "pole", build: "stoop", robeLong: true, vials: true },
  old_woman: { ...SKIN, hair: "#C6C6BA", top: "#4E4E42", topS: "#363636", topL: "#5A5A4E", arm: "#4E4E42", leg: "#3E3A32", legS: "#2E2219",
    boot: "#2E2219", robe: "#3E3A32", robeS: "#2E2219", wood: "#6B5238", head: "hair", hairStyle: "bun", near: "stick", far: "none",
    build: "stoop", robeLong: true },
  child: { ...SKIN_LIGHT, hair: "#4A3626", top: "#6E6A5C", topS: "#4E4E42", topL: "#7E7E72", arm: "#6E6A5C", leg: "#3E3A32", legS: "#2E2219",
    boot: "#3A2A20", head: "hair", hairStyle: "messy", near: "none", far: "none", build: "child" },
  corwin: { ...SKIN, hair: "#4A3626", top: "#584838", topS: "#3A2A20", topL: "#685848", arm: "#584838", leg: "#3A2A20", legS: "#2E2219",
    boot: "#2E2219", cloak: "#2E3A30", wood: "#6B5238", metal: "#727266", head: "hair", hairStyle: "short", near: "spear", far: "none", build: "broad" },
  marta: { ...SKIN_LIGHT, hair: "#8C5A38", top: "#6B3A22", topS: "#4A3626", topL: "#8C5A38", arm: "#6B3A22", leg: "#4A3626", legS: "#3A2A20",
    boot: "#3A2A20", robe: "#6B3A22", robeS: "#4A3626", apronCol: "#C6C6BA", head: "hair", hairStyle: "bun", near: "mug", far: "none",
    build: "broad", robeLong: true, apron2: true, lamp: "#D9A441" },
  ines: { ...SKIN_LIGHT, top: "#4E4E42", topS: "#363636", topL: "#5A5A4E", arm: "#4E4E42", leg: "#363636", legS: "#2E2219", boot: "#2E2219",
    robe: "#4E4E42", robeS: "#363636", stole: "#121212", trim: "#D2D2C6", veil: "#363636", veilS: "#232624", head: "veil", near: "none",
    far: "book", ledger: "#6B3A22", build: "straight", robeLong: true },
  odo: { ...SKIN, hair: "#232624", top: "#6B5238", topS: "#4A3626", topL: "#8C7A4A", arm: "#6B5238", leg: "#3A2A20", legS: "#2E2219", boot: "#2E2219",
    candle: "#F0D58A", lamp: "#D9A441", wax: "#C9C4B0", head: "hair", hairStyle: "bald", near: "candle", far: "candle", build: "broad" },
  pell: { ...SKIN, top: "#3A2E18", topS: "#2E2219", topL: "#6B5A30", arm: "#3A2E18", leg: "#2E2219", legS: "#1A1512", boot: "#1A1512",
    robe: "#3A2E18", robeS: "#2E2219", hat: "#232624", hatL: "#363636", ledger: "#6B5A30", wax: "#C9C4B0", head: "hat", near: "quill",
    far: "board", build: "normal", robeLong: true },
}
// recruit variants: palette within the card's ramps, hair and one accessory; never the silhouette
const VARIANTS = {
  knight: [{}, { ...SKIN_DARK, surcoat: "#5A5A4E", surcoatS: "#4E4E42", acc: "band" }, { ...SKIN_LIGHT, cord: "#8A5A2B", acc: "charm" }],
  rogue: [{}, { ...SKIN_DARK, top: "#4A3626", topS: "#2E2219", acc: "pouch" }, { hood: "#363636", hoodS: "#232624", acc: "band" }],
  barber: [{}, { ...SKIN_DARK, cap: "#363636", hair: "#232624", acc: "pouch" }, { robe: "#C6C6BA", robeS: "#AEAEA2", hair: "#7E7E72", acc: "band" }],
  dustreader: [{}, { ...SKIN_DARK, robe: "#4E4E42", robeS: "#363636", top: "#4E4E42", topS: "#363636", acc: "charm" }, { hood: "#5A5A4E", hoodS: "#4E4E42", acc: "pouch" }],
  priestess: [{}, { ...SKIN_DARK, veil: "#C6C6BA", veilS: "#AEAEA2", acc: "charm" }, { bead: "#2E4A48", acc: "pouch" }],
}

// ---- small drawing helpers ------------------------------------------------------------------------------------
function mirror(c, on, W) {               // a canvas proxy that mirrors x when `on` (for the left-facing view)
  if (!on) return c
  const X = (x, w = 1) => W - x - w
  return {
    rect: (x, y, w, h, k) => c.rect(X(x, w), y, w, h, k), px: (x, y, k) => c.px(X(x), y, k),
    line: (x0, y0, x1, y1, k, wd) => c.line(X(x0), y0, X(x1), y1, k, wd), hline: (x, y, l, k) => c.hline(X(x, l), y, l, k),
    vline: (x, y, l, k) => c.vline(X(x), y, l, k), ellipse: (x, y, rx, ry, k, ring) => c.ellipse(X(x), y, rx, ry, k, ring),
    poly: (p, k) => c.poly(p.map((v, i) => (i % 2 ? v : X(v))), k), frame: c.frame,
  }
}

// ======================================= exploration: 30x46 canvas -> 32x48 cell with the outline ================
// frames per direction: 0 idle, 1-4 walk, 5-6 interact (reach). dir: down | up | right | left
function mapFigure(c0, P, dir, f) {
  const left = dir === "left", c = mirror(c0, left, 30)
  const side = dir === "left" || dir === "right"
  const walk = f >= 1 && f <= 4 ? f : 0, reach = f >= 5 ? f - 4 : 0
  const bob = walk === 2 || walk === 4 ? -1 : 0, stride = walk === 1 ? 2 : walk === 3 ? -2 : 0
  const child = P.build === "child", stoop = P.build === "stoop", crouch = P.build === "crouch" || P.build === "hunch"
  const top = (child ? 14 : P.build === "tall" ? 1 : 3) + (crouch ? 2 : 0) + bob
  const headH = child ? 11 : 12, torsoH = child ? 9 : 13
  const hy = top + (stoop ? 2 : 0), ty = top + headH + 1, legY = ty + torsoH - 1
  const wide = P.build === "broad" ? 1 : 0
  // which hand is near the viewer: front view (down) shows the right hand on the viewer's left
  const nearItem = side ? (left ? P.far : P.near) : P.near, farItem = side ? (left ? P.near : P.far) : P.far
  if (!side) {
    const back = dir === "up"
    const rx = back ? 22 : 6, lx = back ? 6 : 22           // x of the right and left arms
    const l = walk === 1 ? -1 : walk === 3 ? 1 : 0
    // legs or a long garment
    if (P.robeLong || P.apron) {
      c.poly([9 - wide, ty + 9, 21 + wide, ty + 9, 23 + wide, 43, 7 - wide, 43], P.robe)
      c.rect(16, ty + 10, 6 + wide, 33 - ty - 10, P.robeS)
      if (P.stain && !back) { c.px(11, 36, P.stain); c.px(17, 40, P.stain); c.px(12, 41, P.stain) }
      c.rect(9, 43, 5, 3, P.boot); c.rect(16, 43, 5, 3, P.boot)
    } else {
      c.rect(10, legY + Math.max(0, l), 5, 43 - legY - Math.max(0, l), P.leg); c.rect(10, 42, 5, 4, P.boot)
      c.rect(16, legY + Math.max(0, -l), 5, 43 - legY - Math.max(0, -l), P.legS); c.rect(16, 42, 5, 4, P.boot)
    }
    // far item behind the body when seen from the front (a back view shows the back of the left-hand item)
    // torso, sleeves, hands
    c.rect(8 - wide, ty, 15 + 2 * wide, torsoH, P.top); c.rect(8 - wide, ty, 3, 4, P.topL); c.rect(20 + wide, ty, 3, torsoH, P.topS)
    if (P.surcoat) { c.rect(10, ty + 5, 11, torsoH - 2, back ? P.surcoatS : P.surcoat); c.rect(10, ty + torsoH + 1, 11, 2, P.surcoatS) }
    if (P.apron && !back) { c.rect(10, ty + 3, 11, torsoH, P.robe); c.px(13, ty + 7, P.stain); c.vline(10, ty + 1, 3, P.strap); c.vline(20, ty + 1, 3, P.strap) }
    if (P.apron2 && !back) c.rect(10, ty + 5, 11, 20, P.apronCol)
    if (P.stole && !back) { c.rect(11, ty, 2, torsoH + 6, P.stole); c.rect(18, ty, 2, torsoH + 6, P.stole); c.px(11, ty + torsoH + 5, P.trim); c.px(19, ty + torsoH + 5, P.trim) }
    if (P.robeLong && !P.apron) c.rect(10, ty + torsoH - 3, 11, 1, P.strap || P.topS)
    if (P.vials && !back) for (const x of [10, 13, 16, 19]) c.px(x, ty + 4 + ((x / 3) % 2), P.glow)
    if (P.scarf) c.rect(10, ty, 11, 3, P.scarf)
    if (P.cloak) { c.rect(7 - wide, ty, 2, torsoH + 8, P.cloak); c.rect(22 + wide, ty, 2, torsoH + 8, P.cloak); if (back) c.rect(8, ty, 15, torsoH + 9, P.cloak) }
    if (P.plate) { c.rect(7 - wide, ty, 4, 5, P.topL); if (!P.brokenPauldron || back) c.rect(20 + wide, ty, 4, 5, P.heavyLeft ? P.topL : P.topS) }
    const reachY = reach === 1 ? -4 : reach === 2 ? -7 : 0
    c.rect(rx - wide, ty + 2 + reachY, 3, torsoH - 2, P.arm); c.rect(rx - wide, ty + torsoH + reachY, 3, 3, P.skin)
    c.rect(lx + wide, ty + 2, 3, torsoH - 2, P.arm === P.skin ? P.skinS : P.arm); c.rect(lx + wide, ty + torsoH, 3, 3, P.skinS)
    accessoryMap(c, P, ty, back)
    // head
    headMap(c, P, 9, hy, headH, back ? "up" : "down")
    // items in the hands
    itemMap(c, P, P.near, rx - wide + 1, ty + torsoH + 1 + reachY, back ? "up" : "down", true)
    itemMap(c, P, P.far, lx + wide + 1, ty + torsoH + 1, back ? "up" : "down", false)
    return
  }
  // ---- side (faces right; the left view is the mirror with the hands swapped) ----
  const lean = crouch ? 2 : stoop ? 3 : 0
  itemMap(c, P, farItem, 18 + lean, ty + torsoH, "side", false, true)          // far hand item, behind the body
  c.rect(17 + lean, ty + 2, 3, torsoH - 3, P.topS)                              // far arm
  if (P.robeLong || P.apron) {
    c.poly([10, ty + 9, 20, ty + 9, 22 + Math.max(0, stride), 43, 8 + Math.min(0, stride), 43], P.robe)
    c.rect(17, ty + 10, 4, 33 - ty - 10, P.robeS)
    c.rect(10 - stride, 43, 5, 3, P.boot); c.rect(15 + stride, 43, 6, 3, P.boot)
  } else {
    c.rect(12 - stride, legY, 4, 43 - legY, P.legS); c.rect(11 - stride, 43, 6, 3, P.boot)
    c.rect(15 + stride, legY, 4, 43 - legY, P.leg); c.rect(14 + stride, 43, 6, 3, P.boot)
  }
  c.rect(10 + lean, ty, 11, torsoH, P.top); c.rect(10 + lean, ty, 3, 5, P.topL); c.rect(19 + lean, ty + 2, 2, torsoH - 2, P.topS)
  if (P.surcoat) c.rect(11 + lean, ty + 6, 9, torsoH - 2, P.surcoat)
  if (P.apron) { c.rect(17 + lean, ty + 3, 4, torsoH + 12, P.robe); c.px(19 + lean, ty + 9, P.stain) }
  if (P.apron2) c.rect(18 + lean, ty + 5, 3, 20, P.apronCol)
  if (P.stole) { c.rect(16 + lean, ty, 2, torsoH + 6, P.stole); c.px(16 + lean, ty + torsoH + 5, P.trim) }
  if (P.vials) { c.px(18 + lean, ty + 4, P.glow); c.px(19 + lean, ty + 6, P.glow) }
  if (P.cloak) c.rect(8 + lean, ty, 3, torsoH + 9, P.cloak)
  if (P.plate && (!P.brokenPauldron || !left)) c.rect(10 + lean, ty, 4, 5, P.topL)
  if (P.scarf) c.rect(12 + lean, ty, 8, 3, P.scarf)
  headMap(c, P, 10 + lean + (stoop ? 1 : 0), hy, headH, "side")
  const reachX = reach * 3, reachY = -reach * 3
  c.rect(13 + lean, ty + 2, 4, torsoH - 4, P.arm)                                // near arm
  c.rect(13 + lean + reachX, ty + torsoH - 3 + reachY, 4, 3, P.skin)            // near hand
  itemMap(c, P, nearItem, 15 + lean + reachX, ty + torsoH - 1 + reachY, "side", true)
}

function headMap(c, P, x, y, h, view) {
  const w = view === "side" ? 11 : 13
  if (P.head === "veil") { c.rect(x - 1, y, w + 2, h + 3, P.veil); c.rect(x + w - 2, y + 2, 3, h + 1, P.veilS) }
  if (P.head === "hood") { c.rect(x - 1, y - 1, w + 2, h + 3, P.hood); c.rect(x + w - 2, y, 3, h + 2, P.hoodS) }
  if (P.head === "hair" && P.hairStyle === "long") c.rect(x - 1, y + 2, w + 2, h + 2, P.hair)
  if (view === "up") {
    c.rect(x, y, w, h, P.head === "helm" ? P.top : P.head === "hood" ? P.hood : P.head === "veil" ? P.veil : P.hair || P.skinS)
    if (P.head === "helm") c.rect(x, y, 6, 3, P.topL)
    if (P.head === "cap") c.rect(x, y, w, 4, P.cap)
    if (P.head === "hat") { c.rect(x - 2, y + 1, w + 4, 2, P.hat); c.rect(x + 1, y - 2, w - 2, 3, P.hat) }
    if (P.hairStyle === "tied" || P.hairStyle === "bun") c.rect(x + 4, y + h - 3, 5, 3, P.hair)
    if (P.hairStyle === "bald") c.rect(x, y, w, h, P.skinS)
    return
  }
  // skin
  if (P.head !== "helm") c.rect(x, y, w, h, P.skin)
  if (P.head === "helm") {
    c.rect(x, y, w, h, P.top); c.rect(x, y, 6, 3, P.topL); c.rect(x, y + h - 1, w, 1, P.topS)
    if (view === "side") { c.rect(x + 6, y + 4, 5, 6, P.skin); c.px(x + 9, y + 6, P.topS) }
    else { c.rect(x + 3, y + 5, 7, 6, P.skin); c.rect(x + 3, y + 5, 7, 1, P.topS); c.px(x + 4, y + 7, P.topS); c.px(x + 8, y + 7, P.topS) }
    return
  }
  const hair = P.hair
  if (P.head === "hair" && P.hairStyle !== "bald") {
    if (view === "side") { c.rect(x, y, w, 4, hair); c.rect(x, y, 4, h - 3, hair) } else c.rect(x, y, w, 4, hair)
    if (P.hairStyle === "messy") { c.px(x + 2, y - 1, hair); c.px(x + 7, y - 1, hair); c.px(x + w - 1, y + 4, hair) }
    if (P.hairStyle === "tied" && view === "side") c.rect(x - 2, y + 3, 3, 4, hair)
    if (P.hairStyle === "bun") { if (view === "side") c.rect(x - 2, y + 1, 3, 4, hair); else c.rect(x + 4, y - 2, 5, 3, hair) }
    if (P.hairStyle === "grey") c.rect(x + (view === "side" ? 6 : 3), y + h - 3, view === "side" ? 5 : 7, 3, P.stubble)
  }
  if (P.head === "cap") { c.rect(x, y, w, 5, P.cap); c.rect(x, y + 4, w, 1, P.hair || P.skinS) }
  if (P.head === "hat") { c.rect(x - 2, y + 2, w + 4, 2, P.hat); c.rect(x + 1, y - 1, w - 2, 4, P.hat); c.rect(x + 1, y - 1, w - 2, 1, P.hatL) }
  if (P.head === "hood") { c.rect(x, y, w, 3, P.hood); if (view === "side") c.rect(x, y, 4, h, P.hood) }
  if (P.head === "veil") { c.rect(x, y, w, 3, P.veil); if (view === "side") c.rect(x, y, 4, h + 2, P.veil) }
  // face
  const ex = view === "side" ? [x + 8] : [x + 3, x + 8], ey = y + 6
  for (const e of ex) { c.px(e, ey, P.eye || "#060707"); if (view !== "side") c.px(e + 1, ey, P.eye || "#060707") }
  if (P.head === "hood" && P.scarf !== false) c.rect(view === "side" ? x + 5 : x + 2, ey + 2, view === "side" ? 6 : 9, h - ey + y - 2, P.hood)   // scarf over the mouth
  else if (view !== "side") c.rect(x + 2, y + 4, w - 4, 1, P.skinS)                                                                          // brow shadow
  if (P.head === "cap" || P.head === "hat") c.rect(view === "side" ? x + 7 : x + 3, y + 7, view === "side" ? 3 : 7, 1, P.skinS)            // eye-bags / brim shadow
}

function accessoryMap(c, P, ty, back) {
  if (!P.acc || back) return
  if (P.acc === "band") c.rect(6, ty + 5, 3, 1, P.strap || P.topL)
  if (P.acc === "pouch") c.rect(19, ty + 10, 3, 3, P.strap || P.topS)
  if (P.acc === "charm") c.px(15, ty + 2, P.edge || P.topL)
}

// items at a hand (hx, hy). view: down | up | side. near: drawn in front of the body.
function itemMap(c, P, item, hx, hy, view, near, behind) {
  if (!item || item === "none" || item === "open") return
  const s = view === "side"
  switch (item) {
    case "sword": if (s) { c.line(hx, hy, hx + 9, hy + 7, P.blade); c.px(hx + 10, hy + 8, P.edge) } else { c.rect(hx, hy, 2, 13, P.blade); c.px(hx, hy, P.edge); c.rect(hx - 2, hy - 1, 6, 1, P.topS) } break
    case "sword_hug": if (s) { c.rect(hx + 1, hy - 12, 2, 16, P.blade); c.rect(hx - 1, hy - 12, 6, 1, P.strap) } else { c.rect(13, hy - 12, 2, 17, P.blade); c.rect(11, hy - 12, 6, 1, P.strap); c.px(13, hy + 4, P.edge) } break
    case "sword_broken": if (s) c.line(hx, hy, hx + 4, hy - 4, P.blade); else { c.rect(hx, hy - 6, 2, 6, P.blade); c.rect(hx - 1, hy, 4, 1, P.strap) } break
    case "shield": if (s) { c.rect(hx + 1, hy - 12, 8, 12, P.wood); c.rect(hx + 1, hy - 12, 8, 1, P.topL); c.rect(hx + 4, hy - 9, 1, 7, P.cord) }
      else if (view === "down") { c.rect(hx - 2, hy - 13, 8, 13, P.wood); c.rect(hx - 1, hy - 12, 2, 11, P.woodL); c.rect(hx + 2, hy - 10, 1, 8, P.cord) }
      else { c.rect(hx - 4, hy - 13, 7, 12, P.wood); c.rect(hx - 2, hy - 12, 1, 10, P.cord) } break
    case "shield_low": if (s) { c.rect(hx, hy - 4, 8, 12, P.wood); c.rect(hx, hy - 4, 8, 1, P.metal) }
      else { c.rect(hx - 3, hy - 4, 8, 11, P.wood); c.rect(hx - 3, hy - 4, 8, 1, P.metal); c.rect(hx - 1, hy - 3, 2, 9, P.woodL) } break
    case "knife": c.rect(hx, hy - 2, 1, 4, P.blade); c.px(hx, hy + 2, P.edge); break
    case "saw": if (s) { c.line(hx, hy + 1, hx + 8, hy + 3, P.blade); c.px(hx + 3, hy + 3, P.blade); c.px(hx + 6, hy + 4, P.blade) } else { c.rect(hx, hy, 2, 8, P.blade); c.px(hx + 2, hy + 3, P.blade); c.px(hx + 2, hy + 6, P.blade) } break
    case "lens": { const lx = s ? hx + 3 : hx, ly = s ? hy - 20 : hy - 15; if (view === "up") break; c.rect(lx, ly, 3, 3, P.rim); c.px(lx + 1, ly + 1, P.core); c.rect(hx, ly + 3, 2, Math.min(9, hy - ly - 3), P.wrap); break }
    case "rod": c.rect(hx, hy - 16, 1, 28, P.wood); c.rect(hx - 1, hy - 18, 3, 3, P.metal); break
    case "rod_short": c.rect(hx, hy, 1, 9, P.wood); c.px(hx, hy + 9, P.metal); break
    case "beads": if (view !== "up") { c.px(hx, hy + 1, P.bead); c.px(hx + 1, hy + 2, P.bead); c.px(hx, hy + 3, P.bead) } break
    case "pole": c.rect(hx, hy - 30, 1, 40, P.wood); c.rect(hx - 1, hy - 34, 3, 4, P.lamp); c.px(hx, hy - 35, P.wood); break
    case "stick": c.rect(hx, hy, 1, 46 - hy - 1, P.wood); break
    case "spear": c.rect(hx, hy - 34, 1, 44, P.wood); c.rect(hx - 1, hy - 37, 3, 3, P.metal); break
    case "mug": c.rect(hx - 1, hy, 3, 3, P.wax || P.apronCol); c.px(hx + 2, hy + 1, P.robeS); break
    case "book": c.rect(hx - 1, hy - 3, 4, 4, P.ledger); break
    case "candle": c.rect(hx, hy - 3, 1, 3, P.wax); c.px(hx, hy - 4, P.candle); break
    case "quill": c.line(hx, hy, hx + 2, hy - 4, P.wax); break
    case "board": c.rect(hx - 2, hy - 6, 5, 7, P.ledger); c.hline(hx - 1, hy - 4, 3, P.wax); break
  }
}

// ---- exploration sheets: rows down, left, right, up; 7 columns: idle, walk x4, interact x2 ----------------------
function mapSheet(id, P, frames = 7, dirs = ["down", "left", "right", "up"]) {
  const names = dirs.map((d) => id + "_map_" + d)
  dirs.forEach((d, i) => anim(names[i], { w: 30, h: 46, frames, fps: 6, outline: "k" }, (c) => mapFigure(c, P, d, c.frame)))
  sheet(id + "_map", names, { cols: frames, pad: 0 })
}
const FULL = ["awakened", "julian", "alice"]
for (const id of FULL) mapSheet(id, C[id])
for (const [cls, vs] of Object.entries(VARIANTS)) vs.forEach((v, i) => mapSheet(cls + (i ? "_r" + i : ""), { ...C[cls], ...v }))
for (const id of ["merchant", "old_woman", "child"]) mapSheet(id, C[id], 5)
for (const id of ["corwin", "marta", "ines", "odo", "pell"]) {           // keepers stand at their posts: idle facing down
  anim(id + "_map", { w: 30, h: 46, frames: 1, fps: 1, outline: "k" }, (c) => mapFigure(c, C[id], "down", 0))
}

// the Awakened wakes up on the cliff (Lore XIII-H): lying, stirring, sitting up, kneeling, rising, standing
anim("awakened_wake", { w: 30, h: 46, frames: 6, fps: 4, outline: "k" }, (c) => {
  const P = C.awakened, f = c.frame
  if (f <= 1) {                                                   // lying on the back, head to the left
    c.rect(4, 40, 9, 6, P.skin); c.rect(4, 39, 9, 2, P.hair); c.px(9 + f, 42, P.eye)
    c.rect(12, 40, 10, 6, P.top); c.rect(12, 39, 4, 3, P.topL); c.rect(21, 41, 8, 5, P.leg); c.rect(27, 40, 2, 6, P.boot)
    c.rect(14, 38 - f, 8, 2, P.blade)                             // the sword hugged on the chest
    return
  }
  if (f === 2) {                                                  // sitting up, legs out
    c.rect(18, 40, 10, 6, P.leg); c.rect(26, 39, 3, 7, P.boot)
    c.rect(9, 26, 11, 14, P.top); c.rect(9, 26, 3, 4, P.topL); c.rect(9, 40, 11, 6, P.leg)
    c.rect(9, 13, 12, 12, P.skin); c.rect(9, 13, 12, 4, P.hair); c.px(13, 19, P.eye); c.px(17, 19, P.eye)
    c.rect(14, 22, 2, 18, P.blade); return
  }
  if (f === 3) {                                                  // kneeling on one knee
    c.rect(9, 36, 5, 10, P.leg); c.rect(16, 40, 8, 6, P.legS); c.rect(22, 42, 4, 4, P.boot); c.rect(8, 43, 6, 3, P.boot)
    c.rect(8, 22, 15, 14, P.top); c.rect(8, 22, 4, 5, P.topL)
    c.rect(9, 9, 13, 12, P.skin); c.rect(9, 9, 13, 4, P.hair); c.px(12, 15, P.eye); c.px(17, 15, P.eye)
    c.rect(14, 18, 2, 26, P.blade); return
  }
  mapFigure(c, P, "down", f === 4 ? 2 : 0)                         // rising, then standing
})

// ======================================= combat rigs: 78x158 canvas -> 80x160 with the outline, facing right =====
const FOOT = 154
function basePose(P) {
  const j = {
    head: [41, 20], neck: [41, 32], shN: [36, 40], shF: [47, 39], hipN: [37, 84], hipF: [45, 84],
    kneeN: [34, 119], footN: [31, FOOT], kneeF: [48, 118], footF: [52, FOOT],
    elbN: [31, 63], handN: [36, 84], elbF: [52, 61], handF: [55, 80],
  }
  const up = ["head", "neck", "shN", "shF", "elbN", "elbF", "handN", "handF"]
  const move = (keys, dx, dy) => keys.forEach((k) => { j[k] = [j[k][0] + dx, j[k][1] + dy] })
  if (P.build === "crouch") { move([...up, "hipN", "hipF"], 4, 12); move(["kneeN", "kneeF"], 5, 6); move(["head"], 3, 2) }
  if (P.build === "hunch") { move(up, 3, 4); move(["head"], 4, 3) }
  if (P.build === "tall") move(up, 0, -4)
  if (P.back) move(Object.keys(j), -P.back * 2, 0)
  // where each character holds its kit at rest (spec cards)
  const arms = {
    sword_hug: { elbN: [34, 64], handN: [44, 62], elbF: [52, 58], handF: [47, 60] },
    sword: { elbN: [31, 63], handN: [38, 86] }, knife: { handN: [46, 80], elbN: [36, 66] },
    saw: { handN: [42, 94], elbN: [33, 70] }, open: {}, rod: { elbN: [30, 64], handN: [29, 86] },
    sword_broken: { elbN: [33, 66], handN: [43, 76] }, rod_short: { elbN: [32, 66], handN: [35, 98] },
  }
  const farArms = { shield: { elbF: [53, 58], handF: [56, 60] }, knife: { elbF: [53, 60], handF: [58, 74] }, open: { elbF: [53, 62], handF: [60, 74] },
    lens: { elbF: [56, 42], handF: [53, 24] }, shield_low: { elbF: [52, 66], handF: [55, 96] }, beads: { elbF: [52, 66], handF: [48, 62] }, none: { elbF: [50, 64], handF: [50, 86] } }
  Object.assign(j, arms[P.near] || {}, farArms[P.far] || {})
  if (P.near === "open") Object.assign(j, { elbN: [33, 62], handN: [45, 58] })      // the Dustreader's open hand at the chest
  if (P.build === "crouch") { j.handN = [j.handN[0] + 4, j.handN[1] + 10]; j.elbN = [j.elbN[0] + 4, j.elbN[1] + 10]; j.handF = [j.handF[0] + 4, j.handF[1] + 10]; j.elbF = [j.elbF[0] + 4, j.elbF[1] + 10] }
  if (P.build === "hunch") { j.elbF = [j.elbF[0] + 3, j.elbF[1] + 4]; j.handF = [j.handF[0] + 3, j.handF[1] + 4] }
  if (P.build === "tall" && P.far === "lens") j.handF = [j.handF[0], j.handF[1] - 4]
  return j
}
// key frames (Lore XIII-J §2): the in-betweens are tweened in code
const POSES = ["idle_0", "idle_1", "ready", "hit", "dodge", "guard", "last_breath", "death_0", "death_1", "victory"]
function posed(P, name) {
  const j = basePose(P), up = ["head", "neck", "shN", "shF", "elbN", "elbF", "handN", "handF"]
  const move = (keys, dx, dy) => keys.forEach((k) => { j[k] = [j[k][0] + dx, j[k][1] + dy] })
  const all = Object.keys(j)
  let angle = null                                                  // weapon direction override (degrees, 0 = right, 90 = down)
  switch (name) {
    case "idle_1": move(up, 0, 1); break
    case "ready": move(up, 3, 3); move(["hipN", "hipF"], 1, 3); j.kneeN = [j.kneeN[0] - 5, j.kneeN[1] + 2]; j.footN = [j.footN[0] - 9, FOOT]
      j.kneeF = [j.kneeF[0] + 5, j.kneeF[1] + 2]; j.footF = [j.footF[0] + 8, FOOT]; if (!["rod", "open", "sword_hug"].includes(P.near)) { j.handN = [j.handN[0] + 8, j.handN[1] - 8]; angle = 20 } break
    case "hit": move(all, -6, 0); move(up, -4, 3); move(["head"], -3, 2); move(["handN", "handF"], -2, 6); j.footN = [j.footN[0] + 4, FOOT]; break
    case "dodge": move(all, -12, 0); move(up, -6, 2); move(["head"], -3, 0); j.footN = [j.footN[0] - 8, FOOT]; j.kneeN = [j.kneeN[0] - 6, j.kneeN[1]]; break
    case "guard": j.elbN = [j.neck[0] - 4, j.neck[1] + 34]; j.handN = [j.neck[0] + 10, j.neck[1] + 26]; j.elbF = [j.shF[0] + 6, j.shF[1] + 18]; j.handF = [j.neck[0] + 16, j.neck[1] + 22]; angle = -70; break
    case "last_breath": case "death_0": {
      const drop = name === "death_0" ? 32 : 24
      move([...up, "hipN", "hipF"], 0, drop); j.kneeN = [j.hipN[0] - 4, FOOT - 2]; j.footN = [j.hipN[0] - 22, FOOT]
      j.kneeF = [j.hipF[0] + 10, j.hipF[1] + 18]; j.footF = [j.hipF[0] + 12, FOOT]
      move(["head"], 4, name === "death_0" ? 10 : 5); if (name === "death_0") move(up, 6, 4)
      j.handN = [j.hipN[0] + 6, FOOT - 6]; j.elbN = [j.shN[0] - 2, j.shN[1] + 22]; angle = 95; break
    }
    case "victory": j.elbN = [j.shN[0] - 4, j.shN[1] - 14]; j.handN = [j.shN[0] + 2, j.shN[1] - 30]; angle = -90; break
  }
  return { j, angle }
}

// draws one pose: far arm + far kit, far leg, near leg, torso and garments, head, near arm + near kit
function rig(c, P, name) {
  if (name === "death_1") return fallen(c, P)
  const { j, angle } = posed(P, name)
  const L = (a, b, w, k) => c.line(a[0], a[1], b[0], b[1], k, w)
  const farArm = P.arm === P.skin ? P.skinS : (P.armS || P.topS)
  if (!["shield", "lens"].includes(P.far)) kit(c, P, P.far, j.handF, angle, name, false)
  L(j.shF, j.elbF, 9, farArm); L(j.elbF, j.handF, 8, farArm); c.ellipse(j.handF[0], j.handF[1], 3, 3, P.skinS)
  // legs (hidden under long robes except the boots)
  const legs = [[j.hipF, j.kneeF, j.footF, P.legS], [j.hipN, j.kneeN, j.footN, P.leg]]
  for (const [h, kn, ft, col] of legs) {
    L(h, kn, 13, col); L(kn, ft, 11, col)
    c.poly([ft[0] - 6, ft[1] - 3, ft[0] + 6, ft[1] - 3, ft[0] + 10, FOOT + 1, ft[0] + 10, FOOT + 3, ft[0] - 6, FOOT + 3], P.boot)
    if (P.plate) c.ellipse(kn[0], kn[1], 5, 4, P.topL)
  }
  const waist = [Math.round((j.hipN[0] + j.hipF[0]) / 2), j.hipN[1] - 8]
  if (P.robeLong || P.apron) {
    const lo = Math.min(j.footN[0], j.kneeN[0]) - 8, hi = Math.max(j.footF[0], j.kneeF[0]) + 8, bottom = P.robeLong ? FOOT - 4 : Math.max(j.kneeN[1], j.kneeF[1]) + 6
    c.poly([j.hipN[0] - 9, waist[1], j.hipF[0] + 9, waist[1], hi, bottom, lo, bottom], P.robe)
    c.poly([waist[0] + 2, waist[1], j.hipF[0] + 9, waist[1], hi, bottom, waist[0] + 6, bottom], P.robeS)
    if (P.stain) for (const [dx, dy] of [[-6, 20], [4, 34], [-2, 46], [8, 12]]) c.ellipse(waist[0] + dx, waist[1] + dy, 2, 1, P.stain)
  }
  // torso: shoulders to hips, lit on the left
  const T = [j.shN[0] - 10, j.shN[1] - 3, j.shF[0] + 9, j.shF[1] - 3, j.hipF[0] + 8, j.hipF[1] + 2, j.hipN[0] - 9, j.hipN[1] + 2]
  c.poly(T, P.top)
  c.poly([T[0], T[1], T[0] + 7, T[1], T[6] + 5, T[7] - 10, T[6], T[7]], P.topL)
  c.poly([T[2] - 6, T[3] + 4, T[2], T[3], T[4], T[5], T[4] - 6, T[5] - 4], P.topS)
  if (P.surcoat) c.poly([j.hipN[0] - 7, waist[1] - 18, j.hipF[0] + 7, waist[1] - 18, j.hipF[0] + 9, j.hipF[1] + 22, j.hipN[0] - 9, j.hipN[1] + 22], P.surcoat)
  if (P.surcoat) c.poly([waist[0] + 3, waist[1] - 18, j.hipF[0] + 7, waist[1] - 18, j.hipF[0] + 9, j.hipF[1] + 22, waist[0] + 5, j.hipN[1] + 22], P.surcoatS)
  if (P.apron) { c.poly([j.shN[0] - 2, j.shN[1] + 10, j.shF[0] + 4, j.shF[1] + 10, j.hipF[0] + 9, j.hipF[1] + 30, j.hipN[0] - 5, j.hipN[1] + 30], P.robe)
    c.ellipse(waist[0], waist[1] - 6, 2, 2, P.stain); c.ellipse(waist[0] + 5, waist[1] + 10, 3, 1, P.stain); c.line(j.shN[0], j.shN[1] + 2, j.shF[0], j.hipF[1] - 20, P.strap, 2) }
  if (P.stole) { c.line(j.neck[0] - 4, j.neck[1] + 4, j.hipN[0] - 2, j.hipN[1] + 26, P.stole, 4); c.line(j.hipN[0] - 2, j.hipN[1] + 26, j.hipN[0] - 2, j.hipN[1] + 28, P.trim, 4) }
  if (P.soot) for (const [dx, dy] of [[-4, 10], [5, 22], [-2, 32]]) c.ellipse(j.neck[0] + dx, j.neck[1] + dy, 3, 2, P.soot)
  if (P.strap && (P.plate || P.near === "knife" || P.robeLong)) c.line(j.shF[0] + 2, j.shF[1], j.hipN[0] - 4, j.hipN[1] - 4, P.strap, 2)
  if (P.plate) { c.ellipse(j.shF[0] + 3, j.shF[1] + 2, P.heavyLeft ? 9 : 6, P.heavyLeft ? 7 : 5, P.heavyLeft ? P.topL : P.topS) }
  if (P.acc === "charm") c.ellipse(j.neck[0] + 2, j.neck[1] + 8, 1, 1, P.edge || P.topL)
  if (P.acc === "pouch") c.rect(j.hipF[0] + 1, j.hipF[1] - 8, 6, 6, P.strap || P.topS)
  head(c, P, j.head, name)
  // near arm
  const armCol = P.arm
  L(j.shN, j.elbN, 10, armCol); L(j.elbN, j.handN, 9, armCol)
  if (P.plate && !P.brokenPauldron) { c.ellipse(j.shN[0], j.shN[1] + 1, 8, 6, P.topL); c.hline(j.shN[0] - 7, j.shN[1] + 6, 14, P.topS) }
  if (P.plate && P.brokenPauldron) { c.ellipse(j.shN[0], j.shN[1] + 1, 8, 6, P.topL); c.poly([j.shN[0] + 1, j.shN[1] - 5, j.shN[0] + 9, j.shN[1] - 1, j.shN[0] + 3, j.shN[1] + 2], P.arm) }  // the right pauldron, cracked open
  if (P.acc === "band") c.line(j.shN[0] - 3, j.shN[1] + 12, j.shN[0] + 3, j.shN[1] + 12, P.strap || P.topL, 2)
  c.ellipse(j.handN[0], j.handN[1], 4, 4, P.skin)
  if (P.wrap) c.ellipse(j.handN[0], j.handN[1], 4, 2, P.wrap)
  kit(c, P, P.near, j.handN, angle, name, true)
  if (["shield", "lens"].includes(P.far)) kit(c, P, P.far, j.handF, angle, name, false)
}

function head(c, P, h, pose) {
  const [x, y] = h
  if (P.head === "veil") c.poly([x - 13, y - 9, x + 6, y - 12, x + 4, y + 16, x - 14, y + 20], P.veilS)
  if (P.head === "hood") c.poly([x - 13, y - 8, x + 2, y - 15, x + 12, y - 6, x + 10, y + 16, x - 13, y + 18], P.hood)
  c.ellipse(x, y, 10, 12, P.skin)
  c.ellipse(x - 4, y + 1, 4, 9, P.skinS)                                         // the far side of the face, turned away
  const ex = x + 5, ey = y - 1
  if (P.head === "helm") {
    c.ellipse(x - 1, y - 2, 12, 13, P.top); c.rect(x - 13, y - 2, 25, 12, P.top)
    c.poly([x - 9, y - 12, x - 2, y - 14, x - 3, y - 6, x - 9, y - 2], P.topL)
    c.poly([x + 3, y - 6, x + 12, y - 6, x + 12, y + 10, x + 3, y + 10], P.skin)
    c.hline(x + 2, y - 7, 11, P.topS); c.rect(x - 13, y + 10, 25, 2, P.topS)
  } else if (P.head === "hood") {
    c.poly([x - 12, y - 8, x + 2, y - 14, x + 11, y - 5, x + 4, y - 4, x - 6, y + 2, x - 11, y + 14], P.hood)
    c.poly([x + 1, y + 3, x + 12, y + 2, x + 11, y + 12, x - 4, y + 12], P.hoodS)              // scarf over the mouth
  } else if (P.head === "cap") {
    c.poly([x - 11, y - 5, x - 4, y - 13, x + 8, y - 12, x + 12, y - 4], P.cap); c.hline(x - 11, y - 4, 23, P.hair)
    c.hline(ex - 2, ey + 3, 4, P.skinS)                                                             // heavy eye-bags
  } else if (P.head === "veil") {
    c.poly([x - 11, y - 6, x - 2, y - 13, x + 10, y - 11, x + 11, y - 5], P.veil); c.hline(x - 10, y - 5, 21, P.veilS)
  } else if (P.head === "hat") {
    c.poly([x - 16, y - 6, x + 16, y - 6, x + 14, y - 3, x - 14, y - 3], P.hat); c.poly([x - 8, y - 6, x - 6, y - 15, x + 7, y - 15, x + 9, y - 6], P.hat)
  } else if (P.head === "hair") {
    const hc = P.hair
    if (P.hairStyle === "messy") { c.poly([x - 11, y - 2, x - 9, y - 12, x - 2, y - 15, x + 6, y - 13, x + 11, y - 6, x + 3, y - 7, x - 4, y - 4, x - 9, y + 4], hc); c.px(x + 9, y - 9, hc); c.px(x - 12, y - 6, hc) }
    if (P.hairStyle === "grey" || P.hairStyle === "short") c.poly([x - 11, y - 1, x - 8, y - 11, x + 2, y - 14, x + 10, y - 8, x + 1, y - 7, x - 6, y - 2], hc)
    if (P.hairStyle === "tied" || P.hairStyle === "bun") { c.poly([x - 11, y - 1, x - 8, y - 11, x + 2, y - 14, x + 10, y - 8, x, y - 7, x - 6, y - 2], hc); c.ellipse(x - 12, y - 3, 3, 4, hc) }
    if (P.stubble) c.poly([x + 2, y + 5, x + 10, y + 4, x + 8, y + 11, x + 1, y + 10], P.stubble)
  }
  {
    const down = pose === "hit" || pose === "last_breath" || pose === "death_0" || P.hairStyle === "grey"
    c.px(ex, ey + (down ? 1 : 0), P.eye || "#060707"); c.px(ex + 1, ey + (down ? 1 : 0), P.eye || "#060707")
    if (P.eye) c.px(ex + 1, ey - 1, "#060707")
  }
  if (P.head === "hair" && P.hairStyle === "messy" && pose !== "death_0") c.line(x + 3, y + 7, x + 9, y + 5, P.skinS)   // the lopsided half-grin
  if (P.head !== "hood" && P.head !== "helm" && !P.stubble) c.hline(x + 4, y + 7, 4, P.skinS)
  if (P.near === "rod" || P.near === "rod_short") c.hline(x + 4, y + 7, 4, P.skinS)
}

// kit at a hand. angle: the weapon direction for this pose (null = the character's rest direction)
function kit(c, P, item, hand, angle, pose, near) {
  if (!item || item === "none" || item === "open") return
  const [hx, hy] = hand
  const rad = (a) => (a * Math.PI) / 180, ray = (a, len) => [Math.round(hx + Math.cos(rad(a)) * len), Math.round(hy + Math.sin(rad(a)) * len)]
  const ground = pose === "death_0"
  switch (item) {
    case "sword": case "sword_hug": case "sword_broken": {
      const rest = item === "sword_hug" ? 92 : item === "sword_broken" ? -40 : 40
      const len = item === "sword_broken" ? 18 : 44, a = ground ? 0 : angle ?? rest
      if (ground) { c.line(hx - 4, FOOT + 1, hx + 36, FOOT + 1, P.blade, 2); c.line(hx - 9, FOOT, hx - 4, FOOT, P.strap || P.wood, 3); break }
      const tip = ray(a, len), back = ray(a + 180, 6)
      c.line(back[0], back[1], hx, hy, P.strap || P.wood, 3)
      const guard = ray(a, 3), gl = ray(a + 90, 6), gr = ray(a - 90, 6)
      c.line(gl[0], gl[1], gr[0], gr[1], P.metal || P.topS, 2)
      c.line(guard[0], guard[1], tip[0], tip[1], P.blade, 3); c.line(guard[0], guard[1] - 1, tip[0], tip[1] - 1, P.edge)
      if (item === "sword_broken") c.poly([tip[0] - 2, tip[1] - 2, tip[0] + 3, tip[1] - 3, tip[0] + 1, tip[1] + 2], P.blade)
      break
    }
    case "knife": {
      const a = ground ? 0 : angle ?? 100, tip = ray(a, 16)
      c.line(hx, hy, tip[0], tip[1], P.blade, 2); c.line(hx, hy, tip[0], tip[1], P.edge); break
    }
    case "saw": {
      const a = ground ? 0 : angle ?? 25, tip = ray(a, 30), h0 = ray(a + 180, 8)
      c.line(h0[0], h0[1], hx, hy, P.wood, 3); c.line(hx, hy, tip[0], tip[1], P.blade, 4)
      for (let t = 4; t < 30; t += 4) { const p = ray(a, t), q = [p[0] - Math.round(Math.sin(rad(a)) * 3), p[1] + Math.round(Math.cos(rad(a)) * 3)]; c.px(q[0], q[1], P.blade) }
      break
    }
    case "rod": case "rod_short": {
      const len = item === "rod" ? 64 : 30, a = ground ? 0 : angle ?? (item === "rod" ? -90 : 80)
      const top = ray(a, len * 0.7), bottom = ray(a + 180, len * 0.3)
      c.line(bottom[0], bottom[1], top[0], top[1], P.wood, 3); c.ellipse(top[0], top[1], 3, 3, P.metal || P.wood); break
    }
    case "shield": case "shield_low": {
      const low = item === "shield_low" && pose !== "guard", w = 24, h = item === "shield" ? 50 : 44
      const x0 = hx - 4, y0 = low ? hy - 10 : hy - 28
      c.rect(x0, y0, w, h, P.wood); c.rect(x0, y0, w, 2, P.metal || P.topL); c.rect(x0, y0, 2, h, P.metal || P.topL)
      c.rect(x0 + 4, y0 + 2, 5, h - 2, P.woodL)
      if (P.cord) c.rect(x0 + 12, y0 + 2, 4, h - 2, P.cord)
      c.ellipse(x0 + 14, y0 + h / 2, 3, 3, P.topS || P.metal); break
    }
    case "lens": {
      c.ellipse(hx + 1, hy - 3, 6, 6, P.rim); c.ellipse(hx + 1, hy - 3, 4, 4, P.glow); c.ellipse(hx + 1, hy - 4, 1, 1, P.core)
      c.ellipse(hx, hy + 4, 4, 3, P.wrap); break
    }
    case "beads": for (let i = 0; i < 5; i++) c.px(hx - 2 + (i % 2), hy + 4 + i * 2, P.bead); c.ellipse(hx, hy, 3, 3, P.skin); break
  }
}

// death, second key frame: lying on the side, kit on the ground, nothing moves
function fallen(c, P) {
  const y = FOOT - 4
  c.poly([6, y - 2, 30, y - 6, 30, y + 7, 6, y + 7], P.robeLong ? P.robe : P.leg)                // legs
  c.rect(4, y + 2, 6, 6, P.boot)
  c.poly([28, y - 12, 56, y - 14, 58, y + 7, 28, y + 7], P.top); c.poly([28, y - 12, 56, y - 14, 56, y - 10, 28, y - 8], P.topL)
  if (P.surcoat) c.rect(30, y - 6, 22, 12, P.surcoat)
  if (P.apron) c.rect(30, y - 4, 22, 11, P.robe)
  if (P.stole) c.rect(36, y - 10, 4, 17, P.stole)
  c.ellipse(64, y - 2, 10, 9, P.head === "helm" ? P.top : P.skin)
  if (P.head === "hood") c.ellipse(64, y - 3, 11, 10, P.hood)
  if (P.head === "veil") c.ellipse(66, y - 4, 10, 8, P.veil)
  if (P.head === "cap") c.ellipse(67, y - 4, 7, 6, P.cap)
  if (P.head === "hair") c.ellipse(69, y - 3, 6, 7, P.hair)
  c.hline(58, y + 1, 4, "#060707")                                                                // closed eye
  c.line(36, y + 6, 50, y + 6, P.arm, 5); c.ellipse(52, y + 6, 3, 2, P.skin)                      // arm across the ground
  if (["sword", "sword_hug", "sword_broken"].includes(P.near)) c.line(22, FOOT + 3, P.near === "sword_broken" ? 34 : 60, FOOT + 3, P.blade, 2)
  if (P.near === "saw") c.line(20, FOOT + 3, 44, FOOT + 3, P.blade, 3)
  if (P.near === "rod" || P.near === "rod_short") c.line(14, FOOT + 3, P.near === "rod" ? 74 : 40, FOOT + 3, P.wood, 2)
  if (P.near === "knife") c.line(70, FOOT + 3, 76, FOOT + 3, P.blade, 2)
  if (P.far === "shield" || P.far === "shield_low") { c.rect(8, FOOT - 14, 22, 18, P.wood); c.rect(8, FOOT - 14, 22, 2, P.metal || P.topL) }
  if (P.far === "lens") { c.ellipse(74, FOOT, 3, 3, P.rim); c.px(74, FOOT, P.glow) }
  c.hline(0, FOOT + 3, 78, P.boot)                                                                 // the body rests on the ground line
}

// ---- rig sheets: 10 key frames per character in POSES order; class variants as separate sheets ------------------
function rigSheet(id, P) {
  anim(id + "_rig", { w: 78, h: 158, frames: POSES.length, fps: 2, outline: "k" }, (c) => rig(c, P, POSES[c.frame]))
}
for (const id of FULL) rigSheet(id, C[id])
for (const [cls, vs] of Object.entries(VARIANTS)) vs.forEach((v, i) => rigSheet(cls + (i ? "_r" + i : ""), { ...C[cls], ...v }))

// ======================================= expression portraits (#296, D-47): detail tier, 96x96 art px ===========
// A 48x48 world-px slot at the left of the decision bar, authored at 2x density. State-driven expressions:
// steady (Calm), strained (Uneasy-Distressed), afraid (Fraying or afflicted), dying (Last Breath); dialogue adds
// surprised and doubtful for the Awakened, Julian, Alice and the merchant. Light from the upper left.
const PS = 96
const EXPR_STATE = ["steady", "strained", "afraid", "dying"]
const EXPR_DIALOGUE = ["steady", "strained", "afraid", "dying", "surprised", "doubtful"]
const EXPR_MERCHANT = ["steady", "surprised", "doubtful"]
function portrait(c, P, expr) {
  const dying = expr === "dying", cx = 48, cy = 44 + (dying ? 3 : 0)
  // back light and slot
  c.rect(0, 0, PS, PS, "#182828"); c.ellipse(30, 28, 40, 38, "#284848"); c.dither(0, 62, PS, 34, "#182828", "#121212", 0.5)
  // shoulders and garments
  c.poly([2, 96, 8, 76, 28, 66, 68, 66, 88, 76, 94, 96], P.top)
  c.poly([2, 96, 8, 76, 28, 66, 40, 66, 22, 96], P.topL); c.poly([70, 66, 88, 76, 94, 96, 74, 96], P.topS)
  if (P.plate) { c.ellipse(16, 78, 15, 9, P.topL); if (!P.brokenPauldron) c.ellipse(80, 78, P.heavyLeft ? 18 : 15, P.heavyLeft ? 11 : 9, P.heavyLeft ? P.topL : P.topS) }
  if (P.surcoat) c.poly([32, 96, 34, 76, 62, 76, 64, 96], P.surcoat)
  if (P.apron) { c.poly([30, 96, 32, 72, 64, 72, 66, 96], P.robe); c.ellipse(40, 86, 3, 2, P.stain); c.ellipse(56, 90, 2, 2, P.stain); c.line(30, 70, 22, 96, P.strap, 3) }
  if (P.stole) { c.poly([30, 68, 37, 68, 40, 96, 33, 96], P.stole); c.poly([59, 68, 66, 68, 63, 96, 56, 96], P.stole); c.hline(33, 94, 7, P.trim); c.hline(56, 94, 7, P.trim) }
  if (P.stain && P.robeLong && !P.apron) { c.ellipse(22, 88, 4, 2, P.stain); c.ellipse(74, 84, 3, 2, P.stain) }
  if (P.soot) { c.ellipse(26, 84, 5, 3, P.soot); c.ellipse(64, 90, 6, 3, P.soot) }
  if (P.strap && P.plate) c.line(20, 70, 50, 96, P.strap, 4)
  if (P.vials) for (const x of [30, 40, 56, 66]) { c.rect(x, 80, 4, 8, "#060707"); c.rect(x + 1, 82, 2, 5, P.glow) }
  if (P.scarf) c.poly([28, 62, 68, 62, 64, 74, 32, 74], P.scarf)
  if (P.acc === "charm") { c.line(40, 66, 48, 76, P.strap || P.topS); c.ellipse(48, 78, 2, 2, P.edge || P.topL) }
  if (P.acc === "band") c.rect(6, 84, 12, 3, P.strap || P.topL)
  if (P.acc === "pouch") c.rect(76, 86, 10, 9, P.strap || P.topS)
  // neck
  c.rect(cx - 9, cy + 18, 18, 10, P.skinS)
  // hair, hood or veil behind the head
  if (P.head === "hood") c.ellipse(cx, cy - 2, 28, 31, P.hood)
  if (P.head === "veil") c.poly([cx - 26, cy - 18, cx + 26, cy - 18, cx + 30, cy + 30, cx - 30, cy + 30], P.veilS)
  if (P.head === "hair" && (P.hairStyle === "tied" || P.hairStyle === "bun")) c.ellipse(cx + 20, cy - 16, 8, 8, P.hair)
  // the face: lit on the left, the far cheek in shade
  const hollow = P.far === "lens"
  c.ellipse(cx, cy, 21, 25, P.skin)
  c.poly([cx + 10, cy - 22, cx + 21, cy - 6, cx + 20, cy + 14, cx + 9, cy + 24, cx + 13, cy + 2], P.skinS)
  if (hollow) { c.line(cx - 15, cy + 4, cx - 12, cy + 12, P.skinS); c.line(cx + 15, cy + 4, cx + 12, cy + 12, P.skinS) }
  if (P.stubble) c.dither(cx - 16, cy + 8, 32, 16, P.skin, P.stubble, 0.25)          // under the mouth line, not over it
  face(c, P, expr, cx, cy)
  // headgear over the face's top
  if (P.head === "helm") {
    c.ellipse(cx, cy - 20, 25, 16, P.top); c.rect(cx - 25, cy - 20, 50, 10, P.top)                // the dome ends above the brow
    c.poly([cx - 18, cy - 32, cx - 6, cy - 35, cx - 8, cy - 24, cx - 18, cy - 18], P.topL); c.hline(cx - 22, cy - 10, 44, P.topS)
    c.rect(cx - 25, cy - 10, 6, 38, P.top); c.rect(cx + 19, cy - 10, 6, 38, P.topS)               // cheek guards
    for (const x of [cx - 16, cx - 6, cx + 6, cx + 16]) c.px(x, cy - 13, P.topL)
  }
  if (P.head === "hood") {
    c.poly([cx - 28, cy + 8, cx - 26, cy - 22, cx - 10, cy - 32, cx + 12, cy - 32, cx + 26, cy - 22, cx + 28, cy + 8, cx + 20, cy - 12, cx, cy - 18, cx - 20, cy - 12], P.hood)
    c.poly([cx + 12, cy - 32, cx + 28, cy - 18, cx + 28, cy + 8, cx + 20, cy - 12], P.hoodS)
    if (P.near === "knife") {                                                                      // the scarf over the mouth: only the eyes show
      c.poly([cx - 22, cy + 4, cx + 22, cy + 4, cx + 20, cy + 26, cx - 20, cy + 26], P.hoodS)
      c.hline(cx - 20, cy + 5, 40, P.hood); if (dying) c.ellipse(cx + 4, cy + 14, 4, 3, "#580808")
    }
  }
  if (P.head === "cap") { c.poly([cx - 23, cy - 8, cx - 18, cy - 26, cx + 2, cy - 32, cx + 20, cy - 26, cx + 24, cy - 8], P.cap); c.hline(cx - 22, cy - 8, 46, P.hair || P.skinS) }
  if (P.head === "veil") { c.poly([cx - 24, cy - 12, cx - 14, cy - 28, cx + 14, cy - 28, cx + 24, cy - 12], P.veil); c.hline(cx - 22, cy - 12, 44, P.veilS)
    c.rect(cx - 26, cy - 12, 5, 34, P.veil); c.rect(cx + 21, cy - 12, 5, 34, P.veilS) }
  if (P.head === "hat") { c.poly([cx - 40, cy - 14, cx + 40, cy - 14, cx + 34, cy - 8, cx - 34, cy - 8], P.hat); c.poly([cx - 18, cy - 14, cx - 14, cy - 36, cx + 14, cy - 36, cx + 18, cy - 14], P.hat)
    c.hline(cx - 14, cy - 36, 28, P.hatL); c.hline(cx - 18, cy - 16, 36, P.hatL) }
  if (P.head === "hair") {
    const h = P.hair
    if (P.hairStyle === "messy") { c.poly([cx - 22, cy - 2, cx - 22, cy - 20, cx - 12, cy - 30, cx + 4, cy - 31, cx + 18, cy - 26, cx + 23, cy - 10, cx + 14, cy - 18, cx + 4, cy - 14, cx - 6, cy - 20, cx - 14, cy - 10], h)
      for (const [x, y] of [[cx - 16, cy - 32], [cx - 4, cy - 34], [cx + 10, cy - 33], [cx + 22, cy - 22]]) c.line(x, y, x + 2, y + 6, h, 2) }
    if (P.hairStyle === "grey" || P.hairStyle === "short") c.poly([cx - 22, cy - 6, cx - 18, cy - 24, cx - 4, cy - 30, cx + 12, cy - 28, cx + 22, cy - 14, cx + 20, cy - 8, cx + 8, cy - 18, cx - 14, cy - 14], h)
    if (P.hairStyle === "tied" || P.hairStyle === "bun") c.poly([cx - 22, cy - 4, cx - 18, cy - 24, cx - 2, cy - 30, cx + 14, cy - 27, cx + 22, cy - 12, cx + 8, cy - 20, cx - 12, cy - 16], h)
  }
  if (P.far === "lens") {                                                                          // the lens over the right eye: squinted behind the glow
    c.ellipse(cx - 9, cy - 2, 9, 9, P.rim); c.ellipse(cx - 9, cy - 2, 7, 7, P.glow); c.ellipse(cx - 11, cy - 4, 2, 2, P.core)
    c.rect(cx - 30, cy + 2, 14, 30, P.wrap); c.ellipse(cx - 24, cy + 2, 7, 5, P.wrap)              // the wrapped hand holding it
  }
  c.box(0, 0, PS, PS, "#060707")
}

// eyes, brows, nose and mouth for one expression; eyes sit at cy - 2, the mouth at cy + 14
function face(c, P, expr, cx, cy) {
  const ey = cy - 2, L = cx - 9, R = cx + 9, K = "#060707", dark = P.skinS, white = "#C6C6BA"
  const look = P.hairStyle === "grey" && expr !== "surprised" ? 2 : P.vials && expr !== "surprised" ? 2 : 0   // eyes that never lift first / on the purse
  const wide = expr === "afraid" || expr === "surprised", shut = expr === "dying" && !P.eye
  for (const [x, side] of [[L, -1], [R, 1]]) {
    if (P.far === "lens" && side < 0) continue                                                     // behind the lens
    const w = 7, h = wide ? 5 : expr === "strained" ? 2 : 3
    if (shut) { c.hline(x - 3, ey + 1, 7, K); c.hline(x - 3, ey, 7, dark); continue }
    c.rect(x - 3, ey - Math.floor(h / 2), w, h, white)
    const pupil = P.eye || K, px = x - 1 + (expr === "doubtful" ? 2 : 0), py = ey - (h > 3 ? 1 : 0) + look - (look ? 1 : 0)
    c.rect(px, py, 2, Math.min(h, 2), pupil)
    if (P.eye) c.px(px, py, P.eye)
    if (expr === "dying" && P.eye) c.hline(x - 3, ey - 2, 7, dark)                                // heavy lids, but the eyes never close
    if (P.hairStyle === "tied" || P.vials === undefined && P.head === "cap") c.hline(x - 3, ey + 2, 7, dark)   // tired eyes, eye-bags
    // brows
    const by = ey - 6 - (wide ? 3 : 0)
    if (expr === "steady" || expr === "dying") c.hline(x - 4, by, 9, P.hair || "#363636")
    else if (expr === "strained") c.line(x - 4, by - (side < 0 ? 1 : -2), x + 4, by - (side < 0 ? -2 : 1), P.hair || "#363636", 2)
    else if (expr === "afraid") c.line(x - 4, by + (side < 0 ? 2 : -1), x + 4, by + (side < 0 ? -1 : 2), P.hair || "#363636", 2)
    else if (expr === "surprised") c.hline(x - 4, by - 1, 9, P.hair || "#363636")
    else if (expr === "doubtful") c.line(x - 4, by + (side < 0 ? 2 : -2), x + 4, by + (side < 0 ? 1 : -3), P.hair || "#363636", 2)
  }
  if (P.head === "hood" && P.near === "knife") return                                               // the scarf hides the rest
  // nose (lit side), with the Knight's broken bend
  c.poly([cx - 1, ey + 2, cx + 2, ey + 2, cx + 4, ey + 10, cx + 2, ey + 12, cx - 2, ey + 12], P.skin)
  c.line(cx + 2, ey + 3, cx + 4, ey + 10, dark); if (P.head === "helm") c.px(cx + 4, ey + 6, dark)
  // mouth
  const my = cy + 14
  if (P.eye && (expr === "steady" || expr === "surprised")) { c.line(cx - 6, my + 1, cx + 7, my - 2, K); c.px(cx + 8, my - 3, K) }    // lopsided, too-cheerful half-grin
  else if (P.vials && expr === "steady") { c.line(cx - 9, my - 2, cx, my + 2, K); c.line(cx, my + 2, cx + 9, my - 2, K); c.hline(cx - 6, my, 12, white) }   // wide welcoming grin
  else if (expr === "steady") c.hline(cx - 5, my, 10, K)
  else if (expr === "strained") { c.hline(cx - 5, my, 10, K); c.px(cx - 6, my + 1, K); c.px(cx + 5, my + 1, K); c.px(R + 5, ey - 6, "#8FA3A8") }   // grimace, a bead of sweat
  else if (expr === "afraid") { c.ellipse(cx, my + 1, 4, 3, K); c.hline(cx - 2, my - 1, 5, white) }
  else if (expr === "surprised") c.ellipse(cx, my + 1, 3, 4, K)
  else if (expr === "doubtful") { c.line(cx - 5, my + 1, cx + 5, my - 1, K); c.px(cx - 6, my + 2, K) }
  else if (expr === "dying") { c.ellipse(cx, my + 1, 3, 2, K); c.line(cx + 3, my + 2, cx + 5, my + 10, "#580808", 2) }   // a trickle of blood
}

function portraitSheet(id, P, exprs) {
  anim(id + "_portraits", { w: PS, h: PS, frames: exprs.length, fps: 1 }, (c) => portrait(c, P, exprs[c.frame]))
}
for (const id of FULL) portraitSheet(id, C[id], EXPR_DIALOGUE)
for (const [cls, vs] of Object.entries(VARIANTS)) vs.forEach((v, i) => portraitSheet(cls + (i ? "_r" + i : ""), { ...C[cls], ...v }, EXPR_STATE))
portraitSheet("merchant", C.merchant, EXPR_MERCHANT)
