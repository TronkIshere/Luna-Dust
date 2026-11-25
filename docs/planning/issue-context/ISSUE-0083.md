<!-- issue-context
issue: 83
key: P5-BE-02
schema: 1
generated: 2026-11-25
-->
# Issue #83 — P5-BE-02: execution context

> Execution and handoff packet for [#83](https://github.com/TronkIshere/Luna-Dust/issues/83). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 83 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#83](https://github.com/TronkIshere/Luna-Dust/issues/83) |
| Title | [P5-BE-02] Persistence foundation — PostgreSQL baseline schema, migrations, integration-test harness (per ADR-06) |
| Key | `P5-BE-02` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Data, persistence and content pipeline |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** All authoritative state lives in PostgreSQL.
- **Expected result:** The migration-managed schema baseline and a real-database integration-test harness.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#88](ISSUE-0088.md) `P5-INT-01` (integration/acceptance checkpoint).

**Included**

- Migrations tooling, baseline tables for accounts, audit, command log and the ledger (generic), Testcontainers harness

**Excluded**

- Game-specific tables before G1 (added in P5-BE-07/08)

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

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #80 `P5-ADR-06` Decide ADR-06 and ADR-07 part 2 — Persistence strategy and effectively-once settlement model | Hard dependency | Recorded persistence and settlement-guarantee decisions. | [ISSUE-0080.md](ISSUE-0080.md) | CLOSED |
| #82 `P5-BE-01` Java backend service skeleton, environments and CI/CD (framework per ADR-08) | Hard dependency | A deployable backend skeleton with local, staging and CI pipelines. | [ISSUE-0082.md](ISSUE-0082.md) | CLOSED |

#### #80 `P5-ADR-06`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-06 and ADR-07 part 2 decisions recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #80 is CLOSED with accepted evidence; [ISSUE-0080.md](ISSUE-0080.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #82 `P5-BE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** server/ skeleton, CI/CD workflow, environment docs
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #82 is CLOSED with accepted evidence; [ISSUE-0082.md](ISSUE-0082.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#26](ISSUE-0026.md) `P1-BE-E11` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#25](ISSUE-0025.md) `P1-BE-E10` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#13](ISSUE-0013.md) `P1-BE-R4` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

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
2. Verify readiness on GitHub: `gh issue view 83 --json state,title` and `gh api repos/{owner}/{repo}/issues/83/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/83-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/83-p5-be-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 83 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-BE-02] …" --body "Closes #83 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Migrations + harness
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0083.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Migrations apply cleanly from an empty database and roll forward in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Integration tests run against real PostgreSQL in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | No hard-delete paths exist for audit and ledger tables (constraint or permission check) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** Migrations apply cleanly from an empty database and roll forward in CI · Integration tests run against real PostgreSQL in CI
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#80](ISSUE-0080.md) `P5-ADR-06` (CLOSED), [#82](ISSUE-0082.md) `P5-BE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#88](ISSUE-0088.md) `P5-INT-01`
- **Downstream consumers (wait for this issue):** [#84](ISSUE-0084.md) `P5-BE-03`, [#85](ISSUE-0085.md) `P5-BE-04`, [#86](ISSUE-0086.md) `P5-BE-05`, [#87](ISSUE-0087.md) `P5-BE-06`, [#95](ISSUE-0095.md) `P5-DATA-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0083.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/83-p5-be-02`
- **PR:** [#249](https://github.com/TronkIshere/Luna-Dust/pull/249)
- **Last verified commit:** `23c99d1` on master (all P5 platform PRs merged); each PR head passed local validation 6/6 (output in the PR comments).
- **Merged commit:** [`d6e37ba`](https://github.com/TronkIshere/Luna-Dust/commit/d6e37ba)
- **Work completed:** Flyway baseline `V1__platform_baseline.sql` (accounts, audit_log, idempotency_records, sequenced_resources, command_log, ledger_accounts, ledger_transactions, ledger_entries) with database triggers that make protected tables append-only or delete-free (SQLSTATE `LD001`) and a non-negative player balance constraint; JDBC + Flyway + PostgreSQL driver in `server/service`; Testcontainers harness `TestDatabase` (`postgres:18.7` as a bean with `@ServiceConnection`); staging compose gains PostgreSQL with a per-run password from local validation.
- **Files changed:** `server/service/pom.xml`, `server/service/src/main/resources/application.yaml`, `server/service/src/main/resources/db/migration/V1__platform_baseline.sql`, `server/service/src/test/java/lunadust/server/{TestDatabase,LunaDustServerTest}.java`, `server/service/src/test/java/lunadust/server/persistence/MigrationTest.java`, `server/compose.staging.yml`, `scripts/ci/validate_local.py`, `scripts/ci/test_validate_local.py`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** Local validation: all steps PASS (output in the PR). `MigrationTest` 4/4 (migrations from empty + no-op re-run, append-only UPDATE/DELETE/TRUNCATE rejected on 4 tables, deletes rejected on 3 tables while status updates work, negative player balance rejected); `LunaDustServerTest` 4/4 on real PostgreSQL; staging health UP with its database.
- **AC status:** All AC supplied in [PR #249](https://github.com/TronkIshere/Luna-Dust/pull/249), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/249#pullrequestreview-6054456301).
- **Final interfaces and contracts:** Schema V1 (tables above); `LD001` = protected-table violation; env `LUNA_DB_URL`, `LUNA_DB_USER`, `LUNA_DB_PASSWORD` (no default); test harness `lunadust.server.TestDatabase`.
- **Known limitations / remaining work:** Crash-durability tests keep Testcontainers defaults; #85 owns failure injection. Game-specific tables wait for #90/#91.
- **Blockers:** None.
- **Decisions made during execution:** Testcontainers image `postgres:18.7` ([decision](https://github.com/TronkIshere/Luna-Dust/issues/83#issuecomment-7157385318)). Protection by triggers rather than role grants, so no database role password is needed in the repository.
- **Downstream implications:** #84 adds refresh-token and login-attempt tables in V2; #85 builds on `idempotency_records`, `sequenced_resources`, `command_log`; #86 on the ledger tables; #87 on `audit_log`.
- **Next exact action:** None for this issue. The P5 authority track (#89–#98) waits for G1 (#78).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; V1__platform_baseline.sql; DEVELOPMENT_ENVIRONMENT §4.7

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#80, #82 closed). Built the Flyway baseline, protected-table triggers and Testcontainers harness; opened the PR. |
| 2026-11-25 | PR #249 merged as `d6e37ba`. Marked DONE. |
