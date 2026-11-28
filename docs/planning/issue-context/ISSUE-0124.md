<!-- issue-context
issue: 124
key: P7-QA-05
schema: 1
generated: 2026-11-28
-->
# Issue #124 — P7-QA-05: execution context

> Execution and handoff packet for [#124](https://github.com/TronkIshere/Luna-Dust/issues/124). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 124 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#124](https://github.com/TronkIshere/Luna-Dust/issues/124) |
| Title | [P7-QA-05] Closed beta — run, triage and fix cycle |
| Key | `P7-QA-05` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** Closed by scope decision. The revised run uses ongoing developer testing under #120. The historical beta criteria below are unverified. Developer play and automation do not satisfy independent human evidence or certify beta stability. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

Real players on production-like infrastructure before launch.
- **Expected result:** A closed beta with triaged and fixed findings.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.

**Included**

- Beta builds, feedback channel, triage, fixes via normal issues

**Excluded**

- New content

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P7:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #117 `P7-QA-01` Regression and test-automation consolidation (functional, integration, persistence/migration) | Hard dependency | A consolidated regression suite gating release candidates. | [ISSUE-0117.md](ISSUE-0117.md) | OPEN |
| #118 `P7-QA-02` Security review — backend, authentication, admin and World Director tooling | Hard dependency | A security review with findings fixed or accepted. | [ISSUE-0118.md](ISSUE-0118.md) | OPEN |
| #119 `P7-QA-03` Performance and load tests (2× target concurrency) | Hard dependency | Load-test results against agreed targets. | [ISSUE-0119.md](ISSUE-0119.md) | OPEN |
| #120 `P7-QA-04` Ledger and economy sanity — reconciliation across Canto I flows | Hard dependency | Evidence that emission, sinks and balances reconcile. | [ISSUE-0120.md](ISSUE-0120.md) | OPEN |
| #121 `P7-OPS-01` Release operations — deployment pipeline, monitoring and alerts, backups and restore drill, incident runbook | Hard dependency | A production-ready operational setup. | [ISSUE-0121.md](ISSUE-0121.md) | CLOSED |

#### #117 `P7-QA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Release test pipeline + coverage summary
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #117 is CLOSED with accepted evidence; [ISSUE-0117.md](ISSUE-0117.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #118 `P7-QA-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P7_SECURITY_REVIEW.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #118 is CLOSED with accepted evidence; [ISSUE-0118.md](ISSUE-0118.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #119 `P7-QA-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P7_LOAD_TESTS.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #119 is CLOSED with accepted evidence; [ISSUE-0119.md](ISSUE-0119.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #120 `P7-QA-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P7_LEDGER_SANITY.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #120 is CLOSED with accepted evidence; [ISSUE-0120.md](ISSUE-0120.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #121 `P7-OPS-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Ops configuration + runbook docs/OPERATIONS_RUNBOOK.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #121 is CLOSED with accepted evidence; [ISSUE-0121.md](ISSUE-0121.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-28); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P7_CLOSED_BETA.md` — PLANNED (not yet created)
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
2. Verify readiness on GitHub: `gh issue view 124 --json state,title` and `gh api repos/{owner}/{repo}/issues/124/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/124-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/124-p7-qa-05 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 124 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-QA-05] …" --body "Closes #124 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/phases/evidence/P7_CLOSED_BETA.md (paths: `docs/planning/phases/evidence/P7_CLOSED_BETA.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P7_CLOSED_BETA.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0124.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Beta stability metrics (crash rate, server errors) meet the thresholds agreed before the beta | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | All blocker/critical findings are fixed or accepted by the owner | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 3 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#117](ISSUE-0117.md) `P7-QA-01` (OPEN), [#118](ISSUE-0118.md) `P7-QA-02` (OPEN), [#119](ISSUE-0119.md) `P7-QA-03` (OPEN), [#120](ISSUE-0120.md) `P7-QA-04` (OPEN), [#121](ISSUE-0121.md) `P7-OPS-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #117, #118, #119, #120.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P7_CLOSED_BETA.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0124.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** —
- **Branch:** — (planned: `feature/124-p7-qa-05`)
- **PR:** [#382](https://github.com/TronkIshere/Luna-Dust/pull/382)
- **Last verified commit:** —
- **Merged commit:** [f41b080](https://github.com/TronkIshere/Luna-Dust/commit/f41b080c890a66212656f04f943aee4a2c5e3017) (scope record).
- **Work completed:** Separate closed beta closed by scope decision. Developer play and the #120 synthetic sessions are engineering evidence.
- **Files changed:** —
- **Tests run and results:** Historical product criteria are unverified. The [#382](https://github.com/TronkIshere/Luna-Dust/pull/382) validation receipt covers the scope-record tree.
- **AC status:** 3 historical criteria unverified. No beta stability or independent player measurements were collected for this disposition.
- **Final interfaces and contracts:** Existing interfaces and test tooling continue to apply.
- **Known limitations / remaining work:** —
- **Blockers:** Scope cancellation.
- **Decisions made during execution:** [A01–A08 approval](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323)
- **Downstream implications:** —
- **Next exact action:** Closed as not planned under the scoped decision.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0117.md, ISSUE-0118.md, ISSUE-0119.md, ISSUE-0120.md, ISSUE-0121.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Separate closed beta closed by scope decision. Developer play and the #120 synthetic sessions are engineering evidence. |
