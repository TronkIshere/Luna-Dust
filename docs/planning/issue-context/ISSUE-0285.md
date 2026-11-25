<!-- issue-context
issue: 285
key: P6-DEC-38
schema: 1
generated: 2026-11-26
-->
# Issue #285 — P6-DEC-38: execution context

> Execution and handoff packet for [#285](https://github.com/TronkIshere/Luna-Dust/issues/285). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 285 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#285](https://github.com/TronkIshere/Luna-Dust/issues/285) |
| Title | [P6-DEC-38] Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) |
| Key | `P6-DEC-38` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner ruled on the Lore Bible conflicts on 2026-11-26. `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3 records them: the Awakened observer and NPC immortality with adventurer permadeath (D-38), fallen-gear recovery (D-39), dust infection as Blight (D-40), five classes (D-41), EN/VI with English default (D-42), Claude-produced art and drafted narrative under owner sign-off (D-45, revises C-12) and the decision-bar expression portraits (D-47).
- **Expected result:** The rulings are recorded, the affected documents agree, and downstream issues can rely on them.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (integration/acceptance checkpoint).

**Included**

- D-38…D-42, D-45, D-47 in OPEN_QUESTIONS_AND_DECISIONS.md
- C-12 revised; D-06 revised by D-39; OQ-01 and OQ-37 resolved by D-41
- GDD §6.3, §7.4, §9 and ECONOMY_AND_ITEMS §3 aligned

**Excluded**

- Presentation decisions (P6-DEC-43)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ECONOMY_AND_ITEMS.md](../../ECONOMY_AND_ITEMS.md) — §3
- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §6.3
- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/ECONOMY_AND_ITEMS.md` — EXISTS
  - `docs/GAME_DESIGN_DOCUMENT.md` — EXISTS
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| OQ-37 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 285 --json state,title` and `gh api repos/{owner}/{repo}/issues/285/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/285-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/propagate-design-change` to find documents made stale by the rulings, `/consistency-check` afterwards
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 285 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-DEC-38] …" --body "Closes #285 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ECONOMY_AND_ITEMS.md`, `docs/GAME_DESIGN_DOCUMENT.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md`.
- **Create / deliver:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3 (paths: `docs/CANTO_I_PRODUCTION_SPEC.md`)
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/GAME_DESIGN_DOCUMENT.md, docs/ECONOMY_AND_ITEMS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0285.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Each ruling is recorded with date and owner approval in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | GDD and ECONOMY_AND_ITEMS contain no rule that contradicts D-38…D-41 | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Each ruling is recorded with date and owner approval in OPEN_QUESTIONS_AND_DECISIONS.md · Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`
- **Downstream consumers (wait for this issue):** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`, [#103](ISSUE-0103.md) `P6-NAR-01`, [#105](ISSUE-0105.md) `P6-RL-01`, [#287](ISSUE-0287.md) `P6-LOC-01`, [#289](ISSUE-0289.md) `P6-RL-03`, [#290](ISSUE-0290.md) `P6-RL-04`, [#292](ISSUE-0292.md) `P6-ART-00`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/GAME_DESIGN_DOCUMENT.md, docs/ECONOMY_AND_ITEMS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0285.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN PROGRESS
- **Started:** 2026-11-26
- **Branch:** `docs/285-canto1-rulings`
- **PR:** —
- **Last verified commit:** `de657bb` (origin/master at branch time)
- **Merged commit:** —
- **Work completed:** —
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/3 verified
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** none
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Propagate D-38…D-42, D-45, D-47 into OPEN_QUESTIONS, GDD and ECONOMY_AND_ITEMS, run the consistency check, open the docs PR.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11); unattended P6 run. |
