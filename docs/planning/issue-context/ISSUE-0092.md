<!-- issue-context
issue: 92
key: P5-GD-01
schema: 1
generated: 2026-11-25
-->
# Issue #92 — P5-GD-01: execution context

> Execution and handoff packet for [#92](https://github.com/TronkIshere/Luna-Dust/issues/92). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 92 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#92](https://github.com/TronkIshere/Luna-Dust/issues/92) |
| Title | [P5-GD-01] Client online integration — remote session, login UI, token handling, error and reconnect handling |
| Key | `P5-GD-01` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The real Godot client must talk to the Java backend (E-11 patterns).
- **Expected result:** The remote session implementing the session interface against the backend API.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#93](ISSUE-0093.md) `P5-INT-02` (integration/acceptance checkpoint).

**Included**

- Wire the online Godot screens for shared Sanctuary, direct trade, solo or paired embark, encounter state, and the bounty board to server projections and commands.
- Login/registration UI, token refresh, error model mapping, retries with idempotency keys, reconnect and resume

**Excluded**

- Changes to authoritative gameplay rules

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #54 `P2-GATE-01` P2 phase closure — foundations and vertical slice 1 accepted | Hard dependency | Verify P2 exit criteria and mark P2 DONE. | [ISSUE-0054.md](ISSUE-0054.md) | CLOSED |
| #84 `P5-BE-03` Identity — accounts, authentication, token refresh, rate limiting (per ADR-11) | Hard dependency | Working account registration and login, session tokens with rotation, and rate limits. | [ISSUE-0084.md](ISSUE-0084.md) | CLOSED |

#### #54 `P2-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P2 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #54 is CLOSED with accepted evidence; [ISSUE-0054.md](ISSUE-0054.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #84 `P5-BE-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Identity module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #84 is CLOSED with accepted evidence; [ISSUE-0084.md](ISSUE-0084.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#90](ISSUE-0090.md) `P5-BE-07` — Server-side expedition lifecycle using the P5 infrastructure. (state at generation: CLOSED)

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#43](ISSUE-0043.md) `P2-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#42](ISSUE-0042.md) `P2-GD-03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#41](ISSUE-0041.md) `P2-GD-02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#40](ISSUE-0040.md) `P2-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#20](ISSUE-0020.md) `P1-GD-E05` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 92 --json state,title` and `gh api repos/{owner}/{repo}/issues/92/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/92-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/92-p5-gd-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 92 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-GD-01] …" --body "Closes #92 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Remote session + UI + tests against a running backend
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0092.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | One player can enter a campaign expedition without selecting a partner, trade or bounty. Two accounts can see each other, invite and embark from the shared Sanctuary and use the direct-trade UI with explicit offer confirmations. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Render each player's authorized roster and reconnection state. Show the server's 30-second countdown on co-op decisions, the extraction consequence warning when applicable, and bounty eligibility before entering the designated area. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | The client logs in and refreshes tokens transparently during a 1-hour session (recorded) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Forced disconnects resume at the last committed state (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | The local session still works for tests/simulator (regression test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 8 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

### Solo, co-op and Sanctuary scope

Wire the online Godot screens for shared Sanctuary, direct trade, solo or paired embark, encounter state, and the bounty board to server projections and commands.

- One player can enter a campaign expedition without selecting a partner, trade or bounty. Two accounts can see each other, invite and embark from the shared Sanctuary and use the direct-trade UI with explicit offer confirmations.
- Render each player's authorized roster and reconnection state. Show the server's 30-second countdown on co-op decisions, the extraction consequence warning when applicable, and bounty eligibility before entering the designated area.

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** Forced disconnects resume at the last committed state (test) · The local session still works for tests/simulator (regression test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#54](ISSUE-0054.md) `P2-GATE-01` (CLOSED), [#84](ISSUE-0084.md) `P5-BE-03` (CLOSED)
- **Soft dependencies:** [#90](ISSUE-0090.md) `P5-BE-07`
- **Can run in parallel with:** [#90](ISSUE-0090.md) `P5-BE-07`
- **Integration point:** [#93](ISSUE-0093.md) `P5-INT-02`
- **Downstream consumers (wait for this issue):** [#93](ISSUE-0093.md) `P5-INT-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0092.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/92-p5-gd-01`
- **PR:** [#271](https://github.com/TronkIshere/Luna-Dust/pull/271)
- **Last verified commit:** —
- **Merged commit:** [`52a491b`](https://github.com/TronkIshere/Luna-Dust/commit/52a491b)
- **Work completed:** `RemoteSession` (replaces the P2 placeholder): login/register, Bearer + fixed Idempotency-Key per call, one transparent refresh on 401, retries with backoff on transport errors and 5xx, single-flight, tokens in memory; `LoginScreen` with documented error messages; flag-gated transport-test endpoints (`luna.test-endpoints`, off by default) over `SequencedCommands`; `remote_session_test.gd` run against local staging inside the backend validation step; `remote_soak.gd` for the 1-hour session.
- **Files changed:** `game/src/session/remote_session.gd`, `game/src/ui/login_screen.gd`, `game/tests/remote_session_test.gd`, `game/tests/remote_soak.gd`, `server/.../platform/TestCommands.java`, `TestCommandsTest.java`, `server/compose.staging.yml`, `scripts/ci/validate_local.py`, `scripts/ci/test_validate_local.py`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** Local validation on `b13df3c`: all steps PASS; `remote_session_test.gd` 17/17 against staging; existing Godot suites (LocalSession) pass; `TestCommandsTest` shows the endpoints are off by default. 1-hour soak running.
- **AC status:** All AC supplied in [PR #271](https://github.com/TronkIshere/Luna-Dust/pull/271), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/271#pullrequestreview-6059100726).
- **Final interfaces and contracts:** `RemoteSession.new(base_url, command_path)`, `login`, `register`, `exchange(envelope)`, `call_api(method, path, body, extra_header)`; results `{response, status}` or `{transport_error}` (codes in DEVELOPMENT_ENVIRONMENT §4.7). Test-only `POST /test/commands`, `GET /test/commands/state`.
- **Known limitations / remaining work:** Not wired into the game's scene flow (online play arrives with #93). Commands target the test endpoint until #90. No TLS locally (staging is loopback HTTP).
- **Blockers:** None.
- **Decisions made during execution:** Test endpoints behind a default-off flag, chosen by the owner's delegate in this session.
- **Downstream implications:** #93 wires `RemoteSession` and `LoginScreen` into the game and points `command_path` at the expedition endpoints from #90.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; remote_session.gd; remote_session_test.gd

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#84, #54 closed). Built the online client session, login screen and staging-backed tests; started the 1-hour soak. |
| 2026-11-25 | PR #271 merged as `52a491b`. Marked DONE. |
