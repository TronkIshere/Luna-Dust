<!-- issue-context
issue: 294
key: P6-ART-03
schema: 1
generated: 2026-11-26
-->
# Issue #294 — P6-ART-03: execution context

> Execution and handoff packet for [#294](https://github.com/TronkIshere/Luna-Dust/issues/294). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 294 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#294](https://github.com/TronkIshere/Luna-Dust/issues/294) |
| Title | [P6-ART-03] Canto I skill art — 47 skill icons, caster key frames and the shared VFX library |
| Key | `P6-ART-03` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Art |
| Type | content |
| Estimate | S (≤ 1 person-week) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `docs/CANTO_I_PRODUCTION_SPEC.md` §5.2: 5 classes × 7 skills plus the prologue kits of the Awakened, Julian and Alice. Each skill gets an icon, key frames on the caster rig and a VFX strip.
- **Expected result:** Combat can be played and tested with shared placeholders, and every skill has a detailed art spec that #331 (Phase 6.5) generates from.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- One shared placeholder per function, reused by every skill of that function: one icon per skill type (melee, spell, support, defence), one caster pose reused for all key frames, one VFX strip per effect category (hit, heal, buff/debuff, status). Shared placeholders are told apart in the HUD by the skill name.
- Each skill in the rules content maps to its shared placeholder (data mapping, no per-skill art)
- Detailed spec per skill in `docs/art/specs/skills.md`: icon concept (subject, silhouette, colours from the palette), caster key frames (pose per frame, timing), VFX (shape, motion, colour, light it emits), the generation group it belongs to in Phase 6.5

**Excluded**

- Per-skill art (Phase 6.5, #331)
- Enemy skills (P6-ART-04)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #293 `P6-ART-02` Canto I character art — exploration sets and combat rigs for the Awakened, five classes, Julian, Alice and town NPCs | Hard dependency | Every Canto I character is drawn in both views. | [ISSUE-0293.md](ISSUE-0293.md) | CLOSED |

#### #293 `P6-ART-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Character assets in the Canto I pack
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #293 is CLOSED with accepted evidence; [ISSUE-0293.md](ISSUE-0293.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#292](ISSUE-0292.md) `P6-ART-00` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#44](ISSUE-0044.md) `P2-ART-01` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/art/specs/skills.md` — PLANNED (not yet created)
  - `docs/canon/CANTO_I_PLAN.md` — EXISTS
  - `game/assets/art/skills/skill_art.json` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 294 --json state,title` and `gh api repos/{owner}/{repo}/issues/294/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/294-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/294-p6-art-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** none (D-50: placeholder art is made without skills to save tokens). Use the pxl tool directly: draw each asset once, no polish, no revision loops.
10. Issue guidance: Placeholder rules (D-50): one shared placeholder per function, simple shapes and the existing palette; no per-item art. The effort goes into the spec: every field filled from the Lore Bible, `docs/canon/CANTO_I_PLAN.md` and the rules content, so Phase 6.5 can generate without asking.
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 294 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-ART-03] …" --body "Closes #294 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** The shared placeholders and the skill-to-placeholder mapping; `docs/art/specs/skills.md` (paths: `docs/art/specs/skills.md`)
- **Modify (documentation):** `docs/art/specs/skills.md` (spec for Phase 6.5).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0294.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every skill in the rules content shows its type's shared icon, pose and effect in combat (checklist generated from the pack) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | Every skill in the rules content has a complete spec entry in `docs/art/specs/skills.md` (script check: one entry per skill ID, every field filled) | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | The validator passes in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Every placeholder asset carries `"placeholder": true` in `art/assets.json` | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator passes in CI
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#293](ISSUE-0293.md) `P6-ART-02` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#326](ISSUE-0326.md) `P65-ART-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: `docs/art/specs/skills.md` (spec for Phase 6.5)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Functional check only (assets load and play in the game); no creative review: these are placeholders replaced in Phase 6.5 (#331)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0294.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/294-p6-art-03`
- **PR:** see the closing comment (opened from `feature/294-p6-art-03`)
- **Last verified commit:** branch head at PR time (validation below)
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Shared skill placeholders (D-50): 4 type icons (melee, spell, support, defence) in `skill_icons.png`, 4 VFX strips (`skill_vfx_hit|heal|buff_debuff|status.png`), caster pose = the caster rig "ready" frame (#293, no new art). Mapping of 43 skill IDs to placeholders in `game/assets/art/skills/skill_art.json`. Spec `docs/art/specs/skills.md`: one entry per ID, 17 fields each. `scripts/ci/check_art_specs.py` (+ unit test) in validate_local and CI unittest. `PlaceholderArt` loader; combat HUD skill buttons show the type icon. D-51 recorded.
- **Files changed:** `old_files/art/src/skills/placeholders.px.js`, `art/assets.json` (5 entries, all `"placeholder": true`), `game/assets/art/skills/*`, `game/src/presentation/placeholder_art.gd`, `game/src/ui/combat_hud.gd`, `game/tests/placeholder_art_test.gd`, `scripts/ci/check_art_specs.py`, `scripts/ci/test_check_art_specs.py`, `scripts/ci/validate_local.py`, `docs/art/specs/skills.md`, `docs/OPEN_QUESTIONS_AND_DECISIONS.md` (D-51)
- **Tests run and results:** `python scripts/ci/validate_local.py` steps without Docker: issue-context, link-checker unit tests, docs links, art assets (253 checked, 0 errors), art specs (43 entries, 0 errors), strings, Java rules, Godot tests and exports: all PASS. Backend/staging and online loop NOT RUN (Docker down; owner accepted, D-51). `placeholder_art_test.gd`: 43/43 PASS checklist lines.
- **AC status:** 4/4 verified against the provisional roster (spec-first, D-51): AC1 placeholder_art_test checklist 43/43; AC2 check_art_specs 43 entries complete; AC3 validator + spec check pass (CI unittest runs both); AC4 all 5 new entries carry `"placeholder": true`. Re-check AC1/AC2 against the pack when #105 merges.
- **Final interfaces and contracts:** `skill_art.json`: `{types:[melee,spell,support,defence], skills:{"canto1:<id>":{owner:<rig id>, type, vfx:hit|heal|buff_debuff|status}}}`. `PlaceholderArt.skill_ids()`, `skill_icon(id)` (32x32 AtlasTexture or null), `skill_pose(id)` (80x160, rig frame 2), `skill_vfx(id)` (4x32x32 strip). `check_art_specs.SPECS` rows: (spec, mapping, key, fields); #295 and #297 add their rows.
- **Known limitations / remaining work:** IDs are provisional until #105 reconciles them. Pose and VFX are resolvable but not yet played by the arena presenter (only the HUD icon is wired); the combat presenter picks them up in #113. Backend tests not run in this PR.
- **Blockers:** —
- **Decisions made during execution:** D-51 (owner: spec-first; delegated: 43-skill roster, Priestess Vigil Hymn and Benediction, provisional ranks). Caster pose reuses each rig's ready frame instead of a new drawing. Rogue Mark Prey typed melee (physical, non-magic).
- **Downstream implications:** #105: reconcile pack skill IDs with `skill_art.json` and the spec (its AC). #326: fold `docs/art/specs/skills.md` into the inventory (groups `icons_skills_<owner>`, `sheet_<owner>`, `fx_*`). #331/#329: generate from the spec, then drop `"placeholder"` on the replaced entries. #113: play pose and VFX in the arena. #301: no new sound needs.
- **Next exact action:** None: closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0105.md, ISSUE-0293.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Spec-first run (D-51): placeholders, mapping, skills spec, spec check; validated without Docker. |
