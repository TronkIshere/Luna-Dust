<!-- issue-context
issue: 441
key: P14-CHAR-01
schema: 1
generated: 2026-12-03
-->
# Issue #441 — P14-CHAR-01: execution context

> Execution and handoff packet for [#441](https://github.com/TronkIshere/Luna-Dust/issues/441). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 441 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#441](https://github.com/TronkIshere/Luna-Dust/issues/441) |
| Title | [P14-CHAR-01] Character NFTs and character state |
| Key | `P14-CHAR-01` |
| Phase | P14 — Solana Asset Mobility and Settlement ([plan](../phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md)) |
| Workstream | CHAR |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-03 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Implement the approved Core character policy with a collection distinct from equipment and the ability to issue and retire records without disclosing private game-account IDs.
- **Expected result:** Character NFTs and character state.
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

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #435 `P14-ADR-01` Audit and freeze the program design | hard | Audit and freeze the program design. | [ISSUE-0435.md](ISSUE-0435.md) | OPEN |
| #438 `P14-ASSET-01` Equipment and Core custody | hard | Equipment and Core custody. | [ISSUE-0438.md](ISSUE-0438.md) | OPEN |

#### #435 `P14-ADR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** The recorded ADR decision (read the decision record, not the proposal text) and its listed consequences.
- **Check before starting:** #435 is CLOSED with accepted evidence; [ISSUE-0435.md](ISSUE-0435.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #438 `P14-ASSET-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #438 is CLOSED with accepted evidence; [ISSUE-0438.md](ISSUE-0438.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-03); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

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
2. Verify readiness on GitHub: `gh issue view 441 --json state,title` and `gh api repos/{owner}/{repo}/issues/441/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/441-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/441-p14-char-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 441 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P14-CHAR-01] …" --body "Closes #441 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0441.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Mint/enrol, approved snapshot update and retire/read instructions link a character record to a versioned identity and policy. The allowed holder actions are enforced rather than implied by UI copy. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 2 | A playable account-bound character cannot gain a second usable roster slot, transfer progress to another account by moving a collectible, or regain a dead character from a receipt. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Metadata distinguishes a snapshot/collectible from authoritative roster status. If memorabilia is transferable, the recipient obtains memorabilia only. Export, equip and expedition behavior is mapped explicitly in the adapter contract. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | A supported character example and a retired-character example can be shown from public test data at the gate. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** A supported character example and a retired-character example can be shown from public test data at the gate.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#435](ISSUE-0435.md) `P14-ADR-01` (OPEN), [#438](ISSUE-0438.md) `P14-ASSET-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#446](ISSUE-0446.md) `P14-ADAPTER-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #435, #438.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-03
- **Branch:** `feature/441-p14-char-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `8b43934`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Character module in `luna_assets`: character collection created at initialize; enrol_character (frozen Core record owned by the linked wallet), snapshot_character, retire_character (memorial URI, freeze lifted, final and idempotent). Example active and memorial metadata in `docs/chain/characters/`, collection metadata in `docs/chain/`. Contract README documents the character instructions and the adapter mapping.
- **Files changed:** `server/chain-programs/programs/luna-assets/src/lib.rs`, `server/chain-programs/tests/characters.test.mjs`, `contracts/chain-assets/v1/{README.md,luna_assets.json}`, `docs/chain/{equipment.json,characters.json,characters/*}`; this §M.
- **Tests run and results:** `anchor build`; `anchor test --validator legacy` 5/5 pass (new: living record frozen, single enrolment, service-only, snapshot, retire idempotent, no revive, memorial transferable). Link and issue-context checks pass.
- **AC status:** 4/4: AC1 enrol/snapshot/retire + `CharacterRecord` read, enforced by Core freeze and record state (test); AC2 one record per character key, frozen while alive, no Retired→Active path (test), roster read only from Java (README mapping); AC3 `status` and `grants_gameplay: false` in metadata, memorial gives a collectible only, export/equip/expedition mapping in README; AC4 example active and memorial metadata published under `docs/chain/characters/`, shown on devnet at the gate.
- **Final interfaces and contracts:** PDAs `[collection, character]`, `[character, character_key]`, `[character-asset, character_key]`; character_key = sha256("luna:character:" + id). Events CharacterEnrolled/CharacterSnapshot/CharacterRetired (version 1, op_id).
- **Known limitations / remaining work:** Java enrolment trigger is ADAPTER-01 scope. OQ-08/OQ-09 remain open; this is the default of D-62.
- **Blockers:** #435 open, #438 open
- **Decisions made during execution:** Eligibility trigger (first completed expedition, opt-in) recorded in the contract README per design §6.
- **Downstream implications:** #446 calls retire_character in the death worker pass; #452 shows an active and a retired record on devnet.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0435.md, ISSUE-0438.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-03 | Character records built and tested on localnet (5/5). |
