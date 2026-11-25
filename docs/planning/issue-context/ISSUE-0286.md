<!-- issue-context
issue: 286
key: P6-DEC-43
schema: 1
generated: 2026-11-26
-->
# Issue #286 — P6-DEC-43: execution context

> Execution and handoff packet for [#286](https://github.com/TronkIshere/Luna-Dust/issues/286). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 286 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#286](https://github.com/TronkIshere/Luna-Dust/issues/286) |
| Title | [P6-DEC-43] Decide the Canto I presentation spec — grid, sprite sizes, font, detail tier, combat staging, visual distinctiveness (D-43, D-44, D-46) |
| Key | `P6-DEC-43` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The Lore Bible (480×270, 32 px tiles, 120–144 px combat sprites) conflicts with GDD §10 and the 640×360 prototype. The owner allowed a higher resolution if Vietnamese text needs it and larger combat sprites, and asked Claude to resolve the visual-distinctiveness risk. `docs/CANTO_I_PRODUCTION_SPEC.md` §4 is the proposal.
- **Expected result:** One presentation spec that the art, UI and localisation work builds on.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (integration/acceptance checkpoint).

**Included**

- World grid 640×360, tiles 32, exploration 32×48, combat 144–160 px (D-43)
- Pixel font with full Vietnamese at a 12 px body line; 2× detail tier for logo, key art, illustrations and portraits
- Side-view layered combat stage and its 11 backdrops (D-46)
- Distinct turn, target, health, stress and decision-bar signifiers; no other game named in prompts or specs (D-44)

**Excluded**

- Final art (P6-ART issues)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §10
- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/ART_PIPELINE.md` — EXISTS
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 286 --json state,title` and `gh api repos/{owner}/{repo}/issues/286/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/286-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/architecture-decision` for the decision record, `/ux-review` on spec §4.2–§4.5
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 286 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-DEC-43] …" --body "Closes #286 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md`.
- **Create / deliver:** GDD §10 and ART_PIPELINE.md updated to the spec
- **Modify (documentation):** docs/GAME_DESIGN_DOCUMENT.md §10, docs/ART_PIPELINE.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0286.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | GDD §10 and ART_PIPELINE.md match spec §4 | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | The 1080p detail-tier risk and its fallback (3× density) are recorded, to be verified in P6-ART-00 | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Options and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`
- **Downstream consumers (wait for this issue):** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`, [#287](ISSUE-0287.md) `P6-LOC-01`, [#292](ISSUE-0292.md) `P6-ART-00`, [#300](ISSUE-0300.md) `P6-GD-03`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/GAME_DESIGN_DOCUMENT.md §10, docs/ART_PIPELINE.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0286.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `docs/286-p6-dec-43`
- **PR:** docs PR from `docs/286-p6-dec-43`, closes #286
- **Last verified commit:** `e1dd5bb` (origin/master at branch time)
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment on #286)
- **Work completed:** D-43, D-44 and D-46 marked Decided 2026-11-26 by the Project Owner (issuecomment-7170869200). New 'D-43, D-44 and D-46 decision record' in OPEN_QUESTIONS (options, choice and consequences for each question; engine compatibility, ADR dependencies, GDD requirements; ux-review notes). D-36 superseded without '(proposal)'. GDD §10 matches spec §4 (grid, detail tier + 3× fallback, stage geometry, backdrops, signifiers, text sizes, palette, Settings-only options). GDD §7.4 no longer names another game (D-44). ART_PIPELINE.md gains the Canto I presentation section and toolchain summary.
- **Files changed:** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/GAME_DESIGN_DOCUMENT.md, docs/ART_PIPELINE.md, this document
- **Tests run and results:** `issue_context.py check --offline`: 0 errors, 0 warnings (all links, including the new decision-record anchor). `/ux-review` on spec §4.2–§4.5: verdict NOT ASSESSED (no committed accessibility tier), 0 blocking, 3 advisory (see decision record). `/architecture-decision` (terse): the record was checked against the ADR skeleton, and the missing engine, dependency and GDD rows were added. No docs/architecture/ tree was created (P6 plan §12 rule 1).
- **AC status:** 4/4 verified: (1) GDD §10 and ART_PIPELINE.md match spec §4 (this diff); (2) the 1080p detail-tier risk and the 3× fallback are recorded in GDD §10, ART_PIPELINE and the decision record, to be verified in #292; (3) options and consequences are in the decision record; (4) the owner decided (approval comment on #286, P6 plan §11).
- **Final interfaces and contracts:** Presentation contract for all art, UI and localisation work: 640×360 world grid, integer scaled, letterboxed; 32 px tiles; 32×48 exploration cells, feet on the bottom row; combat sprites 144–160 px (bosses 2 ranks, ≤ 208 px), pivot at the feet; side-view stage 640×272 over an 88 px decision bar, ranks 72 px apart; 11 backdrops × 4 light overlays; 12/16/24 px pixel font with full Vietnamese; 2× detail tier (fallback 3×) only for logo, key art, illustrations, portraits; Luna Dust palette limits 16/24/32, outline `#060707`, no pure black/white, no semi-transparency; D-44 signifiers (dust halo + moon shard, crescent brackets, dust-vial HP, cracked stress crescent, initiative ribbon with intents). Presentation never changes the rules state hash (ADR-01). Canonical text: CANTO_I_PRODUCTION_SPEC.md §4, summarised in ART_PIPELINE.md.
- **Known limitations / remaining work:** The 1080p uneven-pixel check is #292's. No accessibility tier is committed; spec §4.4 items 5 and 9 are the baseline.
- **Blockers:** none
- **Decisions made during execution:** (1) The GDD §7.4 reference to another game's class names reworded to 'a genre peer' under D-44; GAME_VISION's market-positioning references and risk R-02 left unchanged, because they are not art prompts or specs. (2) ux-review advisories routed: initiative ribbon overlays the top of the stage and skill names move to tooltips (#300); 12 px ascender headroom for stacked marks (#287).
- **Downstream implications:** #102, #287, #292, #300 can rely on the presentation contract. #300 must take the ribbon and tooltip advisories; #287 the ascender headroom.
- **Next exact action:** None. Closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11). |
| 2026-11-26 | Recorded D-43/44/46 with a decision record, aligned GDD §10 and ART_PIPELINE.md, ran /ux-review and /architecture-decision (terse). |
