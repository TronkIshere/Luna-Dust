<!-- issue-context
issue: 101
key: P6-DEC-32
schema: 1
generated: 2026-11-26
-->
# Issue #101 — P6-DEC-32: execution context

> Execution and handoff packet for [#101](https://github.com/TronkIshere/Luna-Dust/issues/101). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 101 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) |
| Title | [P6-DEC-32] Confirm canon tiers and the Canon Bible (D-32) — import the owner's Lore Bible |
| Key | `P6-DEC-32` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Decisions |
| Type | decision |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The owner's Lore Bible (`Lore_Bible_Canto1.docx`, 2026-11-25, Vietnamese) is the Canon Bible for Canto I. It lives outside the repository as a .docx file, which cannot be reviewed or diffed.
- **Expected result:** The Canon Bible is in the repository, its canon tiers are confirmed, and the 2026-11-26 rulings appear as errata.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (integration/acceptance checkpoint).

**Included**

- Import the Lore Bible to `docs/canon/LORE_BIBLE_CANTO_I.md` with its tables intact
- Errata block: Julian and Alice named, D-38…D-41, D-44 (no other game named as a style source)
- Canon tiers (WORLD_AND_CANTOS §3.1); the owner canonises

**Excluded**

- New story content (P6-NAR-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/WORLD_AND_CANTOS.md](../../WORLD_AND_CANTOS.md) — §3, §3.1

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #7 `P0-GATE-01` P0 phase closure — alignment and environment ready for P1 | Hard dependency | Verify every P0 exit criterion with evidence and mark P0 DONE in PHASE_STATUS.md. | [ISSUE-0007.md](ISSUE-0007.md) | CLOSED |

#### #7 `P0-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in docs/planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md with links to evidence
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #7 is CLOSED with accepted evidence; [ISSUE-0007.md](ISSUE-0007.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/WORLD_AND_CANTOS.md` — EXISTS
  - `docs/canon/LORE_BIBLE_CANTO_I.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| D-32 | owner decision / gate | [#101](ISSUE-0101.md) `P6-DEC-32` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 101 --json state,title` and `gh api repos/{owner}/{repo}/issues/101/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/101-*"` (continue it if it exists; see §M).
5. No code branch. If the owner has stated the decision, record it on a `docs/...` branch.
6. **Owner-only decision.** Claude may prepare an options/consequences summary from the referenced documents but must never infer, propose as final, or record a decision the owner has not stated.
7. Record the owner's stated decision verbatim with date and role in OPEN_QUESTIONS_AND_DECISIONS.md via a docs PR; list affected downstream issues in §M.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `anthropic-skills:docx` to read the .docx with its tables intact, `/consistency-check` to find every place the errata touch
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 101 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-DEC-32] …" --body "Closes #101 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/WORLD_AND_CANTOS.md`.
- **Create / deliver:** docs/canon/LORE_BIBLE_CANTO_I.md; D-32 status updated (paths: `docs/canon/LORE_BIBLE_CANTO_I.md`)
- **Modify (documentation):** docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/WORLD_AND_CANTOS.md §3.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0101.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The imported text matches the .docx section by section (diff check recorded) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 2 | Errata list every place the 2026-11-26 rulings change the Lore Bible | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No tests. Verification = the owner's dated decision record.
- **Tests/measurements named by the AC:** Decision recorded by the owner (not by an implementer) with date in OPEN_QUESTIONS_AND_DECISIONS.md
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#7](ISSUE-0007.md) `P0-GATE-01` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`
- **Downstream consumers (wait for this issue):** [#102](ISSUE-0102.md) `P6-GATE-ENTRY`, [#103](ISSUE-0103.md) `P6-NAR-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/WORLD_AND_CANTOS.md §3
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Decision taken by the project owner (owner-only decision)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0101.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `docs/101-p6-dec-32`
- **PR:** docs PR from `docs/101-p6-dec-32`, closes #101
- **Last verified commit:** `9303e7a` (origin/master at branch time)
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment on #101)
- **Work completed:** The owner's Lore Bible was imported verbatim to docs/canon/LORE_BIBLE_CANTO_I.md (29 sections, 56 tables, lists, code blocks) with a stdlib converter, scripts/canon/docx_to_md.py. The converter's --check mode compares the raw .docx text with the Markdown section by section. A header states the canon tier and precedence, and an **errata table E-1…E-13** lists every place the 2026-11-26 rulings (D-37…D-47) change the Lore Bible. D-32 is marked Decided (issuecomment-7170867789). WORLD_AND_CANTOS §3 is no longer PROPOSED, and §3.2 points to the Canon Bible.
- **Files changed:** docs/canon/LORE_BIBLE_CANTO_I.md (new), docs/canon/IMPORT_CHECK.md (new), scripts/canon/docx_to_md.py (new), docs/OPEN_QUESTIONS_AND_DECISIONS.md, docs/WORLD_AND_CANTOS.md, this document
- **Tests run and results:** `python scripts/canon/docx_to_md.py --check ../Lore_Bible_Canto1.docx docs/canon/LORE_BIBLE_CANTO_I.md`: 29 sections, 0 differences (docs/canon/IMPORT_CHECK.md). `issue_context.py check --offline`: 0 errors. `anthropic-skills:docx`: pandoc is unavailable, so the XML was parsed directly as the skill describes. `/consistency-check`: NOT ASSESSED (no entity registry); the errata places were found by grepping the imported text for each ruling's terms (other game names, 480×270, 120–144, 56 px, 3-expression portraits, the four-skill kits, infection levels, the player-death costs, unnamed knight and priestess).
- **AC status:** 3/3 verified: (1) the import matches the .docx section by section (IMPORT_CHECK.md, 0 differences); (2) the errata list every place the 2026-11-26 rulings change it (E-1…E-13, with passages named per ruling); (3) the owner decided D-32 (approval comment on #101, P6 plan §11).
- **Final interfaces and contracts:** **Canon source:** `docs/canon/LORE_BIBLE_CANTO_I.md`. The owner's text sits below its first H1 and must not be edited. Corrections go into the errata table at the top. **Precedence:** GitHub issue > OPEN_QUESTIONS > CANTO_I_PRODUCTION_SPEC > GDD > Lore Bible text; the errata apply the D-rows. **Section references** (e.g. 'Lore XIII-G', 'XVIII §6', 'q57') mean its Phần/Phụ lục headings and numbered **Câu** entries. **Re-import:** `python scripts/canon/docx_to_md.py <docx> body.md`, then prepend the header and errata and rerun `--check`. Items marked *(gợi ý)* or *(đề xuất)* are proposals until the owner confirms them (NAR-01 drafts, owner review batched at #116).
- **Known limitations / remaining work:** The .docx itself is not committed; it stays at D:/MiniProject/Lore_Bible_Canto1.docx. The byline is kept verbatim as part of the owner's text. Proposal-marked names (e.g. Root-Mother working names) still need NAR-01.
- **Blockers:** #7 open
- **Decisions made during execution:** (1) The errata were written in English (the repo language), with Vietnamese terms quoted. (2) The converter was committed so the diff check can be reproduced; no pandoc dependency was added.
- **Downstream implications:** #102 can record D-32 as done. #103 NAR-01 and every narrative and art issue cite this file with its errata.
- **Next exact action:** None. Closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0007.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11). |
| 2026-11-26 | Imported the Lore Bible with errata E-1…E-13, recorded D-32, section check 0 differences. |
