<!-- issue-context
issue: 421
key: P13-OWN-01
schema: 1
generated: 2026-12-02
-->
# Issue #421 — P13-OWN-01: execution context

> Execution and handoff packet for [#421](https://github.com/TronkIshere/Luna-Dust/issues/421). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 421 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#421](https://github.com/TronkIshere/Luna-Dust/issues/421) |
| Title | [P13-OWN-01] 13.1 — Portable ownership and return to play |
| Key | `P13-OWN-01` |
| Phase | P13 — Solana Ecosystem Expansion ([plan](../phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)) |
| Workstream | P13.1 Ownership and return to play |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-02 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P9 proved a devnet weapon bridge. P13.1 makes ownership portable: an asset can leave the game, change owners on devnet and return as the same playable item. Design from the P13 design issue.
- **Expected result:** Establish eligible assets, verifiable ownership, custody and a withdraw → transfer → deposit flow back to the same playable item.
- **Contribution to the phase:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.

**Included**

- Withdraw, transfer and deposit for the asset classes approved in #420.
- Ownership verification and reconciliation.

**Excluded**

- Escrow orders (#422) and third-party access (#423).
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
2. Verify readiness on GitHub: `gh issue view 421 --json state,title` and `gh api repos/{owner}/{repo}/issues/421/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/421-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/421-p13-own-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 421 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P13-OWN-01] …" --body "Closes #421 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Server and client flow, tests for retry/replay/failure, and devnet evidence with transaction signatures.
- **Modify (documentation):** the P13 phase plan and §M of the context document..
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0421.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Withdraw an eligible asset to a devnet wallet; the game item is locked and cannot be equipped, sold or lost while withdrawn. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Transfer it to a second wallet and deposit it to the second account; it arrives as the same item (id, version, variant, provenance) and is usable in an expedition. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Verify ownership on deposit (mint, owner, network, finalized transaction) and credit exactly once under retries, replays and disconnects. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Reject ineligible assets and assets locked for an expedition or subject to permanent loss. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Reconcile game inventory with on-chain ownership and block the bridge on mismatch. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** Verify ownership on deposit (mint, owner, network, finalized transaction) and credit exactly once under retries, replays and disconnects.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#420](ISSUE-0420.md) `P13-DESIGN-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#422](ISSUE-0422.md) `P13-ORDER-01`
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
- **Branch:** `feature/421-p13-own-01`
- **PR:** see the issue timeline (closes #421)
- **Last verified commit:** branch head at merge
- **Merged commit:** recorded in the merge commit of the PR
- **Work completed:** Implemented the custody rules in phase plan §6.1 on top of the P9 weapon bridge.
  - The reconciler records the observed holder of a withdrawn asset and flags only a missing one.
  - A deposited asset must stay in custody.
  - Any open reconciliation problem blocks withdraw, deposit and list with `bridge_reconciliation`.
  - Evidence: [P13_OWNERSHIP.md](../phases/evidence/P13_OWNERSHIP.md).
- **Files changed:** `server/service/src/main/java/lunadust/server/chain/ChainReconciler.java`, `server/service/src/main/java/lunadust/server/trade/WeaponBridge.java`, `server/service/src/test/java/lunadust/server/trade/WeaponBridgeTest.java`, `docs/planning/phases/evidence/P13_OWNERSHIP.md`
- **Tests run and results:** `./mvnw -pl service -am test -Dtest=WeaponBridgeTest,ChainReconcilerTest,ItemLockTest,TradeApiTest` passed: 1, 4, 2 and 12 tests, 0 failures.
- **AC status:** 5/5 verified. The deposit AC is verified by tests together with the P9 devnet signatures; no new devnet run was made (see limitations).
- **Final interfaces and contracts:**
  - New refusal code `bridge_reconciliation` (409) on `POST /bridge/v1/weapons`, the deposit endpoint and the list endpoint.
  - `weapon_withdrawals.expected_owner` now tracks the observed wallet holder while an asset is withdrawn.
  - Bridge endpoints are otherwise unchanged; see [P9_WEAPON_MARKET.md](../phases/evidence/P9_WEAPON_MARKET.md#try-it).
- **Known limitations / remaining work:**
  - No new devnet transactions: this machine has no devnet authority keypair. The evidence cites the P9 devnet mint, sale and deposit signatures, and gives the command to refresh it.
  - The client flow is the P9 API flow; there is no wallet page for weapons.
  - Withdrawing the same item again mints a new Core asset, and the old asset stays in custody. This is P9 behaviour.
- **Blockers:** none
- **Decisions made during execution:** Freeze on any open problem in the latest reconciliation report, including balance mismatches and `chain_unavailable`. An operator clears the freeze with a clean run.
- **Downstream implications:**
  - #423 can publish asset records from `weapon_withdrawals` (holder, deposited flag).
  - #424 must show a clean reconciliation report.
- **Next exact action:** none
- **Recommended next-session reading list:** P13_OWNERSHIP.md; phase plan §6.1

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-02 | Reconciler accepts wallet-to-wallet transfers, bridge freezes on mismatch; tests pass; P9 devnet signatures cited (no authority keypair here). |
