<!-- issue-context
issue: 100
key: P6-DEC-01
schema: 1
generated: 2026-11-26
-->
# Issue #100 — P6-DEC-01: execution context

> Execution and handoff packet for [#100](https://github.com/TronkIshere/Luna-Dust/issues/100). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 100 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) |
| Title | [P6-DEC-01] Confirm the Canto I envelope and asset budget (D-37, revises D-34) |
| Key | `P6-DEC-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** On 2026-11-26 the owner set the Canto I envelope after the Lore Bible review: the prologue and Sanctuary, two regions (Ancient Ruins, Tidecaves), 4–5 enemy types and 2 two-rank bosses per region, five classes, named NPCs and 20–25 items. `docs/CANTO_I_PRODUCTION_SPEC.md` §1 and §5 hold the envelope and the asset budget.
- **Expected result:** The owner confirms D-37 and its asset budget, which replace the D-34 estimate.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (integration/acceptance checkpoint).

**Included**

- Envelope (spec §1), asset budget (spec §5), cut order
- Playtime risk: two regions and four bosses may exceed ≈ 1 hour (C-10)

**Excluded**

- Story content (P6-NAR-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/ROADMAP.md](../../ROADMAP.md) — §8
- [docs/WORLD_AND_CANTOS.md](../../WORLD_AND_CANTOS.md) — §5.3

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #78 `P4-GATE-01` Gate G1 — prototype validated (P4 phase closure) | Hard dependency | Close P4 with G1 = pass recorded. | [ISSUE-0078.md](ISSUE-0078.md) | CLOSED |

#### #78 `P4-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P4 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #78 is CLOSED with accepted evidence; [ISSUE-0078.md](ISSUE-0078.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/WORLD_AND_CANTOS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| D-34 | owner decision / gate | [#100](ISSUE-0100.md) `P6-DEC-01` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 100 --json state,title` and `gh api repos/{owner}/{repo}/issues/100/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/100-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/estimate` for the capacity check, `/scope-check` against the envelope, `/cut` to draft the cut order
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 100 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-DEC-01] …" --body "Closes #100 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/ROADMAP.md`, `docs/WORLD_AND_CANTOS.md`.
- **Create / deliver:** D-37 recorded in OPEN_QUESTIONS_AND_DECISIONS.md, D-34 marked superseded; WORLD_AND_CANTOS §5.3 updated
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/WORLD_AND_CANTOS.md §5.3.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0100.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The envelope and asset budget are recorded with a capacity check | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | The cut order (ROADMAP §8) is confirmed or revised for two regions and four bosses | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Options and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#78](ISSUE-0078.md) `P4-GATE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`
- **Downstream consumers (wait for this issue):** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`, [#103](ISSUE-0103.md) `P6-NAR-01`, [#292](ISSUE-0292.md) `P6-ART-00`, [#301](ISSUE-0301.md) `P6-AUD-00`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/WORLD_AND_CANTOS.md §5.3
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0100.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `docs/100-p6-dec-01`
- **PR:** docs PR from `docs/100-p6-dec-01`, closes #100
- **Last verified commit:** `bdcd1d8` (origin/master at branch time)
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment on #100)
- **Work completed:** D-37 marked Decided 2026-11-26 by the Project Owner (issuecomment-7170867115). New 'D-37 decision record' in OPEN_QUESTIONS: options and consequences, the playtime risk, and a capacity check (≈ 1,330–1,525 drawn pieces; 16/20/28 weeks; low confidence until #292). PA-4 and the scope-creep risk row point to D-37. ROADMAP §4 content rows now state D-37; ROADMAP §8 has a Canto I cut order of 9 steps (steps 1–6 stay inside D-37's ranges, steps 7–9 are owner-only) plus a Canto I never-cut list. WORLD_AND_CANTOS §5.3 is no longer PROPOSED (D-34) and its Items row says 20–25 with lore.
- **Files changed:** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/ROADMAP.md, docs/WORLD_AND_CANTOS.md, this document
- **Tests run and results:** `issue_context.py check --offline`: 0 errors, 0 warnings. `/estimate`: 16/20/28 weeks, low confidence. `/scope-check`: FAIL (+40 % content units against D-34). The additions are owner-approved, so this is a recorded risk rather than unapproved creep. `/cut`: stopped at Phase 1 (no design/game-brief.md; in autonomous mode it writes nothing), so the cut order was drafted directly from D-37 and the P6 risk table.
- **AC status:** 4/4 verified: (1) envelope and asset budget recorded with a capacity check (decision record); (2) cut order revised for two regions and four bosses (ROADMAP §8); (3) options and consequences summarised (decision record); (4) the owner decided (approval comment on #100, P6 plan §11).
- **Final interfaces and contracts:** Canto I envelope D-37 (CANTO_I_PRODUCTION_SPEC.md §1, §5): prologue Z0–Z5 + Sanctuary; Ancient Ruins + Tidecaves; 4–5 enemy types and 2 two-rank bosses per region; 5 classes; Julian, Alice and named NPCs; 20–25 items with EN/VI lore. **Cut-order triggers:** asset overrun > 15 %, #292 slice pass rate < 1/2, or QA-02 playtime far from ≈ 1 h. **Cut order:** ROADMAP §8 'Canto I cut order', steps 1–6 inside D-37 ranges; steps 7–9 (boss → mini-boss, 6 skills per class, Tidecaves to Canto II) need the owner. The run measures and reports; it does not cut content on its own (P6 plan §11).
- **Known limitations / remaining work:** The throughput of ≈ 75 pieces a week is an assumption until #292 measures it. Playtime is unknown until #115.
- **Blockers:** #78 open
- **Decisions made during execution:** (1) Cut-order wording and ranking drafted under delegation: art density, then set pieces, then the 5th enemy type, then items to 20, then VFX; owner-only steps last. (2) The Canto I never-cut list adds the five classes, prologue, EN/VI parity, D-38/D-39 and co-op flows, because each is an owner ruling.
- **Downstream implications:** #102 can record D-37 as confirmed. #292 must report its slice pass rate and pieces per week against the triggers. #115 measures playtime; #116 is where the owner applies any cut.
- **Next exact action:** None. Closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0078.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11). |
| 2026-11-26 | Recorded D-37, the capacity check and the Canto I cut order; ran /estimate, /scope-check and /cut (stopped, no brief). |
