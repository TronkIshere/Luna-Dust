<!-- issue-context
issue: 331
key: P65-ART-05
schema: 1
generated: 2026-11-26
-->
# Issue #331 — P65-ART-05: execution context

> Execution and handoff packet for [#331](https://github.com/TronkIshere/Luna-Dust/issues/331). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 331 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#331](https://github.com/TronkIshere/Luna-Dust/issues/331) |
| Title | [P65-ART-05] 6.5.6 Replace the UI, FX, icons and every remaining placeholder — vial, emblem, title, dust, glow, shards, UI kit, skill and item icons, VFX |
| Key | `P65-ART-05` |
| Phase | P65 — Refactor Assets ([plan](../phases/P6_5_REFACTOR_ASSETS.md)) |
| Workstream | Art |
| Type | content |
| Estimate | M (≤ 2 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **Owner ruling D-53 (2026-11-26):** lighting is the game's job. Everything the game lights is drawn **neutral-lit** (form shading only; no baked scene light, cast shadow, rim, glow halo or tint). #328 adds them at runtime; normal maps and occluders are derived by tools, never generated. UI and icons keep the fixed upper-left light.

> **Owner ruling D-52 (2026-11-26):** art-pixel density may rise (draw at 2× or more, show at the D-43 world size on the detail layer; icons at 2×). Generate with the fewest runs: the batch plan and density table are `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §6a–§6b, and the team may change them when that lowers cost. Phase 6.5 is done by team members; a team member reviews each asset group and the owner's approval is not needed.

D-50. Everything that is not a character or an environment: the front-end art, UI kit, FX, skill art and item icons.
- **Expected result:** No Phase 6 placeholder is left outside characters and environments.
- **Contribution to the phase:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- **Feeds:** [#332](ISSUE-0332.md) `P65-GATE-01` (integration/acceptance checkpoint).

**Included**

- VFX and FX are drawn unlit; the light they throw is a runtime light from the spec's "Runtime light" field (#328, D-53)
- Vial (under, fill, over) in one batch; emblem, logo and title text; FX set (dust, dust_1, glow, shards) in one batch
- The UI kit (panels, buttons, tabs, sliders, toggles, cursor, status and rarity icons) in one style batch, and the Godot theme rebuilt from it
- Skill icons, caster key frames and the VFX library from `docs/art/specs/skills.md` (replaces the #294 shared placeholders); item icons from `docs/art/specs/items.md` (replaces the #297 shared placeholders)
- Any other asset the inventory lists with a placeholder flag that 6.5.4 and 6.5.5 do not cover

**Excluded**

- Characters (6.5.4) and environments (6.5.5)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P65:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #326 `P65-ART-01` 6.5.1 Art Bible v2 — one document for characters, three-quarter view, lighting and the asset inventory with generation groups | Hard dependency | One art bible that a generation run can follow without asking: who each character is and how they look, how the camera and light work, and which assets are generated together. | [ISSUE-0326.md](ISSUE-0326.md) | OPEN |
| #327 `P65-ART-02` 6.5.2 Material colour ramps — shared palette for stone, wood, cloth, skin, metal, water, crystal and emitted light | Hard dependency | One palette file the whole project uses, with a dark-to-light ramp per material plus shadow, highlight, rim-light and glow colours. | [ISSUE-0327.md](ISSUE-0327.md) | OPEN |

#### #326 `P65-ART-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `docs/ART_BIBLE.md` v2; `art/pixellab/README.md` (record format and batch list); `art/assets.json` with placeholder flags; validator placeholder report
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #326 is CLOSED with accepted evidence; [ISSUE-0326.md](ISSUE-0326.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #327 `P65-ART-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `art/palette.json` v2, `art/pixellab/palette.png`, `game/assets/art/palette.tres`; Swatch capture `docs/planning/phases/evidence/P65_ART02_ramps.png`
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #327 is CLOSED with accepted evidence; [ISSUE-0327.md](ISSUE-0327.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#297](ISSUE-0297.md) `P6-ART-06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#295](ISSUE-0295.md) `P6-ART-04` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#294](ISSUE-0294.md) `P6-ART-03` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#293](ISSUE-0293.md) `P6-ART-02` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#292](ISSUE-0292.md) `P6-ART-00` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/art/specs/items.md` — EXISTS
  - `docs/art/specs/skills.md` — EXISTS
  - `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` — EXISTS
  - `game/assets/art/**` — PLANNED (not yet created)
  - `game/assets/ui/**` — PLANNED (not yet created)
  - `tools/art/ingest.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 331 --json state,title` and `gh api repos/{owner}/{repo}/issues/331/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/331-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/331-p65-art-05 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Art bible v2 (from 6.5.1) and the shared palette (from 6.5.2) are binding for every asset. Tool: Pixel Lab through its MCP server, installed and run by a team member (D-53). Generated sheets go through `tools/art/ingest.py` before pxl fixes and validation (P6.5 plan §6c).
9. Issue guidance: Batches as in the art bible v2; records in `art/pixellab/ui/`.
10. Issue guidance: The 12 px UI grid, focus frame and colour-blind status icons keep their rules (Art Bible §8).
11. Issue guidance: Phase rules: `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §11–§12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 331 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P65-ART-05] …" --body "Closes #331 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Replaced assets in `game/assets/art/**` and `game/assets/ui/**` without placeholder flags (paths: `game/assets/art/**`, `game/assets/ui/**`)
- **Modify (documentation):** Art Bible v2 UI and FX sections (checklist).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0331.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every asset of this issue's groups in the inventory is replaced and has no placeholder flag | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | The front-end, settings, combat and inventory screens are captured with the new kit and pass the UI tests (focus, text fit in EN and VI) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 3 | Every skill and item has its new icon (checklist from the pack) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 4 | A generation record exists for every batch | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The front-end, settings, combat and inventory screens are captured with the new kit and pass the UI tests (focus, text fit in EN and VI)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#326](ISSUE-0326.md) `P65-ART-01` (OPEN), [#327](ISSUE-0327.md) `P65-ART-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#328](ISSUE-0328.md) `P65-GD-01`, [#329](ISSUE-0329.md) `P65-ART-03`, [#330](ISSUE-0330.md) `P65-ART-04`
- **Integration point:** [#332](ISSUE-0332.md) `P65-GATE-01`
- **Downstream consumers (wait for this issue):** [#332](ISSUE-0332.md) `P65-GATE-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #326, #327.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author; asset groups reviewed group by group by a team member other than the generator, not sprite by sprite; no owner approval needed (D-52)
- [ ] Documentation updated: Art Bible v2 UI and FX sections (checklist)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Prompt, seed and parameters recorded for every generation batch (`art/pixellab/`)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0331.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `codex/331-ui-icons-vfx`. Reconciled with `master` through `fe304f5` including the merged #329 character pack.
- **PR:** [#365](https://github.com/TronkIshere/Luna-Dust/pull/365) merged Guard and Bleed. [#367](https://github.com/TronkIshere/Luna-Dust/pull/367) contains the remaining UI, icons, caster poses and VFX.
- **Last verified code:** #367 after the merge from `master`. The existing 83 skill animation IDs and eight phase-two variants remain with the approved HUD, icons and VFX. Recruits keep their own six-key combat sheets from #329.
- **Merged commit:** [`8a9f1f7`](https://github.com/TronkIshere/Luna-Dust/commit/8a9f1f7610fe1c8797c8132be1fbd49cb5928852) for #367 and issue closure. [`019e553`](https://github.com/TronkIshere/Luna-Dust/commit/019e553) shipped Guard and Bleed.
- **Work completed:** Replaced the remaining UI kit, loading vial, title, skill and item art and transient VFX. Retired 48 placeholder inventory rows in this issue's groups. Guard/Bleed continue to use their approved status playback.
- **Files changed:** Theme and screen presenters, indexed skill, pose, item and effect art, scoped inventory entries, generation records, Art Bible §8, Godot tests and captures.
- **Tests run and results:** `python scripts/ci/validate_local.py` passed all 12 groups on the Guard/Bleed base. After rebasing, the art, localization, rules, backend and Godot groups passed, including 462 palette-checked assets and Windows and Linux exports. `python scripts/ci/validate_coop_pair.py build/godot/windows --output build/art-review/coop-pair` passed with two packaged clients, including two reconciled settlements. Godot 4.7.2 captured [the four screens in both locales](../phases/evidence/P65_ART05_UI.png), [icons and caster poses](../phases/evidence/P65_ART05_ICON_AND_CAST.png) and [the loading vial and VFX](../phases/evidence/P65_ART05_LOADING_AND_VFX.gif). The capture runner checked keyboard focus, inventory rarity, attack VFX, failed prayer and a dedicated close-up pose. The [per-ID icon checklist](../phases/evidence/P65_ART05_ICON_CHECKLIST.md) covers all 43 skills and 26 Canto I items.
- **Packaged solo smoke:** The initial post-rebase run stalled in its second expedition. Its lone Dustreader could not outdamage an encounter of healing drummers. A fresh staging instance passed the same `python scripts/ci/validate_online_loop.py build/godot/windows --output build/art-review/fresh-solo` check with the same Windows export, all three settlements and zero ledger discrepancies.
- **Title and melee review follow-up:** The title D now uses the broken moon from the existing background plate. Melee actors slide to the defender during their wind-up in both camera views. Impact VFX are 15% larger and start on the contact keyframe, alongside the defender's reaction. Godot 4.7.2 passed `python scripts/ci/validate_local.py --godot-only`, including Windows and Linux exports. The rendered checks confirmed exact contact timing for Knight Strike and Rogue Backstab and captured the [broken moon title](../phases/evidence/P65_ART05_BROKEN_MOON_TITLE.png) and [melee sequence](../phases/evidence/P65_ART05_MELEE_CONTACT.gif).
- **Six-key combat follow-up:** The new [Art Bible contract](../../ART_BIBLE.md) applies to all 43 hero skills, 19 regular enemy skills and 21 boss skills. Transparent 3×2 body sheets use F04 for contact, release or peak activation. Boss timings follow the supplied move table. Eight shared skills use separate phase-two anatomy. The four phase transitions incorporate [new registered art keys](../../../art/pixellab/ui/boss_phase_keys.json) and use the approved second-phase idle on F06. The other clips repurpose the approved combat poses. Projectiles, ground strikes, target reactions and the Feed streams from Blighted party members run in presentation layers. See the [four phase changes in Godot](../phases/evidence/P65_ART05_SIXKEY_PHASES.gif) and the [transparent Uproot master](../phases/evidence/P65_ART05_UPROOT_SIXKEY.png).
- **AC status:** The project user approved the shown HUD, combat FX and animation, and loading vial as the art baseline. The post-merge local recheck passed the asset validator on 491 entries, the Godot foundation and export suite, all eight guest skills, all 87 class/recruit clips, 91 Canto I cinematic body rows and nine legacy action paths. The technical review is recorded on #367. The merged revision passed UI, persistent status FX and cinematic roster smoke tests.
- **Final interfaces and contracts:** `ui_art.json` maps pack IDs to icons, caster key frames, effect strips and screen assets. Real loading progress drives the fill and falling grains. Combat visuals follow the authoritative action and status events.
- **Known limitations / remaining work:** The packaged online evidence above covers its own recorded revision. Cross-issue acceptance belongs to #332.
- **Blockers:** None. #326 and #327 are closed and accepted.
- **Decisions made during execution:** Reused existing Phase 6.5 ImageGen outputs, tracked under `art/pixellab/ui/`. Guard and Bleed stay tied to status events. Added EN/VI labels for 18 Canto I skills without previous labels. No new audio assets or rules changes.
- **Downstream implications:** #331 is closed. The #332 gate still depends on #330.
- **Next exact action:** Use the merged #331 assets and the recorded tests when #330 is accepted and #332 can run.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0326.md, ISSUE-0327.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Integrated persistent Guard and Bleed cues, verified their playback lifecycle and rendered the two effects in Godot. |
| 2026-11-28 | Recorded all 12 passing validation groups and published the slice for review. |
| 2026-11-28 | Merged the approved Guard and Bleed slice and rendered the remaining UI, icons, keyframes and VFX in Godot. |
| 2026-11-28 | Recorded the approval of the existing art and reconciled #367 with the #329 character pack. Fixed six-key timing for hires and synchronized tactical and cinematic contact. |
| 2026-11-28 | Recorded the technical review, merged #367 as 8a9f1f7, and verified that #331 closed. HUD, persistent status FX and full cinematic roster smoke pass on the merged revision. |
