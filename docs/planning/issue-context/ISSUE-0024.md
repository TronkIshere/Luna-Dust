<!-- issue-context
issue: 24
key: P1-RB-E09
schema: 1
generated: 2026-11-20
-->
# Issue #24 — P1-RB-E09: execution context

> Execution and handoff packet for [#24](https://github.com/TronkIshere/Luna-Dust/issues/24). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 24 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#24](https://github.com/TronkIshere/Luna-Dust/issues/24) |
| Title | [P1-RB-E09] Experiment E-09 — Contract synchronisation (JSON Schema + contract tests on both sides) |
| Key | `P1-RB-E09` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Rules boundary |
| Type | experiment |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Parallel client/backend work needs a contract that cannot drift silently (ADR-03).
- **Expected result:** Contract tests that fail the outdated side when the schema changes.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#32](ISSUE-0032.md) `P1-ADR-03` (integration/acceptance checkpoint).

**Included**

- JSON Schema for 3 commands and 5 events
- Contract tests in a Java test suite and a Godot test run

**Excluded**

- The final contract (ADR-03 v0 is decided separately)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Authoritative rules layer: pure and deterministic (no I/O, no clock), integer math only, in-house PRNG, per-action seeding `hash(expeditionSeed, seq)`; the exact PRNG and rounding rules come from ADR-07 part 1 ([TECHNICAL_ARCHITECTURE §3](../../TECHNICAL_ARCHITECTURE.md)).
- Illustrative interface: `create(setup, seed, content, activeModifiers)`, `apply(state, command) -> (newState, domainEvents)`, `settle(finalState)`.
- Where the rules execute is ADR-01. The Java backend is the final authority for persistent and economic outcomes (C-6, C-13). Under option B a shared specification and conformance vectors are mandatory.
- Rules never depend on presentation; animation, speed, skip and accessibility settings never change the state hash.
- Expeditions record `rules_version` and `content_version` and finish on the versions they started with.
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

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** rules module (location per ADR-01: a Java module under `server/`, Godot scripts under `game/`, or both); `tools/sim/` (simulator, P3).
- **Paths named by the issue:**
  - `docs/research/experiments/E-09.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-03, ADR-07 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Downstream: this issue provides evidence for it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 24 --json state,title` and `gh api repos/{owner}/{repo}/issues/24/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/24-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/24-p1-rb-e09 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 24 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-RB-E09] …" --body "Closes #24 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Schema + tests on a research/ branch; Report docs/research/experiments/E-09.md (paths: `docs/research/experiments/E-09.md`)
- **Modify (documentation):** docs/research/experiments/E-09.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0024.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A deliberate schema change makes the outdated side's tests fail (both directions demonstrated) | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 2 | Both test suites run in CI or locally, with output attached | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 6 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 7 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Golden replays (same seed + command log → identical state hash) on Windows and Linux.
- Determinism and property (invariant) tests; under ADR-01 option B, conformance vectors for every new rule.
- **Tests/measurements named by the AC:** A deliberate schema change makes the outdated side's tests fail (both directions demonstrated) · Both test suites run in CI or locally, with output attached · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#8](ISSUE-0008.md) `P1-PLN-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#23](ISSUE-0023.md) `P1-RB-E08`, [#20](ISSUE-0020.md) `P1-GD-E05`
- **Integration point:** [#32](ISSUE-0032.md) `P1-ADR-03`
- **Downstream consumers (wait for this issue):** [#32](ISSUE-0032.md) `P1-ADR-03`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #8.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-09.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0024.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `research/24-p1-rb-e09` for the prototype and `docs/24-p1-rb-e09` for the report PR
- **PR:** [#176](https://github.com/TronkIshere/Luna-Dust/pull/176)
- **Last verified commit:** `f309b549e28f4aabaa09dac4dc75b2eef20264f5` (combined master, 5/5 local checks).
- **Merged commit:** [`624fb80`](https://github.com/TronkIshere/Luna-Dust/commit/624fb8018d950dbc142ccb4bfadabac430309d77)
- **Work completed:** Draft 2020-12 schema and Godot/Java contract spike, including [results and reproducer](../../research/experiments/E-09.md).
- **Files changed:** E-09 report and this §M. Prototype remains in the research branch.
- **Tests run and results:** `python research/e09/run.py --godot <binary> --gson <jar>` produced 6/6 expected outcomes. See the report for exact dependencies and output.
- **AC status:** Accepted for closure under the owner's AI-assisted review instruction. Evidence and limitations are recorded in [PR #176](https://github.com/TronkIshere/Luna-Dust/pull/176).
- **Final interfaces and contracts:** None adopted. Prototype payloads are ADR-03 research inputs.
- **Known limitations / remaining work:** File-based fixtures, without HTTP, state snapshots or version negotiation.
- **Blockers:** None for this issue.
- **Decisions made during execution:** Use independent schema validation plus explicit checks in each native runtime.
- **Downstream implications:** ADR-03 can use both negative controls when deciding its compatibility checks.
- **Next exact action:** Use the accepted results in the downstream issues listed above.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0008.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
