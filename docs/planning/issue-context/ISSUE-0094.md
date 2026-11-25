<!-- issue-context
issue: 94
key: P5-QA-01
schema: 1
generated: 2026-11-25
-->
# Issue #94 — P5-QA-01: execution context

> Execution and handoff packet for [#94](https://github.com/TronkIshere/Luna-Dust/issues/94). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 94 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) |
| Title | [P5-QA-01] Online failure, security and consistency tests (duplicates, crashes, disconnects, leakage, reconciliation) |
| Key | `P5-QA-01` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P5 exit criteria require evidence of effectively-once outcomes and no hidden-information leakage.
- **Expected result:** An automated suite proving P5 failure and security behaviour.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#98](ISSUE-0098.md) `P5-GATE-01` (integration/acceptance checkpoint).

**Included**

- Extend online failure, authorization and reconciliation coverage to co-op, direct trade and bounty contracts, and verify that the solo path remains independent.
- Duplicate/replayed/concurrent commands, crash mid-settlement, disconnect at every lifecycle state, hidden-information leakage, ledger reconciliation, authorization checks

**Excluded**

- Load testing (P7)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #93 `P5-INT-02` Integration IP-3 — Online loop: real Godot client ↔ Java backend ↔ database | Hard dependency | A full expedition played by the real client with an account, persisted and settled by the backend. | [ISSUE-0093.md](ISSUE-0093.md) | CLOSED |

#### #93 `P5-INT-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Integrated online build + E2E test suite
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #93 is CLOSED with accepted evidence; [ISSUE-0093.md](ISSUE-0093.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P5_FAILURE_TESTS.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 94 --json state,title` and `gh api repos/{owner}/{repo}/issues/94/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/94-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/94-p5-qa-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 94 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-QA-01] …" --body "Closes #94 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Test suite + report docs/planning/phases/evidence/P5_FAILURE_TESTS.md (paths: `docs/planning/phases/evidence/P5_FAILURE_TESTS.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P5_FAILURE_TESTS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0094.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Test rejected command ownership, hidden information between encounters, stale orders, late reinforcement, deadline races and reconnect without timer reset. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Test trade with insufficient balance or capacity, stale item ownership, edited offers, disconnect and duplicate requests. Verify atomic results and zero ledger and inventory discrepancies. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Test ordinary split play, agreed extraction, reconnect within the allowed window, ineligible hunts, duplicate claims and repeat-pair farming. Verify a valid reward pays once. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | All scenarios pass with evidence | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Ledger reconciliation reports 0 discrepancies after the full suite | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | No endpoint returns hidden fields (automated scan of responses) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

### Solo, co-op and Sanctuary scope

Extend online failure, authorization and reconciliation coverage to co-op, direct trade and bounty contracts, and verify that the solo path remains independent.

- Test rejected command ownership, hidden information between encounters, stale orders, late reinforcement, deadline races and reconnect without timer reset.
- Test trade with insufficient balance or capacity, stale item ownership, edited offers, disconnect and duplicate requests. Verify atomic results and zero ledger and inventory discrepancies.
- Test ordinary split play, agreed extraction, reconnect within the allowed window, ineligible hunts, duplicate claims and repeat-pair farming. Verify a valid reward pays once.

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** Ledger reconciliation reports 0 discrepancies after the full suite
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#93](ISSUE-0093.md) `P5-INT-02` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#98](ISSUE-0098.md) `P5-GATE-01`
- **Downstream consumers (wait for this issue):** [#98](ISSUE-0098.md) `P5-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P5_FAILURE_TESTS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0094.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/94-p5-qa-01`
- **PR:** [#273](https://github.com/TronkIshere/Luna-Dust/pull/273)
- **Last verified commit:** —
- **Merged commit:** [`a798627`](https://github.com/TronkIshere/Luna-Dust/commit/a798627)
- **Work completed:** `OnlineFailureSuiteTest` (replayed, concurrent and gapped commands; disconnect at every lifecycle state with the authority rebuilt from the log; authorization on every protected endpoint; automated scan of every GET endpoint and every response for hidden fields; ledger reconciliation after the suite) and the test plan with results in [P5_ONLINE_QA.md](../phases/evidence/P5_ONLINE_QA.md), which also maps the earlier suites (idempotency, settlement crashes, client resume, online loop).
- **Files changed:** `server/service/src/test/java/lunadust/server/qa/OnlineFailureSuiteTest.java`, `docs/planning/phases/evidence/P5_ONLINE_QA.md`, this §M.
- **Tests run and results:** `OnlineFailureSuiteTest` 4/4 and the reconciliation check after it; full local validation in the PR.
- **AC status:** All AC supplied in [PR #273](https://github.com/TronkIshere/Luna-Dust/pull/273), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/273#pullrequestreview-6059242218).
- **Final interfaces and contracts:** None (tests and evidence only).
- **Known limitations / remaining work:** In-process crashes; one node; no load test (P7).
- **Blockers:** None.
- **Decisions made during execution:** None.
- **Downstream implications:** #98 uses P5_ONLINE_QA.md as exit evidence.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; P5_ONLINE_QA.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#93 closed). Added the online failure suite and the QA plan with results; opened the PR. |
| 2026-11-25 | PR #273 merged as `a798627`. Marked DONE. |
