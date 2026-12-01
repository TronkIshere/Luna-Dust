<!-- issue-context
issue: 414
key: P12-MARKET-02
schema: 1
generated: 2026-12-01
-->
# Issue #414 — P12-MARKET-02: execution context

> Execution and handoff packet for [#414](https://github.com/TronkIshere/Luna-Dust/issues/414). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 414 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#414](https://github.com/TronkIshere/Luna-Dust/issues/414) |
| Title | [P12-MARKET-02] 12.3a — Implement wallet-free Sanctuary material trading |
| Key | `P12-MARKET-02` |
| Phase | P12 — ? ([plan](../phases/)) |
| Workstream | P12.3a Sanctuary materials market |
| Type | integration |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-01 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner confirmed fixed prices, whole-lot purchases and 24-hour expiry, and requested a two-account wallet-free trial. This slice is based on Forge runtime #411 and the market design in #412 and #413.
- **Expected result:** Open the materials market from a stall beside the Sanctuary smithy and settle whole lots using existing game-account Luna Dust. Run the trial with two accounts without wallet links and an isolated test balance.
- **Contribution to the phase:** Makes P12 materials and eligible supplies tradeable through the game-account Luna Dust ledger.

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
2. Verify readiness on GitHub: `gh issue view 414 --json state,title` and `gh api repos/{owner}/{repo}/issues/414/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/414-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/414-p12-market-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 414 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-MARKET-02] …" --body "Closes #414 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0414.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Open the stall by walking into range and pressing E. Browse, post, buy, cancel and review receipts from the game. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Hold the full quantity for exactly 24 hours or until sale/cancellation. Return the held quantity once on expiry or cancellation. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Debit the buyer and credit the seller, fee fund and burn sink atomically. Replays and concurrent buyers cannot move items or LD twice. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Buy 4 Quartz for 2 LD with two wallet-free accounts and verify buyer stock, seller receipt and ledger reconciliation. Confirm market acquisition of a crafted supply and keep the slice opt-in for testing. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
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
- **Branch:** `codex/p12-market-runtime` based on Forge runtime #411.
- **PR:** [#415](https://github.com/TronkIshere/Luna-Dust/pull/415)
- **Last verified commit:** `2c47b27b`
- **Merged commit:** —
- **Work completed:** Added the market stall beside the forge and the browse, list, confirm purchase, cancel and receipts flows. The server holds fixed-price whole lots for up to 24 hours and writes the sale and all four ledger entries atomically.
- **Files changed:** Sanctuary client, market service and migration, Ledger and Forge custody, and integration and UI tests.
- **Tests run and results:** `./server/mvnw.cmd -B -ntp -f server/pom.xml -pl service -am "-Dtest=MaterialMarketApiTest,LedgerTest,MigrationTest,ForgeApiTest,TradeApiTest,SettlementTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` passed all 35 tests. Godot passed shared Sanctuary, the forge, Sanctuary screen, i18n and Quest Board. A headful Godot run exercised the buy button and confirmation on an isolated Spring/PostgreSQL server.
- **AC status:** Local trial confirmed no wallet links. Bình listed four Quartz for 2 LD and left Sanctuary. An bought the lot and the four Quartz appeared in An's forge stock. The seller received 1.90 LD and the burn and fee each received 0.05 LD. Cancel, expiry, double purchase, crafted supply delivery and ledger reconciliation passed.
- **Final interfaces and contracts:** Authenticated `/sanctuary/market/v1` with idempotent listing, buy and cancel. The balance and receipts retain all decimal places in the market. Legacy whole-LD rules continue to use whole-unit deltas against the same ledger.
- **Known limitations / remaining work:** The opt-in trial uses seeded ore and LD. Per-lot provenance, the daily allocation and telemetry belong to P12.3b. The optional wallet bridge belongs to P12.3c.
- **Blockers:** The runtime PR stacks on Forge runtime #411.
- **Decisions made during execution:** Added exact decimal LD amounts without scaling past ledger values. The market takes whole lots with immutable quotes and remains off by default through `luna.market.enabled`.
- **Downstream implications:** Replace the conservative cooldown on aggregated ore with per-lot eligibility and retain reservation and settlement invariants.
- **Next exact action:** Review the runtime PR and validate the P12.3b provenance design against the inventory journal.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-01 | The owner approved whole lots, fixed prices and 24-hour expiry. Completed the two-account local game trial. |
