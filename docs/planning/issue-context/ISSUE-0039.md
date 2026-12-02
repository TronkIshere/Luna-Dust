<!-- issue-context
issue: 39
key: P1-GATE-01
schema: 1
generated: 2026-11-20
-->
# Issue #39 — P1-GATE-01: execution context

> Execution and handoff packet for [#39](https://github.com/TronkIshere/Luna-Dust/issues/39). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 39 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) |
| Title | [P1-GATE-01] P1 phase closure — research complete, architecture baseline decided |
| Key | `P1-GATE-01` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P1 exit criteria (PHASE_BREAKDOWN §4, P1) must be verified with evidence.
- **Expected result:** Verify all P1 exit criteria and mark P1 DONE.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.

**Included**

- Check every exit criterion listed in the Acceptance Criteria against linked evidence (issue, PR, report, CI run)
- Record the result, date and evidence links in PHASE_STATUS.md and the phase plan §10

**Excluded**

- Doing or fixing the phase's work: a failed criterion goes back to its owning issue, and this gate stays open
- Changing exit criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) — §4
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #10 `P1-GD-R1` Research R-1 — Godot architecture (scenes, autoloads, signals, composition, state machines, animation, rendering, save/load) | Hard dependency | A research note answering every R-1 question with patterns found in verified source code. | [ISSUE-0010.md](ISSUE-0010.md) | OPEN |
| #11 `P1-GD-R2` Research R-2 — RPG systems in Godot (classes, skills, items, equipment, statuses, enemies) | Hard dependency | A research note describing data models and effect pipelines for classes, skills, items, equipment and status effects. | [ISSUE-0011.md](ISSUE-0011.md) | OPEN |
| #12 `P1-GD-R3` Research R-3 — Turn-based combat flow and visual feedback | Hard dependency | A research note on turn order, intents, skill execution, resolution, animation sync, transitions and feedback techniques. | [ISSUE-0012.md](ISSUE-0012.md) | OPEN |
| #13 `P1-BE-R4` Research R-4 — Java game backend and Godot ↔ Java communication | Hard dependency | A research note covering server architecture, auth, persistence, transactions, idempotency, deduplication, recovery, ledgers, security and Godot ↔ Java HTTP patterns. | [ISSUE-0013.md](ISSUE-0013.md) | OPEN |
| #14 `P1-SOL-R5` Research R-5 — Solana source code: accounts, programs, wallets, transactions, SPL Token, NFTs, Java clients | Hard dependency | A research note grounded in official examples and Java client source code. | [ISSUE-0014.md](ISSUE-0014.md) | OPEN |
| #26 `P1-BE-E11` Experiment E-11 — Godot ↔ Java HTTP communication (tokens, errors, retries, reconnect) | Hard dependency | A Godot client talking to a Java service with login, token refresh, an error model, retries and resume. | [ISSUE-0026.md](ISSUE-0026.md) | OPEN |
| #37 `P1-INT-01` Integrate P1 decisions into the architecture baseline note (including tentative ADR-08) | Hard dependency | A single architecture baseline note consistent with all P1 decisions, plus the tentative ADR-08 framework recommendation. | [ISSUE-0037.md](ISSUE-0037.md) | OPEN |
| #38 `P1-GATE-G0` Gate G0 — Look and feel review | Phase gate | A recorded G0 decision based on the E-06 mood piece, E-04 combat feedback and E-08 determinism. | [ISSUE-0038.md](ISSUE-0038.md) | OPEN |

