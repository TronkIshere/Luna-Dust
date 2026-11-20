<!-- issue-context
issue: 133
key: P8-NAR-01
schema: 1
generated: 2026-11-20
-->
# Issue #133 — P8-NAR-01: execution context

> Execution and handoff packet for [#133](https://github.com/TronkIshere/Luna-Dust/issues/133). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 133 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#133](https://github.com/TronkIshere/Luna-Dust/issues/133) |
| Title | [P8-NAR-01] Next Canto planning (team-authored) and release cadence decision (OQ-36) |
| Key | `P8-NAR-01` |
| Phase | P8 — Live Operations and Next Canto ([plan](../phases/P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md)) |
| Workstream | Narrative and content pipeline |
| Type | content |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Future Cantos are planned one at a time on the template. The team owns the content.
- **Expected result:** The team's next-Canto planning page plus a recorded cadence decision.
- **Contribution to the phase:** Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.
- **Feeds:** [#134](ISSUE-0134.md) `P8-GATE-01` (integration/acceptance checkpoint).

**Included**

- Template page for the next Canto, OQ-36 decision, Canto I lessons (telemetry and feedback)

**Excluded**

- Content written by anyone other than the team

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P8:** Operate and balance, World Director v1/v2, first live event (IP-7, human canon approval), next Canto. Ongoing; re-planned each cycle.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)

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
- [#96](ISSUE-0096.md) `P5-ADR-04B` — ADR-04: the recorded decision constrains this issue.
- [#109](ISSUE-0109.md) `P6-NAR-02` — same workstream (NAR): reuse its interfaces/findings; do not re-derive them.
- [#103](ISSUE-0103.md) `P6-NAR-01` — same workstream (NAR): reuse its interfaces/findings; do not re-derive them.
- [#15](ISSUE-0015.md) `P1-NAR-R6` — same workstream (NAR): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/planning/PHASE_BREAKDOWN.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-04 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | OPEN | Upstream: must be closed **before** this issue starts (transitive) |
| OQ-36 | owner decision / gate | [#133](ISSUE-0133.md) `P8-NAR-01` | OPEN | Decided/recorded by **this issue** |

**Implementation is blocked until ADR-04 is decided.** Proposals in the docs are not approvals.

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 133 --json state,title` and `gh api repos/{owner}/{repo}/issues/133/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/133-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/133-p8-nar-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 133 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P8-NAR-01] …" --body "Closes #133 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/PHASE_BREAKDOWN.md`.
- **Create / deliver:** Next Canto planning page. OQ-36 recorded.
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/planning/PHASE_BREAKDOWN.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0133.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | All template fields are filled by the narrative team | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | OQ-36 is recorded by the owner | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | A replanning note for the next development cycle (rolling wave) is added to PHASE_BREAKDOWN.md | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Content authored by the team's named content owners. Sign-off recorded. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#126](ISSUE-0126.md) `P7-GATE-G2` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#129](ISSUE-0129.md) `P8-LO-01`, [#127](ISSUE-0127.md) `P8-OPS-01`
- **Integration point:** [#134](ISSUE-0134.md) `P8-GATE-01`
- **Downstream consumers (wait for this issue):** [#134](ISSUE-0134.md) `P8-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #126.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/planning/PHASE_BREAKDOWN.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Creative ownership respected: no canonical content created outside the team's owners
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0133.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** NOT STARTED
- **Started:** —
- **Branch:** — (planned: `feature/133-p8-nar-01`)
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/4 verified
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
