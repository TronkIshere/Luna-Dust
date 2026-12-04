<!-- issue-context
issue: 437
key: P15-ADR-01
schema: 1
generated: 2026-12-04
-->
# Issue #437 — P15-ADR-01: execution context

> Execution and handoff packet for [#437](https://github.com/TronkIshere/Luna-Dust/issues/437). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 437 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#437](https://github.com/TronkIshere/Luna-Dust/issues/437) |
| Title | [P15-ADR-01] Choose the browser architecture |
| Key | `P15-ADR-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | ADR |
| Type | architecture |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Compare browser-native Phaser/TS against Godot Web export, including source adaptation cost, rendering, Wallet Standard, offline Java reuse and deployment. Prove technical viability without building the formal case suite.
- **Expected result:** Choose the browser architecture.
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
| #434 `P15-AUDIT-01` Read and map the Godot source | hard | Read and map the Godot source. | [ISSUE-0434.md](ISSUE-0434.md) | OPEN |

#### #434 `P15-AUDIT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #434 is CLOSED with accepted evidence; [ISSUE-0434.md](ISSUE-0434.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 437 --json state,title` and `gh api repos/{owner}/{repo}/issues/437/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/437-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/437-p15-adr-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 437 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-ADR-01] …" --body "Closes #437 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0437.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | ADR resolves exact dependency versions and rationale, shared authority, API security/topology, deployment, browser support and rollback. It distinguishes engine export from code migration. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | A minimal spike demonstrates one Godot tile/sprite/pivot/animation transfer, one contract round-trip and one rendering of the corresponding Java state. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 3 | For local/offline parity, document a feasibility result using the actual Java source/bytecode and pack format. If TeaVM fails, identify an alternative with a decision and evidence before LOCAL starts. No parity item silently disappears. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Record the reuse decision for new platform or library needs: existing workspace code, built-in browser/engine API, an already selected library, then a new dependency or custom code if justified. Compare compatibility, maintenance and bundle cost. Use decorators or annotations only when the selected framework supports them, the TypeScript decorator mode is stated, and they remove a concrete repetition without obscuring execution order. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Extend the offline feasibility spike to load a real Canto pack, execute one representative authoritative decision, persist its result and restore it. Record Java/toolchain limits, required adapters and the fallback decision if parity fails. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 6 | Freeze a performance baseline and targets with named device, browser, viewport and network. Include time to first controllable play, initial downloaded bytes, representative heavy-scene frame time and memory after repeated scene transitions. Record measurement scripts or reproducible steps for DEPLOY-01. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Freeze a performance baseline and targets with named device, browser, viewport and network. Include time to first controllable play, initial downloaded bytes, representative heavy-scene frame time and memory after repeated scene transitions. Record measurement scripts or reproducible steps for DEPLOY-01.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#434](ISSUE-0434.md) `P15-AUDIT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#442](ISSUE-0442.md) `P15-BASE-01`, [#444](ISSUE-0444.md) `P15-LOCAL-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #434.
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
- **Branch:** `research/437-p15-adr-01`
- **PR:** [#486](https://github.com/TronkIshere/Luna-Dust/pull/486)
- **Last verified commit:** —
- **Merged commit:** `f4de6b09`
- **Work completed:** TeaVM 0.17.0 build of the real `server/rules` + `server/runtime` (I/O adapters only, 73 diff lines across 20 files, SHA-256 class-library shim). Node checks: same content hash, 6/6 #434 traces replay to the JVM state hashes, live seed-11 settlement, save persisted and restored in a new instance, player-mode seed cursor, real desktop save opened. Vite/TS/Phaser 4 web spike: rules in a module Worker, Ajv wire-v2 check, Sanctuary roster drawn, Godot `barber.tres` converted with pivot and timings. Deliberate failures: tampered response rejected; broken frame region stops the converter. Performance baseline with targets and a reusable CDP script. ADR-14 and D-65/D-66/D-67 recorded under delegation.
- **Files changed:** `docs/research/experiments/E-18.md`; `docs/research/experiments/E-18/` (rules spike, web spike, results); `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` (ADR-14); `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-65–D-67); this document
- **Tests run and results:** `node rules/check.mjs …` exit 0 (6/6 match, `full_extraction`, restore equal, cursor `1`); `node rules/desktop-save.mjs` → `view_result`; `npm run typecheck` 0 errors; `npm run build` OK; `node tools/check.mjs results` exit 0 (0 contract errors in the passing run, 14 in the tampered run, converter failure raised); `node tools/perf.mjs results` exit 0. Commands in E-18 §7.
- **AC status:** 6/6 evidenced: AC1 ADR-14; AC2 E-18 §4 (pass, tampered response, broken region); AC3/AC5 D-66 + E-18 §3; AC4 D-67; AC6 E-18 §5 + `web/tools/perf.mjs`. Decisions recorded under the P15 delegation; the owner may reopen.
- **Final interfaces and contracts:** Browser rules entry `BrowserRules` (`putFile`, `readFile`, `start(seed)` where a negative seed means player mode, `reply(envelope)`, `replay(trace)`), with the JSON envelopes unchanged from wire v2. Save bytes = `settlements-v1.json` unchanged, plus seed cursors `canto-dungeon-v4-seeds`, `ossuary-<tier>-seeds` and `layout-v9-<scenario>` beside it. No contract, content or Java source change.
- **Known limitations / remaining work:** Only Chrome 158 on Windows was run. The Godot Web export was not built (no web template installed). IndexedDB, Web Lock and the service worker are not built (LOCAL #444). Lighting, shaders, tilemaps and audio are not in the spike (PLAY #445). The heavy scene is a 301-sprite proxy; DEPLOY-01 reruns `perf.mjs` on the real scenes.
- **Blockers:** —
- **Decisions made during execution:** D-65 (code migration, Phaser 4.2.1 instead of the plan's Phaser 3, TypeScript 6.0.3 because of the typescript-eslint peer range, tokens in memory only), D-66 (TeaVM feasible; fallback = Owner scope decision, never a second rules implementation), D-67 (reuse order, no decorators)
- **Downstream implications:** #442 BASE creates `web-game/` from `E-18/web` with the ADR-14 versions. #444 LOCAL moves `patch.py`/`TMessageDigest`/`BrowserRules` into a build step, adds IndexedDB + Web Lock + the six-trace replay check in CI, and keeps the rules at `--release 21`. #445 PLAY generalises `export-sprite.mjs` and ports lighting to Phaser 4. #449 ONLINE: same-origin `/api`, tokens in memory only. #453 WALLET confirms `@solana/kit-plugin-wallet` 0.23.0 and measures its bundle cost. #454 DEPLOY reruns `perf.mjs` against the targets in E-18 §5.
- **Next exact action:** None. #442 BASE-01 builds `web-game/` on ADR-14.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; E-18.md; ADR-14; ISSUE-0434.md §M

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-04 | TeaVM feasibility proven on the real packs (6/6 replay match, save/restore). Web spike with deliberate failures. Performance baseline. ADR-14 and D-65–D-67 recorded. |
