<!-- issue-context
issue: 40
key: P2-GD-01
schema: 1
generated: 2026-11-20
-->
# Issue #40 — P2-GD-01: execution context

> Execution and handoff packet for [#40](https://github.com/TronkIshere/Luna-Dust/issues/40). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 40 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#40](https://github.com/TronkIshere/Luna-Dust/issues/40) |
| Title | [P2-GD-01] Godot project foundation — structure, SceneRouter, autoload boundaries, session abstraction |
| Key | `P2-GD-01` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P2 builds the client foundation on the P1 architecture baseline (ARCHITECTURE_BASELINE.md, ADR-02).
- **Expected result:** A Godot project skeleton that later systems plug into without restructuring.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#52](ISSUE-0052.md) `P2-INT-01` (integration/acceptance checkpoint).

**Included**

- Folder/scene structure from the baseline, SceneRouter, minimal autoloads (only those justified in R-1)
- Session abstraction with a local session (runtime per ADR-05) and a remote-session interface stub
- Godot test runner wired into CI

**Excluded**

- Gameplay systems. Remote session implementation (P5-GD-01).

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §2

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
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#34](ISSUE-0034.md) `P1-ADR-05` — ADR-05: the recorded decision constrains this issue.
- [#20](ISSUE-0020.md) `P1-GD-E05` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#19](ISSUE-0019.md) `P1-GD-E04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#18](ISSUE-0018.md) `P1-GD-E03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#17](ISSUE-0017.md) `P1-GD-E02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#16](ISSUE-0016.md) `P1-GD-E01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03, ADR-05 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-05 | Prototype runtime (with ADR-09 local transport) | [#34](ISSUE-0034.md) `P1-ADR-05` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

**Implementation is blocked until ADR-01, ADR-02, ADR-03, ADR-05 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 40 --json state,title` and `gh api repos/{owner}/{repo}/issues/40/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/40-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/40-p2-gd-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Follow the composition/inheritance rules recorded from E-01. Language per ADR-02.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 40 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-GD-01] …" --body "Closes #40 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** game/ project skeleton; CI job running Godot tests and an export
- **Modify (documentation):** docs/TECHNICAL_ARCHITECTURE.md §2 (if structure differs from the baseline).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0040.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The project opens and exports on Windows and Linux in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | SceneRouter switches between at least two placeholder scenes in an automated test | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Each autoload has a documented single responsibility in the code or docs | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 4 | Presentation code depends only on the session interface (checked by review) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 7 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** The project opens and exports on Windows and Linux in CI · SceneRouter switches between at least two placeholder scenes in an automated test
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#39](ISSUE-0039.md) `P1-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#45](ISSUE-0045.md) `P2-RL-01`, [#46](ISSUE-0046.md) `P2-DATA-01`, [#44](ISSUE-0044.md) `P2-ART-01`
- **Integration point:** [#52](ISSUE-0052.md) `P2-INT-01`
- **Downstream consumers (wait for this issue):** [#41](ISSUE-0041.md) `P2-GD-02`, [#42](ISSUE-0042.md) `P2-GD-03`, [#43](ISSUE-0043.md) `P2-GD-04`, [#48](ISSUE-0048.md) `P2-RL-03`, [#51](ISSUE-0051.md) `P2-RT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #39.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/TECHNICAL_ARCHITECTURE.md §2 (if structure differs from the baseline)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0040.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/40-godot-foundation`
- **PR:** [#{pr}](https://github.com/TronkIshere/Luna-Dust/pull/196)
- **Last verified commit:** `da1eca3` (PR head)
- **Merged commit:** `77b905ec2246c6ee8b9c70ba0a4c9e25bbb5a0c0`
- **Work completed:** Boot and Title routes, explicit transport result, Windows and Linux exports.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/196#issuecomment-7113142673); [master receipt](https://github.com/TronkIshere/Luna-Dust/issues/40#issuecomment-7113170099), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/196#issuecomment-7113142673).
- **Final interfaces and contracts:** SceneRouter and GameSession; LocalSession adapts loopback HTTP/JSON.
- **Known limitations / remaining work:** #48 verifies wire compatibility. #51 owns Java runtime startup and clean-machine checks.
- **Blockers:** —
- **Decisions made during execution:** [Owner delegation and P2 entry](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037).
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
