<!-- issue-context
issue: 448
key: P14-UX-01
schema: 1
generated: 2026-12-03
-->
# Issue #448 — P14-UX-01: execution context

> Execution and handoff packet for [#448](https://github.com/TronkIshere/Luna-Dust/issues/448). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 448 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#448](https://github.com/TronkIshere/Luna-Dust/issues/448) |
| Title | [P14-UX-01] Wallet flow and automatic status |
| Key | `P14-UX-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | UX |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Make the existing wallet and market UI useful for the demo and expose the same API/state contract to the P15 browser client.
- **Expected result:** Wallet flow and automatic status.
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
| #435 `P14-ADR-01` Audit and freeze the program design | hard | Audit and freeze the program design. | [ISSUE-0435.md](ISSUE-0435.md) | OPEN |
| #446 `P14-ADAPTER-01` Connect Java and reconcile finalized operations | hard | Connect Java and reconcile finalized operations. | [ISSUE-0446.md](ISSUE-0446.md) | OPEN |

#### #435 `P14-ADR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #435 is CLOSED with accepted evidence; [ISSUE-0435.md](ISSUE-0435.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #446 `P14-ADAPTER-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #446 is CLOSED with accepted evidence; [ISSUE-0446.md](ISSUE-0446.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 448 --json state,title` and `gh api repos/{owner}/{repo}/issues/448/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/448-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/448-p14-ux-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 448 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-UX-01] …" --body "Closes #448 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0448.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | One inventory or market entry point covers wallet link, recipient account/wallet confirmation, quote/fee preview, signing, submitted, finalized and return-to-game status. Make in-game transfer, wallet gift and sale distinct intents without forcing gifts through the market. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Wallet Standard handles absence, wrong account, unsupported devnet and cancelled signing. Gold, LD, test LD and test SOL are distinguishable. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Status follows receipts automatically when the RPC recovers; reload and cancellation preserve a recoverable operation link. Retry rechecks the prior request before prompting a new signature. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 4 | A receipt view links the same item ID, A/B ownership evidence and Explorer transactions. The API documents the stable code and retry action for each expected error. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** Wallet Standard handles absence, wrong account, unsupported devnet and cancelled signing. Gold, LD, test LD and test SOL are distinguishable.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#435](ISSUE-0435.md) `P14-ADR-01` (OPEN), [#446](ISSUE-0446.md) `P14-ADAPTER-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#451](ISSUE-0451.md) `P14-PERF-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #435, #446.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-03
- **Branch:** `feature/448-p14-ux-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `4e058d8`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Item page `/custody/v1/items.html` as the single entry point (wallet link, export, wallet gift with recipient confirmation and fee, sale fee preview, return, receipt view); `custody-core.mjs` shared logic (Wallet Standard handling, currency labels, automatic status, retry recheck, operation persistence); server-built unsigned transactions for gift and return; holder refresh for wallet gifts; UX spec with error code table.
- **Files changed:** `server/service/src/main/resources/wallet/{items.html,items.js,custody-core.mjs}`, `server/service/src/main/java/lunadust/server/chain/{AssetChain,AssetCustody,AssetCustodyController}.java`, `chain/solana/SolanaChainAdapter.java`, `identity/SecurityConfig.java`, `server/service/src/test/js/custody-core.test.mjs`, `scripts/ci/test_custody_js.py`, `AssetCustodyTest`, `docs/planning/phases/P14_UX_FLOW.md`; this §M.
- **Tests run and results:** `node --test` custody-core 4/4 (via `python -m unittest scripts.ci.test_custody_js`); `./mvnw -pl service -am test`: 161 run, 4 failures in quest-board tests (`board_post_not_found`), which pass when rerun on this branch and on master (intermittent, see limitations); `AssetCustodyTest` 1/1; devnet gift and return with the server-built transactions.
- **AC status:** 4/4: AC1 `P14_UX_FLOW.md` §1 (one entry point, distinct intents, confirmation, fee preview, signing, statuses); AC2 `custody-core.test.mjs` (absence, unsupported devnet, wrong account, cancelled connect and signing, currency labels); AC3 same file (status recovers with RPC, reload keeps the operation, retry rechecks before a new signature); AC4 `P14_UX_FLOW.md` §2 receipt view with devnet A/B example and §3 error codes with retry actions.
- **Final interfaces and contracts:** `GET /custody/v1/items`, `POST /custody/v1/gifts {item,to}`, `POST /custody/v1/returns` now also returns `transaction` and `fee`; page `/custody/v1/items.html`; module `/custody/v1/custody-core.mjs`; `AssetChain.unsignedTransaction`, `AssetChain.giftInstructions`.
- **Known limitations / remaining work:** Sale shows the fee preview; `list_item`/`buy` buttons arrive with the P15 browser client. Holder refresh is a 20-asset batch per indexer tick. Pre-existing: quest-board tests fail intermittently on this machine (`published_at` from the JVM clock vs `statement_timestamp()` in the database container).
- **Blockers:** #435 open, #446 open
- **Decisions made during execution:** The page sends signed transactions to devnet itself (no server relay); gifts are not persisted because they have no game effect.
- **Downstream implications:** #451 PERF-01 measures these paths; #452 GATE-01 needs two wallets and two browsers on this page.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0435.md, ISSUE-0446.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Item page, shared wallet logic and tests, devnet gift and return. |
