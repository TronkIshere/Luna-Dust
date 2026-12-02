<!-- issue-context
issue: 288
key: P6-RL-02
schema: 1
generated: 2026-11-26
-->
# Issue #288 — P6-RL-02: execution context

> Execution and handoff packet for [#288](https://github.com/TronkIshere/Luna-Dust/issues/288). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 288 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#288](https://github.com/TronkIshere/Luna-Dust/issues/288) |
| Title | [P6-RL-02] Canto I enemies and bosses in the authoritative rules — 8–10 types, four two-rank bosses, AI profiles, boss phases |
| Key | `P6-RL-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Authoritative rules |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-37: 4–5 enemy types and 2 bosses per region; bosses take 2 ranks. `docs/CANTO_I_PRODUCTION_SPEC.md` §5.3 lists the working roster, including the prologue's Tide-Eye, Dust-Root and Repeater (Lore XVIII §6).
- **Expected result:** Every Canto I enemy and boss runs in the rules with telegraphed intents and boss phases.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Enemy stats, skills and AI profiles (GDD §6.6)
- The Repeater's repeated-strike intent and its stun when Guarded; Dust-Root Blight and self-heal
- Four bosses with ≥ 2 telegraphed phases, one taught mechanic and one twist
- Region and tier spawn tables

**Excluded**

- Classes (P6-RL-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).
- Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.
- Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.
- Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.
- Expeditions record `rules_version` and `content_version` and finish on the versions they started with.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §6.6

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #103 `P6-NAR-01` Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook | Hard dependency | A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. | [ISSUE-0103.md](ISSUE-0103.md) | OPEN |
| #104 `P6-DATA-01` Canto I content pack setup on the validated conventions (manifest, namespaces, activation) | Hard dependency | An empty but valid Canto I pack wired into validation and activation. | [ISSUE-0104.md](ISSUE-0104.md) | OPEN |

#### #103 `P6-NAR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/canon/CANTO_I_PLAN.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #103 is CLOSED with accepted evidence; [ISSUE-0103.md](ISSUE-0103.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #104 `P6-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** content/cantos/canto_01 skeleton
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #104 is CLOSED with accepted evidence; [ISSUE-0104.md](ISSUE-0104.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#66](ISSUE-0066.md) `P3-RL-07` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#64](ISSUE-0064.md) `P3-RL-06` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#61](ISSUE-0061.md) `P3-RL-05` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#60](ISSUE-0060.md) `P3-RL-04` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#57](ISSUE-0057.md) `P3-RL-03` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 288 --json state,title` and `gh api repos/{owner}/{repo}/issues/288/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/288-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/288-p6-rl-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/team-combat` (game-designer, ai-programmer agents), `/balance-check` and boss simulations, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 288 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-RL-02] …" --body "Closes #288 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Enemy and boss content, rules and tests
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0288.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | 8–10 enemy types and 4 two-rank bosses validate in the pack (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Each boss is beatable with common gear in simulation (win-rate report) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Intents are telegraphed for every enemy action (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** 8–10 enemy types and 4 two-rank bosses validate in the pack (test) · Intents are telegraphed for every enemy action (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#103](ISSUE-0103.md) `P6-NAR-01` (OPEN), [#104](ISSUE-0104.md) `P6-DATA-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#291](ISSUE-0291.md) `P6-LD-02`, [#295](ISSUE-0295.md) `P6-ART-04`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #103, #104.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0288.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/288-canto1-enemies-bosses`
- **PR:** see the closing comment on #288 (squash merge of the PR that carries this §M)
- **Last verified commit:** branch head (rebased on origin/master `6a87d64`, after #289)
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #288)
- **Work completed:**
  - `content/cantos/canto_01/enemies.json` (`canto1-enemies-v1`): 40 enemy skills (characters.json skill format plus enemy fields), 10 enemy types and 4 two-rank bosses (p3 enemy format plus `name`, `kind`, `region`, boss `phases`, `light_hunter`), region × tier spawn tables (Ruins, Tidecaves; easy..hell) and the four boss fights. Every pack ID is a D-51 roster ID; enemy names are string IDs `canto1:enemy.<type>.name` in `game/i18n/canto1.{en,vi}.json`.
  - Loader `RankedEncounterContent.withCanto1(root)`: the p3 loader extended, not forked. It accepts namespaced IDs, reuses `CharacterRules.readSkill` (now public) and validates kinds, boss phases and tells, summons, spawn tables, boss fights and D-37 (4–5 spawnable types and 2 two-rank bosses per region). The running game stays on p3 (`load`). Activation is #114.
  - Rules: `EnemyCombat` (new) passed to `RankedBattle` like `CharacterCombat`. It is only hashed when present, so every p3 golden, hash and the simulator digest are unchanged. Mechanics:
    - The Repeater repeats its last strike and is Stunned 1 turn when the struck target is Guarded (Lore XVIII §6).
    - Dust-Root Blight and Siphon heal 3 per Blighted hero. Siphon is never planned with no Blighted hero or at full HP.
    - Lowest-HP targeting: Tide-Eye and Matriarch bite.
    - Scheduled skills (`every`): Root-Mother saplings, Matriarch high/spring tide, Moonwatch howl.
    - Summons into a free rank, with fixed IDs `foe_<type>_s1/_s2`.
    - Drag to rank 1 (`to_front`): Corpse Pull and Pounce.
    - Boss phases: at the HP threshold the boss commits its tell as an intent. When the tell resolves, the boss takes the next phase's skills and optionally new protection, and the listed allies flee (`unit_died` `source: fled`).
    - Moonwatch light hunter: ±10 accuracy and ±5 crit in Bright or Dark light.
    - Tidewarden heart: in phase 1 it mirrors the party's highest stress tier (via the new `ExpeditionStress.stress`). In phase 2 it cycles each round, protection drops to 0 and the merfolk flee.
    - Every added action goes through round planning, so it is telegraphed.
  - Boss win-rate simulator `CantoBossSimulator` and report.
  - Wire (Phase 6.5 need):
    - Enemy combatants carry the optional `type_id`. The exploration view carries `expedition.foe_type_id`, the lead enemy type of the room's unresolved encounter pool.
    - `ranked_arena.gd` looks art and phase tint up through `PlaceholderArt` by `type_id`, falling back to `id`. `exploration_room.gd` shows the foe's map art by `foe_type_id`, falling back to the slice foe.
- **Files changed:** `content/cantos/canto_01/enemies.json` (new); `server/rules/.../EnemyCombat.java` (new), `RankedBattle.java`, `CharacterRules.java` (readSkill public), `ExpeditionStress.java` (default `stress`), `Exploration.java` (`encounterId`); `server/runtime/.../RankedEncounterContent.java`, `RankedSessions.java`, `ExpeditionSessions.java`, `ExpeditionMind.java`, `CantoBossSimulator.java` (new); `server/runtime/src/test/.../CantoEnemiesTest.java` (new); `contracts/wire/schema.json`, `contracts/wire/README.md`; `scripts/ci/contract_fixtures.py`, `scripts/ci/validate_local.py` (adds CantoEnemiesTest to java_step); `game/src/presentation/ranked_arena.gd`, `game/src/exploration/exploration_room.gd`, `game/tests/placeholder_art_test.gd`, `game/tests/expedition_presentation_test.gd`; `game/i18n/canto1.{en,vi}.json`; `docs/planning/phases/evidence/P6_288_BOSS_SIMULATION.{md,json}`.
- **Tests run and results:** orchestrator, rebased on da4f9cd: full `python scripts/ci/validate_local.py` 12/12 PASS (results in the PR). Agent runs (JDK 25.0.5, Godot 4.7.2):
  - `validate_local.java_step()` via `python -c "import sys; sys.path.insert(0,'scripts/ci'); import validate_local as v; print(v.java_step())"`: True. All rules and runtime tests pass, including GoldenReplayTest, RankedBattleTest (23 goldens unchanged), WireContractTest (741 checks), TierTest and the new CantoEnemiesTest. That test covers the roster, 7 invalid-pack rejections, the Repeater, the Dust-Root, boss phases and mechanics, 3103 telegraphed enemy actions in 18 formations, win-rate floors and the wire `type_id`/`foe_type_id`.
  - `server/mvnw -B -ntp -q test`: 88 tests, 0 failures, 0 errors.
  - The p3 simulator output is byte-identical before and after: `ExpeditionSimulator . 8 1`.
  - Godot: `placeholder_art_test`, `ranked_combat_test`, `exploration_room_test`, `combat_hud_test`, `foundation_test`, `characters_test` and `expedition_presentation_test` pass with 0 FAIL. `wire_contract_test` passes 750 checks.
  - Python: `validate_packs.py` 0 errors; `check_art_specs.py` 0 errors; `validate_strings.py` 0 errors; `check_links.py` 0 broken; `test_validate_local`, `test_validate_packs`, `test_check_art_specs` and `test_validate_strings` OK.
- **AC status:** 5/5 verified locally (CI link pending the PR):
  1. 8–10 types and 4 two-rank bosses validate in the pack: `CantoEnemiesTest.roster` (10 types, 4 bosses of size 2, ≥ 2 phases with tells) and `invalid` (7 rejections).
  2. Each boss is beatable with common gear: [P6_288_BOSS_SIMULATION.md](../phases/evidence/P6_288_BOSS_SIMULATION.md), command `java -cp build/rules-classes lunadust.runtime.CantoBossSimulator . 2000 1`. Competent 2000/2000 for every boss; novice 99–100 %. The CI floor in `CantoEnemiesTest.winRates` is at least 75/100.
  3. Intents are telegraphed for every enemy action: `CantoEnemiesTest.telegraphed`. Every enemy `action_resolved` after a party command was in the pending intents shown before it, or announced by `intent_changed`: 3103 actions, 18 formations, 25 seeds each.
  4. Automated tests in CI: `CantoEnemiesTest` is added to `validate_local.py` java_step (link once the PR runs).
  5. Spec-first reconciliation: the pack IDs equal the `enemy_art.json` keys, kinds included (`CantoEnemiesTest.roster`). `check_art_specs.py` passes. ID changes: none.
- **Final interfaces and contracts:** pack file, rules and wire interfaces below.
  - Pack file `canto1-enemies-v1`: `skills[]` (characters.json skill row + optional `repeat`, `guarded_stun`, `heal_per_blighted`, `summon`, `every`, `to_front`, `lowest_hp`, `heart` calm|uneasy|distressed|fraying, `ai_family`), `enemies[]` (`id`, `name`, `kind` enemy|boss, `region`, `archetype` = AI profile in `content/core/enemy_ai.json`, `size`, `class_hp`, `speed`, `protection`, `damage`, `skills` or boss `phases[]` {`skills`, later phases `at_hp_percent` + `tell`, optional `protection`, `flee`, `heart` mirror|cycle}, optional `light_hunter`), `spawn_tables` {region: {easy,medium,hard,hell: [types]}}, `boss_encounters` {boss id: {light, sealed, enemies}}.
  - Rules: `EnemyCombat(skillRules, unitRules, spawns)`, `RankedBattle(skills, items, retreatStress, EnemyAi, CharacterCombat, EnemyCombat)`, `ExpeditionStress.stress(id)`, `Exploration.encounterId(state)`, `RankedEncounterContent.withCanto1(root)` (+ `enemyRules`, `families`, `skillHooks`, `spawnTables`; `Enemy.region`, `Enemy.boss`), `RankedSessions.typeOf(unitId)`.
  - Combat IDs: `foe_<type>`, repeats `foe_<type>_2`, summons `foe_<type>_s1`/`_s2`.
  - Wire v2 (additive, README "Enemy type IDs and Canto I enemy mechanics, #288"): optional `combatant.type_id`, optional `expeditionView.foe_type_id`, `unit_died.source = fled`.
- **Known limitations / remaining work:**
  - Not built, as out-of-scope candidates: the bosses' non-damage arena interactions (lantern oil on the root bed, the oculus shutter, the sluice stone), the Matriarch's submerge (untargetable) and gauge-blocked retreat, and the Tidewarden "stilling" outcome. Each needs a new party command, outcome or arena object, so a contract change. Proposed for #291 (level design) or #113.
  - The Lamp-Keeper's light drain is modelled as Blind, because battle light is fixed per fight. AoE does not exist: Howl, Murmur and High Tide hit one target.
  - Bosses are probably on the easy side (competent 100 %). Re-tune with the #105 classes, the #289 items and the integrated expedition (#113) against GDD §11.
  - The prologue fights (Tide-Eye, Dust-Root, Repeater at prologue stats) are #105/#106 scripted content and are not in the spawn tables.
  - Enemy skill names have no string IDs yet. Only enemy names do.
- **Decisions made during execution** (proposed, for D numbers):
  - Boss phase changes are telegraphed by a dedicated tell skill committed as an intent at ≤ 50 % HP, and the phase changes when the tell resolves.
  - The Tidewarden heart reads the party's highest stress tier (0–24 Calm, 25–49 Uneasy, 50–74 Distressed, 75+ Fraying). Calm = the boss Marks itself and skips its attack.
  - The room's foe sprite shows the lead type of the encounter pool, not the drawn formation.
  - Merfolk leaving the fight use `unit_died` with `source: fled` (D-48).
- **Downstream implications:**
  - #114/#113: switch the running game to `withCanto1`, and have `ExpeditionContent` use `spawnTables` and `boss_encounters`.
  - #291/#106: place encounters by these region and tier tables and the four boss fight IDs (`canto1:root_mother`, `canto1:moonwatch_beast`, `canto1:tide_eye_matriarch`, `canto1:tidewarden`).
  - #329 (Phase 6.5): art by `type_id`/`foe_type_id`, roster unchanged.
  - #109: bark or text keys can use `canto1:enemy.<type>.name`.
  - #105: Cleanse Dust (removing BLIGHT) counters the Root-Mother's Feed and the Dust-Root's Siphon.
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; contracts/wire/README.md (#288 section); docs/planning/phases/evidence/P6_288_BOSS_SIMULATION.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started; pack file, loader, enemy rules, boss phases, tests, wire type_id, win-rate report; IN REVIEW. |
| 2026-11-27 | Orchestrator: rebased on da4f9cd (#105's prologue copy constructor now copies the enemy rules; summon and phase tell run once per skill after #105's party-target split; contract notes and canto1 tables merged), D-61, full validate_local, PR, merge. |
