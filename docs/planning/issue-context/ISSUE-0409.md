<!-- issue-context
issue: 409
key: P12-FORGE-01
schema: 1
generated: 2026-11-30
-->
# Issue #409 — P12-FORGE-01: execution context

> Execution and handoff packet for [#409](https://github.com/TronkIshere/Luna-Dust/issues/409). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 409 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#409](https://github.com/TronkIshere/Luna-Dust/issues/409) |
| Title | [P12-FORGE-01] Design Sanctuary forge recipes and item variants |
| Key | `P12-FORGE-01` |
| Phase | P12 — ? ([plan](../phases/)) |
| Workstream | P12.2 Forge and item variants |
| Type | content |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner supplied a revised 65-recipe forge design for implementation.
- **Expected result:** Apply the owner's revised Sanctuary forge design on devnet. The revised catalogue contains 65 recipes and 21 minerals, with the first 52 recipes belonging to P12. Include Moondew Stone, gear maintenance and trade eligibility. Keep the accepted 20×15 px dungeon deposit size.
- **Contribution to the phase:** Converts extracted minerals into useful items through the Guild Hall forge.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P12:** [Revised forge design](../phases/P12_2_SANCTUARY_FORGE.md).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-30); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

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
2. Verify readiness on GitHub: `gh issue view 409 --json state,title` and `gh api repos/{owner}/{repo}/issues/409/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/409-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/409-p12-forge-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 409 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-FORGE-01] …" --body "Closes #409 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0409.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Verify 65 recipes, 52 in wave one covering 21 minerals, no circular or future-wave intermediate prerequisite, and all five classes covered. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Craft up to 10 batches per confirmation. Verify account gates, Gold and material debits, the correct output, and duplicate and interrupted requests. | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Verify Moondew Stone at light 49 and 50, all four routes, co-op allocation, expiry after the third subsequent run, refining and field use. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Test the wear and repair cycle for Common, Uncommon and Rare gear and the design's recurring mineral uses. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Show casualty targets 15%, 40%, 65% and 80% for Easy, Medium, Hard and Hell. Measure full extraction independently. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 6 | Demonstrate wallet-free crafting and reconcile eligible devnet trade at the P12.3 checkpoint. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-30
- **Branch:** `codex/409-p12-forge-01` for design and `codex/p12-forge-runtime` for implementation.
- **PR:** [#410 design](https://github.com/TronkIshere/Luna-Dust/pull/410) and [#411 implementation](https://github.com/TronkIshere/Luna-Dust/pull/411).
- **Last verified implementation commit:** `cdb65940`.
- **Merged commit:** —
- **Work completed:** Replaced the 48-recipe draft with the owner's 65-recipe revision. Added the 21st mineral, all recipe previews and the 52 executable first-wave recipes. Connected equipment, supplies, battle wear, camp and Hall maintenance, salvage, Moondew field use and the four dungeon casualty targets. Added one free Priestess recruit to the online Guild Hall each in-game week.
- **Files changed:** The forge design and catalogue, Guild Hall and preparation screens, authority, recipe and settlement projections, and risk report.
- **Tests run and results:** Recipe counts and dependencies, 21 early minerals, 28 maintenance profiles, full raw-chain fees, and Java rules with golden replays. The service test command `./server/mvnw.cmd -B -ntp -f server/pom.xml -pl service -am -Dtest=ForgeApiTest,CoopApiTest,ExpeditionApiTest,TradeApiTest,QuestBoardApiTest -Dsurefire.failIfNoSpecifiedTests=false test` passed all 34 PostgreSQL tests. Six targeted Godot suites passed for the Hall, shared Sanctuary, combat, localization and wire contracts.
- **AC status:** The first 52 recipes now run through the forge with their unlocks, including equipment and expedition supplies. Maintenance, wear, raw Moondew and tonics are integrated. The Priestess acceptance test recruits her, crafts V05 end to end for 19 Gold, and takes the same 30/30 item into Ossuary Well solo and co-op. It also resolves a Rod Strike on the prototype co-op route. Gameplay calibration and devnet material trading are later checkpoints.
- **Final interfaces and contracts:** Authenticated Forge and maintenance operations, journaled inventory, per-account co-op prep supplies, and field-item and camp-patch commands.
- **Known limitations / remaining work:** Wave two remains disabled by default. Equipment variants use the class skill kits with provisional tuning. Supplies use the existing account pack custody on extraction. The combat power envelope and expedition outcomes require live playtests.
- **Blockers:** Integration PRs #404 and #408 are upstream of the gameplay slice. New combat gear still needs numerical effect decisions.
- **Decisions made during execution:** Common Dustreader lens overhaul uses only the Basic Copper patch kit, consistent with the starter maintenance rule. Casualty risk is measured per completed expedition rather than per character.
- **Downstream implications:** P12.3 market requires provenance, eligibility, fee and burn accounting. Run P12.4 playtests separately by dungeon, tier and group size.
- **Next exact action:** Review and land the integration PR after its prerequisites. Gather the first devnet balance sample before enabling wave two or opening the market.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md, this document and the forge design.

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-01 | The owner approved the weapon list. Moved the forge to the outdoor Sanctuary smith, completed the 15 new weapon sprites and added crafting icons. Removed recipe-code prefixes from weapon labels. Forge, shared Sanctuary, Quest Board, Sanctuary screen and i18n passed in Godot. Marketplace design proceeds as P12.3. |
