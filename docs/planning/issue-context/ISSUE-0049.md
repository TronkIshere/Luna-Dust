<!-- issue-context
issue: 49
key: P2-RL-04
schema: 1
generated: 2026-11-20
-->
# Issue #49 — P2-RL-04: execution context

> Execution and handoff packet for [#49](https://github.com/TronkIshere/Luna-Dust/issues/49). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 49 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#49](https://github.com/TronkIshere/Luna-Dust/issues/49) |
| Title | [P2-RL-04] Experiment E-15 — World Director modifier hook shape |
| Key | `P2-RL-04` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Authoritative rules and gameplay |
| Type | experiment |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-33 needs lightweight hooks early so live events don't need retrofitting. The full World Director stays in P6/P8.
- **Expected result:** Show that a modifier changes light decay and enemy weighting through data only, pinned at Embark.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#50](ISSUE-0050.md) `P2-ADR-12` (integration/acceptance checkpoint).

**Included**

- 2 hook points (light decay, enemy weighting), a modifier definition format, pinning at Embark, the modifier recorded in the replay log

**Excluded**

- World state, activation tooling, scheduling (P6/P8)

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

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #45 `P2-RL-01` Authoritative rules layer foundation (location per ADR-01) — deterministic core, commands, events, state hashing | Hard dependency | The rules foundation that applies commands, emits domain events, and hashes state deterministically. | [ISSUE-0045.md](ISSUE-0045.md) | OPEN |
| #46 `P2-DATA-01` Content pipeline v1 — format per ADR-04, schemas, validation, loading on both sides | Hard dependency | Schemas, a validator, and loaders for characters, enemies, skills, statuses and rooms. | [ISSUE-0046.md](ISSUE-0046.md) | OPEN |

#### #45 `P2-RL-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Rules module(s) per ADR-01 + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #45 is CLOSED with accepted evidence; [ISSUE-0045.md](ISSUE-0045.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #46 `P2-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** content/ structure, schemas, validator tool, CI job
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #46 is CLOSED with accepted evidence; [ISSUE-0046.md](ISSUE-0046.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/research/experiments/E-15.md` — PLANNED (not yet created)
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
| D-33 | owner decision / gate | [#50](ISSUE-0050.md) `P2-ADR-12` | OPEN | Downstream: this issue provides evidence for it |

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
2. Verify readiness on GitHub: `gh issue view 49 --json state,title` and `gh api repos/{owner}/{repo}/issues/49/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/49-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/49-p2-rl-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 49 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-RL-04] …" --body "Closes #49 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Hook prototype + report docs/research/experiments/E-15.md (paths: `docs/research/experiments/E-15.md`)
- **Modify (documentation):** docs/research/experiments/E-15.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0049.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Applying the modifier via data changes behaviour without a code change (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | A modifier added after Embark does not affect a running expedition (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | The replay with the pinned modifier reproduces an identical state hash | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** Applying the modifier via data changes behaviour without a code change (test) · A modifier added after Embark does not affect a running expedition (test) · The replay with the pinned modifier reproduces an identical state hash · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#45](ISSUE-0045.md) `P2-RL-01` (OPEN), [#46](ISSUE-0046.md) `P2-DATA-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#47](ISSUE-0047.md) `P2-RL-02`, [#48](ISSUE-0048.md) `P2-RL-03`
- **Integration point:** [#50](ISSUE-0050.md) `P2-ADR-12`
- **Downstream consumers (wait for this issue):** [#50](ISSUE-0050.md) `P2-ADR-12`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #45, #46.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-15.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0049.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `research/49-p2-e15` (prototype), `codex/49-e15-report` (report)
- **PR:** [#206](https://github.com/TronkIshere/Luna-Dust/pull/206)
- **Last verified commit:** `90a3069` (PR head)
- **Merged commit:** `eefa0d5aeba4072739169f731d47f5e9dfc94e98`
- **Work completed:** E-15 measured pinning and replay, with research code retained on its own branch.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/206#issuecomment-7114207448); [merge receipt](https://github.com/TronkIshere/Luna-Dust/issues/49#issuecomment-7114234466), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Disposition and evidence](https://github.com/TronkIshere/Luna-Dust/pull/206#issuecomment-7114207448).
- **Final interfaces and contracts:** Research modifier uses immutable settings pinned at Embark. The source remains on its experiment branch.
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0045.md, ISSUE-0046.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
