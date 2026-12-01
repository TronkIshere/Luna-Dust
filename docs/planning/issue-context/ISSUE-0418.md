<!-- issue-context
issue: 418
key: P12-MARKET-04
schema: 1
generated: 2026-12-01
-->
# Issue #418 — P12-MARKET-04: execution context

> Execution and handoff packet for [#418](https://github.com/TronkIshere/Luna-Dust/issues/418). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 418 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#418](https://github.com/TronkIshere/Luna-Dust/issues/418) |
| Title | [P12-MARKET-04] 12.3c — Pilot the optional Solana test LD bridge |
| Key | `P12-MARKET-04` |
| Phase | P12 — ? ([plan](../phases/)) |
| Workstream | P12.3c optional test LD bridge |
| Type | integration |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-01 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Tests the optional Solana wallet connection to the existing game-account market.
- **Expected result:** Exercise a wallet-linked account and a wallet-free account in the same in-game materials market, with optional deposits and withdrawals restricted to a separate Solana test environment.
- **Contribution to the phase:** Lets invited testers fund and withdraw an in-game market balance on a separate test mint.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P12:** Items, Minerals and Crafting.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-12-01); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

**Integration contract:** this issue combines the outputs of . Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 418 --json state,title` and `gh api repos/{owner}/{repo}/issues/418/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/418-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/418-p12-market-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 418 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-MARKET-04] …" --body "Closes #418 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0418.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The pilot is opt-in and limited to invited accounts with linked test wallets. Ordinary game trading stays available to accounts without wallets. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | A finalized wallet-signed transfer with the exact test mint, amount, owner, custody account and unique memo credits the same in-game ledger once. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Withdrawal holds the balance, stores the signed transaction before broadcast, and refunds only after definitive failure or expiry. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Reconcile the reserve against player balances, pending withdrawals and market fees. Block new transfers during shortfalls. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Validate the wallet-free counterparty locally, then run a funded, isolated Solana devnet test and attach the finalized signatures. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** The pilot is opt-in and limited to invited accounts with linked test wallets. Ordinary game trading stays available to accounts without wallets. · A finalized wallet-signed transfer with the exact test mint, amount, owner, custody account and unique memo credits the same in-game ledger once. · Validate the wallet-free counterparty locally, then run a funded, isolated Solana devnet test and attach the finalized signatures.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-12-01
- **Branch:** `codex/p12-market-devnet` based on #417.
- **PR:** [#419](https://github.com/TronkIshere/Luna-Dust/pull/419)
- **Last verified commit:** `e4fce55b`
- **Merged commit:** —
- **Work completed:** Added the invited-wallet pilot, wallet signing page, one-time finalized deposits, held withdrawals, durable broadcast, refunds and reserve reconciliation. The isolated market pilot starts with the P9 weapon bridge disabled.
- **Files changed:** The market bridge, wallet page and script, Solana adapter, P9 bridge condition, automated tests and devnet evidence.
- **Tests run and results:** The latest targeted `SolanaFailureTest`, `MarketDustBridgeApiTest`, and `MaterialMarketApiTest` run passed all 15 tests. The earlier funded run of `MarketDustDevnetTest` passed separately with `LUNA_MARKET_LIVE_DEVNET=true`. A Chrome and Phantom deposit of 0.25 LD finalized on devnet and credited the account once. The prior local baseline reproduced the P9 equipment test failure on unmodified #417.
- **AC status:** Local mixed-wallet sale, replay rejection, invalid signature, lost acknowledgement, failure refund and reserve shortfall checked. The funded devnet test deposited 4 LD, bought four Quartz from a wallet-free seller and withdrew 1 LD. Both token transfers are finalized. [Run and receipts](../phases/evidence/P12_3C_MARKET_LD_PILOT.md)
- **Final interfaces and contracts:** `/wallet/market.html`, `/sanctuary/market/v1/bridge`, and `/admin/market/v1/bridge/reserve`. The bridge returns an unsigned legacy transaction for an existing quote and accepts the wallet-signed bytes for that same quote.
- **Known limitations / remaining work:** The confirmed browser fixture uses Phantom and the dedicated devnet mint. PR review and stacked integration remain open.
- **Blockers:** None for the isolated devnet pilot.
- **Decisions made during execution:** Bridge defaults off, uses a dedicated six-decimal test mint and limits individual transfers to 0.01–100 LD with one pending withdrawal per account.
- **Downstream implications:** Keep this configuration separate from P9. Record the test signatures and reserve observations before expanding access.
- **Next exact action:** Review the stacked implementation and its devnet evidence.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-01 | Completed local wallet-free market and optional LD bridge integration checks. |
| 2026-12-01 | Added the wallet signing page and recorded a funded devnet deposit, game sale and withdrawal. |
| 2026-12-01 | Verified the Chrome and Phantom signing popup, finalized a 0.25 LD deposit on devnet and reconciled a single game credit. |
