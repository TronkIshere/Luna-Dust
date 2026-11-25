<!-- issue-context
issue: 84
key: P5-BE-03
schema: 1
generated: 2026-11-25
-->
# Issue #84 — P5-BE-03: execution context

> Execution and handoff packet for [#84](https://github.com/TronkIshere/Luna-Dust/issues/84). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 84 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#84](https://github.com/TronkIshere/Luna-Dust/issues/84) |
| Title | [P5-BE-03] Identity — accounts, authentication, token refresh, rate limiting (per ADR-11) |
| Key | `P5-BE-03` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Java backend |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Accounts own characters and items.
- **Expected result:** Working account registration and login, session tokens with rotation, and rate limits.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#88](ISSUE-0088.md) `P5-INT-01` (integration/acceptance checkpoint).

**Included**

- Registration/login, access + refresh tokens with reuse detection, rate limiting, a standard error model

**Excluded**

- Wallet linking (P9)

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
| #81 `P5-ADR-11` Decide ADR-11 — Authentication approach | Hard dependency | A recorded authentication approach. | [ISSUE-0081.md](ISSUE-0081.md) | CLOSED |
| #83 `P5-BE-02` Persistence foundation — PostgreSQL baseline schema, migrations, integration-test harness (per ADR-06) | Hard dependency | The migration-managed schema baseline and a real-database integration-test harness. | [ISSUE-0083.md](ISSUE-0083.md) | CLOSED |

#### #81 `P5-ADR-11`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-11 decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #81 is CLOSED with accepted evidence; [ISSUE-0081.md](ISSUE-0081.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #83 `P5-BE-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Migrations + harness
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #83 is CLOSED with accepted evidence; [ISSUE-0083.md](ISSUE-0083.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-06: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#82](ISSUE-0082.md) `P5-BE-01` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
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
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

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
2. Verify readiness on GitHub: `gh issue view 84 --json state,title` and `gh api repos/{owner}/{repo}/issues/84/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/84-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/84-p5-be-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 84 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-BE-03] …" --body "Closes #84 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Identity module + tests
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0084.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Refresh-token reuse revokes the token family (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Rate limiting rejects excess requests with the documented error (test) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Passwords are stored with the hashing algorithm recorded in ADR-11 (test/inspection) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** Refresh-token reuse revokes the token family (test) · Rate limiting rejects excess requests with the documented error (test) · Passwords are stored with the hashing algorithm recorded in ADR-11 (test/inspection)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#81](ISSUE-0081.md) `P5-ADR-11` (CLOSED), [#83](ISSUE-0083.md) `P5-BE-02` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#85](ISSUE-0085.md) `P5-BE-04`, [#87](ISSUE-0087.md) `P5-BE-06`
- **Integration point:** [#88](ISSUE-0088.md) `P5-INT-01`
- **Downstream consumers (wait for this issue):** [#87](ISSUE-0087.md) `P5-BE-06`, [#88](ISSUE-0088.md) `P5-INT-01`, [#92](ISSUE-0092.md) `P5-GD-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0084.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/84-p5-be-03`
- **PR:** [#250](https://github.com/TronkIshere/Luna-Dust/pull/250)
- **Last verified commit:** `23c99d1` on master (all P5 platform PRs merged); each PR head passed local validation 6/6 (output in the PR comments).
- **Merged commit:** [`9f81a05`](https://github.com/TronkIshere/Luna-Dust/commit/9f81a05)
- **Work completed:** Identity module (`lunadust.server.identity`): registration, login with per-account+IP lockout, HS256 JWT access tokens with a key ID validated by the Spring Security resource server, opaque rotating refresh tokens (SHA-256 at rest) with family revocation on reuse, Argon2id passwords; deny-by-default security chain with problem+json 401/403; shared error model `lunadust.server.web` (ApiException, Problems) adding `code` and `retryable` to every error including framework 404/405 and an `internal_error` fallback; migration V2 (refresh_tokens, login_attempts).
- **Files changed:** `server/service/pom.xml`, `application.yaml`, `db/migration/V2__identity.sql`, `lunadust/server/identity/*`, `lunadust/server/web/*`, tests `ApiClient`, `TestDatabase`, `LunaDustServerTest`, `identity/IdentityTest`, `server/compose.staging.yml`, `scripts/ci/validate_local.py`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** Local validation: all steps PASS (output in the PR). `IdentityTest` 9/9, `LunaDustServerTest` 4/4, `MigrationTest` 4/4.
- **AC status:** All AC supplied in [PR #250](https://github.com/TronkIshere/Luna-Dust/pull/250), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/250#pullrequestreview-6054562163).
- **Final interfaces and contracts:** `POST /auth/register {email,password}` → 201 `{accountId}`; `POST /auth/login` → `{accountId, accessToken, refreshToken, expiresIn}`; `POST /auth/refresh {refreshToken}` → same shape; `GET /auth/me`. JWT claims `iss=luna-dust`, `sub`=account ID, `roles`; header `kid`. IDs are strings. Error codes listed in DEVELOPMENT_ENVIRONMENT §4.7. Env `LUNA_JWT_SECRET` (required), `LUNA_JWT_KEY_ID`.
- **Known limitations / remaining work:** Client IP is the socket address (shortcut until a trusted proxy header in P7). No email verification (owner decision). Rate limiting is the login lockout; a general per-IP request limit is not implemented.
- **Blockers:** None.
- **Decisions made during execution:** Token lifetimes, lockout and sign-up parameters per the [owner decision](https://github.com/TronkIshere/Luna-Dust/issues/84#issuecomment-7157386195).
- **Downstream implications:** #87 adds `/admin/**` endpoints (already restricted to `ROLE_ADMIN`) and audits identity events; #88 uses the login flow; #92 maps these error codes in the client.
- **Next exact action:** None for this issue. The P5 authority track (#89–#98) waits for G1 (#78).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; the ADR-11 record; IdentityService.java

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#81, #83 closed). Built the identity module and the shared problem+json error model; opened the PR. |
| 2026-11-25 | PR #250 merged as `9f81a05`. Marked DONE. |
