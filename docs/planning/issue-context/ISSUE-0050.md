<!-- issue-context
issue: 50
key: P2-ADR-12
schema: 1
generated: 2026-11-20
-->
# Issue #50 — P2-ADR-12: execution context

> Execution and handoff packet for [#50](https://github.com/TronkIshere/Luna-Dust/issues/50). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 50 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#50](https://github.com/TronkIshere/Luna-Dust/issues/50) |
| Title | [P2-ADR-12] Decide ADR-12 — World Director modifier hook interface |
| Key | `P2-ADR-12` |
| Phase | P2 — Core Foundations and First Vertical Slice ([plan](../phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md)) |
| Workstream | Architecture decisions |
| Type | architecture |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The hook interface becomes part of the rules contract used by P3 and the P6 World Director foundation.
- **Expected result:** A recorded decision on the modifier hook interface and the initial vocabulary.
- **Contribution to the phase:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
- **Feeds:** [#53](ISSUE-0053.md) `P2-QA-01` (integration/acceptance checkpoint).

**Included**

- Hook points, modifier format, versioning, pinning rule

**Excluded**

- Event definitions and scheduling (P8)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P2:** Client and rules foundations on contract v0, content pipeline v1, contract v1, first modifier hooks, and vertical slice 1 (IP-1). Architecture-neutral until ADR-01: implement only the branch matching the recorded ADR-01 decision.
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
| #49 `P2-RL-04` Experiment E-15 — World Director modifier hook shape | Hard dependency | Show that a modifier changes light decay and enemy weighting through data only, pinned at Embark. | [ISSUE-0049.md](ISSUE-0049.md) | OPEN |

#### #49 `P2-RL-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Hook prototype + report docs/research/experiments/E-15.md
- **Decisions/contracts it establishes:** Measured results, limitations and decision impact in its report.
- **Check before starting:** #49 is CLOSED with accepted evidence; [ISSUE-0049.md](ISSUE-0049.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-12 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-12 | World Director modifier hook shape | [#50](ISSUE-0050.md) `P2-ADR-12` | OPEN | Decided/recorded by **this issue** |
| D-33 | owner decision / gate | [#50](ISSUE-0050.md) `P2-ADR-12` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 50 --json state,title` and `gh api repos/{owner}/{repo}/issues/50/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/50-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/50-p2-adr-12 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Collect the evidence from the context documents and reports of the issues in §D.
7. Draft the decision record (options, evidence, consequences, affected issues). Claude may draft it but **must not mark the ADR decided**: the decision owner role from #1 records the decision and approval.
8. Update ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md only with that recorded approval; then list affected downstream issues in §M so their context documents are refreshed.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 50 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P2-ADR-12] …" --body "Closes #50 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md`.
- **Create / deliver:** ADR-12 decision recorded. D-33 status updated.
- **Modify (documentation):** docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0050.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The decision cites E-15 results | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | The initial vocabulary is listed with versioning rules | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | D-33 in OPEN_QUESTIONS_AND_DECISIONS.md is updated (confirmed or revised) | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Options, evidence and consequences summarised in the decision record | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 5 | Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = consistency review against the cited evidence and the other ADRs.
- **Tests/measurements named by the AC:** D-33 in OPEN_QUESTIONS_AND_DECISIONS.md is updated (confirmed or revised) · Status updated in ARCHITECTURE_DECISIONS_TO_RESOLVE.md and OPEN_QUESTIONS_AND_DECISIONS.md, marked decided only with the decision owner's recorded approval
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#49](ISSUE-0049.md) `P2-RL-04` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#53](ISSUE-0053.md) `P2-QA-01`
- **Downstream consumers (wait for this issue):** [#53](ISSUE-0053.md) `P2-QA-01`, [#111](ISSUE-0111.md) `P6-LO-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #49.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the decision owner(s) recorded in P0-DEC-01, not by the implementer alone
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0050.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-24
- **Branch:** `codex/50-adr-12`
- **PR:** [#207](https://github.com/TronkIshere/Luna-Dust/pull/207)
- **Last verified commit:** `476dd9c` (PR head)
- **Merged commit:** `36666eee97b6b9d24b6b9989e491d0d9a2b517c0`
- **Work completed:** ADR-12 and D-33 recorded after the owner's conditional approval was satisfied.
- **Files changed:** —
- **Tests run and results:** [PR-head validation](https://github.com/TronkIshere/Luna-Dust/pull/207#issuecomment-7114284684); [merge receipt](https://github.com/TronkIshere/Luna-Dust/issues/50#issuecomment-7114308175), 5/5 local checks.
- **AC status:** Applicable criteria accepted. [Disposition and evidence](https://github.com/TronkIshere/Luna-Dust/pull/207#issuecomment-7114284684).
- **Final interfaces and contracts:** ADR-12 defines world-modifier-v1 and the light_decay_per_move hook pinned at Embark.
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** No action on the closed issue. Follow its downstream or open follow-up links.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0049.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
