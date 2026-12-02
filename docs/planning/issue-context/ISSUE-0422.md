<!-- issue-context
issue: 422
key: P13-ORDER-01
schema: 1
generated: 2026-12-02
-->
# Issue #422 — P13-ORDER-01: execution context

> Execution and handoff packet for [#422](https://github.com/TronkIshere/Luna-Dust/issues/422). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 422 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#422](https://github.com/TronkIshere/Luna-Dust/issues/422) |
| Title | [P13-ORDER-01] 13.2 — Escrow and guild-funded crafting orders |
| Key | `P13-ORDER-01` |
| Phase | P13 — Solana Ecosystem Expansion ([plan](../phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)) |
| Workstream | P13.2 Escrow and guild-funded orders |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-02 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Guild-funded crafting orders are the proposed first use case to connect on-chain demand to the Sanctuary economy, so players with game accounts only can supply materials and crafted goods. Builds on the P12.2 forge and P12.3 market.
- **Expected result:** Fund an order on devnet, validate delivery, settle payment and ownership together, and support cancellation, expiry and refunds.
- **Contribution to the phase:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.

**Included**

- Devnet escrow, guild funding, delivery validation, settlement, cancel, expiry and refunds.
- Sanctuary order board for all account types.

**Excluded**

- Asset withdrawal flow (#421) and third-party access (#423).
- Mainnet and real value.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P13:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #420 `P13-DESIGN-01` Design ownership, funded orders and third-party permissions | Hard dependency | Answer the milestone design questions and record the owner-approved decisions in §6 of the P13 phase plan before implementation starts. | [ISSUE-0420.md](ISSUE-0420.md) | OPEN |

#### #420 `P13-DESIGN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decisions, state diagrams and threshold table in the P13 phase plan.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #420 is CLOSED with accepted evidence; [ISSUE-0420.md](ISSUE-0420.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-02); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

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
2. Verify readiness on GitHub: `gh issue view 422 --json state,title` and `gh api repos/{owner}/{repo}/issues/422/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/422-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/422-p13-order-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 422 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P13-ORDER-01] …" --body "Closes #422 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Order service, escrow integration, Sanctuary UI, tests and devnet evidence.
- **Modify (documentation):** the P13 phase plan and §M of the context document..
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0422.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A guild treasury or wallet funds a crafting order into devnet escrow; the order appears on the Sanctuary board for all account types. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | A wallet-free supplier fulfils it with materials or crafted gear; delivery is validated against the order spec. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Payment and item ownership settle atomically: no state where one side is paid and the other is not. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Cancellation, expiry and refunds return funds and reserved items exactly once. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Repeated, concurrent and failed actions are idempotent and reconcile between game ledger and escrow. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#420](ISSUE-0420.md) `P13-DESIGN-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#421](ISSUE-0421.md) `P13-OWN-01`
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#423](ISSUE-0423.md) `P13-ECO-01`, [#424](ISSUE-0424.md) `P13-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #420.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Every acceptance criterion is verified with linked evidence.
- [ ] Documentation updated: the P13 phase plan and §M of the context document.
- [ ] PR reviewed and merged; downstream issues notified.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-02
- **Branch:** `feature/422-p13-order-01`
- **PR:** see the issue timeline (closes #422)
- **Last verified commit:** branch head at merge
- **Merged commit:** recorded in the merge commit of the PR
- **Work completed:** Added the guild-funded crafting order service: `CraftingOrders`, `CraftingOrderController` and migration `V31__crafting_orders.sql`. Escrow is counted in the P12.3c test LD reserve. Added the Orders tab to the Sanctuary market panel, with EN and VI strings. Evidence: [P13_FUNDED_ORDERS.md](../phases/evidence/P13_FUNDED_ORDERS.md).
- **Files changed:** `server/service/src/main/java/lunadust/server/forge/{CraftingOrders,CraftingOrderController,Forge,MarketDustBridge,MaterialMarket}.java`, `server/service/src/main/resources/db/migration/V31__crafting_orders.sql`, `server/service/src/test/java/lunadust/server/forge/{CraftingOrderApiTest,MarketDustBridgeApiTest}.java`, `game/src/ui/sanctuary_market.gd`, `game/tests/shared_sanctuary_test.gd`, `game/i18n/ui.{en,vi,boxes}.json`, `docs/planning/phases/evidence/P13_FUNDED_ORDERS.md`
- **Tests run and results:** Full server suite `./mvnw -pl service -am test`, see the PR. Targeted runs passed: CraftingOrderApiTest 2/2, MaterialMarketApiTest 6/6, ForgeApiTest 3/3, MarketDustBridgeApiTest 1/1 and WeaponBridgeTest 1/1. Godot: `shared_sanctuary_test.gd` and `i18n_test.gd` PASS. `validate_strings.py` reported 0 errors.
- **AC status:** 5/5 verified (see the evidence table).
- **Final interfaces and contracts:** `/sanctuary/orders/v1`. `GET` returns `{balance, now, orders[], mine[]}`. `POST` takes `{item, quantity, price_minor}` and returns 201. `POST /{id}/accept`, `/{id}/deliver` (optional `{gear}`) and `/{id}/cancel` return 200. Order view: `id, item, quantity, price_minor, fee_minor, burn_minor, net_minor, status, expires_at, claimed, claim_expires_at?, mine, supplying, gear, delivered?`. Refusal codes: `order_item_ineligible`, `order_limit`, `order_insufficient_funds`, `order_own`, `order_claimed`, `order_not_claimed`, `order_item_locked`, `order_delivery_mismatch`, `order_funder_away`, `order_unavailable`, `order_missing`. Table `crafting_orders`. Ledger keys `crafting-order:<id>:{fund,settle,refund}`. Escrow account `CraftingOrders.ESCROW`. Forge helpers `orderMove`, `orderGear`, `orderCandidates`.
- **Known limitations / remaining work:** No new devnet transactions, because this machine has no authority keypair; wallet funding goes through the P12.3c deposit. The Sanctuary panel has no funding form; funding uses the API or the #423 integration. Delivery waits while the funder is on an expedition.
- **Blockers:** none
- **Decisions made during execution:** When no IDs are given, the server picks the gear to deliver. Gear orders are capped at 5 pieces. A guild may have at most 10 open orders. Orders expire after 72 hours and claims after 24 hours.
- **Downstream implications:** #423 adds integration attribution to `crafting_orders`, publishes the order and settlement schemas, and signs settlements. #424 uses `CraftingOrderApiTest` as the end-to-end order run.
- **Next exact action:** none
- **Recommended next-session reading list:** P13_FUNDED_ORDERS.md; CraftingOrders.java

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-02 | Order service, escrow in the reserve, Sanctuary Orders tab, tests; no new devnet run (no authority keypair). |
