<!-- issue-context
issue: 412
key: P12-MARKET-01
schema: 1
generated: 2026-12-01
-->
# Issue #412 — P12-MARKET-01: execution context

> Execution and handoff packet for [#412](https://github.com/TronkIshere/Luna-Dust/issues/412). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 412 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#412](https://github.com/TronkIshere/Luna-Dust/issues/412) |
| Title | [P12-MARKET-01] Design the Sanctuary Luna Dust materials market |
| Key | `P12-MARKET-01` |
| Phase | P12 — ? ([plan](../phases/)) |
| Workstream | P12.3 Sanctuary materials market |
| Type | content |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-01 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner approved the P12.2 weapon catalogue and asked for the P12.3 materials and supplies market to support players with and without wallets. [P12.2 design](https://github.com/TronkIshere/Luna-Dust/pull/410) and [forge runtime](https://github.com/TronkIshere/Luna-Dust/pull/411) are the sources for eligibility and costs.
- **Expected result:** Design one Sanctuary market priced in in-game Luna Dust. Document what can be sold, how a wallet-free account earns, buys and sells, how price and fees settle, and where optional Solana devnet verification fits. Keep the first deliverable at design level.
- **Contribution to the phase:** Defines how P12 materials and supplies circulate in the Sanctuary economy.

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

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 412 --json state,title` and `gh api repos/{owner}/{repo}/issues/412/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/412-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/412-p12-market-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 412 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-MARKET-01] …" --body "Closes #412 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0412.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Define Browse, Sell and activity flows with the same eligibility and price for both account types. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Preserve P12.2 material tiers, sale whitelist, 5% seller fee and devnet restrictions. Define exact integer fee accounting and production gating. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Specify custody, immutable sale receipts, retries, concurrent buyers, cancel/expiry, fulfilment and economic metrics. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Document a wallet-free buyer-to-seller scenario and a separate opt-in Solana devnet reconciliation scenario, including supply separation and test criteria. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- **Tests/measurements named by the AC:** Document a wallet-free buyer-to-seller scenario and a separate opt-in Solana devnet reconciliation scenario, including supply separation and test criteria.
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
- **Branch:** `codex/p12-market-design`
- **PR:** [#413](https://github.com/TronkIshere/Luna-Dust/pull/413)
- **Last verified commit:** `d012e07`
- **Merged commit:** —
- **Work completed:** Drafted a shared Luna Dust market with wallet-free account settlement, P12.2 eligibility, fee accounting, custody, audit and devnet wallet reconciliation.
- **Files changed:** [P12.3 market design](../phases/P12_3_SANCTUARY_MATERIALS_MARKET.md) and this issue context.
- **Tests run and results:** Documentation link check and issue-context check. The example fee split and whitelist were checked against the P12.2 baseline.
- **AC status:** Four design criteria addressed in the draft, pending owner review. The end-to-end scenarios are implementation acceptance criteria.
- **Final interfaces and contracts:** The draft defines posting, quoting, purchasing, cancel/expiry, receipts and custody. API contract and migration remain implementation work.
- **Known limitations / remaining work:** Exact fixed-point LD migration, devnet seed budget, demand measurement and optional wallet-bridge policy need approval before implementation.
- **Blockers:** none
- **Decisions made during execution:** Proposed fixed-price whole lots, 24-hour listing expiry and a 0.01 LD price increment. Record the 2.5% sink separately from any future token burn.
- **Downstream implications:** Implement against the merged P12.2 forge custody model. Stage devnet reconciliation after the wallet-free market passes.
- **Next exact action:** Review the design proposals in #412, then create the implementation work with the accepted custody and fee rules.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-01 | Started P12.3 design following approval of the P12.2 weapon catalogue. |
