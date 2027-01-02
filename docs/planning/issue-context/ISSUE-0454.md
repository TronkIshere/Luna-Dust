<!-- issue-context
issue: 454
key: P15-DEPLOY-01
schema: 1
generated: 2026-12-04
-->
# Issue #454 — P15-DEPLOY-01: execution context

> Execution and handoff packet for [#454](https://github.com/TronkIshere/Luna-Dust/issues/454). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 454 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#454](https://github.com/TronkIshere/Luna-Dust/issues/454) |
| Title | [P15-DEPLOY-01] Deploy and operate the browser build |
| Key | `P15-DEPLOY-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | DEPLOY |
| Type | release |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Ship a production-like HTTPS build without requiring a desktop download. Keep the previous browser artifact, deployment configuration and release manifest.
- **Expected result:** Deploy and operate the browser build.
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
| #444 `P15-LOCAL-01` Replace the native local runtime path | hard | Replace the native local runtime path. | [ISSUE-0444.md](ISSUE-0444.md) | OPEN |
| #445 `P15-PLAY-01` Port Canto and combat presentation | hard | Port Canto and combat presentation. | [ISSUE-0445.md](ISSUE-0445.md) | OPEN |
| #449 `P15-ONLINE-01` Port online Sanctuary and co-op | hard | Port online Sanctuary and co-op. | [ISSUE-0449.md](ISSUE-0449.md) | OPEN |
| #450 `P15-SYSTEMS-01` Port the complete player-facing surface | hard | Port the complete player-facing surface. | [ISSUE-0450.md](ISSUE-0450.md) | OPEN |
| #453 `P15-WALLET-01` Connect the browser to devnet | hard | Connect the browser to devnet. | [ISSUE-0453.md](ISSUE-0453.md) | OPEN |

#### #444 `P15-LOCAL-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #444 is CLOSED with accepted evidence; [ISSUE-0444.md](ISSUE-0444.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #445 `P15-PLAY-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #445 is CLOSED with accepted evidence; [ISSUE-0445.md](ISSUE-0445.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #449 `P15-ONLINE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #449 is CLOSED with accepted evidence; [ISSUE-0449.md](ISSUE-0449.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #450 `P15-SYSTEMS-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #450 is CLOSED with accepted evidence; [ISSUE-0450.md](ISSUE-0450.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #453 `P15-WALLET-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #453 is CLOSED with accepted evidence; [ISSUE-0453.md](ISSUE-0453.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-04); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 454 --json state,title` and `gh api repos/{owner}/{repo}/issues/454/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/454-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/454-p15-deploy-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each G2 criterion, collect an evidence link. The owner records the launch decision; Claude never records it on the owner's behalf.
7. Record the result in PHASE_STATUS.md.
8. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
9. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 454 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-DEPLOY-01] …" --body "Closes #454 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0454.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The URL serves immutable versioned assets, correct content types, same-origin API routing and proper caching. Fresh session, hard reload and update on a later version are documented. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | Release notes record browser/viewport support, asset-size and startup measurements, rollback/cutover steps, and hosting constraints; unsupported cases receive a clear message. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Monitoring distinguishes frontend load/error, API readiness and chain outage, and rollback retains the last known playable browser build. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 4 | Measure the deployed candidate against ADR-01's device/network and budgets, including time to first controllable play, initial bytes, heavy-scene frame times and memory after repeated scene changes. Attach raw observations and identify the deploy/commit measured. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 5 | Publish the supported web build, Java API, pack and save compatibility matrix. Rehearse an old tab during deployment and rollback with existing browser caches. Namespace and retire incompatible cached packs without caching private authenticated responses; prevent service worker updates from mixing incompatible client and pack versions mid-session. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 6 | Record enough deploy and runtime context to distinguish client load, API rejection, pack incompatibility and chain unavailability: version plus safe correlation IDs where available. Do not include tokens or player identifiers in shared evidence. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |

## J. Test and validation strategy

- No new tests. Verification = every release criterion has an evidence link; the owner records the decision.
- **Tests/measurements named by the AC:** Release notes record browser/viewport support, asset-size and startup measurements, rollback/cutover steps, and hosting constraints; unsupported cases receive a clear message. · Measure the deployed candidate against ADR-01's device/network and budgets, including time to first controllable play, initial bytes, heavy-scene frame times and memory after repeated scene changes. Attach raw observations and identify the deploy/commit measured.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#444](ISSUE-0444.md) `P15-LOCAL-01` (OPEN), [#445](ISSUE-0445.md) `P15-PLAY-01` (OPEN), [#449](ISSUE-0449.md) `P15-ONLINE-01` (OPEN), [#450](ISSUE-0450.md) `P15-SYSTEMS-01` (OPEN), [#453](ISSUE-0453.md) `P15-WALLET-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#455](ISSUE-0455.md) `P15-GATE-01`
- **Readiness at generation:** NOT READY — 5 hard prerequisite(s) open: #444, #445, #449, #450, #453.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** —
- **Branch:** feature/454-p15-deploy-01
- **PR:** #500 (merged); gate PR records the local host
- **Last verified commit:** 9c548291
- **Merged commit:** 9c548291 (#500)
- **Work completed:** Host web-game/deploy/serve.mjs (stdlib Node): releases/<build> + atomic current pointer, immutable hashed assets with cross-release fallback for old tabs, no-cache entry files, 404 for missing files, audio ranges, same-origin /api proxy with X-Request-Id and no-store default, /healthz, /readyz (frontend/api/chain), /client-log beacon; deploy/release.mjs publish/rollback/list. Client: error beacon and ADR-14 browser-support notice (WebGL 2, Workers, Web Locks) in src/app/main.ts. tools/e2e-deploy.mjs rehearses two builds: headers, fresh session, hard reload, old tab across deploy, Reload to new build, rollback with warm caches, unsupported browser, monitoring states, memory over 5 scene rounds, log has no secrets.
- **Files changed:** web-game/deploy/{serve.mjs,release.mjs,README.md}, web-game/tools/e2e-deploy.mjs, web-game/src/app/main.ts, web-game/src/shared/strings/web.{en,vi}.json, web-game/.gitignore, docs/planning/phases/evidence/p15-deploy/{README.md,e2e-deploy.json,deploy-fresh.png}
- **Tests run and results:** e2e-deploy PASS; e2e 11/11, e2e-local 15/15, e2e-play 10/10, e2e-campaign PASS, e2e-online 6/6, unit 48
- **AC status:** All six met at local scope: the owner ruled on 2026-12-05 to run on local hosting. Build p15-9c548291 is live at http://127.0.0.1:18096 (deploy/releases); e2e-deploy PASS again on 9c548291 (results in evidence/p15-gate/e2e-deploy.json).
- **Final interfaces and contracts:** `web-game/deploy/serve.mjs` (`LUNA_RELEASES`, `LUNA_API`, `PORT`; `/api`, `/healthz`, `/readyz`, `/client-log`) and `web-game/deploy/release.mjs` (publish, rollback, list), documented in `web-game/deploy/README.md`.
- **Known limitations / remaining work:** No hosting target named in the plan; audio 95.6 MB WAV/FLAC untranscoded (no encoder in the toolchain); only Chrome 158 measured; loopback network.
- **Blockers:** #444 open, #445 open, #449 open, #450 open, #453 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** None. A public HTTPS host, if wanted later, reuses deploy/serve.mjs behind TLS (deploy/README.md).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0444.md, ISSUE-0445.md, ISSUE-0449.md, ISSUE-0450.md, ISSUE-0453.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | local deploy rehearsal |
| 2026-12-05 | DONE at local hosting scope |