#### #10 `P1-GD-R1`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/research/R-1_GODOT_ARCHITECTURE.md
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #10 is CLOSED with accepted evidence; [ISSUE-0010.md](ISSUE-0010.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #11 `P1-GD-R2`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/research/R-2_RPG_SYSTEMS.md
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #11 is CLOSED with accepted evidence; [ISSUE-0011.md](ISSUE-0011.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #12 `P1-GD-R3`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/research/R-3_COMBAT_AND_FEEDBACK.md
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #12 is CLOSED with accepted evidence; [ISSUE-0012.md](ISSUE-0012.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #13 `P1-BE-R4`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/research/R-4_JAVA_BACKEND.md
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #13 is CLOSED with accepted evidence; [ISSUE-0013.md](ISSUE-0013.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #14 `P1-SOL-R5`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/research/R-5_SOLANA.md
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #14 is CLOSED with accepted evidence; [ISSUE-0014.md](ISSUE-0014.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #26 `P1-BE-E11`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-11.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #26 is CLOSED with accepted evidence; [ISSUE-0026.md](ISSUE-0026.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #37 `P1-INT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/planning/ARCHITECTURE_BASELINE.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #37 is CLOSED with accepted evidence; [ISSUE-0037.md](ISSUE-0037.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #38 `P1-GATE-G0`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** G0 record in docs/planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #38 is CLOSED with accepted evidence; [ISSUE-0038.md](ISSUE-0038.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-08 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream (decided later): do not anticipate it |
| G0 | owner decision / gate | [#38](ISSUE-0038.md) `P1-GATE-G0` | OPEN | Upstream: must be closed **before** this issue starts (direct) |

**Implementation is blocked until ADR-01, ADR-08 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 39 --json state,title` and `gh api repos/{owner}/{repo}/issues/39/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/39-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/39-p1-gate-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 39 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GATE-01] …" --body "Closes #39 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Closure note with evidence links in the P1 plan
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0039.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every reference used is VERIFIED or DROPPED (P1-REF-01) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | All experiment reports E-01…E-14 are complete with all six fields | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | ADR-01/02/03/04(part 1)/05/07(part 1)/09(local)/10(initial) are recorded, and ADR-08 is tentative | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | G0 passed | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | PHASE_STATUS.md shows P1 DONE | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | Each phase-level exit criterion in the phase plan is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 7 | Every issue in this phase milestone is closed or explicitly deferred with a reason | GitHub milestone query | `gh issue list --milestone "<phase milestone>" --state open` output, with the deferral reason for each open issue | No open issue in the milestone without a recorded deferral reason |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#10](ISSUE-0010.md) `P1-GD-R1` (OPEN), [#11](ISSUE-0011.md) `P1-GD-R2` (OPEN), [#12](ISSUE-0012.md) `P1-GD-R3` (OPEN), [#13](ISSUE-0013.md) `P1-BE-R4` (OPEN), [#14](ISSUE-0014.md) `P1-SOL-R5` (OPEN), [#26](ISSUE-0026.md) `P1-BE-E11` (OPEN), [#37](ISSUE-0037.md) `P1-INT-01` (OPEN), [#38](ISSUE-0038.md) `P1-GATE-G0` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#40](ISSUE-0040.md) `P2-GD-01`, [#45](ISSUE-0045.md) `P2-RL-01`, [#46](ISSUE-0046.md) `P2-DATA-01`, [#79](ISSUE-0079.md) `P5-ADR-08`, [#80](ISSUE-0080.md) `P5-ADR-06`, [#81](ISSUE-0081.md) `P5-ADR-11`
- **Readiness at generation:** NOT READY — 8 hard prerequisite(s) open: #10, #11, #12, #13, #14, #26, #37, #38.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0039.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `docs/39-p1-gate-01`
- **PR:** [#194](https://github.com/TronkIshere/Luna-Dust/pull/194)
- **Last verified commit:** `32c69c8` on master, 5/5 local checks.
- **Merged commit:** [`32c69c8`](https://github.com/TronkIshere/Luna-Dust/commit/32c69c8e9e872a0730c944048b5dad124fb94d9e)
- **Work completed:** Compiled exit evidence, recorded G0 merge, and updated the P1 phase status to DONE.
- **Files changed:** Phase status, P1 plan and issue context §M for #38 and #39.
- **Tests run and results:** G0 master passed 5/5 local checks. See closure PR for gate revision validation.
- **AC status:** P1 accepted by the Project Owner with explicit G0 deferrals. See evidence below.
- **Final interfaces and contracts:** Accepted architecture baseline, frozen JSON Schema v0 and format v0 (Java gameplay JSON, Godot presentation Resources).
- **Known limitations / remaining work:** P2 QA #53 must collect unfamiliar-viewer readability, combat feel scores and target-PC measurements before #54.
- **Blockers:** None. Phase 1 milestone closed with zero open issues.
- **Decisions made during execution:** Project Owner accepted P1 with the documented G0 deferrals. [Owner disposition](https://github.com/TronkIshere/Luna-Dust/issues/38#issuecomment-7112467891)
- **Downstream implications:** P2 can be considered for entry. Its runtime integration remains required in #52 and G0 deferrals in #53.
- **Next exact action:** P2 entry approval is separate. Keep the deferred G0 tests in P2 QA #53 before #54.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0010.md, ISSUE-0011.md, ISSUE-0012.md, ISSUE-0013.md, ISSUE-0014.md, ISSUE-0026.md, ISSUE-0037.md, ISSUE-0038.md; the documents in §C

### Phase 1 exit evidence

- References: [#9 verification](ISSUE-0009.md#m-execution-and-handoff-state) and [verified reference register](../RESEARCH_AND_REFERENCE_PLAN.md#4-research-areas-and-references).
- Six-field experiment reports: [E-01](../../research/experiments/E-01.md) · [E-02](../../research/experiments/E-02.md) · [E-03](../../research/experiments/E-03.md) · [E-04](../../research/experiments/E-04.md) · [E-05](../../research/experiments/E-05.md) · [E-06](../../research/experiments/E-06.md) · [E-07](../../research/experiments/E-07.md) · [E-08](../../research/experiments/E-08.md) · [E-09](../../research/experiments/E-09.md) · [E-10](../../research/experiments/E-10.md) · [E-11](../../research/experiments/E-11.md) · [E-12](../../research/experiments/E-12.md) · [E-13](../../research/experiments/E-13.md) · [E-14](../../research/experiments/E-14.md).
- Decisions and contract: [ADR register](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md), [accepted baseline](../ARCHITECTURE_BASELINE.md) and [frozen v0](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/README.md). ADR-08 remains tentative.
- Integration and replay: [#37 baseline merge](https://github.com/TronkIshere/Luna-Dust/pull/192) and [E-08 replay result](../../research/experiments/E-08.md#41-results-raw-output-json), 5,000 runs with zero mismatches.
- G0 and P1 status: [G0 record](ISSUE-0038.md#m-execution-and-handoff-state) and [phase status](../PHASE_STATUS.md). The Project Owner accepted the individual review and moved three unmeasured items to [P2 QA #53](https://github.com/TronkIshere/Luna-Dust/issues/53#issuecomment-7112468538).
- Milestone: #39 was the sole open issue at review. The closure PR links #39 for automatic closure.

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
