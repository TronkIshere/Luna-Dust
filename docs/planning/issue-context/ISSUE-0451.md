<!-- issue-context
issue: 451
key: P14-PERF-01
schema: 1
generated: 2026-12-03
-->
# Issue #451 — P14-PERF-01: execution context

> Execution and handoff packet for [#451](https://github.com/TronkIshere/Luna-Dust/issues/451). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 451 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#451](https://github.com/TronkIshere/Luna-Dust/issues/451) |
| Title | [P14-PERF-01] Reduce signing, fees and waiting |
| Key | `P14-PERF-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | PERF |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Measure the shipped P9/P12 flow and the candidate on corresponding transfer scenarios. Optimize the single-item path first. Treat chain finality and user decision time as separate from backend delay.
- **Expected result:** Reduce signing, fees and waiting.
- **Contribution to the phase:** Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.

**Included**

- Implement the linked specification and attach the evidence listed in its acceptance criteria.

**Excluded**

- Mainnet, real-value transactions, unapproved wider devnet activation and unrelated work.
- New per-issue formal suites. Consolidated case authoring and execution are scoped to P16-QA-01.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P14:** Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #438 `P14-ASSET-01` Equipment and Core custody | hard | Equipment and Core custody. | [ISSUE-0438.md](ISSUE-0438.md) | OPEN |
| #443 `P14-MKT-01` Market escrow and funded orders | hard | Market escrow and funded orders. | [ISSUE-0443.md](ISSUE-0443.md) | OPEN |
| #446 `P14-ADAPTER-01` Connect Java and reconcile finalized operations | hard | Connect Java and reconcile finalized operations. | [ISSUE-0446.md](ISSUE-0446.md) | OPEN |
| #448 `P14-UX-01` Wallet flow and automatic status | hard | Wallet flow and automatic status. | [ISSUE-0448.md](ISSUE-0448.md) | OPEN |

#### #438 `P14-ASSET-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #438 is CLOSED with accepted evidence; [ISSUE-0438.md](ISSUE-0438.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #443 `P14-MKT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #443 is CLOSED with accepted evidence; [ISSUE-0443.md](ISSUE-0443.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #446 `P14-ADAPTER-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #446 is CLOSED with accepted evidence; [ISSUE-0446.md](ISSUE-0446.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #448 `P14-UX-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #448 is CLOSED with accepted evidence; [ISSUE-0448.md](ISSUE-0448.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-03); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 451 --json state,title` and `gh api repos/{owner}/{repo}/issues/451/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/451-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/451-p14-perf-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 451 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-PERF-01] …" --body "Closes #451 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0451.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Record before/after wallet transaction prompts, RPC submissions, serialized size, compute use, network fee, account rent, time to visible pending and time from finality to game inventory. Report environment and median/p95 with sample size, including a returning holder and a new recipient. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | The listed fixed-price buy needs no seller at checkout, wallet gifting has no extra listing step or project fee, deposit needs at most one holder transaction and no “check deposit” click. Re-withdrawal reuses the canonical Core address and does not pay mint costs a second time. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Use a proposed pilot budget of visible pending within 2 seconds of a wallet resolving and game inventory projected within 5 seconds of finalized status reaching the service, on a healthy RPC. Measure against at least ten controlled single-item attempts and record raw counts; chain inclusion/finality latency itself is reported separately. Missing a budget requires a traced bottleneck and a decision, not an assumed pass. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | If batching is proposed, benchmark actual transaction capacity, fee/compute and partial-failure resumption against single-item transfers. Publish a bounded batch policy only if it improves a measured player path. Never promise a batch will fit for all wallets or assets. Optional sponsorship is quoted, rate-limited and approved before activation. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** If batching is proposed, benchmark actual transaction capacity, fee/compute and partial-failure resumption against single-item transfers. Publish a bounded batch policy only if it improves a measured player path. Never promise a batch will fit for all wallets or assets. Optional sponsorship is quoted, rate-limited and approved before activation.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#438](ISSUE-0438.md) `P14-ASSET-01` (OPEN), [#443](ISSUE-0443.md) `P14-MKT-01` (OPEN), [#446](ISSUE-0446.md) `P14-ADAPTER-01` (OPEN), [#448](ISSUE-0448.md) `P14-UX-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#452](ISSUE-0452.md) `P14-GATE-01`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #438, #443, #446, #448.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-12-03
- **Branch:** `feature/451-p14-perf-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `fe40604`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Before/after measurement of every player route on devnet (prompts, submissions, size, compute, fee, rent, pending, finality to inventory, chain latency) with three 10-account runs; traced the latency bottleneck (holder refresh on each index tick rate-limited the public RPC) and fixed it (separate 30 s schedule, 1 s indexing on the pilot); proposed decision D-63.
- **Files changed:** `server/service/src/main/java/lunadust/server/chain/AssetCustody.java`, `AssetCustodyTest`, `server/compose.devnet.yml`, `docs/planning/phases/evidence/P14_PERF.md`, `docs/planning/phases/evidence/p14-perf/*.json`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-63); this §M.
- **Tests run and results:** `./mvnw -pl service -am test` 161/161; devnet runs `idx5000`, `idx1000`, `idx1000-fixed` (raw JSON in the evidence folder).
- **AC status:** 2/4 verified: AC1 measurement table with method, environment, n, median/p95, returning holder and new recipient; AC2 route comparison in `P14_PERF.md` (seller-offline buy, gift without listing or project fee, one-transaction return without check click, re-export with rent 0). AC3 D-63 recorded as proposed, needs the Owner's approval comment; AC4 no batching proposed and no sponsorship active, needs the Owner's sign-off.
- **Final interfaces and contracts:** Properties `luna.chain.index-ms` (pilot 1000), `luna.chain.holder-refresh-ms` (default 30000); `AssetCustody.refreshHolders()` scheduled separately.
- **Known limitations / remaining work:** Owner approval of D-63 and of the no-batching/no-sponsorship position. Measurements are from one machine and the shared public devnet RPC.
- **Blockers:** Owner approval (AC3, AC4).
- **Decisions made during execution:** D-63 proposed (budgets, 1 s indexing, separate holder refresh, no batching, no sponsorship).
- **Downstream implications:** #452 GATE-01 cites these before/after results.
- **Next exact action:** Owner: approve or amend D-63 and the batching/sponsorship position in a comment on #451, then close it.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0438.md, ISSUE-0443.md, ISSUE-0446.md, ISSUE-0448.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Measured three runs, traced and fixed the RPC bottleneck, D-63 proposed; awaiting Owner approval. |
