<!-- issue-context
issue: 129
key: P8-LO-01
schema: 1
generated: 2026-11-20
-->
# Issue #129 — P8-LO-01: execution context

> Execution and handoff packet for [#129](https://github.com/TronkIshere/Luna-Dust/issues/129). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 129 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#129](https://github.com/TronkIshere/Luna-Dust/issues/129) |
| Title | [P8-LO-01] World Director v1 — event definitions, scheduler, lifecycle, announcements |
| Key | `P8-LO-01` |
| Phase | P8 — Live Operations and Next Canto ([plan](../phases/P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md)) |
| Workstream | Live operations / World Director |
| Type | implementation |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** LIVE_OPERATIONS §3–§5. Built on the P6 foundation.
- **Expected result:** Events defined as data, scheduled and transitioned through the lifecycle, with announcements.
- **Contribution to the phase:** Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.
- **Feeds:** [#130](ISSUE-0130.md) `P8-INT-01` (integration/acceptance checkpoint).

**Included**

- Event definition format, scheduler, DRAFT→SCHEDULED→ACTIVE→RESOLVING→CONCLUDED transitions, cancellation, in-game announcements, audit

**Excluded**

- Community goals and outcomes (P8-LO-02). Dashboard UI ([C]).

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P8:** Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.
- World Director events are data built from a fixed, versioned modifier vocabulary (ADR-12 #50, D-33). A new combination needs no client update; a new modifier type needs a code release ([LIVE_OPERATIONS](../../LIVE_OPERATIONS.md)).
- Modifiers are pinned at Embark: activation never affects running expeditions. Every activation is audited. Values outside approved ranges are rejected.
- Event lifecycle DRAFT → SCHEDULED → ACTIVE → RESOLVING → CONCLUDED → CANONIZED. Canonical outcomes require human approval (OQ-39, #128).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/LIVE_OPERATIONS.md](../../LIVE_OPERATIONS.md) — §3

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #126 `P7-GATE-G2` Gate G2 — Canto I launch decision and release (P7 closure) | Phase gate | The owner records the G2 decision and Canto I is released. | [ISSUE-0126.md](ISSUE-0126.md) | OPEN |

#### #126 `P7-GATE-G2`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** G2 record and release notes
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #126 is CLOSED with accepted evidence; [ISSUE-0126.md](ISSUE-0126.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#50](ISSUE-0050.md) `P2-ADR-12` — ADR-12: the recorded decision constrains this issue.
- [#96](ISSUE-0096.md) `P5-ADR-04B` — ADR-04: the recorded decision constrains this issue.
- [#111](ISSUE-0111.md) `P6-LO-01` — same workstream (LO): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** world-state / modifier modules in `server/` and `content/core/` (modifier vocabulary).
- **Paths named by the issue:**
  - `docs/LIVE_OPERATIONS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-04, ADR-12 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-12 | World Director modifier hook shape | [#50](ISSUE-0050.md) `P2-ADR-12` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |

**Implementation is blocked until ADR-04, ADR-12 are decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- World-state and event schemas (owned by #129 `P8-LO-01` in P8; modifier vocabulary versioned per ADR-12).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 129 --json state,title` and `gh api repos/{owner}/{repo}/issues/129/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/129-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/129-p8-lo-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 129 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P8-LO-01] …" --body "Closes #129 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/LIVE_OPERATIONS.md`.
- **Create / deliver:** Event module + tests
- **Modify (documentation):** docs/LIVE_OPERATIONS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0129.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Each lifecycle transition is tested, including cancellation during ACTIVE | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | In-progress expeditions keep their pinned conditions after cancellation (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Every transition is audited | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Error cases produce documented errors rather than silent failure (tests list them) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 6 | Contract compatibility verified (contract tests green) wherever a shared contract is touched | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Pinning invariance (activation never affects running expeditions); audit completeness; range rejection.
- **Tests/measurements named by the AC:** In-progress expeditions keep their pinned conditions after cancellation (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#126](ISSUE-0126.md) `P7-GATE-G2` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#127](ISSUE-0127.md) `P8-OPS-01`
- **Integration point:** [#130](ISSUE-0130.md) `P8-INT-01`
- **Downstream consumers (wait for this issue):** [#130](ISSUE-0130.md) `P8-INT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #126.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/LIVE_OPERATIONS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0129.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `feature/129-p8-lo-01`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/6 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** #126 open
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Wait: hard prerequisites #126 are open. Do not create a branch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0126.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
