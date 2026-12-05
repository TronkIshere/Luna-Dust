<!-- issue-context
issue: 455
key: P15-GATE-01
schema: 1
generated: 2026-12-04
-->
# Issue #455 — P15-GATE-01: execution context

> Execution and handoff packet for [#455](https://github.com/TronkIshere/Luna-Dust/issues/455). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 455 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#455](https://github.com/TronkIshere/Luna-Dust/issues/455) |
| Title | [P15-GATE-01] Verify full web parity in one pass |
| Key | `P15-GATE-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | GATE |
| Type | gate |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Review the integrated build against the entire inventory. Reuse P3/P5/P6/P11 fixtures and the P14 evidence. New formal browser cases are authored and run once in P16.
- **Expected result:** Verify full web parity in one pass.
- **Contribution to the phase:** Port the inventoried Godot player features to the browser while retaining the Java rules boundary and completing one integrated parity qualification.

**Included**

- Implement the linked specification and attach the evidence listed in its acceptance criteria.

**Excluded**

- Mainnet, real-value transactions, unapproved wider devnet activation and unrelated work.
- New per-issue formal suites. Consolidated case authoring and execution are scoped to P16-QA-01.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P15:** Port the inventoried Godot player features to the browser while retaining the Java rules boundary and completing one integrated parity qualification.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #454 `P15-DEPLOY-01` Deploy and operate the browser build | hard | Deploy and operate the browser build. | [ISSUE-0454.md](ISSUE-0454.md) | OPEN |

#### #454 `P15-DEPLOY-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #454 is CLOSED with accepted evidence; [ISSUE-0454.md](ISSUE-0454.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-04); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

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
2. Verify readiness on GitHub: `gh issue view 455 --json state,title` and `gh api repos/{owner}/{repo}/issues/455/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/455-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/455-p15-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
9. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 455 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-GATE-01] …" --body "Closes #455 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0455.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | All player routes in the inventory are dispositioned with evidence; no reachable feature or supported mode is silently omitted. Gates and known exceptions are recorded. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | On a fresh supported browser, record solo full Canto/ending, two-client co-op, Sanctuary/commerce, wallet-free flow, approved Solana behavior and offline/local parity. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 3 | Compare representative Godot and browser read-model/replay outcomes. Publish the browser build SHA, bundle and code links, known limitations and exact rollback target. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Treat loss of a supported save, duplicate command effects or credits, mismatched inventory, divergent co-op settlement and a rollback that cannot play as gate blockers. Verify the shared integrated candidate with existing fixtures and the focused recovery evidence attached to upstream issues. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 5 | Publish one evidence manifest linking the browser and Java build, wire schema, pack, local save version, applicable Solana configuration and recovery or rollback target. Record any approved exceptions with their owner and effect on parity. Reserve the new formal cross-browser test catalogue and consolidated submission run for P16. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Tests/measurements named by the AC:** Compare representative Godot and browser read-model/replay outcomes. Publish the browser build SHA, bundle and code links, known limitations and exact rollback target. · Publish one evidence manifest linking the browser and Java build, wire schema, pack, local save version, applicable Solana configuration and recovery or rollback target. Record any approved exceptions with their owner and effect on parity. Reserve the new formal cross-browser test catalogue and consolidated submission run for P16.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#454](ISSUE-0454.md) `P15-DEPLOY-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#456](ISSUE-0456.md) `P16-DEMO-01`, [#457](ISSUE-0457.md) `P16-QA-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #454.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW (gate PASS on wallet-free routes; R32-R34 exception awaiting the owner)
- **Started:** —
- **Branch:** feature/455-p15-gate-01
- **PR:** gate PR
- **Last verified commit:** 9c548291
- **Merged commit:** on merge
- **Work completed:** One pass on build p15-9c548291 (local host :18096, Java luna-dust-service:staging sha256:750363ae1323): rules:check, unit 48, e2e 11/11, e2e-local 15/15, e2e-play 10/10, e2e-campaign PASS (5/5 contracts match the desktop baseline, ending/epilogue/hook), e2e-online 6/6, e2e-deploy PASS. Evidence manifest and AC tables in docs/planning/phases/evidence/P15_GATE.md; raw results in evidence/p15-gate/.
- **Files changed:** docs/planning/phases/evidence/P15_GATE.md, docs/planning/phases/evidence/p15-gate/*, docs/planning/PHASE_STATUS.md, web-game/tools/e2e-deploy.mjs (LUNA_DEPLOY_PORT)
- **Tests run and results:** all PASS (see Work completed)
- **AC status:** AC1 met except R32-R34 (exception pending the owner); AC2 met except the Solana flow (none approved, D-64); AC3, AC4, AC5 met
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** Chrome only (cross-browser catalogue is P16); local hosting; audio untranscoded; the wallet exception
- **Blockers:** #454 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Owner: approve R32-R34 as a P15 exception (then close #453 as excepted, #455, milestone 17) or reopen devnet for #453 qualification.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0454.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | gate run |
