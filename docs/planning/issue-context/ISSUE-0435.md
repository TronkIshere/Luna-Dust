<!-- issue-context
issue: 435
key: P14-ADR-01
schema: 1
generated: 2026-12-03
-->
# Issue #435 — P14-ADR-01: execution context

> Execution and handoff packet for [#435](https://github.com/TronkIshere/Luna-Dust/issues/435). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 435 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#435](https://github.com/TronkIshere/Luna-Dust/issues/435) |
| Title | [P14-ADR-01] Audit and freeze the program design |
| Key | `P14-ADR-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | ADR |
| Type | architecture |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Inventory the current Java endpoints, migrations, outbox, signer custody, P9/P12/P13 receipts and what runs only through server-side claims. Define defaults for character rights and compatibility with existing Core assets.
- **Expected result:** Audit and freeze the program design.
- **Contribution to the phase:** Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.

**Included**

- Implement the linked specification and attach the evidence listed in its acceptance criteria.

**Excluded**

- Mainnet, real-value transactions, unapproved wider devnet activation and unrelated work.
- New per-issue formal suites. Consolidated case authoring and execution are scoped to P16-QA-01.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P14:** Qualify canonical asset custody, gifting, sale and re-entry on devnet with measured player friction and safe legacy migration. P13 still governs wider activation.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-12-03); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 435 --json state,title` and `gh api repos/{owner}/{repo}/issues/435/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/435-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/435-p14-adr-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 435 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-ADR-01] …" --body "Closes #435 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0435.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A before/after ledger of operations records the API, program instruction or Java transaction, signer, authoritative owner, expected event and recovery action for each row in §2. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | The ADR fixes account identities and derivation, authority/upgrade roles, allowed cluster and mint, custody transitions, stable item ID and canonical Core address, fees, finality, pause and expiry behavior. For each pending state record the deadline, legal next transitions and evidence needed before unlocking. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | No path can use an equipped/expedition-locked item outside the game and in the game at the same time. The ADR explains two distinct Core assets created from successive legacy withdrawals and how both historical receipts are represented. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | The character matrix records which classes are eligible, which are reenterable, which are commemorative, who can transfer, and how death/retirement works. Default is account-bound playable rights. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Publish an IDL/event/versioning plan, migration ledger and deploy/rollback plan. Record the P13 expansion disposition separately from the devnet design. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#438](ISSUE-0438.md) `P14-ASSET-01`, [#439](ISSUE-0439.md) `P14-OPS-01`, [#441](ISSUE-0441.md) `P14-CHAR-01`, [#443](ISSUE-0443.md) `P14-MKT-01`, [#447](ISSUE-0447.md) `P14-MIG-01`, [#448](ISSUE-0448.md) `P14-UX-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-03
- **Branch:** `docs/435-p14-adr-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `8084feb`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Inventory of the current bridge/wallet/market/order surface, before/after operation ledger, identities and roles, fee/rent rules, item/listing/order state machines with pending-state deadlines, legacy two-asset representation, character matrix, IDL/event/versioning plan, migration ledger, deploy/rollback, P13 disposition. ADR-13 and D-62 recorded under delegation.
- **Files changed:** `docs/planning/phases/P14_PROGRAM_DESIGN.md` (new); `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` (ADR-13); `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-62); this §M.
- **Tests run and results:** `python scripts/planning/issue_context.py check --offline` and `python scripts/ci/check_links.py` pass. No code.
- **AC status:** 5/5 verified: AC1 [§1–§2](../phases/P14_PROGRAM_DESIGN.md#2-operation-ledger-before--after); AC2 [§3–§4](../phases/P14_PROGRAM_DESIGN.md#3-identities-roles-and-configuration); AC3 [§4.1, §5](../phases/P14_PROGRAM_DESIGN.md#5-legacy-assets-two-core-addresses-for-one-sword); AC4 [§6](../phases/P14_PROGRAM_DESIGN.md#6-character-matrix); AC5 [§7–§9](../phases/P14_PROGRAM_DESIGN.md#7-idl-events-and-versioning).
- **Final interfaces and contracts:** Program `luna_assets` under `server/chain-programs/`, IDL at `contracts/chain/luna_assets.json`. PDAs: `config`, `custody`, `asset`/`item` keyed by sha256("luna:item:"+instance_id), `listing`/asset, `order`/order_id, `character`/`character-asset`. Instructions: export_item, release_item, return_item, register_legacy, list_item, buy, cancel_listing, expire_listing, fund_order, accept_order, settle_order, cancel_order, expire_order, enrol/snapshot/retire_character, set_config, pause. Events carry version + op_id.
- **Known limitations / remaining work:** Design only; numbers (fee bps, 30-day listing cap, 14-day order cap) are defaults the owner may change. OQ-08/OQ-09 remain open.
- **Blockers:** none
- **Decisions made during execution:** D-62 / ADR-13 decided under delegation (owner instruction 2026-12-03).
- **Downstream implications:** #438, #441, #443 implement §3–§6; #439 enforces the genesis-hash check; #446 consumes events per §7; #447 follows §5 and §8; #448 shows the §4.2 states.
- **Next exact action:** None; #439 and #438 can start.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Design written, ADR-13/D-62 recorded under delegation. |
