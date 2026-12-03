<!-- issue-context
issue: 459
key: P16-PACK-01
schema: 1
generated: 2026-12-03
-->
# Issue #459 — P16-PACK-01: execution context

> Execution and handoff packet for [#459](https://github.com/TronkIshere/Luna-Dust/issues/459). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 459 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#459](https://github.com/TronkIshere/Luna-Dust/issues/459) |
| Title | [P16-PACK-01] Assemble and rehearse the submission |
| Key | `P16-PACK-01` |
| Phase | P16 — Hackathon Submission Readiness ([plan](../phases/P16_HACKATHON_SUBMISSION_READINESS.md)) |
| Workstream | PACK |
| Type | release |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Make one small index of what the judge can open and in what order. No private credentials, data or internal review material.
- **Expected result:** Assemble and rehearse the submission.
- **Contribution to the phase:** Consolidate formal cases, player evidence and a reproducible submission package against one frozen candidate.

**Included**

- Implement the linked specification and attach the evidence listed in its acceptance criteria.

**Excluded**

- Mainnet, real-value transactions, unapproved wider devnet activation and unrelated work.
- New per-issue formal suites. Consolidated case authoring and execution are scoped to P16-QA-01.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P16:** Consolidate formal cases, player evidence and a reproducible submission package against one frozen candidate.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #456 `P16-DEMO-01` Package the playable and recorded demo | hard | Package the playable and recorded demo. | [ISSUE-0456.md](ISSUE-0456.md) | OPEN |
| #457 `P16-QA-01` Run one consolidated acceptance campaign | hard | Run one consolidated acceptance campaign. | [ISSUE-0457.md](ISSUE-0457.md) | OPEN |
| #458 `P16-PILOT-01` Measure clarity and player behavior | hard | Measure clarity and player behavior. | [ISSUE-0458.md](ISSUE-0458.md) | OPEN |

#### #456 `P16-DEMO-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #456 is CLOSED with accepted evidence; [ISSUE-0456.md](ISSUE-0456.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #457 `P16-QA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #457 is CLOSED with accepted evidence; [ISSUE-0457.md](ISSUE-0457.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #458 `P16-PILOT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #458 is CLOSED with accepted evidence; [ISSUE-0458.md](ISSUE-0458.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-03); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 459 --json state,title` and `gh api repos/{owner}/{repo}/issues/459/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/459-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/459-p16-pack-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each G2 criterion, collect an evidence link. The owner records the launch decision; Claude never records it on the owner's behalf.
7. Record the result in PHASE_STATUS.md.
8. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
9. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 459 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P16-PACK-01] …" --body "Closes #459 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0459.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Bundle contains final copy, web URL, repo/tag, required program addresses, video URL, three Explorer receipts, screenshots, scope/change-attribution statement and applicable verified impact data. Each link is public or accurately marked. | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | Someone new rehearses in a clean session without author guidance, finds the right demo, observes wallet-free play and the explained Solana outcome, and can locate guardrails/known limitations. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Runbook names time-of-submission version freeze, rollback and fallback clip owner. Archive a complete local manifest and draft of exact portal fields. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- No new tests. Verification = every release criterion has an evidence link; the owner records the decision.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#456](ISSUE-0456.md) `P16-DEMO-01` (OPEN), [#457](ISSUE-0457.md) `P16-QA-01` (OPEN), [#458](ISSUE-0458.md) `P16-PILOT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#460](ISSUE-0460.md) `P16-GATE-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #456, #457, #458.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `docs/459-p16-pack-01`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/3 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** #456 open, #457 open, #458 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #456, #457, #458 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0456.md, ISSUE-0457.md, ISSUE-0458.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
