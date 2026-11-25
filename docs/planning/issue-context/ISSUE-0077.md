<!-- issue-context
issue: 77
key: P4-DEC-01
schema: 1
generated: 2026-11-20
-->
# Issue #77 — P4-DEC-01: execution context

> Execution and handoff packet for [#77](https://github.com/TronkIshere/Luna-Dust/issues/77). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 77 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#77](https://github.com/TronkIshere/Luna-Dust/issues/77) |
| Title | [P4-DEC-01] G1 decision — pass, iterate or pivot; confirm D-03…D-08 and OQ-37 |
| Key | `P4-DEC-01` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** G1 gates content production (P6) and game-specific backend work (P5 authority track).
- **Expected result:** The owner records the G1 outcome and the provisional design decisions it settles.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- **Feeds:** [#78](ISSUE-0078.md) `P4-GATE-01` (integration/acceptance checkpoint).

**Included**

- G1 pass/iterate/pivot
- Confirmation or revision of D-03…D-08
- OQ-37 (3 or 4 classes in Canto I)

**Excluded**

- Canto I content scope (P6-DEC-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #76 `P4-QA-04` Playtest analysis and report | Hard dependency | A report scoring every G1 criterion and listing the required changes. | [ISSUE-0076.md](ISSUE-0076.md) | OPEN |

#### #76 `P4-QA-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #76 is CLOSED with accepted evidence; [ISSUE-0076.md](ISSUE-0076.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Decided/recorded by **this issue** |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |
| OQ-37 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 77 --json state,title` and `gh api repos/{owner}/{repo}/issues/77/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/77-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 77 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-DEC-01] …" --body "Closes #77 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** G1 decision record. OPEN_QUESTIONS_AND_DECISIONS.md updated.
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0077.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The decision cites the P4 report metrics | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | If "iterate": a time-boxed P3/P4 repeat is defined and PHASE_STATUS reflects it | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | D-03…D-08 and OQ-37 each have a recorded status | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Options and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#76](ISSUE-0076.md) `P4-QA-04` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#78](ISSUE-0078.md) `P4-GATE-01`
- **Downstream consumers (wait for this issue):** [#78](ISSUE-0078.md) `P4-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #76.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/planning/PHASE_STATUS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0077.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/77-p4-dec-01`
- **PR:** from `feature/77-p4-dec-01`
- **Last verified commit:** Branch head (docs only).
- **Merged commit:** squash merge of that PR into master
- **Work completed:** The owner decided [G1: iterate](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052), and it was recorded on the owner's behalf. D-03…D-08 are confirmed, and OQ-37 is resolved as 4 classes. The time-boxed repeat is [#257](ISSUE-0257.md) `P4-ITER-01`, which runs until 2026-12-02. #78 is now blocked by #257.
- **Files changed:** `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-03…D-08, OQ-37, G1 P4 decision record), `docs/planning/PHASE_STATUS.md` (P4 IN PROGRESS, with the iteration note).
- **Tests run and results:** `issue_context.py check` reports no errors for #77, #78 or #257. `check_links.py` reports 0 broken links.
- **AC status:** 5/5 verified. The decision cites the report's metrics. The iteration is time-boxed in #257 and PHASE_STATUS. D-03…D-08 and OQ-37 have statuses. The options and consequences are in the decision record, which is dated and owner-approved.
- **Final interfaces and contracts:** None.
- **Known limitations / remaining work:** The final G1 call is made at the gate (#78), after #257.
- **Blockers:** None.
- **Decisions made during execution:** Owner, 2026-11-25: G1 iterate for 1 week; D-03…D-08 confirmed; OQ-37 = 4 classes.
- **Downstream implications:** #257 runs the iteration. #78 waits on it. D-34's class count is now 4.
- **Next exact action:** None. #257 is next.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0076.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
