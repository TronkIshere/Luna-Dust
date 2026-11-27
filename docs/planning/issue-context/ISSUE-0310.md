<!-- issue-context
issue: 310
key: P6-BE-04
schema: 1
generated: 2026-11-26
-->
# Issue #310 — P6-BE-04: execution context

> Execution and handoff packet for [#310](https://github.com/TronkIshere/Luna-Dust/issues/310). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 310 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#310](https://github.com/TronkIshere/Luna-Dust/issues/310) |
| Title | [P6-BE-04] Abandonment bounties and designated hunts — verified events, bounty board, capped one-time rewards (deferred from P5 §6.2) |
| Key | `P6-BE-04` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Online co-op |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P5 closed on 2026-11-25 without the two-client and bounty scope that `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` §6.1–§6.2 now specify. By owner ruling on 2026-11-26 it is built in P6. §6.2 and GDD §12.2: confirming early extraction while a partner who asked for help stays in qualifying danger opens a bounty contract; a hunter may defeat the wanted player in a designated turn-based hunt.
- **Expected result:** Bounties open only from verified abandonment and pay once.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Freeze and record the danger, assistance and reconnect rules before implementing
- Consequence warning before the extraction is confirmed
- Bounty board in the Sanctuary; hunt eligibility visible before entering the designated hunt area; Sanctuary stays safe
- Capped LD reward once per contract from a bounded budget, ledger entries linked to the event and encounter, repeat-pair limits; no permanent death or item transfer in hunts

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

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §12.2

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #309 `P6-BE-03` Two-player expedition — joint and separate encounters, four-slot rosters, 30-second co-op turns (deferred from P5 §6.1) | Hard dependency | Paired campaign expeditions run end to end on the server, with fair deadlines and correct settlement per account. | [ISSUE-0309.md](ISSUE-0309.md) | OPEN |

#### #309 `P6-BE-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Server, rules and client changes, contract update, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #309 is CLOSED with accepted evidence; [ISSUE-0309.md](ISSUE-0309.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.
- [#79](ISSUE-0079.md) `P5-ADR-08` — ADR-08: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-06: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#81](ISSUE-0081.md) `P5-ADR-11` — ADR-11: the recorded decision constrains this issue.
- [#307](ISSUE-0307.md) `P6-BE-01` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#91](ISSUE-0091.md) `P5-BE-08` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#90](ISSUE-0090.md) `P5-BE-07` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#87](ISSUE-0087.md) `P5-BE-06` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.
- [#86](ISSUE-0086.md) `P5-BE-05` — same workstream (BE): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `server/` (Java backend; layout per ADR-08).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 310 --json state,title` and `gh api repos/{owner}/{repo}/issues/310/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/310-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/310-p6-be-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/security-audit` for farming and collusion, `/balance-check` (economy) for the bounty budget, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 310 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-BE-04] …" --body "Closes #310 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Server and client changes, tests
- **Modify (documentation):** docs/GAME_DESIGN_DOCUMENT.md §12.2.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0310.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Two Godot clients reach the board and resolve a valid hunt that pays once (recorded run) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | A legitimate split, agreed extraction, reconnect, ineligible attack, duplicate claim and repeat-pair farming produce no contract or no extra payout (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Ledger reconciliation shows 0 discrepancies (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** A legitimate split, agreed extraction, reconnect, ineligible attack, duplicate claim and repeat-pair farming produce no contract or no extra payout (tests) · Ledger reconciliation shows 0 discrepancies (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#309](ISSUE-0309.md) `P6-BE-03` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #309.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/GAME_DESIGN_DOCUMENT.md §12.2
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0310.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `feature/310-p6-be-04`
- **PR:** [#374](https://github.com/TronkIshere/Luna-Dust/pull/374)
- **Last verified commit:** `f2566569df4a8af38512faea78d574debed1423c` on master.
- **Merged commit:** `f2566569df4a8af38512faea78d574debed1423c`.
- **Work completed:** Hosted co-op assistance, issued warning and the accepted extraction event create a verified abandonment contract. The Sanctuary board and a temporary turn-based hunt expose owned turns, eligibility and the one-time payout.
- **Files changed:** V16, the co-op service and hosted rules, Sanctuary bounty overlay and translations, PostgreSQL/runtime tests, packaged pairing harness, GDD §12.2.
- **Tests run and results:** Focused hosted and PostgreSQL checks cover expedition danger, scoped warning/consent, a normal split, the reconnect clock, visit changes, ineligible actors, overlapping duplicate claims and decisions, repeated pairs and ledger reconciliation. Exact PR head d45e0dfb905b1e39b9f29826f6d37af21b4afab7 passed 12/12 in 290.1 s, and the master squash passed 12/12 in 283.7 s. Both exports and the three-expedition online loop passed. [Review](https://github.com/TronkIshere/Luna-Dust/pull/374#issuecomment-7229336911) and [pre-merge evidence](https://github.com/TronkIshere/Luna-Dust/pull/374#issuecomment-7229388287).
- **AC status:** 4/4 verified. Acceptance evidence is collected in the [two-client report](../phases/evidence/P6_BE04_BOUNTY.md).
- **Final interfaces and contracts:** `/bounties/v1/board`, `/area`, `/contracts/{id}/claim`, `/hunts/{id}` and `/hunts/{id}/decide`. Expedition assistance uses `/bounties/v1/expeditions/{id}/assistance`. Both partners observe the same issued warning at the current revision. The extraction carries `bounty_confirmation`, and eligible partner consent carries `confirmation`.
- **Known limitations / remaining work:** The repeatable capture starts with a seeded historical incident. The separate PostgreSQL tests exercise its real creation through the hosted flow.
- **Blockers:** None. #309 was accepted and closed.
- **Decisions made during execution:** Campaign operator [approved the technical change note under delegated Owner authority](https://github.com/TronkIshere/Luna-Dust/issues/310#issuecomment-7228432097). The migration follows #290's V15 and precedes the guild profile migration. The first 24 LD budget awards 4 LD per verified contract with one payout per unordered account pair per UTC day.
- **Downstream implications:** #113 can walk through the persistent Sanctuary board and isolated hunt after #310 is accepted. Ordinary expeditions and active hunts are mutually exclusive. Hunt actions never modify a saved combatant or move any items.
- **Next exact action:** Exercise the accepted Sanctuary board and hunt during the #113 integration walkthrough.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0309.md; the documents in §C

### Upstream change notices

- 2026-11-27, [#309](ISSUE-0309.md) records the shared expedition, room and participant identities, separate encounters, authoritative retreat and per-account settlement. Build the bounty boundary on those recorded events.

### Session log

| Date | Session summary |
|---|---|
| — | — |
