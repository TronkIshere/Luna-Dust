<!-- issue-context
issue: 142
key: P9-QA-01
schema: 1
generated: 2026-11-20
-->
# Issue #142 — P9-QA-01: execution context

> Execution and handoff packet for [#142](https://github.com/TronkIshere/Luna-Dust/issues/142). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 142 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#142](https://github.com/TronkIshere/Luna-Dust/issues/142) |
| Title | [P9-QA-01] Failure-injection and blockchain-independence regression suite |
| Key | `P9-QA-01` |
| Phase | P9 — Solana Simulated Integration Module ([plan](../phases/P9_SOLANA_SIMULATION.md)) |
| Workstream | Quality assurance |
| Type | testing |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Simulation quality and independence must be continuously tested.
- **Expected result:** A suite covering failures across both adapters and the independence guarantee.
- **Contribution to the phase:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- **Feeds:** [#144](ISSUE-0144.md) `P9-GATE-01` (integration/acceptance checkpoint).

**Included**

- Mock and local-validator failure scenarios, wallet-link tests, adapter-disabled regression

**Excluded**

- Load testing

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P9:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #138 `P9-SOL-03` Local-validator adapter (simulation only) | Hard dependency | An adapter executing port operations on a local validator. | [ISSUE-0138.md](ISSUE-0138.md) | OPEN |
| #139 `P9-SOL-04` Simulated wallet linking via message signing | Hard dependency | An account can link a wallet by signing a nonce message (simulation environment). | [ISSUE-0139.md](ISSUE-0139.md) | OPEN |
| #141 `P9-INT-01` Integration IP-6 — Simulated chain in settlement (lock, settle, burn via mock); game playable with adapter disabled | Hard dependency | An expedition with a "minted" item locks, settles and burns through the mock adapter. | [ISSUE-0141.md](ISSUE-0141.md) | OPEN |

#### #138 `P9-SOL-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Adapter + tests against a local validator
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #138 is CLOSED with accepted evidence; [ISSUE-0138.md](ISSUE-0138.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #139 `P9-SOL-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Linking module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #139 is CLOSED with accepted evidence; [ISSUE-0139.md](ISSUE-0139.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #141 `P9-INT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** E2E test + evidence
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #141 is CLOSED with accepted evidence; [ISSUE-0141.md](ISSUE-0141.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/phases/evidence/P9_SIMULATION_TESTS.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 142 --json state,title` and `gh api repos/{owner}/{repo}/issues/142/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/142-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/142-p9-qa-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Write the test plan from the AC thresholds **before** executing (cases, data, environment, pass/fail rule).
7. Execute, attach raw outputs, and file defects against their owning issues (this issue does not fix other issues' code).
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 142 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P9-QA-01] …" --body "Closes #142 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Test suite + report docs/planning/phases/evidence/P9_SIMULATION_TESTS.md (paths: `docs/planning/phases/evidence/P9_SIMULATION_TESTS.md`)
- **Modify (documentation):** docs/planning/phases/evidence/P9_SIMULATION_TESTS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0142.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | All scenarios pass with evidence | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | The suite runs in CI with the local validator (or a documented manual run if CI cannot host it) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Test plan, executed results and evidence attached or linked | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- The suite or study defined by this issue is the deliverable; its plan, raw output and evidence are attached.
- **Tests/measurements named by the AC:** The suite runs in CI with the local validator (or a documented manual run if CI cannot host it)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#138](ISSUE-0138.md) `P9-SOL-03` (OPEN), [#139](ISSUE-0139.md) `P9-SOL-04` (OPEN), [#141](ISSUE-0141.md) `P9-INT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#144](ISSUE-0144.md) `P9-GATE-01`
- **Downstream consumers (wait for this issue):** [#143](ISSUE-0143.md) `P9-DOC-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #138, #139, #141.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/phases/evidence/P9_SIMULATION_TESTS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0142.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-26
- **Branch:** `feature/142-p9-qa-01`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Suite plan, run and evidence in `docs/planning/phases/evidence/P9_SIMULATION_TESTS.md`. New `SolanaFailureTest` covers adapter failures without a validator (RPC down, lost send reply, failed preflight, executed-but-failed). Local validator scenarios run as a documented manual run.
- **Files changed:** server/service/src/test/java/lunadust/server/chain/solana/SolanaFailureTest.java; docs/planning/phases/evidence/P9_SIMULATION_TESTS.md
- **Tests run and results:** P9 suite 26/26 PASS with `LUNA_SOLANA_TEST_RPC=http://127.0.0.1:8899` (Agave 4.4.1), including `SolanaLocalValidatorTest` 2/2; local validation 7 steps (see PR)
- **AC status:** 3/3 verified (evidence in the report and PR)
- **Final interfaces and contracts:** No production code or contract change
- **Known limitations / remaining work:** Local validator not hosted in CI: documented manual run. No load testing (excluded).
- **Blockers:** —
- **Decisions made during execution:** Adapter failure cases use a scripted JSON-RPC endpoint on 127.0.0.1 so they run in every validation, not only with a validator.
- **Downstream implications:** #143 can cite the report for the tested surface; #144 gate evidence.
- **Next exact action:** Review and merge the PR, then start #143.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0138.md, ISSUE-0139.md, ISSUE-0141.md; the documents in §C

### Upstream change notices

- 2026-11-25 · #135 decided ADR-10 final and the economy direction ([record](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9), [approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). Add devnet-down and adapter-disabled regressions; devnet is never a required validation step.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Wrote the P9 suite report, added SolanaFailureTest, ran the suite on a local validator; PR opened. |
