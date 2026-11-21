<!-- issue-context
issue: 151
key: P0-GOV-01
schema: 1
generated: 2026-11-21
-->
# Issue #151 — P0-GOV-01: execution context

> Execution and handoff packet for [#151](https://github.com/TronkIshere/Luna-Dust/issues/151). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 151 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#151](https://github.com/TronkIshere/Luna-Dust/issues/151) |
| Title | [P0-GOV-01] Hybrid review policy — independent review by default, documented solo-review exception |
| Key | `P0-GOV-01` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Infrastructure and tooling |
| Type | decision |
| Estimate | S (≤ 1 person-day) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-21 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** GITHUB_WORKFLOW.md requires "≥ 1 approving review by someone other than the author" for every PR. The repository has one collaborator, the Project Owner, so that rule cannot be met. On 2026-11-21 the Project Owner decided a Hybrid review policy and a qualified-reviewer definition. Both were first drafted inside PR #149 (#1). Decision D8 moves them into this issue.
- **Expected result:** Put the Project Owner's Hybrid review policy and qualified-reviewer definition on `master` as the single review rule in GITHUB_WORKFLOW.md, and register the decision in OPEN_QUESTIONS_AND_DECISIONS.md.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- **Feeds:** [#7](ISSUE-0007.md) `P0-GATE-01` (integration/acceptance checkpoint).

**Included**

- GITHUB_WORKFLOW.md: new §5.1 (default independent review; solo-review exception and its required content; the exact sentence "This is a solo-review exception, not a GitHub approving review."; merge authorization kept separate; return to the default) and the qualified-reviewer definition, verbatim.
- GITHUB_WORKFLOW.md §3.2, §5, §6.1 and §6.3 aligned to §5.1.
- OPEN_QUESTIONS_AND_DECISIONS.md: the decision registered as a confirmed direction, with date and role.

**Excluded**

- CONTRIBUTING.md and the templates (they arrive with #3 `P0-ENV-01`, PR #146; aligned in #3's follow-up PR by decision D9).
- OQ-32 team capacity (#1).

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md) — §1
- [docs/planning/execution/GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md) — §3.2, §5.1

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-21); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/planning/execution/GITHUB_WORKFLOW.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| OQ-32 | owner decision / gate | [#1](ISSUE-0001.md) `P0-DEC-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 151 --json state,title` and `gh api repos/{owner}/{repo}/issues/151/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/151-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Issue guidance: Use the Project Owner's wording exactly where it is quoted. Do not weaken the independent-review default.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 151 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-GOV-01] …" --body "Closes #151 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/execution/GITHUB_WORKFLOW.md`.
- **Create / deliver:** docs/planning/execution/GITHUB_WORKFLOW.md §5.1 and aligned §3.2, §5, §6.1, §6.3; docs/OPEN_QUESTIONS_AND_DECISIONS.md §1 entry (paths: `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/execution/GITHUB_WORKFLOW.md`)
- **Modify (documentation):** docs/planning/execution/GITHUB_WORKFLOW.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0151.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | GITHUB_WORKFLOW.md §5.1 states the default, the solo-review exception with every required element, the exact sentence "This is a solo-review exception, not a GitHub approving review.", separate merge authorization, and the return to the default | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | The qualified-reviewer definition appears verbatim in §5.1 | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | GITHUB_WORKFLOW.md §3.2, §5, §6.1 and §6.3 refer to §5.1, and no rule there requires a non-author approval without the exception | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | The decision is registered in OPEN_QUESTIONS_AND_DECISIONS.md with date and decision-maker role | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** The decision is registered in OPEN_QUESTIONS_AND_DECISIONS.md with date and decision-maker role
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** [#1](ISSUE-0001.md) `P0-DEC-01`, [#2](ISSUE-0002.md) `P0-DOC-01`, [#3](ISSUE-0003.md) `P0-ENV-01`, [#4](ISSUE-0004.md) `P0-ENV-02`
- **Integration point:** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/execution/GITHUB_WORKFLOW.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0151.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Status detail:** AC 1–4 have evidence. AC 4's owner comment is [here](https://github.com/TronkIshere/Luna-Dust/issues/151#issuecomment-7058463431). Waiting for the Project Owner's personal review (solo-review exception) and a separate merge authorization.
- **Started:** 2026-11-21. Split out of #1 by Project Owner decision D8.
- **Branch:** `docs/151-p0-gov-01`
- **PR:** [#152](https://github.com/TronkIshere/Luna-Dust/pull/152) (`Refs #151`)
- **Last verified commit:** `08582e5` (`origin/master` at branch time)
- **Merged commit:** —
- **Work completed:**
  - GITHUB_WORKFLOW.md: new §5.1 Hybrid policy with the qualified-reviewer definition, plus §3.2, §5, §6.1 and §6.3 aligned to it. The text moved from PR #149 commits `69fe27e` and `ba80588`, with two changes: provenance now points to C-14 and #151 instead of OQ-32 §3.1, and the self-review is stated as performed by the Project Owner personally.
  - OPEN_QUESTIONS_AND_DECISIONS.md §1: C-14 registered. Project Owner decision comment on #151: [issuecomment-7058463431](https://github.com/TronkIshere/Luna-Dust/issues/151#issuecomment-7058463431).
  - `9869b57`: §5 and §6.3 state that no CI means "not applicable", never CI green, with local checks linked. §5.1 item 2 excludes the merge-authorization item from the solo-review checklist. INDEX row synced.
  - This context document generated, and INDEX.md gained one row.
- **Files changed:** `docs/planning/execution/GITHUB_WORKFLOW.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (§1, one row), `docs/planning/issue-context/ISSUE-0151.md` (new), `docs/planning/issue-context/INDEX.md` (one row).
- **Tests run and results:**
  - `python scripts/planning/issue_context.py check --offline` → 145 checked, 0 errors, 0 warnings.
  - A session link and anchor checker over root *.md, docs/** and .github/** (not committed) → 0 broken files, 0 broken anchors.
  - `grep -c` for the exact required sentence → 1. For the verbatim definition → 1.
- **AC status:**

| AC | Status | Evidence |
|---|---|---|
| 1. §5.1 elements, exact sentence, separate merge authorization, return to default | PASS (pending owner review) | GITHUB_WORKFLOW §5.1 |
| 2. Definition verbatim | PASS (pending owner review) | §5.1 line 110 |
| 3. §3.2/§5/§6.1/§6.3 refer to §5.1 | PASS (pending owner review) | GITHUB_WORKFLOW lines 49, 96, 139, 155 |
| 4. Decision registered with date and role | PASS (pending owner review) | C-14 + [owner comment](https://github.com/TronkIshere/Luna-Dust/issues/151#issuecomment-7058463431) |
| 5. Reviewed and merged via PR | PENDING | PR #152: owner review, then merge authorization |

- **Final interfaces and contracts:** GITHUB_WORKFLOW §5.1 (anchor `#51-review-policy-hybrid`) is the review rule that every other P0 PR's review relies on.
- **Known limitations / remaining work:** CONTRIBUTING.md and the templates are aligned inside PR #146 itself (D9, consolidated 2026-11-21).
- **Blockers:** the Project Owner's personal review under §5.1 (no qualified independent reviewer is available), then a separate merge authorization.
- **Decisions made during execution:** none by Claude. Project Owner decisions recorded: the Hybrid policy and the qualified-reviewer definition (2026-11-21), and D8, the split (2026-11-21).
- **Downstream implications:** once merged, the solo-review comments for #146, #150 and later PRs cite `master`'s §5.1. #149 no longer carries the policy.
- **Next exact action:** the Project Owner reviews PR #152, posts their own solo-review exception comment, and authorizes the merge. After the merge, the merged SHA and `DONE` are recorded in the #7 gate PR #148 (Project Owner consolidation decision, 2026-11-21). Close #151 once every AC has evidence.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; GITHUB_WORKFLOW.md §5–§6

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | Created #151 (D8 split). Branch from `08582e5`. Moved the Hybrid policy from #149. Registered C-14. Opened PR #152. |
