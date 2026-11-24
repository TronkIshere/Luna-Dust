<!-- issue-context
issue: 73
key: P4-QA-02
schema: 1
generated: 2026-11-20
-->
# Issue #73 — P4-QA-02: execution context

> Execution and handoff packet for [#73](https://github.com/TronkIshere/Luna-Dust/issues/73). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 73 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#73](https://github.com/TronkIshere/Luna-Dust/issues/73) |
| Title | [P4-QA-02] Playtest protocol — tester recruitment, consent, interview script, measurable G1 metrics |
| Key | `P4-QA-02` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Quality assurance |
| Type | documentation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** G1 must be measured, not felt. Preparing the protocol can start before P3 ends.
- **Expected result:** A protocol that turns the G1 criteria into measurable metrics and an interview guide.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- **Feeds:** [#75](ISSUE-0075.md) `P4-QA-03` (integration/acceptance checkpoint).

**Included**

- Recruitment plan for 30–60 testers, consent and data handling, interview script, metric definitions mapped to the P3 log format

**Excluded**

- Running playtests

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ROADMAP.md](../../ROADMAP.md) — §3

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

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#72](ISSUE-0072.md) `P3-GATE-01` — Verify P3 exit criteria and mark P3 DONE. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md` — PLANNED (not yet created)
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
2. Verify readiness on GitHub: `gh issue view 73 --json state,title` and `gh api repos/{owner}/{repo}/issues/73/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/73-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/73-p4-qa-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Edit only the documents named in Deliverables. Keep links relative and run the link/planning checks before the PR.
7. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 73 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
8. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-QA-02] …" --body "Closes #73 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ROADMAP.md`.
- **Create / deliver:** docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md (paths: `docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0073.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every G1 criterion in ROADMAP §3 has a metric or interview question with a pass threshold | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | Consent and data-handling text is approved by the owner | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 3 | The metrics map to fields produced by P3-QA-01 | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Document changes reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |

## J. Test and validation strategy

- Markdown link check (CI from #5; planning docs: `python scripts/planning/issue_context.py check --offline`).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#7](ISSUE-0007.md) `P0-GATE-01` (OPEN)
- **Soft dependencies:** [#72](ISSUE-0072.md) `P3-GATE-01`
- **Can run in parallel with:** [#70](ISSUE-0070.md) `P3-INT-03`
- **Integration point:** [#75](ISSUE-0075.md) `P4-QA-03`
- **Downstream consumers (wait for this issue):** [#75](ISSUE-0075.md) `P4-QA-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #7.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0073.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-25
- **Branch:** `docs/73-p4-qa-02`
- **PR:** [#234](https://github.com/TronkIshere/Luna-Dust/pull/234)
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** [Playtest protocol](../phases/evidence/P4_PLAYTEST_PROTOCOL.md): session format, facilitator rules, data-quality gates, interview script Q1–Q8, consent and data handling, recruitment plan, G1 metrics M1a–M5 with thresholds mapped to the P3-QA-01 log fields, P4 decision inputs and the #76 hand-off.
- **Files changed:** `docs/planning/phases/evidence/P4_PLAYTEST_PROTOCOL.md` (new), this §M.
- **Tests run and results:** `python scripts/ci/check_links.py`: 0 broken links. `python scripts/planning/issue_context.py check --issue 73 --offline`.
- **AC status:** 4/4. AC 1 and AC 3: protocol §6 table. AC 2: [owner approval](https://github.com/TronkIshere/Luna-Dust/issues/73#issuecomment-7140713783), with ages 13 and up and developer plus machine sessions. AC 4: PR #234.
- **Final interfaces and contracts:** No code, wire or log-schema change. The protocol consumes the P3-QA-01 log schema v1 unchanged, including the `response` event fields (`wants_to_continue`, `recalled_character`, `unfair_death`).
- **Known limitations / remaining work:** The build has no in-game `response` form. The facilitator sheet uses the same fields unless #74 adds one. #231 limits M5 tracing for out-of-combat deaths until it is fixed.
- **Blockers:** None. #7 and #72 are closed.
- **Decisions made during execution:** Owner, 2026-11-25: testers aged 13 and up (13–17 with a guardian's agreement). P4 sessions are played by the developer plus automated machine sessions, labelled by source, with no 30–60 target. "Most" means > 50 %. M3 needs ≥ 70 %. Hesitation is ≥ 5 s or pushing on. M5 needs zero untraced complaints. Thresholds freeze at merge.
- **Downstream implications:** #74 should fix #231 and may add an in-game `response` form. #75 runs at least 3 developer sessions (one of them the 2-hour soak) plus machine sessions by §5.1. #76 computes §6 per source label and records unmeasured human metrics as pending. #77 owns decisions on failed or pending metrics.
- **Next exact action:** Merge PR #234, close #73 and notify #75.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; [P4_PLAYTEST_PROTOCOL.md](../phases/evidence/P4_PLAYTEST_PROTOCOL.md); [P3_PLAYTEST_LOG.md](../phases/evidence/P3_PLAYTEST_LOG.md)

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Wrote the playtest protocol and opened the PR. |
