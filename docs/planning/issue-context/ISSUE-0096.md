<!-- issue-context
issue: 96
key: P5-ADR-04B
schema: 1
generated: 2026-11-25
-->
# Issue #96 — P5-ADR-04B: execution context

> Execution and handoff packet for [#96](https://github.com/TronkIshere/Luna-Dust/issues/96). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 96 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#96](https://github.com/TronkIshere/Luna-Dust/issues/96) |
| Title | [P5-ADR-04B] Decide ADR-04 part 2 — Canto pack conventions, versioning and activation (confirms or revises D-31) |
| Key | `P5-ADR-04B` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P6 content production must start on validated conventions.
- **Expected result:** Recorded pack conventions used by P6.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#97](ISSUE-0097.md) `P5-INT-03` (integration/acceptance checkpoint).

**Included**

- Manifest fields, ID namespaces, deprecation, versioning, server-side activation, migration rules

**Excluded**

- Canto I content

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §4
- [docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #95 `P5-DATA-01` Experiment E-16 — Canto pack conventions, versioning and save migration | Hard dependency | Show that a content-version bump keeps old saves valid. | [ISSUE-0095.md](ISSUE-0095.md) | CLOSED |

#### #95 `P5-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Prototype + report docs/research/experiments/E-16.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #95 is CLOSED with accepted evidence; [ISSUE-0095.md](ISSUE-0095.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Decided/recorded by **this issue** |
| D-31 | owner decision / gate | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 96 --json state,title` and `gh api repos/{owner}/{repo}/issues/96/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/96-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/96-p5-adr-04b origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 96 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-ADR-04B] …" --body "Closes #96 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/TECHNICAL_ARCHITECTURE.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-04 part 2 decision. D-31 status updated.
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/TECHNICAL_ARCHITECTURE.md §4.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0096.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Cites E-16 results | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | D-31 is confirmed or revised in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | TECHNICAL_ARCHITECTURE.md §4 matches the decision | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** D-31 is confirmed or revised in OPEN_QUESTIONS_AND_DECISIONS.md · Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#95](ISSUE-0095.md) `P5-DATA-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#97](ISSUE-0097.md) `P5-INT-03`
- **Downstream consumers (wait for this issue):** [#97](ISSUE-0097.md) `P5-INT-03`, [#104](ISSUE-0104.md) `P6-DATA-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/TECHNICAL_ARCHITECTURE.md §4
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0096.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `docs/96-p5-adr-04b`
- **PR:** [#263](https://github.com/TronkIshere/Luna-Dust/pull/263)
- **Last verified commit:** —
- **Merged commit:** [`da23d97`](https://github.com/TronkIshere/Luna-Dust/commit/da23d97)
- **Work completed:** Recorded [ADR-04 part 2 decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-04-part-2-decision-and-evidence) from E-16, confirmed D-31 and added the P5 record in OPEN_QUESTIONS_AND_DECISIONS.md, aligned TECHNICAL_ARCHITECTURE §4 (IDs, manifest, activation, save compatibility).
- **Files changed:** `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/TECHNICAL_ARCHITECTURE.md` §4, this §M.
- **Tests run and results:** Local validation (output in the PR).
- **AC status:** All AC supplied in [PR #263](https://github.com/TronkIshere/Luna-Dust/pull/263), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/263#pullrequestreview-6055844149).
- **Final interfaces and contracts:** IDs `<pack>:<id>`; manifest `pack, version, requires, content_hash, deprecated`; integer pack versions; deprecate never delete; server-held active versions pinned at Embark; per-character idempotent migration outside active expeditions; "update required" for clients without the pack version.
- **Known limitations / remaining work:** E-16 covered one namespace, one version step and gear only; #97 extends it.
- **Blockers:** None.
- **Decisions made during execution:** Project Owner decided ADR-04 part 2 on 2026-11-25, recorded on the owner's behalf by a team member under delegation. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/96#issuecomment-7159675214)
- **Downstream implications:** #97 implements activation, per-pack versions in saves and expeditions, and the "update required" flow; the content build adds the successor-pack check; P6 content uses `canto1:` IDs.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; the ADR-04 part 2 record; E-16.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#95 closed). Recorded ADR-04 part 2 and confirmed D-31 from the owner's decision; opened the PR. |
| 2026-11-25 | PR #263 merged as `da23d97`. Marked DONE. |
