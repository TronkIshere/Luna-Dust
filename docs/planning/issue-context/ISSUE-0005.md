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

- **Status:** BLOCKED
- **Status detail:** the CI skeleton is implemented and pushed. GitHub Actions does not start any job on this account: "The job was not started because recent account payments have failed or your spending limit needs to be increased" ([run](https://github.com/TronkIshere/Luna-Dust/actions/runs/44877187652)). AC 1, 3 and 4 need a real CI run. AC 2, 5 and 6 have local failure demonstrations.
- **Started:** 2026-11-21. Hard prerequisite #3 closed (`0ceb21c`, §M DONE on master `f2ee4d6`).
- **Branch:** `feature/5-p0-env-03`
- **PR:** #153 (draft, `Refs #5`)
- **Last verified commit:** `f2ee4d6` (`origin/master` at branch time)
- **Merged commit:** —
- **Work completed:**
  - `.github/workflows/ci.yml`: 4 jobs (issue-context check, docs link check, Java placeholder build, Godot placeholder export with SHA-512-verified and cached Godot 4.7.2 and export templates). Push and pull_request triggers, `permissions: contents: read`, actions pinned to SHAs.
  - `scripts/ci/check_links.py` with 5 unit tests (`scripts/ci/test_check_links.py`).
  - Placeholder projects: `scripts/env-check/HelloWorld.java`, `scripts/env-check/godot-empty/project.godot` and `.gitignore`, all byte-identical to PR #147, plus a new `export_presets.cfg` (Linux preset).
  - GITHUB_WORKFLOW §5.2, the CI section.
- **Files changed:** `.github/workflows/ci.yml`, `.gitignore`, `scripts/ci/{check_links.py,test_check_links.py,godot-4.7.2.sha512}`, `scripts/env-check/HelloWorld.java`, `scripts/env-check/godot-empty/{project.godot,export_presets.cfg}`, `docs/planning/execution/GITHUB_WORKFLOW.md` (§5.2), this §M.
- **Tests run and results:** local only (CI blocked by billing): link-check unit tests 5/5 OK; `check_links.py` 4090 links, 0 broken; `issue_context.py check --offline` 0 errors; `javac` and `java` on HelloWorld with JDK 21.0.2 → `Hello, Luna Dust (Java 21.0.2)`. The Godot export has not run anywhere yet.
- **AC status:**

| AC | Status | Evidence | Remaining action |
|---|---|---|---|
| 1. A push triggers CI; green run linked | BLOCKED | A push did trigger [run 44877187652](https://github.com/TronkIshere/Luna-Dust/actions/runs/44877187652), but no job started (billing) | Owner fixes billing, then a re-run |
| 2. A broken docs link fails the link-check job | PASS (local; pending review) | Local: one broken link in README.md → `BROKEN  README.md: missing file -> docs/does-not-exist.md`, exit 1; after the revert, exit 0 | Optionally repeat in CI |
| 3. CI duration recorded | BLOCKED | No completed run | Record from the first green run |
| 4. Automated tests pass in CI | BLOCKED | 5/5 locally | First green run |
| 5. A failing placeholder build fails readably | PASS (local; pending review) | Local: `System.out.printn` → `HelloWorld.java:4: error: cannot find symbol … symbol: method printn(String)`, exit 1; after the revert, exit 0 | Optionally repeat in CI |
| 6. Offline issue-context check runs in CI; removing a section fails it | PARTLY | Local: renaming `## J. …` in ISSUE-0005.md → `ERROR ISSUE-0005.md: missing section "## J. Test and validation strategy"`, exit 1; after the revert, 0 errors. The CI-run half is blocked | First green run |

- **Final interfaces and contracts:** CI job names as in GITHUB_WORKFLOW §5.2. The Godot version is pinned in `GODOT_VERSION` and `scripts/ci/godot-4.7.2.sha512`.
- **Known limitations / remaining work:** the Godot export job is untested until Actions runs. The preset format follows Godot 4.x conventions; fix it from the first run's log if needed.
- **Blockers:** **owner, GitHub billing.** Actions jobs are refused because recent payments failed or the spending limit is too low (Settings → Billing and plans).
- **Decisions made during execution:** none by Claude. The Project Owner decided D10 (Godot export required, Actions minutes accepted).
- **Downstream implications:** #7 AC 3 (CI green on master) needs this PR merged and a green run on master. #4 / PR #147 adds the same placeholder files byte for byte, so it will not conflict.
- **Next exact action:** the owner fixes Actions billing. Then re-run [run 44877187652](https://github.com/TronkIshere/Luna-Dust/actions/runs/44877187652) or push, fix anything the Godot job reports, record the duration, and mark the PR ready.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; GITHUB_WORKFLOW §5.2; `.github/workflows/ci.yml`

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-21 | Implemented the CI skeleton; local demonstrations of AC 2/5/6. Actions blocked by account billing. |
