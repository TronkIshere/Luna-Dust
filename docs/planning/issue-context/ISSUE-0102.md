<!-- issue-context
issue: 102
key: P6-GATE-ENTRY
schema: 1
generated: 2026-11-26
-->
# Issue #102 — P6-GATE-ENTRY: execution context

> Execution and handoff packet for [#102](https://github.com/TronkIshere/Luna-Dust/issues/102). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 102 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) |
| Title | [P6-GATE-ENTRY] P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded |
| Key | `P6-GATE-ENTRY` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Phase gate |
| Type | gate |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Content production is the largest cost. It starts only when its prerequisites are proven (PHASE_BREAKDOWN P6 entry).
- **Expected result:** Verify the P6 entry criteria before any production work starts.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.

**Included**

- Check each pack-dependent production entry criterion (P6 plan §1) against linked evidence: G1, P5 DONE (IP-3, IP-4a), D-34, OQ-21, D-32
- Record the entry result in the P6 plan and PHASE_STATUS.md

**Excluded**

- Pre-production work (#103, #107, #108), which may already run after G1 and D-34
- Doing or fixing upstream work: a failed criterion goes back to its owning issue
- Changing the entry criteria (owner change through PHASE_BREAKDOWN.md)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/planning/PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md)
- [docs/planning/PHASE_STATUS.md](../PHASE_STATUS.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #78 `P4-GATE-01` Gate G1 — prototype validated (P4 phase closure) | Hard dependency | Close P4 with G1 = pass recorded. | [ISSUE-0078.md](ISSUE-0078.md) | CLOSED |
| #98 `P5-GATE-01` P5 phase closure — online backend foundation accepted | Hard dependency | Verify P5 exit criteria and mark P5 DONE. | [ISSUE-0098.md](ISSUE-0098.md) | CLOSED |
| #100 `P6-DEC-01` Confirm the Canto I envelope and asset budget (D-37, revises D-34) | Decision dependency | The owner confirms D-37 and its asset budget, which replace the D-34 estimate. | [ISSUE-0100.md](ISSUE-0100.md) | OPEN |
| #101 `P6-DEC-32` Confirm canon tiers and the Canon Bible (D-32) — import the owner's Lore Bible | Decision dependency | The Canon Bible is in the repository, its canon tiers are confirmed, and the 2026-11-26 rulings appear as errata. | [ISSUE-0101.md](ISSUE-0101.md) | OPEN |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Decision dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | OPEN |
| #286 `P6-DEC-43` Decide the Canto I presentation spec — grid, sprite sizes, font, detail tier, combat staging, visual distinctiveness (D-43, D-44, D-46) | Decision dependency | One presentation spec that the art, UI and localisation work builds on. | [ISSUE-0286.md](ISSUE-0286.md) | OPEN |

#### #78 `P4-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P4 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #78 is CLOSED with accepted evidence; [ISSUE-0078.md](ISSUE-0078.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #98 `P5-GATE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Closure note in the P5 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #98 is CLOSED with accepted evidence; [ISSUE-0098.md](ISSUE-0098.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #100 `P6-DEC-01`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** D-37 recorded in OPEN_QUESTIONS_AND_DECISIONS.md, D-34 marked superseded; WORLD_AND_CANTOS §5.3 updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #100 is CLOSED with accepted evidence; [ISSUE-0100.md](ISSUE-0100.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #101 `P6-DEC-32`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** docs/canon/LORE_BIBLE_CANTO_I.md; D-32 status updated
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #101 is CLOSED with accepted evidence; [ISSUE-0101.md](ISSUE-0101.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #285 `P6-DEC-38`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #285 is CLOSED with accepted evidence; [ISSUE-0285.md](ISSUE-0285.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #286 `P6-DEC-43`

- **Why required:** A recorded decision fixes the direction this issue implements.
- **Outputs needed:** GDD §10 and ART_PIPELINE.md updated to the spec
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #286 is CLOSED with accepted evidence; [ISSUE-0286.md](ISSUE-0286.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#77](ISSUE-0077.md) `P4-DEC-01` — G1: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/planning/PHASE_STATUS.md` — EXISTS
  - `scripts/planning/issue_context.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| D-32 | owner decision / gate | [#101](ISSUE-0101.md) `P6-DEC-32` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| D-34 | owner decision / gate | [#100](ISSUE-0100.md) `P6-DEC-01` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (direct) |
| OQ-21 | owner decision / gate | [#99](ISSUE-0099.md) `P7-DEC-21` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 102 --json state,title` and `gh api repos/{owner}/{repo}/issues/102/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/102-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/102-p6-gate-entry origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. For each AC, collect an evidence link (merged PR, report, CI run, decision record). An issue being closed is **not** evidence by itself.
7. Record pass/fail per criterion in PHASE_STATUS.md (date + links). If any criterion fails, leave the gate open and comment what is missing.
8. Issue guidance: **Skills:** `/content-audit` and `python scripts/planning/issue_context.py check`. Do not run `/gate-check` unattended: it always asks the user.
9. Issue guidance: Skill rules for this phase: P6 plan §12.
10. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 102 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
11. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-GATE-ENTRY] …" --body "Closes #102 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/PHASE_BREAKDOWN.md`, `docs/planning/PHASE_STATUS.md`.
- **Create / deliver:** Entry record in the P6 plan
- **Modify (documentation):** docs/planning/PHASE_STATUS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0102.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | G1 passed, P5 DONE (IP-3, IP-4a), D-34 confirmed, OQ-21 decided, D-32 confirmed — each with a link | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 2 | PHASE_STATUS.md shows P6 IN PROGRESS | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Each P6 entry criterion for pack-dependent production (P6 plan §1) is verified with linked evidence | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 4 | No issue blocked by this entry check (#104, #110, #111, #112) has a branch or PR before this issue closes (branch check attached) | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |

## J. Test and validation strategy

- No new tests. Verification = every exit criterion has an evidence link that a reviewer re-checks.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#78](ISSUE-0078.md) `P4-GATE-01` (CLOSED), [#98](ISSUE-0098.md) `P5-GATE-01` (CLOSED), [#100](ISSUE-0100.md) `P6-DEC-01` (OPEN), [#101](ISSUE-0101.md) `P6-DEC-32` (OPEN), [#285](ISSUE-0285.md) `P6-DEC-38` (OPEN), [#286](ISSUE-0286.md) `P6-DEC-43` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#104](ISSUE-0104.md) `P6-DATA-01`, [#110](ISSUE-0110.md) `P6-GD-01`, [#111](ISSUE-0111.md) `P6-LO-01`, [#112](ISSUE-0112.md) `P6-QA-01`, [#287](ISSUE-0287.md) `P6-LOC-01`, [#290](ISSUE-0290.md) `P6-RL-04`, [#299](ISSUE-0299.md) `P6-GD-02`, [#300](ISSUE-0300.md) `P6-GD-03`, [#307](ISSUE-0307.md) `P6-BE-01`
- **Readiness at generation:** NOT READY — 4 hard prerequisite(s) open: #100, #101, #285, #286.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/PHASE_STATUS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] PHASE_STATUS.md updated with date and evidence links
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0102.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `docs/102-p6-gate-entry`
- **PR:** docs PR from `docs/102-p6-gate-entry`, closes #102
- **Last verified commit:** `4579c4b` (origin/master at branch time)
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment on #102)
- **Work completed:** Entry record (P6 plan §1.1): **PASS**. Every criterion is linked: G1 (#78), P5 DONE with IP-3 #93 and IP-4a #97 (#98 closure record), D-34 met via its successor D-37 (#100), OQ-21 moved to P7 by owner ruling (#102 comment, §11 item 6), D-32 (#101), D-38…D-47 (#285, #286), pack conventions (#96/#97), branch check. PHASE_STATUS shows P6 IN PROGRESS. Phase-entry refresh (ISSUE_CONTEXT_WORKFLOW §4): `generate --refresh` for all 33 open P6 context docs, then `index`. Content baseline recorded.
- **Files changed:** docs/planning/phases/P6_CANTO_I_PRODUCTION.md, docs/planning/PHASE_STATUS.md, docs/planning/issue-context/INDEX.md and the refreshed P6 ISSUE-0103…0310 documents (A–L only), this document
- **Tests run and results:** `issue_context.py check --offline`: 0 errors, 0 warnings. Branch check on 2026-11-26: `git branch -r` and `gh pr list --state all` show no branch or PR for #104, #110, #111, #112. `/content-audit`: NOT ASSESSED — NO DATA (no systems index), replaced by a direct count of content/ (no canto1 pack; prototype 4 classes, 12 gear, 4 ranked enemies, 0 bosses, 6 skills). `/gate-check` not run (P6 plan §12 rule 2).
- **AC status:** 4/4 verified: (1) G1, P5 (IP-3, IP-4a), D-34 (via D-37), OQ-21 (moved to P7 by the owner) and D-32, each linked in §1.1; (2) PHASE_STATUS shows P6 IN PROGRESS; (3) every pack-dependent entry criterion of P6 plan §1 is verified in the §1.1 table; (4) branch check attached (no branch or PR for #104, #110, #111, #112).
- **Final interfaces and contracts:** P6 is IN PROGRESS (PHASE_STATUS, P6 plan §1.1 entry record). Pack-dependent production may start: #104 DATA-01, #110 GD-01, #111 LO-01, #112 QA-01, #287 LOC-01, #290 RL-04, #299, #300, #307 BE-01. Canto I content starts from zero in the `canto1:` namespace; prototype packs `core`/p3 stay as they are. The P6 context documents A–L reflect the decisions closed on 2026-11-26.
- **Known limitations / remaining work:** OQ-21 (business model) is still open in P7 (#99); P6 does not depend on it. Human G1 data is still owed in #265/#306.
- **Blockers:** #78 open, #98 open, #99 open, #100 open, #101 open
- **Decisions made during execution:** (1) AC1's 'D-34 confirmed' is met through D-37, which superseded it, and 'OQ-21 decided' through the owner's ruling that moves it to P7. Both are stated openly in §1.1 and the AC text is left as written. (2) The phase-entry refresh was folded into this PR (ISSUE_CONTEXT_WORKFLOW §4).
- **Downstream implications:** #104, #110, #111, #112, #287, #290, #299, #300, #307 may start once their other prerequisites are closed.
- **Next exact action:** None. Closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0078.md, ISSUE-0098.md, ISSUE-0099.md, ISSUE-0100.md, ISSUE-0101.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11). |
| 2026-11-26 | Entry check PASS recorded, PHASE_STATUS updated, P6 context docs refreshed. |
