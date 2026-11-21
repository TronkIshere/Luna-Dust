<!-- issue-context
issue: 2
key: P0-DOC-01
schema: 1
generated: 2026-11-20
-->
# Issue #2 — P0-DOC-01: execution context

> Execution and handoff packet for [#2](https://github.com/TronkIshere/Luna-Dust/issues/2). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 2 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) |
| Title | [P0-DOC-01] Publish the planning baseline to the repository (commit docs/ and README) |
| Key | `P0-DOC-01` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Documentation |
| Type | documentation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** All planning documents (docs/, README.md) exist only in a local working tree and are not committed. Issues reference these paths, but they do not resolve on GitHub until the baseline is committed and pushed.
- **Expected result:** With owner authorization, commit and push the documentation baseline so every issue's referenced document is readable by the team.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).

**Included**

- Review the git diff of README.md and docs/ (including docs/archive/v1)
- Commit on a docs/ branch, open a PR, and merge to master after review
- Include docs/planning/issue-context/ (per-issue execution context documents) and scripts/planning/ (context validation tooling) in the baseline

**Excluded**

- Any content change to the documents beyond fixing broken links found during review

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/*.md` — PLANNED (not yet created)
  - `docs/archive/v1` — EXISTS
  - `docs/planning/**` — PLANNED (not yet created)
  - `docs/planning/issue-context` — EXISTS
  - `scripts/planning` — EXISTS
  - `scripts/planning/issue_context.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 2 --json state,title` and `gh api repos/{owner}/{repo}/issues/2/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/2-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/2-p0-doc-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Edit only the documents named in Deliverables. Keep links relative and run the link/planning checks before the PR.
7. Requires the owner's explicit authorization to commit and push. Before committing, run `git status` and confirm that only README.md, docs/** and scripts/planning/** are included and no unrelated user work is staged.
8. Ask the owner whether docs/archive/v1 is kept or removed (it is non-authoritative). After merging, run `python scripts/planning/issue_context.py check` on master and attach the output.
9. Issue guidance: Branch: docs/<issue-number>-planning-baseline
10. Issue guidance: Decide with the owner whether docs/archive/v1 is kept in the repository or removed (it is non-authoritative)
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 2 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-DOC-01] …" --body "Closes #2 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Merged PR containing README.md, docs/ and scripts/planning/ (paths: `scripts/planning`)
- **Modify (documentation):** README.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0002.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The owner has explicitly authorized committing the planning baseline | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | master contains README.md, docs/*.md, docs/planning/** (including issue-context/), scripts/planning/ and the archive decision is applied | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | Every relative link in README.md and docs/ resolves on GitHub (link-check output attached) | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |
| 4 | A spot check of 5 issues shows their referenced docs paths open on GitHub | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |
| 5 | Document changes reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |
| 6 | `python scripts/planning/issue_context.py check` reports 0 errors on master after the merge (output attached) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |

## J. Test and validation strategy

- Markdown link check (CI from #5; planning docs: `python scripts/planning/issue_context.py check --offline`).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** [#1](ISSUE-0001.md) `P0-DEC-01`, [#3](ISSUE-0003.md) `P0-ENV-01`, [#4](ISSUE-0004.md) `P0-ENV-02`, [#5](ISSUE-0005.md) `P0-ENV-03`
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: README.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0002.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN PROGRESS
- **Status detail:** all owner decisions for AC 1, 2 and 5 are recorded ([owner comment, 2026-11-21](https://github.com/TronkIshere/Luna-Dust/issues/2#issuecomment-7049403358)). Evidence for AC 3, 4 and 6 is collected. Remaining: the owner's own review of PR #150 under GITHUB_WORKFLOW §5.1 (solo-review exception while no independent qualified reviewer is available), and a separate merge authorization. After the merge: re-run AC 6 on `master`, then record the post-merge state in the #7 gate PR #148 (consolidation decision, 2026-11-21).
- **Started:** 2026-11-21. P0 approval: [owner record on #7](https://github.com/TronkIshere/Luna-Dust/issues/7#issuecomment-7049041263).
- **Branch:** `docs/2-p0-doc-01` (GITHUB_WORKFLOW.md §4.1). Issue guidance suggests `docs/<issue-number>-planning-baseline`; this branch follows the context-document convention instead.
- **PR:** [#150](https://github.com/TronkIshere/Luna-Dust/pull/150) (draft, `Refs #2`)
- **Last verified commit:** `08582e5` (`origin/master` at branch time; the published baseline).
- **Merged commit:** —
- **Work completed:** evidence collection only. The baseline itself reached `master` as the direct push `08582e5` (2026-11-20), not through a PR.
- **Files changed:** `README.md` (archive paragraph only); this §M.
- **Tests run and results** (all against `08582e5`, 2026-11-21):
  - `python scripts/planning/issue_context.py check` (online) → `context documents: 144 · checked: 144 · GitHub: 144 issues fetched · errors: 0 · warnings: 0`, exit 0. Its built-in relative-link check covers README.md and docs/**.
  - Session link checker (not committed; relative file links plus GitHub heading-anchor slugs, code spans and fences excluded) over README.md + docs/**/*.md → `files scanned: 191 · relative links: 4049 · broken files: 0 · broken anchors: 0`. Self-tested first on a fixture with one planted broken file link and one broken anchor: both reported.
  - GitHub spot check, `gh api repos/TronkIshere/Luna-Dust/contents/<path>?ref=08582e5`, up to 4 docs/scripts paths from each of 5 issue bodies:
    - #1 `P0-DEC-01`: OPEN_QUESTIONS_AND_DECISIONS.md, planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, planning/PHASE_BREAKDOWN.md, planning/execution/CLAUDE_SESSION_STARTUP.md → all `file`
    - #9 `P1-REF-01`: planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, planning/RESEARCH_AND_REFERENCE_PLAN.md, planning/execution/CLAUDE_SESSION_STARTUP.md, planning/execution/GITHUB_WORKFLOW.md → all `file`
    - #30 `P1-ADR-01`: OPEN_QUESTIONS_AND_DECISIONS.md, TECHNICAL_ARCHITECTURE.md, planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, planning/execution/CLAUDE_SESSION_STARTUP.md → all `file`
    - #82: planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, planning/execution/CLAUDE_SESSION_STARTUP.md, planning/execution/GITHUB_WORKFLOW.md → `file`. `docs/DEVELOPMENT_ENVIRONMENT.md` → 404, expected: it is a planned deliverable of #4 (PR #147), listed under #82's "Documentation updated", not a baseline document.
    - #144 `P9-GATE-01`: planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, planning/PHASE_STATUS.md, planning/execution/CLAUDE_SESSION_STARTUP.md, planning/execution/GITHUB_WORKFLOW.md → all `file`
- **AC status:** 0/6 verified by a reviewer.
  - AC 3 (links resolve): evidence ready (both link checks above, 0 broken). The verification method also asks for a GitHub page link or screenshot, which the reviewer supplies.
  - AC 4 (5-issue spot check): evidence ready (API results above). Same screenshot note.
  - AC 6 (`issue_context.py check` 0 errors on master): evidence ready (online run above on `08582e5`).
  - AC 2 (master contents): README.md, docs/*.md, docs/planning/** (incl. issue-context/) and scripts/planning/ are present on `08582e5`.
    - Archive decision (owner, 2026-11-21): **keep** docs/archive/v1, clearly marked as historical and not the current source of truth.
    - Applied on this branch: the README.md paragraph says archived, historical, non-authoritative and not to be deleted. The old "feel free to delete them" is removed. docs/archive/v1/README.md already opens with an `ARCHIVED — superseded on 2026-11-20 … Non-authoritative` banner, so it is unchanged (docs/archive/** is out of scope).
    - AC 2 is met on `master` only after this branch merges. Owner decision link: [owner comment](https://github.com/TronkIshere/Luna-Dust/issues/2#issuecomment-7049403358), item 3.
  - AC 1 (authorization): evidence ready. The owner's dated, retroactive authorization of publishing `08582e5` is in the [owner comment](https://github.com/TronkIshere/Luna-Dust/issues/2#issuecomment-7049403358), item 1.
  - AC 5 (reviewed and merged via PR): `08582e5` was not merged through a PR. The owner explicitly accepted this as a historical deviation under the GITHUB_WORKFLOW §5 planning-baseline exception, linked to the AC 1 authorization ([owner comment](https://github.com/TronkIshere/Luna-Dust/issues/2#issuecomment-7049403358), item 2). The exception does not cover later baseline changes, and this branch's own changes go through a PR under §5.1. The reviewer judges whether the recorded deviation satisfies AC 5.
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** AC 3/4 screenshots, if the reviewer wants them. Re-run AC 6 on master if `master` moves before acceptance.
- **Blockers:** no owner decision is outstanding for #2. Still needed:
  - the owner's own review under GITHUB_WORKFLOW §5.1 (PR #152, not yet merged). No independent qualified reviewer is available.
  - a separate merge authorization.
- **Decisions made during execution:** the owner's decisions of 2026-11-21, posted word for word as the [owner comment on #2](https://github.com/TronkIshere/Luna-Dust/issues/2#issuecomment-7049403358): (1) retroactive authorization of `08582e5`; (2) the direct push accepted as a historical deviation under GITHUB_WORKFLOW §5, not applying to later changes; (3) keep docs/archive/v1 as historical material. Claude inferred no decision.
- **Downstream implications:** #7 `P0-GATE-01` AC 1 needs this issue accepted. C-13 is present on `08582e5` (docs/OPEN_QUESTIONS_AND_DECISIONS.md §0, §1).
- **Next exact action:** the Project Owner reviews PR #150, posts their own solo-review exception comment, and authorizes the merge, after #152 merges. Then run `python scripts/planning/issue_context.py check` on `master` for AC 6. The merged SHA, the AC 6 output and `DONE` are recorded in the #7 gate PR #148 (consolidation decision, 2026-11-21). Close #2 once every AC has evidence.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | Branch `docs/2-p0-doc-01` from `08582e5`. Collected AC 3/4/6 evidence (0 broken links/anchors, 5-issue spot check, online check 0 errors). AC 1/2/5 left for the owner. No PR opened yet. |
| 2026-11-21 | Recorded and applied the owner's archive decision (keep docs/archive/v1 as historical) in README.md. Prepared the AC 1/AC 5 wording for the owner to confirm, not recorded. Branch not pushed. |
| 2026-11-21 | Posted the owner's confirmed AC 1/2/5 decisions word for word on #2 ([comment](https://github.com/TronkIshere/Luna-Dust/issues/2#issuecomment-7049403358)) and linked them in §M. Branch not pushed. |
