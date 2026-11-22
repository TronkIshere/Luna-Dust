<!-- issue-context
issue: 15
key: P1-NAR-R6
schema: 1
generated: 2026-11-20
-->
# Issue #15 — P1-NAR-R6: execution context

> Execution and handoff packet for [#15](https://github.com/TronkIshere/Luna-Dust/issues/15). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 15 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#15](https://github.com/TronkIshere/Luna-Dust/issues/15) |
| Title | [P1-NAR-R6] Research R-6 — Dialogue and quest authoring tooling (input to OQ-41) |
| Key | `P1-NAR-R6` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Narrative and content pipeline |
| Type | research |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Writers own all narrative content. They need a tool to author dialogue and quests that the game can reference by ID.
- **Expected result:** Evaluate dialogue/quest tooling and present a recommendation for OQ-41.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Godot dialogue plugins and spreadsheet/JSON pipelines
- ID references to game state, localisation support, export format, writer usability

**Excluded**

- Writing any story or dialogue content

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)
- [docs/planning/RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) — §3

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #9 `P1-REF-01` Verify reference repositories — licence, activity, Godot/Java version, actual module paths | Hard dependency | Verify or replace every reference so research notes study real, permitted, relevant source code. | [ISSUE-0009.md](ISSUE-0009.md) | OPEN |

