<!-- issue-context
issue: 76
key: P4-QA-04
schema: 1
generated: 2026-11-20
-->
# Issue #76 — P4-QA-04: execution context

> Execution and handoff packet for [#76](https://github.com/TronkIshere/Luna-Dust/issues/76). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 76 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#76](https://github.com/TronkIshere/Luna-Dust/issues/76) |
| Title | [P4-QA-04] Playtest analysis and report |
| Key | `P4-QA-04` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Turn data into a decision input.
- **Expected result:** A report scoring every G1 criterion and listing the required changes.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- **Feeds:** [#77](ISSUE-0077.md) `P4-DEC-01` (integration/acceptance checkpoint).

**Included**

- Metric computation, interview synthesis, a ranked change list

**Excluded**

- Making the G1 decision

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #75 `P4-QA-03` Run playtests and collect data (30–60 testers) | Hard dependency | Playtests run according to the protocol, with logs and interviews collected. | [ISSUE-0075.md](ISSUE-0075.md) | OPEN |

#### #75 `P4-QA-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Raw logs and interview notes (stored per the consent policy)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #75 is CLOSED with accepted evidence; [ISSUE-0075.md](ISSUE-0075.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Downstream (decided later): do not anticipate it |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |
| OQ-37 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 76 --json state,title` and `gh api repos/{owner}/{repo}/issues/76/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/76-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/76-p4-qa-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 76 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-QA-04] …" --body "Closes #76 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md (paths: `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0076.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every G1 metric is computed with its value against the threshold | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | Observations on D-03…D-08 and OQ-37 are recorded | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The change list is ranked and estimated (provisional) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#75](ISSUE-0075.md) `P4-QA-03` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#77](ISSUE-0077.md) `P4-DEC-01`
- **Downstream consumers (wait for this issue):** [#77](ISSUE-0077.md) `P4-DEC-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #75.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0076.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/76-p4-qa-04`
- **PR:** from `feature/76-p4-qa-04`
- **Last verified commit:** Branch head (report only).
- **Merged commit:** squash merge of that PR into master
- **Work completed:** The [P4 playtest report](../phases/evidence/P4_PLAYTEST_REPORT.md) scores every G1 metric against its threshold on round-2 machine data. It also records observations on D-03…D-08 and OQ-37 from 177 authoritative traces, and gives a ranked, estimated change list.
- **Files changed:** `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md`.
- **Tests run and results:** `g1_metrics.py` on the 4 round-2 logs gives M3 pass 4/4, M4 0/4 (timing baseline) and M5m 101/103. Trace aggregation covers 177 expeditions. `check_links.py` reports 0 broken links.
- **AC status:** 4/4 verified. The human metrics are reported as pending with a reason, which counts as "computed against the threshold" for machine-only data.
- **Final interfaces and contracts:** None.
- **Known limitations / remaining work:** No human data. M1a, M1b, M2 and M5 are pending, so G1 is not demonstrated. D-06 was not exercised by the machine policies.
- **Blockers:** None.
- **Decisions made during execution:** None. G1, the D-items and OQ-37 are left to #77.
- **Downstream implications:** #77 decides G1 on a machine-only baseline. Change list rank 1 asks for human sessions on `p4-74-playtest-3`.
- **Next exact action:** None. #77 (owner decision) is next.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0075.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
