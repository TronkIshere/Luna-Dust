<!-- issue-context
issue: 78
key: P4-GATE-01
schema: 1
generated: 2026-11-25
-->
# Issue #78 — P4-GATE-01: execution context

> Execution and handoff packet for [#78](https://github.com/TronkIshere/Luna-Dust/issues/78). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 78 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) |
| Title | [P4-GATE-01] Gate G1 — prototype validated (P4 phase closure) |
| Key | `P4-GATE-01` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** G1 is the most important early gate. Content and game-specific backend work depend on it.
- **Expected result:** Close P4 with G1 = pass recorded.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.

**Included**

- Check every exit criterion listed in the Acceptance Criteria against linked evidence (issue, PR, report, CI run)
- Record the result, date and evidence links in PHASE_STATUS.md and the phase plan §10

**Excluded**

- Doing or fixing the phase's work: a failed criterion goes back to its owning issue, and this gate stays open
- Changing exit criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #77 `P4-DEC-01` G1 decision — pass, iterate or pivot; confirm D-03…D-08 and OQ-37 | Decision dependency | The owner records the G1 outcome and the provisional design decisions it settles. | [ISSUE-0077.md](ISSUE-0077.md) | OPEN |
| #257 `P4-ITER-01` G1 iteration: darkness stress, barber surgeon check, developer sessions | Hard dependency | Run the time-boxed P3/P4 repeat, then re-score G1. | [ISSUE-0257.md](ISSUE-0257.md) | OPEN |

#### #77 `P4-DEC-01`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** G1 decision record. OPEN_QUESTIONS_AND_DECISIONS.md updated.
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #77 is CLOSED with accepted evidence; [ISSUE-0077.md](ISSUE-0077.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #257 `P4-ITER-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Tuned `content/core/*.json`; A new pre-release; `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md` §6 (iteration addendum)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #257 is CLOSED with accepted evidence; [ISSUE-0257.md](ISSUE-0257.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 78 --json state,title` and `gh api repos/{owner}/{repo}/issues/78/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/78-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/78-p4-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 78 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-GATE-01] …" --body "Closes #78 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Closure note in the P4 plan
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0078.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | P4-DEC-01 recorded G1 = pass (if not, this gate stays open and the iteration plan is linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 2 | PHASE_STATUS.md shows P4 DONE and G1 passed | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Each phase-level exit criterion in the phase plan is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#77](ISSUE-0077.md) `P4-DEC-01` (OPEN), [#257](ISSUE-0257.md) `P4-ITER-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#89](ISSUE-0089.md) `P5-DEC-40`, [#90](ISSUE-0090.md) `P5-BE-07`, [#100](ISSUE-0100.md) `P6-DEC-01`, [#102](ISSUE-0102.md) `P6-GATE-ENTRY`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #77, #257.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/PHASE_STATUS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] PHASE_STATUS.md updated with date and evidence links
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0078.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/78-p4-gate-01`
- **PR:** from `feature/78-p4-gate-01`
- **Last verified commit:** Branch head (docs only).
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Recorded the [P4 closure](../phases/P4_PROTOTYPE_VALIDATION.md#101-closure-record--2026-11-25), with G1 = pass and human data owed by owner decision. PHASE_STATUS shows P4 DONE. The G1 decision record is amended. The follow-up [#265](ISSUE-0265.md) owes the human metrics before G2 and blocks #126.
- **Files changed:** `docs/planning/phases/P4_PROTOTYPE_VALIDATION.md` §10.1, `docs/planning/PHASE_STATUS.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, and the issue-context documents for #78, #126 and #265.
- **Tests run and results:** `issue_context.py check` reports no errors for #78, #126 or #265. `check_links.py` reports 0 broken links.
- **AC status:** 4/4. AC 1: G1 = pass recorded by the owner on #78, after #77's iterate decision and #257. AC 2: PHASE_STATUS shows P4 DONE. AC 3: each exit criterion is in §10.1 with evidence, and the G1 metrics criterion is accepted by owner decision with a recorded deviation. AC 4: all milestone issues are closed, or deferred with a reason (#237 to P7, #265).
- **Final interfaces and contracts:** None.
- **Known limitations / remaining work:** Human G1 metrics are unmeasured (#265, due before G2).
- **Blockers:** None.
- **Decisions made during execution:** Owner, 2026-11-25: G1 = pass, human data owed. #237 moves to P7.
- **Downstream implications:** P5 game-specific authority and P6 pre-production may start after G1. G2 (#126) is blocked by #265. The P5 server must re-verify `approach.initiative`.
- **Next exact action:** None. P4 is DONE.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0077.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
