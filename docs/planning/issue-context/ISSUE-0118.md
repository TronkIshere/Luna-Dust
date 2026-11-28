<!-- issue-context
issue: 118
key: P7-QA-02
schema: 1
generated: 2026-11-28
-->
# Issue #118 — P7-QA-02: execution context

> Execution and handoff packet for [#118](https://github.com/TronkIshere/Luna-Dust/issues/118). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 118 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#118](https://github.com/TronkIshere/Luna-Dust/issues/118) |
| Title | [P7-QA-02] Security review — backend, authentication, admin and World Director tooling |
| Key | `P7-QA-02` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** Security delta only. Reuse accepted P5/P6 evidence at applicable revisions and test uncovered backend, authentication, admin, World Director and deployment security gaps. The existing acceptance criteria apply. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

Permadeath and burns require trust. Most risk is ordinary web and game security.
- **Expected result:** A security review with findings fixed or accepted.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- **Feeds:** [#125](ISSUE-0125.md) `P7-INT-01` (integration/acceptance checkpoint).

**Included**

- Threat model update, auth/session tests, authorization checks, dependency scanning, admin/live-ops tooling review

**Excluded**

- Blockchain security ([C])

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
  - `docs/planning/phases/evidence/P7_SECURITY_REVIEW.md` — PLANNED (not yet created)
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
2. Verify readiness on GitHub: `gh issue view 118 --json state,title` and `gh api repos/{owner}/{repo}/issues/118/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/118-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/118-p7-qa-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 118 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-QA-02] …" --body "Closes #118 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/phases/evidence/P7_SECURITY_REVIEW.md (paths: `docs/planning/phases/evidence/P7_SECURITY_REVIEW.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P7_SECURITY_REVIEW.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0118.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | No open critical/high findings (or an owner-accepted risk with a reason) | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | Dependency scan is clean or exceptions are documented | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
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
- [ ] Documentation updated: docs/planning/phases/evidence/P7_SECURITY_REVIEW.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0118.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `feature/118-p7-qa-02`
- **PR:** [#383](https://github.com/TronkIshere/Luna-Dust/pull/383)
- **Last verified commit:** [f41b080](https://github.com/TronkIshere/Luna-Dust/commit/f41b080c890a66212656f04f943aee4a2c5e3017) (accepted P7 scope baseline).
- **Merged commit:** [c32a08c](https://github.com/TronkIshere/Luna-Dust/commit/c32a08c131e85004dfdae6dc51e218a586d1fdbd)
- **Work completed:** Reviewed the security delta, removed the vulnerable duplicate Maven provider, serialized World Director modifier writes, and configured explicit proxy peer trust.
- **Files changed:** —
- **Tests run and results:** 12/12 mandatory checks passed on the exact PR head and the squash on master. 25/25 focused tests and both local TLS fixture cases passed. The exact-head JAR returned 0 OSV matches from 80 shipped Maven dependencies. [Post-merge evidence](https://github.com/TronkIshere/Luna-Dust/pull/383#issuecomment-7236258656).
- **AC status:** 3/3 accepted. [Security report](../phases/evidence/P7_SECURITY_REVIEW.md) and [A02 review](https://github.com/TronkIshere/Luna-Dust/pull/383#issuecomment-7236146223).
- **Final interfaces and contracts:** Existing authentication, admin and World Director API contracts apply. Release proxy client attribution uses an explicit trusted-peer allowlist.
- **Known limitations / remaining work:** Confirm the actual environment’s TLS proxy and trust list during deployment validation. No hosted release workflow ran.
- **Blockers:** None within #118.
- **Decisions made during execution:** [A01–A08 approval](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323)
- **Downstream implications:** [#125](ISSUE-0125.md) can reuse the security baseline. It still waits for #119, #120 and #332.
- **Next exact action:** Continue #119 under the approved P7 order.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0116.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Scope and review mechanism recorded. #116 acceptance evidence confirmed on GitHub and in its final §M. |
| 2026-11-28 | Squash c32a08c matched the exact reviewed head. Master passed all 12 checks. |
