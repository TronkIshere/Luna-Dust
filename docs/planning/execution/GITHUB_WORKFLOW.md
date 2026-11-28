# GitHub Workflow — Issues, Branches, PRs, Integration and Merging

> Applies to every issue in the Luna Dust backlog ([PHASE_ISSUE_INDEX.md](PHASE_ISSUE_INDEX.md), context documents in [issue-context/](../issue-context/INDEX.md)). [CONTRIBUTING.md](../../../CONTRIBUTING.md) (summary and reference-licence policy), the issue templates in [.github/ISSUE_TEMPLATE/](../../../.github/ISSUE_TEMPLATE/) (task, experiment, decision, integration) and the [pull request template](../../../.github/pull_request_template.md) were created by [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) `P0-ENV-01`; they summarise this document and must stay consistent with it. A change to the workflow is made here first, then mirrored there in the same PR. This file is the single source of the workflow. Revised 2026-11-20 by the execution-readiness audit ([EXECUTION_READINESS_AUDIT.md](EXECUTION_READINESS_AUDIT.md)).

## 1. Repository baseline (re-verified 2026-11-20)

| Item | State |
|------|-------|
| Repository | `TronkIshere/Luna-Dust` (private). Default and only branch `master`. One commit (`6f23779`). |
| Issues | #1–#144, all open, none assigned. No PRs. |
| Labels | GitHub defaults, `phase:P0…P9`, `type:*`, and `documentation` reused |
| Milestones | One per phase (P0–P9) |
| Branch protection and rulesets | **Not available** on the current plan for private repositories. Both APIs return HTTP 403 ("Upgrade to GitHub Pro or make this repository public"). Every merge rule below is therefore a **process rule**, enforced by the checklist in §6 and not by GitHub. |
| Merge settings | Squash, merge commit and rebase are all enabled. Automatic branch deletion is **off**. Not changed (no authorization). §6 states the process instead. |
| GitHub Projects | Not inspected: the CLI token lacks the `read:project` scope. No project was created. |
| Issue dependencies | Native "blocked by" relationships (REST issue-dependencies API, also GraphQL `blockedBy`) |
| CI | None yet ([#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03`) |

## 2. Labels and milestones

- One **milestone per phase**: `P0 — Alignment and Environment` … `P9 — Solana Simulated Integration Module`.
- Exactly one `phase:P0` … `phase:P9` label per issue.
- Exactly one type label per issue:
  - `type:research`, `type:experiment`, `type:architecture` (ADR), `type:decision` (owner-only)
  - `type:implementation`, `type:integration`, `type:testing`, `type:content` (team-authored production), `documentation`
  - `type:gate` (phase closure / entry checks), `type:release`
- No status labels. **Readiness is derived from dependencies:** an issue is ready when every "blocked by" issue is closed and accepted.
- Assignees are added only once people and availability are confirmed ([#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01`).

## 3. Issue lifecycle and the six kinds of "done"

### 3.1 Issue states

1. **Not ready:** at least one hard, decision, integration or gate prerequisite is open.
2. **Ready:**
   - all native prerequisites are closed **and accepted**;
   - their context documents' §M show `DONE` with a merged commit;
   - the phase entry criteria are met.
   Soft prerequisites may still be open.
3. **In progress:** a branch exists, and context §M shows `IN PROGRESS` with the branch.
4. **In review:** PR open, local validation passing (§5.2, output linked), AC evidence attached, §M `IN REVIEW`.
5. **Done:** PR merged, every AC and DoD item checked with evidence, §M `DONE` (final interfaces, downstream implications), and downstream issues notified.

### 3.2 Six different completions (never conflate them)

| Completion | Means | Evidence | Who confirms |
|-----------|-------|----------|--------------|
| **Code complete** | The implementer believes the scope is built | Branch commits, local test output | Implementer. **Not sufficient for anything below.** |
| **PR approved** | A reviewer accepts the change | ≥ 1 approving review by someone other than the author, or a documented solo-review exception (§5.1) | Reviewer, or the owner under §5.1 |
| **Merge complete** | The change is on `master` | Merge commit/squash SHA, local validation (§5.2) passing on `master` after the merge | Merger (§6) |
| **Issue complete** | AC and DoD met with evidence. §M final. | AC/DoD checked with links. Issue closed. | Issue owner + reviewer |
| **Integration complete** | Upstream issues work **together** | The integration issue's combined AC pass on the integrated build | Integration owner role |
| **Phase gate complete** | Phase exit criteria are met | The gate issue with an evidence link per criterion, and PHASE_STATUS.md updated | Gate reviewer. Owner for G1/G2. |

"It works locally" is none of these. An upstream issue is not *feature complete* until its integration issue is done. A phase is not complete because its issues are closed.

Closing an issue without its evidence is not allowed. Reopen it if evidence turns out to be missing.

## 4. Branches

### 4.1 Naming (deterministic, so sessions can find the branch)

`<prefix>/<issue-number>-<issue-key-lowercase>[-<optional-short-words>]`

| Issue type | Prefix | Example |
|-----------|--------|---------|
| implementation, testing, content | `feature/` | `feature/45-p2-rl-01` |
| bug fix found after an issue closed | `fix/` | `fix/152-settlement-retry` (a new issue number) |
| research, experiment | `research/` | `research/22-p1-rb-e07` |
| integration | `integration/` | `integration/52-p2-int-01` |
| documentation, architecture, decision, gate, release | `docs/` | `docs/30-p1-adr-01` |

The planned branch name is printed in each context document's §M. Find an existing branch with `git branch -a --list "*/<N>-*"`.

### 4.2 Rules

- **One issue per branch, one branch per issue.** Independent issues never share a branch. Out-of-scope discoveries become new issues.
- **Base:** always `origin/master` at the time the branch is created. Record that SHA in §M as "Last verified commit". The only exception is an integration issue that explicitly names another base. Feature branches are never based on another unmerged feature branch.
- Create a branch **only when work starts** and the issue is Ready. No branches are pre-created for planned issues.
- **Dependent work starts only after its prerequisite is merged and verified.** "Its PR is approved" or "it's almost done" is not enough.
- Keep branches short-lived. Rebase or merge `master` into the branch when `master` moves. Resolve conflicts on the branch, never on `master`.

## 5. Pull requests

- **Title:** `[<KEY>] <summary>`, e.g., `[P2-RL-01] Deterministic rules foundation`.
- **Body:**
  - `Closes #<number>`;
  - AC evidence (one line per AC with a link);
  - tests run (commands + CI link);
  - documents updated;
  - contract change notes, if any;
  - confirmation that context §M was updated.
- **Required before merge:**
  - Local validation passes (§5.2): `python scripts/ci/validate_local.py` on the PR's latest commit, with the full output linked in the PR. Hosted CI (GitHub Actions) is **not in use** (Project Owner decision, 2026-11-21, [#5](https://github.com/TronkIshere/Luna-Dust/issues/5)); never report it as run or green.
  - Review under §5.1: ≥ 1 approving review by someone other than the author, or a documented solo-review exception when no independent qualified reviewer is available.
  - Contract tests green on both sides when `contracts/` or content schemas change.
  - For option-B architectures, conformance tests green.
  - Context document §M updated (status `IN REVIEW`, then `DONE` with the merged commit right after the merge).
- **No direct pushes** to `master` for feature work.
  - Allowed exceptions (by owner decision, recorded in the issue): the planning-baseline commit ([#2](https://github.com/TronkIshere/Luna-Dust/issues/2) `P0-DOC-01`) and urgent fixes.
- Never merge incomplete work to unblock another issue. Split the issue instead.
- **Regression rule:** a PR that turns a previously green suite red is reverted or fixed before other merges.

### 5.1 Review policy: Hybrid

Project Owner decision, 2026-11-21, registered as C-14 in [OPEN_QUESTIONS_AND_DECISIONS.md §1](../../OPEN_QUESTIONS_AND_DECISIONS.md#1-confirmed-directions). Issue: [#151](https://github.com/TronkIshere/Luna-Dust/issues/151) `P0-GOV-01`.

**Default: independent review.**

**Qualified independent reviewer** (Project Owner definition, 2026-11-21): A qualified independent reviewer is someone other than the PR author who has sufficient knowledge to evaluate the change's scope, relevant acceptance criteria, design, security implications where applicable, and validation evidence. The reviewer does not need merge permission.

- When an independent qualified reviewer is available, every PR needs at least one approving review from someone other than its author.
- The PR author cannot approve their own PR through GitHub's approving-review mechanism.

**Exception: solo review.**

- When no independent qualified reviewer is available, the **Project Owner** may do a documented self-review instead, performed by the owner personally.
- The self-review is one owner PR comment headed `Solo-review exception (GITHUB_WORKFLOW §5.1)`. It contains:
  1. why independent review was unavailable;
  2. the §6.3 checklist, ticked, **except** the item "The owner explicitly authorized this specific merge (§6.1)". Merge authorization is a separate owner action and is never given in the solo-review comment;
  3. an evidence link for each relevant acceptance criterion;
  4. the test and validation commands run, with their results or CI links;
  5. the scope check (the diff matches the issue) and the dependency check (prerequisites merged and verified);
  6. the statement "This is a solo-review exception, not a GitHub approving review."
- A self-review never creates a GitHub approving review. It must never be presented as one, in a PR, an issue, §M or gate evidence.
- The merge still needs the owner's explicit authorization of that specific merge (§6.1). A self-review is not a merge authorization.

**Return to the default.** Once an independent qualified reviewer is available, independent review is required again. The exception is never permission to skip an available reviewer.

**Temporary arrangement: AI-assisted review for P0 closure** (Project Owner instruction, 2026-11-21). For the remaining P0 closure work, until #7 `P0-GATE-01` closes:
- Claude may review a PR against its issue's acceptance criteria, this workflow, the diff and the validation evidence. Claude records the review as a PR comment headed `AI-assisted review (Claude)`. That comment contains the scope check, the AC evidence table, the validation results and the findings.
- That comment replaces the owner's solo-review comment, which is waived for this work. It is never a GitHub approving review, and it never claims that the Project Owner personally reviewed the change.
- The same instruction authorizes Claude to merge a PR when its documented review finds the remaining risk acceptable. No per-PR merge authorization is needed. Claude posts a merge-record comment linking the review.
- Each material deviation and its reason is recorded in the PR or in §M.
- After #7 closes, the rules above apply again: independent review, or the owner's solo-review exception.

**Where other documents say "approved".** The Definition of Done item "Reviewed and approved by at least one person other than the author" appears in issue bodies, in context documents' §L, and in the issue templates and CONTRIBUTING.md. That item, and any other requirement for an approving or non-author review, means review under this section: an approving review by a non-author, a solo-review exception that meets every point above, or an AI-assisted review under a temporary arrangement that explicitly covers the PR.

**Temporary arrangement for the approved P7 engineering run** ([delegated Owner amendment](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235656651)). The arrangement covers #382 and PRs limited to #118, #119, #120 and private #125. Post an `AI-assisted review (P7)` comment for the exact final head, with the live dependencies, scope check, evidence for each applicable AC, findings, full local validation and §6.3 checklist. This serves as the recorded review and the amendment serves as conditional merge authorization. It does not represent an independent GitHub approval or personal Owner review. Squash-merge only after every applicable gate passes. Re-review and revalidate when the head changes. Run full validation on master and record the merge SHA and handoff. Established economy sign-off, unresolved critical/high risk disposition, shared-contract approvals, G2 and public-release authority remain governed by their existing requirements. This arrangement expires with the approved P7 run.

### 5.2 Validation (local-first)

Project Owner decision, 2026-11-21 ([#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03`): validation is **local-first**. Hosted GitHub Actions CI is deferred and not in use. `.github/workflows/ci.yml` is kept for manual runs only (`workflow_dispatch`). It is not part of the review or merge rules, and a hosted run is never claimed as evidence unless one has actually completed.

**Command:** `python scripts/ci/validate_local.py`. It runs every step, never skips one, prints the commit, a PASS/FAIL line per step (BLOCKED only under the Godot export deferral below) and the durations, and exits 1 if any step fails.

| Step | What it runs |
|---|---|
| issue-context check (offline) | `python scripts/planning/issue_context.py check --offline` |
| link-checker unit tests | `python -m unittest discover -s scripts/ci -p "test_*.py"` |
| docs link check | `python scripts/ci/check_links.py` (relative links and heading anchors in root `*.md`, `docs/`, `.github/`) |
| Java rules build and golden replay | `javac` and `java` on the framework-free rules and replay test under `server/rules/` |
| Backend service build, tests and staging health | `server/mvnw verify` (Spring Boot service tests), then `docker compose` local staging and a `GET /actuator/health` that must report `UP` ([DEVELOPMENT_ENVIRONMENT §4.7](../../DEVELOPMENT_ENVIRONMENT.md#47-backend-service-and-local-staging)) |
| Godot foundation tests and exports | Godot 4.7.2 imports and tests `game/`, then exports Windows and Linux release builds |

**Godot prerequisites:** the Godot 4.7.2 console binary (set `GODOT` or put it on `PATH`), plus the 4.7.2 export templates. Install the templates from `Godot_v4.7.2-stable_export_templates.tpz` (SHA-512 in `scripts/ci/godot-4.7.2.sha512`) by extracting its `templates/` folder to `%APPDATA%\Godot\export_templates\4.7.2.stable\` (Windows) or `~/.local/share/godot/export_templates/4.7.2.stable/` (Linux).

**Godot export deferral (P0)** (Project Owner instruction, 2026-11-21). Godot 4.7.2 and its export templates are not installed on AM-1, the only registered machine. Hosted CI cannot run because of the account's billing. No other machine is registered. So, until Godot 4.7.2 and the templates are installed on AM-1:
- A PR may merge on `python scripts/ci/validate_local.py --defer-godot`. The other steps must PASS. The Godot step is reported **BLOCKED** and is recorded as BLOCKED in the PR and in §M, never as PASS.
- The deferral covers only a *missing* Godot. If Godot is installed and the step fails, it is a FAIL.
- A PR that changes `scripts/env-check/godot-empty/` or any Godot project file cannot use the deferral.
- The Godot placeholder project (`scripts/env-check/godot-empty/`) is delivered by [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02` (PR #147), not by #5. That PR therefore needs a real Godot run, without the deferral.
- **Remaining risk:** a Godot export regression in those files would go unnoticed while the deferral applies.
- **Expiry:** the deferral ends when Godot is installed on AM-1 ([#4](https://github.com/TronkIshere/Luna-Dust/issues/4) AC 2). It does not cover the P0 exit: #7 `P0-GATE-01` still needs every step to PASS on `master`, without `--defer-godot`.

**Evidence:** paste the full output, including the commit line and the summary, into the PR. A failing step is a failing check under §5 and §6.3: fix it on the branch, and never merge with a failing step. A BLOCKED step is allowed only under the Godot export deferral above.

**Where other documents say "CI".** Issue bodies, context documents, templates and plans written before this decision say "CI green", "CI link" or "CI run". These mean a passing local validation run (this section) with its output linked, until hosted CI is reinstated by a Project Owner decision.

## 6. Merging: authority, strategy, manual checklist and cleanup

### 6.1 Who may merge

- Until [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` records the team and its reviewer roles, only the **repository owner** merges PRs.
- Afterwards, merges are done by the roles #1 authorizes, recorded in CONTRIBUTING.md (#3).
- A PR author never merges their own PR without an approving review by someone else, except under a documented solo-review exception (§5.1) plus the owner's explicit merge authorization, or an applicable temporary arrangement in §5.1.
- Claude sessions open PRs but **do not merge** unless the owner explicitly authorizes that specific merge, or an explicit temporary arrangement in §5.1 applies.

### 6.2 Strategy

- **Squash-merge** is the default: one commit per issue, titled `[<KEY>] … (#<PR>)`.
- **Merge commits** are allowed only for `integration/` branches whose individual fix commits must stay traceable.
- **Rebase-merge** is not used.

### 6.3 Manual pre-merge checklist (replaces branch protection)

The merger ticks this list in a PR comment before merging:

- [ ] The PR targets `master` (or the integration base named in the integration issue).
- [ ] The linked issue was Ready at branch time: its prerequisites were closed (see §M "Last verified commit").
- [ ] Local validation (§5.2) passed on the PR's latest commit, with the output linked (Godot BLOCKED only under the §5.2 deferral). Hosted CI is not in use and is never reported as green.
- [ ] Review under §5.1: ≥ 1 approving review by a non-author, **or** a linked solo-review exception comment (§5.1) stating why no independent qualified reviewer was available, **or**, under an applicable temporary arrangement, a linked AI-assisted review (§5.1).
- [ ] The owner explicitly authorized this specific merge (§6.1), or an explicit temporary arrangement in §5.1 applies.
- [ ] Every AC has an evidence link. No unverified AC is checked.
- [ ] Contract changes have an approved change note, and the consumers' contract tests are green.
- [ ] Context document §M is updated, and `python scripts/planning/issue_context.py check --issue <N>` passes.
- [ ] No unrelated files: the diff matches the issue's scope.
- [ ] The branch is up to date with `master`, and conflicts were resolved on the branch.

### 6.4 After the merge

1. Run local validation (§5.2) on `master` and confirm that every step passes (Godot BLOCKED only under the §5.2 deferral).
2. Fill §M `Merged commit` and set `DONE`.
3. Close the issue if all DoD items are met.
4. Comment on the downstream issues.
5. **Branch cleanup:**
   - **Delete** merged `feature/`, `fix/`, `docs/` and `integration/` branches. Automatic deletion is off, so delete them manually or with `gh pr merge --delete-branch`.
   - **Keep** `research/` branches. Experiment prototype code lives only there (P1 plan §5). Never delete them before the phase gate.
   - Never force-push to `master`. Never rewrite published history.

### 6.5 Incompatible work

- If two PRs touch the same shared area (§8), the area owner sequences them.
- When contracts conflict, fix the owning side through a change note. Never merge incompatible work to `master` hoping integration will sort it out.

## 7. Integration branches and intermediate merges

- Every convergence of ≥ 2 tasks has an **integration issue** (`type:integration`). See [INTEGRATION_CHECKPOINTS.md](INTEGRATION_CHECKPOINTS.md).
- Upstream PRs merge to `master` individually when their own AC pass. The integration issue then wires them together on a short-lived `integration/<N>-<key>` branch from `master`, and merges **only when the combined AC pass**.
- Defects found during integration are fixed in the owning area by small PRs that reference the integration issue. They merge to `master` first, then into the integration branch.
- Avoid long-lived integration branches. If an integration needs more than one week, split it or fix upstream issues first.
- An upstream issue is not "feature complete" until its integration issue is done.

## 8. Shared contracts: coordinating conflicting changes

- **Shared areas:**
  - `contracts/` (the client/server contract);
  - `content/schemas/`;
  - database migrations;
  - the `BlockchainPort` interface (P9);
  - world-state and event schemas (P6/P8).
- Each shared area has one **owner role**, recorded in the phase plan.
- A change requires a **change note** in the PR: the version bump and the affected issues. It also needs approval by the owner of every consuming side. The changing PR appends an "Upstream change notice" to each affected downstream context document's §M ([ISSUE_CONTEXT_WORKFLOW.md](ISSUE_CONTEXT_WORKFLOW.md) §3.4).
- Two in-flight PRs touching the same shared area must be sequenced by the owner, never merged blindly.
- Migrations are numbered sequentially and coordinated by the migration owner before merging.

## 9. Decision and gate issues

- `type:architecture` and `type:decision` issues are closed only when the decision owner (from [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01`) records the decision in ARCHITECTURE_DECISIONS_TO_RESOLVE.md or OPEN_QUESTIONS_AND_DECISIONS.md. Claude may draft decision records but never records an approval.
- `type:gate` and `type:release` issues are closed only when every criterion has linked evidence and PHASE_STATUS.md is updated. **A phase is not complete merely because its issues are closed.**

## 10. CI expectations (grow over the phases)

| Phase | Required checks |
|-------|-----------------|
| P0 | Docs link check. `python scripts/planning/issue_context.py check --offline`. Placeholder Godot export. Placeholder Java build ([#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03`). |
| P2+ | Godot tests, rules unit tests, golden replays (Windows and Linux), contract tests, content validation (plus conformance for option B) |
| P5+ | Backend integration tests (real PostgreSQL), failure-injection suites, migration tests |
| P7 | Full local validation and existing release checks. The revised run cancels [#117](https://github.com/TronkIshere/Luna-Dust/issues/117); see the [approved P7 scope](../phases/P7_HARDENING_AND_RELEASE.md#2-approved-scope-for-the-current-run). |

The online `issue_context.py check` needs a token with read access to issues. Run it locally before merges until CI has such a token.
