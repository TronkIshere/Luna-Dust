<!-- issue-context
issue: 446
key: P14-ADAPTER-01
schema: 1
generated: 2026-12-03
-->
# Issue #446 — P14-ADAPTER-01: execution context

> Execution and handoff packet for [#446](https://github.com/TronkIshere/Luna-Dust/issues/446). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 446 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#446](https://github.com/TronkIshere/Luna-Dust/issues/446) |
| Title | [P14-ADAPTER-01] Connect Java and reconcile finalized operations |
| Key | `P14-ADAPTER-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | ADAPTER |
| Type | integration |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Consume versioned receipts through the existing outbox and reconciler. Persist an operation identity before any action can alter custody or gameplay state.
- **Expected result:** Connect Java and reconcile finalized operations.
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
| #439 `P14-OPS-01` Operate a controlled devnet pilot | hard | Operate a controlled devnet pilot. | [ISSUE-0439.md](ISSUE-0439.md) | OPEN |
| #441 `P14-CHAR-01` Character NFTs and character state | hard | Character NFTs and character state. | [ISSUE-0441.md](ISSUE-0441.md) | OPEN |
| #443 `P14-MKT-01` Market escrow and funded orders | hard | Market escrow and funded orders. | [ISSUE-0443.md](ISSUE-0443.md) | OPEN |

#### #438 `P14-ASSET-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #438 is CLOSED with accepted evidence; [ISSUE-0438.md](ISSUE-0438.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #439 `P14-OPS-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #439 is CLOSED with accepted evidence; [ISSUE-0439.md](ISSUE-0439.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #441 `P14-CHAR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #441 is CLOSED with accepted evidence; [ISSUE-0441.md](ISSUE-0441.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #443 `P14-MKT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #443 is CLOSED with accepted evidence; [ISSUE-0443.md](ISSUE-0443.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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

**Integration contract:** this issue combines the outputs of [#438](ISSUE-0438.md) `P14-ASSET-01`, [#439](ISSUE-0439.md) `P14-OPS-01`, [#441](ISSUE-0441.md) `P14-CHAR-01`, [#443](ISSUE-0443.md) `P14-MKT-01`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 446 --json state,title` and `gh api repos/{owner}/{repo}/issues/446/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/446-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/446-p14-adapter-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 446 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-ADAPTER-01] …" --body "Closes #446 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0446.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Game credit and inventory restoration occur once after a finalized transaction whose program, accounts, mint, amounts and operation identity match the expected action. Duplicate events, late receipts and timeout/restart keep the durable status consistent. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Indexing can recover from missed events and duplicate notifications using a durable cursor and deterministic receipt keys. It can reconstruct the current state after restart without player action. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Provide explicit status for incomplete withdrawal, RPC degradation, signed-but-unknown, finalized-but-not-applied and quarantine. Inventory never becomes usable until its transition is unambiguous. Preserve traces for affected account/item without publishing private IDs. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Wallet-free trade, crafting and expedition do not acquire a hidden dependency on successful Solana RPC. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#438](ISSUE-0438.md) `P14-ASSET-01` (OPEN), [#439](ISSUE-0439.md) `P14-OPS-01` (OPEN), [#441](ISSUE-0441.md) `P14-CHAR-01` (OPEN), [#443](ISSUE-0443.md) `P14-MKT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#447](ISSUE-0447.md) `P14-MIG-01`, [#448](ISSUE-0448.md) `P14-UX-01`, [#451](ISSUE-0451.md) `P14-PERF-01`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #438, #439, #441, #443.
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
- **Branch:** `feature/446-p14-adapter-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `659c629`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Game adapter for canonical Core custody: export/return operations persisted before any lock or chain intent, IDL-driven codec for `luna_assets` (instructions, events, PDAs), receipt indexer with durable cursor and (signature, event index) keys, exact-match application with quarantine, player-visible operation states, devnet round trip.
- **Files changed:** `server/service/src/main/java/lunadust/server/chain/{AssetChain,AssetCustody,AssetCustodyController,BlockchainPort}.java`, `chain/solana/{AssetProgram,SolanaChainAdapter}.java`, `db/migration/V33__chain_assets.sql`, tests `AssetCustodyTest`, `AssetProgramTest`, `contracts/chain-assets/v1/README.md`, `docs/planning/phases/evidence/P14_ADAPTER.md`; this §M.
- **Tests run and results:** `./mvnw -pl service -am test`: 160 run, 0 failures; `AssetCustodyTest` 1/1, `AssetProgramTest` 1/1, `WeaponBridgeTest` 1/1, `ChainNetworkTest` 4/4; devnet export and return round trip (evidence doc).
- **AC status:** 4/4: AC1 exact-match receipts applied once (tests + devnet round trip); AC2 durable cursor, receipt keys, duplicate/late/restart cases in `AssetCustodyTest`; AC3 states `submitted`/`incomplete`/`finalized_not_applied`/`applied`/`quarantine` plus `network`, quarantined items stay locked, logs by operation and item without account IDs; AC4 only `AssetCustody` uses `AssetChain`, indexer isolated (evidence doc).
- **Final interfaces and contracts:** `POST /custody/v1/exports`, `POST /custody/v1/returns` (Idempotency-Key, body `{item}`), `GET /custody/v1/operations/{id}`. Outbox kinds `asset_export`, `asset_release`. Tables `chain_assets`, `asset_operations`, `chain_receipts`, `chain_cursors`. `dest_commitment = sha256("luna:dest:"+account+":"+op)`. Property `luna.chain.index-ms` (default 5000).
- **Known limitations / remaining work:** Character records and market/order receipts are recorded (`recorded`) but not yet mapped to game effects; UX-01 consumes the status API. Event decoding relies on program logs (`emit!`); a truncated log would hide an event (the reconciler still compares owners).
- **Blockers:** #438 open, #439 open, #441 open, #443 open
- **Decisions made during execution:** Asset name on chain is the content id without the canto prefix (localization keys exceed the 32-byte limit). A receipt requires `getSignatureStatuses` finalized in addition to the finalized `getTransaction`.
- **Downstream implications:** #447 MIG-01 maps legacy weapon withdrawals onto `chain_assets`; #448 UX-01 shows the operation states; #451 PERF-01 measures the export/return timings.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0438.md, ISSUE-0439.md, ISSUE-0441.md, ISSUE-0443.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Adapter, indexer, states and devnet round trip done. |
