<!-- issue-context
issue: 119
key: P7-QA-03
schema: 1
generated: 2026-11-28
-->
# Issue #119 — P7-QA-03: execution context

> Execution and handoff packet for [#119](https://github.com/TronkIshere/Luna-Dust/issues/119). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 119 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#119](https://github.com/TronkIshere/Luna-Dust/issues/119) |
| Title | [P7-QA-03] Performance and load tests (2× target concurrency) |
| Key | `P7-QA-03` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** Run a bounded representative load test at 2× expected concurrency with targets recorded before testing. Reuse existing tooling, warm up, take one official measurement and repeat only for diagnosis or a fix. Report p95 latency, error rate, settlement throughput and database load. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

Turn-based load is modest but must be proven.
- **Expected result:** Load-test results against agreed targets.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- **Feeds:** [#125](ISSUE-0125.md) `P7-INT-01` (integration/acceptance checkpoint).

**Included**

- Command latency, settlement throughput, database load at 2× the expected concurrency

**Excluded**

- Optimisation beyond the targets

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P7:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #116 `P6-GATE-01` P6 phase closure — Canto I content-complete sign-off | Hard dependency | Content-complete sign-off and P6 closure. | [ISSUE-0116.md](ISSUE-0116.md) | CLOSED |

#### #116 `P6-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #116 is CLOSED with accepted evidence; [ISSUE-0116.md](ISSUE-0116.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-28); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P7_LOAD_TESTS.md` — PLANNED (not yet created)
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

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 119 --json state,title` and `gh api repos/{owner}/{repo}/issues/119/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/119-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/119-p7-qa-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 119 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-QA-03] …" --body "Closes #119 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/phases/evidence/P7_LOAD_TESTS.md (paths: `docs/planning/phases/evidence/P7_LOAD_TESTS.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P7_LOAD_TESTS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0119.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Targets (latency p95, error rate) are defined before the test and met at 2× concurrency, or remediation is planned | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** Targets (latency p95, error rate) are defined before the test and met at 2× concurrency, or remediation is planned
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#116](ISSUE-0116.md) `P6-GATE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#125](ISSUE-0125.md) `P7-INT-01`
- **Downstream consumers (wait for this issue):** [#124](ISSUE-0124.md) `P7-QA-05`, [#125](ISSUE-0125.md) `P7-INT-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P7_LOAD_TESTS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0119.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `feature/119-p7-qa-03`
- **PR:** [#384](https://github.com/TronkIshere/Luna-Dust/pull/384)
- **Last verified commit:** 025e7f4ef5f31d673a2297029aafb28e131dbb56 (measured security-accepted baseline).
- **Merged commit:** [fb9f08d](https://github.com/TronkIshere/Luna-Dust/commit/fb9f08d5b2a635873e563106d1526b7c5866b844)
- **Work completed:** Ran one measured load batch at 2× expected concurrency on isolated local staging.
- **Files changed:** [Load report](../phases/evidence/P7_LOAD_TESTS.md) and [raw samples](../phases/evidence/P7_119_LOAD_SAMPLES.csv).
- **Tests run and results:** 288 measured requests, 36.055 ms hosted command p95, 0 errors, 96 settlements, 0 reconciliation discrepancies. Exact PR head and squash on master passed 12/12 mandatory checks. [Master receipt](https://github.com/TronkIshere/Luna-Dust/pull/384#issuecomment-7236468169).
- **AC status:** 2/2 accepted. [Load report](../phases/evidence/P7_LOAD_TESTS.md) and [A02 review](https://github.com/TronkIshere/Luna-Dust/pull/384#issuecomment-7236393061).
- **Final interfaces and contracts:** Existing service and database contracts apply.
- **Known limitations / remaining work:** Four-client loopback staging capacity was measured. Public capacity is outside this run.
- **Blockers:** None within #119.
- **Decisions made during execution:** [A01–A08 approval](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323)
- **Downstream implications:** The private staging load evidence is available to [#125](ISSUE-0125.md).
- **Next exact action:** Continue #120 and retain the approved developer-testing boundaries.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0116.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Bounded representative load run approved. |
| 2026-11-28 | Verified both acceptance criteria. The exact head and master squash each passed 12/12. |
