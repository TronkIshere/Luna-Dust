<!-- issue-context
issue: 71
key: P3-QA-03
schema: 1
generated: 2026-11-20
-->
# Issue #71 — P3-QA-03: execution context

> Execution and handoff packet for [#71](https://github.com/TronkIshere/Luna-Dust/issues/71). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 71 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#71](https://github.com/TronkIshere/Luna-Dust/issues/71) |
| Title | [P3-QA-03] Complete-loop validation — 30+ minute session, end-to-end checks, simulator bands |
| Key | `P3-QA-03` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P3 exit criteria (PHASE_BREAKDOWN P3).
- **Expected result:** Evidence that the loop is playable for 30+ minutes and within prototype tolerances.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- **Feeds:** [#72](ISSUE-0072.md) `P3-GATE-01` (integration/acceptance checkpoint).

**Included**

- An internal play session of 30+ minutes per tester (≥ 3 testers), defect triage, simulator band check

**Excluded**

- External playtests (P4)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #69 `P3-QA-02` Headless simulator v1 and outcome-band report | Hard dependency | A simulator running the authoritative rules with novice/competent agents and a band report. | [ISSUE-0069.md](ISSUE-0069.md) | OPEN |
| #70 `P3-INT-03` Integration IP-2 — Complete core loop (prep → expedition → stress → consequences → settlement → hub) | Hard dependency | The full loop playable repeatedly in the packaged prototype. | [ISSUE-0070.md](ISSUE-0070.md) | OPEN |

#### #69 `P3-QA-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** tools/sim + report
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #69 is CLOSED with accepted evidence; [ISSUE-0069.md](ISSUE-0069.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #70 `P3-INT-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Integrated prototype build
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #70 is CLOSED with accepted evidence; [ISSUE-0070.md](ISSUE-0070.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P3_LOOP_VALIDATION.md` — PLANNED (not yet created)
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
2. Verify readiness on GitHub: `gh issue view 71 --json state,title` and `gh api repos/{owner}/{repo}/issues/71/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/71-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/71-p3-qa-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 71 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-QA-03] …" --body "Closes #71 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`.
- **Create / deliver:** docs/planning/phases/evidence/P3_LOOP_VALIDATION.md (paths: `docs/planning/phases/evidence/P3_LOOP_VALIDATION.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P3_LOOP_VALIDATION.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0071.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | ≥ 3 internal testers each play 30+ minutes without a blocking defect (logs attached) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | Simulator outcome bands are within the agreed prototype tolerances, or deviations are recorded with planned tuning | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | No open blocker defects | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** ≥ 3 internal testers each play 30+ minutes without a blocking defect (logs attached)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#69](ISSUE-0069.md) `P3-QA-02` (OPEN), [#70](ISSUE-0070.md) `P3-INT-03` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#72](ISSUE-0072.md) `P3-GATE-01`
- **Downstream consumers (wait for this issue):** [#72](ISSUE-0072.md) `P3-GATE-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #69, #70.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P3_LOOP_VALIDATION.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0071.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/71-p3-qa-03`
- **PR:** [#232](https://github.com/TronkIshere/Luna-Dust/pull/232)
- **Last verified commit:** `7933e92` (PR head)
- **Merged commit:** `46ca243`
- **Work completed:** Test plan, three 31+ minute paced machine sessions of the packaged loop (115 consecutive expeditions, all replayed), simulator bands for single expeditions and new persistent-company campaigns, and defect triage. [Report](../phases/evidence/P3_LOOP_VALIDATION.md).
- **Files changed:** `core_loop_driver.gd` session mode, `validate_core_loop.py --session-minutes`, `ExpeditionSimulator.campaign` and `RuntimeServer --campaign`, `tools/sim/run.py --companies`, evidence report, session summaries and logs, campaign JSON.
- **Tests run and results:** Sessions 31.25 / 31.13 / 32.58 min with no blocking defect. 115/115 replays. Single-expedition digests equal #69. Campaign 2 × 5,000 expeditions. `validate_local.py` 5/5.
- **AC status:** 4/4 verified. AC 1 is met by labelled machine sessions under the owner direction of 2026-11-24, and human sessions remain pending for P4.
- **Final interfaces and contracts:** No wire change. Simulator CLI `--campaign <package> <companies> <expeditions> <first-seed>` and `tools/sim/run.py --companies N --expeditions-per-company K`.
- **Known limitations / remaining work:** Band deviations (0 % deaths, 1-round fights, no first death within 10 expeditions) are recorded for P4 tuning in #74. #231 tracks the minor logging defect for deaths outside combat.
- **Blockers:** None. #69 and #70 are closed.
- **Decisions made during execution:** Session pacing of 1.5 s per decision at real presentation speed, with four rotating policies so that every ending and service occurs. The campaign buys no recovery and hires Wayfarers to field four.
- **Downstream implications:** #72 can verify the P3 exit criteria from this report. P4 tuning should rerun both simulator modes.
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; [P3_LOOP_VALIDATION.md](../phases/evidence/P3_LOOP_VALIDATION.md); ISSUE-0072.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Ran the test plan: three paced 31+ minute machine sessions, campaign and baseline simulator bands, and defect triage (#231). |
