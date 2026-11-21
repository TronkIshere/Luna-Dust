<!-- issue-context
issue: 6
key: P0-PLN-01
schema: 1
generated: 2026-11-21
-->
# Issue #6 — P0-PLN-01: execution context

> Execution and handoff packet for [#6](https://github.com/TronkIshere/Luna-Dust/issues/6). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 6 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) |
| Title | [P0-PLN-01] P1 research and experiment assignment and time-box |
| Key | `P0-PLN-01` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Planning |
| Type | documentation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-21 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P1 runs six research areas and fourteen experiments in parallel. Owners and a time-box must be set from the confirmed capacity.
- **Expected result:** Every P1 research area and experiment has an owner role and the P1 time-box is fixed.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- **Feeds:** [#7](ISSUE-0007.md) `P0-GATE-01` (integration/acceptance checkpoint).

**Included**

- Owner role per R-1…R-6 and E-01…E-14
- P1 time-box within the 5–8 week range (or a re-estimate if OQ-32 differs)
- Order of work for shared owners

**Excluded**

- Approving experiment evaluation criteria (P1-PLN-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #1 `P0-DEC-01` Record team capacity, roles, availability and experience (OQ-32) | Hard dependency | The owner records the actual team composition so P1 can be sized and owners can be assigned. | [ISSUE-0001.md](ISSUE-0001.md) | CLOSED |

#### #1 `P0-DEC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Capacity statement in OPEN_QUESTIONS_AND_DECISIONS.md; List of phase estimates flagged for re-planning, if any
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #1 is CLOSED with accepted evidence; [ISSUE-0001.md](ISSUE-0001.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-21); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `.github/`
- **Paths named by the issue:**
  - `docs/planning/PHASE_BREAKDOWN.md` — EXISTS
  - `docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| OQ-32 | owner decision / gate | [#1](ISSUE-0001.md) `P0-DEC-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 6 --json state,title` and `gh api repos/{owner}/{repo}/issues/6/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/6-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/6-p0-pln-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Edit only the documents named in Deliverables. Keep links relative and run the link/planning checks before the PR.
7. Use the roles recorded by #1 only; never invent people. Fill the P1 plan §3 assignment table and record the time-box in PHASE_BREAKDOWN.md.
8. Issue guidance: Use roles from P0-DEC-01. Do not invent people.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 6 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-PLN-01] …" --body "Closes #6 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`.
- **Create / deliver:** Assignment table in docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md (paths: `docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md`)
- **Modify (documentation):** docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md, docs/planning/PHASE_BREAKDOWN.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0006.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | All 6 research areas and 14 P1 experiments have an owner role | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | No role is assigned more work than its recorded availability allows within the time-box (capacity check shown) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The P1 time-box is recorded in PHASE_BREAKDOWN.md and the P1 plan | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Document changes reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |

## J. Test and validation strategy

- Markdown link check (CI from #5; planning docs: `python scripts/planning/issue_context.py check --offline`).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#1](ISSUE-0001.md) `P0-DEC-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Downstream consumers (wait for this issue):** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md, docs/planning/PHASE_BREAKDOWN.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0006.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-21, after #1 closed (`c069ea6`).
- **Branch:** `docs/6-p0-pln-01`
- **PR:** [#154](https://github.com/TronkIshere/Luna-Dust/pull/154) (merged, `Refs #6`)
- **Last verified commit:** `80a574b` (`origin/master` at branch time)
- **Merged commit:** `77105c3` (squash of PR #154, 2026-11-21)
- **Work completed:** [P1 plan §3](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#3-workstreams): the assignment table (5 waves; owner role = team pool of 3, decisions = Project Owner) and the capacity check (36.0 pw planned against 45 pw capacity over 15 weeks). The P1 time-box is set to 15 weeks in the P1 plan header and in PHASE_BREAKDOWN (P1 effort row, §8).
- **Files changed:** `docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md`, `docs/planning/PHASE_BREAKDOWN.md`, this §M. Also refreshed context docs 1, 6, 7, 30 and 151, plus INDEX, and #5's DONE record (option A).
- **Tests run and results:** on `master` at `77105c3`: `validate_local.py --defer-godot` → 4 PASS, Godot export BLOCKED (deferred, never PASS), exit 0. Online `issue_context.py check` → 0 errors. [AI-assisted review](https://github.com/TronkIshere/Luna-Dust/pull/154#issuecomment-7059312605).
- **AC status:**

| AC | Status | Evidence |
|---|---|---|
| 1. All 6 research areas and 14 experiments have an owner role | PASS | [P1 plan §3](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#3-workstreams) assignment table: R-1…R-6 and E-01…E-14 go to the team pool; ADRs and gates go to the Project Owner |
| 2. No role over its availability (capacity check shown) | PASS | [P1 plan §3](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#3-workstreams) capacity check: every wave fits; total 36.0 of 45 pw. Availability is recorded as flexible, with no hours, so 1 FTE per person is the labelled PHASE_BREAKDOWN §8 assumption |
| 3. Time-box in PHASE_BREAKDOWN and the P1 plan | PASS | P1 plan header; PHASE_BREAKDOWN P1 effort row and §8 |
| 4. Reviewed and merged via PR | PASS | [AI-assisted review](https://github.com/TronkIshere/Luna-Dust/pull/154#issuecomment-7059312605); merged `77105c3` |

- **Final interfaces and contracts:** P1 time-box of 15 weeks; overrun past week 19 (25 %) → Project Owner review.
- **Known limitations / remaining work:** effort uses the upper bounds of each issue's provisional estimate, and the experience levels are unconfirmed. Re-check after wave 1. Deferring the Solana track is a Project Owner option, not a plan change.
- **Blockers:** none.
- **Decisions made during execution:** Claude set the 15-week time-box under the Project Owner's P0-closure instruction (2026-11-21; scope and sequencing authority). The scope allows "a re-estimate if OQ-32 differs": 36 pw does not fit 5–8 weeks for 3 people.
- **Downstream implications:** #7 can cite the P1 assignment table. #8 and #9 go first when P1 starts. The P1 issue estimates stay provisional.
- **Next exact action:** none. #6 closes once this record is on `master`.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0001.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
| 2026-11-21 | Assignment table, capacity check, 15-week time-box. |
| 2026-11-21 | Merged `77105c3`. DONE. This record ships in #147 (option A). |