#### #9 `P1-REF-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** RESEARCH_AND_REFERENCE_PLAN.md §4 updated: status VERIFIED/DROPPED per reference with verified facts
- **Decisions/contracts it establishes:** Findings and recommendations in its research note.
- **Check before starting:** #9 is CLOSED with accepted evidence; [ISSUE-0009.md](ISSUE-0009.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/OPEN_QUESTIONS_AND_DECISIONS.md` — EXISTS
  - `docs/research/R-6_CONTENT_TOOLING.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-04 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | OPEN | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | OPEN | Downstream: this issue provides evidence for it |
| OQ-41 | owner decision / gate | [#15](ISSUE-0015.md) `P1-NAR-R6` | OPEN | Decided/recorded by **this issue** |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 15 --json state,title` and `gh api repos/{owner}/{repo}/issues/15/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/15-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/15-p1-nar-r6 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue's format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.
7. Cite file paths and the commit SHA studied; separate "learn" from "do not copy".
8. Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 15 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-NAR-R6] …" --body "Closes #15 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/OPEN_QUESTIONS_AND_DECISIONS.md`, `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** docs/research/R-6_CONTENT_TOOLING.md; A recommendation for OQ-41 (paths: `docs/research/R-6_CONTENT_TOOLING.md`)
- **Modify (documentation):** docs/research/R-6_CONTENT_TOOLING.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0015.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | At least two tools and one data-pipeline option are compared against writer usability, localisation, ID referencing and export format | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | A writer from the team has reviewed the comparison (comment linked) | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 3 | OQ-41 is either decided (recorded in OPEN_QUESTIONS_AND_DECISIONS.md) or explicitly deferred to P6 entry with a reason | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 4 | Research note follows the record template (RESEARCH_AND_REFERENCE_PLAN §3) and cites verified sources | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No automated tests. Verification = every claim cites a verified source file and commit.
- **Tests/measurements named by the AC:** OQ-41 is either decided (recorded in OPEN_QUESTIONS_AND_DECISIONS.md) or explicitly deferred to P6 entry with a reason
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#9](ISSUE-0009.md) `P1-REF-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#10](ISSUE-0010.md) `P1-GD-R1`, [#11](ISSUE-0011.md) `P1-GD-R2`, [#12](ISSUE-0012.md) `P1-GD-R3`, [#13](ISSUE-0013.md) `P1-BE-R4`, [#14](ISSUE-0014.md) `P1-SOL-R5`
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#37](ISSUE-0037.md) `P1-INT-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #9.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/R-6_CONTENT_TOOLING.md, docs/OPEN_QUESTIONS_AND_DECISIONS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0015.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status note:** closed on 2026-11-22 after the owner's decision ([record](https://github.com/TronkIshere/Luna-Dust/issues/15#issuecomment-7082346340)): OQ-41 deferred to P6 entry with a reason; the owner accepted the comparison in the writer role.
- **Started:** 2026-11-22 (#9 closed; batch authorization [#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7080589651))
- **Branch:** `research/15-p1-nar-r6` (from `3599ab6`; kept after merge per GITHUB_WORKFLOW §6.4)
- **PR:** [#169](https://github.com/TronkIshere/Luna-Dust/pull/169) (note, `Refs #15`); this follow-up PR (OQ-41 deferral, final §M)
- **Last verified commit:** `3599ab6` (`origin/master` at branch time)
- **Merged commit:** `1205f65` (note, #169). The follow-up's SHA is in the #15 closing comment
- **Work completed:** read the two R-6 VERIFIED references (Dialogic `a16087fc9fdf`, Dialogue Manager `1a9a37967b46`) and the Godot localisation docs (`godotengine/godot-docs@0f8142bf7252`, R-1 VERIFIED) read-only; wrote [R-6_CONTENT_TOOLING.md](../../research/R-6_CONTENT_TOOLING.md): comparison of 2 tools + 1 spreadsheet/JSON pipeline (§1), 3 §3-template records (§2), server-readability analysis (§3), findings (§4), OQ-41 INPUT recommendation (§5), what the team must do (§6).
- **Files changed:** `docs/research/R-6_CONTENT_TOOLING.md` (new), this §M. Deviation from §H: `docs/OPEN_QUESTIONS_AND_DECISIONS.md` not modified, because OQ-41 is an owner decision (AC 3); OQ-41 stays OPEN.
- **Tests run and results:** `python scripts/ci/validate_local.py` (strict, no `--defer-godot`) 5/5 PASS and `python scripts/planning/issue_context.py check --issue 15` 0 errors; full output in the PR.
- **AC status:** 4/4. AC 2: the owner accepted the comparison in the writer role, in the session ([record](https://github.com/TronkIshere/Luna-Dust/issues/15#issuecomment-7082346340)). AC 3: OQ-41 deferred to P6 entry, recorded in OPEN_QUESTIONS_AND_DECISIONS.md §3.

| AC | Status | Evidence / what is needed |
|---|---|---|
| 1. Two tools + one data-pipeline option compared on writer usability, localisation, ID referencing, export format | PASS | [R-6 §1](../../research/R-6_CONTENT_TOOLING.md#1-comparison-ac-1): Dialogic, Dialogue Manager, spreadsheet/CSV → JSON, 9 criteria |
| 2. A writer from the team has reviewed the comparison | PASS (owner in the writer role) | [record](https://github.com/TronkIshere/Luna-Dust/issues/15#issuecomment-7082346340). There is no separate team writer yet |
| 3. OQ-41 decided or deferred to P6 entry with a reason | PASS | Deferred to P6 entry, recorded in [OPEN_QUESTIONS §3](../../OPEN_QUESTIONS_AND_DECISIONS.md#3-open-questions) |
| 4. Note follows the §3 template and cites verified sources | PASS | [R-6 §2](../../research/R-6_CONTENT_TOOLING.md#2-research-records-research_and_reference_plan-3-template): every record has the template fields; citations `owner/repo@sha:path` at the §4 commits |

- **Final interfaces and contracts:** none (a research note). Proposed, not decided: dialogue text in Dialogue Manager with static line IDs; quests and dialogue-triggered outcomes as ID-keyed data in the ADR-04 format; dialogue emits request events by ID, never mutates outcome state (R-6 §3, §5).
- **Known limitations / remaining work:** see [R-6 §7](../../research/R-6_CONTENT_TOOLING.md#7-limitations). Remaining: AC 2 (writer review) and AC 3 (OQ-41 owner record).
- **Blockers:** none.
- **Decisions made during execution:** none (OQ-41 and ADR-04 untouched). Deviation: PR uses `Refs #15`, not a closing keyword (owner limit in the authorization record).
- **Downstream implications:** #37 `P1-INT-01`: R-6 is available as input; OQ-41 still open. #33 ADR-04: quest and outcome data must be server-readable (R-6 §3); dialogue text may be Godot-only. #46 content pipeline: lint proposal REC-5.
- **Next exact action:** none for #15. At P6 entry, OQ-41 is decided with R-6 as input.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; docs/research/R-6_CONTENT_TOOLING.md; docs/research/experiments/E-02.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branched `research/15-p1-nar-r6` from `3599ab6`; read the R-6 references read-only; wrote R-6_CONTENT_TOOLING.md; strict local validation; PR with `Refs #15`; AC 2 and AC 3 left to the team writer and the OQ-41 owner. |
| 2026-11-22 | Owner decision ([record](https://github.com/TronkIshere/Luna-Dust/issues/15#issuecomment-7082346340)): OQ-41 deferred to P6 entry, and the comparison accepted in the writer role. §M set to DONE; #15 closed. |
