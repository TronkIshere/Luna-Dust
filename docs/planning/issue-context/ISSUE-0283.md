<!-- issue-context
issue: 283
key: P9-SOL-06
schema: 1
generated: 2026-11-26
-->
# Issue #283 — P9-SOL-06: execution context

> Execution and handoff packet for [#283](https://github.com/TronkIshere/Luna-Dust/issues/283). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 283 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#283](https://github.com/TronkIshere/Luna-Dust/issues/283) |
| Title | [P9-SOL-06] Weapon bridge and devnet marketplace simulation (split from #141) |
| Key | `P9-SOL-06` |
| Phase | P9 — Solana Simulated Integration Module ([plan](../phases/P9_SOLANA_SIMULATION.md)) |
| Workstream | Solana simulation |
| Type | implementation |
| Estimate | L (provisional) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Split from #141 by the owner's delegate on 2026-11-26: the weapon bridge and the devnet marketplace need a persistent item-ownership model and a way to lock an item in game while it is on chain. That model belongs to the deferred gameplay systems (item affixes and rarity, boss drops, crafting, in-game marketplace), which wait until gameplay and the Solana module are stable (#135 decision). ADR-10 final defines the bridge; E-17 proved Metaplex Core from Java.
- **Expected result:** Let a weapon leave the game as a Metaplex Core NFT and return, and simulate a devnet marketplace around it.
- **Contribution to the phase:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.

**Included**

- Withdraw: lock the item in game, mint a Core NFT with its stats and history (Attributes plugin) to the linked wallet
- Deposit: lock or burn the NFT and restore the item to the holder's account
- Devnet marketplace simulation: list, buy with tLD, a fee with a burned share, royalty, transfer
- Simulated tLD → devnet SOL conversion flow
- Reconciliation of bridged assets (ownership on chain vs game records)

**Excluded**

- Mainnet, real value, real trading
- Characters and territory as NFTs (OQ-08, OQ-09)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P9:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- Educational simulation only: no real money, no mainnet, no token launch, no real NFT trading. Devnet only with explicit owner approval (C-8, ADR-10).
- The game must remain fully playable with the blockchain adapter disabled; chain work is never on the Canto I critical path.
- Shape under evaluation: a `BlockchainPort` in the Java backend, a transactional outbox, mock and local-validator adapters, reconciliation, wallet linking via message signing (no funds) ([TECHNICAL_ARCHITECTURE §10](../../TECHNICAL_ARCHITECTURE.md)).
- P1 spikes (E-12…E-14) are standalone and never connect to the game economy; the integrated module is P9.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #141 `P9-INT-01` Integration IP-6 — Simulated chain in settlement (lock, settle, burn via mock); game playable with adapter disabled | Hard dependency | An expedition with a "minted" item locks, settles and burns through the mock adapter. | [ISSUE-0141.md](ISSUE-0141.md) | OPEN |

#### #141 `P9-INT-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** E2E test + evidence
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #141 is CLOSED with accepted evidence; [ISSUE-0141.md](ISSUE-0141.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#36](ISSUE-0036.md) `P1-ADR-10` — ADR-10: the recorded decision constrains this issue.
- [#135](ISSUE-0135.md) `P9-ADR-10` — ADR-10: the recorded decision constrains this issue.
- [#140](ISSUE-0140.md) `P9-SOL-05` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#137](ISSUE-0137.md) `P9-SOL-02` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#136](ISSUE-0136.md) `P9-SOL-01` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#29](ISSUE-0029.md) `P1-SOL-E14` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.
- [#28](ISSUE-0028.md) `P1-SOL-E13` — same workstream (SOL): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** backend module behind `BlockchainPort` (P9); P1 spikes live only on `research/` branches.
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#36](ISSUE-0036.md) `P1-ADR-10` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-10 | Solana simulation architecture (initial P1, final P9) | [#135](ISSUE-0135.md) `P9-ADR-10` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- `BlockchainPort` interface owned by #136 `P9-SOL-01`; adapter changes to the port need its owner's approval.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 283 --json state,title` and `gh api repos/{owner}/{repo}/issues/283/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/283-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/283-p9-sol-06 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 283 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P9-SOL-06] …" --body "Closes #283 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0283.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A weapon withdrawn to chain cannot enter an expedition; after deposit it can (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Withdraw and deposit are effectively-once under injected failures (tests) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | The devnet marketplace flow (list, buy, fee burn, royalty) runs on devnet (evidence) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Reconciliation detects a bridged asset whose on-chain owner disagrees with game records (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Failure injection on the adapter(s); the full gameplay regression with the adapter disabled; no transaction sent outside the simulation.
- **Tests/measurements named by the AC:** A weapon withdrawn to chain cannot enter an expedition; after deposit it can (tests) · Withdraw and deposit are effectively-once under injected failures (tests) · Reconciliation detects a bridged asset whose on-chain owner disagrees with game records (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#141](ISSUE-0141.md) `P9-INT-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #141.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-29
- **Branch:** `feature/game-economy`
- **PR:** [#390](https://github.com/TronkIshere/Luna-Dust/pull/390)
- **Work completed:** Durable inventory custody, server-owned gold and stock, Quartermaster and embark selection, Core weapon withdraw and deposit, co-signed devnet sales, test conversion and reconciliation.
- **Tests and acceptance evidence:** [P9 weapon bridge report](../phases/evidence/P9_WEAPON_MARKET.md) and the PR validation record.
- **Known limitations:** The devnet marketplace and conversion use authenticated APIs and wallet-signed transactions.
- **Blockers:** #141 is closed. The persistent item-ownership model is included in this PR.
- **Next exact action:** Review PR #390 against the devnet evidence and the online Godot loop.

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
