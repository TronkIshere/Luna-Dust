<!-- issue-context
issue: 416
key: P12-MARKET-03
schema: 1
generated: 2026-12-01
-->
# Issue #416 — P12-MARKET-03: execution context

> Execution and handoff packet for [#416](https://github.com/TronkIshere/Luna-Dust/issues/416). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 416 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#416](https://github.com/TronkIshere/Luna-Dust/issues/416) |
| Title | [P12-MARKET-03] 12.3b — Trace material lots and verify daily thresholds |
| Key | `P12-MARKET-03` |
| Phase | P12 — ? ([plan](../phases/)) |
| Workstream | P12.3b Sanctuary market provenance and allocation |
| Type | integration |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-01 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner approved the P12.3a wallet-free market and requested source tracking for each lot through cooperative mining, forging and sales. The market design is in #412 and the implementation base is #414 / #415.
- **Expected result:** Record and show traceable product and mineral lots, preserving each account's extraction share and custody through market sale, cancellation and resale. Validate the holding time and the 3/6 daily cutoffs in observe and enforce configurations.
- **Contribution to the phase:** Tracks source and eligibility for each market material lot.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P12:** Items, Minerals and Crafting.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-12-01); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

**Integration contract:** this issue combines the outputs of . Two completed issues are not assumed compatible: list each upstream interface from its §M, verify data/event flow across each boundary, and if contracts conflict, fix the owning side via a change note — never patch around it inside the integration.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 416 --json state,title` and `gh api repos/{owner}/{repo}/issues/416/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/416-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c integration/416-p12-market-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Read §M ("Final interfaces and contracts") of **every** upstream context document in §D and list the interfaces being joined (§F).
7. Create the short-lived `integration/...` branch from `master` (all upstream PRs must already be merged).
8. Write the combined end-to-end tests first; then wire the components. Fix defects in the owning area via small PRs that reference this issue. Merge only when the combined AC pass on the integrated build.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 416 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-MARKET-03] …" --body "Closes #416 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0416.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A cooperative mine and valid exit create lots for each recipient with their actual share, source vein and receipt. Replay preserves the allocation. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Forge records consumed lot quantities and derived output. Market reservation and resale preserve lot IDs, parent inputs and filled listings. | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Test mixed-age stock, the one-hour test lock, the 24-hour strict configuration and the latest input time on a crafted lot. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Test UTC trips 1–3, 4–6 and 7+, including odd quantities and the next-day reset. Above-cap material can be crafted, with strict trade restrictions carried forward. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Expose market source details and a daily aggregate for QA. Keep existing character, wallet-free and inventory flows compatible. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- End-to-end tests of the combined system (not only the components).
- Contract compatibility between all upstream components on the integrated build.
- **Tests/measurements named by the AC:** Test mixed-age stock, the one-hour test lock, the 24-hour strict configuration and the latest input time on a crafted lot.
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
- **Started:** 2026-12-01
- **Branch:** `codex/p12-market-provenance` based on P12.3a #415.
- **PR:** [#417](https://github.com/TronkIshere/Luna-Dust/pull/417)
- **Last verified commit:** `6af5a185`
- **Merged commit:** —
- **Work completed:** Persisted extraction lots including co-op veins, Forge input quantities, and market reservations. Added the market source view and UTC daily admin report.
- **Files changed:** Runtime mining projection, settlement and Forge integration, market and localization, SQL migration V29, and regression tests.
- **Tests run and results:** Java rules and golden replay passed, including co-op mining replay. Five Godot suites passed including the provenance dialogue. All 54 targeted PostgreSQL tests passed across the acceptance run and the final admin audit rerun.
- **AC status:** End-to-end test clears the Giếng Hài Cốt approach, mines iron and flint, verifies both banked shares, forges a Tinderbox, sells it and verifies its co-op vein after the buyer relists. Market tests check 1-hour and 24-hour lock configurations, 5/2/0 allocations from five units, UTC rollover, the dashboard totals and restrictions inherited through crafting.
- **Final interfaces and contracts:** Market listing source is `GET /sanctuary/market/v1/listings/{id}/trace`. The admin report is `GET /admin/market/v1/daily?day=YYYY-MM-DD`.
- **Known limitations / remaining work:** Pre-V29 stock missing lot records remains usable as personal stock. Older listings without reservations can be cancelled or returned at expiry. Devnet observation over two weeks and the optional wallet bridge require a hosted test.
- **Blockers:** Runtime review stacks on the accepted P12.3a slice in #415.
- **Decisions made during execution:** Count valid extractions per account and day in UTC. Devnet defaults to a 3600-second hold and observes rather than enforces the daily cap. The 86400-second hold with enforcement is a test preset.
- **Downstream implications:** The report distinguishes observed and enforced quantities before live allocation tuning or bridge testing.
- **Next exact action:** Review the stacked implementation and schedule a devnet measurement window after deployment.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-01 | Owner accepted P12.3a. Verified co-op material through crafting, sale, and relisting. |
