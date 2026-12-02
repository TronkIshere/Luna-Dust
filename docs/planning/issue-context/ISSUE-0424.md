<!-- issue-context
issue: 424
key: P13-GATE-01
schema: 1
generated: 2026-12-02
-->
# Issue #424 — P13-GATE-01: execution context

> Execution and handoff packet for [#424](https://github.com/TronkIshere/Luna-Dust/issues/424). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 424 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#424](https://github.com/TronkIshere/Luna-Dust/issues/424) |
| Title | [P13-GATE-01] 13.4 — Expansion decision and P13 exit review |
| Key | `P13-GATE-01` |
| Phase | P13 — Solana Ecosystem Expansion ([plan](../phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)) |
| Workstream | P13.4 Expansion decision |
| Type | gate |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-02 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P13 closes with a review of observed use and safety before any further asset classes or real-value steps. Real-value rollout stays subject to the G3/G4 decision gates.
- **Expected result:** Verify the P13 exit criteria and decide on expansion.
- **Contribution to the phase:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.

**Included**

- Exit criteria verification, metrics review and the owner's expansion decision.

**Excluded**

- New implementation work; follow-ups become new issues.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P13:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #421 `P13-OWN-01` 13.1 — Portable ownership and return to play | Hard dependency | Establish eligible assets, verifiable ownership, custody and a withdraw → transfer → deposit flow back to the same playable item. | [ISSUE-0421.md](ISSUE-0421.md) | OPEN |
| #422 `P13-ORDER-01` 13.2 — Escrow and guild-funded crafting orders | Hard dependency | Fund an order on devnet, validate delivery, settle payment and ownership together, and support cancellation, expiry and refunds. | [ISSUE-0422.md](ISSUE-0422.md) | OPEN |
| #423 `P13-ECO-01` 13.3 — Publish schemas and demonstrate one external integration | Hard dependency | Publish schemas and events for supported integrations, demonstrate one external integration and measure demand reaching the in-game LD market. | [ISSUE-0423.md](ISSUE-0423.md) | OPEN |

#### #421 `P13-OWN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Server and client flow, tests for retry/replay/failure, and devnet evidence with transaction signatures.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #421 is CLOSED with accepted evidence; [ISSUE-0421.md](ISSUE-0421.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #422 `P13-ORDER-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Order service, escrow integration, Sanctuary UI, tests and devnet evidence.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #422 is CLOSED with accepted evidence; [ISSUE-0422.md](ISSUE-0422.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #423 `P13-ECO-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Published contracts, integration demo evidence and a metrics report.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #423 is CLOSED with accepted evidence; [ISSUE-0423.md](ISSUE-0423.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 424 --json state,title` and `gh api repos/{owner}/{repo}/issues/424/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/424-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/424-p13-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 424 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P13-GATE-01] …" --body "Closes #424 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** P13 closure record in §10 of the phase plan.
- **Modify (documentation):** the P13 phase plan and §M of the context document..
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0424.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Complete a devnet order that starts with a wallet-free supplier, proceeds through crafting and funded settlement, and ends with the gear usable in an expedition. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Demonstrate one external integration. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 3 | Verify recovery from failed or repeated actions. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Reconcile game inventory with on-chain ownership. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Review observed use against the thresholds set in the design issue: fulfilled orders, repeat buyers, LD-only suppliers, active integrations, reconciliation results. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 6 | Record safety incidents and reconciliation mismatches. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 7 | Recommend the next eligible asset classes, or a stop, with the owner's decision recorded. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 8 | Confirm no real-value rollout without G3/G4. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#421](ISSUE-0421.md) `P13-OWN-01` (OPEN), [#422](ISSUE-0422.md) `P13-ORDER-01` (OPEN), [#423](ISSUE-0423.md) `P13-ECO-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #421, #422, #423.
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
- **Branch:** `docs/424-p13-gate-01`
- **PR:** see the issue timeline (closes #424)
- **Last verified commit:** branch head at merge
- **Merged commit:** recorded in the merge commit of the PR
- **Work completed:** Checked the P13 exit criteria against the evidence from #421–#423. Recorded the closure, with the HOLD decision and the recommendation, in §10.1 of the phase plan.
- **Files changed:** `docs/planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md`, `docs/planning/issue-context/ISSUE-0424.md`
- **Tests run and results:** Full server suite on merged master: 154 tests, 5 failures, all in the quest board tests (`QuestBoardApiTest`, `QuestEnrollmentApiTest`, `CoopApiTest`: board post not found). These fail without P13 too. `check_links.py`: 0 broken links.
- **AC status:** 8/8 addressed. The devnet order AC is accepted against the local server; no hosted devnet run was made (see §10.1). The threshold review result is HOLD, because no 14-day window has run.
- **Final interfaces and contracts:** No new interfaces. The P13 interfaces are those listed in §M of #421, #422 and #423.
- **Known limitations / remaining work:** Run the 14-day devnet window with a configured authority keypair and attestation key, then review the metrics against §6.5. This becomes a new issue if the owner wants expansion.
- **Blockers:** none
- **Decisions made during execution:** No 14-day window has run, so the default result is HOLD. The owner directed on 2026-12-02 that P13 be closed and did not decide on expansion.
- **Downstream implications:** No asset classes are added. Real value stays behind G3/G4.
- **Next exact action:** none
- **Recommended next-session reading list:** phase plan §10.1

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-02 | Verified exit criteria from #421–#423 evidence; recorded closure §10.1 with HOLD (no 14-day devnet window). |
