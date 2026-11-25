<!-- issue-context
issue: 82
key: P5-BE-01
schema: 1
generated: 2026-11-25
-->
# Issue #82 — P5-BE-01: execution context

> Execution and handoff packet for [#82](https://github.com/TronkIshere/Luna-Dust/issues/82). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 82 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#82](https://github.com/TronkIshere/Luna-Dust/issues/82) |
| Title | [P5-BE-01] Java backend service skeleton, environments and CI/CD (framework per ADR-08) |
| Key | `P5-BE-01` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Java backend |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Generic platform work that may start before G1.
- **Expected result:** A deployable backend skeleton with local, staging and CI pipelines.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#88](ISSUE-0088.md) `P5-INT-01` (integration/acceptance checkpoint).

**Included**

- Module skeleton, health endpoint, configuration, structured logging, local Docker Compose, staging environment, CI build and test

**Excluded**

- Gameplay logic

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
| #79 `P5-ADR-08` Decide ADR-08 (final) and ADR-09 (online) — Java framework, backend structure and online transport (P5 platform-track start) | Hard dependency | A recorded framework, build tool and module structure for the Java backend. | [ISSUE-0079.md](ISSUE-0079.md) | CLOSED |

#### #79 `P5-ADR-08`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-09 online-transport decision recorded; ADR-08 final decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #79 is CLOSED with accepted evidence; [ISSUE-0079.md](ISSUE-0079.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#26](ISSUE-0026.md) `P1-BE-E11` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#25](ISSUE-0025.md) `P1-BE-E10` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#13](ISSUE-0013.md) `P1-BE-R4` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/DEVELOPMENT_ENVIRONMENT.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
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
2. Verify readiness on GitHub: `gh issue view 82 --json state,title` and `gh api repos/{owner}/{repo}/issues/82/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/82-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/82-p5-be-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 82 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-BE-01] …" --body "Closes #82 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** server/ skeleton, CI/CD workflow, environment docs
- **Modify (documentation):** docs/DEVELOPMENT_ENVIRONMENT.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0082.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | CI builds and tests the service on every push | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Staging deploy succeeds from CI, and the health endpoint responds (evidence) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Configuration contains no secrets in the repository (check) | Inspection for absence (code/config search) | The search command used and its empty result, plus reviewer confirmation | Nothing prohibited is found anywhere in the change |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** CI builds and tests the service on every push · Staging deploy succeeds from CI, and the health endpoint responds (evidence)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#79](ISSUE-0079.md) `P5-ADR-08` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#83](ISSUE-0083.md) `P5-BE-02`
- **Integration point:** [#88](ISSUE-0088.md) `P5-INT-01`
- **Downstream consumers (wait for this issue):** [#83](ISSUE-0083.md) `P5-BE-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/DEVELOPMENT_ENVIRONMENT.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0082.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/82-p5-be-01`
- **PR:** [#246](https://github.com/TronkIshere/Luna-Dust/pull/246)
- **Last verified commit:** `85b1497` on master, local validation 6/6 PASS.
- **Merged commit:** [`85b1497`](https://github.com/TronkIshere/Luna-Dust/commit/85b1497)
- **Work completed:** Maven multi-module build (`server/pom.xml`, Spring Boot 4.1.3 parent, Java 25) with the Maven Wrapper; `server/rules` as a framework-free Maven module in place; `server/service` Spring Boot app with `/actuator/health` (only exposed endpoint), problem+json errors, ECS structured logging and env-overridable non-secret config; Dockerfile (Temurin 25 JRE by digest, non-root) and `server/compose.staging.yml` local staging on 127.0.0.1:18080; new validation step that builds, tests, starts staging and requires health UP.
- **Files changed:** `server/pom.xml`, `server/rules/pom.xml`, `server/service/**`, `server/compose.staging.yml`, `server/mvnw`, `server/mvnw.cmd`, `server/.mvn/wrapper/maven-wrapper.properties`, `scripts/ci/validate_local.py`, `scripts/ci/test_validate_local.py`, `docs/DEVELOPMENT_ENVIRONMENT.md` §1, §2, §4.7, `docs/planning/execution/GITHUB_WORKFLOW.md` §5.2, `.gitignore`, `.gitattributes`, this §M.
- **Tests run and results:** Local validation on the PR head `d6e0b5a`: 6/6 PASS ([output](https://github.com/TronkIshere/Luna-Dust/pull/246#issuecomment-7157012406)), including `LunaDustServerTest` 4/4, `BackendStepTest` 4/4 and staging `GET /actuator/health` 200 UP; on master `85b1497`: 6/6 PASS.
- **AC status:** AC 1–6 supplied in [PR #246](https://github.com/TronkIshere/Luna-Dust/pull/246), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/246#pullrequestreview-6054043709).
- **Final interfaces and contracts:** Build: `server/mvnw -B -ntp verify`. Service: `lunadust.server.LunaDustServer`, `GET /actuator/health`, errors as `application/problem+json`, port from `PORT`. Staging: `docker compose -f server/compose.staging.yml up -d --build` on 127.0.0.1:18080. No shared contract touched.
- **Known limitations / remaining work:** No database or authentication (ADR-06/ADR-11 are not upstream; #83 and #84 add them). Staging is local, not hosted. `server/runtime` and the prototype package still build with `javac`. `mvnw` is untested on Linux in this session.
- **Blockers:** None.
- **Decisions made during execution:** Spring Boot 4.1.3. Staging is local Docker Compose, recorded on the owner's behalf by a team member under delegation. [Decision](https://github.com/TronkIshere/Luna-Dust/issues/82#issuecomment-7156916843)
- **Downstream implications:** #83 adds PostgreSQL, Flyway and Testcontainers to `server/service` and extends the staging compose with a database; #84 adds Spring Security. Feature packages go under `lunadust.server`.
- **Next exact action:** #83 adds PostgreSQL, Flyway and Testcontainers to `server/service`.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; DEVELOPMENT_ENVIRONMENT §4.7; the ADR-08 record

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#79 closed). Built the Maven/Spring Boot skeleton, local staging and the backend validation step; opened the PR. |
| 2026-11-25 | PR #246 merged as `85b1497`; master validation 6/6 PASS. Marked DONE and notified #83. |
