<!-- issue-context
issue: 300
key: P6-GD-03
schema: 1
generated: 2026-11-26
-->
# Issue #300 — P6-GD-03: execution context

> Execution and handoff packet for [#300](https://github.com/TronkIshere/Luna-Dust/issues/300). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 300 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#300](https://github.com/TronkIshere/Luna-Dust/issues/300) |
| Title | [P6-GD-03] Combat and inventory presentation — side-view stage, decision bar with expression portrait, markers, item inspect with lore |
| Key | `P6-GD-03` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-43, D-44, D-46 and D-47 change the combat screen. RL-03 adds item lore, which needs an inspect panel.
- **Expected result:** The combat and inventory screens match the presentation spec.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Side-view stage with the room's backdrop and light tone; close-ups kept
- Decision bar with the expression portrait on the left, the stress crescent, skills, Move, Pass, Item and the hit/crit preview
- Turn halo, crescent-shard target brackets, dust-vial HP bars, initiative ribbon with intents
- Inventory with 4 slots and an inspect panel showing stats and lore (layout spec §4.5)
- Exploration HUD per spec §4.5
- Rarity glyphs, stress crescent tiers and status icon shapes per spec §4.4
- A wireframe of each screen posted on the issue before building

**Excluded**

- Art (P6-ART issues)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |
| #286 `P6-DEC-43` Decide the Canto I presentation spec — grid, sprite sizes, font, detail tier, combat staging, visual distinctiveness (D-43, D-44, D-46) | Hard dependency | One presentation spec that the art, UI and localisation work builds on. | [ISSUE-0286.md](ISSUE-0286.md) | CLOSED |
| #289 `P6-RL-03` Canto I items and equipment with lore text — 20–25 items, schema lore field, pack validation | Hard dependency | The first item set is playable, tradeable where eligible, and shows its lore. | [ISSUE-0289.md](ISSUE-0289.md) | OPEN |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #286 `P6-DEC-43`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** GDD §10 and ART_PIPELINE.md updated to the spec
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #286 is CLOSED with accepted evidence; [ISSUE-0286.md](ISSUE-0286.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #289 `P6-RL-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Item content and schema change, with migration notes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #289 is CLOSED with accepted evidence; [ISSUE-0289.md](ISSUE-0289.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#92](ISSUE-0092.md) `P5-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#67](ISSUE-0067.md) `P3-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#65](ISSUE-0065.md) `P3-GD-03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#62](ISSUE-0062.md) `P3-GD-02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#58](ISSUE-0058.md) `P3-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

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
2. Verify readiness on GitHub: `gh issue view 300 --json state,title` and `gh api repos/{owner}/{repo}/issues/300/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/300-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/300-p6-gd-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/ux-design`, `/team-ui`, `/ux-review` before building, `run` for captures, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 300 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-GD-03] …" --body "Closes #300 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Combat and inventory scenes
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0300.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The portrait shown always matches the deciding character's state (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Rank restrictions are shown on every skill slot (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Colour is never the only signal: rarity, stress and status also show a glyph, crack count or shape (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Item inspect shows lore in the selected language (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Presentation changes leave the rules state hash unchanged (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** The portrait shown always matches the deciding character's state (test) · Rank restrictions are shown on every skill slot (test) · Colour is never the only signal: rarity, stress and status also show a glyph, crack count or shape (test) · Item inspect shows lore in the selected language (test) · Presentation changes leave the rules state hash unchanged (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN), [#286](ISSUE-0286.md) `P6-DEC-43` (CLOSED), [#289](ISSUE-0289.md) `P6-RL-03` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #102, #289.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0300.md`

## M. Execution and handoff state

- **Status:** IN PROGRESS
- **Started:** 2026-11-27
- **Branch:** `feature/300-p6-gd-03`
- **PR:** [#355](https://github.com/TronkIshere/Luna-Dust/pull/355), draft.
- **Reviewed diff base for the decision portrait:** `f494490402a0e2f150e60a9ef647fe0e6a11d659`. The PR records the exact validation head.
- **Merged commit:** —
- **Work completed:** Posted [three wireframes](https://github.com/TronkIshere/Luna-Dust/issues/300#issuecomment-7213173353). Implemented the exploration pack inspect panel with a 96×96 icon, rarity glyph, localized item name and lore, and read-only item stats. Back restores pack-slot focus. The ranked decision bar displays the active party member's approved 48×48 portrait, exact stress, and a crescent whose cracks indicate the stress tier. Last Breath takes priority when choosing the expression. Combat status badges pair localized text with the eight approved #298 silhouettes, using the selected standard or colour-blind palette.
- **Files changed:** Exploration and ranked combat HUD scenes and scripts, character art lookup, ranked combat entry point, EN/VI tables and fit boxes, placeholder art, combat HUD and frontend tests, and this context.
- **Tests run and results:** The item-inspect slice passed `validate_strings.py` (1,259 IDs) and the Godot 4.7.2 placeholder art, i18n, ranked combat and exploration room tests. The combat HUD test covers numeric stress, tier boundaries, Last Breath, unknown identities, opposing turns, EN/VI fit, all eight atlas frames in both palettes, and palette switching during input lock. Ranked combat and frontend settings regressions also pass.
- **AC status:** AC3 is covered by tests for four rarity glyphs, five stress crack counts and eight status shapes in both palettes. AC4 is covered by switching the open item inspect between English and Vietnamese. The local Godot checks cover the co-op ID fallback, explicit portrait variant, affliction and deciding name, authored/hosted rank projection, hit/crit visibility, four equipment slots and the conditional Moonwatch lore fixture. The accepted Java authority still needs to provide some of these fields. The earlier packaged replay evidence covers the previous PR head. Repeat the state comparison on the complete final head.
- **Final interfaces and contracts:** Inspect reads the existing authoritative pack projection and Canto I item metadata without emitting a gameplay command. The decision bar consumes the existing fighter ID, Stress and Last Breath fields and uses the #296 portrait sheets and existing tier strings.
- **Known limitations:** The decision bar starts at y=272 with initiative at stage top. Exploration shows portrait, HP and Stress at the left, light and pack in the centre and the minimap at the right. Hints follow the setting. A known equipment projection renders fixed slots and reuses inspect and Back focus. An older view hides equipment rather than inferring empty slots. Full hosted wiring, paired state proof and acceptance remain pending.
- **Blockers:** The live scene remains compatible with the current payload. The required hosted metadata awaits [§8 change-note approval](https://github.com/TronkIshere/Luna-Dust/issues/300#issuecomment-7226888292).
- **Downstream implications:** #113 continues to wait for full #300 acceptance.
- **Next exact action:** Apply the approved hosted metadata adapter without changing v2 journal replay, then perform packaged layout, paired replay, authorized review and exact gates on the existing #355.

The bundled combat HUD now reads authored actor and target ranks from the same packaged class data as the local runtime. Every rendered slot with known metadata shows the two rank rows and a localized accessible explanation. The server still decides which actions and targets to offer. Hosted sessions need their matching rank metadata before the online portion of AC2 can be accepted.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Verified prerequisites #102, #286 and #289. Posted wireframes, added localized inspect, and ran focused regressions. |
| 2026-11-27 | Added the ranked combat decision portrait and stress readout using the existing art and fighter projection. |
| 2026-11-27 | Connected the approved status badge sheets in both accessibility palettes and tested switching during input lock. |
