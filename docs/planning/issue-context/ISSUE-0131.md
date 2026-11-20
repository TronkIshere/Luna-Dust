<!-- issue-context
issue: 131
key: P8-DEC-38
schema: 1
generated: 2026-11-20
-->
# Issue #131 — P8-DEC-38: execution context

> Execution and handoff packet for [#131](https://github.com/TronkIshere/Luna-Dust/issues/131). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 131 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#131](https://github.com/TronkIshere/Luna-Dust/issues/131) |
| Title | [P8-DEC-38] Decide OQ-38 and OQ-33 — World-state scope (global vs. shards) and the lunar-phase calendar |
| Key | `P8-DEC-38` |
| Phase | P8 — Live Operations and Next Canto ([plan](../phases/P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** These decisions shape World Director v2 automation.
- **Expected result:** The owner records the world-state scope and the calendar source for lunar-phase modifiers.
- **Contribution to the phase:** Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.
- **Feeds:** [#132](ISSUE-0132.md) `P8-LO-02` (integration/acceptance checkpoint).

**Included**

- Options and consequences for data model and fairness

**Excluded**

- Implementation

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P8:** Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #126 `P7-GATE-G2` Gate G2 — Canto I launch decision and release (P7 closure) | Phase gate | The owner records the G2 decision and Canto I is released. | [ISSUE-0126.md](ISSUE-0126.md) | OPEN |

#### #126 `P7-GATE-G2`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** G2 record and release notes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #126 is CLOSED with accepted evidence; [ISSUE-0126.md](ISSUE-0126.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| OQ-33 | owner decision / gate | [#131](ISSUE-0131.md) `P8-DEC-38` | OPEN | Decided/recorded by **this issue** |
| OQ-38 | owner decision / gate | [#131](ISSUE-0131.md) `P8-DEC-38` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 131 --json state,title` and `gh api repos/{owner}/{repo}/issues/131/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/131-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 131 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P8-DEC-38] …" --body "Closes #131 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`.
- **Create / deliver:** OQ-38 and OQ-33 decisions recorded
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0131.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Both decisions are recorded with consequences for P8-LO-02 | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | Options and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#126](ISSUE-0126.md) `P7-GATE-G2` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#132](ISSUE-0132.md) `P8-LO-02`
- **Downstream consumers (wait for this issue):** [#132](ISSUE-0132.md) `P8-LO-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #126.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0131.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `docs/131-p8-dec-38`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/3 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** #126 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #126 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0126.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
