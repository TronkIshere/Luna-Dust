<!-- issue-context
issue: 452
key: P14-GATE-01
schema: 1
generated: 2026-12-03
-->
# Issue #452 — P14-GATE-01: execution context

> Execution and handoff packet for [#452](https://github.com/TronkIshere/Luna-Dust/issues/452). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 452 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#452](https://github.com/TronkIshere/Luna-Dust/issues/452) |
| Title | [P14-GATE-01] One integrated devnet qualification |
| Key | `P14-GATE-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | GATE |
| Type | gate |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Qualify the private devnet candidate as a single integrated unit. Reuse existing scenarios and recorded checks. New formal test cases live in P16.
- **Expected result:** One integrated devnet qualification.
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
| #447 `P14-MIG-01` Migrate legacy assets and roll back safely | hard | Migrate legacy assets and roll back safely. | [ISSUE-0447.md](ISSUE-0447.md) | OPEN |
| #451 `P14-PERF-01` Reduce signing, fees and waiting | hard | Reduce signing, fees and waiting. | [ISSUE-0451.md](ISSUE-0451.md) | OPEN |

#### #447 `P14-MIG-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #447 is CLOSED with accepted evidence; [ISSUE-0447.md](ISSUE-0447.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #451 `P14-PERF-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #451 is CLOSED with accepted evidence; [ISSUE-0451.md](ISSUE-0451.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 452 --json state,title` and `gh api repos/{owner}/{repo}/issues/452/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/452-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/452-p14-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
9. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 452 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-GATE-01] …" --body "Closes #452 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0452.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Saved evidence on a single build covers canonical sword export, direct gifting, return, repeat release and a seller-offline sale. Show character issue/retire, funded-order settlement or expiry, and wallet-free gameplay with healthy and degraded chain. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Reconciliation after wrong holder, duplicate delivery, one worker restart and legacy dry-run shows no duplicate asset/credit, lost item or unresolved mismatch in the tested scope. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Keep baseline SHA, program ID/IDL hash, checkout receipts, schema version, pilot recovery, migration/rollback evidence and PERF-01 before/after results together. Verify the documented result limits with two wallets and two independent browsers. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Separately record the Owner's devnet activation decision against P13. If the 14-day widening condition is not met or revised, keep evidence on the restricted candidate and state which rollout is unavailable. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#447](ISSUE-0447.md) `P14-MIG-01` (OPEN), [#451](ISSUE-0451.md) `P14-PERF-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#453](ISSUE-0453.md) `P15-WALLET-01`, [#456](ISSUE-0456.md) `P16-DEMO-01`, [#457](ISSUE-0457.md) `P16-QA-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #447, #451.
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
- **Branch:** `feature/452-p14-gate-01`
- **PR:** see the issue (squash merge into master)
- **Last verified commit:** `334f2f4`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Integrated devnet run on one build: canonical export, wallet gift, return, repeat release, seller-offline sale, character enrol and retire, funded order settlement, worker restart, duplicate delivery, legacy dry run and reconciliation. Evidence pack `P14_GATE.md` with baseline SHA, program and IDL hashes, schema version. Fixed two defects found by the run: the devnet config used one wallet for royalty and treasury, so every `buy` failed (initialize script fixed, devnet set_config applied), and the legacy ledger flagged an imported, returned item as a blocking copy (`LegacyMigration` check order, test added). Opened #472 for exports the program rejects permanently.
- **Files changed:** `docs/planning/phases/evidence/P14_GATE.md`, `docs/planning/phases/evidence/p14-gate/*.json`, `P14_OPS_PILOT.md` (royalty account), `docs/planning/PHASE_STATUS.md` (P14 note), `server/chain-programs/scripts/initialize.mjs`, `server/service/src/main/java/lunadust/server/chain/LegacyMigration.java`, `LegacyMigrationTest`; this §M.
- **Tests run and results:** `./mvnw -pl service -am test`: 161 run, 1 intermittent quest-board failure in `CoopApiTest` (`board_post_not_found`), 13/13 on rerun; `LegacyMigrationTest` fails without the fix and passes with it; devnet run in `p14-gate/run.json`; `python scripts/ci/check_links.py` 0 broken.
- **AC status:** 4/4: AC1 and AC2 in `P14_GATE.md`; AC3 evidence kept together and the two-browser check passed (Chromium A, Firefox B, Wallet Standard test wallets: link, export, gift A to B, return; `p14-gate/ac3/`); AC4 D-64 HOLD decided by the Owner.
- **Final interfaces and contracts:** `initialize.mjs <rpc> <admin.json> <service.json> <mint> <royalty> [--unpause]` (royalty must differ from the treasury). Devnet config royalty: `GxyVTMJMH9aKoReUAY5WsTQkZfzbegKR6UhDhGPRes87`.
- **Known limitations / remaining work:** Commercial wallet extensions (Phantom, Solflare) were not driven; the test wallets implement the same Wallet Standard features. For up to 30 s after a gift the giver's page still shows holder actions (holder refresh, D-63). Sale, character records and funded orders are driven against the program directly; the Java service builds them from P15. Wider devnet activation needs the P13 14-day window (D-64).
- **Blockers:** None.
- **Decisions made during execution:** Devnet royalty moved to a dedicated wallet (devnet test keys, authorized for P14 qualification). D-64: Owner decided HOLD for devnet activation.
- **Downstream implications:** P15-WALLET-01 builds list/buy on a config whose royalty and treasury differ; #472 should be fixed before wider activation.
- **Next exact action:** None. P14 is DONE at the restricted devnet scope.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0447.md, ISSUE-0451.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Integrated devnet qualification; fixed the royalty/treasury config and the legacy ledger order; #472 opened; awaiting Owner actions. |
| 2026-12-03 | Owner decided HOLD (D-64); AC4 verified. AC3 two-browser check remains. |
| 2026-12-03 | AC3 two-browser check passed (Chromium + Firefox, Wallet Standard test wallets); gate closed, P14 DONE. |
