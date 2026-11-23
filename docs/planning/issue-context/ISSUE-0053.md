<!-- issue-context
issue: 53
key: P2-QA-01
schema: 1
generated: 2026-11-20
-->
# Issue #53 — P2-QA-01: execution context

> Execution and handoff packet for [#53](https://github.com/TronkIshere/Luna-Dust/issues/53). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 53 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) |
| Title | [P2-QA-01] Vertical slice 1 validation — reproducibility, visual independence, data-only extension, architecture conformance |
| Key | `P2-QA-01` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P2 exit criteria are architecture-neutral (PHASE_BREAKDOWN P2).
- **Expected result:** Evidence that P2 exit criteria hold on the integrated slice.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#54](ISSUE-0054.md) `P2-GATE-01` (integration/acceptance checkpoint).

**Included**

- Replay reproduction, effects on/off/skip invariance, data-only extension, two-machine run, a modifier hook demo, architecture conformance checks

**Excluded**

- Fun evaluation (P4)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #50 `P2-ADR-12` Decide ADR-12 — World Director modifier hook interface | Decision dependency | A recorded decision on the modifier hook interface and the initial vocabulary. | [ISSUE-0050.md](ISSUE-0050.md) | OPEN |
| #52 `P2-INT-01` Integration IP-1 — Vertical slice 1 (client ↔ contract ↔ authoritative rules layer, one fight) | Hard dependency | A playable slice: walk rooms, enter a fight, see intents, use a skill, watch resolved events animate, win or die. | [ISSUE-0052.md](ISSUE-0052.md) | OPEN |

#### #50 `P2-ADR-12`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** ADR-12 decision recorded. D-33 status updated.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #50 is CLOSED with accepted evidence; [ISSUE-0050.md](ISSUE-0050.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #52 `P2-INT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Integrated slice build
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #52 is CLOSED with accepted evidence; [ISSUE-0052.md](ISSUE-0052.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P2_SLICE_VALIDATION.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

**Implementation is blocked until ADR-01 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 53 --json state,title` and `gh api repos/{owner}/{repo}/issues/53/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/53-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/53-p2-qa-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 53 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-QA-01] …" --body "Closes #53 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`.
- **Create / deliver:** Test report docs/planning/phases/evidence/P2_SLICE_VALIDATION.md (paths: `docs/planning/phases/evidence/P2_SLICE_VALIDATION.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P2_SLICE_VALIDATION.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0053.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Replay of ≥ 20 recorded runs reproduces identical state hashes | Recorded run of the stated scenario | Video/recording link in the issue or PR | The recording shows the full scenario as worded, without cuts at the critical step |
| 2 | Effects on/off/skip produce identical state hashes for the same runs | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | A new enemy and skill are added through data only and play correctly | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | The outcome authority defined by ADR-01 produces or validates every outcome (test list attached) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | One modifier changes light decay via data in the slice | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 6 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** Replay of ≥ 20 recorded runs reproduces identical state hashes · The outcome authority defined by ADR-01 produces or validates every outcome (test list attached)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#50](ISSUE-0050.md) `P2-ADR-12` (OPEN), [#52](ISSUE-0052.md) `P2-INT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#54](ISSUE-0054.md) `P2-GATE-01`
- **Downstream consumers (wait for this issue):** [#54](ISSUE-0054.md) `P2-GATE-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #50, #52.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P2_SLICE_VALIDATION.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0053.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/53-vertical-slice-qa`
- **PR:** [#212](https://github.com/TronkIshere/Luna-Dust/pull/212)
- **Last verified commit:** `a549fe2` (PR head)
- **Merged commit:** `274079fdd6deba666a801a00bab7c7b029d3a221`
- **Work completed:** Twenty packaged replays, presentation invariance, data-only fight and modifier verified. #197 and #209 remain open.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/212#issuecomment-7115001791); [merge receipt](https://github.com/TronkIshere/Luna-Dust/issues/53#issuecomment-7115026000), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Disposition and evidence](https://github.com/TronkIshere/Luna-Dust/pull/212#issuecomment-7115001791).
- **Final interfaces and contracts:** The validation report and structured results reference the accepted v1 integration and ADR-12 proof.
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0050.md, ISSUE-0052.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
