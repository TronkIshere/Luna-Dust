<!-- issue-context
issue: 79
key: P5-ADR-08
schema: 1
generated: 2026-11-25
-->
# Issue #79 — P5-ADR-08: execution context

> Execution and handoff packet for [#79](https://github.com/TronkIshere/Luna-Dust/issues/79). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 79 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#79](https://github.com/TronkIshere/Luna-Dust/issues/79) |
| Title | [P5-ADR-08] Decide ADR-08 (final) and ADR-09 (online) — Java framework, backend structure and online transport (P5 platform-track start) |
| Key | `P5-ADR-08` |
| Phase | P5 — Online Backend Foundation ([plan](../phases/P5_ONLINE_BACKEND_FOUNDATION.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The P5 platform track may start during P2. Its framework decision is taken when that track begins, from the tentative P1 recommendation.
- **Expected result:** A recorded framework, build tool and module structure for the Java backend.
- **Contribution to the phase:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- **Feeds:** [#82](ISSUE-0082.md) `P5-BE-01` (integration/acceptance checkpoint).

**Included**

- Spring Boot vs. alternatives, build tool, Java LTS version, modular-monolith module boundaries, where any Java rules module sits (per ADR-01)
- ADR-09 (online part): confirm or revise HTTP/JSON request/response for online commands; WebSocket push remains deferred until live events need it (E-11 evidence)

**Excluded**

- Rules boundary (ADR-01, already decided)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P5:** Java backend as final authority. Platform track (generic) may start after P1; authority track (game-specific) only after G1. IP-3 online loop and IP-4a pack activation/migration.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.
- **ADR-01 conditional branches:** this phase has per-option work ([PHASE_BREAKDOWN §6](../PHASE_BREAKDOWN.md), phase plan §2). Implement only the branch recorded in the ADR-01 decision (#30 context §M / ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) — §5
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

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#34](ISSUE-0034.md) `P1-ADR-05` — ADR-09: the recorded decision constrains this issue.
- [#37](ISSUE-0037.md) `P1-INT-01` — ADR-08: the recorded decision constrains this issue.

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
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#37](ISSUE-0037.md) `P1-INT-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-08 | Java framework and backend structure (tentative in P1-INT-01, final at P5 platform start) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Decided/recorded by **this issue** |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#34](ISSUE-0034.md) `P1-ADR-05` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-09 | Client-server transport (local in P1, online in P5) | [#79](ISSUE-0079.md) `P5-ADR-08` | CLOSED on GitHub — read the recorded decision | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Effectively-once: retries, duplicates and crash recovery never duplicate effects; no hard deletes of characters, items, Chronicles or ledger rows.
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 79 --json state,title` and `gh api repos/{owner}/{repo}/issues/79/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/79-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/79-p5-adr-08 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 79 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P5-ADR-08] …" --body "Closes #79 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/TECHNICAL_ARCHITECTURE.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-09 online-transport decision recorded; ADR-08 final decision recorded
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/TECHNICAL_ARCHITECTURE.md §5.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0079.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Cites R-4, E-10, E-11 and the P1 tentative recommendation | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Module boundaries are listed (identity, persistence, expeditions, economy, content, world state, audit) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The decision maker role and the date are recorded | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 6 | ADR-09 (online) is confirmed or revised with E-11 evidence and recorded in ARCHITECTURE_DECISIONS_TO_RESOLVE.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval · ADR-09 (online) is confirmed or revised with E-11 evidence and recorded in ARCHITECTURE_DECISIONS_TO_RESOLVE.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#39](ISSUE-0039.md) `P1-GATE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** [#80](ISSUE-0080.md) `P5-ADR-06`, [#81](ISSUE-0081.md) `P5-ADR-11`
- **Integration point:** [#82](ISSUE-0082.md) `P5-BE-01`
- **Downstream consumers (wait for this issue):** [#82](ISSUE-0082.md) `P5-BE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/TECHNICAL_ARCHITECTURE.md §5
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0079.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `docs/79-p5-adr-08`
- **PR:** [#241](https://github.com/TronkIshere/Luna-Dust/pull/241)
- **Last verified commit:** `81e32c1`, local validation 4/5 (Godot tests pass; Windows export needs templates not installed on this machine).
- **Merged commit:** [`a262f42`](https://github.com/TronkIshere/Luna-Dust/commit/a262f4235876848733453c45f49865531014f51f)
- **Work completed:** Refreshed A–L. Recorded [ADR-08 decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-08-decision-and-evidence) and [ADR-09 online decision and evidence](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-09-online-decision-and-evidence) as decided, updated TECHNICAL_ARCHITECTURE §5.1 and the decision register (C-13, OQ-03, two decision records).
- **Files changed:** `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`, `docs/TECHNICAL_ARCHITECTURE.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, this §M, `INDEX.md` (refresh).
- **Tests run and results:** `python scripts/planning/issue_context.py check --issue 79 --offline` and `python scripts/ci/check_links.py`; results recorded in the PR.
- **AC status:** AC 1–6 supplied in [PR #241](https://github.com/TronkIshere/Luna-Dust/pull/241), merged 2026-11-25. [Review](https://github.com/TronkIshere/Luna-Dust/pull/241#pullrequestreview-6053852527).
- **Final interfaces and contracts:** Spring Boot modular monolith, Maven multi-module, Java 25 LTS, framework-free rules module, modules identity/persistence/expeditions/economy/content/worldstate/audit; online HTTP/JSON over TLS, push deferred.
- **Known limitations / remaining work:** R-4 REC-1 alternatives remain unstudied. Online latency, TLS, server restart and concurrent refresh are unmeasured. Spring Boot support for Java 25 is verified when #82 pins versions.
- **Blockers:** None.
- **Decisions made during execution:** Project Owner decided ADR-08 and ADR-09 (online) on 2026-11-25, recorded on the owner's behalf by a team member under delegation. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/79#issuecomment-7156294561)
- **Downstream implications:** #82 builds the Maven/Spring Boot skeleton and moves `server/rules` into a framework-free module. #80 picks the data-access style. #81 owns token issuance and refresh rotation.
- **Next exact action:** #82 builds the Maven/Spring Boot skeleton from the ADR-08 record.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; the ADR-08 and ADR-09 records above; R-4 §3

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-25 | Verified #39 closed and readiness. Refreshed A–L, created the branch and drafted ADR-08 and ADR-09 (online). Recorded the owner's approval on #79 and marked both decided. |
| 2026-11-25 | PR #241 merged as `a262f42`. Marked DONE and notified #82. |
