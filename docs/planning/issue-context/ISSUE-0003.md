<!-- issue-context
issue: 3
key: P0-ENV-01
schema: 1
generated: 2026-11-20
-->
# Issue #3 — P0-ENV-01: execution context

> Execution and handoff packet for [#3](https://github.com/TronkIshere/Luna-Dust/issues/3). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 3 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) |
| Title | [P0-ENV-01] Repository conventions — contribution guide, issue/PR templates, reference-licence policy |
| Key | `P0-ENV-01` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Infrastructure and tooling |
| Type | implementation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The repository has no CONTRIBUTING guide, issue or PR templates, or policy for using external reference code. P1 studies many external repositories, some under copyleft licences.
- **Expected result:** Establish the minimal conventions every later issue relies on (docs/planning/execution/GITHUB_WORKFLOW.md defines the workflow).
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- **Feeds:** [#7](ISSUE-0007.md) `P0-GATE-01` (integration/acceptance checkpoint).

**Included**

- CONTRIBUTING.md summarising branch naming, PR rules, review expectations, and the Definition of Done
- .github/ISSUE_TEMPLATE (task, experiment, decision, integration) mirroring the issue structure used in this backlog
- .github/pull_request_template.md (linked issue, AC evidence, tests run, docs updated)
- A reference-licence policy (study-only for GPL/AGPL; permissive adaptation only with attribution and team approval)
- Issue templates include an "Execution context" field pointing to docs/planning/issue-context/; the PR template includes a checkbox for updating the context document (§M)

**Excluded**

- Branch protection (not available on the current GitHub plan for private repositories — see GITHUB_WORKFLOW.md)
- CODEOWNERS (no confirmed people yet)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/execution/GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `.github/ISSUE_TEMPLATE` — PLANNED (not yet created)
  - `.github/ISSUE_TEMPLATE/*.md` — PLANNED (not yet created)
  - `.github/pull_request_template.md` — PLANNED (not yet created)
  - `docs/planning/execution/GITHUB_WORKFLOW.md` — EXISTS
  - `docs/planning/issue-context` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 3 --json state,title` and `gh api repos/{owner}/{repo}/issues/3/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/3-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/3-p0-env-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Implement only the **Included** scope: conventions, environment or CI scaffolding with no gameplay, backend or Solana logic (P0 plan §2).
7. Verify every AC exactly as worded and attach the evidence named in §I.
8. Mirror GITHUB_WORKFLOW.md; do not create a second workflow definition. Issue templates get an "Execution context" field; the PR template gets a checkbox "Context document §M updated" (ISSUE_CONTEXT_WORKFLOW.md).
9. No CI exists yet (#5 depends on this issue): verify the templates by opening a draft issue/PR in the GitHub UI and attaching screenshots.
10. Issue guidance: Keep templates consistent with docs/planning/execution/GITHUB_WORKFLOW.md. Do not create a second workflow definition.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 3 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-ENV-01] …" --body "Closes #3 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/execution/GITHUB_WORKFLOW.md`.
- **Create / deliver:** CONTRIBUTING.md; .github/ISSUE_TEMPLATE/*.md; .github/pull_request_template.md; docs/planning/execution/GITHUB_WORKFLOW.md updated with any agreed changes (paths: `.github/ISSUE_TEMPLATE/*.md`, `.github/pull_request_template.md`, `docs/planning/execution/GITHUB_WORKFLOW.md`)
- **Modify (documentation):** CONTRIBUTING.md, docs/planning/execution/GITHUB_WORKFLOW.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0003.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Opening a new issue on GitHub offers the four templates | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |
| 2 | Opening a PR pre-fills the PR template | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |
| 3 | CONTRIBUTING.md links to GITHUB_WORKFLOW.md and contains the licence policy | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |
| 5 | Each issue template contains the backlog sections (Context, Objective, Scope, Prerequisites, Deliverables, Acceptance Criteria, Definition of Done, Dependencies, Branch and PR) and an "Execution context" field (checked against one existing issue) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | The PR template contains a checkbox for updating the issue context document §M | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No product tests in P0 (P0 plan §7): verification is the evidence named in §I (checklists, demonstrations, CI runs).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** [#4](ISSUE-0004.md) `P0-ENV-02`, [#5](ISSUE-0005.md) `P0-ENV-03`
- **Integration point:** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Downstream consumers (wait for this issue):** [#5](ISSUE-0005.md) `P0-ENV-03`, [#7](ISSUE-0007.md) `P0-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: CONTRIBUTING.md, docs/planning/execution/GITHUB_WORKFLOW.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0003.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-21
- **Branch:** `feature/3-p0-env-01` (GITHUB_WORKFLOW.md §4.1). Originally pushed as `feature/issue-3-repository-conventions`; renamed 2026-11-21 at the owner's request, same commits.
- **PR:** [#146](https://github.com/TronkIshere/Luna-Dust/pull/146). Supersedes [#145](https://github.com/TronkIshere/Luna-Dust/pull/145), closed unmerged because GitHub cannot change a PR's head branch. Implementation commit `b7f4ef7`.
- **Last verified commit:** `08582e5` (`origin/master` at branch time)
- **Merged commit:** —
- **Work completed:** CONTRIBUTING.md (summary of GITHUB_WORKFLOW.md: issues, branches, PRs/review, merging authority, Definition of Done; §6 reference-code licence policy restating RESEARCH_AND_REFERENCE_PLAN.md §1). Four issue templates (task, experiment, decision, integration) with the backlog section structure and an "Execution context" section. PR template with linked issue, AC evidence, tests run, documents updated, contract notes, external-code declaration and a "Context document §M updated" checkbox. GITHUB_WORKFLOW.md header now links the delivered files and states that workflow changes are made there first.
- **Files changed:** `CONTRIBUTING.md` (new); `.github/ISSUE_TEMPLATE/{task,experiment,decision,integration}.md` (new); `.github/pull_request_template.md` (new); `docs/planning/execution/GITHUB_WORKFLOW.md` (header paragraph); this document (§M).
- **Tests run and results:** `python scripts/planning/issue_context.py check --offline` → 144 checked, 0 errors, 0 warnings. Relative-link and heading-anchor check over CONTRIBUTING.md, GITHUB_WORKFLOW.md and the PR template → 0 broken. Every repository path quoted in the templates exists. `## ` headings of all four templates diffed against issue #3's body → identical (11 sections, in order). No CI exists yet (#5).
- **AC status:** 0/6 verified by a reviewer. Prepared: AC 3, 5, 6 (document inspection, see PR body). AC 1, 2 need screenshots of the new-issue chooser and a pre-filled PR — GitHub reads templates from the default branch, so they can only be shown after merge. AC 4 needs a non-author review and the owner's merge.
- **Final interfaces and contracts:** none (conventions only).
- **Known limitations / remaining work:** `docs/planning/issue-context/INDEX.md` Handoff column for #3 not updated (rebuild with `issue_context.py index` after merge, to avoid conflicts with the parallel #4 branch). Task template carries no default type label (the type varies). After #1, record merge-authorised roles in CONTRIBUTING.md §4.
- **Blockers:** no independent reviewer. The only repository collaborator is the owner account `TronkIshere`, which also authored the PR, so it can neither approve nor be approved (GITHUB_WORKFLOW.md §5, §6.1). Review is waiting on a second person (#1 OQ-32).
- **Decisions made during execution:** P0 approved by the owner in the session of 2026-11-21 (owner's message; not yet recorded on #7 or in PHASE_STATUS.md, which still shows AWAITING APPROVAL). No ADR or owner decision made.
- **Downstream implications:** #5 (CI) can reference CONTRIBUTING.md and the PR template's "Tests and checks run" section. #7 gate evidence: this PR plus post-merge screenshots for AC 1–2.
- **Next exact action:** An independent reviewer approves #146. Reviewer inspects AC 3/5/6; owner merges (squash). After merge: screenshot the issue chooser and a pre-filled PR for AC 1–2, set §M `DONE` with the merged commit, rebuild INDEX.md, comment on #5 and #7.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; CONTRIBUTING.md; GITHUB_WORKFLOW.md §5–§6

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | Verified Ready (no blockers; P0 approved by owner in session). Created branch in a separate worktree, delivered CONTRIBUTING.md, 4 issue templates, PR template, GITHUB_WORKFLOW.md header. Offline check and link check pass. PR opened for review. |
| 2026-11-21 | Renamed branch to `feature/3-p0-env-01`. The rename closed #145, so I restored the old branch, reopened #145, then opened #146 from the new branch and closed #145 as superseded. Diff scope re-checked (8 files, #3 only). Blocked on independent review. |
