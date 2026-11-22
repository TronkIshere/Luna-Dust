<!-- issue-context
issue: 11
key: P1-GD-R2
schema: 1
generated: 2026-11-20
-->
# Issue #11 — P1-GD-R2: execution context

> Execution and handoff packet for [#11](https://github.com/TronkIshere/Luna-Dust/issues/11). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 11 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#11](https://github.com/TronkIshere/Luna-Dust/issues/11) |
| Title | [P1-GD-R2] Research R-2 — RPG systems in Godot (classes, skills, items, equipment, statuses, enemies) |
| Key | `P1-GD-R2` |
| Phase | P1 — Research and Technical Spikes ([plan](../phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md)) |
| Workstream | Godot client |
| Type | research |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** RPG-system research must cover Godot implementations regardless of where authoritative rules end up (ADR-01). Java rules engines are a secondary reference.
- **Expected result:** A research note describing data models and effect pipelines for classes, skills, items, equipment and status effects.
- **Contribution to the phase:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- **Feeds:** [#37](ISSUE-0037.md) `P1-INT-01` (integration/acceptance checkpoint).

**Included**

- Godot RPG/tactical references (primary)
- Java roguelike/rules-engine references (secondary, study-only for GPL)
- Stacking, duration and tick order of statuses. Enemy representation.

**Excluded**

- Choosing where the rules run (ADR-01)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P1:** Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence. No ADR is pre-decided; experiment criteria (incl. E-07 thresholds) are agreed before implementation (#8); prototypes are disposable.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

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
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/research/R-2_RPG_SYSTEMS.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.
- **Unresolved questions:** ADR-01, ADR-02, ADR-03 (see §F).

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | OPEN | Downstream: this issue provides evidence for it |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | OPEN | Downstream: this issue provides evidence for it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | OPEN | Downstream: this issue provides evidence for it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 11 --json state,title` and `gh api repos/{owner}/{repo}/issues/11/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/11-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/11-p1-gd-r2 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue's format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.
7. Cite file paths and the commit SHA studied; separate "learn" from "do not copy".
8. Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 11 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P1-GD-R2] …" --body "Closes #11 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/planning/RESEARCH_AND_REFERENCE_PLAN.md`.
- **Create / deliver:** docs/research/R-2_RPG_SYSTEMS.md (paths: `docs/research/R-2_RPG_SYSTEMS.md`)
- **Modify (documentation):** docs/research/R-2_RPG_SYSTEMS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0011.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Covers classes/attributes, progression, equipment/inventory, skills as data, effect pipelines, statuses and enemies, each with cited source paths | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | At least two Godot references are analysed in depth | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | A proposed data model sketch for skills/statuses is included as input to E-02 and E-05, labelled proposal | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 4 | Licence constraints are noted per reference | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Research note follows the record template (RESEARCH_AND_REFERENCE_PLAN §3) and cites verified sources | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- No automated tests. Verification = every claim cites a verified source file and commit.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#9](ISSUE-0009.md) `P1-REF-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#10](ISSUE-0010.md) `P1-GD-R1`, [#12](ISSUE-0012.md) `P1-GD-R3`, [#13](ISSUE-0013.md) `P1-BE-R4`, [#14](ISSUE-0014.md) `P1-SOL-R5`, [#15](ISSUE-0015.md) `P1-NAR-R6`
- **Integration point:** [#37](ISSUE-0037.md) `P1-INT-01`
- **Downstream consumers (wait for this issue):** [#30](ISSUE-0030.md) `P1-ADR-01`, [#39](ISSUE-0039.md) `P1-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #9.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/research/R-2_RPG_SYSTEMS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0011.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Status detail:** reviewed in an `AI-assisted review (Claude)` PR comment on [#157](https://github.com/TronkIshere/Luna-Dust/pull/157) and squash-merged under the owner's P1 authorization ([#39 comment](https://github.com/TronkIshere/Luna-Dust/issues/39#issuecomment-7077770287)); it is not a GitHub approving review.
- **Started:** 2026-11-22
- **Branch:** `research/11-p1-gd-r2` (kept after merge per GITHUB_WORKFLOW §6.4)
- **PR:** [#157](https://github.com/TronkIshere/Luna-Dust/pull/157) (`Closes #11`)
- **Last verified commit:** `8718878` (`origin/master` at branch time; #9 merged and closed)
- **Merged commit:** the squash commit of PR #157, which contains this record. A commit cannot contain its own SHA, so the SHA is in the #11 closing comment.
- **Work completed:** wrote [R-2_RPG_SYSTEMS.md](../../research/R-2_RPG_SYSTEMS.md): topic coverage table with `owner/repo@sha:path` citations (§1); eight §3-template records (§2), Godot in depth: GDQuest Open RPG, SelinaDev roguelike, ramaureirac tactical RPG; focused: HopeMetal, GLoot; Java secondary: Shattered Pixel Dungeon (GPL, described only), XMage, Forge (GPL, described only); a format-neutral skills/statuses data model sketch labelled PROPOSAL for E-02/E-05 (§3); implications (§4). Source read read-only at the §4 commits via `gh api .../contents/PATH?ref=SHA`; no code copied.
- **Files changed:** `docs/research/R-2_RPG_SYSTEMS.md` (new), this document (§M).
- **Tests run and results:** `python scripts/ci/validate_local.py` (strict, Godot 4.7.2 found at `C:\Tools\Godot`): 5/5 PASS; `python scripts/planning/issue_context.py check --issue 11`: 0 errors / 0 warnings.
- **AC status:** 5/5 verified by document inspection — AC1 §1 table + §2 records (all seven topics cited); AC2 §2.1–§2.3 in depth (+ §2.4, §2.5 focused); AC3 §3 labelled PROPOSAL, input to E-02/E-05; AC4 "Licence" line in every §2 record; AC5 §2 follows the §3 template, all eight sources are §4 VERIFIED rows at their listed commits.
- **Final interfaces and contracts:** none (research note). The §3 sketch is a PROPOSAL, not a contract: `ClassDef`, `SkillDef` (+ ordered `EffectEntry[]`), `StatusDef` (`stack_policy` refresh/extend/intensity/independent, `duration` unit, `tick.phase`, `modifiers`, `resist`, `visibility`), `EnemyDef` (+ `ai` archetype weights); runtime `StatusInstance` with `applied_seq` tie-break; truth vs presented `Intent`.
- **Known limitations / remaining work:** no Godot reference implements statuses with stacking/duration; that part leans on Java ideas (SPD study-only). Archive skill tables not consulted. Reads were targeted (key files), not whole repositories.
- **Blockers:** none
- **Decisions made during execution:** none (no ADR or owner decision touched; ADR-04 format left open).
- **Downstream implications:** #30 `P1-ADR-01`: Godot references couple rules to nodes/awaits/frame loops; B/C need a node-free rules core (§4). #17 `P1-GD-E02` and #20 `P1-GD-E05` may start from the §3 field list. ADR-07: no reference has a seeded RNG or defined tick order. #39 gate: R-2 note exists.
- **Next exact action:** none for #11. Consumers: #30, #17, #20, #39.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this §M; R-2_RPG_SYSTEMS.md §3–§4

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-22 | Branched `research/11-p1-gd-r2` from `8718878`; read R-2 §4 sources at their commits; wrote R-2 note with PROPOSAL data model; strict validation 5/5 PASS; PR #157 reviewed (AI-assisted) and squash-merged; #11 closed; #30 and #39 notified. |
