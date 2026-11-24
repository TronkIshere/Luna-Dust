<!-- issue-context
issue: 65
key: P3-GD-03
schema: 1
generated: 2026-11-20
-->
# Issue #65 — P3-GD-03: execution context

> Execution and handoff packet for [#65](https://github.com/TronkIshere/Luna-Dust/issues/65). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 65 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#65](https://github.com/TronkIshere/Luna-Dust/issues/65) |
| Title | [P3-GD-03] Stress presentation — tier visuals, Tic barks, break banners, fractured-frame Unreliable Interface, accessibility toggle |
| Key | `P3-GD-03` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The player must feel the mind breaking, with honest signalling (GDD §8.4).
- **Expected result:** Presentation of stress tiers, breaks and the unreliable-interface signal.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#70](ISSUE-0070.md) `P3-INT-03` (integration/acceptance checkpoint).

**Included**

- Tier visuals, placeholder barks, break banners, fractured frame, the "UNRELIABLE" accessibility label

**Excluded**

- Final writing of barks (team-owned)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §8.4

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

- [#64](ISSUE-0064.md) `P3-RL-06` — The stress system with ≈ 4 Afflictions and 2 Clarities, plus the distorted-information data for 1 Unreliable Interface effect. (state at generation: OPEN)

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#43](ISSUE-0043.md) `P2-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#42](ISSUE-0042.md) `P2-GD-03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#41](ISSUE-0041.md) `P2-GD-02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#40](ISSUE-0040.md) `P2-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#20](ISSUE-0020.md) `P1-GD-E05` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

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
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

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
2. Verify readiness on GitHub: `gh issue view 65 --json state,title` and `gh api repos/{owner}/{repo}/issues/65/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/65-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/65-p3-gd-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 65 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-GD-03] …" --body "Closes #65 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** Presenters + UI
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0065.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The fractured frame appears whenever distortion is active, and only then (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The accessibility toggle replaces distortion visuals with the label (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Captures for each tier and break type are attached | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** The fractured frame appears whenever distortion is active, and only then (test) · The accessibility toggle replaces distortion visuals with the label (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#54](ISSUE-0054.md) `P2-GATE-01` (OPEN)
- **Soft dependencies:** [#64](ISSUE-0064.md) `P3-RL-06`
- **Can run in parallel with:** [#64](ISSUE-0064.md) `P3-RL-06`, [#67](ISSUE-0067.md) `P3-GD-04`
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
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0065.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/65-stress-presentation`
- **PR:** [#227](https://github.com/TronkIshere/Luna-Dust/pull/227)
- **Last verified commit:** `9fec01c` (PR head)
- **Merged commit:** `39dad3722c22eda618b9e055da3bf88a4f44d225`
- **Work completed:** Expedition HUD presents the selected character's stress tier, gradual combat sprite desaturation, placeholder Tic barks and ordered break banners. The combat frame follows the authoritative distortion flag. Plain warning replaces the fractured border and sprite desaturation with readable cues.
- **Files changed:** Expedition scene and routing, Godot stress HUD and shader, targeted presentation and packaged replay tests, and the two visual evidence sheets.
- **Tests run and results:** `stress_presentation_test.gd` passed in Godot on D, including authority-driven fracture, warning toggle, error handling, event order under Skip, and the 640×360 control layout. See [five tiers and plain warning](../phases/evidence/P3_65_STRESS_TIERS.png) and [all prototype Breaks, Collapse and a Tic](../phases/evidence/P3_65_STRESS_BREAKS.png). Exact-head local and packaged results are attached in review.
- **AC status:** Visual states, toggle, input validation and captures verified. Shared Java/Godot wire compatibility and packaged trace equivalence are verified on the PR head.
- **Final interfaces and contracts:** Reads the #64 v2 combat frame, existing stress values and `stress_break`, `stress_tic`, `stress_collapse`. Invalid frames, out-of-range stress, unknown Tics and ambiguous Breaks return `ERR_INVALID_DATA`. No wire schema change.
- **Known limitations / remaining work:** Bark text is placeholder. The plain-warning choice lasts for the current Expedition screen session.
- **Blockers:** None. #54 and #64 are closed and accepted.
- **Decisions made during execution:** The fractured border is static and stays outside the play area. The toggle affects local visuals without changing intents or commands.
- **Downstream implications:** #70 can reuse the existing Expedition scene integration.
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0054.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-24 | Verified dependencies, rendered the five tiers and all public break outcomes, and checked the toggle and event routing. |
