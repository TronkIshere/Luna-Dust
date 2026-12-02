<!-- issue-context
issue: 105
key: P6-RL-01
schema: 1
generated: 2026-11-26
-->
# Issue #105 — P6-RL-01: execution context

> Execution and handoff packet for [#105](https://github.com/TronkIshere/Luna-Dust/issues/105). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 105 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#105](https://github.com/TronkIshere/Luna-Dust/issues/105) |
| Title | [P6-RL-01] Canto I classes and skills in the authoritative rules — five classes, 6–7 rank-restricted skills each, prologue and guest kits |
| Key | `P6-RL-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Authoritative rules |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-41: Knight, Rogue, Barber-Surgeon, Dustreader and Priestess, each with 6–7 skills usable and targeting only from certain ranks; 4 equipped. D-38: the Awakened fights only in the prologue; Julian and Alice join as guests. D-40: Blight is dust infection.
- **Expected result:** All Canto I classes, skills and prologue kits run in the Java rules with balance evidence.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Class and skill data (ranks used, ranks targeted, effects, stress, signature mechanics: GDD §7.4)
- Priestess kit, with Cleanse Dust removing Blight; distinct from the Barber-Surgeon
- Prologue: the Awakened kit, guest join and leave, no permanent death, the scripted fall of Julian on turn 4 of fight 2 (Lore XVIII §6)
- Simulator runs per class

**Excluded**

- Enemies (P6-RL-02)
- Items (P6-RL-03)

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

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §11, §7.4

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #104 `P6-DATA-01` Canto I content pack setup on the validated conventions (manifest, namespaces, activation) | Hard dependency | An empty but valid Canto I pack wired into validation and activation. | [ISSUE-0104.md](ISSUE-0104.md) | OPEN |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Hard dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | CLOSED |

#### #104 `P6-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** content/cantos/canto_01 skeleton
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #104 is CLOSED with accepted evidence; [ISSUE-0104.md](ISSUE-0104.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #285 `P6-DEC-38`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #285 is CLOSED with accepted evidence; [ISSUE-0285.md](ISSUE-0285.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
  - `tools/sim/run.py` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 105 --json state,title` and `gh api repos/{owner}/{repo}/issues/105/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/105-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/105-p6-rl-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/design-system` for each class and skill spec, `/team-combat`, `/balance-check` with the simulator (`tools/sim/run.py`), `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 105 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-RL-01] …" --body "Closes #105 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Class and skill content in the Canto I pack, rules and tests
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0105.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Five classes with 6–7 skills each validate in the pack (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Every skill honours its rank use and target restrictions (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Prologue guests join and leave, and nobody dies permanently in the prologue (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | The simulator shows no class outside the GDD §11 bands (report) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** Five classes with 6–7 skills each validate in the pack (test) · Every skill honours its rank use and target restrictions (test) · Prologue guests join and leave, and nobody dies permanently in the prologue (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#104](ISSUE-0104.md) `P6-DATA-01` (OPEN), [#285](ISSUE-0285.md) `P6-DEC-38` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#110](ISSUE-0110.md) `P6-GD-01`, [#113](ISSUE-0113.md) `P6-INT-01`, [#294](ISSUE-0294.md) `P6-ART-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #104.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0105.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/105-canto1-classes-skills`
- **PR:** see the closing comment on #105 (squash merge of the PR that carries this §M)
- **Last verified commit:** branch head, rebased on 6f344f2 (origin/master)
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #105)
- **Work completed:** Canto I class pack `content/cantos/canto_01/classes.json` (format `canto1-classes-v1`): the five classes (Knight, Rogue, Barber-Surgeon, Dustreader carried from p3 under `canto1:` IDs with unchanged numbers, plus the Priestess, 6 skills) and the prologue kits of the Awakened, Julian and Alice (4 skills each, Lore XIII-F/XVIII §6 numbers): 43 skills, exactly the D-51 roster. `CharacterRules.load(p3, classes)` loads them on the p3 gear, traits and backgrounds; p3 loading is unchanged (same revision digest). Rules (RankedBattle): `PARTY` target (one success roll, applies to every ally on the target ranks), support skills succeed at their accuracy (prayers may fail; all existing support skills are 100), statuses `EMPOWER` (+power damage) and `WARD` (−power % damage taken), displacement `ADVANCE` (actor moves forward on a hit), and `RankedBattle.prologue(falls)`: a party member at 0 HP has fallen and never takes the deathblow, enemies do not target the fallen, the party loses when all have fallen, scripted falls at round start (Julian, fight 2, round 4). `CharacterRules.prologueParty(fight)` (guests join and leave by their kit's fights: 1 = Awakened, 2 = + Julian, 3 = + Alice, none after 3) and `prologueBattle(battle, fight)`. Simulator: `-Dlunadust.classes` / `-Dlunadust.party` (run.py `--classes`, `--party`), per-class deaths in the report. Contract v2: `priestess` added to the role enums (change note). Priestess tuned against the simulator (see Decisions). Art spec: Ranks/Effect/Sources of the 18 new skills set from the pack.
- **Files changed:** content/cantos/canto_01/classes.json (new); server/rules: CharacterRules, RankedBattle, EnemyAi (exhaustive switch); tests CantoClassesTest (new), CharacterRulesTest, RecruitBalanceTest (optional canto argument, Priestess case); server/runtime: RankedEncounterContent, RankedSessions (`fits` checks the catalog's classes), ExpeditionSessions, ExpeditionSimulator; contracts/wire/{schema.json,README.md}; tools/sim/{run.py,README.md}; scripts/ci/validate_local.py (CantoClassesTest + canto RecruitBalanceTest in java_step); docs/art/specs/skills.md and game/assets/art/skills/skill_art.json (note only); docs/planning/phases/evidence/P6_105_CLASS_SIMULATION.md + P6_105_SIM_{BARBER,PRIESTESS}_PARTY.json.
- **Tests run and results:** All with JDK 25.0.5, classes from `javac --add-modules jdk.httpserver -d build/rc <rules+runtime src>`: `java -cp build/rc lunadust.rules.CantoClassesTest content/core/characters.json content/cantos/canto_01/classes.json game/assets/art/skills/skill_art.json` → PASS (5 classes, 43 skills, 172 rank placements, prologue kits, no prologue death, art roster); `RecruitBalanceTest content/core/characters.json` PASS (unchanged numbers) and `... content/cantos/canto_01/classes.json` PASS (Priestess ratio 1.116 ≤ 1.25); GoldenReplayTest, CombatRulesTest, RankedBattleTest (23 goldens), EnemyAiTest, CharacterRulesTest, ExplorationTest, StressMindTest, ExpeditionConsequencesTest, DungeonGeneratorTest, RankedSessionsTest, ExpeditionSessionsTest, SettlementRuntimeTest, CoreLoopTest, TierTest all PASS (validate_local java_step commands). p3 simulator on seeds 1–200: trace digests identical to origin/master. `server/mvnw -B -ntp -q -DskipTests test-compile` OK; `-Dtest=ExpeditionApiTest` PASS. `python scripts/ci/validate_packs.py` 0 errors; `python scripts/ci/check_art_specs.py` 0 errors. Simulator: the two `tools/sim/run.py` commands in P6_105_CLASS_SIMULATION.md (5,000 per agent). Full validate_local and Godot not run (orchestrator).
- **AC status:** 6/6 with local evidence, CI link pending. (1) Five classes with 6–7 skills validate: CantoClassesTest.fiveClassesValidate + rejections (format, duplicate class, a 5-skill class, prologue gap, 3-skill kit). (2) Rank use and target restrictions: CantoClassesTest.everySkillHonoursItsRanks, every skill from every rank: offered targets equal the declared ranks and every out-of-rank command is rejected. (3) Guests join and leave, nobody dies permanently: guestsJoinAndLeave, nobodyDiesInThePrologue (600 prologue fights, no `unit_died`, defeat when all fall; the same fights kill without the rule), julianFallsOnRoundFourOfFightTwo. (4) Simulator report: docs/planning/phases/evidence/P6_105_CLASS_SIMULATION.md "Result": no class outside the GDD §11 bands. (5) Automated tests in CI: CantoClassesTest and the canto RecruitBalanceTest run in validate_local java_step; CI link pending. (6) Spec-first reconciliation: pack skill IDs equal skill_art.json (CantoClassesTest.matchesTheSkillArtRoster), every ID has a spec entry, check_art_specs.py passes; no ID changed.
- **Final interfaces and contracts:** Pack file `content/cantos/canto_01/classes.json`, format `canto1-classes-v1`: `classes` (same class/skill schema as p3-characters-v1; class `id` `canto1:<class>`, starter gear `core:<p3 gear id>`), `prologue.kits[]` (`id`, `name`, `hp`, `speed`, `dodge`, `protection`, `rank`, `damage`, `fights`, `skills` ×4, optional `scripted_fall {fight, round}`). Skill schema additions: `target: party`, `displacement: advance`, effect statuses `empower`/`ward` (power > 0). Java: `CharacterRules.load(Path p3, Path classes)`, `classIds()`, `kits()`, `prologueFights()`, `prologueParty(int)`, `prologueBattle(RankedBattle, int)`; `ClassId.PRIESTESS`; `RankedBattle.prologue(Map<String,Integer> falls)`; `RankedBattle.Target.PARTY`, `Status.EMPOWER/WARD`, `Displacement.ADVANCE`; a class may always wear the starter gear it names. Runtime: `RankedEncounterContent.load(root, classes)`; `RankedSessions.fits` is an instance check against the catalog. Simulator: `-Dlunadust.classes`, `-Dlunadust.party`, report `classes`, `deaths_by_role`; run.py `--classes`, `--party`, `gdd_11.death_percent_by_class`. Contract v2: role enums accept `priestess` (additive; README change note).
- **Known limitations / remaining work:** The running game still uses p3 classes (switch-over is #113/#114). Starter gear is the p3 gear (`core:`) until #289's items replace it. The simulator agents never cast support skills, and campaign mode seats only the prototype roles, so first-death per class is unmeasured. Prologue kits use neutral attributes (10) and Lore HP/speed; their weapons are inline damage ranges, not items. Defensive Stance applies WARD, not GUARD.
- **Blockers:** none
- **Decisions made during execution:** Recorded as D-60 (decided under delegation): 1. Priestess numbers: HP 17, speed 4, dodge 8, WIS-led attributes; Mending 5–8 at 90 %, Uncertain Prayer one 50 % roll healing 3–5 and −3 stress party-wide, Vigil Hymn −4 stress party-wide, Benediction 70 % Ward 30 for 2 turns, Cleanse Dust removes Blight; Holy Rod Strike ranks 1–4 → 1–3, 100 %, Stun 40 %, starter weapon `core:measured_edge`, tuned so the Priestess party meets GDD §11 under the scripted agents. 2. "Turn 4 of fight 2" read as round 4. 3. Prologue fall = 0 HP (Last Breath), never the deathblow; enemies skip the fallen; all fallen = defeat (fight resets, Lore XVIII §10). 4. "No class outside the bands" read as: party bands met, and each class's deaths per character-expedition within the span of the accepted prototype classes (0.5–3.3 %). 5. Prologue kit ranks/effects follow Lore XVIII §6 over the provisional spec (Forward Charge 2–4, Shield Bash pushes, Command/Rallying Call +2 damage).
- **Downstream implications:** #288: Defensive Stance applies `ward` on the Awakened (not `guard`), so the Repeater's stun check should test `ward` (or both). #289: give `canto1:priestess_holy_rod` about 6–9 damage (the stats now borrowed from `core:measured_edge`) and repoint starter gear; ITM_001 rusted sword = the Awakened's 4–6. #113/#114: client needs `empower`/`ward` status strings and icons, the `priestess` role string, `party`-target UI, and must build prologue fights with `prologueParty`/`prologueBattle`; skill and class display names live in the art spec, not yet in `game/i18n` canto1 tables. #110 balance work re-runs the simulator with Canto I enemies. Sound: none new.
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0104.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started; classes pack, rules, tests, simulator, report; rebased on 6f344f2. |
| 2026-11-27 | Orchestrator: rebased on ac49110, D-60, full validate_local, PR, merge. |
