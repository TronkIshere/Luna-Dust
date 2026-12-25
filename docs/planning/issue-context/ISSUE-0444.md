<!-- issue-context
issue: 444
key: P15-LOCAL-01
schema: 1
generated: 2026-12-04
-->
# Issue #444 — P15-LOCAL-01: execution context

> Execution and handoff packet for [#444](https://github.com/TronkIshere/Luna-Dust/issues/444). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 444 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#444](https://github.com/TronkIshere/Luna-Dust/issues/444) |
| Title | [P15-LOCAL-01] Replace the native local runtime path |
| Key | `P15-LOCAL-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | LOCAL |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Deliver current supported standalone/offline experience in browser according to the approved ADR. Browser local saves are scoped to the local profile.
- **Expected result:** Replace the native local runtime path.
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
| #437 `P15-ADR-01` Choose the browser architecture | hard | Choose the browser architecture. | [ISSUE-0437.md](ISSUE-0437.md) | OPEN |
| #442 `P15-BASE-01` Build the browser shell and pipeline | hard | Build the browser shell and pipeline. | [ISSUE-0442.md](ISSUE-0442.md) | OPEN |

#### #437 `P15-ADR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #437 is CLOSED with accepted evidence; [ISSUE-0437.md](ISSUE-0437.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #442 `P15-BASE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #442 is CLOSED with accepted evidence; [ISSUE-0442.md](ISSUE-0442.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 444 --json state,title` and `gh api repos/{owner}/{repo}/issues/444/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/444-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/444-p15-local-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 444 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-LOCAL-01] …" --body "Closes #444 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0444.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The local session talks through the mapped contract without launching a native process. Required code/assets are cached with pack versioning and storage failure is visible. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | A supported local journey can be resumed after reload and played after network loss once cached. Offline saves can be backed up/reset, and no local save can grant online resources. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 3 | The same golden rule outcomes are reproduced where the offline runtime is supported. Any requested change to scope is recorded explicitly before phase acceptance. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Define save, pack and runtime compatibility and show how old supported saves open or migrate. Before an unsupported upgrade, expose backup/recovery and keep the last readable save. Store snapshots atomically so a failed write or interrupted migration preserves the prior valid state. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 5 | Handle unavailable, full or cleared browser storage with a recoverable state and a discoverable save export/import path. Keep local saves isolated from online credentials and economy. Cache versioned static packs without caching authenticated API responses. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#437](ISSUE-0437.md) `P15-ADR-01` (OPEN), [#442](ISSUE-0442.md) `P15-BASE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#454](ISSUE-0454.md) `P15-DEPLOY-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #437, #442.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-04
- **Branch:** `feature/444-p15-local-01`
- **PR:** #488
- **Last verified commit:** —
- **Merged commit:** b1bb6da4
- **Work completed:** Local play in the browser. `web-game/rules/` compiles `server/rules` and `server/runtime` with TeaVM 0.17.0 through the server's Maven wrapper, adding only `BrowserRules` (the entry point) and JDK stand-ins for `MessageDigest` and `FileChannel`. The server sources take only the `ContentText.read`/`hex` helpers in place of `Files.readString`/`HexFormat`, with no lock patches. The exporter publishes the bundle and content pack under hashed names. The `src/local/` Worker answers wire v2 envelopes in player mode and journals the run in progress, so a reload restores it after a replay check. The IndexedDB save uses two slots written in one transaction; a failed write aborts. A Web Lock gives one tab the save. Recovery covers newer, unreadable and refused saves; export and import also accept desktop `settlements-v1.json`. Storage problems show on a status line. `public/sw.js` pins one build per cache and never caches `/api`; the update banner hands over to a waiting worker. Title Continue and New Game open local play. Also: `rules-check.mjs` (11 golden replays), `e2e-local.mjs` (12 scenarios), CONVENTIONS §6, README, D-69.
- **Files changed:** `web-game/rules/**` (new); `web-game/src/local/**` (new); `web-game/src/features/local/**` (new); `web-game/public/sw.js`; `web-game/tools/{build-rules,rules-check,pack,e2e-local}.mjs`; `web-game/tools/export-assets*.mjs`; `web-game/{vite.config.ts,eslint.config.js,package.json,.gitignore,.prettierignore,.prettierrc.json,README.md,CONVENTIONS.md}`; `web-game/src/{app,shared,features/title}`; `server/rules/src/main/java/lunadust/content/ContentText.java` (new) and 19 rules/runtime files (`ContentText` call sites); `scripts/ci/validate_local.py`; `docs/REPOSITORY_LAYOUT.md`; `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-69); `docs/planning/phases/evidence/p15-local/`; `ISSUE-0442.md` §M (DONE); this document
- **Tests run and results:** `python scripts/ci/validate_local.py --web-only` PASS: npm ci, typecheck, lint, format, 22 Vitest tests, TeaVM build, assets, vite build, and `rules:check` with 11/11 golden traces matched. `python scripts/ci/validate_local.py --java-only` PASS (63.9 s). `node tools/e2e-local.mjs` 12/12 PASS. `node tools/e2e.mjs` 11/11 PASS against Java on :18095. `check_layout.py` 0 errors; `issue_context.py check --issue 444 --offline` clean.
- **AC status:** 5/5 evidenced in [p15-local](../phases/evidence/p15-local/README.md); D-69 recorded under the P15 delegation.
- **Final interfaces and contracts:** Save record `luna-local-save` version 1 in IndexedDB `luna-local`/`slots` (`current`, `previous`). Its `files` is the desktop save directory unchanged, and `run` is `{base, journal, last}`. The Worker protocol is in `src/local/protocol.ts` (`open`, `send`). `LocalGame` (`src/local/session.ts`) provides `open`, `query`, `command`, `exportRecord`, `close` and the storage status. Manifest `local: {rules, pack}`; `dist/offline.json {build, files}`; cache `luna-static-<build>`. No wire, contract, content or Java behaviour change.
- **Known limitations / remaining work:** The local screen is a plain DOM panel (move, oil, avoid, extract, retreat). Combat, camp, interactions and the Canto story are PLAY #445; their rules already run and replay here. New Game opens the same save as Continue, on the first Canto quest. The full-disk case is simulated, because Chrome ignored the quota override in Playwright. Chrome on Windows only. The web step now needs a JDK. Deploy-time cache headers, old-tab rehearsal and rollback with existing caches are DEPLOY #454.
- **Blockers:** —
- **Decisions made during execution:** D-69 (two-slot transactional save, run journal with replay check, never overwrite a newer or unreadable save without a choice, desktop import through Java migration, isolation, per-build offline cache). TeaVM gaps are filled by classlib stand-ins in `web-game/rules` rather than by patching `server/` (only `ContentText`). Prettier `endOfLine: auto` because Windows checkouts get CRLF.
- **Downstream implications:** #445 PLAY replaces the local expedition panel with the Canto and combat presentation over `LocalGame.command`/`query`; the journal and save need no change. #454 DEPLOY serves `sw.js`, `offline.json` and `version.json` uncached, rehearses an old tab across a deploy, and adds save version 1 to the compatibility matrix. #455 GATE records offline/local parity with `e2e-local.mjs` and `rules-check.mjs`.
- **Next exact action:** Review and merge the PR, close #444, then continue P15 with #445 PLAY.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; web-game/CONVENTIONS.md §6; D-69; p15-local evidence

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | Local play: TeaVM rules in a Worker, journaled resume, two-slot IndexedDB save, recovery, offline cache; 11/11 golden replays, 12/12 local e2e; D-69. |
