<!-- issue-context
issue: 30
key: P1-ADR-01
schema: 1
generated: 2026-11-21
-->
# Issue #30 — P1-ADR-01: execution context

> Execution and handoff packet for [#30](https://github.com/TronkIshere/Luna-Dust/issues/30). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 30 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) |
| Title | [P1-ADR-01] Decide ADR-01 — Rules execution boundary between Godot and the Java backend |
| Key | `P1-ADR-01` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-21 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** ADR-01 is open with no recommendation until E-07 evidence exists. P2–P5 implementation branches depend on it (PHASE_BREAKDOWN §6).
- **Expected result:** The team/owner records a decision on the rules execution boundary, with the evidence that justifies it.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Options A, B, C and any research-supported alternative
- Capacity impact (OQ-32), security analysis from E-07, determinism from E-08

**Excluded**

- Implementation of the chosen option

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md)
- [docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md)
- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) — §6

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #10 `P1-GD-R1` Research R-1 — Godot architecture (scenes, autoloads, signals, composition, state machines, animation, rendering, save/load) | Hard dependency | A research note answering every R-1 question with patterns found in verified source code. | [ISSUE-0010.md](ISSUE-0010.md) | OPEN |
| #11 `P1-GD-R2` Research R-2 — RPG systems in Godot (classes, skills, items, equipment, statuses, enemies) | Hard dependency | A research note describing data models and effect pipelines for classes, skills, items, equipment and status effects. | [ISSUE-0011.md](ISSUE-0011.md) | OPEN |
| #12 `P1-GD-R3` Research R-3 — Turn-based combat flow and visual feedback | Hard dependency | A research note on turn order, intents, skill execution, resolution, animation sync, transitions and feedback techniques. | [ISSUE-0012.md](ISSUE-0012.md) | OPEN |
| #13 `P1-BE-R4` Research R-4 — Java game backend and Godot ↔ Java communication | Hard dependency | A research note covering server architecture, auth, persistence, transactions, idempotency, deduplication, recovery, ledgers, security and Godot ↔ Java HTTP patterns. | [ISSUE-0013.md](ISSUE-0013.md) | OPEN |
| #17 `P1-GD-E02` Experiment E-02 — Data definitions: Godot Resources vs. JSON (classes, skills, statuses) | Hard dependency | The same definitions authored in both formats and evaluated against the agreed criteria. | [ISSUE-0017.md](ISSUE-0017.md) | OPEN |
| #18 `P1-GD-E03` Experiment E-03 — Combat-flow state machine (rounds, turns, actions, resolution, death interruptions) | Hard dependency | A combat-flow prototype that handles 2 vs. 2 with deaths and retreat. | [ISSUE-0018.md](ISSUE-0018.md) | OPEN |
| #22 `P1-RB-E07` Experiment E-07 — Comparative rules-boundary experiment (Java-authoritative vs. Godot logic with Java validation) | Hard dependency | Measured comparison of option A (Java-authoritative rules, thin Godot client) and option B (Godot gameplay logic with Java authoritative validation via shared specification and conformance tests), plus any other option supported by research. | [ISSUE-0022.md](ISSUE-0022.md) | OPEN |
| #23 `P1-RB-E08` Experiment E-08 — Deterministic replay across runs, machines and JVM builds | Hard dependency | Show that a seeded combat replays to an identical state hash in each candidate architecture. | [ISSUE-0023.md](ISSUE-0023.md) | OPEN |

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

