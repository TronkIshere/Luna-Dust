<!-- issue-context
issue: 80
key: P5-ADR-06
schema: 1
generated: 2026-11-25
-->
# Issue #80 — P5-ADR-06: execution context

> Execution and handoff packet for [#80](https://github.com/TronkIshere/Luna-Dust/issues/80). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 80 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#80](https://github.com/TronkIshere/Luna-Dust/issues/80) |
| Title | [P5-ADR-06] Decide ADR-06 and ADR-07 part 2 — Persistence strategy and effectively-once settlement model |
| Key | `P5-ADR-06` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** PostgreSQL is proposed as the source of truth. The data-access approach, migrations, event-log and settlement guarantees need a decision when the platform track starts.
- **Expected result:** Recorded persistence and settlement-guarantee decisions.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#83](ISSUE-0083.md) `P5-BE-02` (integration/acceptance checkpoint).

**Included**

- Data access (JPA/jOOQ/JDBC), migrations tool, command-log and snapshot policy, ledger storage, guarantee boundaries from E-10

**Excluded**

- Game-specific schema details (designed in the implementation issues)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #39 `P1-GATE-01` P1 phase closure — research complete, architecture baseline decided | Hard dependency | Verify all P1 exit criteria and mark P1 DONE. | [ISSUE-0039.md](ISSUE-0039.md) | CLOSED |

#### #39 `P1-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note with evidence links in the P1 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #39 is CLOSED with accepted evidence; [ISSUE-0039.md](ISSUE-0039.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#35](ISSUE-0035.md) `P1-ADR-07` — ADR-07: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-06 | Persistence strategy | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Decided/recorded by **this issue** |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#35](ISSUE-0035.md) `P1-ADR-07` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-07 | Determinism (part 1, P1) and effectively-once settlement (part 2, P5 platform start) | [#80](ISSUE-0080.md) `P5-ADR-06` | CLOSED on GitHub — read the recorded decision | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 80 --json state,title` and `gh api repos/{owner}/{repo}/issues/80/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/80-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/80-p5-adr-06 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 80 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-ADR-06] …" --body "Closes #80 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-06 and ADR-07 part 2 decisions recorded
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0080.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Cites E-10 measurements and the guarantee-boundary table | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | States explicitly that exactly-once execution is not assumed, and how effectively-once outcomes are achieved | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The decision maker role and the date are recorded | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Cites E-10 measurements and the guarantee-boundary table · Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#39](ISSUE-0039.md) `P1-GATE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#79](ISSUE-0079.md) `P5-ADR-08`, [#81](ISSUE-0081.md) `P5-ADR-11`
- **Integration point:** [#83](ISSUE-0083.md) `P5-BE-02`
- **Downstream consumers (wait for this issue):** [#83](ISSUE-0083.md) `P5-BE-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0080.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `docs/80-p5-adr-06`
- **PR:** [#244](https://github.com/TronkIshere/Luna-Dust/pull/244)
- **Last verified commit:** `85b1497` on master, local validation 6/6 PASS.
- **Merged commit:** [`51e5e91`](https://github.com/TronkIshere/Luna-Dust/commit/51e5e91)
- **Work completed:** Recorded [ADR-06 decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-06-decision-and-evidence) and [ADR-07 part 2 decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-07-part-2-decision-and-evidence); added both P5 decision records to OPEN_QUESTIONS_AND_DECISIONS.md.
- **Files changed:** `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, this §M, `INDEX.md` (refresh).
- **Tests run and results:** Local validation on the PR head `505a548`: 5/5 PASS ([output](https://github.com/TronkIshere/Luna-Dust/pull/244#issuecomment-7157010663)); on master `85b1497`: 6/6 PASS.
- **AC status:** AC 1–5 supplied in [PR #244](https://github.com/TronkIshere/Luna-Dust/pull/244), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/244#pullrequestreview-6053934617).
- **Final interfaces and contracts:** PostgreSQL source of truth; Spring `JdbcClient` explicit SQL, no ORM; Flyway OSS; append-only command log unique on `(expedition_id, seq)` with stored responses, snapshots at suspend and settlement; double-entry ledger in `bigint` minor units with reversal-only corrections; no hard deletes. Effectively-once: one transaction per outcome, client keys or `seq`, settlement keyed by expedition ID, outbox for external side effects.
- **Known limitations / remaining work:** E-10 covers one database and a synthetic effect; remote effects, failover and connection-pool exhaustion are unmeasured.
- **Blockers:** None.
- **Decisions made during execution:** Project Owner decided ADR-06 and ADR-07 part 2 on 2026-11-25, recorded on the owner's behalf by a team member under delegation. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/80#issuecomment-7156659002)
- **Downstream implications:** #83 writes the schema and Flyway migrations on Testcontainers PostgreSQL; #85 the command log and idempotency store; #86 the ledger; #91 the settlement key; #94 the online failure tests.
- **Next exact action:** #83 implements the schema, Flyway and Testcontainers per the ADR-06 record.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; the ADR-06 and ADR-07 part 2 records; R-4 §2

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Readiness verified (#39 closed). Recorded ADR-06 and ADR-07 part 2 from the owner's decision and opened the PR. |
| 2026-11-25 | PR #244 merged as `51e5e91`; master validation 6/6 PASS. Marked DONE and notified #83. |
