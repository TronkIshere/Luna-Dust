<!-- issue-context
issue: 290
key: P6-RL-04
schema: 1
generated: 2026-11-26
-->
# Issue #290 — P6-RL-04: execution context

> Execution and handoff packet for [#290](https://github.com/TronkIshere/Luna-Dust/issues/290). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 290 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#290](https://github.com/TronkIshere/Luna-Dust/issues/290) |
| Title | [P6-RL-04] Fallen-gear recovery — co-op corpse looting and the 60-minute solo recovery window (D-39) |
| Key | `P6-RL-04` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Authoritative rules |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-39 replaces D-06: a partner may loot a dead adventurer's gear in co-op. Gear nobody looted stays on the corpse for 60 real-time minutes after the expedition, recoverable through a same-seed recovery contract; then it burns.
- **Expected result:** Fallen gear moves and burns exactly as D-39 says, decided by the server.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Corpse record (expedition, seed, room, items, expiry) owned by the server
- Co-op looting into the partner's pack, outside combat
- Recovery contract at the Sanctuary while the window is open; burn on expiry
- Ledger and memorial entries

**Excluded**

- Bounty-hunt rules (unchanged: no PvP item transfer)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).
- Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.
- Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.
- Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.
- Expeditions record `rules_version` and `content_version` and finish on the versions they started with.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ECONOMY_AND_ITEMS.md](../../ECONOMY_AND_ITEMS.md) — §3
- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §9

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Hard dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | CLOSED |
| #309 `P6-BE-03` Two-player expedition — joint and separate encounters, four-slot rosters, 30-second co-op turns (deferred from P5 §6.1) | Hard dependency | Paired campaign expeditions run end to end on the server, with fair deadlines and correct settlement per account. | [ISSUE-0309.md](ISSUE-0309.md) | OPEN |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #285 `P6-DEC-38`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #285 is CLOSED with accepted evidence; [ISSUE-0285.md](ISSUE-0285.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #309 `P6-BE-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Server, rules and client changes, contract update, tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #309 is CLOSED with accepted evidence; [ISSUE-0309.md](ISSUE-0309.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#80](ISSUE-0080.md) `P5-ADR-06` — ADR-07: the recorded decision constrains this issue.
- [#66](ISSUE-0066.md) `P3-RL-07` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#64](ISSUE-0064.md) `P3-RL-06` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#61](ISSUE-0061.md) `P3-RL-05` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#60](ISSUE-0060.md) `P3-RL-04` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#57](ISSUE-0057.md) `P3-RL-03` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/ECONOMY_AND_ITEMS.md` — EXISTS
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 290 --json state,title` and `gh api repos/{owner}/{repo}/issues/290/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/290-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/290-p6-rl-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/security-audit` for duplication, transfer and timer exploits, `/regression-suite`, `ponytail:ponytail-review` before merge
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 290 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-RL-04] …" --body "Closes #290 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ECONOMY_AND_ITEMS.md`, `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Server and rules changes with tests
- **Modify (documentation):** docs/GAME_DESIGN_DOCUMENT.md §9, docs/ECONOMY_AND_ITEMS.md §3.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0290.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A partner loot moves each item exactly once, also across reconnects and retries (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Solo gear is recoverable before 60 minutes and burned after, on the server clock (test) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | A wipe opens the same window (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Ledger reconciliation passes for loot, recovery and burn (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** A partner loot moves each item exactly once, also across reconnects and retries (test) · Solo gear is recoverable before 60 minutes and burned after, on the server clock (test) · A wipe opens the same window (test) · Ledger reconciliation passes for loot, recovery and burn (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN), [#285](ISSUE-0285.md) `P6-DEC-38` (CLOSED), [#309](ISSUE-0309.md) `P6-BE-03` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #102, #309.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/GAME_DESIGN_DOCUMENT.md §9, docs/ECONOMY_AND_ITEMS.md §3
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0290.md`

## M. Execution and handoff state

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `feature/290-p6-rl-04`
- **PR:** [#373](https://github.com/TronkIshere/Luna-Dust/pull/373)
- **Last verified commit:** `3a4798ed9680c5441671596b9710db20795e4d09` on master. #102, #285 and #309 were closed and accepted at branch creation.
- **Merged commit:** `3a4798ed9680c5441671596b9710db20795e4d09`.
- **Work completed:** D-39 v1 retains each unclaimed fallen item on its original map and seed. The peer claims it from the room outside active combat and carries it in their pack. When the expedition settles, the Sanctuary recovery window opens for 60 minutes on PostgreSQL time. A validated route and the current corpse room permit the owner to recover the item once. Unclaimed items that expire receive immutable burn and custody records.
- **Files changed:** V15 custody, history and company effects. Hosted solo and co-op settlement, recovery API, EN/VI Town and exploration controls, and acceptance tests. [Contract v1](../../../contracts/recovery/v1.md).
- **Tests run and results:** `mvnw.cmd -B -f server/pom.xml test -Dtest=CoopApiTest,FallenRecoveryApiTest -Dsurefire.failIfNoSpecifiedTests=false` passed 6 PostgreSQL cases. The co-op wipe path covers late combat arrival, peer loot, retries, cold replay and item ownership. Solo storage/API covers same map, ownership, wrong room, concurrent claim, ledger, expiry and memorial. An exact deadline test covers T−1 ms, T, and rollback. Godot expedition projection and Shared Sanctuary tests passed. EN/VI strings and documentation links passed. Exact head `a20afb2befb5d11824f8042b857fef4e34b8e8dc` passed all 12 mandatory steps in 287.7 s. The master squash passed the same 12 steps in 275.9 s, including Windows/Linux exports and the hosted solo wipes with 10 recoverable gear instances and zero ledger discrepancies. [Review](https://github.com/TronkIshere/Luna-Dust/pull/373#issuecomment-7228830678). [Evidence](https://github.com/TronkIshere/Luna-Dust/pull/373#issuecomment-7228893590).
- **AC status:** 5/5 verified with real PostgreSQL plus exported-hosted evidence, reviewed exact head and master gate.
- **Final interfaces and contracts:** `/recovery/v1/contracts` and the `loot_corpse` co-op action. V15 interleaves recovery effects with V13 and V14 at the existing account sequence. Solo v2 retains its envelope and earlier records keep their pinned policy.
- **Known limitations / remaining work:** IP-4a connects the accepted recovery flow to the active story pack.
- **Blockers:** None after the recorded §8 approval.
- **Decisions made during execution:** [Delegated §8 approval](https://github.com/TronkIshere/Luna-Dust/issues/290#issuecomment-7228431734) on 2026-11-28 ICT for the original change note. V15 is coordinated before #310 V16 and #110 V17. New co-op runs use reserved, distinct session IDs with typed custody origins. The independent review exposed duplicate cargo classification, scripted roster collisions, ambiguous origins, false public burns, and a disputed claim retry. The package received targeted corrections and regression checks for those findings.
- **Downstream implications:** #113 can traverse the same layout, verify peer loot and check a fully settled party opens its timer. #310 shares the co-op and account journals after V15.
- **Next exact action:** #113 can exercise the approved `/recovery/v1` and co-op corpse loot from the active pack.

### Upstream change notices

- 2026-11-27, [#309](ISSUE-0309.md) exposes a frozen participant roster and authoritatively owned decision window. A rules-forced action must pass the same canonical action and replay boundary as the timeout and manual paths.

### Session log

| Date | Session summary |
|---|---|
| — | — |
