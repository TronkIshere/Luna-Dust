<!-- issue-context
issue: 308
key: P6-BE-02
schema: 1
generated: 2026-11-27
-->
# Issue #308 — P6-BE-02: execution context

> Execution and handoff packet for [#308](https://github.com/TronkIshere/Luna-Dust/issues/308). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 308 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#308](https://github.com/TronkIshere/Luna-Dust/issues/308) |
| Title | [P6-BE-02] Direct trade in Sanctuary — barter and LD sales with atomic server commit (deferred from P5 §6.1) |
| Key | `P6-BE-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Online co-op |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-27 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P5 closed on 2026-11-25 without the two-client and bounty scope that `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` §6.1–§6.2 now specify. By owner ruling on 2026-11-26 it is built in P6. Slice 2 of §6.1 and ECONOMY_AND_ITEMS §2.1: two present players barter or sell eligible gear for in-game LD.
- **Expected result:** Trades commit exactly once, or not at all, under every failure.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Offer, edit, confirm and cancel flow, with both sides shown the exact offer; changes invalidate both confirmations
- Atomic inventory and LD transfer with capacity, ownership, balance and item-lock checks (ADR-06, ADR-07 part 2)
- Equipped eligible gear may be offered and unequipped as part of the transfer; expedition gear and bound items are ineligible
- Client trade window per spec §4.4–§4.5

**Excluded**

- Canto I content (other P6 issues)
- Public marketplace listings, wallets, chain (P9)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Java backend (C-13). Framework and structure: ADR-08 (tentative in #37, final in #79); persistence ADR-06 (#80); authentication ADR-11 (#81) ([TECHNICAL_ARCHITECTURE §5–§7](../../TECHNICAL_ARCHITECTURE.md)).
- PostgreSQL is authoritative; Redis only for caches, rate limits and locks. No hard deletes of characters, items, Chronicles or ledger rows.
- Effectively-once outcomes: transactions, sequence numbers, idempotency keys, stored responses and resumable settlement. Exactly-once execution is not assumed (ADR-07).
- REST/JSON; `POST /expeditions/{id}/commands {seq, command}` (duplicate seq returns the stored result, a gap returns 409 with `last_seq`); problem+json errors with stable codes; short-lived access tokens + rotating refresh tokens with reuse detection.
- Before G1 (#78) only generic platform mechanisms; game-specific authority and settlement only after G1.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ECONOMY_AND_ITEMS.md](../../ECONOMY_AND_ITEMS.md) — §2.1

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #289 `P6-RL-03` Canto I items and equipment with lore text — 20–25 items, schema lore field, pack validation | Hard dependency | The first item set is playable, tradeable where eligible, and shows its lore. | [ISSUE-0289.md](ISSUE-0289.md) | CLOSED |
| #307 `P6-BE-01` Shared Sanctuary — authoritative presence, avatars, invitations and the solo path (deferred from P5 §6.1) | Hard dependency | Two Godot clients share the Sanctuary through the Java backend, and a solo player still completes the campaign alone. | [ISSUE-0307.md](ISSUE-0307.md) | CLOSED |

#### #289 `P6-RL-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Item content and schema change, with migration notes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #289 is CLOSED with accepted evidence; [ISSUE-0289.md](ISSUE-0289.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #307 `P6-BE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Server and client changes, contract update, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #307 is CLOSED with accepted evidence; [ISSUE-0307.md](ISSUE-0307.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-06: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#81](ISSUE-0081.md) `P5-ADR-11` — ADR-11: the recorded decision constrains this issue.
- [#91](ISSUE-0091.md) `P5-BE-08` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#90](ISSUE-0090.md) `P5-BE-07` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#87](ISSUE-0087.md) `P5-BE-06` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#86](ISSUE-0086.md) `P5-BE-05` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#85](ISSUE-0085.md) `P5-BE-04` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-27); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` — EXISTS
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
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 308 --json state,title` and `gh api repos/{owner}/{repo}/issues/308/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/308-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/308-p6-be-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/security-audit` for duplication and race exploits, `/balance-check` (economy) for trade volume, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 308 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-BE-02] …" --body "Closes #308 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ECONOMY_AND_ITEMS.md`.
- **Create / deliver:** Server and client changes, ledger entries, tests
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0308.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A barter and an LD sale between two Godot clients update both inventories and the ledger (recorded run) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | Edited offers, cancellation, stale ownership, insufficient balance or capacity, disconnect before commit and duplicate confirmation leave a consistent result (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Ledger reconciliation shows 0 discrepancies (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** Edited offers, cancellation, stale ownership, insufficient balance or capacity, disconnect before commit and duplicate confirmation leave a consistent result (tests) · Ledger reconciliation shows 0 discrepancies (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#289](ISSUE-0289.md) `P6-RL-03` (CLOSED), [#307](ISSUE-0307.md) `P6-BE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0308.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27 ICT
- **Branch:** `feature/308-p6-be-02`, started at `eb609d87722ceaa68ff4dde1972a0ccbef32d055` and rebased onto `f153219334d4eac8865bf5cfeb44945ab1879b7d`
- **PR:** [#361](https://github.com/TronkIshere/Luna-Dust/pull/361)
- **Last verified commit:** `7581b738c3ce2724d82eb2182717031519787320` on master, 12/12 PASS in 299.9 s. PR head `808b05dc4a037c1eec343ccb650e07f1a9d0f2ee` passed all 12 checks in 310.2 s. GitHub showed #289 and #307 CLOSED before branch start. The [checklist](https://github.com/TronkIshere/Luna-Dust/pull/361#issuecomment-7222736363) and the [independent review](https://github.com/TronkIshere/Luna-Dust/pull/361#issuecomment-7222693477) record the exact head.
- **Merged commit:** [`7581b738c3ce2724d82eb2182717031519787320`](https://github.com/TronkIshere/Luna-Dust/commit/7581b738c3ce2724d82eb2182717031519787320), squash-merged 2026-11-27 23:00 ICT.
- **Work completed:** Sanctuary UI for two-sided barter and LD sales. A single JDBC transaction records final offer, both inventory effects, the idempotency response, and any LD posting. Both clients can review the exact revision and see a committed receipt.
- **Files changed:** `game/src/ui/sanctuary_trade.gd`, `game/src/ui/shared_sanctuary.gd`, EN/VI strings, paired export driver and test, `server/service/src/main/java/lunadust/server/trade/`, migration `V13__sanctuary_trades.sql`, and hosted company replay, ledger and sequencing integration.
- **Tests run and results:** `TradeApiTest` passed all six real PostgreSQL tests. The Godot trade test passed nine assertions. Both exported clients saw the same barter and sale receipts and PostgreSQL reconciled with zero discrepancies. Both mandatory suites produced Windows and Linux release exports. Master staging matched the exported client across three expeditions, one death, six burns, 48 LD and zero ledger discrepancies. The first master attempt stopped during Godot import in its backend step. The full retry on the same squash passed after the normal Godot import completed. See [test detail and recording](../phases/evidence/P6_BE02_TRADE.md).
- **AC status:** 4/4 verified. AC1 has the paired Windows recording, AC2 and AC3 passed the focused real PostgreSQL suite, and AC4 passed the mandatory exact-head and master checks.
- **Final interfaces and contracts:** Additive `/sanctuary/trades/v1` authenticated collection lists participant active offers and up to ten recent outcomes. `GET /inventory`, participant `GET /{id}` and `POST /{id}/{accept,edit,confirm,cancel}` are scoped to the caller. Mutations use `Idempotency-Key` and exact revision, except inviting via `POST` with `to`. Contributions use `gear`, `supplies` (`item_id`, `quantity`), and integer `ld`. Terminal phases are `committed`, `cancelled`, and `invalidated`. Final confirmation revalidates both uninterrupted Sanctuary visits. A commit records `trade:<id>` and two account journal effects. Existing v2 request and response envelopes and client sequence numbers stay compatible.
- **Known limitations / remaining work:** #113 exercises trade as part of the authored integrated route. Equipment presentation is tracked in #300.
- **Blockers:** None for #308.
- **Decisions made during execution:** Nguyễn Hữu Trọng approved the versioned trade proposal on 2026-11-27, 18:33–18:45 ICT. [§8 approval record](https://github.com/TronkIshere/Luna-Dust/issues/308#issuecomment-7217697375). V13 adds the trade resource and durable event journal. Events are placed after the last locked account sequence and before the next client command, so legacy clients keep ownership of their sequence numbers. V13 follows V12 from #307 and precedes any later co-op migration from #309.
- **Downstream implications:** #113 can exercise the versioned trade protocol, verify both clients' inventory and LD outcomes and reuse the recording. #309 can reuse numeric paired account locking without adding trade semantics to shared encounter commands.
- **Next exact action:** Reuse the paired runner, receipt contract and reconciliation example in #113.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0289.md, ISSUE-0307.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Implemented the approved Sanctuary trade contract. Exercised both packaged clients and PostgreSQL with the recorded barter and sale. |
| 2026-11-27 | Reviewed and merged #361, verified 12/12 on master, and finalized the downstream integration handoff. |
