<!-- issue-context
issue: 69
key: P3-QA-02
schema: 1
generated: 2026-11-20
-->
# Issue #69 — P3-QA-02: execution context

> Execution and handoff packet for [#69](https://github.com/TronkIshere/Luna-Dust/issues/69). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 69 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#69](https://github.com/TronkIshere/Luna-Dust/issues/69) |
| Title | [P3-QA-02] Headless simulator v1 and outcome-band report |
| Key | `P3-QA-02` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Balancing uses the real authoritative rules with scripted agents (GDD §11).
- **Expected result:** A simulator running the authoritative rules with novice/competent agents and a band report.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#71](ISSUE-0071.md) `P3-QA-03` (integration/acceptance checkpoint).

**Included**

- Agents, batch runs (≥ 10k expeditions), reports against the GDD §11 bands

**Excluded**

- Economy simulation ([C])

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §11

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #55 `P3-RL-01` Combat rules complete — statuses, Last Breath and deathblow, retreat, surprise/advantage, displacement | Hard dependency | Full prototype combat rules with deterministic tests. | [ISSUE-0055.md](ISSUE-0055.md) | OPEN |
| #60 `P3-RL-04` Exploration rules — light, hunger, pack, curios, traps, checks, encounters, camping, extraction, Desperate Retreat | Hard dependency | Exploration rules producing deterministic events per room transition and interaction. | [ISSUE-0060.md](ISSUE-0060.md) | OPEN |
| #61 `P3-RL-05` Simple seeded dungeon generation with invariant tests | Hard dependency | A generator meeting the GDD §5 invariants, with the approach recorded. | [ISSUE-0061.md](ISSUE-0061.md) | OPEN |

#### #55 `P3-RL-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Combat rules + tests + contract additions via change note
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #55 is CLOSED with accepted evidence; [ISSUE-0055.md](ISSUE-0055.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #60 `P3-RL-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Rules + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #60 is CLOSED with accepted evidence; [ISSUE-0060.md](ISSUE-0060.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #61 `P3-RL-05`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Generator + invariant test suite + approach note
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #61 is CLOSED with accepted evidence; [ISSUE-0061.md](ISSUE-0061.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#56](ISSUE-0056.md) `P3-RL-02` — Enemy AI per GDD §6.6 with deterministic behaviour. (state at generation: OPEN)
- [#57](ISSUE-0057.md) `P3-RL-03` — Characters can be generated, progressed and equipped, and all 4 classes have playable skills. (state at generation: OPEN)
- [#64](ISSUE-0064.md) `P3-RL-06` — The stress system with ≈ 4 Afflictions and 2 Clarities, plus the distorted-information data for 1 Unreliable Interface effect. (state at generation: OPEN)
- [#66](ISSUE-0066.md) `P3-RL-07` — Expedition endings produce correct persistent consequences in the local runtime. (state at generation: OPEN)

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
  - `tools/sim` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 69 --json state,title` and `gh api repos/{owner}/{repo}/issues/69/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/69-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/69-p3-qa-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 69 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-QA-02] …" --body "Closes #69 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** tools/sim + report (paths: `tools/sim`)
- **Modify (documentation):** docs/GAME_DESIGN_DOCUMENT.md §11 (bands, if revised).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0069.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | 10k simulated expeditions run in CI or a nightly job | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The report compares extraction, wipe and death rates with the GDD §11 bands | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | The simulator uses the same rules artifact as the game (no reimplementation; checked) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** 10k simulated expeditions run in CI or a nightly job
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#55](ISSUE-0055.md) `P3-RL-01` (OPEN), [#60](ISSUE-0060.md) `P3-RL-04` (OPEN), [#61](ISSUE-0061.md) `P3-RL-05` (OPEN)
- **Soft dependencies:** [#56](ISSUE-0056.md) `P3-RL-02`, [#57](ISSUE-0057.md) `P3-RL-03`, [#64](ISSUE-0064.md) `P3-RL-06`, [#66](ISSUE-0066.md) `P3-RL-07`
- **Can run in parallel with:** [#63](ISSUE-0063.md) `P3-INT-02`
- **Integration point:** [#71](ISSUE-0071.md) `P3-QA-03`
- **Downstream consumers (wait for this issue):** [#71](ISSUE-0071.md) `P3-QA-03`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #55, #60, #61.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/GAME_DESIGN_DOCUMENT.md §11 (bands, if revised)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0069.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/69-headless-simulator`
- **PR:** [#229](https://github.com/TronkIshere/Luna-Dust/pull/229)
- **Last verified commit:** `c164fed` (PR head)
- **Merged commit:** `193ae74b34e9055ae9c276dca91a3cbfa73f7806`
- **Work completed:** Headless novice and competent command policies run the packaged Java expedition service. The tool reports GDD §11 comparisons and includes the artifact hash and deterministic trace digests.
- **Files changed:** `tools/sim`, Java simulator launcher, local validation invocation and the Phase 3 baseline report.
- **Tests run and results:** [Baseline report](../phases/evidence/P3_69_SIMULATION.md) and [raw counts](../phases/evidence/P3_69_SIMULATION.json) record 10,000 terminal expeditions in the Windows game package. Two JVM launches matched on a 32-seed repeat and the package verifier reproduced a representative trace.
- **AC status:** Accepted at closure. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/229#issuecomment-7137799620).
- **Final interfaces and contracts:** `python tools/sim/run.py <package> --runs-per-agent 5000 --first-seed 1 --output <json>`. The tool uses standard v2 commands and the packaged JAR entry point. Wire and game balance data stay as recorded.
- **Known limitations / remaining work:** The paired runs use a fixed four-class party on the known prototype route. The index of a roster's first permanent death requires the continuing loop in #70/#71.
- **Blockers:** None. #55, #60 and #61 are closed, as are all four soft dependencies.
- **Decisions made during execution:** Use paired consecutive seeds and report rate differences directly against GDD §11. Retain the prototype targets and record the short fights and zero permanent deaths for tuning.
- **Downstream implications:** #71 can compare against the baseline and add consecutive expeditions and harder encounters without changing the recorded starting results.
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0055.md, ISSUE-0060.md, ISSUE-0061.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-24 | Defined the paired test plan and completed packaged measurement, replay verification and the baseline report. |
