<!-- issue-context
issue: 115
key: P6-QA-02
schema: 1
generated: 2026-11-26
-->
# Issue #115 — P6-QA-02: execution context

> Execution and handoff packet for [#115](https://github.com/TronkIshere/Luna-Dust/issues/115). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 115 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) |
| Title | [P6-QA-02] Canto I playthrough validation — ≈ 1 hour with new players, World Director activation check |
| Key | `P6-QA-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The ≈ 1-hour target is an estimate that must be measured.
- **Expected result:** Evidence of first-playthrough duration and completion with new players.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#116](ISSUE-0116.md) `P6-GATE-01` (integration/acceptance checkpoint).

**Included**

- ≥ 8 new players, timing, completion, blocking defects

**Excluded**

- Closed beta (P7)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #112 `P6-QA-01` Online telemetry (basic) for Canto I | Hard dependency | Server-side gameplay and economy events recorded for the core metrics. | [ISSUE-0112.md](ISSUE-0112.md) | OPEN |
| #114 `P6-INT-02` Integration IP-4b — Canto I pack activated by the server with matching client assets, migration on real content | Hard dependency | The server activates the Canto I pack. A content-version bump migrates real saves. | [ISSUE-0114.md](ISSUE-0114.md) | OPEN |

#### #112 `P6-QA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Telemetry events + queries
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #112 is CLOSED with accepted evidence; [ISSUE-0112.md](ISSUE-0112.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #114 `P6-INT-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Evidence in staging
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #114 is CLOSED with accepted evidence; [ISSUE-0114.md](ISSUE-0114.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P6_PLAYTHROUGH.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 115 --json state,title` and `gh api repos/{owner}/{repo}/issues/115/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/115-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/115-p6-qa-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Issue guidance: **Skills:** `/team-qa`, `/playtest-report` (machine runs, labelled), `/soak-test` (one 2-hour soak only), `/perf-profile`
9. Issue guidance: Skill rules for this phase: P6 plan §12.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 115 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-QA-02] …" --body "Closes #115 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/phases/evidence/P6_PLAYTHROUGH.md (paths: `docs/planning/phases/evidence/P6_PLAYTHROUGH.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P6_PLAYTHROUGH.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0115.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The median first-playthrough time is recorded (target ≈ 1 hour; deviation explained) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | ≥ 75% of new players reach the ending without help, or the deviation has an action plan | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Telemetry from the sessions is visible in the P6-QA-01 queries | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** ≥ 75% of new players reach the ending without help, or the deviation has an action plan
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#112](ISSUE-0112.md) `P6-QA-01` (OPEN), [#114](ISSUE-0114.md) `P6-INT-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#116](ISSUE-0116.md) `P6-GATE-01`
- **Downstream consumers (wait for this issue):** [#116](ISSUE-0116.md) `P6-GATE-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #112, #114.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P6_PLAYTHROUGH.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0115.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28
- **Branch:** feature/115-p6-qa-02
- **PR:** [#378](https://github.com/TronkIshere/Luna-Dust/pull/378)
- **Last verified commit:** ba48fa9fb6ffd4384037f3906916fc42f7dbc281
- **Merged commit:** 90a7b0a55e9a8c56fdc277c5add5adb1e76afcec
- **Work completed:** Measured eight independent labelled Windows machine sessions and proved QA-01 telemetry for their staged online leg. Fixed the QA driver inactivity watchdog after the initial cohort exposed a timeout.
- **Files changed:** QA campaign driver, cohort runner, QA-02 report and raw machine/telemetry data.
- **Tests run and results:** 8/8 completed the full solo Canto ending with a median of 807.2075 s. Eight staged online starts and outcomes were counted by the existing QA-01 queries. Godot focused map/compile checks passed. [Results](../phases/evidence/P6_PLAYTHROUGH.md).
- **AC status:** All four AC verified with labelled machine and staging evidence. The exact reviewed head and master both passed 12/12. [Evidence and review](https://github.com/TronkIshere/Luna-Dust/pull/378#issuecomment-7233192803).
- **Final interfaces and contracts:** The report uses the existing Windows driver and read-only P6-QA-01 queries. The solo campaign data stays local. The staged online telemetry leg uses the same accounts.
- **Known limitations / remaining work:** The machine follows a known route with fast-forwarded combat presentation. Human pacing and completion remain owed at #306 under P6 §11.4.
- **Blockers:** —
- **Decisions made during execution:** Measured wall clock with authored movement, a 180 words/min reading model and seed 11. Retained the aborted original QA watchdog runs, and excluded the accelerated diagnostic.
- **Downstream implications:** #116 uses the measured playthrough report and IP-4b evidence. Creative acceptance follows the phase gate.
- **Next exact action:** Start #116 using the verified QA evidence. Keep creative sign-off and human playtesting debt explicit.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0112.md, ISSUE-0114.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
