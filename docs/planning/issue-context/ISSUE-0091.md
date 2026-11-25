<!-- issue-context
issue: 91
key: P5-BE-08
schema: 1
generated: 2026-11-25
-->
# Issue #91 — P5-BE-08: execution context

> Execution and handoff packet for [#91](https://github.com/TronkIshere/Luna-Dust/issues/91). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 91 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) |
| Title | [P5-BE-08] Settlement and ownership — effectively-once expedition settlement with ledger, items, deaths, Chronicle |
| Key | `P5-BE-08` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Java backend |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Settlement finalises deaths, burns, loot, Luna Dust and progress. It must never duplicate effects (ADR-07 part 2).
- **Expected result:** Settlement as one atomic, resumable, idempotent operation keyed by expedition.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#93](ISSUE-0093.md) `P5-INT-02` (integration/acceptance checkpoint).

**Included**

- Implement Sanctuary direct barter and LD sales, settle expedition results against the correct accounts, and record and pay eligible bounty contracts through the existing ledger and ownership layer.
- Character and inventory ownership, item loss/burn per the confirmed P4 rules, LD via the ledger, Chronicle entries, Week advance, unlocks

**Excluded**

- Economy expansion (Bound Dust, emission controls)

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
| #86 `P5-BE-05` Generic double-entry ledger mechanism (no game economy rules) | Hard dependency | A ledger module enforcing double-entry invariants and idempotent transactions. | [ISSUE-0086.md](ISSUE-0086.md) | CLOSED |
| #90 `P5-BE-07` Expedition lifecycle service — create, lock, commands with sequence numbers, suspend/resume (per ADR-01) | Hard dependency | Server-side expedition lifecycle using the P5 infrastructure. | [ISSUE-0090.md](ISSUE-0090.md) | CLOSED |

#### #86 `P5-BE-05`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Ledger module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #86 is CLOSED with accepted evidence; [ISSUE-0086.md](ISSUE-0086.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #90 `P5-BE-07`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Expedition module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #90 is CLOSED with accepted evidence; [ISSUE-0090.md](ISSUE-0090.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-06: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#81](ISSUE-0081.md) `P5-ADR-11` — ADR-11: the recorded decision constrains this issue.
- [#87](ISSUE-0087.md) `P5-BE-06` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#85](ISSUE-0085.md) `P5-BE-04` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#84](ISSUE-0084.md) `P5-BE-03` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#83](ISSUE-0083.md) `P5-BE-02` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#82](ISSUE-0082.md) `P5-BE-01` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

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
| ADR-11 | Authentication approach | [#81](ISSUE-0081.md) `P5-ADR-11` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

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
2. Verify readiness on GitHub: `gh issue view 91 --json state,title` and `gh api repos/{owner}/{repo}/issues/91/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/91-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/91-p5-be-08 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 91 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-BE-08] …" --body "Closes #91 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Settlement module + failure tests
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0091.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Trade checks confirmation, ownership, capacity, balance and item locks. An edited offer clears both confirmations. Ownership, any required unequip and LD transfer commit together, with consistent results after cancellation, disconnect, retries or races. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Shared and separate encounter results settle once per player account with no duplicated loot, rewards or losses. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | One verified abandonment event opens at most one contract. Only an eligible hunt victory can pay a capped LD reward from the bounty budget, once per contract. Reject duplicate and ineligible claims and enforce repeat-pair limits. Hunts preserve characters and gear. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Crash at any step of settlement followed by a retry yields exactly the same final state (failure-injection test across all steps) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Duplicate settlement requests produce no additional ledger entries or item changes (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Every row of the item-loss and endings tables is covered by a server-side test | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 8 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 9 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

### Solo, co-op and Sanctuary scope

Implement Sanctuary direct barter and LD sales, settle expedition results against the correct accounts, and record and pay eligible bounty contracts through the existing ledger and ownership layer.

- Trade checks confirmation, ownership, capacity, balance and item locks. An edited offer clears both confirmations. Ownership, any required unequip and LD transfer commit together, with consistent results after cancellation, disconnect, retries or races.
- Shared and separate encounter results settle once per player account with no duplicated loot, rewards or losses.
- One verified abandonment event opens at most one contract. Only an eligible hunt victory can pay a capped LD reward from the bounty budget, once per contract. Reject duplicate and ineligible claims and enforce repeat-pair limits. Hunts preserve characters and gear.

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** Crash at any step of settlement followed by a retry yields exactly the same final state (failure-injection test across all steps) · Duplicate settlement requests produce no additional ledger entries or item changes (test) · Every row of the item-loss and endings tables is covered by a server-side test
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#86](ISSUE-0086.md) `P5-BE-05` (CLOSED), [#90](ISSUE-0090.md) `P5-BE-07` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0091.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/91-p5-be-08`
- **PR:** [#270](https://github.com/TronkIshere/Luna-Dust/pull/270)
- **Last verified commit:** —
- **Merged commit:** [`3115610`](https://github.com/TronkIshere/Luna-Dust/commit/3115610)
- **Work completed:** `Settlements` projects the authority's GDD §9 receipt in the same transaction as the ending command: `settlements` row, LD via `Ledger.post` (keyed per expedition), Chronicle death entries, item burns and an audit row; migration V4 (append-only tables); D-21 confirmed in the register.
- **Files changed:** `V4__settlement.sql`, `expeditions/{Settlements,Expeditions}.java`, `expeditions/SettlementTest.java`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-21), `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** `SettlementTest` 4/4: every GDD §9 endings row settled with the right LD, deaths and burns; duplicates change nothing and create one ledger transaction; a crash after each of the 5 steps leaves nothing and the retry equals a clean run; through the API, a crash before commit returns `internal_error`, the retry settles once and a duplicate delivery returns the stored reply. Local validation in the PR.
- **AC status:** All AC supplied in [PR #270](https://github.com/TronkIshere/Luna-Dust/pull/270), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/270#pullrequestreview-6056557389).
- **Final interfaces and contracts:** Tables `settlements`, `chronicle_entries`, `item_burns`; ledger accounts `system:luna-dust-emission`, `player:<account>`; audit action `expedition.settled`.
- **Known limitations / remaining work:** Roster and inventory between expeditions are owned by the replayed authority (event-sourced from the command log), not by row-per-character tables; snapshots to bound replay length are not built. The rules for each ending are tested in `ExpeditionConsequencesTest`; this issue tests their projection.
- **Blockers:** None.
- **Decisions made during execution:** D-21 confirmed ([decision](https://github.com/TronkIshere/Luna-Dust/issues/91#issuecomment-7160407096)).
- **Downstream implications:** #93 shows settlement results online; #94 adds crash-mid-settlement and reconciliation checks online.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; Settlements.java; SettlementTest.java

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#90 closed). Built the effectively-once settlement projection and confirmed D-21; opened the PR. |
| 2026-11-25 | PR #270 merged as `3115610`. Marked DONE. |
