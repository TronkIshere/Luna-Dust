<!-- issue-context
issue: 289
key: P6-RL-03
schema: 1
generated: 2026-11-26
-->
# Issue #289 — P6-RL-03: execution context

> Execution and handoff packet for [#289](https://github.com/TronkIshere/Luna-Dust/issues/289). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 289 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#289](https://github.com/TronkIshere/Luna-Dust/issues/289) |
| Title | [P6-RL-03] Canto I items and equipment with lore text — 20–25 items, schema lore field, pack validation |
| Key | `P6-RL-03` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Authoritative rules |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `docs/CANTO_I_PRODUCTION_SPEC.md` §6 lists the first-stage items. Each carries lore text (EN/VI), which needs a content-schema field. The armour shard's text changes with nearby Luna Dust.
- **Expected result:** The first item set is playable, tradeable where eligible, and shows its lore.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Item definitions in slots (ECONOMY_AND_ITEMS §3.1)
- `lore` string IDs and a variant keyed by a world flag
- Trade eligibility for Canto I gear (P5 trade)
- Item lore text drafted from the canon, approved by the owner

**Excluded**

- Icons (P6-ART-06)
- Inspect UI (P6-GD-03)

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

- [docs/ECONOMY_AND_ITEMS.md](../../ECONOMY_AND_ITEMS.md) — §3.1

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #103 `P6-NAR-01` Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook | Hard dependency | A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. | [ISSUE-0103.md](ISSUE-0103.md) | OPEN |
| #104 `P6-DATA-01` Canto I content pack setup on the validated conventions (manifest, namespaces, activation) | Hard dependency | An empty but valid Canto I pack wired into validation and activation. | [ISSUE-0104.md](ISSUE-0104.md) | OPEN |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Hard dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | CLOSED |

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
2. Verify readiness on GitHub: `gh issue view 289 --json state,title` and `gh api repos/{owner}/{repo}/issues/289/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/289-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/289-p6-rl-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/design-system` for the item set, `/balance-check` (economy section), `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 289 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-RL-03] …" --body "Closes #289 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ECONOMY_AND_ITEMS.md`.
- **Create / deliver:** Item content and schema change, with migration notes
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0289.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | 20–25 items validate, each with EN and VI lore (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Schema change is versioned and old saves migrate (test) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Every item carries a trade-eligibility flag that P6-BE-02 honours (validation) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** 20–25 items validate, each with EN and VI lore (test) · Schema change is versioned and old saves migrate (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#103](ISSUE-0103.md) `P6-NAR-01` (OPEN), [#104](ISSUE-0104.md) `P6-DATA-01` (OPEN), [#285](ISSUE-0285.md) `P6-DEC-38` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#297](ISSUE-0297.md) `P6-ART-06`, [#300](ISSUE-0300.md) `P6-GD-03`, [#308](ISSUE-0308.md) `P6-BE-02`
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
- [ ] Self-check against the spec recorded with captures; owner creative review batched at #116 (D-45, P6 plan §11)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0289.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-26
- **Branch:** `feature/289-canto1-items-lore`
- **PR:** — (orchestrator opens it)
- **Last verified commit:** branch head (see the final report)
- **Merged commit:** —
- **Work completed:** `content/cantos/canto_01/items.json` (format `canto1-items-v1`): the 26 D-51 roster items (24 first-stage items of spec §6 + the Awakened's prologue gear ITM_001/ITM_002) in the slots of ECONOMY_AND_ITEMS §3.1, each with rarity, `tradeable`, EN/VI `name` and `lore` string IDs; gear keeps the p3 gear fields (classes, damage, modifiers), consumables have a `use` effect; the Remembering armour shard has a `lore_variant` keyed by the world flag `canto1:moonwatch_beast_defeated` (CANTO_I_PLAN B22). EN/VI text in `game/i18n/canto1.{en,vi}.json` (53 lines per language; the ITM items keep the Lore Bible XVIII §7 lines verbatim in VI). Java loader `lunadust.rules.CantoItems` (validation, `tradeable`, `loreId`, `migrate`) and `CantoItemsTest` (added to the validate_local java_step). Godot: `placeholder_art_test.gd` now shows every canto1 pack item in the exploration pack grid through PlaceholderArt. Pack README: item schema and migration notes. Art spec `docs/art/specs/items.md`: final stats in the "Effect" fields and the lore string ID in each "Lore ID" field. No ID changes.
- **Files changed:** content/cantos/canto_01/{items.json (new), README.md}; game/i18n/canto1.en.json, canto1.vi.json (new); server/rules/src/main/java/lunadust/rules/CantoItems.java (new); server/rules/src/main/java/lunadust/rules/CharacterRules.java (`modifiers`, `withModifiers` made package-private, no behaviour change); server/rules/src/test/java/lunadust/rules/CantoItemsTest.java (new); scripts/ci/validate_local.py (one java_step line); game/tests/placeholder_art_test.gd; docs/art/specs/items.md; this §M.
- **Tests run and results:** `javac --add-modules jdk.httpserver -d build/rules-classes <rules + runtime sources>`, then `java -cp build/rules-classes lunadust.rules.CantoItemsTest .` → "PASS 26 items (24 first-stage + 2 prologue), 53 EN/VI lore lines, 11 tradeable, art roster parity, shard variant, 12-item p3 save migrated"; `CharacterRulesTest content/p3/characters.json` PASS; `RecruitBalanceTest content/p3/characters.json` PASS; `python scripts/ci/validate_packs.py` 0 errors; `python scripts/ci/validate_strings.py` 670 IDs, 0 errors; `python scripts/ci/check_art_specs.py` 0 errors; `python -m unittest discover -s scripts/ci -p "test_*.py"` 44 tests OK; `python scripts/ci/check_links.py` 0 broken; `$GODOT --headless --path game --script res://tests/placeholder_art_test.gd` PASS (26 `pack_grid` lines); `$GODOT --headless --path game --script res://tests/i18n_test.gd` PASS. Full validate_local not run (the orchestrator runs it).
- **AC status:** 5/5 with local evidence, CI link pending. (1) `CantoItemsTest`: 24 first-stage items (inside 20–25) + 2 prologue items load and validate; every name, lore and variant ID is non-empty in EN and VI; validate_strings parity. (2) The schema is versioned by `format` (`canto1-items-v1`; other formats are rejected); `CantoItemsTest` migrates a p3-era save (all 12 bare gear IDs) to canto1 or `core:` IDs, the second run changes nothing, unknown IDs are rejected, and a v1 save still loads on a later pack version. (3) `tradeable` is required on every item (a missing flag is rejected), story items cannot be tradeable, and `CantoItems.tradeable(id)` refuses unknown IDs (#308 reads it). (4) The tests above; CI runs them in `validate_local.py --java-only` and `--godot-only`. (5) Pack IDs and slots equal `item_art.json` (CantoItemsTest); check_art_specs passes; no roster ID lacks a pack record.
- **Final interfaces and contracts:** Content: `content/cantos/canto_01/items.json`, format `canto1-items-v1` (fields in the pack README). Strings: `canto1:item.<id>.name`, `canto1:item.<id>.lore`, `canto1:item.remembering_armour_shard.lore_dimmed`. Java: `CantoItems.load(Path)`; `items()` → `Map<String, Item>` with `Item(id, slot, rarity, tradeable, name, lore, loreVariant, classes, minDamage, maxDamage, modifiers, use, replaces)`; `tradeable(String id)`; `loreId(String id, Set<String> worldFlags)`; `migrate(List<String> savedIds)`. Enums `CantoItems.Slot` {WEAPON, ARMOUR, TRINKET, CONSUMABLE, STORY, MATERIAL} and `Rarity` {COMMON, UNCOMMON, RARE, STORY}. No `contracts/` change, no Flyway migration.
- **Known limitations / remaining work:** Nothing loads `CantoItems` at runtime yet, and no save path calls `migrate` (pack activation #114, integration #113). Consumable `use` effects are data only; exploration and combat still use the p3 supplies. Class references are not cross-checked against `classes.json` (owned by #105). The client shows a canto1 item through `Localization.display(id)` (for example "Canto1:knight Longsword"), not its `name` string; the inspect panel is #300. Owner approval of the lore text is batched at #116.
- **Blockers:** none
- **Decisions made during execution:** Proposed, for the orchestrator to number. (a) The AC's 20–25 count is the 24 first-stage items of spec §6; the two prologue items come on top (CANTO_I_PLAN §1: "24 first-stage items + prologue gear ITM_001, ITM_002", 26 item lore texts). (b) Trade eligibility: only non-story gear trades (11 items: 5 class weapons, 3 armours, 3 trinkets). Story items, the broken rosary (Story rarity), the prologue gear, consumables and materials (including the dust shard, the currency material) are bound. (c) The armour-shard variant flag is `canto1:moonwatch_beast_defeated` (B22: the shard dims in the Moonwatch temple). (d) Bare p3 gear IDs migrate to the canto1 starter that `replaces` them; the other four p3 gear IDs migrate to `core:<id>`. (e) Starter stats keep the p3 values. The Barber-Surgeon and Rogue share the patched leathers (Barber dodge 5 → 10); the Dustreader and Priestess share the pilgrim robe; the Priestess rod is 3–5 with accuracy +3. Trinkets stay inside the p3 trinket budget, and the wick (+3 % stress taken) and the ward (speed −1) carry a drawback. Bitter herbs relieve 5 stress out of combat; murky water heals 3 and works in combat.
- **Self-review against the spec (owner review batched at #116, D-45):** group counts 5/3/4/5/5/2 as in spec §6 ✓; every item has EN and VI name and lore ✓; Lore Bible XVIII §7 lines kept verbatim in VI ✓; ITM_010 stays a readable and ITM_011 folds into the tooth charm (D-48) ✓; no new proper names, "Luna Dust" untranslated ✓; rarities Common, Uncommon and Story only (ECONOMY §3.2) ✓; prologue numbers from XVIII §7 (sword 4–6, plate 2, bandage 6 and clears Bleed, bread 4 out of combat, water 3) ✓; one flag-keyed variant on the shard (spec §6) ✓.
- **Downstream implications:** #308 reads `CantoItems.tradeable`. #105: class IDs `canto1:knight`, `canto1:rogue`, `canto1:barber_surgeon`, `canto1:dustreader`, `canto1:priestess`, `canto1:awakened`; prologue kit items `canto1:rusted_sword`, `canto1:holed_plate`; a class's starter weapon and armour are the items whose `classes` list it. #106/#109: world flag `canto1:moonwatch_beast_defeated`; item IDs for placements and dialogue. #109, #105 and #288 share `game/i18n/canto1.{en,vi}.json` (merge on rebase). #300: the inspect panel shows `name`, rarity, stats and `loreId(id, flags)`. #114/#113: load `CantoItems`, call `migrate` on company saves, use the consumable `use` data.
- **Next exact action:** orchestrator: full validate_local, review, PR.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; content/cantos/canto_01/README.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Items pack, EN/VI lore, CantoItems loader and tests, pack-grid art test; IN REVIEW. |
