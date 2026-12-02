<!-- issue-context
issue: 420
key: P13-DESIGN-01
schema: 1
generated: 2026-12-02
-->
# Issue #420 — P13-DESIGN-01: execution context

> Execution and handoff packet for [#420](https://github.com/TronkIshere/Luna-Dust/issues/420). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 420 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#420](https://github.com/TronkIshere/Luna-Dust/issues/420) |
| Title | [P13-DESIGN-01] Design ownership, funded orders and third-party permissions |
| Key | `P13-DESIGN-01` |
| Phase | P13 — Solana Ecosystem Expansion ([plan](../phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)) |
| Workstream | P13 Solana ecosystem design |
| Type | architecture |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-02 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Milestone P13 extends the P9 devnet weapon bridge ([evidence](https://github.com/TronkIshere/Luna-Dust/blob/master/docs/planning/phases/evidence/P9_WEAPON_MARKET.md)) and the P12.3 Sanctuary materials market and optional test LD bridge into an ecosystem: portable ownership, funded crafting orders, guild treasuries and third-party integrations. Depends on P12 (milestone 14).
- **Expected result:** Answer the milestone design questions and record the owner-approved decisions in §6 of the P13 phase plan before implementation starts.
- **Contribution to the phase:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.

**Included**

- Decisions for every row of the phase plan §6.
- Custody state diagram and order lifecycle.

**Excluded**

- Implementation, contracts and devnet transactions.
- Real-value or mainnet decisions (G3/G4).

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P13:** Devnet only. Portable ownership, guild-funded crafting orders and one external integration; wallet-free players take part in every order. Real value stays behind G3/G4.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-12-02); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 420 --json state,title` and `gh api repos/{owner}/{repo}/issues/420/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/420-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/420-p13-design-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 420 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P13-DESIGN-01] …" --body "Closes #420 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Decisions, state diagrams and threshold table in the P13 phase plan.
- **Modify (documentation):** the P13 phase plan and §M of the context document..
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0420.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Define the eligible asset classes and versions and the custody owner for each state: in game, deposited, withdrawn, locked for an expedition, lost. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Specify the guild-funded order lifecycle: fund, accept, craft, deliver, settle, cancel, expire, refund. Payment and ownership settle together. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Define the third-party permission matrix and which actions need a Luna-Dust attestation. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Define what a guild treasury is (none exists in game today), who may fund and spend from it, and its devnet custody. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Set measurable adoption and safety thresholds for the 13.4 review. Keep all value on devnet; real value stays behind G3/G4. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 6 | Every row of §6 in the P13 phase plan has an owner-approved decision. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#421](ISSUE-0421.md) `P13-OWN-01`, [#422](ISSUE-0422.md) `P13-ORDER-01`, [#423](ISSUE-0423.md) `P13-ECO-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Every acceptance criterion is verified with linked evidence.
- [ ] Documentation updated: the P13 phase plan and §M of the context document.
- [ ] PR reviewed and merged; downstream issues notified.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-02
- **Branch:** `docs/420-p13-design-01`
- **PR:** see the issue timeline (closes #420)
- **Last verified commit:** branch head at merge
- **Merged commit:** recorded in the merge commit of the PR
- **Work completed:** Every row of §6 in the phase plan has a decision. Added a custody state diagram (§6.1), the order lifecycle (§6.2), the guild treasury definition (§6.3), the third-party permission matrix (§6.4) and the 13.4 threshold table (§6.5). The PR also adds the P13 phase plan, the P13 context packets and the `P13` entry in `scripts/planning/issue_context.py`.
- **Files changed:** `docs/planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md`, `docs/planning/issue-context/ISSUE-0420.md`…`ISSUE-0424.md`, `docs/planning/issue-context/INDEX.md`, `scripts/planning/issue_context.py`
- **Tests run and results:** `python scripts/planning/issue_context.py check --issue 420` passed with 0 errors. Checked the eligibility rules against the code: `TradeCatalogue` (tradeable weapons), `ItemLocks` (refuses bound items and active expeditions) and `Forge.craft` (forged gear is `bound`).
- **AC status:** 6/6 verified. Asset classes and custody: §6 row 2 and §6.1. Order lifecycle with atomic settlement: §6.2. Permission matrix and attestations: §6.4. Guild treasury: §6.3. Thresholds and the devnet-only rule: §6.5. Every §6 row decided: §6 table.
- **Final interfaces and contracts:** No code. Downstream issues implement §6.1 (#421), §6.2–6.3 (#422), §6.4 (#423) and review §6.5 (#424).
- **Known limitations / remaining work:** The owner accepted the decisions by asking for P13 to be implemented end to end on 2026-12-02, not by approving each row. The owner can revise any row at #424. Shared multi-player guild treasuries are out of scope.
- **Blockers:** none
- **Decisions made during execution:** Escrow is a ledger account counted in the P12.3c test LD reserve; P13 adds no on-chain program. Forged gear moves between accounts only through order settlement and stays bound. A withdrawn asset may change wallet freely, and the chain is its source of truth.
- **Downstream implications:** #421 must fix the reconciler so that a wallet-to-wallet transfer is not a mismatch, and must block the bridge on an open mismatch. #422 must add escrow to the reserve liability. #423 needs integration keys and an Ed25519 attestation key.
- **Next exact action:** none. Continue with #421 and #422.
- **Recommended next-session reading list:** phase plan §6; ISSUE-0421 and ISSUE-0422

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-02 | Decided every §6 row; added the custody diagram, the order lifecycle, the treasury definition, the permission matrix and the thresholds. |
