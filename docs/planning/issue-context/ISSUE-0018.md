<!-- issue-context
issue: 18
key: P1-GD-E03
schema: 1
generated: 2026-11-20
-->
# Issue #18 — P1-GD-E03: execution context

> Execution and handoff packet for [#18](https://github.com/TronkIshere/Luna-Dust/issues/18). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 18 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#18](https://github.com/TronkIshere/Luna-Dust/issues/18) |
| Title | [P1-GD-E03] Experiment E-03 — Combat-flow state machine (rounds, turns, actions, resolution, death interruptions) |
| Key | `P1-GD-E03` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Godot client |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Combat flow must stay readable and handle interruptions. Where the flow lives depends on ADR-01, so the experiment must be portable.
- **Expected result:** A combat-flow prototype that handles 2 vs. 2 with deaths and retreat.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#30](ISSUE-0030.md) `P1-ADR-01` (integration/acceptance checkpoint).

**Included**

- 2 vs. 2 units with 2 actions each
- Death mid-round, a unit dying during its own action, retreat
- Inspectable, serialisable flow state

**Excluded**

- AI, full status system, presentation polish

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #8 `P1-PLN-01` Agree evaluation criteria and thresholds for all P1 experiments before implementation | Hard dependency | The team confirms or edits the evaluation criteria of E-01…E-14, including E-07 thresholds and the minimum target PC for E-06. | [ISSUE-0008.md](ISSUE-0008.md) | OPEN |

#### #8 `P1-PLN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Updated RESEARCH_AND_REFERENCE_PLAN.md §5 with agreed criteria
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #8 is CLOSED with accepted evidence; [ISSUE-0008.md](ISSUE-0008.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Soft prerequisites** (work may start earlier; they must be accepted before this issue is completed):

- [#12](ISSUE-0012.md) `P1-GD-R3` — A research note on turn order, intents, skill execution, resolution, animation sync, transitions and feedback techniques. (state at generation: OPEN)

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/research/experiments/E-03.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Downstream: this issue provides evidence for it |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Downstream: this issue provides evidence for it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 18 --json state,title` and `gh api repos/{owner}/{repo}/issues/18/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/18-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/18-p1-gd-e03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 18 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GD-E03] …" --body "Closes #18 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prototype on a research/ branch; Report docs/research/experiments/E-03.md (paths: `docs/research/experiments/E-03.md`)
- **Modify (documentation):** docs/research/experiments/E-03.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0018.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | All scripted scenarios (death mid-round, death during own action, retreat) complete without orphan turns, verified by an automated test or a recorded checklist run | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | The flow state can be serialised and restored mid-round, with an identical continuation | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Adding a "start of round" phase required no restructuring (diff linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** All scripted scenarios (death mid-round, death during own action, retreat) complete without orphan turns, verified by an automated test or a recorded checklist run · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** [#12](ISSUE-0012.md) `P1-GD-R3`
- **Can run in parallel with:** [#16](ISSUE-0016.md) `P1-GD-E01`, [#17](ISSUE-0017.md) `P1-GD-E02`, [#20](ISSUE-0020.md) `P1-GD-E05`
- **Integration point:** [#30](ISSUE-0030.md) `P1-ADR-01`
- **Downstream consumers (wait for this issue):** [#30](ISSUE-0030.md) `P1-ADR-01`, [#31](ISSUE-0031.md) `P1-ADR-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-03.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0018.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status detail:** reviewed in an `AI-assisted review (Claude)` PR comment and squash-merged under the owner's batch authorization for #16, #18 and #20 ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7078644441)); it is not a GitHub approving review.
- **Started:** 2026-11-22 (prerequisites #8 and #12 were CLOSED on GitHub)
- **Branch:** prototype `research/18-p1-gd-e03` (from `758466b`; never merged, kept until the phase gate). Report `docs/18-p1-gd-e03-report` (from `758466b`, rebased onto `395dd9b` after #165 merged, then onto `7b486f3` after #167 merged)
- **PR:** [#166](https://github.com/TronkIshere/Luna-Dust/pull/166) (report; the PR body links the issue with a closing keyword)
- **Last verified commit:** `758466b` (`origin/master` when both branches were created; #8 merged and closed); prototype head [`9bb4535`](https://github.com/TronkIshere/Luna-Dust/tree/9bb453590c88652d1b162919d024364a40600ee7/prototypes/e03)
- **Merged commit:** the squash commit of the report PR, which contains this record. A commit cannot contain its own SHA, so the SHA is recorded in a comment on the issue after the merge. Prototype: not merged, by design
- **Work completed:** prototype `prototypes/e03/` on the research branch: a combat-flow state machine in typed GDScript (`e03_flow.gd`, engine-light: one state Dictionary, an explicit `"STATE|event" → STATE` table, pure handlers, JSON save/load, SHA-256 state hash); a headless test suite with the 8 agreed cases, table-conformance and orphan-turn invariants after every command, and 3 probes (`e03_tests.gd`); a 6-bug mutation check (`e03_mutate.py`); a driver (`run_e03.py`). Criterion (d) done as a separate commit (`86192d7`). The six-field report [docs/research/experiments/E-03.md](../../research/experiments/E-03.md).
- **Files changed:** this PR: `docs/research/experiments/E-03.md` (new), this §M. Research branch only: `prototypes/e03/**`.
- **Tests run and results:** on the research branch, `python prototypes/e03/run_e03.py baseline` at `5143f4f`: 11/11 tests, 1945 checks, 0 failed, mutants 6/6 caught; `python prototypes/e03/run_e03.py round_phase` at `86192d7`: 12/12 tests, 2013 checks, 0 failed, mutants 6/6 caught ([logs](https://github.com/TronkIshere/Luna-Dust/tree/9bb453590c88652d1b162919d024364a40600ee7/prototypes/e03/results)). `git diff --stat 5143f4f..86192d7`: 2 files, 38 insertions, 0 deletions. On this branch: `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) 5/5 PASS and `python scripts/planning/issue_context.py check --issue 18` 0 errors, outputs in the PR.
- **AC status:** 8/8 with evidence.

| AC | Status | Evidence |
|---|---|---|
| 1. Scripted scenarios complete without orphan turns (automated test) | PASS | [E-03 §4.1](../../research/experiments/E-03.md#41-the-flow-baseline-8-states-10-transitions): `test_2`, `test_3`, `test_4`, `test_6`; the orphan-turn invariant runs after every command in every test |
| 2. Serialise and restore mid-round, identical continuation | PASS | [E-03 §4.2](../../research/experiments/E-03.md#42-save-and-restore-mid-round-case-8-ac-2): 9/9 save points (5 mid-round) give the uninterrupted final hash; reviewer verification is the AI-assisted review comment on the PR |
| 3. Start-of-round phase without restructuring (diff linked) | PASS | [`86192d7`](https://github.com/TronkIshere/Luna-Dust/commit/86192d7bcf04d7c8e227607a8d09320decd18b4b), [E-03 §4.3](../../research/experiments/E-03.md#43-adding-the-start-of-round-phase-criterion-d-ac-3): 0 transitions modified, 3 added, 2 files, 0 deletions |
| 4. Prototype within scope (branch/commit linked) | PASS | [`research/18-p1-gd-e03`](https://github.com/TronkIshere/Luna-Dust/tree/research/18-p1-gd-e03/prototypes/e03) @ `9bb4535`; scope table [E-03 §2](../../research/experiments/E-03.md#2-scope-hard-limit-as-built) |
| 5. All agreed test cases executed | PASS | `test_1` … `test_8` PASS in both run logs; "CI" means recorded local runs (GITHUB_WORKFLOW §5.2) |
| 6. Measured results recorded against the criteria | PASS | [E-03 §4](../../research/experiments/E-03.md#4-measured-result): (a) 8/8, (b), (c), (d) PASS with raw numbers and commands |
| 7. Limitations documented | PASS | [E-03 §5](../../research/experiments/E-03.md#5-limitations) |
| 8. Decision impact documented | PASS (documented) | [E-03 §6](../../research/experiments/E-03.md#6-decision-impact): informs ADR-01 (#30), ADR-03 (#32), ADR-02 (#31), the combat baseline. Nothing is decided, so there is no decision-record entry |

- **Final interfaces and contracts:** none (an experiment). Re-usable on the research branch: the transition-table pattern (`"STATE|event" → STATE`, `fire()` as the only entry point, rest states `SETUP`/`AWAIT_COMMAND`/`ENDED`), the command set (`start`, `act {actor, action, target}`, `retreat`) and the ordered event types (`round_started`, `turn_started`, `hit`, `unit_died`, `turn_ended`, `round_ended`, `combat_ended`, with `seq`). These are inputs to ADR-03, not a contract.
- **Known limitations / remaining work:** see [E-03 §5](../../research/experiments/E-03.md#5-limitations): no AI, statuses or randomness; GDScript only (no Java run); the (d) design was chosen knowing the criterion; hashes are version-specific; old-save restore untested; mutual-wipe and retreat rules are prototype choices for the design owner.
- **Blockers:** none
- **Decisions made during execution:** none on ADRs. Prototype choices: turn order speed desc then ID asc, recomputed from living units; resolution atomic inside one `fire()`; mutual wipe = defeat; start-of-round phase as a detour out of `SELECT_ACTOR`; `MAX_AUTO_STEPS` = 100 bound on the automatic loop; ints restored after JSON load (shortcut marked in code).
- **Downstream implications:** #30 ADR-01: the flow is plain data plus pure functions (about 230 lines) and fits A, B or C; option B needs identical tie-break, integer typing and canonical JSON on both sides, and (commands → final hash) pairs are a usable conformance-vector shape. #32 ADR-03: 3 commands and 7 ordered ID-only event types were enough; JSON integers must be typed explicitly (Godot parses all numbers as floats). #31 ADR-02: typed GDScript sufficed. ADR-07: state hashes are only comparable within one flow version. Baseline (#37): payload guards are a separate layer from the table; the automatic loop needs a step bound.
- **Next exact action:** none for #18. Consumers: #30, #31 (and #32, #37 as readers).
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this §M; docs/research/experiments/E-03.md; RESEARCH_AND_REFERENCE_PLAN §5.1 E-03

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branch `research/18-p1-gd-e03` from `758466b`: prototype `5143f4f`, baseline results `5478adc`, start-of-round phase `86192d7`, results `9bb4535` (12/12 tests, 6/6 mutants). Report branch `docs/18-p1-gd-e03-report` from `758466b`: E-03.md and this §M; AI-assisted review, merge and closure under the #39 authorization. |
