<!-- issue-context
issue: 116
key: P6-GATE-01
schema: 1
generated: 2026-11-26
-->
# Issue #116 — P6-GATE-01: execution context

> Execution and handoff packet for [#116](https://github.com/TronkIshere/Luna-Dust/issues/116). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 116 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) |
| Title | [P6-GATE-01] P6 phase closure — Canto I content-complete sign-off |
| Key | `P6-GATE-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P6 exit criteria (PHASE_BREAKDOWN P6).
- **Expected result:** Content-complete sign-off and P6 closure.
- **Contribution to the phase:** Produce Canto I on validated pack conventions plus the World Director foundation. C-10 targets approximately 90 minutes for a normal human first playthrough. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.

**Included**

- Check every exit criterion listed in the Acceptance Criteria against linked evidence (issue, PR, report, CI run)
- Record the result, date and evidence links in PHASE_STATUS.md and the phase plan §10

**Excluded**

- Doing or fixing the phase's work: a failed criterion goes back to its owning issue, and this gate stays open
- Changing exit criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce Canto I on validated pack conventions plus the World Director foundation. C-10 targets approximately 90 minutes for a normal human first playthrough. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #115 `P6-QA-02` Canto I playthrough validation — ≈ 1 hour with new players, World Director activation check | Hard dependency | Evidence of first-playthrough duration and completion with new players. | [ISSUE-0115.md](ISSUE-0115.md) | OPEN |

#### #115 `P6-QA-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/phases/evidence/P6_PLAYTHROUGH.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #115 is CLOSED with accepted evidence; [ISSUE-0115.md](ISSUE-0115.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 116 --json state,title` and `gh api repos/{owner}/{repo}/issues/116/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/116-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/116-p6-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Issue guidance: **Skills:** `/milestone-review`, `/content-audit` for the inventory. `/gate-check` only with the owner present (it always asks).
9. Issue guidance: Skill rules for this phase: P6 plan §12.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 116 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-GATE-01] …" --body "Closes #116 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Closure note in the P6 plan
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0116.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The owner's batched creative review of every asset group and text set is recorded (delegation, P6 plan §11) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Content inventory complete against `docs/CANTO_I_PRODUCTION_SPEC.md`: five classes with their skills, 8–10 enemies, four bosses, 20–25 items, named NPCs, all dialogue in EN and VI (checklist) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 3 | The creative leads sign off on content completeness (comment linked) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 4 | IP-4b is accepted | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 5 | PHASE_STATUS.md shows P6 DONE | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | Each phase-level exit criterion in the phase plan is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 7 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#115](ISSUE-0115.md) `P6-QA-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#117](ISSUE-0117.md) `P7-QA-01`, [#118](ISSUE-0118.md) `P7-QA-02`, [#119](ISSUE-0119.md) `P7-QA-03`, [#120](ISSUE-0120.md) `P7-QA-04`, [#123](ISSUE-0123.md) `P7-OPS-02`, [#306](ISSUE-0306.md) `P7-QA-06`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #115.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0116.md`

## M. Execution and handoff state

- **Status:** DONE
- **Started:** 2026-11-28 ICT
- **Branch:** `docs/116-p6-gate-01`
- **PR:** [#379](https://github.com/TronkIshere/Luna-Dust/pull/379) and [#380](https://github.com/TronkIshere/Luna-Dust/pull/380)
- **Last verified commit:** Target PR head 07d3805bc12e85c39c4fd958aa531aa865a20f8f and matching master squash e99e4ff7e51032e1b896ee5a41d4bcf56a4ad96e both passed 12/12.
- **Merged commit:** e99e4ff7e51032e1b896ee5a41d4bcf56a4ad96e for C-10 synchronization. PR #379 recorded the P6 disposition in 18611872022dff1606f1c3b50a42d9502d86566f.
- **Work completed:** Verified content against D-37, reviewed IP-4b and fallen-gear recovery, reconciled prologue and chapter pacing, recorded the batched audio and EN/VI narrative disposition, and verified #116 is the sole open P6 milestone issue.
- **Evidence:** [Content inventory, creative disposition and exit checklist](../phases/evidence/P6_GATE_CONTENT_REVIEW.md). [Closure record](../phases/P6_CANTO_I_PRODUCTION.md#101-closure-record--2026-11-28-ict).
- **Tests run and results:** All 12 mandatory local checks passed on the #380 PR head and matching master squash. [Historical validation receipt](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7234055705).
- **AC status:** Seven criteria verified, with the recorded delegated sign-off, inventory, IP-4b, phase-exit evidence and P6 DONE. #116 was the sole open milestone issue. [Exact-head review and validation](https://github.com/TronkIshere/Luna-Dust/pull/380#issuecomment-7233905471).
- **Decisions:** [Delegated Owner gate disposition](https://github.com/TronkIshere/Luna-Dust/pull/379#issuecomment-7233479413), 2026-11-28 ICT. Existing N04/S05/S20 substitutions, bilingual narrative and content-completeness accepted. Audio sign-off is based on documented delivery and technical mix evidence. The earlier #110 prologue pacing and eight #115 machine measurements stand. D-50 governs P6 art.
- **Final interfaces and contracts:** Documentation gate. No gameplay, protocol, assets or schema changes.
- **Downstream implications:** The [C-10 revision](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7233653777) sets an approximately 90-minute target for a normal human first playthrough. Actual human pacing remains due at #306 before G2. P6 acceptance is the dependency notice to #117, #118, #119, #120, #123 and #306.
- **Next exact action:** P6 implementation and verification complete. [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) records closure and dependency notices. Human playtest delivery remains under #306.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Reconciled inventory, IP-4b, playthrough, D-39 recovery and live milestone evidence. Recorded the scoped creative and pacing disposition under delegated Owner authority. |
| 2026-11-28 | Squash e99e4ff7e51032e1b896ee5a41d4bcf56a4ad96e matched the reviewed tree. All 12 checks passed on the PR head and on the merged master. |
