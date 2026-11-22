<!-- issue-context
issue: 9
key: P1-REF-01
schema: 1
generated: 2026-11-20
-->
# Issue #9 — P1-REF-01: execution context

> Execution and handoff packet for [#9](https://github.com/TronkIshere/Luna-Dust/issues/9). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 9 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) |
| Title | [P1-REF-01] Verify reference repositories — licence, activity, Godot/Java version, actual module paths |
| Key | `P1-REF-01` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Research references |
| Type | research |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Every reference in RESEARCH_AND_REFERENCE_PLAN §4 is marked EXISTS or NAMED. Licences, maintenance, versions and file paths are unverified.
- **Expected result:** Verify or replace every reference so research notes study real, permitted, relevant source code.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- For each reference, record the licence (from the repository LICENSE file), last commit date, engine/language version, the commit studied, and real module/file paths of interest
- Drop references that fail the §1 criteria and propose replacements
- Flag non-standard licences (e.g., Metaplex) for review

**Excluded**

- Writing the research notes themselves (P1-*-R* issues)
- Copying any code

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §4

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #7 `P0-GATE-01` P0 phase closure — alignment and environment ready for P1 | Phase gate | Verify every P0 exit criterion with evidence and mark P0 DONE in PHASE_STATUS.md. | [ISSUE-0007.md](ISSUE-0007.md) | OPEN |

#### #7 `P0-GATE-01`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Closure note in docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md with links to evidence
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #7 is CLOSED with accepted evidence; [ISSUE-0007.md](ISSUE-0007.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 9 --json state,title` and `gh api repos/{owner}/{repo}/issues/9/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/9-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/9-p1-ref-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue's format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.
7. Cite file paths and the commit SHA studied; separate "learn" from "do not copy".
8. Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.
9. Issue guidance: Read-only external research. No forks, PRs, or issues on external projects.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 9 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-REF-01] …" --body "Closes #9 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** RESEARCH_AND_REFERENCE_PLAN.md §4 updated: status VERIFIED/DROPPED per reference with verified facts
- **Modify (documentation):** docs/planning/RESEARCH_AND_REFERENCE_PLAN.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0009.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every reference listed in §4 is marked VERIFIED (with licence, last activity, version, commit) or DROPPED (with reason) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Each research area R-1…R-6 retains at least two VERIFIED references with concrete module/file paths | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Every copyleft or non-standard licence is explicitly marked study-only or needs-review | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Each verified fact records the date checked and the commit SHA studied, so it can be re-checked | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No automated tests. Verification = every claim cites a verified source file and commit.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#7](ISSUE-0007.md) `P0-GATE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#8](ISSUE-0008.md) `P1-PLN-01`
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#10](ISSUE-0010.md) `P1-GD-R1`, [#11](ISSUE-0011.md) `P1-GD-R2`, [#12](ISSUE-0012.md) `P1-GD-R3`, [#13](ISSUE-0013.md) `P1-BE-R4`, [#14](ISSUE-0014.md) `P1-SOL-R5`, [#15](ISSUE-0015.md) `P1-NAR-R6`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #7.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/RESEARCH_AND_REFERENCE_PLAN.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0009.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status detail:** every §4 reference verified on 2026-11-22 (read-only `gh api`). Reviewed in an [AI-assisted review (Claude)](https://github.com/TronkIshere/Luna-Dust/pull/156#issuecomment-7077707429) and squash-merged under the owner's P1 instruction ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7077580092)); it is not a GitHub approving review.
- **Started:** 2026-11-22
- **Branch:** `research/9-p1-ref-01` (kept after merge per GITHUB_WORKFLOW §6.4)
- **PR:** [#156](https://github.com/TronkIshere/Luna-Dust/pull/156) (`Closes #9`)
- **Last verified commit:** `63c7feb` (`origin/master` at branch time); rebased onto `453e02e` (#8 merge) before review, no conflicts
- **Merged commit:** the squash commit of PR #156, which contains this record. A commit cannot contain its own SHA, so the SHA is in the #9 closing comment.
- **Work completed:** verified all 36 reference rows (31 distinct sources) in [RESEARCH_AND_REFERENCE_PLAN.md §4](../RESEARCH_AND_REFERENCE_PLAN.md#4-research-areas-and-references): licence (LICENSE file / SPDX), last commit date, engine/language version from `project.godot`/`plugin.cfg`/`pom.xml`/Gradle, default-branch commit SHA, concrete file paths checked against the recursive tree. §2 rewritten with the VERIFIED/DROPPED/study-only/needs-review marks and the re-check method. Nothing dropped; no replacements needed. Non-GitHub doc references (Godot docs, Spring Boot/Security, Solana docs) pinned to their source repositories.
- **Files changed:** `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md` (§2, §4 only), this document (§M).
- **Tests run and results:** `python scripts/ci/validate_local.py` (strict, Godot included) and `python scripts/planning/issue_context.py check --issue 9`; 5/5 PASS (Godot 4.7.2 export included) and 0 errors / 0 warnings; full output in [PR #156](https://github.com/TronkIshere/Luna-Dust/pull/156).
- **AC status:** 4/4 verified by document inspection — AC1 every §4 row VERIFIED with licence, last activity, version, commit; AC2 R-1 6, R-2 8, R-3 4, R-4 7, R-5 9, R-6 2 VERIFIED, each with paths; AC3 study-only: Shattered Pixel Dungeon (GPL-3.0), Forge (GPL-3.0), Lichess lila (AGPL-3.0), solana-com docs repo (GPL-3.0); needs-review: Metaplex Core (Metaplex NFT Open Source License); AC4 §4 preamble + per-row commit SHA and date, §2 re-check commands.
- **Final interfaces and contracts:** the verified reference list is [RESEARCH_AND_REFERENCE_PLAN.md §4](../RESEARCH_AND_REFERENCE_PLAN.md#4-research-areas-and-references) (one table per area R-1…R-6; columns: repository @ commit (date), licence, version, status, paths of interest). Marks are defined in [§2](../RESEARCH_AND_REFERENCE_PLAN.md#2-verification-status-of-references). Research notes cite the commit listed there or record the newer one they studied.
- **Known limitations / remaining work:** paths are a starting set from the file tree; the code itself was not read (that is #10–#15). Weak references kept with caveats: HopeMetal demo (inactive since 2025-06), SelinaDev tutorial (Godot 4.2, inactive since 2024-10), XMage (Java 8 target), solanaj (last commit 2026-02), Dialogic (2.0 alpha), Agave `master` is a pre-release (use a stable release for E-15). Flyway: use only the Apache-2.0 open-source edition. Anchor now resolves to `otter-sec/anchor`.
- **Blockers:** none
- **Decisions made during execution:** none (no ADR or owner decision touched). Licence marks follow §1 policy.
- **Downstream implications:** #10 `P1-GD-R1` (R-1), #11 `P1-GD-R2` (R-2), #12 `P1-GD-R3` (R-3), #13 `P1-BE-R4` (R-4), #14 `P1-SOL-R5` (R-5), #15 `P1-NAR-R6` (R-6) may proceed once #9 is closed: use only §4 VERIFIED rows; never copy study-only code; no reuse of Metaplex code until its licence is reviewed. #14: Sava needs Java 25 and GitHub Packages credentials to build.
- **Next exact action:** none for #9. Downstream #10–#15 start from §4.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; RESEARCH_AND_REFERENCE_PLAN.md §1–§4

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branched `research/9-p1-ref-01` from `63c7feb`; verified every §4 reference via read-only `gh api`; updated §2/§4; strict local validation; PR #156 reviewed (AI-assisted) and squash-merged; #9 closed; #10–#15 notified. |
