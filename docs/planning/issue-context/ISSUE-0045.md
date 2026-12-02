<!-- issue-context
issue: 45
key: P2-RL-01
schema: 1
generated: 2026-11-20
-->
# Issue #45 — P2-RL-01: execution context

> Execution and handoff packet for [#45](https://github.com/TronkIshere/Luna-Dust/issues/45). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 45 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#45](https://github.com/TronkIshere/Luna-Dust/issues/45) |
| Title | [P2-RL-01] Authoritative rules layer foundation (location per ADR-01) — deterministic core, commands, events, state hashing |
| Key | `P2-RL-01` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Authoritative rules and gameplay |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** All outcomes must be reproducible under the architecture chosen in ADR-01, with the Java backend as the final authority for persistent outcomes (C-13).
- **Expected result:** The rules foundation that applies commands, emits domain events, and hashes state deterministically.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#52](ISSUE-0052.md) `P2-INT-01` (integration/acceptance checkpoint).

**Included**

- Command/event processing, state model, state hashing, PRNG and seeding per ADR-07
- Golden-replay test in CI
- Option A: a Java rules module (framework-free), runnable as the local runtime per ADR-05
- Option B: the Godot rules implementation plus a Java validator skeleton, with a shared specification and conformance-vector harness
- Option C: as A, plus a defined, non-authoritative preview mirror subset

**Excluded**

- Combat content beyond the skeleton (P2-RL-02)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).
- Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.
- Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.
- Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.
- Expeditions record `rules_version` and `content_version` and finish on the versions they started with.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §3

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #39 `P1-GATE-01` P1 phase closure — research complete, architecture baseline decided | Phase gate | Verify all P1 exit criteria and mark P1 DONE. | [ISSUE-0039.md](ISSUE-0039.md) | OPEN |

#### #39 `P1-GATE-01`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Closure note with evidence links in the P1 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #39 is CLOSED with accepted evidence; [ISSUE-0039.md](ISSUE-0039.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#34](ISSUE-0034.md) `P1-ADR-05` — ADR-05: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-03, ADR-05, ADR-07 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-05 | Prototype runtime (with ADR-09 local transport) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

**Implementation is blocked until ADR-01, ADR-03, ADR-05, ADR-07 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 45 --json state,title` and `gh api repos/{owner}/{repo}/issues/45/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/45-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/45-p2-rl-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Implement only the branch matching the recorded ADR-01 decision. Note the branch in the PR.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 45 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-RL-01] …" --body "Closes #45 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** Rules module(s) per ADR-01 + tests
- **Modify (documentation):** docs/TECHNICAL_ARCHITECTURE.md §3.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0045.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A golden replay (seed + command log) reproduces an identical state hash in CI on Windows and Linux | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Under option B: the conformance harness runs and compares the Godot and Java results on shared vectors | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Rules code has no dependency on presentation code (dependency check or review) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | An invalid command is rejected with a contract error and no state change (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** A golden replay (seed + command log) reproduces an identical state hash in CI on Windows and Linux · An invalid command is rejected with a contract error and no state change (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#39](ISSUE-0039.md) `P1-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#40](ISSUE-0040.md) `P2-GD-01`, [#46](ISSUE-0046.md) `P2-DATA-01`, [#44](ISSUE-0044.md) `P2-ART-01`
- **Integration point:** [#52](ISSUE-0052.md) `P2-INT-01`
- **Downstream consumers (wait for this issue):** [#47](ISSUE-0047.md) `P2-RL-02`, [#48](ISSUE-0048.md) `P2-RL-03`, [#49](ISSUE-0049.md) `P2-RL-04`, [#51](ISSUE-0051.md) `P2-RT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #39.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/TECHNICAL_ARCHITECTURE.md §3
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0045.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/45-java-rules-foundation`
- **PR:** [#{pr}](https://github.com/TronkIshere/Luna-Dust/pull/199)
- **Last verified commit:** `f3da103` (PR head)
- **Merged commit:** `d999dc3fa3a573f4a633515a3f9a7b8e1770cc7d`
- **Work completed:** Framework-free Java movement reducer, immutable accepted state, ordered room events and ADR-07 reference draws; golden hash matched Windows and Linux.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/199#issuecomment-7113392357); [master receipt](https://github.com/TronkIshere/Luna-Dust/issues/45#issuecomment-7113419974), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/199#issuecomment-7113392357).
- **Final interfaces and contracts:** Expedition.apply returns a new state and events or invalid_command with unchanged state.
- **Known limitations / remaining work:** #47 adds combat, #48 validates wire compatibility and #51 packages the runtime.
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream issue links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0039.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |

- 2026-11-23, ADR-03 (#32): contract v0 is frozen for P2. Consume the [shared schema](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/schema.json) and follow its change-note policy. [Consuming-owner approval](https://github.com/TronkIshere/Luna-Dust/pull/190#issuecomment-7107624874)
