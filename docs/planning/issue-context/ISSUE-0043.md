<!-- issue-context
issue: 43
key: P2-GD-04
schema: 1
generated: 2026-11-20
-->
# Issue #43 — P2-GD-04: execution context

> Execution and handoff packet for [#43](https://github.com/TronkIshere/Luna-Dust/issues/43). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 43 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#43](https://github.com/TronkIshere/Luna-Dust/issues/43) |
| Title | [P2-GD-04] UI foundation — theme, screen stack, HUD and combat UI skeleton (intents, skill bar, previews) |
| Key | `P2-GD-04` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** UI must stay separate from gameplay logic and consume only contract data.
- **Expected result:** A UI layer showing HUD and combat UI from session state and previews.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#52](ISSUE-0052.md) `P2-INT-01` (integration/acceptance checkpoint).

**Included**

- Shared Theme, screen stack, exploration HUD skeleton, combat UI skeleton (initiative ribbon, intent icons, skill bar, hit/crit preview display)

**Excluded**

- Computing previews in the UI (previews come from the authoritative rules layer per ADR-01/03)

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

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #32 `P1-ADR-03` Decide ADR-03 — Client/server contract v0 (commands, events, state, previews, versioning) | Decision dependency | Contract v0 agreed and published with its schema and versioning rules. | [ISSUE-0032.md](ISSUE-0032.md) | OPEN |
| #40 `P2-GD-01` Godot project foundation — structure, SceneRouter, autoload boundaries, session abstraction | Hard dependency | A Godot project skeleton that later systems plug into without restructuring. | [ISSUE-0040.md](ISSUE-0040.md) | OPEN |

#### #32 `P1-ADR-03`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** contracts/v0 schema files (or the agreed location) + a contract document; ADR-03 decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #32 is CLOSED with accepted evidence; [ISSUE-0032.md](ISSUE-0032.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #40 `P2-GD-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** game/ project skeleton; CI job running Godot tests and an export
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #40 is CLOSED with accepted evidence; [ISSUE-0040.md](ISSUE-0040.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#20](ISSUE-0020.md) `P1-GD-E05` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#19](ISSUE-0019.md) `P1-GD-E04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#18](ISSUE-0018.md) `P1-GD-E03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#17](ISSUE-0017.md) `P1-GD-E02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#16](ISSUE-0016.md) `P1-GD-E01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Upstream: must be closed **before** this issue starts (direct) |

**Implementation is blocked until ADR-01, ADR-02, ADR-03 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 43 --json state,title` and `gh api repos/{owner}/{repo}/issues/43/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/43-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/43-p2-gd-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 43 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-GD-04] …" --body "Closes #43 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** UI scenes + binding to session state
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0043.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The combat UI renders intents and previews from a recorded contract v0 state fixture (test or screenshot set) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 2 | No UI script computes a gameplay outcome (review checklist) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 3 | Keyboard navigation works for the combat skill bar | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** The combat UI renders intents and previews from a recorded contract v0 state fixture (test or screenshot set)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#32](ISSUE-0032.md) `P1-ADR-03` (OPEN), [#40](ISSUE-0040.md) `P2-GD-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#41](ISSUE-0041.md) `P2-GD-02`, [#42](ISSUE-0042.md) `P2-GD-03`
- **Integration point:** [#52](ISSUE-0052.md) `P2-INT-01`
- **Downstream consumers (wait for this issue):** [#52](ISSUE-0052.md) `P2-INT-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #32, #40.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0043.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/43-combat-hud`
- **PR:** [#{pr}](https://github.com/TronkIshere/Luna-Dust/pull/201)
- **Last verified commit:** `dd0e910` (PR head)
- **Merged commit:** `f955d2281089eaaca96ad184a591ad8e2c02fffc`
- **Work completed:** Shared theme, screen stack, room HUD and authoritative combat HUD; keyboard and target selection tested.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/201#issuecomment-7113612501); [master receipt](https://github.com/TronkIshere/Luna-Dust/issues/43#issuecomment-7113643101), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/201#issuecomment-7113612501).
- **Final interfaces and contracts:** CombatHud consumes projected state, emits preview and command intents and renders hit previews.
- **Known limitations / remaining work:** Frozen v0 has no visible crit probability. #52 owns request correlation and the packaged flow.
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream issue links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0032.md, ISSUE-0040.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |

- 2026-11-23, ADR-03 (#32): contract v0 is frozen for P2. Consume the [shared schema](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/schema.json) and follow its change-note policy. [Consuming-owner approval](https://github.com/TronkIshere/Luna-Dust/pull/190#issuecomment-7107624874)
