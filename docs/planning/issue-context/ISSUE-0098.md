<!-- issue-context
issue: 98
key: P5-GATE-01
schema: 1
generated: 2026-11-25
-->
# Issue #98 — P5-GATE-01: execution context

> Execution and handoff packet for [#98](https://github.com/TronkIshere/Luna-Dust/issues/98). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 98 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) |
| Title | [P5-GATE-01] P5 phase closure — online backend foundation accepted |
| Key | `P5-GATE-01` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P5 exit criteria (PHASE_BREAKDOWN P5).
- **Expected result:** Verify P5 exit criteria and mark P5 DONE.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.

**Included**

- Check every exit criterion listed in the Acceptance Criteria against linked evidence (issue, PR, report, CI run)
- Record the result, date and evidence links in PHASE_STATUS.md and the phase plan §10

**Excluded**

- Doing or fixing the phase's work: a failed criterion goes back to its owning issue, and this gate stays open
- Changing exit criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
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
| #94 `P5-QA-01` Online failure, security and consistency tests (duplicates, crashes, disconnects, leakage, reconciliation) | Hard dependency | An automated suite proving P5 failure and security behaviour. | [ISSUE-0094.md](ISSUE-0094.md) | CLOSED |
| #97 `P5-INT-03` Integration IP-4a — Content-pack activation and save migration in the online backend | Hard dependency | The server activates a test pack, and stored saves migrate across a version bump in the online environment. | [ISSUE-0097.md](ISSUE-0097.md) | CLOSED |

#### #94 `P5-QA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Test suite + report docs/planning/phases/evidence/P5_FAILURE_TESTS.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #94 is CLOSED with accepted evidence; [ISSUE-0094.md](ISSUE-0094.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #97 `P5-INT-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Integration test + evidence
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #97 is CLOSED with accepted evidence; [ISSUE-0097.md](ISSUE-0097.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 98 --json state,title` and `gh api repos/{owner}/{repo}/issues/98/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/98-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/98-p5-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 98 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-GATE-01] …" --body "Closes #98 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Closure note in the P5 plan
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0098.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | IP-3 (P5-INT-02) and IP-4a (P5-INT-03) are accepted | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 2 | Two Godot clients verify the shared Sanctuary, direct trade, paired and separate encounters, locked rosters and automatic turns on timeout | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | Two Godot clients verify that eligible abandonment opens one contract and a valid hunt pays once. Test ordinary split play, agreed extraction, reconnect, ineligible attacks, duplicate claims and repeat-pair farming. The ledger reconciles. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | One Godot client verifies solo campaign progress from Sanctuary through a complete expedition and settlement without a partner, player trade or bounty contract | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | P5-QA-01 is accepted with 0 reconciliation discrepancies | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 6 | Guarantee boundaries are documented (effectively-once) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 7 | PHASE_STATUS.md shows P5 DONE | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Each phase-level exit criterion in the phase plan is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 9 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#94](ISSUE-0094.md) `P5-QA-01` (CLOSED), [#97](ISSUE-0097.md) `P5-INT-03` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`, [#121](ISSUE-0121.md) `P7-OPS-01`, [#135](ISSUE-0135.md) `P9-ADR-10`, [#139](ISSUE-0139.md) `P9-SOL-04`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0098.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-25
- **Branch:** `docs/98-p5-gate-01`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** P5 closure record (P5 plan §10.1) with every exit criterion mapped to evidence and the accepted limitations; PHASE_STATUS shows P5 DONE; §M of #89–#97 record their merges.
- **Files changed:** `docs/planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md` §10.1, `docs/planning/PHASE_STATUS.md`, `docs/planning/issue-context/ISSUE-0089.md` … `ISSUE-0098.md`, `INDEX.md`.
- **Tests run and results:** Local validation in the PR.
- **AC status:** AC 1–6 supplied in the PR (closure record), pending review.
- **Final interfaces and contracts:** P5 exit: online backend with identity, effectively-once commands, ledger, audit, hosted expedition authority, settlement, online client and content packs.
- **Known limitations / remaining work:** Local staging and one node until P7; staging migration with the first Canto pack (P6); online test for approach.initiative not written; human G1 metrics owed before G2 (#265).
- **Blockers:** None.
- **Decisions made during execution:** Project Owner accepted the P5 gate on 2026-11-25, recorded on the owner's behalf by a team member under delegation. [Decision](https://github.com/TronkIshere/Luna-Dust/issues/98#issuecomment-7165360043)
- **Downstream implications:** P6 and P7 can build on the online backend; P9 may start after P5.
- **Next exact action:** Review and merge the PR.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; P5 plan §10.1

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | All P5 issues closed. Recorded the owner's gate acceptance, the closure record and P5 DONE; opened the PR. |
