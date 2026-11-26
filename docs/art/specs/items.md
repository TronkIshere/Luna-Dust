# Canto I item art spec (Phase 6.5 input)

> Written by #297 `P6-ART-06` under D-50, batched for Phase 6.5 under D-52. Phase 6 ships **one shared icon per item slot**; this spec is what #331 `P65-ART-05` generates from. #326 folds it into the asset inventory.

## How to read this spec

- **IDs.** One section per item, headed by its content ID. The roster is **spec-first** (D-51): the 24 first-stage items of `docs/CANTO_I_PRODUCTION_SPEC.md` §6 plus the prologue gear ITM_001 and ITM_002 (`docs/canon/CANTO_I_PLAN.md` §1 scope), named `canto1:<snake_case>`. The Lore Bible ITM number is kept in its own field. #289 `P6-RL-03` reconciled these IDs with the pack (`content/cantos/canto_01/items.json`, no ID changes); `scripts/ci/check_art_specs.py` keeps this file and `game/assets/art/items/item_art.json` in step.
- **Sizes (density D-52).** Icons are 32×32 world px in the pack grid and 96×96 world px in the inspect panel (spec §4.5). They are **authored at 2× (64×64 art px)**: the grid shows the 2× source scaled to 32×32 on the detail layer, the inspect panel scales the same source to 96×96, so the inspect view shows real detail, not enlarged pixels. The "Inspect view" field names the detail that must read there. Light from the upper left; outline 1 px `#060707`; palette hexes only.
- **Rarity** follows spec §4.4: the glyph sits on the slot frame, so the icon itself only gets the treatment named.
- **Lore text** is the team's (C-12): each "Lore ID" field names the EN/VI string ID (`game/i18n/canto1.{en,vi}.json`, #289). Quoted Lore Bible flavour lines guide the inspect detail.
- **Generation group** (P6.5 plan §6a): every item icon is one cell of `icons_items`.

## Batch (Phase 6.5, D-52)

### `icons_items`: one sheet, one generation

- Sheet: 6 columns × 5 rows of 64×64 art-px cells (384×320 art px), row-major in the order of this file; the "Sheet cell" field gives (row, column), 0-based. If the Pixel Lab canvas limit recorded by #326 is smaller, split by whole rows and keep the cell numbering.
- **Style reference:** the `icons_skills` sheet (same plate, frame, light and outline; see `docs/art/specs/skills.md`), so items and skills read as one set. Items differ from skill icons by subject only: an object, not an action.
- **Icon style (every cell):** the object at a slight three-quarter angle, centred, filling about 70 % of the plate; one highlight on the focal edge; at most 16 colours; rarity is shown by the slot frame glyph, so the icon itself adds only the treatment in its "Rarity treatment" field.
- **Shared silhouettes:** the empty vial and the full dust vial use the same vial outline (only the contents differ), so they are drawn side by side in adjacent cells.

## Shared placeholders (Phase 6)

| Slot | Asset | Used by |
|---|---|---|
| weapon | `game/assets/art/items/item_icons.png` frame 0 | 6 items |
| armour | `game/assets/art/items/item_icons.png` frame 1 | 4 items |
| trinket | `game/assets/art/items/item_icons.png` frame 2 | 4 items |
| consumable | `game/assets/art/items/item_icons.png` frame 3 | 5 items |
| story | `game/assets/art/items/item_icons.png` frame 4 | 5 items |
| material | `game/assets/art/items/item_icons.png` frame 5 | 2 items |

## Weapons

### `canto1:knight_longsword`

| Field | Value |
|---|---|
| Name (EN / VI) | Knight longsword / Trường kiếm hiệp sĩ |
| Slot | weapon |
| Lore ID | none (new, spec §6); text `canto1:item.knight_longsword.lore` |
| Effect | Knight starter weapon — damage 6–11, crit +3 (knight) |
| Subject | a straight temple longsword |
| Silhouette | long diagonal blade, cross guard, leather grip, round pommel |
| Materials | iron blade, oak and leather grip, iron guard |
| Colours | `#AEAEA2`/`#D2D2C6` blade edge, `#424242` guard, `#584838` grip, `#8A5A2B` Guild cord on the grip |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the fuller line down the blade, the cord wrap and a nick near the tip read |
| Sheet cell | (0, 0) |
| Placeholder | `item_icons.png` frame 0 |
| Generation group | `icons_items` cell (0, 0) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.2 |

