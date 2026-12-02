<!-- issue-context
issue: 95
key: P5-DATA-01
schema: 1
generated: 2026-11-25
-->
# Issue #95 — P5-DATA-01: execution context

> Execution and handoff packet for [#95](https://github.com/TronkIshere/Luna-Dust/issues/95). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 95 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#95](https://github.com/TronkIshere/Luna-Dust/issues/95) |
| Title | [P5-DATA-01] Experiment E-16 — Canto pack conventions, versioning and save migration |
| Key | `P5-DATA-01` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Data, persistence and content pipeline |
| Type | experiment |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Content-pack conventions and save migration must be validated before P6 content production (D-31 provisional).
- **Expected result:** Show that a content-version bump keeps old saves valid.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#96](ISSUE-0096.md) `P5-ADR-04B` (integration/acceptance checkpoint).

**Included**

- Pack manifest, namespaced IDs, a deprecation rule, a migration of a stored character across two pack versions using real prototype content IDs

**Excluded**

- Canto I content

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Content is data: classes, enemies, items, regions, quests, dialogue references and modifiers live in data files ([TECHNICAL_ARCHITECTURE §4](../../TECHNICAL_ARCHITECTURE.md)).
- Format per ADR-04 part 1 (#33). Canto pack conventions per ADR-04 part 2 (#96, evidence E-16 #95); D-31 stays provisional until then.
- Namespaced stable IDs (e.g. `c01.region.catacombs`); released IDs are never deleted or reused, only deprecated; pack manifest `canto_id, version, requires, content hash`; migrations for any ID or schema change; saves are never invalidated.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #72 `P3-GATE-01` P3 phase closure — core gameplay systems integrated | Hard dependency | Verify P3 exit criteria and mark P3 DONE. | [ISSUE-0072.md](ISSUE-0072.md) | CLOSED |
| #83 `P5-BE-02` Persistence foundation — PostgreSQL baseline schema, migrations, integration-test harness (per ADR-06) | Hard dependency | The migration-managed schema baseline and a real-database integration-test harness. | [ISSUE-0083.md](ISSUE-0083.md) | CLOSED |

#### #72 `P3-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P3 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #72 is CLOSED with accepted evidence; [ISSUE-0072.md](ISSUE-0072.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #83 `P5-BE-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Migrations + harness
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #83 is CLOSED with accepted evidence; [ISSUE-0083.md](ISSUE-0083.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#46](ISSUE-0046.md) `P2-DATA-01` — same workstream (DATA): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `content/core/`, `content/cantos/canto_NN/`, `content/schemas/`.
- **Paths named by the issue:**
  - `docs/research/experiments/E-16.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Downstream: this issue provides evidence for it |
| D-31 | owner decision / gate | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 95 --json state,title` and `gh api repos/{owner}/{repo}/issues/95/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/95-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/95-p5-data-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 95 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-DATA-01] …" --body "Closes #95 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prototype + report docs/research/experiments/E-16.md (paths: `docs/research/experiments/E-16.md`)
- **Modify (documentation):** docs/research/experiments/E-16.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0095.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | An old save loads after the version bump, and a deprecated item remains in the inventory (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The migration runs idempotently (run twice, same result) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Pinning of active expeditions to their content version is demonstrated | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |
| 4 | Prototype completed within the stated scope (branch/commit linked) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 5 | All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Measured results recorded in the report against the agreed criteria | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 7 | Limitations documented in the report | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 8 | Decision impact documented: which ADR/decision it informs and how | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- Content validation: schemas, missing/orphan IDs, manifests; both sides load the same content hash.
- **Tests/measurements named by the AC:** An old save loads after the version bump, and a deprecated item remains in the inventory (test) · All test cases defined by the agreed criteria (P1-PLN-01 or this issue) executed
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#72](ISSUE-0072.md) `P3-GATE-01` (CLOSED), [#83](ISSUE-0083.md) `P5-BE-02` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#96](ISSUE-0096.md) `P5-ADR-04B`
- **Downstream consumers (wait for this issue):** [#96](ISSUE-0096.md) `P5-ADR-04B`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/experiments/E-16.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report contains all six fields: question, scope, pre-agreed criteria, measured result, limitations, decision impact
- [ ] Prototype code stays on its research branch and is not merged into production paths unless deliberately promoted via a separate issue
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0095.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `research/95-p5-data-01`
- **PR:** [#262](https://github.com/TronkIshere/Luna-Dust/pull/262)
- **Last verified commit:** —
- **Merged commit:** [`bb56dcf`](https://github.com/TronkIshere/Luna-Dust/commit/bb56dcf)
- **Work completed:** E-16 prototype `E16PackMigrationTest` (real gear IDs from content/core, PostgreSQL 18.7) and report [E-16](../../research/experiments/E-16.md): namespaced pack v1/v2, deprecation rule with successor validation, per-save idempotent migration, pinning of active expeditions with a deliberate failure demonstration.
- **Files changed:** `server/service/src/test/java/lunadust/server/content/E16PackMigrationTest.java`, `docs/research/experiments/E-16.md`, this §M.
- **Tests run and results:** `E16PackMigrationTest` 4/4: 1,001 saves migrated in 492 ms with 0 bare IDs left and 224 keeping the deprecated `core:barber_saw`; second run migrated 0 with identical rows; pinned expedition resolved `[6, 11]` under v2. Deliberate failure with `-De16.ignorePin=true`: `expected <[6, 11]> but was <[7, 12]>`. Local validation in the PR.
- **AC status:** All AC supplied in [PR #262](https://github.com/TronkIshere/Luna-Dust/pull/262), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/262#pullrequestreview-6055744048).
- **Final interfaces and contracts:** None in production. Evidence for ADR-04 part 2 (#96) and D-31.
- **Known limitations / remaining work:** See E-16 §5: one namespace and one version step, gear only, prototype tables, no online activation.
- **Blockers:** None.
- **Decisions made during execution:** None.
- **Downstream implications:** #96 can decide ADR-04 part 2 on this evidence; #97 implements activation and migration in the service.
- **Next exact action:** None for this issue; P5 closes through #98.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; E-16.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#83, #72 closed). Ran E-16 on real gear IDs and PostgreSQL, wrote the report; opened the PR. |
| 2026-11-25 | PR #262 merged as `bb56dcf`. Marked DONE. |