#### #17 `P1-GD-E02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-02.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #17 is CLOSED with accepted evidence; [ISSUE-0017.md](ISSUE-0017.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #18 `P1-GD-E03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-03.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #18 is CLOSED with accepted evidence; [ISSUE-0018.md](ISSUE-0018.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #22 `P1-RB-E07`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Two prototypes on research/ branches; Report docs/research/experiments/E-07.md with a measurement table against the agreed thresholds
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #22 is CLOSED with accepted evidence; [ISSUE-0022.md](ISSUE-0022.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #23 `P1-RB-E08`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Replay harness and golden files; Report docs/research/experiments/E-08.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #23 is CLOSED with accepted evidence; [ISSUE-0023.md](ISSUE-0023.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#1](ISSUE-0001.md) `P0-DEC-01` — OQ-32: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-21); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `.github/`
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Decided/recorded by **this issue** |
| OQ-32 | owner decision / gate | [#1](ISSUE-0001.md) `P0-DEC-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 30 --json state,title` and `gh api repos/{owner}/{repo}/issues/30/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/30-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/30-p1-adr-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Issue guidance: The implementer of E-07 presents evidence. The decision is made by the decision owner named in P0-DEC-01.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 30 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-ADR-01] …" --body "Closes #30 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/TECHNICAL_ARCHITECTURE.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`, `docs/planning/PHASE_BREAKDOWN.md`.
- **Create / deliver:** ADR-01 section updated with the decision, rationale, evidence links and consequences; OPEN_QUESTIONS_AND_DECISIONS.md updated
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/TECHNICAL_ARCHITECTURE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0030.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The decision references E-07 and E-08 measurements and states which thresholds were met or missed | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | Consequences for P2, P3 and P5 are listed (which conditional branches apply) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The decision maker role and the date are recorded | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** The decision references E-07 and E-08 measurements and states which thresholds were met or missed · Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#10](ISSUE-0010.md) `P1-GD-R1` (OPEN), [#11](ISSUE-0011.md) `P1-GD-R2` (OPEN), [#12](ISSUE-0012.md) `P1-GD-R3` (OPEN), [#13](ISSUE-0013.md) `P1-BE-R4` (OPEN), [#17](ISSUE-0017.md) `P1-GD-E02` (OPEN), [#18](ISSUE-0018.md) `P1-GD-E03` (OPEN), [#22](ISSUE-0022.md) `P1-RB-E07` (OPEN), [#23](ISSUE-0023.md) `P1-RB-E08` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#31](ISSUE-0031.md) `P1-ADR-02`, [#32](ISSUE-0032.md) `P1-ADR-03`, [#33](ISSUE-0033.md) `P1-ADR-04`, [#34](ISSUE-0034.md) `P1-ADR-05`, [#37](ISSUE-0037.md) `P1-INT-01`
- **Readiness at generation:** NOT READY — 8 hard prerequisite(s) open: #10, #11, #12, #13, #17, #18, #22, #23.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/TECHNICAL_ARCHITECTURE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0030.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `docs/30-p1-adr-01`
- **PR:** [#182](https://github.com/TronkIshere/Luna-Dust/pull/182)
- **Last verified commit:** `f309b549e28f4aabaa09dac4dc75b2eef20264f5` (combined master, 5/5 local checks).
- **Merged commit:** [`712f1bb`](https://github.com/TronkIshere/Luna-Dust/commit/712f1bb46c854e6634b67a5343230bfbd0247ee9)
- **Work completed:** [ADR-01 decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-01-decision-and-evidence) records the selected option, E-07 and E-08 evidence and its effects on P2, P3 and P5.
- **Files changed:** ADR planning register, open decisions register, technical architecture and this §M.
- **Tests run and results:** Documentation and full local validation evidence in the PR.
- **AC status:** Accepted for closure under the owner's AI-assisted review instruction. Evidence and limitations are recorded in [PR #182](https://github.com/TronkIshere/Luna-Dust/pull/182).
- **Final interfaces and contracts:** Java authoritatively resolves gameplay and computes previews. Godot presents the resulting events and state. Wire contract remains with ADR-03.
- **Known limitations / remaining work:** Local spike results. C was not measured. PR reviewed and merged.
- **Blockers:** None for this issue.
- **Decisions made during execution:** Project Owner selected option A on 2026-11-23. [Approval record](https://github.com/TronkIshere/Luna-Dust/issues/30#issuecomment-7107033815)
- **Downstream implications:** ADR-02/03/04/05 and the P2 rules foundation depend on acceptance of ADR-01.
- **Next exact action:** Use the accepted results in the downstream issues listed above.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0010.md, ISSUE-0011.md, ISSUE-0012.md, ISSUE-0013.md, ISSUE-0017.md, ISSUE-0018.md, ISSUE-0022.md, ISSUE-0023.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