### `canto1:rogue_paired_knives`

| Field | Value |
|---|---|
| Name (EN / VI) | Rogue paired knives / Cặp dao đôi |
| Slot | weapon |
| Lore ID | none (new, spec §6); text `canto1:item.rogue_paired_knives.lore` |
| Effect | Rogue starter weapon — damage 4–8, accuracy +5, crit +6, speed +1 (rogue) |
| Subject | two short knives crossed |
| Silhouette | two small blades in an X, reverse-grip handles down |
| Materials | steel blades, wrapped leather handles |
| Colours | `#96968A` blades, `#C6C6BA` edges, `#2E2219` handles |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the wrap pattern and the edge glints on both blades read |
| Sheet cell | (0, 1) |
| Placeholder | `item_icons.png` frame 0 |
| Generation group | `icons_items` cell (0, 1) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.3 |

### `canto1:barber_bone_saw`

| Field | Value |
|---|---|
| Name (EN / VI) | Barber-Surgeon bone saw / Cưa xương |
| Slot | weapon |
| Lore ID | none (new, spec §6); text `canto1:item.barber_bone_saw.lore` |
| Effect | Barber-Surgeon starter weapon — damage 4–7, crit +3 (barber_surgeon) |
| Subject | a short toothed surgeon saw |
| Silhouette | squat saw blade with a visible tooth line, handle lower left |
| Materials | steel blade, brass-fitted wooden handle |
| Colours | `#C6C6BA` blade, `#8C7A4A` handle, `#580808` old stains |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× each tooth and the dried stain along the blade read |
| Sheet cell | (0, 2) |
| Placeholder | `item_icons.png` frame 0 |
| Generation group | `icons_items` cell (0, 2) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.4 |

### `canto1:dustreader_dust_lens`

| Field | Value |
|---|---|
| Name (EN / VI) | Dustreader dust lens / Thấu kính bụi |
| Slot | weapon |
| Lore ID | none (new, spec §6); text `canto1:item.dustreader_dust_lens.lore` |
| Effect | Dustreader starter weapon, a focus — damage 3–6, crit +2 (dustreader) |
| Subject | a round lens in a worn rim |
| Silhouette | circle lens with a short handle, faint glow inside |
| Materials | ground crystal, leather-bound brass rim |
| Colours | `#8FC7C4` lens glow, `#C6E6E2` core, `#685848` rim |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the scratches on the glass and a dust mote caught inside read |
| Sheet cell | (0, 3) |
| Placeholder | `item_icons.png` frame 0 |
| Generation group | `icons_items` cell (0, 3) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.5 |

### `canto1:priestess_holy_rod`

| Field | Value |
|---|---|
| Name (EN / VI) | Priestess holy rod / Cần thánh |
| Slot | weapon |
| Lore ID | none (new, spec §6); text `canto1:item.priestess_holy_rod.lore` |
| Effect | Priestess starter weapon — damage 3–5, accuracy +3 (priestess) |
| Subject | an upright rod with a cross-shaped head |
| Silhouette | vertical rod, small cross head, wrapped grip |
| Materials | pale wood, iron head, cloth wrap |
| Colours | `#D2D2C6` rod, `#C9B26A` head, `#121212` stole band |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the worn grip cloth and the engraved head read |
| Sheet cell | (0, 4) |
| Placeholder | `item_icons.png` frame 0 |
| Generation group | `icons_items` cell (0, 4) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.6 |

### `canto1:rusted_sword`

