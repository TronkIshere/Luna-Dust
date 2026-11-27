<!-- issue-context
issue: 309
key: P6-BE-03
schema: 1
generated: 2026-11-27
-->
# Issue #309 — P6-BE-03: execution context

> Execution and handoff packet for [#309](https://github.com/TronkIshere/Luna-Dust/issues/309). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 309 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#309](https://github.com/TronkIshere/Luna-Dust/issues/309) |
| Title | [P6-BE-03] Two-player expedition — joint and separate encounters, four-slot rosters, 30-second co-op turns (deferred from P5 §6.1) |
| Key | `P6-BE-03` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Online co-op |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-27 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P5 closed on 2026-11-25 without the two-client and bounty scope that `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` §6.1–§6.2 now specify. By owner ruling on 2026-11-26 it is built in P6. Slice 3 of §6.1 and GDD §12.1: each player moves one avatar and commands two characters. Partners within support range share an encounter of four; separated partners fight independently.
- **Expected result:** Paired campaign expeditions run end to end on the server, with fair deadlines and correct settlement per account.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Define and record (under delegation) the support range, the timeout fallback and loot allocation before implementing
- Embark-time four-slot capacity check, frozen participants and command ownership per encounter, no late reinforcement
- 30-second server-clock deadline per co-op decision, a deterministic legal fallback preferring defence, a fresh timer per decision, command-versus-timeout race resolved once and logged in the replay
- Regroup after an encounter or retreat; reconnect restores the current encounter and deadline
- Client countdown and partner presence on the map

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

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §12.1
- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §6

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #307 `P6-BE-01` Shared Sanctuary — authoritative presence, avatars, invitations and the solo path (deferred from P5 §6.1) | Hard dependency | Two Godot clients share the Sanctuary through the Java backend, and a solo player still completes the campaign alone. | [ISSUE-0307.md](ISSUE-0307.md) | CLOSED |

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
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 309 --json state,title` and `gh api repos/{owner}/{repo}/issues/309/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/309-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/309-p6-be-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/team-combat` for the fallback rule, the network-programmer agent, `/regression-suite`, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 309 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-BE-03] …" --body "Closes #309 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`, `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** Server, rules and client changes, contract update, tests
- **Modify (documentation):** docs/GAME_DESIGN_DOCUMENT.md §12.1, docs/TECHNICAL_ARCHITECTURE.md §6.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0309.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Two Godot clients embark together, fight a four-character encounter, split into separate encounters, regroup and fight a later joint encounter (recorded run) | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | Late reinforcement is refused, and a player can command only their own characters (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Successive timeouts apply the fallback, and a reconnect during a turn keeps the deadline (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Loot, losses and settlement apply once to the correct account (test, ledger reconciled) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility verified (contract tests green) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Integration tests against real PostgreSQL (P5 plan: Testcontainers).
- Failure injection: duplicates, concurrency, crash at each step; no duplicate effects, no partial writes.
- **Tests/measurements named by the AC:** Late reinforcement is refused, and a player can command only their own characters (tests) · Successive timeouts apply the fallback, and a reconnect during a turn keeps the deadline (tests) · Loot, losses and settlement apply once to the correct account (test, ledger reconciled) · Contract compatibility verified (contract tests green)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#307](ISSUE-0307.md) `P6-BE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#290](ISSUE-0290.md) `P6-RL-04`, [#310](ISSUE-0310.md) `P6-BE-04`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/GAME_DESIGN_DOCUMENT.md §12.1, docs/TECHNICAL_ARCHITECTURE.md §6
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0309.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27 ICT
- **Branch:** `feature/309-p6-be-03`, rebased onto `019e5531ee3a79270ddf869d7472ffe321e84337`
- **PR:** [#366](https://github.com/TronkIshere/Luna-Dust/pull/366)
- **Last verified commit:** `aa6788f79ba3e354ae37a15afa753a15b3d531c6` on master. GitHub #307 was CLOSED before implementation.
- **Merged commit:** `aa6788f79ba3e354ae37a15afa753a15b3d531c6`.
- **Work completed:** Both players select two Wayfarers in Town. The leader embarks one hosted run. The server freezes each encounter by shared room and availability, protects command and supply ownership, and persists one action per decision. Reconnect restores the same deadline. Each account's receipt, journal effect, ledger and roster release commit together.
- **Files changed:** `/coop/v1` controller, hosted co-op runtime, decision and embark stores, V14, common account replay, Godot Town and co-op decisions, EN/VI strings, focused tests and two-client evidence.
- **Tests run and results:** [Recorded route](../phases/evidence/P6_BE03_COOP.md) passed joint, split, regroup and extraction on two real exported clients. The host kept the single Watch Relic and each account received 12 LD, with two effects and zero discrepancies. Four real PostgreSQL co-op tests, six trade compatibility tests, and nine focused hosted runtime checks passed. Both packaged Windows clients passed again on exact PR head `b6e2aa2ca266caf106ccec4391e04d691ae7a689`. `python -u scripts/ci/validate_local.py` passed 12/12, exit 0, in 297.5 s at PR head and in 292.9 s at the squash. Windows and Linux exports passed. `python scripts/planning/issue_context.py check --issue 309` returned zero errors and zero warnings before merge. [Review](https://github.com/TronkIshere/Luna-Dust/pull/366#issuecomment-7224358632) and [pre-merge evidence](https://github.com/TronkIshere/Luna-Dust/pull/366#issuecomment-7224462534).
- **AC status:** 6/6 verified. [Recorded route, PostgreSQL cases and runtime evidence](../phases/evidence/P6_BE03_COOP.md) cover AC1–4. The exact validated head, Windows and Linux exports, compatibility regressions and master validation above cover AC5–6.
- **Final interfaces and contracts:** `/coop/v1` current, ready, embark, participant view, explore and decide. Exploration uses group `revision`. Combat uses `encounter_id`, `decision_id`, `controlled_ids` and UTC `deadline_at`. V14 records pinned input, immutable events, the active decision and per-account home effects. The shared journal restores V13 and V14 effects in order without advancing solo v2 sequences.
- **Known limitations / remaining work:** Authored pack activation and integrated walkthrough remain in #114 and #113 respectively.
- **Blockers:** None.
- **Decisions made during execution:** Nguyễn Hữu Trọng approved the co-op proposal at 18:33–18:45 ICT on 2026-11-27. [Recorded §8 approval](https://github.com/TronkIshere/Luna-Dust/issues/309#issuecomment-7217697789). Use V14 after Sanctuary trade V13. A shared company event order preserves the order of trade and co-op effects at the same client-owned sequence boundary.
- **Downstream implications:** #290 can bind forced decisions to the owned encounter window. #310 can use the same participant, room and settlement identities. #113 can rerun the paired route and check integration against the active pack.
- **Next exact action:** Use the accepted co-op interface for #290 and #310. Reuse the paired route for #113.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0307.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Integrated shared exploration, four-slot combat, durable deadlines and owned settlement. Two release clients completed the recorded route on the rebased candidate. |
| 2026-11-28 | Review found reduced-survivor persistence and duplicate shared room loot defects. Focused regressions verify both fixes. The paired route passed again with a single Watch Relic and zero ledger discrepancies. |
