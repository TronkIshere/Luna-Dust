<!-- issue-context
issue: 36
key: P1-ADR-10
schema: 1
generated: 2026-11-20
-->
# Issue #36 — P1-ADR-10: execution context

> Execution and handoff packet for [#36](https://github.com/TronkIshere/Luna-Dust/issues/36). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 36 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) |
| Title | [P1-ADR-10] Decide ADR-10 (initial) — Shape of the Solana simulation boundary |
| Key | `P1-ADR-10` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The P1 spikes inform the port/adapter boundary and the Java client choice. The final ADR-10 is decided at P9 start.
- **Expected result:** An initial recorded shape of the BlockchainPort, adapters and Java client direction.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Port operations, adapter list, outbox and reconciliation concept, Java client options

**Excluded**

- Implementation (P9). Any real-money flow.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #14 `P1-SOL-R5` Research R-5 — Solana source code: accounts, programs, wallets, transactions, SPL Token, NFTs, Java clients | Hard dependency | A research note grounded in official examples and Java client source code. | [ISSUE-0014.md](ISSUE-0014.md) | OPEN |
| #27 `P1-SOL-E12` Experiment E-12 — Solana mock transaction lifecycle (standalone) | Hard dependency | An in-memory lifecycle state machine with failure injection and idempotent retries. | [ISSUE-0027.md](ISSUE-0027.md) | OPEN |
| #28 `P1-SOL-E13` Experiment E-13 — Wallet message signing without funds (browser wallet → Java verification) | Hard dependency | A browser wallet signs a nonce message and a Java service verifies it. | [ISSUE-0028.md](ISSUE-0028.md) | OPEN |
| #29 `P1-SOL-E14` Experiment E-14 — Local-validator token operations (mint, transfer, burn) | Hard dependency | Create a mint, mint to an account, transfer and burn on a local validator, via the CLI and (if feasible) a Java client. | [ISSUE-0029.md](ISSUE-0029.md) | OPEN |

#### #14 `P1-SOL-R5`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/research/R-5_SOLANA.md
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #14 is CLOSED with accepted evidence; [ISSUE-0014.md](ISSUE-0014.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #27 `P1-SOL-E12`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-12.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #27 is CLOSED with accepted evidence; [ISSUE-0027.md](ISSUE-0027.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #28 `P1-SOL-E13`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype on a research/ branch; Report docs/research/experiments/E-13.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #28 is CLOSED with accepted evidence; [ISSUE-0028.md](ISSUE-0028.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #29 `P1-SOL-E14`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Scripts/prototype on a research/ branch; Report docs/research/experiments/E-14.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #29 is CLOSED with accepted evidence; [ISSUE-0029.md](ISSUE-0029.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-10 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#36](ISSUE-0036.md) `P1-ADR-10` | OPEN | Decided/recorded by **this issue** |
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#135](ISSUE-0135.md) `P9-ADR-10` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 36 --json state,title` and `gh api repos/{owner}/{repo}/issues/36/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/36-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/36-p1-adr-10 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 36 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-ADR-10] …" --body "Closes #36 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-10 initial decision recorded
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0036.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Cites E-12, E-13 and E-14 results and R-5 | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | States explicitly that the game remains playable with the adapter disabled | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The decision maker role and the date are recorded | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#14](ISSUE-0014.md) `P1-SOL-R5` (OPEN), [#27](ISSUE-0027.md) `P1-SOL-E12` (OPEN), [#28](ISSUE-0028.md) `P1-SOL-E13` (OPEN), [#29](ISSUE-0029.md) `P1-SOL-E14` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#37](ISSUE-0037.md) `P1-INT-01`, [#135](ISSUE-0135.md) `P9-ADR-10`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #14, #27, #28, #29.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0036.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-23
- **Branch:** `docs/36-p1-adr-10`
- **PR:** [#189](https://github.com/TronkIshere/Luna-Dust/pull/189)
- **Last verified commit:** `fee5d5c0c7f71d8a314c4718e40c86a37b341e29` (combined master, 5/5 local checks).
- **Merged commit:** [`fee5d5c`](https://github.com/TronkIshere/Luna-Dust/commit/fee5d5c0c7f71d8a314c4718e40c86a37b341e29)
- **Work completed:** [Decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-decision-and-evidence).
- **Files changed:** Both decision registers and this handoff.
- **Tests run and results:** See the PR for the full local validation.
- **AC status:** Accepted under the recorded owner decision and AI-assisted review instruction.
- **Final interfaces and contracts:** Java BlockchainPort and transactional outbox with mock and optional local validator. Gameplay works with the adapter off.
- **Known limitations / remaining work:** —
- **Blockers:** None for this issue.
- **Decisions made during execution:** Use a Java BlockchainPort behind a transactional outbox with a deterministic mock and an optional local-validator adapter. Gameplay remains fully playable with the adapter disabled. [Owner approval](https://github.com/TronkIshere/Luna-Dust/issues/36#issuecomment-7107520497)
- **Downstream implications:** —
- **Next exact action:** Use the accepted decision when integrating the Phase 1 baseline.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0014.md, ISSUE-0027.md, ISSUE-0028.md, ISSUE-0029.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
