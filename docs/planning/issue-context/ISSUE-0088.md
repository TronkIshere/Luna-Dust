<!-- issue-context
issue: 88
key: P5-INT-01
schema: 1
generated: 2026-11-25
-->
# Issue #88 — P5-INT-01: execution context

> Execution and handoff packet for [#88](https://github.com/TronkIshere/Luna-Dust/issues/88). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 88 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#88](https://github.com/TronkIshere/Luna-Dust/issues/88) |
| Title | [P5-INT-01] Integration — platform track: identity + persistence + idempotency + ledger + audit (generic end-to-end) |
| Key | `P5-INT-01` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Generic platform modules must work together before game-specific authority is added.
- **Expected result:** A generic end-to-end flow (log in → idempotent command → ledger transaction → audit) passing under failure injection.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#93](ISSUE-0093.md) `P5-INT-02` (integration/acceptance checkpoint).

**Included**

- A test-only command exercising all platform modules

**Excluded**

- Gameplay semantics

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #84 `P5-BE-03` Identity — accounts, authentication, token refresh, rate limiting (per ADR-11) | Hard dependency | Working account registration and login, session tokens with rotation, and rate limits. | [ISSUE-0084.md](ISSUE-0084.md) | CLOSED |
| #85 `P5-BE-04` Generic command log, idempotency keys and deduplication infrastructure (effectively-once) | Hard dependency | Reusable infrastructure ensuring retried or duplicated requests have no duplicate effect. | [ISSUE-0085.md](ISSUE-0085.md) | CLOSED |
| #86 `P5-BE-05` Generic double-entry ledger mechanism (no game economy rules) | Hard dependency | A ledger module enforcing double-entry invariants and idempotent transactions. | [ISSUE-0086.md](ISSUE-0086.md) | CLOSED |
| #87 `P5-BE-06` Audit log and administrative access baseline | Hard dependency | An append-only audit log and an admin role restricted by authorization. | [ISSUE-0087.md](ISSUE-0087.md) | CLOSED |

#### #84 `P5-BE-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Identity module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #84 is CLOSED with accepted evidence; [ISSUE-0084.md](ISSUE-0084.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #85 `P5-BE-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Infrastructure module + failure-injection tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #85 is CLOSED with accepted evidence; [ISSUE-0085.md](ISSUE-0085.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #86 `P5-BE-05`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Ledger module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #86 is CLOSED with accepted evidence; [ISSUE-0086.md](ISSUE-0086.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #87 `P5-BE-06`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Audit module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #87 is CLOSED with accepted evidence; [ISSUE-0087.md](ISSUE-0087.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

**Integration contract:** this issue combines the outputs of [#84](ISSUE-0084.md) `P5-BE-03`, [#85](ISSUE-0085.md) `P5-BE-04`, [#86](ISSUE-0086.md) `P5-BE-05`, [#87](ISSUE-0087.md) `P5-BE-06`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 88 --json state,title` and `gh api repos/{owner}/{repo}/issues/88/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/88-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/88-p5-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 88 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-INT-01] …" --body "Closes #88 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Integration test suite
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0088.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The end-to-end flow passes in CI against real PostgreSQL | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Crash/duplicate injection during the flow causes no duplicate ledger effects (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Every step is visible in the audit log | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** The end-to-end flow passes in CI against real PostgreSQL · Crash/duplicate injection during the flow causes no duplicate ledger effects (test) · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#84](ISSUE-0084.md) `P5-BE-03` (CLOSED), [#85](ISSUE-0085.md) `P5-BE-04` (CLOSED), [#86](ISSUE-0086.md) `P5-BE-05` (CLOSED), [#87](ISSUE-0087.md) `P5-BE-06` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#93](ISSUE-0093.md) `P5-INT-02`
- **Downstream consumers (wait for this issue):** [#90](ISSUE-0090.md) `P5-BE-07`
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
- [ ] Merging the upstream PRs alone does NOT satisfy this issue. The combined AC above must pass on the integrated build.
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0088.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `integration/88-p5-int-01`
- **PR:** [#254](https://github.com/TronkIshere/Luna-Dust/pull/254)
- **Last verified commit:** `23c99d1` on master (all P5 platform PRs merged); each PR head passed local validation 6/6 (output in the PR comments).
- **Merged commit:** [`23c99d1`](https://github.com/TronkIshere/Luna-Dust/commit/23c99d1)
- **Work completed:** `PlatformFlowTest`: a test-only `POST /test/platform-command` runs login → `Idempotency` → `Ledger.post` → `AuditLog` over HTTP on real PostgreSQL, with sequential, concurrent, crash-before-commit and lost-response injection. Integration found and fixed a defect in #85: the first reply and later duplicates differed byte-wise (raw vs `jsonb` form); `Idempotency` and `SequencedCommands` now return the stored form every time, and `EffectivelyOnceTest` asserts byte-identical replays.
- **Files changed:** `platform/PlatformFlowTest.java` (test), `persistence/Idempotency.java`, `persistence/SequencedCommands.java`, `persistence/EffectivelyOnceTest.java`, this §M.
- **Tests run and results:** Local validation: all steps PASS (output in the PR). `PlatformFlowTest` 3/3: end-to-end flow with audit steps `account.registered`, `auth.login`, `test.platform_command <tx>`; 100 injected runs via HTTP → 100 ledger transactions, balance 1,000, 100 audit rows, empty reconciliation; 401, `idempotency_key_required`, `idempotency_key_reused`. Every earlier suite passes in the same build.
- **AC status:** All AC supplied in [PR #254](https://github.com/TronkIshere/Luna-Dust/pull/254), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/254#pullrequestreview-6054834428).
- **Final interfaces and contracts:** No new production interface. `Idempotency.execute` and `SequencedCommands.apply` now return the stored (`jsonb`-normalised) body on the first call too.
- **Known limitations / remaining work:** The platform command is test-only by design (no gameplay before G1). Crashes are in-process aborts; E-10 covers JVM halts.
- **Blockers:** None.
- **Decisions made during execution:** None.
- **Downstream implications:** P5 platform track is integrated. #90/#91 (after G1) reuse these modules; clients must treat response bodies as JSON, not compare raw strings with their request.
- **Next exact action:** None for this issue. The P5 authority track (#89–#98) waits for G1 (#78).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; PlatformFlowTest.java; §M of #83–#87

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#84–#87 closed). Built the platform end-to-end suite, fixed byte-identical replay in #85's code; opened the PR. |
| 2026-11-25 | PR #254 merged as `23c99d1`. Marked DONE. |
