<!-- issue-context
issue: 120
key: P7-QA-04
schema: 1
generated: 2026-11-28
-->
# Issue #120 — P7-QA-04: execution context

> Execution and handoff packet for [#120](https://github.com/TronkIshere/Luna-Dust/issues/120). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 120 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#120](https://github.com/TronkIshere/Luna-Dust/issues/120) |
| Title | [P7-QA-04] Ledger and economy sanity — reconciliation across Canto I flows |
| Key | `P7-QA-04` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** A07 adds continuous developer testing with persistent, isolated development/staging accounts. Reuse existing QA accounts or provision up to four dedicated accounts. Use the existing APIs, scripts and fixtures in bounded batches to cover expeditions, rewards, inventory, direct LD sales, barter, co-op, settlement, item ownership, retries and reconciliation. Accumulate labelled synthetic transaction and economy data. Keep credentials, wallets and datasets separate from production. Only already implemented and approved devnet capabilities are in scope where applicable. Preserve #99, #371, all acceptance criteria below and the economy-owner review. Developer and automated sessions never satisfy #306; #283 stays deferred. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

Luna Dust balances must stay consistent across all Canto I flows.
- **Expected result:** Evidence that emission, sinks and balances reconcile.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- **Feeds:** [#125](ISSUE-0125.md) `P7-INT-01` (integration/acceptance checkpoint).

**Included**

- Include direct LD sales and bounty payouts in Canto I ledger and economy simulations.
- Scripted and simulated Canto I sessions, reconciliation, net emission vs. burn report

**Excluded**

- Tokenomics ([C])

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
  - `docs/planning/phases/evidence/P7_LEDGER_SANITY.md` — PLANNED (not yet created)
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
2. Verify readiness on GitHub: `gh issue view 120 --json state,title` and `gh api repos/{owner}/{repo}/issues/120/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/120-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/120-p7-qa-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 120 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-QA-04] …" --body "Closes #120 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/phases/evidence/P7_LEDGER_SANITY.md (paths: `docs/planning/phases/evidence/P7_LEDGER_SANITY.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P7_LEDGER_SANITY.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0120.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Separate LD transferred by sales from bounty disbursements, rewards and sinks in the reconciliation report. Verify the configured bounty cap and budget, repeat-pair limits and absence of duplicate inventory or LD movements. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | 0 reconciliation discrepancies after ≥ 1,000 simulated sessions | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Net supply change per session is reported and reviewed by the economy owner | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 4 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

Run continuous developer testing under [A07](../phases/P7_HARDENING_AND_RELEASE.md#2-approved-scope-for-the-current-run). Reuse existing QA accounts or provision up to four dedicated developer accounts and retain their state across batches in isolated development/staging. Keep credentials, wallets and datasets separate from production. Record the build, batch ID, scenario, account aliases and measured transaction outcomes with synthetic/developer labels. Use existing APIs, scripts and fixtures for expeditions, rewards, inventory, direct LD sales, barter, co-op, settlement, ownership, retries and reconciliation. Retain de-identified synthetic economic data for future devnet work and use only already implemented approved devnet capabilities where applicable.

Preserve all four acceptance criteria and [#99](ISSUE-0099.md) and [#371](../phases/evidence/P7_371_FINANCIAL_PLAN.md). Developer or automated sessions never satisfy independent human evidence for [#306](ISSUE-0306.md). [#283](ISSUE-0283.md) is deferred.

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** 0 reconciliation discrepancies after ≥ 1,000 simulated sessions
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
- [ ] Documentation updated: docs/planning/phases/evidence/P7_LEDGER_SANITY.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0120.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `feature/120-p7-qa-04`
- **PR:** [#385](https://github.com/TronkIshere/Luna-Dust/pull/385)
- **Last verified commit:** PR head b1a6a6530634b2ec186b3d99f58f1e0c1969fd25 and its identical squash tree on master. Measured backend 768d1dc.
- **Merged commit:** [fe304f5](https://github.com/TronkIshere/Luna-Dust/commit/fe304f5b75efab3fbf3a5ea9890ebe4b91e8d0fe)
- **Work completed:** Kept four isolated developer accounts across staging restarts. Ran the existing trade, co-op and bounty fixtures, Sanctuary rest, and four lanes of 250 hosted settle-and-retry sessions.
- **Files changed:** [Ledger report](../phases/evidence/P7_LEDGER_SANITY.md) and [labelled session dataset](../phases/evidence/P7_120_ECONOMY_SESSIONS.csv).
- **Tests run and results:** 1,000 matched settlement receipts, 40 matching retries and zero reconciliation discrepancies. Net +18 spendable LD and separately labelled +5 LD staging credit. Mandatory validation 12/12 on the [final PR head](https://github.com/TronkIshere/Luna-Dust/pull/385#issuecomment-7237077942) and [master](https://github.com/TronkIshere/Luna-Dust/pull/385#issuecomment-7237210659).
- **AC status:** 4/4 accepted. The [ledger report](../phases/evidence/P7_LEDGER_SANITY.md) links the measured evidence and the [delegated AC3 decision](https://github.com/TronkIshere/Luna-Dust/pull/385#issuecomment-7236870306).
- **Final interfaces and contracts:** Existing backend, economy settings, wire contracts and scripts apply.
- **Known limitations / remaining work:** The 1,000 hosted solo sessions ended in early retreat and the Canto I co-op observations ended in reconciled wipes. Long-term balance, affordability, anti-farming readiness and a successful full Canto I co-op extraction remain outside the AC3 disposition.
- **Blockers:** None within #120.
- **Decisions made during execution:** [A01–A08 approval](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323) and [delegated AC3 acceptance](https://github.com/TronkIshere/Luna-Dust/pull/385#issuecomment-7236870306). Per-session results and economy settings are preserved.
- **Downstream implications:** The economy evidence is available to [private #125](ISSUE-0125.md). Developer and synthetic data remain separate from #306 human evidence.
- **Next exact action:** Verify accepted #332 and its §M before starting the private integration in [#125](ISSUE-0125.md). Keep G2 and public release on hold.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0116.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | A07 developer testing approved within full ledger acceptance. |
| 2026-11-28 | Recorded the delegated AC3 acceptance and verified the #385 squash on master. Reused the accepted 1,000-session dataset. |
