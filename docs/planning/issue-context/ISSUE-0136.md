<!-- issue-context
issue: 136
key: P9-SOL-01
schema: 1
generated: 2026-11-25
-->
# Issue #136 — P9-SOL-01: execution context

> Execution and handoff packet for [#136](https://github.com/TronkIshere/Luna-Dust/issues/136). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 136 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#136](https://github.com/TronkIshere/Luna-Dust/issues/136) |
| Title | [P9-SOL-01] BlockchainPort interface and outbox integration in the Java backend (feature flag, default off) |
| Key | `P9-SOL-01` |
| Phase | P9 — Solana Simulated Integration Module ([plan](../phases/P9_SOLANA_SIMULATION.md)) |
| Workstream | Solana simulation |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The game domain writes intents to an outbox and never calls a chain directly.
- **Expected result:** A port interface and outbox consumer framework behind a feature flag.
- **Contribution to the phase:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- **Feeds:** [#141](ISSUE-0141.md) `P9-INT-01` (integration/acceptance checkpoint).

**Included**

- Port operations (mint, freeze, thaw, burn, transfer, status), outbox table and consumer, the feature flag

**Excluded**

- Adapters (separate issues)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P9:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- Educational simulation only: no real money, no mainnet, no token launch, no real NFT trading. Devnet only with explicit owner approval (C-8, ADR-10).
- The game must remain fully playable with the blockchain adapter disabled; chain work is never on the Canto I critical path.
- Shape under evaluation: a `BlockchainPort` in the Java backend, a transactional outbox, mock and local-validator adapters, reconciliation, wallet linking via message signing (no funds) ([TECHNICAL_ARCHITECTURE §10](../../TECHNICAL_ARCHITECTURE.md)).
- P1 spikes (E-12…E-14) are standalone and never connect to the game economy; the integrated module is P9.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §10

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #135 `P9-ADR-10` Decide ADR-10 (final) — Solana simulation architecture | Hard dependency | The final simulation architecture recorded. | [ISSUE-0135.md](ISSUE-0135.md) | CLOSED |

#### #135 `P9-ADR-10`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** ADR-10 final decision recorded
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #135 is CLOSED with accepted evidence; [ISSUE-0135.md](ISSUE-0135.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#36](ISSUE-0036.md) `P1-ADR-10` — ADR-10: the recorded decision constrains this issue.
- [#29](ISSUE-0029.md) `P1-SOL-E14` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#28](ISSUE-0028.md) `P1-SOL-E13` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#27](ISSUE-0027.md) `P1-SOL-E12` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#14](ISSUE-0014.md) `P1-SOL-R5` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** backend module behind `BlockchainPort` (P9); P1 spikes live only on `research/` branches.
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#36](ISSUE-0036.md) `P1-ADR-10` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#135](ISSUE-0135.md) `P9-ADR-10` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- `BlockchainPort` interface owned by #136 `P9-SOL-01`; adapter changes to the port need its owner's approval.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 136 --json state,title` and `gh api repos/{owner}/{repo}/issues/136/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/136-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/136-p9-sol-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 136 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P9-SOL-01] …" --body "Closes #136 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** Port + outbox module + tests
- **Modify (documentation):** docs/TECHNICAL_ARCHITECTURE.md §10.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0136.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | With the flag off, no outbox consumer runs and gameplay tests pass unchanged (regression) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Outbox entries are created transactionally with settlement (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Failure injection on the adapter(s); the full gameplay regression with the adapter disabled; no transaction sent outside the simulation.
- **Tests/measurements named by the AC:** With the flag off, no outbox consumer runs and gameplay tests pass unchanged (regression) · Outbox entries are created transactionally with settlement (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#135](ISSUE-0135.md) `P9-ADR-10` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#139](ISSUE-0139.md) `P9-SOL-04`
- **Integration point:** [#141](ISSUE-0141.md) `P9-INT-01`
- **Downstream consumers (wait for this issue):** [#137](ISSUE-0137.md) `P9-SOL-02`, [#138](ISSUE-0138.md) `P9-SOL-03`, [#141](ISSUE-0141.md) `P9-INT-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/TECHNICAL_ARCHITECTURE.md §10
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0136.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-25
- **Branch:** `feature/136-p9-sol-01`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** `BlockchainPort` (mint, freeze, thaw, burn, transfer, status), `chain_outbox` (V6, status changes only), `ChainOutbox` writing intents in the caller's transaction only when `luna.chain.enabled`, `ChainOutboxWorker` (claim and commit before the chain call, record in a second transaction, ambiguous outcomes parked as `unknown`, interrupted claims parked after a minute, SKIP LOCKED); settlement awards enqueue a `mint` intent (new crash-injection step `chain`).
- **Files changed:** `V6__chain_outbox.sql`, `lunadust/server/chain/{BlockchainPort,ChainOutbox,ChainOutboxWorker}.java`, `expeditions/Settlements.java`, `chain/{ChainOutboxTest,ChainDisabledTest}.java`, `docs/DEVELOPMENT_ENVIRONMENT.md` §4.7, this §M.
- **Tests run and results:** `ChainOutboxTest` 6/6 (transactional intents and rollback, single submit to finality, ambiguous submit parked and not resubmitted, failed and unknown statuses, interrupted claim parked, invalid intents and no deletes); `ChainDisabledTest` (no worker, no adapter, nothing written); full suite passes twice in a row; `SettlementTest` covers the new `chain` crash step. Local validation in the PR.
- **AC status:** AC 1–5 supplied in the PR, pending review.
- **Final interfaces and contracts:** `BlockchainPort.submit(Intent) → Attempt`, `status(attemptId) → Status`; `ChainOutbox.enqueue(key, kind, payload)`; table `chain_outbox`; flags `luna.chain.enabled`, `luna.chain.poll-ms`, `luna.chain.initial-delay-ms`; intent key `mint:settlement:<account>:<expedition>`.
- **Known limitations / remaining work:** No adapter yet (#137, #138). The mint target wallet is resolved by the adapter once wallet linking exists (#139). Reconciliation of `unknown` intents is #140.
- **Blockers:** None.
- **Decisions made during execution:** Intents are written only when the chain is enabled, so turning the flag on never mints a backlog from before.
- **Downstream implications:** #137/#138 implement `BlockchainPort`; #140 resolves `unknown`; #141 adds bridge intents.
- **Next exact action:** Review and merge the PR, then record the merged commit here.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ChainOutboxWorker.java; the ADR-10 final record

### Upstream change notices

- 2026-11-25 · #135 decided ADR-10 final and the economy direction ([record](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9), [approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). Port and outbox as decided; settlement commits first, the adapter is asynchronous, flag off by default.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#135 closed). Built the port, the transactional outbox and the worker; fixed a startup race in the test; opened the PR. |
