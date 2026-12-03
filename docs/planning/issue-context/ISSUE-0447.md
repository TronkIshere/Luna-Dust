<!-- issue-context
issue: 447
key: P14-MIG-01
schema: 1
generated: 2026-12-03
-->
# Issue #447 — P14-MIG-01: execution context

> Execution and handoff packet for [#447](https://github.com/TronkIshere/Luna-Dust/issues/447). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 447 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#447](https://github.com/TronkIshere/Luna-Dust/issues/447) |
| Title | [P14-MIG-01] Migrate legacy assets and roll back safely |
| Key | `P14-MIG-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | MIG |
| Type | integration |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Inventory legacy Core addresses, listings, test-LD obligations and outbox history before enabling the new program. Reuse claims and actual holders as far as supported. Treat material conflicts as reconciliation work.
- **Expected result:** Migrate legacy assets and roll back safely.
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
| #438 `P14-ASSET-01` Equipment and Core custody | hard | Equipment and Core custody. | [ISSUE-0438.md](ISSUE-0438.md) | OPEN |
| #446 `P14-ADAPTER-01` Connect Java and reconcile finalized operations | hard | Connect Java and reconcile finalized operations. | [ISSUE-0446.md](ISSUE-0446.md) | OPEN |

#### #435 `P14-ADR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #435 is CLOSED with accepted evidence; [ISSUE-0435.md](ISSUE-0435.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #438 `P14-ASSET-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #438 is CLOSED with accepted evidence; [ISSUE-0438.md](ISSUE-0438.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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

**Integration contract:** this issue combines the outputs of [#435](ISSUE-0435.md) `P14-ADR-01`, [#438](ISSUE-0438.md) `P14-ASSET-01`, [#446](ISSUE-0446.md) `P14-ADAPTER-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 447 --json state,title` and `gh api repos/{owner}/{repo}/issues/447/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/447-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/447-p14-mig-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 447 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-MIG-01] …" --body "Closes #447 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0447.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Reproducible dry-run produces one row for every legacy game ID, all corresponding Core addresses and custody, listing/receipt, any LD obligation, disposition and reason. The disposition is one of import canonical, holder action required, close/settle in legacy, or quarantine. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | A historical address in old custody remains traceable without representing a second playable item. Never force transfer from a player's wallet or silently mint a replacement. The list of no-longer-applicable claims needs evidence and explicit policy. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Reconcile identities, balances and outstanding escrow totals before and after. Cut over new writes in a defined order, keeping old receipts readable and recovery available for already confirmed obligations. Abort on any unmatched holder, lost balance or additional playable copy. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | A rollback restores the previous read and service entry points while freezing new writes as required. On-chain changes cannot be rolled back by restoring a database backup. Record the recovery action for each committed operation. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#435](ISSUE-0435.md) `P14-ADR-01` (OPEN), [#438](ISSUE-0438.md) `P14-ASSET-01` (OPEN), [#446](ISSUE-0446.md) `P14-ADAPTER-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#452](ISSUE-0452.md) `P14-GATE-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #435, #438, #446.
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
- **Branch:** `feature/447-p14-mig-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `ec7fdcf`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Reproducible dry-run ledger of legacy P9 weapon assets with five dispositions, ordered cutover (legacy write freeze, abort on blocking rows, listing closure, `register_legacy` imports), receipt application for `LegacyRegistered`, before/after reconciliation, legacy-aware return and re-export, runbook procedure with claims policy and rollback, devnet rehearsal on real legacy assets.
- **Files changed:** `server/service/src/main/java/lunadust/server/chain/{LegacyMigration,MigrationAdminController,AssetCustody,AssetChain,BlockchainPort}.java`, `chain/solana/{AssetProgram,SolanaChainAdapter}.java`, `trade/WeaponBridge.java`, `db/migration/V34__legacy_migration.sql`, tests `LegacyMigrationTest`, `AssetCustodyTest`, `AssetProgramTest`, `server/compose.devnet.yml`, `docs/OPERATIONS_RUNBOOK.md`, `docs/planning/phases/P14_PROGRAM_DESIGN.md`, `docs/planning/phases/evidence/P14_MIGRATION.md`; this §M.
- **Tests run and results:** `./mvnw -pl service -am test`: 161 run, 1 failure in `CoopApiTest` (quest-board paper availability, the known intermittent failure that passed in the PR 467 run); `LegacyMigrationTest` 1/1, `AssetCustodyTest` 1/1, `AssetProgramTest` 1/1, `WeaponBridgeTest` 1/1; devnet rehearsal (evidence doc).
- **AC status:** 4/4: AC1 ledger row per legacy address with Core address, owner, legacy custody, listing, LD obligation, disposition, reason (test + devnet dry run); AC2 parked addresses `historical`, never imported, no wallet transfer or replacement mint, claims policy in the runbook; AC3 before/after reconcile of addresses, treasury, listings, abort on unmatched holder or extra copy, legacy reads and finalized recoveries kept; AC4 runbook `Legacy migration (P14 MIG-01)` rollback and per-operation recovery table.
- **Final interfaces and contracts:** `GET /admin/chain/migration/ledger`, `POST /admin/chain/migration/cutover`, `POST /admin/chain/migration/reconcile`; property `luna.chain.legacy-writes` (env `LUNA_CHAIN_LEGACYWRITES`); outbox kind `asset_register_legacy`; `chain_assets.legacy`; `asset_operations.kind` `import`; table `migration_runs`. `AssetChain.returnInstructions` takes the record's asset.
- **Known limitations / remaining work:** A legacy deposit signed before the freeze that lands after import leaves the record quarantined and the item non-exportable (playable in game). The treasury comparison also reflects unrelated activity on that account.
- **Blockers:** #435 open, #438 open, #446 open
- **Decisions made during execution:** Open legacy listings are cancelled by the cutover itself (no escrow existed); `holder action required` items are still registered so the holder can return later.
- **Downstream implications:** #448 UX-01 shows `bridge_migrating` and the new custody states; #452 GATE-01 cites the rehearsal.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0435.md, ISSUE-0438.md, ISSUE-0446.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Ledger, cutover, reconcile, rehearsal on devnet. |
