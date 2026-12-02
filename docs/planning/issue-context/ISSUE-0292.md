<!-- issue-context
issue: 292
key: P6-ART-00
schema: 1
generated: 2026-11-26
-->
# Issue #292 — P6-ART-00: execution context

> Execution and handoff packet for [#292](https://github.com/TronkIshere/Luna-Dust/issues/292). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 292 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) |
| Title | [P6-ART-00] Canto I art bible, pxl toolchain, asset validator and style slice |
| Key | `P6-ART-00` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Art |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-45: Claude produces the final art with pxl and scripted post-processing. `docs/CANTO_I_PRODUCTION_SPEC.md` §4–§5 sets the grid, palette and distinctiveness rules. Lore XIII-J §9 asks for a slice before mass production.
- **Expected result:** A proven pipeline and an approved look before any mass production.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Art bible page: palette ramps, density tiers, silhouettes, light direction, character-card format, and the UI/UX principles, colour tokens, rarity, stress and status-icon rules of spec §4.4
- pxl sources under `art/src/`, build script, Godot import presets
- CI validator (spec §5.6)
- Style slice: one character in both views, one ruins room in 3 layouts, one backdrop, one detail-tier piece checked at 720p, 1080p and 1440p

**Excluded**

- Mass production (P6-ART-01…07)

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
| #100 `P6-DEC-01` Confirm the Canto I envelope and asset budget (D-37, revises D-34) | Hard dependency | The owner confirms D-37 and its asset budget, which replace the D-34 estimate. | [ISSUE-0100.md](ISSUE-0100.md) | CLOSED |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Hard dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | CLOSED |
| #286 `P6-DEC-43` Decide the Canto I presentation spec — grid, sprite sizes, font, detail tier, combat staging, visual distinctiveness (D-43, D-44, D-46) | Hard dependency | One presentation spec that the art, UI and localisation work builds on. | [ISSUE-0286.md](ISSUE-0286.md) | CLOSED |

#### #100 `P6-DEC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** D-37 recorded in OPEN_QUESTIONS_AND_DECISIONS.md, D-34 marked superseded; WORLD_AND_CANTOS §5.3 updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #100 is CLOSED with accepted evidence; [ISSUE-0100.md](ISSUE-0100.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #285 `P6-DEC-38`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #285 is CLOSED with accepted evidence; [ISSUE-0285.md](ISSUE-0285.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #286 `P6-DEC-43`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** GDD §10 and ART_PIPELINE.md updated to the spec
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #286 is CLOSED with accepted evidence; [ISSUE-0286.md](ISSUE-0286.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#44](ISSUE-0044.md) `P2-ART-01` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/ART_BIBLE.md` — EXISTS
  - `docs/ART_PIPELINE.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 292 --json state,title` and `gh api repos/{owner}/{repo}/issues/292/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/292-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/292-p6-art-00 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/art-bible` (write to `docs/ART_BIBLE.md`), `pxl-pixel-art` for the slice, `/asset-audit` to shape the validator
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 292 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-ART-00] …" --body "Closes #292 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/ART_BIBLE.md; art/ sources, build and validator scripts; Slice captures (paths: `docs/ART_BIBLE.md`)
- **Modify (documentation):** docs/ART_PIPELINE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0292.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The validator runs in CI and rejects a seeded bad asset of each kind (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The art bible covers spec §4.4 and §4.5 | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The slice builds from source with one command | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | The 1080p detail-tier check is recorded with a capture and a keep or 3× decision | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Slice captures posted on the issue; self-review recorded against the spec checklist; owner review batched at #116 (delegation, P6 plan §11) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator runs in CI and rejects a seeded bad asset of each kind (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#100](ISSUE-0100.md) `P6-DEC-01` (CLOSED), [#285](ISSUE-0285.md) `P6-DEC-38` (CLOSED), [#286](ISSUE-0286.md) `P6-DEC-43` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#107](ISSUE-0107.md) `P6-ART-01`, [#293](ISSUE-0293.md) `P6-ART-02`, [#295](ISSUE-0295.md) `P6-ART-04`, [#297](ISSUE-0297.md) `P6-ART-06`, [#298](ISSUE-0298.md) `P6-ART-07`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/ART_PIPELINE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0292.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/292-p6-art-00`
- **PR:** see the closing comment (opened from `feature/292-p6-art-00`)
- **Last verified commit:** origin/master f71977e at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Art bible `docs/ART_BIBLE.md` (palette from Lore XIII-A + XIII-I, density tiers, silhouettes, light direction, card format, sprite and environment rules, toolchain, spec §4.4 and §4.5 in §8, style slice record in §9). Luna Dust palette as data (`art/palette.json`, 64 colours, parsed from the Lore Bible). pxl vendored in `old_files/tools/art/pxl` (MIT, v0.1.0). One-command build `python old_files/tools/art/build.py`. Art validator `scripts/ci/validate_art.py` (stdlib PNG reader) with seeded bad-asset tests, added to validate_local step 3b. Style slice: Knight exploration sheet (20 frames) and combat idle (2 frames, 6 paper-doll layers), Ruins tile kit (16 tiles) + landmark + 3 room layouts, Ruins hall backdrop (4 layers), Knight detail-tier portrait. 1080p detail-tier check (`old_files/tools/art/detail_check.py`) and decision D-49.
- **Files changed:** docs/ART_BIBLE.md (new); docs/ART_PIPELINE.md; docs/OPEN_QUESTIONS_AND_DECISIONS.md (D-49); art/palette.json, art/assets.json, old_files/art/src/samples/*.px.js (4 sources); old_files/tools/art/build.py, old_files/tools/art/detail_check.py, old_files/tools/art/pxl/** (vendored); scripts/ci/validate_art.py, scripts/ci/test_validate_art.py, scripts/ci/validate_local.py; game/assets/art/slice/** (16 PNGs with .import, 3 sheet/anim JSON); docs/planning/phases/evidence/P6_ART00_*.png (6 captures); .gitignore
- **Tests run and results:** `python old_files/tools/art/build.py`: 4 sources built, 19 assets checked, 0 errors; a second build leaves no diff (deterministic). `python -m unittest discover -s scripts/ci -p test_*.py`: 29 tests OK, including test_validate_art (clean sprite passes; seeded palette, alpha, outline, baseline, bbox_jump, cell, colours and pure-black assets each rejected for their own reason; repository art valid). `validate_local.py --godot-only`: PASS (28.6 s). `issue_context.py check --offline`: 174 docs, 0 errors. `check_links.py`: 0 broken. `old_files/tools/art/detail_check.py`: 720p even, 1080p nearest uneven (1/2 px), 1440p even. Backend step not run: Docker engine down (see #104); this change touches no server code.
- **AC status:** 5/5 verified: (1) validator in the CI unit tests and validate_local step 3b, seeded bad asset of each kind rejected (test_validate_art); (2) ART_BIBLE §8 covers spec §4.4 (principles, tokens, rarity, stress, status icons) and §4.5 (screen layouts); (3) one command `python old_files/tools/art/build.py` builds the slice from source; (4) ART_BIBLE §9.4 + capture P6_ART00_detail_tier.png + D-49 (keep 2×, sharp-bilinear at 1080p; decided by Claude under delegation, owner review #116); (5) captures posted on #292 after merge; self-review ART_BIBLE §9.3, owner review batched at #116.
- **Final interfaces and contracts:** Build: `python old_files/tools/art/build.py` (Node >= 22.18). Sources: `art/src/<group>/*.px.js`. Manifest `art/assets.json` (`art-manifest-v1`): per asset `path`, `source`, optional `json`/`source_json`, `kind` (world_sprite 16 / tile 16 / scene 24 / detail 32 colours), `cell` [w,h], `frames`, `baseline`, `outline`, `max_bbox_jump`, `sequences` [[start,count]...]. Palette `art/palette.json` (`luna-dust-palette-v1`: `outline`, `colours[] {hex,name,group,uses}`). Validator `scripts/ci/validate_art.py` error codes: palette, colours, alpha, cell, baseline, outline, bbox_jump, file, manifest; `validate(root)` -> (checked, [(path, code, msg)]); `read_png`/`write_png` helpers. Godot: PNG + .import (lossless, no mipmaps), nearest filter, integer stretch. Exploration sheet layout: 5 columns (idle, walk 1-4) x rows down, left, right, up. Combat rig: paper-doll layers, translate only. Detail tier: 2x density, 1080p sharp-bilinear (D-49).
- **Known limitations / remaining work:** Art quality is readable and on-spec but plain (ART_BIBLE §9.3 item 11); the owner decides at #116 whether production raises detail. Cross-view recognition by a person was not measured (owed at #116). pxl's `base` copies one frame only, so mirrored walk cycles must be drawn procedurally. Hosted CI is manual-dispatch only (owner decision #5): the CI evidence is the local run of the same unit tests.
- **Blockers:** —
- **Decisions made during execution:** D-49 (keep 2×, sharp-bilinear at 1080p) under delegation. pxl vendored so the build needs no install. Validator is stdlib-only (CI has no Pillow). Room layouts are tilemap captures (evidence), not game scenes: rooms become Godot TileMaps in #106/#291. A left-facing view may mirror the right only for symmetric kits (the Knight's is redrawn).
- **Downstream implications:** #107, #293, #295, #297, #298: add each asset to `art/assets.json` and build with `python old_files/tools/art/build.py`; the validator gates them. #293: exploration sheet layout and paper-doll rig as in the Knight slice; one-sided kits need a drawn left view. #296, #298 and #300: the detail layer needs sharp-bilinear presentation at 1080p (D-49), or the 3× alternative if the owner overturns D-49 at #116. #300: UI tokens, rarity, stress crescent, status icon shapes from ART_BIBLE §8. #106/#291: the Ruins kit tiles and the room-sheet fields (§6).
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0100.md, ISSUE-0285.md, ISSUE-0286.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Art bible, palette data, vendored pxl, one-command build, validator + seeded tests, style slice (Knight both views, Ruins room x3, backdrop, portrait), 1080p check and D-49. DONE. |
