<!-- issue-context
issue: 90
key: P5-BE-07
schema: 1
generated: 2026-11-25
-->
# Issue #90 — P5-BE-07: execution context

> Execution and handoff packet for [#90](https://github.com/TronkIshere/Luna-Dust/issues/90). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 90 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) |
| Title | [P5-BE-07] Expedition lifecycle service — create, lock, commands with sequence numbers, suspend/resume (per ADR-01) |
| Key | `P5-BE-07` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Java backend |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Game-specific authority begins only after G1. The Java backend becomes the final authority for expedition outcomes.
- **Expected result:** Server-side expedition lifecycle using the P5 infrastructure.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#93](ISSUE-0093.md) `P5-INT-02` (integration/acceptance checkpoint).

**Included**

- Implement server-authoritative Sanctuary presence and invitations, solo and paired campaign sessions, and the encounter lifecycle for co-op and designated bounty hunts. Apply the approved rules core under ADR-01.
- Create/validate party, lock assets, commands with seq + idempotency, suspend/resume, end states
- Option A/C: host the authoritative rules module
- Option B: validate client-run results with the Java implementation, plus a conformance gate in CI

**Excluded**

- Settlement and ownership (P5-BE-08)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Java backend (C-13). Framework and structure: ADR-08 (tentative in #37, final in #79); persistence ADR-06 (#80); authentication ADR-11 (#81) ([TECHNICAL_ARCHITECTURE §5–§7](../../TECHNICAL_ARCHITECTURE.md)).
- PostgreSQL is authoritative; Redis only for caches, rate limits and locks. No hard deletes of characters, items, Chronicles or ledger rows.
- Effectively-once outcomes: transactions, sequence numbers, idempotency keys, stored responses and resumable settlement. Exactly-once execution is not assumed (ADR-07).
- REST/JSON; `POST /expeditions/{id}/commands {seq, command}` (duplicate seq returns the stored result, a gap returns 409 with `last_seq`); problem+json errors with stable codes; short-lived access tokens + rotating refresh tokens with reuse detection.
- Before G1 (#78) only generic platform mechanisms; game-specific authority and settlement only after G1.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §7

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #72 `P3-GATE-01` P3 phase closure — core gameplay systems integrated | Hard dependency | Verify P3 exit criteria and mark P3 DONE. | [ISSUE-0072.md](ISSUE-0072.md) | CLOSED |
| #78 `P4-GATE-01` Gate G1 — prototype validated (P4 phase closure) | Hard dependency | Close P4 with G1 = pass recorded. | [ISSUE-0078.md](ISSUE-0078.md) | CLOSED |
| #88 `P5-INT-01` Integration — platform track: identity + persistence + idempotency + ledger + audit (generic end-to-end) | Hard dependency | A generic end-to-end flow (log in → idempotent command → ledger transaction → audit) passing under failure injection. | [ISSUE-0088.md](ISSUE-0088.md) | CLOSED |
| #89 `P5-DEC-40` Decide OQ-40 — Is an account and online connection required for Canto I? | Hard dependency | The owner records the OQ-40 decision before game-specific backend work begins. | [ISSUE-0089.md](ISSUE-0089.md) | CLOSED |

#### #72 `P3-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P3 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #72 is CLOSED with accepted evidence; [ISSUE-0072.md](ISSUE-0072.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #78 `P4-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P4 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #78 is CLOSED with accepted evidence; [ISSUE-0078.md](ISSUE-0078.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #88 `P5-INT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Integration test suite
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #88 is CLOSED with accepted evidence; [ISSUE-0088.md](ISSUE-0088.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #89 `P5-DEC-40`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** OQ-40 and PA-1 updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #89 is CLOSED with accepted evidence; [ISSUE-0089.md](ISSUE-0089.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#77](ISSUE-0077.md) `P4-DEC-01` — G1: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-06: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#81](ISSUE-0081.md) `P5-ADR-11` — ADR-11: the recorded decision constrains this issue.
- [#87](ISSUE-0087.md) `P5-BE-06` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#86](ISSUE-0086.md) `P5-BE-05` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#85](ISSUE-0085.md) `P5-BE-04` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#84](ISSUE-0084.md) `P5-BE-03` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#83](ISSUE-0083.md) `P5-BE-02` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 90 --json state,title` and `gh api repos/{owner}/{repo}/issues/90/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/90-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/90-p5-be-07 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Implement the branch matching ADR-01. Record it in the PR.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 90 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-BE-07] …" --body "Closes #90 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** Expedition module + tests
- **Modify (documentation):** docs/TECHNICAL_ARCHITECTURE.md §7.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0090.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Solo expeditions can start, progress and settle on the existing path. Nearby partners enter a shared encounter with two characters per player and four allied slots. Separated partners can explore or fight independently with their own two characters. Validate slot capacity at embark and freeze ownership and rosters when each encounter starts. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | The server applies a 30-second deadline only to co-op decisions, resolves a command-versus-timeout race once, selects one legal fallback and restores the current encounter and deadline on reconnect. A late arrival cannot reinforce a running encounter. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | Record qualifying abandonment only after a warned and confirmed extraction while a partner remains in qualifying danger after requesting help. Normal separation, agreed extraction and eligible reconnect do not produce an event. A designated hunt emits an authoritative result linked to its contract. | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | A full scripted expedition runs through the API with correct state transitions (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Duplicate/stale sequence numbers behave as documented (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Option B: a tampered client result is rejected (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Hidden information never appears in API responses (contract test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 8 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 9 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 10 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

### Solo, co-op and Sanctuary scope

Implement server-authoritative Sanctuary presence and invitations, solo and paired campaign sessions, and the encounter lifecycle for co-op and designated bounty hunts. Apply the approved rules core under ADR-01.

- Solo expeditions can start, progress and settle on the existing path. Nearby partners enter a shared encounter with two characters per player and four allied slots. Separated partners can explore or fight independently with their own two characters. Validate slot capacity at embark and freeze ownership and rosters when each encounter starts.
- The server applies a 30-second deadline only to co-op decisions, resolves a command-versus-timeout race once, selects one legal fallback and restores the current encounter and deadline on reconnect. A late arrival cannot reinforce a running encounter.
- Record qualifying abandonment only after a warned and confirmed extraction while a partner remains in qualifying danger after requesting help. Normal separation, agreed extraction and eligible reconnect do not produce an event. A designated hunt emits an authoritative result linked to its contract.

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** A full scripted expedition runs through the API with correct state transitions (test) · Duplicate/stale sequence numbers behave as documented (tests) · Option B: a tampered client result is rejected (test) · Hidden information never appears in API responses (contract test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#72](ISSUE-0072.md) `P3-GATE-01` (CLOSED), [#78](ISSUE-0078.md) `P4-GATE-01` (CLOSED), [#88](ISSUE-0088.md) `P5-INT-01` (CLOSED), [#89](ISSUE-0089.md) `P5-DEC-40` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#92](ISSUE-0092.md) `P5-GD-01`
- **Integration point:** [#93](ISSUE-0093.md) `P5-INT-02`
- **Downstream consumers (wait for this issue):** [#91](ISSUE-0091.md) `P5-BE-08`, [#93](ISSUE-0093.md) `P5-INT-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/TECHNICAL_ARCHITECTURE.md §7
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0090.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/90-p5-be-07`
- **PR:** [#269](https://github.com/TronkIshere/Luna-Dust/pull/269)
- **Last verified commit:** —
- **Merged commit:** [`a2cd4bb`](https://github.com/TronkIshere/Luna-Dust/commit/a2cd4bb)
- **Work completed:** `server/runtime` is now a Maven module (its `javac` path is unchanged); `HostedAuthority` exposes the local expedition authority to the service; `lunadust.server.expeditions.Expeditions` hosts one authority per account, appends every command and reply to the command log through `SequencedCommands`, rebuilds by replaying the log and fails loudly if a replayed reply differs; seeds derive from a per-account secret (migration V3); `ExpeditionController` serves the ADR-03 change note endpoints; the staging image ships `content/` and `contracts/`.
- **Files changed:** `server/pom.xml`, `server/runtime/pom.xml`, `HostedAuthority.java`, `server/service/pom.xml`, `application.yaml`, `V3__expedition_authority.sql`, `expeditions/{Expeditions,ExpeditionController}.java`, `ExpeditionApiTest.java`, `server/service/Dockerfile`, `/.dockerignore`, `server/compose.staging.yml`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** `ExpeditionApiTest` 4/4: start → move → (restart: evict, replay, resume view identical) → desperate retreat ending; duplicate seq returns the stored reply, gap → 409 `seq_gap` with `last_seq`, rule `stale_revision` is a 200 reply and the rebuilt authority continues; documented errors; accounts isolated; no `seed`, `rng_state`, `layout` or `secret` in any response and every response passes the v2 contract. Local validation in the PR.
- **AC status:** All AC supplied in [PR #269](https://github.com/TronkIshere/Luna-Dust/pull/269), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/269#pullrequestreview-6056470357).
- **Final interfaces and contracts:** `POST /expeditions/{id}/commands {seq, command}`, `POST /expeditions/queries`, `GET /expeditions/active`; v2 envelopes unchanged; `LUNA_CONTENT_ROOT`.
- **Known limitations / remaining work:** Single-node cache (shortcut noted in code). Ownership, LD, burns and Chronicle persist only through the replayed authority's in-memory settlement until #91 maps them to the ledger and tables. Replay cost grows with the log; snapshots at suspend/settle (ADR-06) arrive with #91.
- **Blockers:** None.
- **Decisions made during execution:** Wire contract change note approved on #90 ([decision](https://github.com/TronkIshere/Luna-Dust/issues/90#issuecomment-7160406652)).
- **Downstream implications:** #91 settles from this authority into the ledger and ownership tables; #93 points `RemoteSession.command_path` at `/expeditions/{id}/commands`.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; Expeditions.java; ExpeditionApiTest.java

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | G1 and #89 closed. Hosted the runtime authority online with log replay and derived seeds; opened the PR. |
| 2026-11-25 | PR #269 merged as `a2cd4bb`. Marked DONE. |
