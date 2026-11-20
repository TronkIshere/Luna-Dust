<!-- issue-context
issue: 1
key: P0-DEC-01
schema: 1
generated: 2026-11-20
-->
# Issue #1 — P0-DEC-01: execution context

> Execution and handoff packet for [#1](https://github.com/TronkIshere/Luna-Dust/issues/1). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 1 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) |
| Title | [P0-DEC-01] Record team capacity, roles, availability and experience (OQ-32) |
| Key | `P0-DEC-01` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** OQ-32 is the only P0 blocker. Every estimate in PHASE_BREAKDOWN §8 and the P1 time-box depend on the real team, which is currently an unverified assumption (PA-3: 4–6 FTE).
- **Expected result:** The owner records the actual team composition so P1 can be sized and owners can be assigned.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).

**Included**

- Number of people, roles (Godot, Java, art, design/writing, audio, production), weekly availability, and experience with Godot 4, Java servers, PostgreSQL, and Solana
- Whether work is full-time or part-time
- Who is the decision owner for ADRs and for owner-only decisions

**Excluded**

- Assigning GitHub users to issues (done only after this decision, by the owner)
- Changing any product decision

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) — §8

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/planning/PHASE_BREAKDOWN.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| OQ-32 | owner decision / gate | [#1](ISSUE-0001.md) `P0-DEC-01` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 1 --json state,title` and `gh api repos/{owner}/{repo}/issues/1/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/1-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Owner-only: the owner answers OQ-32 (team size, roles, availability, experience). Record roles, not personal data. Then update PA-3 and name the ADR/decision owner roles that every later decision issue relies on.
9. Issue guidance: Record the answer in docs/OPEN_QUESTIONS_AND_DECISIONS.md (OQ-32, PA-3) and in PHASE_BREAKDOWN §8
10. Issue guidance: If capacity differs materially from PA-3, flag the phases whose estimates must be re-planned
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 1 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-DEC-01] …" --body "Closes #1 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/PHASE_BREAKDOWN.md`.
- **Create / deliver:** Capacity statement in OPEN_QUESTIONS_AND_DECISIONS.md; List of phase estimates flagged for re-planning, if any
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/planning/PHASE_BREAKDOWN.md §8.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0001.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | OQ-32 is marked resolved with date and decision-maker role | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | PA-3 is updated to match the confirmed team (or explicitly kept, with a reason) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Each P1 research area and experiment can be matched to a role that has capacity (an input to P0-PLN-01) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | The decision owner(s) for ADRs and owner-only decisions are named by role | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Options and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 6 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** [#2](ISSUE-0002.md) `P0-DOC-01`, [#3](ISSUE-0003.md) `P0-ENV-01`, [#4](ISSUE-0004.md) `P0-ENV-02`, [#5](ISSUE-0005.md) `P0-ENV-03`
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#6](ISSUE-0006.md) `P0-PLN-01`, [#7](ISSUE-0007.md) `P0-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/planning/PHASE_BREAKDOWN.md §8
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0001.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** BLOCKED
- **Status detail:** the reviewer-policy part of OQ-32 is decided: Hybrid, owner, 2026-11-21. It is recorded in §3.1 and in GITHUB_WORKFLOW §5.1. Everything else waits for the owner's answers to OQ-32 (owner-only decision).
- **Started:** 2026-11-21. P0 approval: [owner record on #7](https://github.com/TronkIshere/Luna-Dust/issues/7#issuecomment-7049041263).
- **Branch:** `docs/1-p0-dec-01` (worktree `D:/MiniProject/Luna-Dust-issue-1`)
- **PR:** [#149](https://github.com/TronkIshere/Luna-Dust/pull/149) (draft, `Refs #1`)
- **Last verified commit:** `08582e5` (`origin/master` at branch time)
- **Merged commit:** —
- **Work completed:**
  - Draft OQ-32 decision record in docs/OPEN_QUESTIONS_AND_DECISIONS.md §3.1: options and consequences with sources, and blank owner fields.
  - 2026-11-21: recorded the owner's Hybrid reviewer-policy decision in §3.1. It supersedes an earlier, unrecorded selection of pure solo review, which is not implemented.
  - Wrote the policy into GITHUB_WORKFLOW.md: new §5.1 (default, exception, evidence, return to default, and how the DoD wording is read), plus §3.2, §5, §6.1 and §6.3 aligned to it.
  - 2026-11-21: added the owner's definition of a qualified independent reviewer, word for word, to GITHUB_WORKFLOW §5.1 and §3.1 (it replaces the open "which roles count" row). The Hybrid policy is unchanged.
- **Files changed:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md`: §3.1 only. The OQ-32 row and PA-3 are unchanged.
  - `docs/planning/execution/GITHUB_WORKFLOW.md`: §3.2, §5, new §5.1, §6.1, §6.3.
  - This §M.
- **Tests run and results:** see the PR body for the latest run. Commands: `python scripts/planning/issue_context.py check --issue 1 --offline`, `python scripts/planning/issue_context.py check --offline`, plus a session link and anchor checker over README.md + docs/** (not committed).
- **AC status:** 0/6 verified.
  - AC 5 (options and consequences) is prepared in §3.1 for review.
  - AC 4 (decision owners named by role): partly addressed. The review fallback names the owner role. The decision-owner roles for ADRs and owner-only decisions are still blank.
  - AC 1–3 and AC 6 need the owner's remaining answers.
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** after the owner answers:
  - record the answers word for word, with date and role, in §3.1;
  - mark OQ-32 resolved;
  - update or keep PA-3, with a reason;
  - update PHASE_BREAKDOWN §8;
  - flag the phases to re-plan.
  PHASE_BREAKDOWN.md is not touched yet.
- **Blockers:** owner-only:
  - the remaining OQ-32 answers: team capacity, roles, availability, experience, machines, decision-owner roles, PA-3, and phases to re-plan.
  - The reviewer policy is no longer a blocker: Hybrid permits a documented owner self-review while no independent reviewer exists.
- **Decisions made during execution:** owner decisions, 2026-11-21: the Hybrid review policy, and the definition of a qualified independent reviewer (both in GITHUB_WORKFLOW §5.1 and §3.1). Recorded as the owner stated it. Claude made no decision and inferred no other answer.
- **Downstream implications:**
  - Unblocks #6 `P0-PLN-01` (capacity) and #4 AC 1/2/4 (machine list). It is input to #7.
  - The Hybrid policy, once merged, gives every PR a documented review path (GITHUB_WORKFLOW §5.1).
  - PR #146 (#3) adds CONTRIBUTING.md, issue templates and a PR template that say "≥ 1 approving review" with no mention of the exception. §5.1's "Where other documents say approved" clause covers them. **Deferred by owner decision (2026-11-21):** align CONTRIBUTING.md §3/§4, the four issue templates (DoD line, PR line) and the PR template (review line plus a separate merge-authorization line) with §5.1, after #146 merges, on a new branch from `master`. #146 stays unmodified while it is open. No follow-up branch exists yet.
  - The §M records of #3 (PR #146) and #4 (PR #147) list "no independent reviewer" as a blocker. They can use §5.1 after this merges.
- **Next exact action:** the owner reviews this PR's §5.1 wording, answers the remaining *(owner)* fields of §3.1 (or states them on #1), and separately authorizes the merge.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | Branch `docs/1-p0-dec-01` from `08582e5`. Drafted the OQ-32 decision record (§3.1) with blank owner fields. Opened draft PR #149 (Refs #1). No decision recorded. |
| 2026-11-21 | Recorded the owner's Hybrid reviewer-policy decision (§3.1) and wrote it into GITHUB_WORKFLOW §5.1. §3.2, §5, §6.1 and §6.3 aligned. The 144 context documents are not rewritten: §5.1 defines how their DoD wording is read. |
| 2026-11-21 | Added the owner's qualified-reviewer definition (§5.1, §3.1). Recorded the #146 wording alignment as deferred until #146 merges. |
