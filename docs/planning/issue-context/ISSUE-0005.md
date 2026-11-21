<!-- issue-context
issue: 5
key: P0-ENV-03
schema: 1
generated: 2026-11-21
-->
# Issue #5 — P0-ENV-03: execution context

> Execution and handoff packet for [#5](https://github.com/TronkIshere/Luna-Dust/issues/5). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 5 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) |
| Title | [P0-ENV-03] Validation skeleton — local-first (issue-context, docs link check, Java and Godot placeholder builds); hosted CI deferred |
| Key | `P0-ENV-03` |
| Phase | P0 — Alignment and Environment ([plan](../phases/P0_ALIGNMENT_AND_ENVIRONMENT.md)) |
| Workstream | Infrastructure and tooling |
| Type | implementation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-21 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** PHASE_BREAKDOWN P0 exit originally required CI on every push. **Scope change (Project Owner decision, 2026-11-21):** validation is **local-first**. Hosted GitHub Actions CI is deferred and not in use (the account cannot run Actions jobs, and the owner chose not to enable them). The same checks are required, run locally with one command.
- **Expected result:** A minimal local validation command that later phases extend, documented as the repository's required check.
- **Contribution to the phase:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- **Feeds:** [#7](ISSUE-0007.md) `P0-GATE-01` (integration/acceptance checkpoint).

**Included**

- `python scripts/ci/validate_local.py`: one command that runs every step and fails if any step fails
- Markdown link check (relative links and anchors) for README.md, docs/ and .github/
- Placeholder steps that build an empty Godot project export and an empty Java project (no gameplay code)
- A step running the offline issue-context check: `python scripts/planning/issue_context.py check --offline`
- `.github/workflows/ci.yml` kept for manual runs only (`workflow_dispatch`); it is not a required check

**Excluded**

- Production pipelines, deployment, secrets
- Enabling hosted GitHub Actions CI (deferred by Project Owner decision, 2026-11-21)
- Framework-specific build configuration (ADR-08 decides later)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P0:** Start P1 with known capacity (OQ-32), a published planning baseline, conventions, working environments and CI. Only blocker before P1: OQ-32 (#1).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)
- [docs/planning/execution/GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md) — §5.2

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #3 `P0-ENV-01` Repository conventions — contribution guide, issue/PR templates, reference-licence policy | Hard dependency | Establish the minimal conventions every later issue relies on (docs/planning/execution/GITHUB_WORKFLOW.md defines the workflow). | [ISSUE-0003.md](ISSUE-0003.md) | CLOSED |

#### #3 `P0-ENV-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** CONTRIBUTING.md; .github/ISSUE_TEMPLATE/*.md; .github/pull_request_template.md; docs/planning/execution/GITHUB_WORKFLOW.md updated with any agreed changes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #3 is CLOSED with accepted evidence; [ISSUE-0003.md](ISSUE-0003.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-21); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `.github/`
- **Paths named by the issue:**
  - `.github/workflows/ci.yml` — EXISTS
  - `docs/planning/execution/GITHUB_WORKFLOW.md` — EXISTS
  - `scripts/ci/check_links.py` — EXISTS
  - `scripts/ci/validate_local.py` — EXISTS
  - `scripts/planning/issue_context.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-08 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | OPEN | Downstream (decided later): do not anticipate it |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 5 --json state,title` and `gh api repos/{owner}/{repo}/issues/5/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/5-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/5-p0-env-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Implement only the **Included** scope: conventions, environment or CI scaffolding with no gameplay, backend or Solana logic (P0 plan §2).
7. Verify every AC exactly as worded and attach the evidence named in §I.
8. Workflow file: `.github/workflows/ci.yml`. Jobs: Markdown link check, placeholder Godot export, placeholder Java build, and `python scripts/planning/issue_context.py check --offline` (works without a GitHub token).
9. Demonstrate the failures once (broken link; a removed context section) on a throwaway branch and link both runs.
10. Issue guidance: Keep jobs fast. The placeholder projects are scaffolding only and contain no game logic.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 5 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P0-ENV-03] …" --body "Closes #5 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/execution/GITHUB_WORKFLOW.md`.
- **Create / deliver:** scripts/ci/validate_local.py (with tests) and scripts/ci/check_links.py (with tests); Minimal empty Godot project and empty Java project used by the validation; .github/workflows/ci.yml (manual-only) (paths: `.github/workflows/ci.yml`, `scripts/ci/check_links.py`, `scripts/ci/validate_local.py`)
- **Modify (documentation):** docs/planning/execution/GITHUB_WORKFLOW.md (§5.2 validation section).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0005.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | `python scripts/ci/validate_local.py` runs the issue-context check, the link-checker tests, the docs link check, the Java placeholder build and the Godot placeholder export; it reports a missing tool as FAIL (never skipped); and it is documented in GITHUB_WORKFLOW.md §5.2 | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Introducing a broken docs link makes the local validation fail (demonstrated once) | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 3 | Local validation duration is recorded | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 4 | Automated tests for the new behaviour pass locally (output linked) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | A failing placeholder build fails the local validation with a readable log (demonstrated once) | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 6 | Local validation runs the offline issue-context check, and removing a required section from a context document fails it (demonstrated once) | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 7 | Hosted CI is recorded as deferred by Project Owner decision, and no document reports a hosted CI run as passing | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No product tests in P0 (P0 plan §7): verification is the evidence named in §I (checklists, demonstrations, CI runs).
- **Tests/measurements named by the AC:** `python scripts/ci/validate_local.py` runs the issue-context check, the link-checker tests, the docs link check, the Java placeholder build and the Godot placeholder export; it reports a missing tool as FAIL (never skipped); and it is documented in GITHUB_WORKFLOW.md §5.2 · Automated tests for the new behaviour pass locally (output linked) · Hosted CI is recorded as deferred by Project Owner decision, and no document reports a hosted CI run as passing
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#3](ISSUE-0003.md) `P0-ENV-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#4](ISSUE-0004.md) `P0-ENV-02`
- **Integration point:** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Downstream consumers (wait for this issue):** [#7](ISSUE-0007.md) `P0-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/execution/GITHUB_WORKFLOW.md (§5.2 validation section)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0005.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Status detail:** scope changed to **local-first validation** (Project Owner decision, 2026-11-21, [record](https://github.com/TronkIshere/Luna-Dust/issues/5#issuecomment-7058931544)). Hosted GitHub Actions CI is deferred and has never run a job on this repository; no hosted result is claimed. All 7 revised AC have local evidence. The Godot export is **BLOCKED** (Godot is not installed on AM-1) under the §5.2 Godot export deferral. Review is the AI-assisted P0-closure review (§5.1).
- **Started:** 2026-11-21. Hard prerequisite #3 closed (`0ceb21c`).
- **Branch:** `feature/5-p0-env-03`
- **PR:** [#153](https://github.com/TronkIshere/Luna-Dust/pull/153) (`Refs #5`)
- **Last verified commit:** `f2ee4d6` (`origin/master` at branch time)
- **Merged commit:** —
- **Work completed:**
  - `scripts/ci/validate_local.py`: runs the 5 steps, never skips, prints the commit, PASS/FAIL per step and the durations, exits 1 on any failure. 4 unit tests in `scripts/ci/test_validate_local.py`.
  - `scripts/ci/check_links.py` with 5 unit tests.
  - Java placeholder (byte-identical to PR #147); Godot SHA-512 pins. **Deviation (scope moved):** the Godot placeholder project (`project.godot`, `export_presets.cfg`) was removed from this PR and is delivered by #4 (PR #147). Reason: the §5.2 deferral forbids merging Godot project files without a real Godot run, and Godot is not installed on AM-1. Until #147 merges, the Godot step cannot pass; it is BLOCKED under `--defer-godot`.
  - `.github/workflows/ci.yml` switched to manual-only (`workflow_dispatch`).
  - The scope change propagated to GITHUB_WORKFLOW §3.1 ("In review"), §3.2, §5, §5.2 (rewritten), §6.3 and §6.4; PROJECT_CONTEXT rule 8; the P0 plan exit criteria, §6, §7, §9 and §10; and the PHASE_BREAKDOWN P0 exit. Issue #5 (title, scope, AC) and #7 AC 3 updated on GitHub; context docs 5 and 7 refreshed.
  - Godot export deferral (Project Owner instruction, 2026-11-21): `validate_local.py --defer-godot` reports a missing Godot as BLOCKED, never PASS, and exits 0 only if no other step fails. Without the flag, a missing Godot is still FAIL (AC 1). The rule is in GITHUB_WORKFLOW §5.2: it expires when Godot is installed on AM-1 and never covers #7. The P0-closure AI-assisted review arrangement is in §5.1, §6.1 and §6.3.
  - Bytecode files committed by mistake in `2a1473e` were removed; `scripts/ci/.gitignore` added.
- **Files changed:** `.github/workflows/ci.yml`, `.gitignore`, `scripts/ci/*` (except bytecode), `scripts/env-check/HelloWorld.java`, `docs/planning/execution/{GITHUB_WORKFLOW,PROJECT_CONTEXT}.md`, `docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md`, `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/issue-context/{INDEX,ISSUE-0005,ISSUE-0007,ISSUE-0002}.md`.
- **Tests run and results:** `python scripts/ci/validate_local.py` on AM-1 → issue-context PASS, link-checker tests PASS (11 tests), docs link check PASS (0 broken), Java placeholder PASS (JDK 21.0.2), Godot placeholder export **FAIL** ("Godot 4.7.2 not found"), exit 1. With `--defer-godot`: the same four PASS, Godot **BLOCKED**, exit 0. The full output for the head commit is in PR #153. Online `issue_context.py check` on this branch → 0 errors.
- **AC status:**

| AC | Status | Evidence | Remaining action |
|---|---|---|---|
| 1. Command runs every step, a missing tool is FAIL not skipped, documented in §5.2 | PASS (pending review) | The run above: 5 steps; Godot is reported FAIL when missing. GITHUB_WORKFLOW §5.2. | — |
| 2. A broken docs link fails local validation | PASS (pending review) | Broken link in README.md → `BROKEN  README.md: missing file -> docs/does-not-exist.md`, docs link check FAIL (and issue-context FAIL), exit 1; after the revert the failure is gone | — |
| 3. Duration recorded | PASS (pending review) | Per step and total (2.7 s) above. The Godot step's real duration will be known once it can run | — |
| 4. Automated tests pass locally | PASS (pending review) | `python -m unittest discover -s scripts/ci -p "test_*.py"` → Ran 11 tests, OK | — |
| 5. A failing placeholder build fails readably | PASS (pending review) | `HelloWorld.java:4: error: cannot find symbol … method printn(String)`, Java placeholder build FAIL, exit 1; after the revert, PASS | — |
| 6. Offline context check runs; a removed section fails it | PASS (pending review) | `ERROR ISSUE-0005.md: missing section "## J. Test and validation strategy"`, issue-context FAIL, exit 1; after the revert, PASS | — |
| 7. Hosted CI recorded as deferred; nothing reports it as passing | PASS (pending review) | §5.2, P0 plan, PHASE_BREAKDOWN, PROJECT_CONTEXT, #5 and #7. The only hosted run ([44877187652](https://github.com/TronkIshere/Luna-Dust/actions/runs/44877187652)) started no job and is not cited as evidence | — |

- **Final interfaces and contracts:** the required check is `python scripts/ci/validate_local.py` (GITHUB_WORKFLOW §5.2); `--defer-godot` applies only under the §5.2 Godot export deferral. Godot is found via `GODOT` or `PATH`; the 4.7.2 export templates are required.
- **Known limitations / remaining work:** the Godot export step has never passed anywhere. It needs Godot 4.7.2 and its export templates on AM-1 (#4). A full passing run on `master` is #7 AC 3 evidence, not part of #5. The Java step does not enforce the Temurin 25 pin; #4 verifies the pin.
- **Blockers:** none for #5. The Godot export has never passed (BLOCKED, deferred); a full pass is #7 AC 3 evidence.
- **Decisions made during execution:** none by Claude. Project Owner decisions recorded: local-first validation, hosted CI deferred (2026-11-21); D10 (Godot export required); the Godot export deferral and the AI-assisted P0-closure review (instruction of 2026-11-21).
- **Downstream implications:** #7 AC 3 is now local validation on `master` (AM-1). #4 must also install the Godot 4.7.2 export templates for that run. Every PR links a local validation run (§5, §6.3).
- **Next exact action:** AI-assisted review and merge of #153 (§5.1). After the merge: run `validate_local.py --defer-godot` on `master`, record the merged SHA and DONE, and close #5.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; GITHUB_WORKFLOW §5.2; `scripts/ci/validate_local.py`

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | Implemented the CI skeleton; local demonstrations of AC 2/5/6. Actions blocked by account billing. |
| 2026-11-21 | Scope change to local-first (Project Owner). `validate_local.py`; hosted CI made manual-only; AC demonstrations re-run through the runner; docs, plans and #5/#7 issues updated. |
| 2026-11-21 | Godot export deferral (`--defer-godot`, BLOCKED status, 2 new tests) and the AI-assisted P0-closure review arrangement added to GITHUB_WORKFLOW (Project Owner instruction). |
