<!-- issue-context
issue: 442
key: P15-BASE-01
schema: 1
generated: 2026-12-04
-->
# Issue #442 — P15-BASE-01: execution context

> Execution and handoff packet for [#442](https://github.com/TronkIshere/Luna-Dust/issues/442). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 442 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#442](https://github.com/TronkIshere/Luna-Dust/issues/442) |
| Title | [P15-BASE-01] Build the browser shell and pipeline |
| Key | `P15-BASE-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | BASE |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Create Vite/TypeScript/Phaser shell, renderer adapter, DOM UI, asset/content export and Java API/session clients.
- **Expected result:** Build the browser shell and pipeline.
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

#### #437 `P15-ADR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #437 is CLOSED with accepted evidence; [ISSUE-0437.md](ISSUE-0437.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 442 --json state,title` and `gh api repos/{owner}/{repo}/issues/442/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/442-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/442-p15-base-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 442 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-BASE-01] …" --body "Closes #442 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0442.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Reproducible command flow `npm ci` → typecheck → Vite build generates static assets and manifests from pinned dependencies. Build output and source have explicit repo locations. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | When `web-game/` is created, update the [repo layout](../../REPOSITORY_LAYOUT.md) and the `TOP_LEVEL` convention check in the same change. Keep this application distinct from the existing landing site. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Converter produces validated public assets with stable IDs and documented anchor/pixel scaling rules. A bad scene/content mapping fails the conversion with a source path. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Boot, title and initial screen use shared routes, locale, accessibility/input settings and common session adapter. Network errors and update handling show actionable state. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Deliver a feature-oriented folder map and document allowed imports. Keep browser boot/routing, feature screens, Phaser rendering, API/session adapters and shared assets/contracts in clear areas. Shared modules must not import feature screens; keep Java authoritative and avoid circular imports. Add only folders with a real consumer. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | Commit a small code conventions guide and working TypeScript strict, lint and format checks with reproducible npm commands. Share behavior at its existing boundary; add helpers only for reused logic or a meaningful boundary. Avoid per-feature HTTP clients, pass-through wrappers and copies of Java game rules. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 7 | Implement and use one shared browser HTTP transport for auth/session hooks, timeout and cancellation, response validation and typed failures. Put typed read/write calls in feature API modules. Demonstrate a real screen that reads from and updates Java state via these modules. Keep gameplay commands as domain operations; do not introduce generic CRUD infrastructure without a shared use case. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 8 | Handle errors where recovery or context exists. Normalize network, unauthorized, validation and server failures at the transport or adapter boundary; render expected failures from typed results. Do not silently swallow failures or repeat catch-and-rethrow across screens. Retry reads only when appropriate; retry writes only where the backend contract makes the operation idempotent. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 9 | Make scene and route lifecycles explicit. On exit, release feature-owned listeners/timers, abort obsolete requests and prevent late responses from changing the next screen. Keep the boot path small by loading heavy feature packs when needed. Demonstrate entering, leaving and re-entering the sample screen without duplicated callbacks or stale state. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 10 | Update the relevant README with structure, run/build/lint commands, the example API flow and its limitations. Record a representative startup or bundle baseline for P15-DEPLOY-01. Use one integrated sample and existing build checks here; the formal cross-browser cases remain in P16. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 11 | Document the browser credential/session strategy against Java's rotating refresh tokens. Concurrent 401 responses share one in-flight refresh per session; if tokens can be shared across tabs, define coordination or separate sessions. On logout or account switch, clear tokens and private player state and prevent old requests from updating the new session. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 12 | The real Java-backed sample must demonstrate read, domain write and recovery after an expired access token or a lost response. An eligible write retry reuses the existing Idempotency-Key and payload. Where commit status is unknown and safe retry is unavailable, query authoritative state before allowing a repeat action. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#437](ISSUE-0437.md) `P15-ADR-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#444](ISSUE-0444.md) `P15-LOCAL-01`, [#445](ISSUE-0445.md) `P15-PLAY-01`, [#449](ISSUE-0449.md) `P15-ONLINE-01`, [#450](ISSUE-0450.md) `P15-SYSTEMS-01`, [#453](ISSUE-0453.md) `P15-WALLET-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #437.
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
- **Branch:** `feature/442-p15-base-01`
- **PR:** [#487](https://github.com/TronkIshere/Luna-Dust/pull/487)
- **Last verified commit:** —
- **Merged commit:** `5e59e2e0`
- **Work completed:** New top-level `web-game/`: Vite 8.4.1 + TS 6.0.3 strict + Phaser 4.2.1 (ADR-14), with DOM screens for title, settings, sign-in and guild. One `ApiClient` (timeouts, cancellation, read retries, idempotent write resend with the same key and payload, single-flight refresh, session epoch, typed failures). Router with per-screen AbortSignal and lazy feature chunks. All 21 Godot settings keys; i18n from `game/i18n` plus `web.*`. Asset converter `tools/export-assets.mjs` with stable IDs, content-hashed files, pivots, frame times, normal maps and the packs header. The title backdrop ported to Phaser. ESLint import boundaries, Prettier, Vitest (19 tests). e2e against the real Java service through a fault-injecting front server (11 scenarios) and 3 planted-defect demonstrations. `validate_local.py --web-only`, REPOSITORY_LAYOUT + `TOP_LEVEL`, D-68.
- **Files changed:** `web-game/**` (new); `docs/REPOSITORY_LAYOUT.md`; `scripts/ci/check_layout.py`; `scripts/ci/validate_local.py`; `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-68); `docs/planning/phases/evidence/p15-base/`; `ISSUE-0437.md` §M (DONE); this document
- **Tests run and results:** `python scripts/ci/validate_local.py --web-only` PASS (npm ci, typecheck, lint, format:check, 19 Vitest tests, build). `node tools/e2e.mjs` 11/11 PASS against Java on :18095. `node tools/demonstrate-failures.mjs`: 3/3 planted defects caught. `python scripts/ci/check_layout.py` 0 errors; `check_links.py` no broken links outside node_modules; `issue_context.py check --issue 442 --offline` clean.
- **AC status:** 12/12 evidenced in [p15-base](../phases/evidence/p15-base/README.md); D-68 recorded under the P15 delegation (AC8, AC11).
- **Final interfaces and contracts:** `ScreenContext`/`Screen` (`src/shared/screen.ts`), `ApiClient.request(Call<T>) → Result<T>` with failure kinds `rejected/unauthorized/update_required/unavailable/unknown_outcome/invalid_response/aborted`, `luna-web-assets-v1` (tools/assets.json) → `luna-web-manifest-v1` (public/generated/manifest.json, assets by id, `packs`), `dist/version.json {build}`. No Java, contract or content change.
- **Known limitations / remaining work:** Local play (Continue, New Game) waits for LOCAL #444. Credits and the full settings panel wait for SYSTEMS #450. No audio; title dust approximated. Chrome on Windows only; the e2e needs a running Java stack (not part of validate_local). A reload signs out (tokens in memory only, D-68).
- **Blockers:** —
- **Decisions made during execution:** D-68 (typed failures at the transport, retry rules, unknown outcome → authoritative read, per-tab in-memory sessions, single-flight refresh, epoch on sign-out). The lost-reply fault holds replies instead of resetting sockets, because Chrome resends a PUT itself after a reset.
- **Downstream implications:** #444 LOCAL adds a Worker-backed session behind the same screen contract and enables Continue/New Game. #445 PLAY extends `tools/assets.json` and `src/render/`. #449 ONLINE reuses `ApiClient` and the e2e front server for its endpoints. #450 SYSTEMS builds the full settings panel on `shared/settings.ts`. #454 DEPLOY serves `dist/` with `version.json` revalidated and compares against the README baseline.
- **Next exact action:** None. #444 LOCAL builds local play on this shell.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; web-game/README.md; web-game/CONVENTIONS.md; ADR-14; D-68

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-04 | web-game shell, transport, converter, title port and the guild sample on real Java; 11/11 e2e and 3/3 planted defects caught; D-68. |
