<!-- issue-context
issue: 306
key: P7-QA-06
schema: 1
generated: 2026-11-28
-->
# Issue #306 — P7-QA-06: execution context

> Execution and handoff packet for [#306](https://github.com/TronkIshere/Luna-Dust/issues/306). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 306 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#306](https://github.com/TronkIshere/Luna-Dust/issues/306) |
| Title | [P7-QA-06] Human new-player data owed for Canto I — prologue (5) and full playthrough (≥ 8) |
| Key | `P7-QA-06` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | QA |
| Type | testing |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** No separate human new-player campaign is scheduled in this run. Keep this issue open for independent human evidence before G2. P6 machine measurements remain historical evidence. #120 developer sessions provide economy evidence only. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

Owner ruling on 2026-11-26 (P6 plan §11): during the unattended P6 run, the new-player criteria of #110 `P6-GD-01` (5 players finish the prologue) and #115 `P6-QA-02` (≥ 8 new-player playthroughs) are met with machine runs, labelled as such. The human data is owed before G2, as with #265.
- **Expected result:** Human evidence that new players finish the Canto I prologue and the full Canto I without help.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- **Feeds:** [#126](ISSUE-0126.md) `P7-GATE-G2` (integration/acceptance checkpoint).

**Included**

- Logged human sessions on a then-current build, under the P4 playtest protocol

**Excluded**

- Tuning beyond raising findings with the owner

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P7:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #116 `P6-GATE-01` P6 phase closure — Canto I content-complete sign-off | Hard dependency | Content-complete sign-off and P6 closure. | [ISSUE-0116.md](ISSUE-0116.md) | CLOSED |

#### #116 `P6-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #116 is CLOSED with accepted evidence; [ISSUE-0116.md](ISSUE-0116.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-28); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G2 | owner decision / gate | [#126](ISSUE-0126.md) `P7-GATE-G2` | CLOSED | Administrative closure. Independent human evidence remains due for any future G2 decision. |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Backend API and error model (problem+json, stable codes), migrations numbered sequentially by the migration owner, ledger invariants (sum to zero, non-negative balances, unique idempotency keys).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 306 --json state,title` and `gh api repos/{owner}/{repo}/issues/306/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/306-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/306-p7-qa-06 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 306 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-QA-06] …" --body "Closes #306 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Session sheets and a short report
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0306.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | At least 5 people who have never played finish the prologue without help in 12–15 minutes (notes record hesitations) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | At least 8 new players play Canto I through to its ending, with playtime recorded against C-10's approximately 90-minute normal human first-playthrough target | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Findings that miss the targets are raised with the owner before G2 (#126) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#116](ISSUE-0116.md) `P6-GATE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#126](ISSUE-0126.md) `P7-GATE-G2`
- **Downstream consumers (wait for this issue):** [#126](ISSUE-0126.md) `P7-GATE-G2`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0306.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** —
- **Branch:** — (planned: `feature/306-p7-qa-06`)
- **PR:** Administrative disposition documented in the [issue decision](https://github.com/TronkIshere/Luna-Dust/issues/306#issuecomment-7243814305).
- **Last verified commit:** Accepted integration baseline 04285edfe555450807a4c3ea809183c237c367b1.
- **Merged commit:** Administrative closure with planning records only.
- **Work completed:** Closed administratively by the Owner. Independent human new-player evidence was not collected.
- **Files changed:** Planning status, phase closure record and issue handoff.
- **Tests run and results:** Verified GitHub issue disposition and milestone. The release acceptance criteria remain unmeasured.
- **AC status:** 0/3 verified
- **Final interfaces and contracts:** Planning metadata only. Existing release and gameplay contracts apply.
- **Known limitations / remaining work:** Collect independent human new-player evidence before a future G2 launch decision. Preserve historical machine results as synthetic evidence.
- **Blockers:** Future release work is subject to the unfulfilled launch requirements.
- **Decisions made during execution:** [Owner-directed P7 closure](https://github.com/TronkIshere/Luna-Dust/issues/126#issuecomment-7243813902).
- **Downstream implications:** Collect independent human new-player evidence before a future G2 launch decision. Preserve historical machine results as synthetic evidence.
- **Next exact action:** Collect independent human new-player evidence before a future G2 launch decision. Preserve historical machine results as synthetic evidence.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0116.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Separate human new-player collection is skipped for this run. P6 measurements remain historical machine evidence. |
| 2026-11-29 | Closed by Owner decision for P7 administration. Release AC and evidence status are preserved. |
