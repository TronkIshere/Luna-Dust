# E-07 shared rules specification (disposable prototype, not a contract)

Both options implement exactly this. Integer math only. `mod(X) = X - 10`. Division truncates toward zero.
Formulas follow GDD §6.2 (provisional); PRNG and rounding here are prototype choices, NOT ADR-07.

## PRNG
- `M = 0xFFFFFFFF`. Per-command stream: `x = (seed XOR (seq * 0x9E3779B1)) AND M`; then
  `x ^= x >> 16; x = (x * 0x045D9F3B) AND M; x ^= x >> 16`; if `x == 0` then `x = 0x6D2B79F5`.
- `next()`: xorshift32: `x ^= (x << 13) AND M; x ^= x >> 17; x ^= (x << 5) AND M; return x`.
- `d100() = next() % 100 + 1`; `below(n) = next() % n`.
- `seq` starts at 0 and is incremented before each command (first command uses seq 1).

## State
Units in fixed order (index = position). Fields: id, side (0/1), hp, max_hp, str, dex, lck, vit, prot, dodge,
resist, weapon, last_breath, dead, statuses (ordered by application: id, stacks, turns). Plus turn, seq, over, light.
`turn` starts at 0 (or the first non-dead unit).

## apply(state, {skill, target})
Rejected (no state change, event `reject:<reason>`) if: over, skill unknown, target out of range, target dead,
target on the actor's side. A rejected command does not consume a seq.
1. seq += 1, new PRNG stream.
2. Bleed (kind dot): if the actor has it: `tick:<actor>:<stacks>`, damage = stacks (no PROT, no crit), turns -= 1,
   removed at 0 (`expire:<actor>:<status>`), then death check. If the actor dies: advance, end.
3. Stun (kind skip): if the actor has it: `skip:<actor>`, remove it (`expire`), advance, end.
4. Hit% = clamp(skill.acc + weapon.acc + mod(DEX) + light - target.dodge, 5, 95). `d100() <= hit%` hits, else `miss:<a>:<t>`, advance, end.
5. Crit% = clamp(weapon.crit + skill.crit + mod(LCK)/2 + light, 0, 40). crit = `d100() <= crit%`.
6. roll = weapon.min + below(weapon.max - weapon.min + 1).
   dmg = max(1, roll * skill.pct * (100 + 3*mod(STR)) / 10000). Crit: dmg = dmg * 3 / 2.
   PROT p = clamp(target.prot, 0, 60): dmg = (dmg * (100 - p) + 99) / 100. Event `hit:<a>:<t>:<dmg>:<crit 0|1>`.
7. Damage: if target already in Last Breath, a deathblow is pending; else hp = max(0, hp - dmg), and at 0
   `lastbreath:<t>`.
8. Effects in order (skipped if the target is dead): land% = clamp(chance - target.resist, 5, 95); `d100() <= land%` applies:
   existing status: stacks = min(max_stacks, stacks + 1), turns = def.turns; new: stacks 1, turns def.turns, appended.
   Event `status:<t>:<id>:<stacks>`.
9. Death check (only if a deathblow is pending): resist = clamp(30 + 2*mod(VIT), 10, 60); `d100() <= resist` →
   `survive:<t>`, else `death:<t>` (dead = true, statuses cleared).
10. Advance: if a side has no living unit, over = true, `over:<winning side>`. Else turn = next index (cyclic) not dead.

Bleed tick damage on a unit already in Last Breath also triggers step 9 (deathblow); at hp 0 otherwise it enters Last Breath.

## Hash
Canonical string: per unit `id,hp,lb,dead,[sid:stacks:turns;...]` joined by `|`, then `|t<turn>|s<seq>|o<over 0|1>`.
FNV-1a 32-bit over the ASCII bytes (`h = 2166136261; h ^= b; h = (h * 16777619) AND M`), as 8 lower-case hex digits.

## Change-effort status: Weaken (added 2026-11-22 for the change-effort criterion)
Content: status `weaken` (kind `weaken`, max_stacks 2, turns 2); skill `hex` (pct 60, acc 10, crit 0, effects [weaken 70]).
Rule: in step 6, after the crit multiplier and before PROT, if the actor has weaken:
`dmg = max(1, dmg * (100 - 25 * stacks) / 100)`, then its turns -= 1; at 0 it is removed and `expire:<actor>:weaken`
is emitted right after the `hit` event. A miss does not consume it. Expected results in `cases_weaken.json` were
derived by hand from this text (seed 2: d100 54, 67; the PRNG stream was computed independently of both options).
