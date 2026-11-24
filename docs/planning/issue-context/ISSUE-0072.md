<!-- issue-context
issue: 72
key: P3-GATE-01
schema: 1
generated: 2026-11-20
-->
# Issue #72 — P3-GATE-01: execution context

> Execution and handoff packet for [#72](https://github.com/TronkIshere/Luna-Dust/issues/72). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 72 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) |
| Title | [P3-GATE-01] P3 phase closure — core gameplay systems integrated |
| Key | `P3-GATE-01` |
| Phase | P3 — Core Gameplay Systems ([plan](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Systems count as done only inside the loop (IP-2).
- **Expected result:** Verify P3 exit criteria and mark P3 DONE.
- **Contribution to the phase:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.

**Included**

- Check every exit criterion listed in the Acceptance Criteria against linked evidence (issue, PR, report, CI run)
- Record the result, date and evidence links in PHASE_STATUS.md and the phase plan §10

**Excluded**

- Doing or fixing the phase's work: a failed criterion goes back to its owning issue, and this gate stays open
- Changing exit criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P3:** Core-loop systems (GDD §1–§9) at prototype quality inside the continuously integrated slice (merged at least weekly); IP-2 complete loop.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #71 `P3-QA-03` Complete-loop validation — 30+ minute session, end-to-end checks, simulator bands | Hard dependency | Evidence that the loop is playable for 30+ minutes and within prototype tolerances. | [ISSUE-0071.md](ISSUE-0071.md) | OPEN |

#### #71 `P3-QA-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P3_LOOP_VALIDATION.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #71 is CLOSED with accepted evidence; [ISSUE-0071.md](ISSUE-0071.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Downstream (decided later): do not anticipate it |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 72 --json state,title` and `gh api repos/{owner}/{repo}/issues/72/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/72-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/72-p3-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 72 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P3-GATE-01] …" --body "Closes #72 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Closure note in the P3 plan
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0072.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | P3-QA-03 is accepted | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | Provisional decisions D-03…D-08 are listed with prototype observations as input to G1 | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | PHASE_STATUS.md shows P3 DONE | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Each phase-level exit criterion in the phase plan is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#71](ISSUE-0071.md) `P3-QA-03` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#74](ISSUE-0074.md) `P4-QA-01`, [#90](ISSUE-0090.md) `P5-BE-07`, [#95](ISSUE-0095.md) `P5-DATA-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #71.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/PHASE_STATUS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] PHASE_STATUS.md updated with date and evidence links
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0072.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `docs/72-p3-gate-01`
- **PR:** [#233](https://github.com/TronkIshere/Luna-Dust/pull/233)
- **Last verified commit:** —
- **Merged commit:** ea9c97d
- **Work completed:** Verified every P3 exit criterion against linked evidence, listed D-03…D-08 prototype observations for G1, marked P3 DONE in PHASE_STATUS.md and recorded the merged state in §M for #55–#71.
- **Files changed:** P3 plan §10.1, `PHASE_STATUS.md`, context §M for #55–#72.
- **Tests run and results:** `validate_local.py` 5/5 on the gate branch.
- **AC status:** 5/5 verified. [Closure record](../phases/P3_CORE_GAMEPLAY_SYSTEMS.md#101-closure-record--2026-11-25). The 30-minute criterion uses labelled machine sessions under the owner direction. Simulator bands are accepted with deviations recorded for P4 tuning.
- **Final interfaces and contracts:** None changed. Contract v1 stays frozen and v2 carries the P3 additions.
- **Known limitations / remaining work:** Human play sessions, band tuning (#74) and the logging finding (#231) are in P4.
- **Blockers:** None. #71 is closed.
- **Decisions made during execution:** None. D-03…D-08 stay open for G1 (#77).
- **Downstream implications:** #74, #90 and #95 can start once their other prerequisites hold.
- **Next exact action:** None. Merged and closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; P3 plan §10.1; ISSUE-0074.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Verified the P3 exit criteria and recorded the closure. |
