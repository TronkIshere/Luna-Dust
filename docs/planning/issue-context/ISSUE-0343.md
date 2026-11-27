<!-- issue-context
issue: 343
key: P6-BUG-343
schema: 1
generated: 2026-11-27
-->
# Issue #343 — P6-BUG-343: execution context

> Execution and handoff packet for [#343](https://github.com/TronkIshere/Luna-Dust/issues/343). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 343 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#343](https://github.com/TronkIshere/Luna-Dust/issues/343) |
| Title | [BUG] Sanctuary tab titles are node names and are not localized |
| Key | `P6-BUG-343` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Client localization |
| Type | bug |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-27 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The Sanctuary screen's tab titles ("Sanctuary", "Prep", "Settlement", "Memorial") come from the TabContainer child node names in `game/scenes/ui/sanctuary_screen.tscn`, not from string IDs. They stay English when the language is Vietnamese, and `validate_strings.py` does not catch them because they are node names, not text properties.
- **Expected result:** Set each tab title from a `ui.sanctuary.tab.*` string ID (EN + VI) with `TabContainer.set_tab_title`, refreshed on language change, and add a check in `i18n_test.gd`.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-27); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `game/scenes/ui/sanctuary_screen.tscn` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 343 --json state,title` and `gh api repos/{owner}/{repo}/issues/343/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/343-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/343-p6-bug-343 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 343 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
7. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-BUG-343] …" --body "Closes #343 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0343.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | With VI selected, every Sanctuary tab title is Vietnamese (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | `validate_strings.py` passes | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- **Tests/measurements named by the AC:** With VI selected, every Sanctuary tab title is Vietnamese (test)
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

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `fix/343-sanctuary-tab-localization`
- **PR:** [#352](https://github.com/TronkIshere/Luna-Dust/pull/352)
- **Last verified commit:** `c9fe6aea6d93b07ee119f029917aa30647dd6993` (master).
- **Merged commit:** `c9fe6aea6d93b07ee119f029917aa30647dd6993`, squash of #352 on 2026-11-27 at 19:12:51 ICT.
- **Work completed:** Reconciled the existing PR with master, refreshed A–L from GitHub and reviewed the four built-in tabs and the separate online Town localization path.
- **Files changed:** Sanctuary tab presentation, EN/VI tables and text fit boxes, Godot i18n regression, issue context and index.
- **Tests run and results:** The online `check --issue 343` passed on the reconciled head and master with zero errors or warnings. `python -u scripts/ci/validate_local.py` passed 12/12 on PR head `6e741bcd355238d77211357323468864cc444f7f` in 264.4 s and 12/12 on the squash commit in 263.2 s, including three staged online expeditions and both exports. The [PR review and pre-merge checklist](https://github.com/TronkIshere/Luna-Dust/pull/352#issuecomment-7217971805) records the focused string and Godot checks.
- **AC status:** 2/2 verified. The i18n regression covers all four built-in tabs in Vietnamese, a live EN–VI–EN switch, selection stability and text fit. String validation passed.
- **Final interfaces and contracts:** Four `ui.sanctuary.tab.*` UI IDs. Existing scene node names and Town localization retained.
- **Known limitations:** Hosted CI is deferred by repository policy. See the validation and review evidence in the PR.
- **Blockers:** None.
- **Decisions made:** Preserve the existing implementation and wording. Nguyễn Hữu Trọng's directive of 2026-11-27 18:33–18:45 ICT authorized the P6 delegated review and squash merge when this issue's checks pass. [Authority record](../phases/P6_CANTO_I_PRODUCTION.md#111-owner-update-on-2026-11-27-18331845-ict)
- **Downstream implications:** No native downstream issues. The change is limited to tab presentation.
- **Next exact action:** Close #343 with the squash commit and master validation receipt.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Reconciled the draft with master, refreshed the execution context and ran the targeted checks. |
| 2026-11-27 | Completed exact-head review and validation, squash-merged #352 and verified the resulting master. |
