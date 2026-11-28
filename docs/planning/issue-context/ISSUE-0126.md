<!-- issue-context
issue: 126
key: P7-GATE-G2
schema: 1
generated: 2026-11-28
-->
# Issue #126 — P7-GATE-G2: execution context

> Execution and handoff packet for [#126](https://github.com/TronkIshere/Luna-Dust/issues/126). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 126 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) |
| Title | [P7-GATE-G2] Gate G2 — Canto I launch decision and release (P7 closure) |
| Key | `P7-GATE-G2` |
| Phase | P7 — Canto I Hardening and Release ([plan](../phases/P7_HARDENING_AND_RELEASE.md)) |
| Workstream | Phase gate |
| Type | release |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-28 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **P7 disposition, 2026-11-28 ICT.** G2 and public release are on hold for this campaign. Preserve the Owner's decision authority and the existing G2 evidence requirements. Private #125 integration provides technical evidence only. Any later public release still requires the applicable storefront and distribution work. [Recorded A01–A08 authorization](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235501323).

ROADMAP §4 G2 criteria.
- **Expected result:** The owner records the G2 decision and Canto I is released.
- **Contribution to the phase:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.

**Included**

- Check every exit criterion listed in the Acceptance Criteria against linked evidence (issue, PR, report, CI run)
- Record the result, date and evidence links in PHASE_STATUS.md and the phase plan §10

**Excluded**

- Doing or fixing the phase's work: a failed criterion goes back to its owning issue, and this gate stays open
- Changing exit criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P7:** Regression, security, load, ledger sanity, operations, closed beta, release candidate (IP-5) and the G2 launch decision. No new features or content.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ROADMAP.md](../../ROADMAP.md) — §4
- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #125 `P7-INT-01` Integration IP-5 — Release candidate end-to-end in a production-like environment | Hard dependency | The final release candidate passes the full regression suite and an end-to-end playthrough in production-like infrastructure. | [ISSUE-0125.md](ISSUE-0125.md) | OPEN |
| #265 `QA` Human G1 metrics owed before G2 (P4 gate follow-up) | Hard dependency |  | [ISSUE-0265.md](ISSUE-0265.md) | CLOSED |
| #306 `P7-QA-06` Human new-player data owed for Canto I — prologue (5) and full playthrough (≥ 8) | Hard dependency | Human evidence that new players finish the Canto I prologue and the full Canto I without help. | [ISSUE-0306.md](ISSUE-0306.md) | OPEN |
| #332 `P65-GATE-01` 6.5.7 Integration and acceptance — Phase 6.5 closure: no placeholder left, one light, palette and view | Hard dependency | The game ships no placeholder art and every asset belongs to one visual system. | [ISSUE-0332.md](ISSUE-0332.md) | OPEN |

#### #125 `P7-INT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** RC evidence report
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #125 is CLOSED with accepted evidence; [ISSUE-0125.md](ISSUE-0125.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #265 `QA`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** (see issue)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #265 is CLOSED with accepted evidence; [ISSUE-0265.md](ISSUE-0265.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #306 `P7-QA-06`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Session sheets and a short report
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #306 is CLOSED with accepted evidence; [ISSUE-0306.md](ISSUE-0306.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #332 `P65-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure record in the phase plan with captures and the placeholder report
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #332 is CLOSED with accepted evidence; [ISSUE-0332.md](ISSUE-0332.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-28); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G2 | owner decision / gate | [#126](ISSUE-0126.md) `P7-GATE-G2` | CLOSED | Administrative closure. G2 launch criteria remain unverified. |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 126 --json state,title` and `gh api repos/{owner}/{repo}/issues/126/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/126-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/126-p7-gate-g2 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each G2 criterion, collect an evidence link. The owner records the launch decision; Claude never records it on the owner's behalf.
7. Record the result in PHASE_STATUS.md.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 126 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P7-GATE-G2] …" --body "Closes #126 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ROADMAP.md`, `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** G2 record and release notes
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0126.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every G2 criterion has linked evidence (Canto I complete start to finish, accepted #306 human playtime evidence against C-10's approximately 90-minute target, no duplicate settlement/item duplication under chaos tests, saves migrate, beta stability, monitoring and backups) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 2 | The owner records the launch decision | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | PHASE_STATUS.md shows P7 DONE and Canto I released | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Each release criterion is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every release criterion has an evidence link; the owner records the decision.
- **Tests/measurements named by the AC:** Every G2 criterion has linked evidence (Canto I complete start to finish, accepted #306 human playtime evidence against C-10's approximately 90-minute target, no duplicate settlement/item duplication under chaos tests, saves migrate, beta stability, monitoring and backups)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#125](ISSUE-0125.md) `P7-INT-01` (OPEN), [#265](ISSUE-0265.md) `QA` (CLOSED), [#306](ISSUE-0306.md) `P7-QA-06` (OPEN), [#332](ISSUE-0332.md) `P65-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#127](ISSUE-0127.md) `P8-OPS-01`, [#129](ISSUE-0129.md) `P8-LO-01`, [#131](ISSUE-0131.md) `P8-DEC-38`, [#133](ISSUE-0133.md) `P8-NAR-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #125, #306, #332.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0126.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** —
- **Branch:** — (planned: `docs/126-p7-gate-g2`)
- **PR:** Administrative disposition documented in the [issue decision](https://github.com/TronkIshere/Luna-Dust/issues/126#issuecomment-7243813902).
- **Last verified commit:** Accepted integration baseline 04285edfe555450807a4c3ea809183c237c367b1.
- **Merged commit:** Administrative closure with planning records only.
- **Work completed:** Closed administratively by the Owner. The private #125 RC and accepted #390 integration remain the technical evidence.
- **Files changed:** Planning status, phase closure record and issue handoff.
- **Tests run and results:** Verified GitHub issue disposition and milestone. The release acceptance criteria remain unmeasured.
- **AC status:** 0/5 verified
- **Final interfaces and contracts:** Planning metadata only. Existing release and gameplay contracts apply.
- **Known limitations / remaining work:** G2 launch criteria remain unverified. A future launch requires separate Owner authorization, human evidence and distribution checks. P8 remains stopped.
- **Blockers:** Future release work is subject to the unfulfilled launch requirements.
- **Decisions made during execution:** [Owner-directed P7 closure](https://github.com/TronkIshere/Luna-Dust/issues/126#issuecomment-7243813902).
- **Downstream implications:** G2 launch criteria remain unverified. A future launch requires separate Owner authorization, human evidence and distribution checks. P8 remains stopped.
- **Next exact action:** G2 launch criteria remain unverified. A future launch requires separate Owner authorization, human evidence and distribution checks. P8 remains stopped.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0125.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | G2 and public release are on hold. |
| 2026-11-29 | Closed by Owner decision for P7 administration. Release AC and evidence status are preserved. |
