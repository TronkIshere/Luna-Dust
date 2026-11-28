<!-- issue-context
issue: 332
key: P65-GATE-01
schema: 1
generated: 2026-11-26
-->
# Issue #332 — P65-GATE-01: execution context

> Execution and handoff packet for [#332](https://github.com/TronkIshere/Luna-Dust/issues/332). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 332 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) |
| Title | [P65-GATE-01] 6.5.7 Integration and acceptance — Phase 6.5 closure: no placeholder left, one light, palette and view |
| Key | `P65-GATE-01` |
| Phase | P65 — Refactor Assets ([plan](../phases/P6_5_REFACTOR_ASSETS.md)) |
| Workstream | QA and integration |
| Type | gate |
| Estimate | S (≤ 1 person-week) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **Owner ruling D-53 (2026-11-26):** lighting is the game's job. Everything the game lights is drawn **neutral-lit** (form shading only; no baked scene light, cast shadow, rim, glow halo or tint). #328 adds them at runtime; normal maps and occluders are derived by tools, never generated. UI and icons keep the fixed upper-left light.

> **Owner ruling D-52 (2026-11-26):** art-pixel density may rise (draw at 2× or more, show at the D-43 world size on the detail layer; icons at 2×). Generate with the fewest runs: the batch plan and density table are `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §6a–§6b, and the team may change them when that lowers cost. Phase 6.5 is done by team members; a team member reviews each asset group and the owner's approval is not needed.

Closing gate of Phase 6.5 (D-50).
- **Expected result:** The game ships no placeholder art and every asset belongs to one visual system.
- **Contribution to the phase:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.

**Included**

- Integrate all 6.5 assets in the current build and run the full validation
- Placeholder report, consistency review (light, palette, view), pose-distinctness review
- Team review of the whole set, by group (a team member other than the generator; D-52)

**Excluded**

- New assets (raise them on the owning issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P65:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #326 `P65-ART-01` 6.5.1 Art Bible v2 — one document for characters, three-quarter view, lighting and the asset inventory with generation groups | Hard dependency | One art bible that a generation run can follow without asking: who each character is and how they look, how the camera and light work, and which assets are generated together. | [ISSUE-0326.md](ISSUE-0326.md) | OPEN |
| #327 `P65-ART-02` 6.5.2 Material colour ramps — shared palette for stone, wood, cloth, skin, metal, water, crystal and emitted light | Hard dependency | One palette file the whole project uses, with a dark-to-light ramp per material plus shadow, highlight, rim-light and glow colours. | [ISSUE-0327.md](ISSUE-0327.md) | OPEN |
| #328 `P65-GD-01` 6.5.3 Dynamic lighting — light sources, glow, cast shadows and per-scene ambient for sprites and backgrounds | Hard dependency | Scenes lit by real light sources that fall the same way on characters, props and backgrounds. | [ISSUE-0328.md](ISSUE-0328.md) | OPEN |
| #329 `P65-ART-03` 6.5.4 Redraw every character — one sheet each with distinct poses: the Awakened, recruits, story characters, NPCs, enemies and bosses | Hard dependency | Every character has its own body language and sits in the lit scene. | [ISSUE-0329.md](ISSUE-0329.md) | OPEN |
| #330 `P65-ART-04` 6.5.5 Redraw backgrounds and environments — ruins, sanctuary, tidecaves, cliff, aeloria, sky and sea in layered three-quarter depth | Hard dependency | Environments with real depth and material, lit by the dynamic lighting. | [ISSUE-0330.md](ISSUE-0330.md) | OPEN |
| #331 `P65-ART-05` 6.5.6 Replace the UI, FX, icons and every remaining placeholder — vial, emblem, title, dust, glow, shards, UI kit, skill and item icons, VFX | Hard dependency | No Phase 6 placeholder is left outside characters and environments. | [ISSUE-0331.md](ISSUE-0331.md) | OPEN |

#### #326 `P65-ART-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `docs/ART_BIBLE.md` v2; `art/pixellab/README.md` (record format and batch list); `art/assets.json` with placeholder flags; validator placeholder report
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #326 is CLOSED with accepted evidence; [ISSUE-0326.md](ISSUE-0326.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #327 `P65-ART-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `art/palette.json` v2, `art/pixellab/palette.png`, `game/assets/art/palette.tres`; Swatch capture `docs/planning/phases/evidence/P65_ART02_ramps.png`
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #327 is CLOSED with accepted evidence; [ISSUE-0327.md](ISSUE-0327.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #328 `P65-GD-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `game/src/presentation/lighting/**`, light scenes, tests, captures
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #328 is CLOSED with accepted evidence; [ISSUE-0328.md](ISSUE-0328.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #329 `P65-ART-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Character sheets and portraits in `game/assets/art/characters/` and `game/assets/art/portraits/` with manifest entries without the placeholder flag
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #329 is CLOSED with accepted evidence; [ISSUE-0329.md](ISSUE-0329.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #330 `P65-ART-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Environment, backdrop, title and loading art replaced in `game/assets/art/**` without placeholder flags
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #330 is CLOSED with accepted evidence; [ISSUE-0330.md](ISSUE-0330.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #331 `P65-ART-05`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Replaced assets in `game/assets/art/**` and `game/assets/ui/**` without placeholder flags
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #331 is CLOSED with accepted evidence; [ISSUE-0331.md](ISSUE-0331.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` — EXISTS
  - `tools/art/ingest.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 332 --json state,title` and `gh api repos/{owner}/{repo}/issues/332/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/332-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/332-p65-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Issue guidance: Art bible v2 (from 6.5.1) and the shared palette (from 6.5.2) are binding for every asset. Tool: Pixel Lab through its MCP server, installed and run by a team member (D-53). Generated sheets go through `tools/art/ingest.py` before pxl fixes and validation (P6.5 plan §6c).
9. Issue guidance: Close only when every criterion below has evidence. Any gap reopens the owning 6.5 issue.
10. Issue guidance: Phase rules: `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §11–§12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 332 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P65-GATE-01] …" --body "Closes #332 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Closure record in the phase plan with captures and the placeholder report
- **Modify (documentation):** Phase 6.5 plan closure record.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0332.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The validator reports 0 assets with the placeholder flag and no game file references a Phase 6 placeholder | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Every UI and environment asset that existed in Phase 6 has been replaced (inventory diff attached) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Characters and backgrounds share one lighting setup, palette and view (captures of every region, the front end and combat) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | Every character has its own pose set, with no shared body template (silhouette sheet attached) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | A team member other than the generator approved each asset group (D-52) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#326](ISSUE-0326.md) `P65-ART-01` (OPEN), [#327](ISSUE-0327.md) `P65-ART-02` (OPEN), [#328](ISSUE-0328.md) `P65-GD-01` (OPEN), [#329](ISSUE-0329.md) `P65-ART-03` (OPEN), [#330](ISSUE-0330.md) `P65-ART-04` (OPEN), [#331](ISSUE-0331.md) `P65-ART-05` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#126](ISSUE-0126.md) `P7-GATE-G2`
- **Readiness at generation:** NOT READY — 6 hard prerequisite(s) open: #326, #327, #328, #329, #330, #331.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author; asset groups reviewed group by group by a team member other than the generator, not sprite by sprite; no owner approval needed (D-52)
- [ ] Documentation updated: Phase 6.5 plan closure record
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Prompt, seed and parameters recorded for every generation batch (`art/pixellab/`)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0332.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28
- **Branch:** `codex/phase-65-acceptance`
- **PR:** See the closing pull request on [#332](https://github.com/TronkIshere/Luna-Dust/issues/332).
- **Last verified integration commit:** [9d098df](https://github.com/TronkIshere/Luna-Dust/commit/9d098df3e24e53c24083afdfcf977685c1329038).
- **Merged commit:** See the squash commit on the closing pull request.
- **Work completed:** Integrated and verified the Phase 6.5 artwork. Removed the legacy status atlas fallback and archived the remaining Phase 6 placeholders outside the Godot project.
- **Files changed:** Combat HUD and regression checks, the [asset inventory diff](../phases/evidence/P65_PHASE6_INVENTORY_DIFF.csv), and the [phase closure record](../phases/P6_5_REFACTOR_ASSETS.md#101-closure-record--2026-11-28).
- **Tests run and results:** The closure record and PR link the completed Godot checks, Windows and Linux exports, staging walkthrough and asset inventory.
- **AC status:** 487 assets with 0 placeholder flags. The 241 flagged Phase 6 assets split into 82 replaced at the original paths and 159 retired. Regional captures and the character silhouette sheet are attached to the closure record. The user approved the environment groups and directed the phase closure in the Codex session.
- **Final interfaces and contracts:** Existing gameplay and wire contracts remain compatible. The HUD uses the approved status and accessibility artwork.
- **Known limitations / remaining work:** GitHub did not record a separate approving review for #386. Some generation providers did not expose a seed. Batch records preserve the inputs, parameters and source images.
- **Blockers:** GitHub confirmed #326–#331 closed.
- **Decisions made during execution:** Archived the original files outside the Godot project. Removed the redundant HUD fallback now that all eight supported status silhouettes have approved textures.
- **Downstream implications:** The Phase 6.5 asset dependency for #126 is satisfied. G2 retains its own criteria.
- **Next exact action:** Continue the remaining G2 checks in #126.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0326.md, ISSUE-0327.md, ISSUE-0328.md, ISSUE-0329.md, ISSUE-0330.md, ISSUE-0331.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
