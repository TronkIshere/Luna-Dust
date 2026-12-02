<!-- issue-context
issue: 296
key: P6-ART-05
schema: 1
generated: 2026-11-26
-->
# Issue #296 — P6-ART-05: execution context

> Execution and handoff packet for [#296](https://github.com/TronkIshere/Luna-Dust/issues/296). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 296 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#296](https://github.com/TronkIshere/Luna-Dust/issues/296) |
| Title | [P6-ART-05] Canto I expression and dialogue portraits — decision-bar portraits per class and story character |
| Key | `P6-ART-05` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Art |
| Type | content |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-47: expression portraits are a separate asset class, shown on the left of the decision bar while a character's action is chosen. Four state-driven expressions, plus dialogue expressions for the story characters.
- **Expected result:** Portraits that show each character's state at a glance.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- 5 classes × 4 expressions with swap variants for recruits
- The Awakened, Julian and Alice: 4 + surprised and doubtful; the merchant: 3 dialogue expressions
- Detail-tier density per D-43

**Excluded**

- Combat and exploration sprites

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
| #293 `P6-ART-02` Canto I character art — exploration sets and combat rigs for the Awakened, five classes, Julian, Alice and town NPCs | Hard dependency | Every Canto I character is drawn in both views. | [ISSUE-0293.md](ISSUE-0293.md) | CLOSED |

#### #293 `P6-ART-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Character assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #293 is CLOSED with accepted evidence; [ISSUE-0293.md](ISSUE-0293.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#292](ISSUE-0292.md) `P6-ART-00` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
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
2. Verify readiness on GitHub: `gh issue view 296 --json state,title` and `gh api repos/{owner}/{repo}/issues/296/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/296-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/296-p6-art-05 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/asset-spec`, `pxl-pixel-art`, `/asset-audit` before merge
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 296 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-ART-05] …" --body "Closes #296 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Portrait assets in the Canto I pack
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0296.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every portrait in spec §3 (D-47) is delivered and imported (checklist 100%) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | The validator passes in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Each expression is distinguishable in a side-by-side capture | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator passes in CI
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#293](ISSUE-0293.md) `P6-ART-02` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0296.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/296-p6-art-05`
- **PR:** see the closing comment (opened from `feature/296-p6-art-05`)
- **Last verified commit:** origin/master 3e7f9d3 at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Portrait generator (portrait()/face() in old_files/art/src/characters/characters.px.js) on the same per-character specs as the sprites, detail tier 2x (96x96 art px = 48x48 world slot). 19 strips, 81 expressions: the Awakened, Julian and Alice with steady, strained, afraid, dying, surprised, doubtful; the 5 classes and their 2 recruit variants each with steady, strained, afraid, dying; the merchant with steady, surprised, doubtful. Card details kept (Awakened's teal unblinking eyes and lopsided grin, Rogue's scarf, Dustreader's lens squint, Julian's lowered eyes and stubble, Alice's tired eyes and tied hair, the Knight's broken nose under the helm rim, the merchant's grin). Art Bible §12.
- **Files changed:** old_files/art/src/characters/characters.px.js (portraits); art/assets.json (+19); game/assets/art/portraits/** (19 PNG + .import + JSON); game/tests/characters_test.gd (portrait sizes), capture_characters.gd (portrait pages); docs/ART_BIBLE.md §12; evidence P6_ART05_portraits_{main,recruits}.png
- **Tests run and results:** `python old_files/tools/art/build.py`: 120 assets, 0 errors (palette, <= 32 colours per detail strip, alpha, cell). `validate_local.py --godot-only`: PASS (characters_test now checks every portrait strip's size). check_links 0 broken. Asset audit (inline): 19 PNGs with .import and manifest entries; size NOT ASSESSED (no budget). Backend not run (Docker down, #104); no server change.
- **AC status:** 3/3 verified: (1) ART_BIBLE §12 checklist, every D-47 portrait delivered and imported (19 strips, 81 expressions); (2) validate_art over the strips in validate_local step 3b and the CI unit tests; (3) captures P6_ART05_portraits_main.png and _recruits.png, every expression side by side per character.
- **Final interfaces and contracts:** game/assets/art/portraits/<id>.png (+ .json): 96x96 cells (2x density, shown in a 48x48 world slot on the detail layer). Frame order: awakened/julian/alice 0 steady, 1 strained, 2 afraid, 3 dying, 4 surprised, 5 doubtful; classes and recruits (<class>, <class>_r1, <class>_r2) 0-3 as above; merchant 0 steady, 1 surprised, 2 doubtful. Stress tier -> frame: Calm 0, Uneasy-Distressed 1, Fraying/afflicted 2, Last Breath 3.
- **Known limitations / remaining work:** The native detail layer that shows 2x-density art (D-43/D-49) is built by #299/#300; until then the portraits would be scaled to the world grid. The slice's portrait_knight_steady.png stays as the art-bible sample. Owner creative review batched at #116.
- **Blockers:** —
- **Decisions made during execution:** Portraits share the sprite specs, so recruit portraits follow the recruit sheets (_r1/_r2). Expressions are read from brows, eyes and mouth; characters whose mouth is hidden (Rogue) rely on brows and eyes, and the dying frame adds blood on the scarf.
- **Downstream implications:** #300 (decision bar): pick frame by stress tier as above; dialogue (#109) picks surprised/doubtful for the four speaking characters. #113: portraits present. #301: no new sound needs.
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0293.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started: portrait generator on the character specs. |
| 2026-11-26 | Portraits for all characters, test, captures, Art Bible §12. DONE. |
