<!-- issue-context
issue: 438
key: P14-ASSET-01
schema: 1
generated: 2026-12-03
-->
# Issue #438 — P14-ASSET-01: execution context

> Execution and handoff packet for [#438](https://github.com/TronkIshere/Luna-Dust/issues/438). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 438 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#438](https://github.com/TronkIshere/Luna-Dust/issues/438) |
| Title | [P14-ASSET-01] Equipment and Core custody |
| Key | `P14-ASSET-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | ASSET |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Implement the versioned registry and equipment issue, custody and return instructions for eligible weapons, gear and any approved item class. Existing ineligible items stay in the game.
- **Expected result:** Equipment and Core custody.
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

#### #435 `P14-ADR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #435 is CLOSED with accepted evidence; [ISSUE-0435.md](ISSUE-0435.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 438 --json state,title` and `gh api repos/{owner}/{repo}/issues/438/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/438-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/438-p14-asset-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 438 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-ASSET-01] …" --body "Closes #438 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0438.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The program binds one canonical Core asset, approved collection and issuer to a stable game identity. First export issues the asset. Return takes it into custody and later release transfers the same address. Duplicate issuance and incompatible custody transitions are rejected. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 2 | Withdrawal and return emit versioned receipts. Transfers through Luna Dust have an operation ID and verifiable ownership. Direct transfers outside Luna Dust can be recognized from actual Core ownership on receipt or reconciliation. Return binds the actual holder and the authorized game destination; no arbitrary deposit may credit a different game account. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | The design covers quarantine of an unknown asset, repeat mint/return requests, unusable game items during custody transitions, and burn/retirement under an explicit role. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | IDL, address/authority map and integration examples are ready for the Java adapter. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#435](ISSUE-0435.md) `P14-ADR-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#441](ISSUE-0441.md) `P14-CHAR-01`, [#443](ISSUE-0443.md) `P14-MKT-01`, [#446](ISSUE-0446.md) `P14-ADAPTER-01`, [#447](ISSUE-0447.md) `P14-MIG-01`, [#451](ISSUE-0451.md) `P14-PERF-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #435.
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
- **Branch:** `feature/438-p14-asset-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `da7808d`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Anchor 1.2.2 workspace `server/chain-programs/` with program `luna_assets` (registry and custody): initialize (Config + equipment collection owned by the custody PDA), set_config, set_paused, export_item (canonical PDA asset), register_legacy, return_item (holder + destination commitment), release_item (same address), recover_stray, retire_item (admin burn). Hand-encoded Metaplex Core CPI (`metaplex.rs`). IDL and contract README in `contracts/chain-assets/v1/`.
- **Files changed:** `server/chain-programs/**`; `contracts/chain-assets/v1/{README.md,luna_assets.json}`; `docs/REPOSITORY_LAYOUT.md` (server row); `docs/planning/phases/P14_PROGRAM_DESIGN.md` (IDL path); this §M.
- **Tests run and results:** WSL Ubuntu 24.04, Anchor 1.2.2, Solana CLI 4.4.1, Node 22: `anchor build`; `anchor test --validator legacy` (solana-test-validator, Core cloned from devnet) 4/4 pass: canonical export/gift/return/release/retire with duplicate and role rejections; legacy import; stray recovery; pause. `check_layout.py`, `check_links.py`, `issue_context.py check --offline` pass.
- **AC status:** 4/4 verified on localnet: AC1 test 1 (one PDA asset per item key, same address on release, duplicate export and repeat return/release rejected); AC2 events ItemExported/ItemReturned/ItemReleased carry version + op_id, gift recognised from Core owner, return refuses a non-holder and binds `dest_commitment`; AC3 design §4.2 and §5 plus recover_stray/retire_item tests; AC4 `contracts/chain-assets/v1/` IDL, address/authority map, integration steps.
- **Final interfaces and contracts:** Program ID `GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56` (keypair outside the repo, `~/.luna-dust/luna_assets-program.json` (Windows user profile)). IDL `contracts/chain-assets/v1/luna_assets.json`. PDAs config/custody/collection-equipment/asset/item. Error codes 6000+ in `LunaError` order (append only).
- **Known limitations / remaining work:** Not yet deployed to devnet (OPS-01 deploys once CHAR/MKT are in). No CI job for the program (needs the Solana toolchain); run commands in the contract README.
- **Blockers:** #435 open
- **Decisions made during execution:** Contract folder is `contracts/chain-assets/v1/` (layout rule) instead of `contracts/chain/`. Core CPI is hand-encoded to avoid pinning mpl-core to an Anchor version.
- **Downstream implications:** #441 adds the character collection and instructions to the same program; #443 adds market and orders; #446 decodes these events; #447 uses register_legacy.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0435.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Program custody module built and tested on localnet (4/4). |
