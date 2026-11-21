<!-- issue-context
issue: 7
key: P0-GATE-01
schema: 1
generated: 2026-11-21
-->
# Issue #7 — P0-GATE-01: execution context

> Execution and handoff packet for [#7](https://github.com/TronkIshere/Luna-Dust/issues/7). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 7 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) |
| Title | [P0-GATE-01] P0 phase closure — alignment and environment ready for P1 |
| Key | `P0-GATE-01` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-21 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P0 exit criteria (PHASE_BREAKDOWN §4, P0) must be demonstrated, not inferred from closed issues.
- **Expected result:** Verify every P0 exit criterion with evidence and mark P0 DONE in PHASE_STATUS.md.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).

**Included**

- Evidence review for each exit criterion

**Excluded**

- Any P1 work

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) — §4
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #1 `P0-DEC-01` Record team capacity, roles, availability and experience (OQ-32) | Hard dependency | The owner records the actual team composition so P1 can be sized and owners can be assigned. | [ISSUE-0001.md](ISSUE-0001.md) | CLOSED |
| #2 `P0-DOC-01` Publish the planning baseline to the repository (commit docs/ and README) | Hard dependency | With owner authorization, commit and push the documentation baseline so every issue's referenced document is readable by the team. | [ISSUE-0002.md](ISSUE-0002.md) | CLOSED |
| #3 `P0-ENV-01` Repository conventions — contribution guide, issue/PR templates, reference-licence policy | Hard dependency | Establish the minimal conventions every later issue relies on (docs/planning/execution/GITHUB_WORKFLOW.md defines the workflow). | [ISSUE-0003.md](ISSUE-0003.md) | CLOSED |
| #4 `P0-ENV-02` Developer environment — Godot 4.x, Java LTS, PostgreSQL (Docker), Solana CLI and local validator | Hard dependency | A reproducible setup guide, verified on each team member's machine. | [ISSUE-0004.md](ISSUE-0004.md) | OPEN |
| #5 `P0-ENV-03` Validation skeleton — local-first (issue-context, docs link check, Java and Godot placeholder builds); hosted CI deferred | Hard dependency | A minimal local validation command that later phases extend, documented as the repository's required check. | [ISSUE-0005.md](ISSUE-0005.md) | OPEN |
| #6 `P0-PLN-01` P1 research and experiment assignment and time-box | Hard dependency | Every P1 research area and experiment has an owner role and the P1 time-box is fixed. | [ISSUE-0006.md](ISSUE-0006.md) | OPEN |

#### #1 `P0-DEC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Capacity statement in OPEN_QUESTIONS_AND_DECISIONS.md; List of phase estimates flagged for re-planning, if any
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #1 is CLOSED with accepted evidence; [ISSUE-0001.md](ISSUE-0001.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #2 `P0-DOC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Merged PR containing README.md, docs/ and scripts/planning/
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #2 is CLOSED with accepted evidence; [ISSUE-0002.md](ISSUE-0002.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #3 `P0-ENV-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** CONTRIBUTING.md; .github/ISSUE_TEMPLATE/*.md; .github/pull_request_template.md; docs/planning/execution/GITHUB_WORKFLOW.md updated with any agreed changes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #3 is CLOSED with accepted evidence; [ISSUE-0003.md](ISSUE-0003.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #4 `P0-ENV-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/DEVELOPMENT_ENVIRONMENT.md; docker-compose file for PostgreSQL (dev only); An environment verification checklist with results per team member (role-based, no personal data)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #4 is CLOSED with accepted evidence; [ISSUE-0004.md](ISSUE-0004.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #5 `P0-ENV-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** scripts/ci/validate_local.py (with tests) and scripts/ci/check_links.py (with tests); Minimal empty Godot project and empty Java project used by the validation; .github/workflows/ci.yml (manual-only)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #5 is CLOSED with accepted evidence; [ISSUE-0005.md](ISSUE-0005.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #6 `P0-PLN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Assignment table in docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #6 is CLOSED with accepted evidence; [ISSUE-0006.md](ISSUE-0006.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-21); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `.github/`
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
  - `docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md` — EXISTS
  - `scripts/ci/validate_local.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| OQ-32 | owner decision / gate | [#1](ISSUE-0001.md) `P0-DEC-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 7 --json state,title` and `gh api repos/{owner}/{repo}/issues/7/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/7-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/7-p0-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Gate: collect evidence for each P0 exit criterion (OQ-32 record, merged baseline PR, environment checklist, green CI on master, P1 assignment table) and update PHASE_STATUS.md.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 7 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-GATE-01] …" --body "Closes #7 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Closure note in docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md with links to evidence (paths: `docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md`)
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0007.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | OQ-32 resolved (P0-DEC-01) and C-13 is recorded in the committed baseline (P0-DOC-01) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Environment verified on every team member's machine (P0-ENV-02 evidence) | Manual verification on each machine | Verification checklist entry per machine/OS with tool versions and command output | Every listed machine passes every step, or the failure has a documented workaround |
| 3 | Local validation (`python scripts/ci/validate_local.py`) passes every step on `master` on AM-1, with the output linked (P0-ENV-03 evidence). Hosted CI is deferred (Project Owner decision, 2026-11-21) and is never reported as green | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Every P1 research area and experiment has an owner role (P0-PLN-01) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | PHASE_STATUS.md shows P0 DONE with date and evidence links | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | Each phase-level exit criterion in the phase plan is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 7 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Tests/measurements named by the AC:** Local validation (`python scripts/ci/validate_local.py`) passes every step on `master` on AM-1, with the output linked (P0-ENV-03 evidence). Hosted CI is deferred (Project Owner decision, 2026-11-21) and is never reported as green
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#1](ISSUE-0001.md) `P0-DEC-01` (CLOSED), [#2](ISSUE-0002.md) `P0-DOC-01` (CLOSED), [#3](ISSUE-0003.md) `P0-ENV-01` (CLOSED), [#4](ISSUE-0004.md) `P0-ENV-02` (OPEN), [#5](ISSUE-0005.md) `P0-ENV-03` (OPEN), [#6](ISSUE-0006.md) `P0-PLN-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#8](ISSUE-0008.md) `P1-PLN-01`, [#9](ISSUE-0009.md) `P1-REF-01`, [#73](ISSUE-0073.md) `P4-QA-02`, [#99](ISSUE-0099.md) `P6-DEC-21`, [#101](ISSUE-0101.md) `P6-DEC-32`, [#122](ISSUE-0122.md) `P7-DEC-05`, [#128](ISSUE-0128.md) `P8-DEC-39`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #4, #5, #6.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0007.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `docs/7-p0-gate-01`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/7 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** #1 open, #2 open, #3 open, #4 open, #5 open, #6 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #1, #2, #3, #4, #5, #6 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0001.md, ISSUE-0002.md, ISSUE-0003.md, ISSUE-0004.md, ISSUE-0005.md, ISSUE-0006.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
