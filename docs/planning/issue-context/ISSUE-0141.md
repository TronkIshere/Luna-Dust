<!-- issue-context
issue: 141
key: P9-INT-01
schema: 1
generated: 2026-11-26
-->
# Issue #141 — P9-INT-01: execution context

> Execution and handoff packet for [#141](https://github.com/TronkIshere/Luna-Dust/issues/141). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 141 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#141](https://github.com/TronkIshere/Luna-Dust/issues/141) |
| Title | [P9-INT-01] Integration IP-6 — Simulated chain in settlement (lock, settle, burn via mock); game playable with adapter disabled |
| Key | `P9-INT-01` |
| Phase | P9 — Solana Simulated Integration Module ([plan](../phases/P9_SOLANA_SIMULATION.md)) |
| Workstream | Integration |
| Type | integration |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Proves the integration boundary and blockchain independence.
- **Expected result:** An expedition with a "minted" item locks, settles and burns through the mock adapter.
- **Contribution to the phase:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- **Feeds:** [#142](ISSUE-0142.md) `P9-QA-01` (integration/acceptance checkpoint).

**Included**

- End-to-end simulated flow with settlement

**Excluded**

- Real networks

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P9:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #136 `P9-SOL-01` BlockchainPort interface and outbox integration in the Java backend (feature flag, default off) | Hard dependency | A port interface and outbox consumer framework behind a feature flag. | [ISSUE-0136.md](ISSUE-0136.md) | CLOSED |
| #137 `P9-SOL-02` Mock chain adapter with realistic lifecycle and failure injection | Hard dependency | A mock adapter simulating submitted→processed→confirmed→finalized plus drops, expiry and failures. | [ISSUE-0137.md](ISSUE-0137.md) | CLOSED |
| #140 `P9-SOL-05` Reconciliation job — game records vs. simulated chain state | Hard dependency | A job detecting and reporting mismatches. | [ISSUE-0140.md](ISSUE-0140.md) | CLOSED |

#### #136 `P9-SOL-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Port + outbox module + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #136 is CLOSED with accepted evidence; [ISSUE-0136.md](ISSUE-0136.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #137 `P9-SOL-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Mock adapter + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #137 is CLOSED with accepted evidence; [ISSUE-0137.md](ISSUE-0137.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #140 `P9-SOL-05`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Reconciliation job + tests
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #140 is CLOSED with accepted evidence; [ISSUE-0140.md](ISSUE-0140.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

**Integration contract:** this issue combines the outputs of [#136](ISSUE-0136.md) `P9-SOL-01`, [#137](ISSUE-0137.md) `P9-SOL-02`, [#140](ISSUE-0140.md) `P9-SOL-05`. Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 141 --json state,title` and `gh api repos/{owner}/{repo}/issues/141/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/141-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/141-p9-int-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 141 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P9-INT-01] …" --body "Closes #141 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** E2E test + evidence
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0141.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The simulated flow passes under injected failures (test output) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | With the adapter disabled, the full gameplay regression suite passes (evidence) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Integration tests exercise the combined system end-to-end (not only the individual components) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Contract compatibility between all upstream components verified on the integrated build | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** The simulated flow passes under injected failures (test output) · With the adapter disabled, the full gameplay regression suite passes (evidence) · Integration tests exercise the combined system end-to-end (not only the individual components)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#136](ISSUE-0136.md) `P9-SOL-01` (CLOSED), [#137](ISSUE-0137.md) `P9-SOL-02` (CLOSED), [#140](ISSUE-0140.md) `P9-SOL-05` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#142](ISSUE-0142.md) `P9-QA-01`
- **Downstream consumers (wait for this issue):** [#142](ISSUE-0142.md) `P9-QA-01`, [#283](ISSUE-0283.md) `P9-SOL-06`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Merging the upstream PRs alone does NOT satisfy this issue. The combined AC above must pass on the integrated build.
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0141.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-26
- **Branch:** `integration/141-p9-int-01`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** IP-6 core: settlement → outbox → chain → reconciliation driven by `Ip6FlowTest` (40 settlements with crashes, duplicate deliveries and mock failures). Lost send replies now carry the attempt ID (`BlockchainPort.AmbiguousSubmit`; Solana signature computed before sending) and reconciliation resolves them by status. Official devnet tLD mint created and minted to by the adapter. Bridge and marketplace split to #283.
- **Files changed:** chain/{BlockchainPort, ChainOutboxWorker, ChainReconciler, MockChainAdapter}.java, chain/solana/SolanaChainAdapter.java; tests Ip6FlowTest, SolanaDevnetSmokeTest, MockChainAdapterTest; docs/chain/tld-devnet-metadata.json; DEVELOPMENT_ENVIRONMENT.md §4.7; ADR-10 consequences
- **Tests run and results:** Full service suite PASS; `Ip6FlowTest`: runs=40 awarded=378 on-chain=189 == landed, 10 unknown resolved by status, 4 `not_landed` (never sent); `SolanaLocalValidatorTest` 2/2; `SolanaDevnetSmokeTest` mint 3 tLD FINALIZED (tx 2fZWX7oE…), balance 3
- **AC status:** 4/4 verified (evidence in the PR)
- **Final interfaces and contracts:** `BlockchainPort.AmbiguousSubmit(attemptId)`; no wire contract change
- **Known limitations / remaining work:** Weapon bridge and devnet marketplace moved to #283 (waits for the item-ownership model). `unknown` intents without an attempt ID need an operator decision.
- **Blockers:** —
- **Decisions made during execution:** Scope: IP-6 core only, bridge and marketplace split to #283 (Project Owner choice, 2026-11-26). Devnet tLD mint `HVSSbCtMCoC5HGKp3V5ZoprjeSHVEMSAA1kjXVt2FB6i`.
- **Downstream implications:** #142 can build failure-injection suites on `Ip6FlowTest` and `MockChainAdapter`; #283 depends on this PR.
- **Next exact action:** Review and merge the PR, then start #142.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0136.md, ISSUE-0137.md, ISSUE-0140.md; the documents in §C

### Upstream change notices

- 2026-11-25 · #135 decided ADR-10 final and the economy direction ([record](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9), [approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). IP-6 now covers the weapon bridge (withdraw locks the item and mints a Metaplex Core NFT; deposit restores it) and a devnet marketplace simulation (list, buy with tLD, fee with a burned share, royalty, simulated tLD to devnet SOL). Metaplex Core is conditional on a Java spike.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Implemented IP-6 core, devnet tLD mint, split #283; validation run and PR opened. |