| Field | Value |
|---|---|
| Name (EN / VI) | Rusted sword / Thanh kiếm gỉ |
| Slot | weapon |
| Lore ID | ITM_001; text `canto1:item.rusted_sword.lore` |
| Effect | Damage 4–6; the Awakened's prologue weapon |
| Subject | a rusted longsword in a rotten scabbard |
| Silhouette | diagonal blade half out of a scabbard |
| Materials | rusted iron, bright edge, rotten leather scabbard |
| Colours | `#727266` rust, `#D2D2C6` focal edge, `#584838` scabbard |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the rot of the scabbard and the still-bright edge ("lưỡi vẫn sáng") read |
| Sheet cell | (0, 5) |
| Placeholder | `item_icons.png` frame 0 |
| Generation group | `icons_items` cell (0, 5) (#331) |
| Sources | Lore Bible XVIII item table (ITM_001); CANTO_I_PLAN §5.1 |

## Armour

### `canto1:temple_plate`

| Field | Value |
|---|---|
| Name (EN / VI) | Temple plate / Giáp đền |
| Slot | armour |
| Lore ID | none (new, spec §6); text `canto1:item.temple_plate.lore` |
| Effect | Heavy armour — protection +20 (knight) |
| Subject | a temple breastplate with a surcoat edge |
| Silhouette | broad breastplate, pauldrons, cloth hem below |
| Materials | plate iron, wool surcoat |
| Colours | `#424242` plate, `#C6C6BA` edge, `#727266` surcoat |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the rivets and the temple mark on the chest read |
| Sheet cell | (1, 0) |
| Placeholder | `item_icons.png` frame 1 |
| Generation group | `icons_items` cell (1, 0) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.2 |

### `canto1:patched_leathers`

| Field | Value |
|---|---|
| Name (EN / VI) | Patched leathers / Giáp da vá |
| Slot | armour |
| Lore ID | none (new, spec §6); text `canto1:item.patched_leathers.lore` |
| Effect | Light armour — protection +5, dodge +10 (rogue, barber_surgeon) |
| Subject | a patched leather jerkin |
| Silhouette | fitted jerkin with mismatched patches and a scarf |
| Materials | boiled leather, stitched patches |
| Colours | `#584838` leather, `#3A2A20` patches, `#4E4E42` scarf |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the stitch lines around each patch read |
| Sheet cell | (1, 1) |
| Placeholder | `item_icons.png` frame 1 |
| Generation group | `icons_items` cell (1, 1) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.3 |

### `canto1:pilgrim_robe`

| Field | Value |
|---|---|
| Name (EN / VI) | Pilgrim robe / Áo choàng hành hương |
| Slot | armour |
| Lore ID | none (new, spec §6); text `canto1:item.pilgrim_robe.lore` |
| Effect | Cloth armour — dodge +10 (dustreader, priestess) |
| Subject | a hooded pilgrim robe |
| Silhouette | long robe with a hood and a rope belt |
| Materials | wool robe, hemp rope |
| Colours | `#5A5A4E` robe, `#4E4E42` shadow, `#8C7A4A` rope |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the frayed hem and the rope knot read |
| Sheet cell | (1, 2) |
| Placeholder | `item_icons.png` frame 1 |
| Generation group | `icons_items` cell (1, 2) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §5.5 |

### `canto1:holed_plate`

| Field | Value |
|---|---|
| Name (EN / VI) | Holed plate / Giáp thủng |
| Slot | armour |
| Lore ID | ITM_002; text `canto1:item.holed_plate.lore` |
| Effect | Armour 2; the Awakened's prologue armour (worn) |
| Subject | a breastplate with a hole, one pauldron missing |
| Silhouette | breastplate with one pauldron and a hole in the plate |
| Materials | dull iron, padding showing through the hole |
| Colours | `#424242` plate, `#363636` shadow, `#5A5A4E` padding |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the hole and the missing left pauldron read ("Còn đủ. Gần đủ.") |
| Sheet cell | (1, 3) |
| Placeholder | `item_icons.png` frame 1 |
| Generation group | `icons_items` cell (1, 3) (#331) |
| Sources | Lore Bible XVIII item table (ITM_002); CANTO_I_PLAN §5.1 |

## Trinkets

### `canto1:broken_rosary`

| Field | Value |
|---|---|
| Name (EN / VI) | Broken rosary / Chuỗi hạt gãy |
| Slot | trinket |
| Lore ID | ITM_008; text `canto1:item.broken_rosary.lore` |
| Effect | Lore item, no effect |
| Subject | a snapped string of green stone beads |
| Silhouette | loose loop of beads, broken at one end |
| Materials | stone beads, worn cord |
| Colours | `#385858` beads, `#AEAEA2` cord |
| Rarity treatment | Story ✦ `#D9A441`: a 1-pixel `#D9A441` glint on the focal point; glyph in the slot frame |
| Inspect view (3×) | At 3× one bead visibly gnawed down ("một hạt bị cắn mòn") reads |
| Sheet cell | (1, 4) |
| Placeholder | `item_icons.png` frame 2 |
| Generation group | `icons_items` cell (1, 4) (#331) |
| Sources | Lore Bible XVIII item table (ITM_008); CANTO_I_PRODUCTION_SPEC §6 |

### `canto1:tide_eye_tooth_charm`

| Field | Value |
|---|---|
| Name (EN / VI) | Tide-Eye tooth charm / Bùa răng Mắt Triều |
| Slot | trinket |
| Lore ID | absorbs ITM_011 (D-48); text `canto1:item.tide_eye_tooth_charm.lore` |
| Effect | Trinket — accuracy +2, crit +4 (any class) |
| Subject | a small hooked tooth on a cord |
| Silhouette | curved tooth hanging from a loop |
| Materials | tooth, sinew cord |
| Colours | `#AEAEA2` tooth, `#8FC7C4` glowing rim, `#685848` cord |
| Rarity treatment | Uncommon ◆ `#B9B07A`: one 1 px highlight line on the focal edge; glyph in the slot frame |
| Inspect view (3×) | At 3× the glow along the tooth rim ("sáng ở rìa") reads |
| Sheet cell | (1, 5) |
| Placeholder | `item_icons.png` frame 2 |
| Generation group | `icons_items` cell (1, 5) (#331) |
| Sources | Lore Bible XVIII item table (ITM_011); CANTO_I_PRODUCTION_SPEC §6; D-48 |

### `canto1:lamp_keepers_wick`

| Field | Value |
|---|---|
| Name (EN / VI) | Lamp-Keeper's wick / Bấc Người Giữ Đèn |
| Slot | trinket |
| Lore ID | none (new, spec §6); text `canto1:item.lamp_keepers_wick.lore` |
| Effect | Trinket, light-themed — accuracy +4, stress taken % +3 (any class) |
| Subject | a burnt wick in a tiny iron cage |
| Silhouette | small cage with a curled wick inside |
| Materials | iron cage, charred wick |
| Colours | `#363636` cage, `#C6C6BA` pale ember, `#4E4E42` soot |
| Rarity treatment | Uncommon ◆ `#B9B07A`: one 1 px highlight line on the focal edge; glyph in the slot frame |
| Inspect view (3×) | At 3× the ember still glowing faintly in the wick reads |
| Sheet cell | (2, 0) |
| Placeholder | `item_icons.png` frame 2 |
| Generation group | `icons_items` cell (2, 0) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §6.1 (Lamp-Keeper) |

### `canto1:shell_scale_ward`

| Field | Value |
|---|---|
| Name (EN / VI) | Shell-scale ward / Bùa vảy ốc |
| Slot | trinket |
| Lore ID | none (new, spec §6); text `canto1:item.shell_scale_ward.lore` |
| Effect | Trinket, defensive — protection +5, speed -1 (any class) |
| Subject | a spiral shell plate on a thong |
| Silhouette | round spiral plate with a hole for the cord |
| Materials | shell, leather thong |
| Colours | `#4E4E42` shell, `#AEAEA2` ridges, `#8FC7C4` dust seam |
| Rarity treatment | Uncommon ◆ `#B9B07A`: one 1 px highlight line on the focal edge; glyph in the slot frame |
| Inspect view (3×) | At 3× the spiral ridges and one teal seam read |
| Sheet cell | (2, 1) |
| Placeholder | `item_icons.png` frame 2 |
| Generation group | `icons_items` cell (2, 1) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §6.2 (Shellback) |

## Consumables

### `canto1:clean_bandage`

| Field | Value |
|---|---|
| Name (EN / VI) | Clean bandage / Băng vải sạch |
| Slot | consumable |
| Lore ID | ITM_006; text `canto1:item.clean_bandage.lore` |
| Effect | Heal 6, clears Bleed |
| Subject | a rolled white bandage |
| Silhouette | tight roll with a loose tail |
| Materials | linen |
| Colours | `#C6C6BA` linen, `#AEAEA2` shadow |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the weave and the loose tail read ("Vải trắng cuối cùng") |
| Sheet cell | (2, 2) |
| Placeholder | `item_icons.png` frame 3 |
| Generation group | `icons_items` cell (2, 2) (#331) |
| Sources | Lore Bible XVIII item table (ITM_006); CANTO_I_PRODUCTION_SPEC §6 |

### `canto1:hard_bread`

| Field | Value |
|---|---|
| Name (EN / VI) | Hard bread / Bánh cứng |
| Slot | consumable |
| Lore ID | ITM_004; text `canto1:item.hard_bread.lore` |
| Effect | Heal 4 out of combat |
| Subject | a stone-hard loaf |
| Silhouette | round loaf with cracked crust |
| Materials | old bread |
| Colours | `#8C7A4A` crust, `#685848` cracks |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the cracks in the crust read ("Cứng như đá") |
| Sheet cell | (2, 3) |
| Placeholder | `item_icons.png` frame 3 |
| Generation group | `icons_items` cell (2, 3) (#331) |
| Sources | Lore Bible XVIII item table (ITM_004); CANTO_I_PRODUCTION_SPEC §6 |

### `canto1:murky_water`

| Field | Value |
|---|---|
| Name (EN / VI) | Murky water / Nước đục |
| Slot | consumable |
| Lore ID | ITM_005; text `canto1:item.murky_water.lore` |
| Effect | Heal 3 |
| Subject | a stoppered flask of cloudy water |
| Silhouette | small round flask with a cork |
| Materials | clay flask, cork |
| Colours | `#5A5A4E` flask, `#385858` water, `#584838` cork |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the silt line in the water reads |
| Sheet cell | (2, 4) |
| Placeholder | `item_icons.png` frame 3 |
| Generation group | `icons_items` cell (2, 4) (#331) |
| Sources | Lore Bible XVIII item table (ITM_005); CANTO_I_PRODUCTION_SPEC §6 |

### `canto1:lantern_oil`

| Field | Value |
|---|---|
| Name (EN / VI) | Lantern oil / Dầu đèn |
| Slot | consumable |
| Lore ID | none (new, spec §6); text `canto1:item.lantern_oil.lore` |
| Effect | Refuels the lantern; denies the Root-Mother's root bed (CANTO_I_PLAN §6.1) |
| Subject | a small oil can with a spout |
| Silhouette | squat can, long spout, drip |
| Materials | tin can, oil |
| Colours | `#727266` tin, `#B8862B` oil drip |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the dent in the can and the drip read |
| Sheet cell | (2, 5) |
| Placeholder | `item_icons.png` frame 3 |
| Generation group | `icons_items` cell (2, 5) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6; CANTO_I_PLAN §6.1 |

### `canto1:bitter_herbs`

| Field | Value |
|---|---|
| Name (EN / VI) | Bitter herbs / Thảo dược đắng |
| Slot | consumable |
| Lore ID | none (new, spec §6); text `canto1:item.bitter_herbs.lore` |
| Effect | Consumable — stress -5, out of combat |
| Subject | a tied bundle of dried herbs |
| Silhouette | small bundle bound with string |
| Materials | dried leaves, string |
| Colours | `#3E4A32` leaves, `#5A5A4E` stems, `#AEAEA2` string |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the leaf shapes and the knot read |
| Sheet cell | (3, 0) |
| Placeholder | `item_icons.png` frame 3 |
| Generation group | `icons_items` cell (3, 0) (#331) |
| Sources | CANTO_I_PRODUCTION_SPEC §6 |

## Story items

### `canto1:empty_vial`

| Field | Value |
|---|---|
| Name (EN / VI) | Empty vial / Lọ nhỏ rỗng |
| Slot | story |
| Lore ID | ITM_003; text `canto1:item.empty_vial.lore` |
| Effect | Holds 1 dust mote to light the fire |
| Subject | a small empty glass vial |
| Silhouette | slim vial with a stopper |
| Materials | glass, cork |
| Colours | `#AEAEA2` glass, `#C6C6BA` highlight, `#584838` cork |
| Rarity treatment | Story ✦ `#D9A441`: a 1-pixel `#D9A441` glint on the focal point; glyph in the slot frame |
| Inspect view (3×) | At 3× the empty interior and a fingerprint smudge read ("Kích cỡ vừa tay") |
| Sheet cell | (3, 1) |
| Placeholder | `item_icons.png` frame 4 |
| Generation group | `icons_items` cell (3, 1) (#331) |
| Sources | Lore Bible XVIII item table (ITM_003); CANTO_I_PLAN §5.1 |

### `canto1:full_dust_vial`

| Field | Value |
|---|---|
| Name (EN / VI) | Full dust vial / Lọ bụi đầy |
| Slot | story |
| Lore ID | ITM_014; text `canto1:item.full_dust_vial.lore` |
| Effect | Lights the guild-hall hearth |
| Subject | the vial full of glowing dust |
| Silhouette | same slim vial, glowing contents |
| Materials | glass, cork, Luna Dust |
| Colours | `#8FC7C4` dust, `#C6E6E2` core, `#AEAEA2` glass |
| Rarity treatment | Story ✦ `#D9A441`: a 1-pixel `#D9A441` glint on the focal point; glyph in the slot frame |
| Inspect view (3×) | At 3× the dust visibly pulsing ("Nhịp đập nhẹ") reads; same silhouette as the empty vial |
| Sheet cell | (3, 2) |
| Placeholder | `item_icons.png` frame 4 |
| Generation group | `icons_items` cell (3, 2) (#331) |
| Sources | Lore Bible XVIII item table (ITM_014); CANTO_I_PLAN §5.1 |

### `canto1:remembering_armour_shard`

| Field | Value |
|---|---|
| Name (EN / VI) | Remembering armour shard / Mảnh giáp nhớ |
| Slot | story |
| Lore ID | ITM_007; text `canto1:item.remembering_armour_shard.lore` (variant `canto1:item.remembering_armour_shard.lore_dimmed` once `canto1:moonwatch_beast_defeated` is set) |
| Effect | Opens the Z1b hatch; its text changes with nearby Luna Dust |
| Subject | a jagged armour fragment glowing faintly |
| Silhouette | irregular plate shard with an engraved edge |
| Materials | old plate iron |
| Colours | `#424242` iron, `#8FC7C4` glow (weak near Luna Dust, strong near old battlefields) |
| Rarity treatment | Story ✦ `#D9A441`: a 1-pixel `#D9A441` glint on the focal point; glyph in the slot frame |
| Inspect view (3×) | At 3× the engraving and a glow that two states show (dim / strong) read |
| Sheet cell | (3, 3) |
| Placeholder | `item_icons.png` frame 4 |
| Generation group | `icons_items` cell (3, 3) (#331) |
| Sources | Lore Bible XVIII item table (ITM_007); CANTO_I_PLAN §3 B09 |

### `canto1:temple_badge`

| Field | Value |
|---|---|
| Name (EN / VI) | Temple badge / Huy hiệu dòng đền |
| Slot | story |
| Lore ID | ITM_009; text `canto1:item.temple_badge.lore` |
| Effect | Opens the oath journal entry |
| Subject | a temple-order badge on a strap |
| Silhouette | round badge with a mark, short strap |
| Materials | brass, leather |
| Colours | `#8C7A4A` brass, `#D9A441` mark, `#584838` strap |
| Rarity treatment | Story ✦ `#D9A441`: a 1-pixel `#D9A441` glint on the focal point; glyph in the slot frame |
| Inspect view (3×) | At 3× the order's mark reads ("Ngươi biết dấu này") |
| Sheet cell | (3, 4) |
| Placeholder | `item_icons.png` frame 4 |
| Generation group | `icons_items` cell (3, 4) (#331) |
| Sources | Lore Bible XVIII item table (ITM_009); CANTO_I_PLAN §5.1 |

### `canto1:debt_note`

| Field | Value |
|---|---|
| Name (EN / VI) | Debt note / Giấy ghi nợ |
| Slot | story |
| Lore ID | ITM_015; text `canto1:item.debt_note.lore` |
| Effect | Owes the merchant one vial of dust (the first economic motive) |
| Subject | a folded note with a ledger seal |
| Silhouette | folded paper with neat lines and a wax dot |
| Materials | paper, wax |
| Colours | `#AEAEA2` paper, `#5A5A4E` ink, `#880808` wax |
| Rarity treatment | Story ✦ `#D9A441`: a 1-pixel `#D9A441` glint on the focal point; glyph in the slot frame |
| Inspect view (3×) | At 3× the careful handwriting lines read ("Chữ viết nắn nót") |
| Sheet cell | (3, 5) |
| Placeholder | `item_icons.png` frame 4 |
| Generation group | `icons_items` cell (3, 5) (#331) |
| Sources | Lore Bible XVIII item table (ITM_015); CANTO_I_PLAN §2 |

## Materials

### `canto1:dust_shard`

| Field | Value |
|---|---|
| Name (EN / VI) | Dust shard / Mảnh bụi mặt trăng |
| Slot | material |
| Lore ID | ITM_013; text `canto1:item.dust_shard.lore` |
| Effect | Currency and material, value by purity |
| Subject | a glowing moon-dust crystal shard |
| Silhouette | narrow diamond shard |
| Materials | Luna Dust crystal |
| Colours | `#8FC7C4` crystal, `#C6E6E2` core, `#385858` shadow |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the inner facets and the pale glow read ("Phát sáng xanh nhạt") |
| Sheet cell | (4, 0) |
| Placeholder | `item_icons.png` frame 5 |
| Generation group | `icons_items` cell (4, 0) (#331) |
| Sources | Lore Bible XVIII item table (ITM_013); CANTO_I_PRODUCTION_SPEC §6 |

### `canto1:dust_root_seed`

| Field | Value |
|---|---|
| Name (EN / VI) | Dust-Root seed / Hạt Rễ Bụi |
| Slot | material |
| Lore ID | ITM_012; text `canto1:item.dust_root_seed.lore` |
| Effect | Crafting material (later) |
| Subject | a knotted seed with tiny crystal buds |
| Silhouette | small rounded seed with root threads |
| Materials | seed husk, crystal buds |
| Colours | `#584838` husk, `#8FC7C4` buds, `#AEAEA2` root threads |
| Rarity treatment | Common ● `#AEAEA2`: no glow; the slot frame carries the glyph, the icon stays plain |
| Inspect view (3×) | At 3× the root threads and a faint warmth (one `#B8862B` pixel) read ("Còn ấm") |
| Sheet cell | (4, 1) |
| Placeholder | `item_icons.png` frame 5 |
| Generation group | `icons_items` cell (4, 1) (#331) |
| Sources | Lore Bible XVIII item table (ITM_012); CANTO_I_PLAN §6.1 (Dust-Root) |
