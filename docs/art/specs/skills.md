# Canto I skill art spec (Phase 6.5 input)

> Written by #294 `P6-ART-03` under D-50. Phase 6 ships **shared placeholders** only (one per function); this spec is what #331 `P65-ART-05` (icons, VFX) and #329 `P65-ART-03` (caster key frames on each character sheet) generate from. #326 folds it into the asset inventory.

## How to read this spec

- **IDs.** One section per skill, headed by its content ID. The roster is **spec-first** (owner ruling 2026-11-26): the 25 prototype skills (`content/p3/characters.json`) carried into the `canto1:` namespace, the Priestess kit and the prologue kits of the Awakened, Julian and Alice from Lore XIII-F. #105 `P6-RL-01` reconciles these IDs with the pack; `scripts/ci/check_art_specs.py` keeps this file, `game/assets/art/skills/skill_art.json` and (once it exists) the pack in step.
- **Ranks and effects** quote the prototype rules; entries marked *provisional* are set by #105.
- **Sizes (spec §5.2, D-43).** Icon 32×32 world tier. Key frames on the caster rig: 80×160 cells, feet on the bottom row, light from the upper left (melee and spell 3 frames, support and defence 2). VFX strips 32×32 cells, 4 frames, from the shared library of about 20 effects (Lore XIII-E).
- **Colours** are palette hexes from `art/palette.json` (Lore XIII-A). Outline 1 px `#060707`. No `#000000` or `#FFFFFF`, no semi-transparent pixels.
- **Placeholder** names the shared Phase 6 asset the skill uses now. **Generation group** is the Phase 6.5 batch it belongs to (P6.5 plan §6: generate by group): `icons_skills_<owner>` (one sheet of icons per owner), `sheet_<owner>` (the key frames go on that character's sheet in #329), and the VFX family `fx_impacts`, `fx_restoration`, `fx_auras` or `fx_status`.

## Shared placeholders (Phase 6)

| Function | Asset | Used by |
|---|---|---|
| Icon: melee | `game/assets/art/skills/skill_icons.png` frame 0 | 15 skills |
| Icon: spell | `game/assets/art/skills/skill_icons.png` frame 1 | 6 skills |
| Icon: support | `game/assets/art/skills/skill_icons.png` frame 2 | 16 skills |
| Icon: defence | `game/assets/art/skills/skill_icons.png` frame 3 | 6 skills |
| Caster pose | the caster's own rig `game/assets/art/characters/<owner>_rig.png`, frame 2 (`ready`) | all key frames |
| VFX: hit | `game/assets/art/skills/skill_vfx_hit.png` | 12 skills |
| VFX: heal | `game/assets/art/skills/skill_vfx_heal.png` | 6 skills |
| VFX: buff_debuff | `game/assets/art/skills/skill_vfx_buff_debuff.png` | 17 skills |
| VFX: status | `game/assets/art/skills/skill_vfx_status.png` | 8 skills |

## Knight

Card: CANTO_I_PLAN §5.2. Pose base: longsword right hand, square shield left raised to the chin. Signature colour: #8A5A2B Guild cord.

### `canto1:knight_strike`

| Field | Value |
|---|---|
| Name (EN / VI) | Strike / Chém Thẳng |
| Owner | Knight |
| Ranks | uses 1–2 · enemy 1–3 |
| Effect | Single-target physical hit (strength). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `knight_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a longsword mid-swing |
| Icon silhouette | one diagonal blade from lower left to upper right, crossguard clear |
| Icon colours | #C6C6BA blade, #424242 guard, #584838 grip |
| Key frames | 1. wind-up: sword drawn back over the right shoulder, shield forward<br>2. strike: downward diagonal cut, front foot planted<br>3. recover: blade low and forward, shield back to the chin |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a short crescent slash arc |
| VFX motion | arc sweeps across the target in 2 frames, then breaks into 3 sparks |
| VFX colour | #C6C6BA arc, #880808 blood fleck on hit |
| VFX light | none |
| Generation group | icon `icons_skills_knight` (#331); key frames `sheet_knight` (#329); VFX `fx_impacts` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:knight_interpose`

| Field | Value |
|---|---|
| Name (EN / VI) | Interpose / Đứng Chắn |
| Owner | Knight |
| Ranks | uses 1–3 · ally 1–4 |
| Effect | Guards an ally for 2 rounds (Guard 100%). |
| Type | defence |
| Placeholder | icon `skill_icons.png` frame 3; pose `knight_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a shield in front of a small figure |
| Icon silhouette | a tall square shield covering a smaller silhouette behind it |
| Icon colours | #727266 shield face, #8A5A2B cord, #424242 rim |
| Key frames | 1. step: knight steps sideways toward the ally, shield leading<br>2. hold: shield planted at full height, head down behind the rim |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a bronze half-ring in front of the guarded ally |
| VFX motion | ring rises from the floor in 2 frames and holds faintly while Guard lasts |
| VFX colour | #B8862B ring |
| VFX light | faint warm rim, radius 16 px, 2 frames |
| Generation group | icon `icons_skills_knight` (#331); key frames `sheet_knight` (#329); VFX `fx_auras` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:knight_bash`

| Field | Value |
|---|---|
| Name (EN / VI) | Shield Bash / Đập Khiên |
| Owner | Knight |
| Ranks | uses 1–2 · enemy 1–2 |
| Effect | Physical hit with a 90% Stun. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `knight_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a shield rim striking stars |
| Icon silhouette | square shield in profile with three star points off its edge |
| Icon colours | #727266 shield, #B8862B stun points, #424242 rim |
| Key frames | 1. brace: shield pulled to the chest, shoulder low<br>2. bash: shield driven forward at head height, full body behind it<br>3. recover: shield returns to the chin, sword low |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | stone dust puff and circling stun stars |
| VFX motion | puff bursts at impact, then 3 stars circle the target head for the Stun duration |
| VFX colour | #363636 dust, #C9B26A stars |
| VFX light | none |
| Generation group | icon `icons_skills_knight` (#331); key frames `sheet_knight` (#329); VFX `fx_status` (#331) |
| Sources | Lore XIII-F (Julian: Đập khiên); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:knight_rally`

| Field | Value |
|---|---|
| Name (EN / VI) | Rally / Hiệu Triệu |
| Owner | Knight |
| Ranks | uses 1–3 · ally 1–4 |
| Effect | Clears Blind and Weaken, −6 stress on the ally. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `knight_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a raised sword with sound lines |
| Icon silhouette | upright sword point-up with two short arcs either side |
| Icon colours | #C6C6BA blade, #8FC7C4 arcs |
| Key frames | 1. call: sword raised point-up, mouth open, shield low<br>2. hold: sword still raised, chest out |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a soft teal ring on the ally |
| VFX motion | ring expands once and fades upward as motes |
| VFX colour | #8FC7C4 |
| VFX light | small teal point light on the ally, radius 24 px, fades over 3 frames |
| Generation group | icon `icons_skills_knight` (#331); key frames `sheet_knight` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Tiếng gọi); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:knight_brace`

| Field | Value |
|---|---|
| Name (EN / VI) | Brace / Trụ Vững |
| Owner | Knight |
| Ranks | uses 1–2 · self |
| Effect | Taunt on self for 1 round. |
| Type | defence |
| Placeholder | icon `skill_icons.png` frame 3; pose `knight_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a planted shield with a bold outline |
| Icon silhouette | square shield face-on with a heavy base line under it |
| Icon colours | #727266 shield, #B8862B taunt rim, #8A5A2B cord |
| Key frames | 1. plant: shield slammed to the floor in front, knees bent<br>2. hold: knight leans into the shield, sword resting on its top edge |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a bronze shield ring around the knight |
| VFX motion | ring snaps on and pulses once per round while Taunt lasts |
| VFX colour | #B8862B |
| VFX light | faint warm rim on the knight, radius 20 px |
| Generation group | icon `icons_skills_knight` (#331); key frames `sheet_knight` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Thế phòng thủ); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:knight_oathblade`

| Field | Value |
|---|---|
| Name (EN / VI) | Oathblade / Kiếm Thề |
| Owner | Knight |
| Ranks | uses 1–2 · enemy 1–3 |
| Effect | Physical hit; the knight loses 3 stress (the Oath). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `knight_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a sword with a ribbon wound on the hilt |
| Icon silhouette | diagonal blade with a short ribbon trailing from the hilt |
| Icon colours | #C6C6BA blade, #AEAEA2 oath ribbon, #8A5A2B grip |
| Key frames | 1. vow: sword held upright at the face, ribbon wrist forward<br>2. cut: wide horizontal cut at chest height<br>3. recover: blade lowered, head bowed for one beat |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a long pale slash with a ribbon trail |
| VFX motion | slash crosses the target in 2 frames; a ribbon of light follows and fades |
| VFX colour | #C6C6BA slash, #AEAEA2 ribbon |
| VFX light | none |
| Generation group | icon `icons_skills_knight` (#331); key frames `sheet_knight` (#329); VFX `fx_impacts` (#331) |
| Sources | GDD §7.4 (Oath); content/p3/characters.json (prototype kit carried into canto1) |

## Rogue

Card: CANTO_I_PLAN §5.3. Pose base: paired knives in reverse grip, knees bent, weight forward. Signature colour: #C6C6BA knife edges.

### `canto1:rogue_shiv`

| Field | Value |
|---|---|
| Name (EN / VI) | Shiv / Đâm Lén |
| Owner | Rogue |
| Ranks | uses 1–3 · enemy 1–3 |
| Effect | Fast single-target physical hit (dexterity). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `rogue_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a short knife point-first |
| Icon silhouette | small straight knife, point up-right, reverse grip hand implied |
| Icon colours | #C6C6BA edge, #96968A blade, #584838 grip |
| Key frames | 1. coil: low crouch, both knives back<br>2. stab: lunge with the right knife straight forward<br>3. recover: hop back to the crouch |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a quick thrust streak |
| VFX motion | a thin streak through the target in 1 frame, 2 sparks after |
| VFX colour | #C6C6BA streak, #880808 fleck |
| VFX light | none |
| Generation group | icon `icons_skills_rogue` (#331); key frames `sheet_rogue` (#329); VFX `fx_impacts` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:rogue_backstab`

| Field | Value |
|---|---|
| Name (EN / VI) | Backstab / Đâm Sau Lưng |
| Owner | Rogue |
| Ranks | uses 1–2 · enemy 1–4 |
| Effect | Physical hit, +25% against Marked targets (Opportunist). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `rogue_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a knife behind a hunched back |
| Icon silhouette | knife angled down into a small curved back shape |
| Icon colours | #C6C6BA edge, #4E4E42 hood shape, #880808 drop |
| Key frames | 1. vanish: crouch low, scarf pulled up, knives crossed<br>2. strike: leap forward and down, both knives driving down<br>3. recover: land in a crouch beside the target |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a dark afterimage plus a crit flash |
| VFX motion | two-frame checker-dither afterimage at the start, red flash on impact |
| VFX colour | #4E4E42 afterimage, #881818 crit |
| VFX light | none |
| Generation group | icon `icons_skills_rogue` (#331); key frames `sheet_rogue` (#329); VFX `fx_impacts` (#331) |
| Sources | GDD §7.4 (Opportunist); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:rogue_throw`

| Field | Value |
|---|---|
| Name (EN / VI) | Knife Throw / Phóng Dao |
| Owner | Rogue |
| Ranks | uses 2–4 · enemy 2–4 |
| Effect | Ranged physical hit. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `rogue_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a spinning knife |
| Icon silhouette | knife on a short curved motion line |
| Icon colours | #C6C6BA edge, #96968A blade, #727266 motion line |
| Key frames | 1. draw: right arm back, knife at the ear<br>2. release: arm snaps forward, body twisted<br>3. follow: arm down, weight on the front foot |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a spinning knife projectile |
| VFX motion | knife crosses the stage in 3 frames, spinning, and sticks with a spark |
| VFX colour | #C6C6BA knife, #B8862B spark |
| VFX light | none |
| Generation group | icon `icons_skills_rogue` (#331); key frames `sheet_rogue` (#329); VFX `fx_impacts` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:rogue_fan`

| Field | Value |
|---|---|
| Name (EN / VI) | Fan of Knives / Quạt Dao |
| Owner | Rogue |
| Ranks | uses 2–3 · enemy 2–3 |
| Effect | Physical hit with an 85% Bleed (3 rounds). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `rogue_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | three knives fanned out |
| Icon silhouette | three blades radiating up from one point |
| Icon colours | #C6C6BA edges, #580808 drops |
| Key frames | 1. gather: knives held fanned in both hands at the chest<br>2. cast: arms swing out wide, knives released<br>3. recover: arms crossed low |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | three short streaks and bleed drips |
| VFX motion | streaks fan out to the targets, then drops fall each round while Bleed lasts |
| VFX colour | #C6C6BA streaks, #580808 drips |
| VFX light | none |
| Generation group | icon `icons_skills_rogue` (#331); key frames `sheet_rogue` (#329); VFX `fx_status` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:rogue_smoke_step`

| Field | Value |
|---|---|
| Name (EN / VI) | Smoke Step / Bước Khói |
| Owner | Rogue |
| Ranks | uses 1–4 · self |
| Effect | Moves the rogue back one rank (displacement). |
| Type | defence |
| Placeholder | icon `skill_icons.png` frame 3; pose `rogue_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a puff of smoke with a foot |
| Icon silhouette | round smoke cloud with a boot heel leaving it |
| Icon colours | #5A5A4E smoke, #363636 trail, #2E2219 boot |
| Key frames | 1. drop: rogue drops a pellet, knees bent<br>2. step: rogue half-hidden in smoke, already one rank back |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a smoke puff and a floor dust trail |
| VFX motion | puff blooms over 2 frames while a dust trail slides back under the rogue |
| VFX colour | #5A5A4E puff, #363636 trail |
| VFX light | none |
| Generation group | icon `icons_skills_rogue` (#331); key frames `sheet_rogue` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-E (displacement trail); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:rogue_mark`

| Field | Value |
|---|---|
| Name (EN / VI) | Mark Prey / Đánh Dấu |
| Owner | Rogue |
| Ranks | uses 2–4 · enemy 1–4 |
| Effect | Marks an enemy for 3 rounds (95%). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `rogue_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a crosshair over a target dot |
| Icon silhouette | small ring with four ticks and a dot |
| Icon colours | #B8862B ring, #C6C6BA ticks |
| Key frames | 1. point: left knife points at the target, eyes narrowed<br>2. flick: wrist flicks a chalk pin toward the target<br>3. recover: knife back to reverse grip, crouch |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a small bronze target sigil over the enemy head |
| VFX motion | sigil fades in and stays for the Mark duration |
| VFX colour | #B8862B |
| VFX light | none |
| Generation group | icon `icons_skills_rogue` (#331); key frames `sheet_rogue` (#329); VFX `fx_auras` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

## Barber-Surgeon

Card: CANTO_I_PLAN §5.4. Pose base: bone saw low in the right hand, left hand open. Signature colour: #580808 apron stains.

### `canto1:barber_bonesaw`

| Field | Value |
|---|---|
| Name (EN / VI) | Bone Saw / Cưa Xương |
| Owner | Barber-Surgeon |
| Ranks | uses 1–2 · enemy 1–2 |
| Effect | Physical hit with an 85% Bleed (3 rounds, power 4). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `barber_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a toothed saw blade |
| Icon silhouette | short saw with a visible tooth line, handle lower left |
| Icon colours | #C6C6BA blade, #8C7A4A handle, #580808 stain |
| Key frames | 1. grab: left hand reaches for the target, saw back<br>2. saw: saw drawn across in a short pull<br>3. recover: saw lowered like a tool, apron swinging |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a ragged cut and heavy bleed drips |
| VFX motion | a jagged cut line flashes, then drips fall each round while Bleed lasts |
| VFX colour | #880808 cut, #580808 drips |
| VFX light | none |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_status` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:barber_field_surgery`

| Field | Value |
|---|---|
| Name (EN / VI) | Field Surgery / Phẫu Thuật Dã Chiến |
| Owner | Barber-Surgeon |
| Ranks | uses 2–4 · ally 1–4 |
| Effect | Strong heal; the patient gains 6 stress (painful surgery). |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `barber_rig.png` frame 2; VFX `skill_vfx_heal.png` |
| Icon subject | a needle and thread over a cut |
| Icon silhouette | curved needle with a stitched line |
| Icon colours | #C6C6BA needle, #AEAEA2 thread, #880808 cut |
| Key frames | 1. kneel: barber bends over the ally, tools out<br>2. stitch: quick pulling motion of the right hand |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a pale stitch glow with a pain flash |
| VFX motion | stitch line glows over 2 frames, then a short red pain flash on the patient |
| VFX colour | #8FC7C4 glow, #880808 flash |
| VFX light | small cold point light on the patient, radius 16 px, 2 frames |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_restoration` (#331) |
| Sources | GDD §7.4 (heals add stress); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:barber_tourniquet`

| Field | Value |
|---|---|
| Name (EN / VI) | Tourniquet / Ga-rô |
| Owner | Barber-Surgeon |
| Ranks | uses 2–4 · ally 1–4 |
| Effect | Heals and clears Bleed. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `barber_rig.png` frame 2; VFX `skill_vfx_heal.png` |
| Icon subject | a strap cinched around a limb |
| Icon silhouette | a band crossing a short limb shape with a buckle |
| Icon colours | #685848 strap, #AEAEA2 limb, #B8862B buckle |
| Key frames | 1. reach: barber grabs the ally arm with the left hand<br>2. cinch: right hand pulls the strap tight |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a tightening ring, drips stop |
| VFX motion | ring tightens over 2 frames; any bleed drips stop |
| VFX colour | #685848 ring, #8FC7C4 glint |
| VFX light | none |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_restoration` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:barber_leech_jar`

| Field | Value |
|---|---|
| Name (EN / VI) | Leech Jar / Bình Đỉa |
| Owner | Barber-Surgeon |
| Ranks | uses 2–4 · enemy 1–4 |
| Effect | Ranged hit with an 85% Blight (3 rounds). |
| Type | spell |
| Placeholder | icon `skill_icons.png` frame 1; pose `barber_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a stoppered jar with a dark shape inside |
| Icon silhouette | round jar with a cork, a curled leech silhouette inside |
| Icon colours | #AEAEA2 glass, #3E4A32 leech, #9A6FB5 crystals |
| Key frames | 1. uncork: jar held up, cork pulled with the teeth<br>2. throw: underarm toss<br>3. recover: hand wiped on the apron |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a shattering jar and a blight crystal cloud |
| VFX motion | jar breaks on the target; small crystals float around it for the Blight duration |
| VFX colour | #AEAEA2 shards, #9A6FB5 crystals |
| VFX light | faint violet glow on the target, radius 12 px |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_status` (#331) |
| Sources | Lore XIII-E (Nhiễm bụi); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:barber_bloodletting`

| Field | Value |
|---|---|
| Name (EN / VI) | Bloodletting / Trích Máu |
| Owner | Barber-Surgeon |
| Ranks | uses 3–4 · enemy 2–4 |
| Effect | Weakens the enemy for 2 rounds (90%). |
| Type | spell |
| Placeholder | icon `skill_icons.png` frame 1; pose `barber_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a lancet over a bowl |
| Icon silhouette | thin lancet angled into a shallow bowl |
| Icon colours | #C6C6BA lancet, #727266 bowl, #580808 blood |
| Key frames | 1. aim: lancet held between two fingers, arm back<br>2. flick: lancet flicked at the target<br>3. recover: bowl lowered |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a thin dark cut and a drained tint |
| VFX motion | a thin cut line, then the target desaturates one step for the Weaken duration |
| VFX colour | #580808 |
| VFX light | none |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_status` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:barber_laudanum`

| Field | Value |
|---|---|
| Name (EN / VI) | Laudanum / Thuốc Phiện Lỏng |
| Owner | Barber-Surgeon |
| Ranks | uses 2–4 · ally 1–4 |
| Effect | −15 stress on the ally, but Blinds them for 2 rounds. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `barber_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a small dark bottle with drops |
| Icon silhouette | narrow bottle tipped with two falling drops |
| Icon colours | #584838 bottle, #C9B26A drops, #AEAEA2 label |
| Key frames | 1. offer: bottle held to the ally lips<br>2. tip: bottle tipped, ally head back |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a slow amber haze over the eyes |
| VFX motion | haze drifts across the ally eyes and lingers while Blind lasts |
| VFX colour | #C9B26A haze, #4E4E42 veil |
| VFX light | none |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_auras` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:barber_amputate`

| Field | Value |
|---|---|
| Name (EN / VI) | Amputate / Cắt Cụt |
| Owner | Barber-Surgeon |
| Ranks | uses 1–3 · ally 1–4 (Last Breath, adjacent) |
| Effect | Saves a dying neighbour: heal 50%, adds a permanent scar. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `barber_rig.png` frame 2; VFX `skill_vfx_heal.png` |
| Icon subject | a saw over a crossed-out limb |
| Icon silhouette | bone saw above a short limb shape cut by a line |
| Icon colours | #C6C6BA saw, #880808 cut, #AEAEA2 limb |
| Key frames | 1. grip: barber pins the ally, saw raised high<br>2. cut: one hard downward stroke |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a hard red flash then a pale glow |
| VFX motion | one full-screen red frame, then a heal glow rises from the ally |
| VFX colour | #880808 flash, #8FC7C4 glow |
| VFX light | cold point light on the ally, radius 24 px, 3 frames |
| Generation group | icon `icons_skills_barber` (#331); key frames `sheet_barber` (#329); VFX `fx_restoration` (#331) |
| Sources | GDD §7.4 (Amputate); content/p3/characters.json (prototype kit carried into canto1) |

## Dustreader

Card: CANTO_I_PLAN §5.5. Pose base: dust lens in the left hand at the eye, right hand open at the chest. Signature colour: #8FC7C4 lens glow.

### `canto1:dust_pale_bolt`

| Field | Value |
|---|---|
| Name (EN / VI) | Pale Bolt / Tia Nhợt |
| Owner | Dustreader |
| Ranks | uses 1–4 · enemy 1–4 |
| Effect | Magic hit at any rank. |
| Type | spell |
| Placeholder | icon `skill_icons.png` frame 1; pose `dustreader_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a lens firing a pale bolt |
| Icon silhouette | round lens with a straight beam leaving it |
| Icon colours | #8FC7C4 beam, #685848 lens rim, #C6E6E2 core |
| Key frames | 1. focus: lens raised to the eye, right hand open at the chest<br>2. cast: bolt leaves the lens, robe flares<br>3. recover: lens lowered, fingertips still glowing |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a thin teal bolt with dust motes |
| VFX motion | bolt crosses the stage in 2 frames, bursts into motes on the target |
| VFX colour | #8FC7C4 bolt, #C6E6E2 core |
| VFX light | teal point light travelling with the bolt, radius 20 px |
| Generation group | icon `icons_skills_dustreader` (#331); key frames `sheet_dustreader` (#329); VFX `fx_impacts` (#331) |
| Sources | Lore XIII-E (Phép Luna Dust); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:dust_moonsight`

| Field | Value |
|---|---|
| Name (EN / VI) | Moonsight / Nhãn Nguyệt |
| Owner | Dustreader |
| Ranks | uses 2–4 · self |
| Effect | Reveals the true intent of 2 enemies; costs 3 stress. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `dustreader_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | an eye inside a crescent |
| Icon silhouette | crescent moon cupping an open eye |
| Icon colours | #8FC7C4 eye, #C6C6BA crescent, #6F7FB8 shadow |
| Key frames | 1. raise: lens held up toward the ceiling<br>2. see: head tilted back, eye glowing through the lens |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a ring of light over the enemy intent markers |
| VFX motion | small rings pulse over each revealed intent icon |
| VFX colour | #8FC7C4 rings, #6F7FB8 stress tick on the caster |
| VFX light | teal point light at the lens, radius 16 px |
| Generation group | icon `icons_skills_dustreader` (#331); key frames `sheet_dustreader` (#329); VFX `fx_auras` (#331) |
| Sources | GDD §7.4 (reveals true intents); content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:dust_silver_seams`

| Field | Value |
|---|---|
| Name (EN / VI) | Silver Seams / Đường Nứt Bạc |
| Owner | Dustreader |
| Ranks | uses 3–4 · enemy 1–4 |
| Effect | Magic hit that Marks (90%). |
| Type | spell |
| Placeholder | icon `skill_icons.png` frame 1; pose `dustreader_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a cracked stone with glowing seams |
| Icon silhouette | round stone split by a branching bright crack |
| Icon colours | #C6C6BA seams, #424242 stone, #8FC7C4 glow |
| Key frames | 1. trace: lens moves along a line in the air<br>2. release: lens snaps toward the target<br>3. recover: lens lowered |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | glowing crack lines across the target |
| VFX motion | seams draw across the target in 2 frames and stay faint while Mark lasts |
| VFX colour | #C6C6BA seams, #8FC7C4 glow |
| VFX light | faint teal glow on the target, radius 12 px |
| Generation group | icon `icons_skills_dustreader` (#331); key frames `sheet_dustreader` (#329); VFX `fx_status` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:dust_weave_wounds`

| Field | Value |
|---|---|
| Name (EN / VI) | Weave Wounds / Dệt Vết Thương |
| Owner | Dustreader |
| Ranks | uses 2–4 · ally 1–4 |
| Effect | Heals an ally; costs the caster 2 stress. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `dustreader_rig.png` frame 2; VFX `skill_vfx_heal.png` |
| Icon subject | threads of dust closing a wound |
| Icon silhouette | two curved threads meeting over a short cut |
| Icon colours | #8FC7C4 threads, #880808 cut, #C6E6E2 knot |
| Key frames | 1. reach: open right hand stretched toward the ally<br>2. weave: fingers close, threads pulled shut |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | teal threads stitching the ally |
| VFX motion | threads draw in from the caster over 2 frames and fade |
| VFX colour | #8FC7C4 |
| VFX light | teal point light on the ally, radius 20 px |
| Generation group | icon `icons_skills_dustreader` (#331); key frames `sheet_dustreader` (#329); VFX `fx_restoration` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:dust_hush`

| Field | Value |
|---|---|
| Name (EN / VI) | Hush / Lặng Câm |
| Owner | Dustreader |
| Ranks | uses 3–4 · enemy 1–4 |
| Effect | Stuns an enemy (85%). |
| Type | spell |
| Placeholder | icon `skill_icons.png` frame 1; pose `dustreader_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a finger over closed lips |
| Icon silhouette | a single raised finger in front of a mouth line |
| Icon colours | #C6C6BA finger, #6F7FB8 lips, #8FC7C4 tip |
| Key frames | 1. gesture: right finger raised to the lips<br>2. cast: finger points at the target<br>3. recover: hand back to the chest |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a closing ring of dust and still stars |
| VFX motion | ring contracts onto the target head, then 3 dim stars hang for the Stun |
| VFX colour | #8FC7C4 ring, #C9B26A stars |
| VFX light | none |
| Generation group | icon `icons_skills_dustreader` (#331); key frames `sheet_dustreader` (#329); VFX `fx_status` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

### `canto1:dust_unmaking`

| Field | Value |
|---|---|
| Name (EN / VI) | Unmaking / Tháo Rời |
| Owner | Dustreader |
| Ranks | uses 4 · enemy 2–4 |
| Effect | Heavy magic hit; costs the caster 4 HP. |
| Type | spell |
| Placeholder | icon `skill_icons.png` frame 1; pose `dustreader_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a figure dissolving into dust |
| Icon silhouette | a small silhouette whose right half breaks into dots |
| Icon colours | #8FC7C4 dust, #424242 figure, #880808 cost |
| Key frames | 1. draw: lens pressed to the eye, blood at the lens-hand fingertips<br>2. unmake: arms flung wide, lens blazing<br>3. recover: caster staggers, hand to the chest |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | the target edge breaking into rising dust |
| VFX motion | target outline flickers and sheds motes upward over 3 frames |
| VFX colour | #8FC7C4 motes, #C6E6E2 flash |
| VFX light | bright teal flash on the target, radius 32 px, 1 frame, then 2 dim frames |
| Generation group | icon `icons_skills_dustreader` (#331); key frames `sheet_dustreader` (#329); VFX `fx_impacts` (#331) |
| Sources | content/p3/characters.json (prototype kit carried into canto1) |

## Priestess

Card: CANTO_I_PLAN §5.6. Pose base: holy rod upright in the right hand, veiled, straight-backed. Signature colour: #385858 prayer beads.

### `canto1:priestess_rod_strike`

| Field | Value |
|---|---|
| Name (EN / VI) | Holy Rod Strike / Đánh Cần Thánh |
| Owner | Priestess |
| Ranks | uses 1–3 · enemy 1–2 (provisional) |
| Effect | Light physical hit. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `priestess_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a short rod with a crowned head |
| Icon silhouette | straight rod with a small cross-shaped head |
| Icon colours | #D2D2C6 rod, #C9B26A head, #121212 stole band |
| Key frames | 1. raise: rod lifted from the upright rest<br>2. strike: short overhead knock<br>3. recover: rod returns upright beside the body |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a pale arc and a small knock |
| VFX motion | arc in 1 frame, small star at the hit |
| VFX colour | #D2D2C6 arc |
| VFX light | none |
| Generation group | icon `icons_skills_priestess` (#331); key frames `sheet_priestess` (#329); VFX `fx_impacts` (#331) |
| Sources | Lore XIII-F (Nữ tư tế), GDD §7.4, D-40; ranks provisional until #105 |

### `canto1:priestess_mending`

| Field | Value |
|---|---|
| Name (EN / VI) | Mending Touch / Chữa Lành |
| Owner | Priestess |
| Ranks | uses 2–4 · ally 1–4 (provisional) |
| Effect | Heal without a stress cost; weaker than Field Surgery. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `priestess_rig.png` frame 2; VFX `skill_vfx_heal.png` |
| Icon subject | an open hand over a cut |
| Icon silhouette | palm-down hand above a short line |
| Icon colours | #C6C6BA hand, #8FC7C4 glow |
| Key frames | 1. reach: priestess lays her left hand toward the ally<br>2. hold: hand still, head bowed |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a soft teal glow rising |
| VFX motion | glow rises from the ally over 2 frames and fades |
| VFX colour | #8FC7C4 |
| VFX light | teal point light on the ally, radius 20 px |
| Generation group | icon `icons_skills_priestess` (#331); key frames `sheet_priestess` (#329); VFX `fx_restoration` (#331) |
| Sources | Lore XIII-F (Nữ tư tế), GDD §7.4, D-40; ranks provisional until #105 |

### `canto1:priestess_prayer`

| Field | Value |
|---|---|
| Name (EN / VI) | Uncertain Prayer / Lời Nguyện |
| Owner | Priestess |
| Ranks | uses 2–4 · party (provisional) |
| Effect | A prayer that may fail: on success, stress relief or a small heal on the party. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `priestess_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | clasped hands with a faint halo |
| Icon silhouette | two joined hands, a thin ring above |
| Icon colours | #C6C6BA hands, #C9B26A halo, #385858 beads |
| Key frames | 1. kneel: rod set aside, hands clasped<br>2. pray: head bowed, beads swinging |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a faint gold halo that holds or breaks |
| VFX motion | success: halo spreads to the party; failure: the halo cracks and falls as motes |
| VFX colour | #C9B26A halo, #4E4E42 broken motes |
| VFX light | warm point light on the caster, radius 24 px (success only) |
| Generation group | icon `icons_skills_priestess` (#331); key frames `sheet_priestess` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Lời nguyện, "không đảm bảo kết quả", câu 14); Lore XIII-F (Nữ tư tế), GDD §7.4, D-40; ranks provisional until #105 |

### `canto1:priestess_cleanse_dust`

| Field | Value |
|---|---|
| Name (EN / VI) | Cleanse Dust / Tẩy Bụi |
| Owner | Priestess |
| Ranks | uses 2–4 · ally 1–4 (provisional) |
| Effect | Removes Blight; denies the Root-Mother Feed (D-40). |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `priestess_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | powder scattered from a palm |
| Icon silhouette | open palm blowing a fan of dots |
| Icon colours | #8FC7C4 powder, #C6C6BA palm, #9A6FB5 crystal falling away |
| Key frames | 1. scoop: hand into the pouch at the stole<br>2. scatter: powder thrown in a fan over the ally |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | teal powder that dissolves blight crystals |
| VFX motion | powder falls over 2 frames; violet crystals crack and vanish |
| VFX colour | #8FC7C4 powder, #9A6FB5 crystals |
| VFX light | teal point light on the ally, radius 16 px |
| Generation group | icon `icons_skills_priestess` (#331); key frames `sheet_priestess` (#329); VFX `fx_auras` (#331) |
| Sources | CANTO_I_PLAN §5.6 (Cleanse Dust VFX #8FC7C4 particles only); Lore XIII-F (Nữ tư tế), GDD §7.4, D-40; ranks provisional until #105 |

### `canto1:priestess_vigil`

| Field | Value |
|---|---|
| Name (EN / VI) | Vigil Hymn / Thánh Ca Canh Thức |
| Owner | Priestess |
| Ranks | uses 3–4 · party (provisional) |
| Effect | Lowers stress on the party; calms the Tidewarden heart (CANTO_I_PLAN §6.2). |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `priestess_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a candle flame with notes |
| Icon silhouette | single candle with two small sound arcs |
| Icon colours | #C9B26A flame, #C6C6BA candle, #385858 arcs |
| Key frames | 1. lift: rod raised level before her<br>2. sing: mouth open, rod held still |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | slow gold motes over the party |
| VFX motion | motes drift up over every hero for 3 frames |
| VFX colour | #C9B26A |
| VFX light | warm low light across the party, radius 32 px, faint |
| Generation group | icon `icons_skills_priestess` (#331); key frames `sheet_priestess` (#329); VFX `fx_auras` (#331) |
| Sources | CANTO_I_PLAN §6.2 (Priestess prayers calm the heart); Lore XIII-F (Nữ tư tế), GDD §7.4, D-40; ranks provisional until #105 |

### `canto1:priestess_benediction`

| Field | Value |
|---|---|
| Name (EN / VI) | Benediction / Ban Phước |
| Owner | Priestess |
| Ranks | uses 1–3 · ally 1–4 (provisional) |
| Effect | A blessing that shields an ally (Guard-like); can fail like a prayer. |
| Type | defence |
| Placeholder | icon `skill_icons.png` frame 3; pose `priestess_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a rod over a small shield |
| Icon silhouette | rod crossed over a rounded shield shape |
| Icon colours | #D2D2C6 rod, #C9B26A shield, #121212 stole band |
| Key frames | 1. raise: rod lifted over the ally<br>2. bless: rod touched to the ally shoulder |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a gold half-dome over the ally |
| VFX motion | dome rises in 2 frames and holds faintly |
| VFX colour | #C9B26A |
| VFX light | faint warm rim on the ally, radius 16 px |
| Generation group | icon `icons_skills_priestess` (#331); key frames `sheet_priestess` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Nữ tư tế), GDD §7.4, D-40; ranks provisional until #105 |

## The Awakened (prologue)

Card: CANTO_I_PLAN §5.1. Pose base: longsword hugged to the chest point-down, right hand; no shield. Signature colour: #8FC7C4 eye pinpoints.

### `canto1:awakened_standing_cut`

| Field | Value |
|---|---|
| Name (EN / VI) | Standing Cut / Chém Đứng |
| Owner | The Awakened (prologue) |
| Ranks | uses 1–2 · enemy 1–2 (provisional) |
| Effect | Basic physical hit (prologue). |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `awakened_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a downward sword cut |
| Icon silhouette | vertical blade with a short motion arc |
| Icon colours | #C6C6BA arc, #AEAEA2 blade, #584838 grip |
| Key frames | 1. lift: sword lifted from the chest hug to overhead<br>2. cut: straight downward chop<br>3. recover: sword back to the chest, grin |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a vertical pale slash |
| VFX motion | slash drops through the target in 2 frames |
| VFX colour | #C6C6BA |
| VFX light | none |
| Generation group | icon `icons_skills_awakened` (#331); key frames `sheet_awakened` (#329); VFX `fx_impacts` (#331) |
| Sources | Lore XIII-F (Cựu hiệp sĩ, nhân vật chính); Lore XVIII §6; CANTO_I_PLAN §5.1; ranks provisional until #105 |

### `canto1:awakened_forward_charge`

| Field | Value |
|---|---|
| Name (EN / VI) | Forward Charge / Xung Kích Tiến |
| Owner | The Awakened (prologue) |
| Ranks | uses 2–3 · enemy 1 (provisional) |
| Effect | Lunge and thrust; moves forward one rank. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `awakened_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a sword thrust with a forward arrow |
| Icon silhouette | horizontal blade with a short arrow behind |
| Icon colours | #B8862B sparks, #AEAEA2 blade, #363636 trail |
| Key frames | 1. crouch: sword drawn back at the hip<br>2. lunge: full lunge, sword straight out<br>3. recover: stands in the new rank |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | sparks at the tip and a dust trail |
| VFX motion | dust trail slides under the feet, sparks at impact |
| VFX colour | #B8862B sparks, #363636 trail |
| VFX light | none |
| Generation group | icon `icons_skills_awakened` (#331); key frames `sheet_awakened` (#329); VFX `fx_impacts` (#331) |
| Sources | Lore XIII-F (Cựu hiệp sĩ, nhân vật chính); Lore XVIII §6; CANTO_I_PLAN §5.1; ranks provisional until #105 |

### `canto1:awakened_defensive_stance`

| Field | Value |
|---|---|
| Name (EN / VI) | Defensive Stance / Thế Phòng Thủ |
| Owner | The Awakened (prologue) |
| Ranks | uses 1–2 · self (provisional) |
| Effect | Raises defence for a round (sword guard; no shield, CANTO_I_PLAN §7 note). |
| Type | defence |
| Placeholder | icon `skill_icons.png` frame 3; pose `awakened_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a sword held crosswise in guard |
| Icon silhouette | horizontal blade across a small upright body |
| Icon colours | #AEAEA2 blade, #B8862B ring, #424242 plate |
| Key frames | 1. guard: sword brought across the body, feet wide<br>2. hold: still guard, eye pinpoints bright |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a bronze ring around the Awakened |
| VFX motion | ring snaps on and holds for the round |
| VFX colour | #B8862B |
| VFX light | none (the Awakened casts no shadow; keep the ring unlit) |
| Generation group | icon `icons_skills_awakened` (#331); key frames `sheet_awakened` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Cựu hiệp sĩ, nhân vật chính); Lore XVIII §6; CANTO_I_PLAN §5.1; ranks provisional until #105 |

### `canto1:awakened_command`

| Field | Value |
|---|---|
| Name (EN / VI) | Command / Ra Lệnh |
| Owner | The Awakened (prologue) |
| Ranks | uses 1–3 · ally 1–4 (provisional) |
| Effect | Orders an ally: a small accuracy or speed boost. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `awakened_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a raised open hand |
| Icon silhouette | one open hand with two short lines above |
| Icon colours | #8FC7C4 lines, #424242 gauntlet |
| Key frames | 1. point: free hand points at the ally, sword hugged<br>2. hold: hand still, grin wide |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a faint teal shimmer on the ally |
| VFX motion | shimmer flows from the hand to the ally in 2 frames |
| VFX colour | #8FC7C4 |
| VFX light | faint teal light on the ally, radius 12 px |
| Generation group | icon `icons_skills_awakened` (#331); key frames `sheet_awakened` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Cựu hiệp sĩ, nhân vật chính); Lore XVIII §6; CANTO_I_PLAN §5.1; ranks provisional until #105 |

## Julian (guest)

Card: CANTO_I_PLAN §5.7. Pose base: broken sword close in the right hand, heavy shield low. Signature colour: #363636 sooty plate.

### `canto1:julian_piercing_thrust`

| Field | Value |
|---|---|
| Name (EN / VI) | Piercing Thrust / Đâm Xuyên |
| Owner | Julian (guest) |
| Ranks | uses 1–2 · enemy 1–2 (provisional) |
| Effect | Physical thrust. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `julian_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a broken sword thrusting |
| Icon silhouette | short broken blade pointing right, jagged tip |
| Icon colours | #C6C6BA edge, #363636 blade, #685848 grip |
| Key frames | 1. set: broken sword drawn back tight to the ribs<br>2. thrust: straight thrust over the shield rim<br>3. recover: shield back up |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a short straight streak |
| VFX motion | streak in 1 frame, 2 sparks |
| VFX colour | #C6C6BA |
| VFX light | none |
| Generation group | icon `icons_skills_julian` (#331); key frames `sheet_julian` (#329); VFX `fx_impacts` (#331) |
| Sources | Lore XIII-F (Hiệp sĩ, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.7; ranks provisional until #105 |

### `canto1:julian_shield_bash`

| Field | Value |
|---|---|
| Name (EN / VI) | Shield Bash / Đập Khiên |
| Owner | Julian (guest) |
| Ranks | uses 1–2 · enemy 1 (provisional) |
| Effect | Physical hit with a Stun chance. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `julian_rig.png` frame 2; VFX `skill_vfx_status.png` |
| Icon subject | a heavy shield hitting with dust |
| Icon silhouette | heavy shield edge-on with a dust cloud |
| Icon colours | #363636 shield, #1E1E1E soot, #C9B26A stars |
| Key frames | 1. brace: shield low, shoulder in<br>2. bash: shield driven up and forward<br>3. recover: shield dropped low again |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | stone dust and stun stars |
| VFX motion | dust bursts at impact, stars circle the target head |
| VFX colour | #363636 dust, #C9B26A stars |
| VFX light | none |
| Generation group | icon `icons_skills_julian` (#331); key frames `sheet_julian` (#329); VFX `fx_status` (#331) |
| Sources | Lore XIII-F (Hiệp sĩ, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.7; ranks provisional until #105 |

### `canto1:julian_cover`

| Field | Value |
|---|---|
| Name (EN / VI) | Cover / Che Chắn |
| Owner | Julian (guest) |
| Ranks | uses 1–2 · ally 1–4 (provisional) |
| Effect | Guards Alice or the Awakened (contract: Alice first). |
| Type | defence |
| Placeholder | icon `skill_icons.png` frame 3; pose `julian_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a shield over a smaller figure |
| Icon silhouette | tall shield with a small figure behind |
| Icon colours | #363636 shield, #685848 harness, #B8862B ring |
| Key frames | 1. step: steps in front of the ally, shield lifting<br>2. hold: shield up, broken sword tucked |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a bronze half-ring before the ally |
| VFX motion | ring rises and holds while Guard lasts |
| VFX colour | #B8862B |
| VFX light | none |
| Generation group | icon `icons_skills_julian` (#331); key frames `sheet_julian` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Hiệp sĩ, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.7; ranks provisional until #105 |

### `canto1:julian_rallying_call`

| Field | Value |
|---|---|
| Name (EN / VI) | Rallying Call / Tiếng Gọi |
| Owner | Julian (guest) |
| Ranks | uses 1–3 · party (provisional) |
| Effect | Shout that lifts the whole party (small stress relief). |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `julian_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | an open mouth with sound arcs |
| Icon silhouette | helmless head shape with two arcs |
| Icon colours | #8FC7C4 arcs, #363636 head |
| Key frames | 1. breathe: chest back, shield low<br>2. shout: head forward, mouth open |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | teal arcs rippling across the party |
| VFX motion | arcs ripple outward over 2 frames |
| VFX colour | #8FC7C4 |
| VFX light | faint teal light across the party, radius 32 px |
| Generation group | icon `icons_skills_julian` (#331); key frames `sheet_julian` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Hiệp sĩ, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.7; ranks provisional until #105 |

## Alice (guest)

Card: CANTO_I_PLAN §5.8. Pose base: short holy rod down at her right side, bead fist clenched. Signature colour: #385858 stone beads.

### `canto1:alice_healing`

| Field | Value |
|---|---|
| Name (EN / VI) | Healing / Chữa Lành |
| Owner | Alice (guest) |
| Ranks | uses 2–4 · ally 1–4 (provisional) |
| Effect | Heal (prologue guest). |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `alice_rig.png` frame 2; VFX `skill_vfx_heal.png` |
| Icon subject | a hand laid on a wound |
| Icon silhouette | palm-down hand above a short line |
| Icon colours | #C6C6BA hand, #8FC7C4 glow, #685848 sleeve mud |
| Key frames | 1. reach: steps half forward, hand out<br>2. hold: hand on the wound, eyes shut |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a soft teal glow rising |
| VFX motion | glow rises over 2 frames and fades |
| VFX colour | #8FC7C4 |
| VFX light | teal point light on the ally, radius 20 px |
| Generation group | icon `icons_skills_alice` (#331); key frames `sheet_alice` (#329); VFX `fx_restoration` (#331) |
| Sources | Lore XIII-F (Nữ tư tế, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.8; ranks provisional until #105 |

### `canto1:alice_prayer`

| Field | Value |
|---|---|
| Name (EN / VI) | Prayer / Lời Nguyện |
| Owner | Alice (guest) |
| Ranks | uses 2–4 · party (provisional) |
| Effect | A prayer with no guaranteed result (câu 14). |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `alice_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | a bead fist with a faint halo |
| Icon silhouette | clenched fist with a hanging bead string and a thin ring |
| Icon colours | #385858 beads, #C9B26A halo, #C6C6BA fist |
| Key frames | 1. clasp: bead fist pressed to the chest<br>2. pray: head bowed, lips moving |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | a faint gold halo that holds or breaks |
| VFX motion | success spreads to the party; failure cracks into falling motes |
| VFX colour | #C9B26A, #4E4E42 |
| VFX light | warm light on Alice, radius 20 px (success only) |
| Generation group | icon `icons_skills_alice` (#331); key frames `sheet_alice` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Nữ tư tế, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.8; ranks provisional until #105 |

### `canto1:alice_holy_rod_strike`

| Field | Value |
|---|---|
| Name (EN / VI) | Holy Rod Strike / Xâu Cần Thánh |
| Owner | Alice (guest) |
| Ranks | uses 1–3 · enemy 1–2 (provisional) |
| Effect | Light physical hit with the short rod. |
| Type | melee |
| Placeholder | icon `skill_icons.png` frame 0; pose `alice_rig.png` frame 2; VFX `skill_vfx_hit.png` |
| Icon subject | a short rod knocking |
| Icon silhouette | short rod diagonal with a small star |
| Icon colours | #D2D2C6 rod, #C9B26A star |
| Key frames | 1. raise: rod brought up from her side<br>2. strike: quick hesitant knock<br>3. recover: half a step back again |
| Timing | wind-up 4 ticks, contact 2 ticks (hit-stop on contact), recover 4 ticks at 12 fps |
| VFX shape | a pale arc |
| VFX motion | arc in 1 frame, small star at the hit |
| VFX colour | #D2D2C6 |
| VFX light | none |
| Generation group | icon `icons_skills_alice` (#331); key frames `sheet_alice` (#329); VFX `fx_impacts` (#331) |
| Sources | Lore XIII-F (Nữ tư tế, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.8; ranks provisional until #105 |

### `canto1:alice_cleanse_dust`

| Field | Value |
|---|---|
| Name (EN / VI) | Cleanse Dust / Tẩy Bụi |
| Owner | Alice (guest) |
| Ranks | uses 2–4 · ally 1–4 (provisional) |
| Effect | Scatters powder to reduce infection; removes Blight. |
| Type | support |
| Placeholder | icon `skill_icons.png` frame 2; pose `alice_rig.png` frame 2; VFX `skill_vfx_buff_debuff.png` |
| Icon subject | powder scattered from a palm |
| Icon silhouette | open palm blowing a fan of dots |
| Icon colours | #8FC7C4 powder, #C6C6BA palm, #9A6FB5 crystal falling away |
| Key frames | 1. scoop: hand into her pouch<br>2. scatter: powder thrown over the ally |
| Timing | pose A 4 ticks, pose B held 6 ticks at 12 fps |
| VFX shape | teal powder that dissolves blight crystals |
| VFX motion | powder falls over 2 frames; violet crystals crack and vanish |
| VFX colour | #8FC7C4, #9A6FB5 |
| VFX light | teal point light on the ally, radius 16 px |
| Generation group | icon `icons_skills_alice` (#331); key frames `sheet_alice` (#329); VFX `fx_auras` (#331) |
| Sources | Lore XIII-F (Nữ tư tế, NPC đầu tiên); Lore XVIII §6; CANTO_I_PLAN §5.8; ranks provisional until #105 |
