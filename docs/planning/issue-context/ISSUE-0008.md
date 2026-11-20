<!-- issue-context
issue: 8
key: P1-PLN-01
schema: 1
generated: 2026-11-20
-->
# Issue #8 — P1-PLN-01: execution context

> Execution and handoff packet for [#8](https://github.com/TronkIshere/Luna-Dust/issues/8). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 8 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) |
| Title | [P1-PLN-01] Agree evaluation criteria and thresholds for all P1 experiments before implementation |
| Key | `P1-PLN-01` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Planning |
| Type | documentation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Evidence-based decisions require criteria fixed before results exist. E-07 thresholds in RESEARCH_AND_REFERENCE_PLAN §5.2 are proposals only.
- **Expected result:** The team confirms or edits the evaluation criteria of E-01…E-14, including E-07 thresholds and the minimum target PC for E-06.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Criteria review for E-01…E-14
- E-07 thresholds (packaging, startup, latency, iteration speed, consistency, change effort, debuggability)
- Definition of the minimum target PC

**Excluded**

- Running any experiment

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §5, §5.2

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #7 `P0-GATE-01` P0 phase closure — alignment and environment ready for P1 | Phase gate | Verify every P0 exit criterion with evidence and mark P0 DONE in PHASE_STATUS.md. | [ISSUE-0007.md](ISSUE-0007.md) | OPEN |

#### #7 `P0-GATE-01`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Closure note in docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md with links to evidence
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #7 is CLOSED with accepted evidence; [ISSUE-0007.md](ISSUE-0007.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 8 --json state,title` and `gh api repos/{owner}/{repo}/issues/8/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/8-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/8-p1-pln-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Edit only the documents named in Deliverables. Keep links relative and run the link/planning checks before the PR.
7. Issue guidance: Edit RESEARCH_AND_REFERENCE_PLAN.md §5 directly. Record that the criteria are "agreed on <date>".
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 8 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-PLN-01] …" --body "Closes #8 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** Updated RESEARCH_AND_REFERENCE_PLAN.md §5 with agreed criteria
- **Modify (documentation):** docs/planning/RESEARCH_AND_REFERENCE_PLAN.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0008.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every experiment E-01…E-14 has agreed, measurable criteria, marked "agreed" with a date | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | E-07 thresholds are marked agreed (edited values are recorded with a reason) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | The minimum target PC specification is recorded | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | No experiment issue has started implementation before this issue closes (checked against branch history) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Document changes reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |

## J. Test and validation strategy

- Markdown link check (CI from #5; planning docs: `python scripts/planning/issue_context.py check --offline`).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#7](ISSUE-0007.md) `P0-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#16](ISSUE-0016.md) `P1-GD-E01`, [#17](ISSUE-0017.md) `P1-GD-E02`, [#18](ISSUE-0018.md) `P1-GD-E03`, [#19](ISSUE-0019.md) `P1-GD-E04`, [#20](ISSUE-0020.md) `P1-GD-E05`, [#21](ISSUE-0021.md) `P1-ART-E06`, [#22](ISSUE-0022.md) `P1-RB-E07`, [#23](ISSUE-0023.md) `P1-RB-E08`, [#24](ISSUE-0024.md) `P1-RB-E09`, [#25](ISSUE-0025.md) `P1-BE-E10`, [#26](ISSUE-0026.md) `P1-BE-E11`, [#27](ISSUE-0027.md) `P1-SOL-E12`, [#28](ISSUE-0028.md) `P1-SOL-E13`, [#29](ISSUE-0029.md) `P1-SOL-E14`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #7.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/RESEARCH_AND_REFERENCE_PLAN.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0008.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `docs/8-p1-pln-01`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/5 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** #7 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #7 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0007.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
