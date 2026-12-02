<!-- issue-context
issue: 64
key: P3-RL-06
schema: 1
generated: 2026-11-20
-->
# Issue #64 — P3-RL-06: execution context

> Execution and handoff packet for [#64](https://github.com/TronkIshere/Luna-Dust/issues/64). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 64 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#64](https://github.com/TronkIshere/Luna-Dust/issues/64) |
| Title | [P3-RL-06] Stress and mind — sources, tiers, Tics, Temperament breaks, Afflictions, Clarities, Collapse, Unreliable Interface data |
| Key | `P3-RL-06` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Authoritative rules and gameplay |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** GDD §8 is the game's psychological core.
- **Expected result:** The stress system with ≈ 4 Afflictions and 2 Clarities, plus the distorted-information data for 1 Unreliable Interface effect.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#70](ISSUE-0070.md) `P3-INT-03` (integration/acceptance checkpoint).

**Included**

- Stress sources from combat and exploration events, tiers, Tics, break resolution by Temperament, Collapse, recovery hooks
- Server-side distortion of one information type for the selected character

**Excluded**

- Moonmark, Bonds ([B])

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).
- Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.
- Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.
- Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.
- Expeditions record `rules_version` and `content_version` and finish on the versions they started with.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §8

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #54 `P2-GATE-01` P2 phase closure — foundations and vertical slice 1 accepted | Phase gate | Verify P2 exit criteria and mark P2 DONE. | [ISSUE-0054.md](ISSUE-0054.md) | OPEN |

#### #54 `P2-GATE-01`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Closure note in the P2 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #54 is CLOSED with accepted evidence; [ISSUE-0054.md](ISSUE-0054.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#55](ISSUE-0055.md) `P3-RL-01` — Full prototype combat rules with deterministic tests. (state at generation: OPEN)
- [#60](ISSUE-0060.md) `P3-RL-04` — Exploration rules producing deterministic events per room transition and interaction. (state at generation: OPEN)

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.
- [#49](ISSUE-0049.md) `P2-RL-04` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#48](ISSUE-0048.md) `P2-RL-03` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#47](ISSUE-0047.md) `P2-RL-02` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.
- [#45](ISSUE-0045.md) `P2-RL-01` — same workstream (RL): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-03, ADR-07 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

**Implementation is blocked until ADR-01, ADR-03, ADR-07 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 64 --json state,title` and `gh api repos/{owner}/{repo}/issues/64/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/64-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/64-p3-rl-06 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 64 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-RL-06] …" --body "Closes #64 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Rules + tests
- **Modify (documentation):** docs/GAME_DESIGN_DOCUMENT.md §8 (if provisional values change).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0064.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Break resolution follows Temperament and the source tag (tests per Affliction/Clarity) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Distortion never hides an attack on a Last Breath ally (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Hidden truth is absent from client-visible data when distorted (contract test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** Break resolution follows Temperament and the source tag (tests per Affliction/Clarity) · Distortion never hides an attack on a Last Breath ally (test) · Hidden truth is absent from client-visible data when distorted (contract test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#54](ISSUE-0054.md) `P2-GATE-01` (OPEN)
- **Soft dependencies:** [#55](ISSUE-0055.md) `P3-RL-01`, [#60](ISSUE-0060.md) `P3-RL-04`
- **Can run in parallel with:** [#66](ISSUE-0066.md) `P3-RL-07`, [#65](ISSUE-0065.md) `P3-GD-03`
- **Integration point:** [#70](ISSUE-0070.md) `P3-INT-03`
- **Downstream consumers (wait for this issue):** [#70](ISSUE-0070.md) `P3-INT-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #54.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/GAME_DESIGN_DOCUMENT.md §8 (if provisional values change)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0064.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/64-stress-and-mind`
- **PR:** [#226](https://github.com/TronkIshere/Luna-Dust/pull/226)
- **Last verified commit:** `113a235` (PR head)
- **Merged commit:** `dcc7f489cf1c99c135af3ea682221d3e6f5ca003`
- **Work completed:** Deterministic stress tiers, Tics, four Temperament afflictions, two Clarities, source-specific break directives, recovery and second-threshold Collapse. Live Java expedition rules apply combat and excursion sources. One false-intent effect preserves attacks on Last Breath allies and uses the same frame for the view and preview.
- **Files changed:** `StressMind`, the ordered expedition engine hook, Java runtime projection and mind state, Java tests, shared wire fixtures and the v2 change note.
- **Tests run and results:** `StressMindTest` covers four afflictions, two Clarities, threshold rolls, resistance, Tics, invalid inputs, Collapse, and protected dying targets. `ExpeditionSessionsTest` reaches Fraying and Collapse through real room costs. The live combat view and event stream omit the false intent's underlying detail. Exact-head validation is attached to the PR.
- **AC status:** Rule, protected-target, hidden projection and invalid input checks passed in Java. Confirm the complete local game and consumer validation at the PR head before merge.
- **Final interfaces and contracts:** [Stress and unreliable intent](../../../contracts/wire/README.md#stress-and-unreliable-intent-64). Input errors include invalid ranges or source/amount combinations, inconsistent break state, invalid command sequences and duplicate intent identities. Validation rejects these with an explicit exception at the rules boundary.
- **Known limitations / remaining work:** #65 owns the visible presentation for break, Tics and accessibility. Afflictions carry source-specific behavior directives; the live prototype realizes the intent distortion, Clarity effects and Collapse. Sanctuary recovery uses the recovery-source hooks in the subsequent integrated loop.
- **Blockers:** None. #54 and the two event-source dependencies #55 and #60 are closed.
- **Decisions made during execution:** The prototype uses Wrathful, Paranoid, Haunted and Devoted plus Lucid and Kindled. Uneasy and higher tiers apply a five-point exploration check penalty. Kindled relieves allies by five stress. Experimental values remain subject to later playtesting.
- **Downstream implications:** #65 consumes the approved v2 events and frame. #70 receives authoritative stress, Last Breath HP and the break state in Java, with data for presentation kept public-only.
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0054.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-24 | Verified #54, #55 and #60 accepted. Added deterministic stress rules and exercised real Fraying and Collapse through room transitions. |
