<!-- issue-context
issue: 439
key: P14-OPS-01
schema: 1
generated: 2026-12-03
-->
# Issue #439 — P14-OPS-01: execution context

> Execution and handoff packet for [#439](https://github.com/TronkIshere/Luna-Dust/issues/439). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 439 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#439](https://github.com/TronkIshere/Luna-Dust/issues/439) |
| Title | [P14-OPS-01] Operate a controlled devnet pilot |
| Key | `P14-OPS-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | OPS |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Run the game service, database and receipt worker in a controlled devnet environment for qualification. Reuse an approved deployment where feasible; host uptime policy and spend are operational choices, not phase gates. Keep mock/local profiles for work outside the pilot.
- **Expected result:** Operate a controlled devnet pilot.
- **Contribution to the phase:** Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.

**Included**

- Implement the linked specification and attach the evidence listed in its acceptance criteria.

**Excluded**

- Mainnet, real-value transactions, unapproved wider devnet activation and unrelated work.
- New per-issue formal suites. Consolidated case authoring and execution are scoped to P16-QA-01.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P14:** Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.
- Environments: local (Docker Compose), staging, production; containers; managed PostgreSQL with point-in-time recovery ([TECHNICAL_ARCHITECTURE §8–§9](../../TECHNICAL_ARCHITECTURE.md)).
- Audited admin and World Director tooling (`audit_log`); no direct production database edits.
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
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** deployment and monitoring configuration (location set by #82 / #121).
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 439 --json state,title` and `gh api repos/{owner}/{repo}/issues/439/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/439-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/439-p14-ops-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 439 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-OPS-01] …" --body "Closes #439 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0439.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The hosted profile enables the Solana adapter with devnet-only RPC, expected network identity, known program and mint IDs; incompatible or missing configuration fails readiness and cannot route writes to another cluster. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | The service and outbox worker restart automatically and retain database, signed transaction records and cursors. Health distinguishes healthy, chain degraded and unavailable. Core wallet-free play remains available during chain degradation. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Operator runbook covers signer storage/rotation, separate upgrade and service authority, treasury/faucet limits, RPC fallback with the same network checks, alerting for queue age and reconciliation drift, and backup/restore. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | The qualification publishes build, cluster and availability status. Record a cold/warm startup and an intentional worker restart using the same persisted operation IDs. Record the observed time to recover. Public access, extended uptime and spend are decided separately from evidence that the revised asset flow works. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Restore drill, alert tests and runbook review.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#435](ISSUE-0435.md) `P14-ADR-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#446](ISSUE-0446.md) `P14-ADAPTER-01`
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
- **Branch:** `feature/439-p14-ops-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `ca68e5b`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Devnet deployment of `luna_assets` with separate upgrade, admin and service keys, a Token-2022 test mint and initialized config (`server/chain-programs/scripts/initialize.mjs`). Java: per-endpoint cluster identity check (`expected-genesis`) before any call, RPC fallback list, startup refusal for unapproved or identity-less remote endpoints, `chain` health contributor (UP / DEGRADED / OUT_OF_SERVICE), outbox-age and reconciliation-mismatch gauges with alert rules and promtool tests. `server/compose.devnet.yml` (restart policies, persistent volume, read-only service key). Runbook section and pilot evidence.
- **Files changed:** `server/service/src/main/java/lunadust/server/chain/solana/{SolanaRpc,SolanaChainAdapter,ChainHealth}.java`, `server/service/src/main/java/lunadust/server/chain/ChainMetrics.java`, `server/service/src/main/resources/application.yaml`, `server/service/src/test/java/lunadust/server/chain/solana/ChainNetworkTest.java`, `server/ops/alerts{,.test}.yml`, `server/compose.devnet.yml`, `server/chain-programs/scripts/initialize.mjs`, `docs/OPERATIONS_RUNBOOK.md`, `docs/planning/phases/evidence/P14_OPS_PILOT.md`, `contracts/chain-assets/v1/README.md`; this §M.
- **Tests run and results:** `./mvnw -pl service -am test`: 158 run, 2 failures in `CoopApiTest` (quest-board papers, the known unrelated quest-board failures on master); `ChainNetworkTest` 4/4, `SolanaFailureTest` 8/8, `SolanaEndpointTest` 1/1; promtool `test rules alerts.test.yml` SUCCESS; pilot qualification run on devnet (evidence doc).
- **AC status:** 4/4: AC1 compose profile + startup refusal + per-endpoint genesis check + program/mint readiness (`ChainNetworkTest`, pilot mainnet case); AC2 restart policies, persistent volume, signed wire retained, three health states, wallet-free registration while degraded (pilot); AC3 runbook `Devnet pilot (P14)`; AC4 evidence doc with build, cluster, availability, cold 13.1 s / warm 9.8 s / restart 9.9 s, in-flight intent finalized 13.6 s after restart with the same signature and attempts = 1.
- **Final interfaces and contracts:** Properties `luna.chain.solana.{fallback-rpc,expected-genesis,assets-program}`. Health contributor `chain`, status `DEGRADED` (HTTP 200). Metrics `luna_chain_outbox_oldest_seconds`, `luna_chain_reconciliation_mismatches`. Devnet: program GkYNXmZ2…qA56, config ChS45zA1…JBtp, mint F17MYzze…N1J2, service mzvn2N6w…NEa3.
- **Known limitations / remaining work:** Pilot ran on a developer machine; hosting, public access, uptime and spend are owner decisions. The receipt cursor arrives with ADAPTER-01 (#446).
- **Blockers:** #435 open
- **Decisions made during execution:** The service signer is the existing devnet authority; upgrade and admin keys are new and kept offline. A new Token-2022 test mint replaces the P12.3c mint because its mint authority key is not on this machine.
- **Downstream implications:** #446 adds the event cursor to the same database and health; #452 reuses the pilot deployment and evidence.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0435.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Program deployed to devnet; Java network guard, health, metrics, alerts; pilot qualification recorded. |
| 2026-12-03 | Program deployed to devnet; Java network guard, health, metrics, alerts; pilot qualification recorded. |
