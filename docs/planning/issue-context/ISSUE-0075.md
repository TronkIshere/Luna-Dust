<!-- issue-context
issue: 75
key: P4-QA-03
schema: 1
generated: 2026-11-20
-->
# Issue #75 — P4-QA-03: execution context

> Execution and handoff packet for [#75](https://github.com/TronkIshere/Luna-Dust/issues/75). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 75 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) |
| Title | [P4-QA-03] Run playtests and collect data (30–60 testers) |
| Key | `P4-QA-03` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** G1 evidence.
- **Expected result:** Playtests run according to the protocol, with logs and interviews collected.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- **Feeds:** [#76](ISSUE-0076.md) `P4-QA-04` (integration/acceptance checkpoint).

**Included**

- Sessions, log collection, interviews

**Excluded**

- Changing the build mid-test (except blocking-crash hotfixes, which are recorded)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #73 `P4-QA-02` Playtest protocol — tester recruitment, consent, interview script, measurable G1 metrics | Hard dependency | A protocol that turns the G1 criteria into measurable metrics and an interview guide. | [ISSUE-0073.md](ISSUE-0073.md) | OPEN |
| #74 `P4-QA-01` Playtest build — polish, tuning, onboarding pass | Hard dependency | A playtest build with tuning and onboarding fixes. | [ISSUE-0074.md](ISSUE-0074.md) | OPEN |

#### #73 `P4-QA-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #73 is CLOSED with accepted evidence; [ISSUE-0073.md](ISSUE-0073.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #74 `P4-QA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Playtest build (Windows/Linux)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #74 is CLOSED with accepted evidence; [ISSUE-0074.md](ISSUE-0074.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Downstream (decided later): do not anticipate it |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 75 --json state,title` and `gh api repos/{owner}/{repo}/issues/75/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/75-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/75-p4-qa-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 75 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-QA-03] …" --body "Closes #75 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Raw logs and interview notes (stored per the consent policy)
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0075.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | ≥ 30 testers completed sessions per protocol | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | Logs are collected from ≥ 90% of sessions | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Any hotfix during testing is recorded with a timestamp | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** ≥ 30 testers completed sessions per protocol · Logs are collected from ≥ 90% of sessions
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#73](ISSUE-0073.md) `P4-QA-02` (OPEN), [#74](ISSUE-0074.md) `P4-QA-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#76](ISSUE-0076.md) `P4-QA-04`
- **Downstream consumers (wait for this issue):** [#76](ISSUE-0076.md) `P4-QA-04`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #73, #74.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0075.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `feature/75-p4-qa-03`
- **PR:** from `feature/75-p4-qa-03`
- **Last verified commit:** Branch head (docs and tooling only).
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Ran two rounds of machine sessions (8 sessions, 419 expeditions). Added the G1 metric calculator `g1_metrics.py` with the owner's §6.5 ruling and #76 report tables, the developer session checklist and the tester sheet template. Recorded four timed hotfixes (#239, #240, the retune, a cue overlap), which merged in #248. [Evidence](../phases/evidence/P4_75_PLAYTEST_SESSIONS.md).
- **Files changed:** `scripts/ci/g1_metrics.py`, `scripts/ci/test_g1_metrics.py`, `docs/planning/phases/evidence/P4_75_PLAYTEST_SESSIONS.md`, `P4_75_SESSIONS/DEVELOPER_SESSION.md`, `P4_75_SESSIONS/tester-sheet-template.json`, `P4_PLAYTEST_PROTOCOL.md` (§6.5 item 3).
- **Tests run and results:** `test_g1_metrics.py` passes, and is also run by the `validate_local.py` unit-test step. In round 2 on p4-74c, 101 of 103 deaths were traced (M5m), and the 2 untraced ones were fixed in p4-74d. Every session's replays matched.
- **AC status:** 3/4 verified; AC 1 (≥ 30 testers) is superseded by the owner direction (developer and machine play), and #75 closes on machine data by the owner's ruling of 2026-11-25.
- **Final interfaces and contracts:** `g1_metrics.py --session <source> <log> [<sheet>] ... --output <json> [--markdown <md>]`.
- **Known limitations / remaining work:** Human metrics M1a, M1b, M2 and M5 are pending. Machines do not hesitate, so M4 is only a timing baseline.
- **Blockers:** None.
- **Decisions made during execution:** Owner, 2026-11-25: §6.5 counts deaths under an obscured intent, and trap deaths after `interact`, as traced. Close #75 on the machine data, the hotfixes and the soak, without the 45-minute re-runs on p4-74d.
- **Downstream implications:** #76 analyses the machine baseline and any developer sheets played on `p4-74-playtest-3`. Human G1 metrics stay pending for #77.
- **Next exact action:** None. #76 is next.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0073.md, ISSUE-0074.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
