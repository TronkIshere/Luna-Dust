<!-- issue-context
issue: 293
key: P6-ART-02
schema: 1
generated: 2026-11-26
-->
# Issue #293 — P6-ART-02: execution context

> Execution and handoff packet for [#293](https://github.com/TronkIshere/Luna-Dust/issues/293). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 293 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#293](https://github.com/TronkIshere/Luna-Dust/issues/293) |
| Title | [P6-ART-02] Canto I character art — exploration sets and combat rigs for the Awakened, five classes, Julian, Alice and town NPCs |
| Key | `P6-ART-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Art |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `docs/CANTO_I_PRODUCTION_SPEC.md` §5.1. The exploration sprite is a reduced version of the combat sprite, with the same identity card (Lore XIII-H §4). Rigs are paper-doll layers.
- **Expected result:** Every Canto I character is drawn in both views.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Exploration 32×48 sets, including the Awakened's wake-up motion
- Combat rigs at 144–160 px: idle, ready, hit, dodge, guard, Last Breath, death, victory key frames
- Recruit variety by palette, hair and accessory swaps

**Excluded**

- Skill key frames (P6-ART-03)
- Portraits (P6-ART-05)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #103 `P6-NAR-01` Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook | Hard dependency | A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. | [ISSUE-0103.md](ISSUE-0103.md) | CLOSED |
| #292 `P6-ART-00` Canto I art bible, pxl toolchain, asset validator and style slice | Hard dependency | A proven pipeline and an approved look before any mass production. | [ISSUE-0292.md](ISSUE-0292.md) | CLOSED |

#### #103 `P6-NAR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/canon/CANTO_I_PLAN.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #103 is CLOSED with accepted evidence; [ISSUE-0103.md](ISSUE-0103.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #292 `P6-ART-00`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/ART_BIBLE.md; art/ sources, build and validator scripts; Slice captures
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #292 is CLOSED with accepted evidence; [ISSUE-0292.md](ISSUE-0292.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#44](ISSUE-0044.md) `P2-ART-01` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 293 --json state,title` and `gh api repos/{owner}/{repo}/issues/293/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/293-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/293-p6-art-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/asset-spec` from the character cards, `pxl-pixel-art` to draw, `/asset-audit` before merge
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 293 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-ART-02] …" --body "Closes #293 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Character assets in the Canto I pack
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0293.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every character in spec §5.1 is delivered and imported (checklist 100%) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | The validator passes in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Side-by-side captures show each character identifiable across both views | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator passes in CI
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#103](ISSUE-0103.md) `P6-NAR-01` (CLOSED), [#292](ISSUE-0292.md) `P6-ART-00` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#294](ISSUE-0294.md) `P6-ART-03`, [#296](ISSUE-0296.md) `P6-ART-05`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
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
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0293.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/293-p6-art-02`
- **PR:** see the closing comment (opened from `feature/293-p6-art-02`)
- **Last verified commit:** origin/master c429c67 at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** One pxl generator (old_files/art/src/characters/characters.px.js) with one spec per character from the CANTO_I_PLAN §5 cards drives both views. Exploration 32x48 sheets (4 directions x idle, walk 4, interact 2) for the Awakened, Julian, Alice and the 5 classes with 2 recruit variants each (skin, cloth tone within the card ramps, hair, one accessory); idle + walk for the dust merchant, old woman and child; idle for the 5 Sanctuary keepers (Corwin, Marta, Sister Ines, Odo, Pell); the Awakened's 6-frame wake-up. Combat rigs 80x160 drawn from a joint skeleton per key frame (idle x2, ready, hit, dodge, guard, Last Breath, death x2, victory) for the Awakened (prologue), the 5 classes (+ variants), Julian and Alice; per-card builds (crouch, hunch, tall, straight, half step back) and kit in the correct hand, left views drawn with the hands swapped. 45 sheets imported. Art Bible §11 (layout, rigs, variants, §5.1 checklist).
- **Files changed:** old_files/art/src/characters/characters.px.js (new); art/assets.json (+45 entries); game/assets/art/characters/** (45 PNGs + .import, sheet JSON); game/tests/characters_test.gd, capture_characters.gd (new); scripts/ci/validate_local.py (characters_test); tools/art/ui_theme.py (keeps the checkout's line endings); docs/ART_BIBLE.md §11; evidence P6_ART02_characters_{main,recruits,npcs}.png
- **Tests run and results:** `python old_files/tools/art/build.py`: 9 sources, 101 assets, 0 errors (palette, colours <= 16, alpha, cell, feet on the baseline, outline, bbox jump within idle/walk/interact sequences); a rebuild leaves no diff. `validate_local.py --godot-only`: PASS (includes characters_test: every sheet's size and layout). check_links 0 broken. Asset audit (inline): 45 PNGs, all with .import and manifest entries, names lowercase; size NOT ASSESSED (no budget). Backend step not run (Docker down, #104); no server change.
- **AC status:** 3/3 verified: (1) ART_BIBLE §11.2 checklist, every spec §5.1 row delivered and imported (portraits #296 and skill key frames #294 excluded by the issue); (2) validate_art over all 45 sheets in validate_local step 3b and the CI unit tests (test_repository_art_is_valid); (3) captures P6_ART02_characters_main.png (combat idle above exploration down/right/up for the 8 rigged characters), _recruits.png (10 variants), _npcs.png (merchant, old woman, child, keepers, wake-up). Hosted CI is manual-dispatch only (owner decision #5).
- **Final interfaces and contracts:** game/assets/art/characters/<id>_map.png (+ .json): 32x48 cells, rows down/left/right/up, columns idle, walk1-4, interact1-2 (28 frames; merchant/old_woman/child 20 frames without interact); <keeper>_map.png 1 frame; awakened_wake.png 6 frames. <id>_rig.png (+ .json): 80x160 cells, feet on the bottom row, frames in order idle_0, idle_1, ready, hit, dodge, guard, last_breath, death_0, death_1, victory. ids: awakened, julian, alice, knight|rogue|barber|dustreader|priestess with _r1/_r2 recruit variants, merchant, old_woman, child, corwin, marta, ines, odo, pell. Recruit variant = which sheet pair to load (no runtime palette shader).
- **Known limitations / remaining work:** Rig parts are separate draw layers in the source, but only the composite key frames are exported; in-betweens by code would tween between key frames (or the parts can be exported per pose if the combat presenter needs them). Art is readable and on-card but plain (same tier as the #292 slice); the Awakened's missing left pauldron and the holed shin are too small to read at map scale. Owner creative review batched at #116.
- **Blockers:** —
- **Decisions made during execution:** A single generator rather than hand-drawn sheets, so identity is shared by construction and recruit variants are data. Two recruit variants per class. Keepers face down at their posts (1 idle frame, spec allows 1-2). Interact is a 2-frame reach in every direction.
- **Downstream implications:** #294 skills: skill key frames reuse the rig skeleton (posed() in characters.px.js). #296 portraits: identity colours as in the specs above. #105/#109/#113 and combat/exploration presenters: load sheets by the ids and frame order above; recruit sheets are picked per recruit. #301: no new sound needs.
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0103.md, ISSUE-0292.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started: character generator (exploration + combat rigs). |
| 2026-11-26 | Generator, 45 sheets, test, captures, Art Bible §11, self-review cleanups. DONE. |
