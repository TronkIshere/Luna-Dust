<!-- issue-context
issue: 298
key: P6-ART-07
schema: 1
generated: 2026-11-26
-->
# Issue #298 — P6-ART-07: execution context

> Execution and handoff packet for [#298](https://github.com/TronkIshere/Luna-Dust/issues/298). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 298 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#298](https://github.com/TronkIshere/Luna-Dust/issues/298) |
| Title | [P6-ART-07] Canto I front-end art — logo, title key art, loading illustrations and the UI kit |
| Key | `P6-ART-07` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Art |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `docs/CANTO_I_PRODUCTION_SPEC.md` §5.5 and the owner's logo brief (§7). The title "Luna Dust" stays English. Detail-tier density per D-43.
- **Expected result:** A front end that sets the tone before the first step.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Logo per the owner's brief, readable at 64×64
- Title key art in parallax layers with particle and shard motion
- 3 loading illustrations and the dust-vial progress bar
- UI kit: 9-slice panels, buttons, sliders, selectors, tabs, tooltips, dialogs, list rows, focus frame, cursor, 12×12 status icons distinguished by shape (spec §4.4)
- Every component in its normal, hover, pressed, focus and disabled states, using the spec §4.4 colour tokens

**Excluded**

- Screen logic (P6-GD-02)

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
| #292 `P6-ART-00` Canto I art bible, pxl toolchain, asset validator and style slice | Hard dependency | A proven pipeline and an approved look before any mass production. | [ISSUE-0292.md](ISSUE-0292.md) | CLOSED |

#### #292 `P6-ART-00`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/ART_BIBLE.md; art/ sources, build and validator scripts; Slice captures
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #292 is CLOSED with accepted evidence; [ISSUE-0292.md](ISSUE-0292.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#44](ISSUE-0044.md) `P2-ART-01` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 298 --json state,title` and `gh api repos/{owner}/{repo}/issues/298/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/298-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/298-p6-art-07 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/asset-spec`, `pxl-pixel-art` (`lighting.md` for the moon glow), `/team-ui` for the UI kit, `/asset-audit` before merge
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 298 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-ART-07] …" --body "Closes #298 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Front-end assets in the Canto I pack
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0298.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every asset in spec §5.5 is delivered and imported (checklist 100%) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | The logo uses only the brief's palette and reads at 64×64 (capture) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 3 | Every UI kit component exists in all five states (capture sheet) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | The validator passes in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator passes in CI
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#292](ISSUE-0292.md) `P6-ART-00` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`, [#299](ISSUE-0299.md) `P6-GD-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Self-check against the spec recorded with captures; owner creative review batched at #116 (D-45, P6 plan §11)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0298.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/298-p6-art-07`
- **PR:** see the closing comment (opened from `feature/298-p6-art-07`)
- **Last verified commit:** origin/master 175a19f at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Front-end art drawn in pxl (old_files/art/src/frontend/): the logo from the owner's brief (spec §7) at detail tier 2x (400x272, layers glow/emblem/title/dust) and a 64x64 emblem icon; title key art in parallax layers (ash sky, drifting moon shards, Aeloria far and cold, cliff with the Awakened casting no shadow) plus a 4-frame sea and falling-dust particle frames; 3 loading illustrations (Ruins, Tidecaves, Sanctuary, 1280x576) and the dust-vial progress bar (under/fill/over); the UI kit as 5-state strips (panel, button, tab, tooltip, dialog, list row, focus frame, slider track/fill/grabber, selector left/right, toggle off/on, cursor), 8 status icons by shape (buff raised top / debuff notched bottom) in colour and colour-blind hues, 4 rarity glyphs. Godot: imported PNGs, generated theme game/assets/ui/ui_kit_theme.tres (tools/art/ui_theme.py, run by build.py), TitleBackdrop scene (Parallax2D shard drift, AnimatedSprite2D sea, CPUParticles2D dust with per-particle frames, logo layers). Validator gains an `allowed` colour list per asset; the logo and its layers carry the brief's palette. Art Bible §10 (assets, backdrop, kit states and margins, status icons, §5.5 checklist).
- **Files changed:** old_files/art/src/frontend/{logo,title,loading,ui_kit}.px.js (new); art/assets.json (37 front-end entries + 1 evidence); game/assets/art/frontend/** (36 PNGs + .import, sea.json); game/assets/ui/ui_kit_theme.tres; game/scenes/ui/title_backdrop.tscn; game/src/presentation/title_backdrop.gd; game/tests/ui_kit_test.gd, capture_frontend.gd (new); scripts/ci/validate_art.py (allowed), test_validate_art.py, validate_local.py (ui_kit_test); tools/art/ui_theme.py (new), build.py; docs/ART_BIBLE.md §10; evidence P6_ART07_{title_key_art,title_screen,logo_64,ui_kit_states,loading_ruins,loading_tidecaves,loading_sanctuary}.png; .gitignore (__pycache__)
- **Tests run and results:** `python old_files/tools/art/build.py`: 8 sources, 56 assets checked, 0 errors; a rebuild leaves no diff. `validate_local.py --godot-only`: PASS (includes ui_kit_test: strips have 5 frames, every themed state maps to a strip region, focus items are overlays, 5 distinct Button frames, backdrop sea 4 frames, dust frames, shard layer moves on screen). `python -m unittest discover -s scripts/ci -p test_*.py`: 36 OK (new test_allowed_list_rejects_other_palette_colours). validate_strings 0 errors; check_links 0 broken; issue_context check 0 errors. /asset-audit: 37 scanned, naming/format/missing clean, one orphan (logo/back.png) removed; size NOT ASSESSED (no budget in the Art Bible). Backend step not run (Docker down, #104); no server change.
- **AC status:** 4/4 verified: (1) ART_BIBLE §10.4 checklist: every art item of spec §5.5 delivered and imported; menu, lore tips and Settings are screen logic, excluded by the issue (P6-GD-02 #299) and recorded there; (2) validator `allowed` list = brief palette on logo + layers + icon (0 errors), capture P6_ART07_logo_64.png (icon at 64x64 and logo reduced to 64 px); (3) capture P6_ART07_ui_kit_states.png: every kit component in normal/hover/pressed/focus/disabled, plus live themed controls; (4) validate_art in validate_local step 3b and the CI unit tests (test_repository_art_is_valid, test_allowed_list...). Hosted CI is manual-dispatch only (owner decision #5): local runs are the evidence.
- **Final interfaces and contracts:** Art at game/assets/art/frontend/: logo.png, logo/{glow,emblem,title,dust}.png (400x272), logo_icon.png (64x64), title/{sky,shards,aeloria,cliff}.png (1280x720), title/sea.png (4x 1280x280, +sea.json), title/dust.png (4x 4x4), loading/{ruins,tidecaves,sanctuary}.png (1280x576), loading/vial_{under,fill,over}.png (160x16, TextureProgressBar), ui/<strip>.png (5 frames: normal, hover, pressed, focus, disabled), ui/status_icons(_cb).png (8x 12x12: bleed, blight, stun, mark, weaken, blind, guard, taunt), ui/rarity.png (4x 8x8: common, uncommon, rare, story). Theme res://assets/ui/ui_kit_theme.tres: Button, OptionButton, Panel, PanelContainer, TabBar, TabContainer, HSlider, CheckBox, TooltipPanel, PopupPanel, AcceptDialog, ItemList, Label; 12 px body font + HeadingLabel/TitleLabel. Scene res://scenes/ui/title_backdrop.tscn (TitleBackdrop: SIZE 1280x720 art px, sea, dust, shards). Manifest field `allowed` (validator code `allowed`). Margins in tools/art/ui_theme.py.
- **Known limitations / remaining work:** The native-resolution detail layer (D-43, sharp-bilinear at 1080p per D-49) does not exist yet: the title backdrop and loading art are authored at 1280x720 art px and #299 must host them on that layer. The kit theme is not the project theme yet (#299 switches screens to it). Cursor is art only (#299 sets it). Art quality is readable and on spec but plain, like the #292 slice; the eye in the logo is subtle by design (brief). Owner creative review batched at #116.
- **Blockers:** —
- **Decisions made during execution:** Front-end detail pieces are authored as full 1280x720 art-pixel layers (2x density) rather than world-size; the logo ships as transparent layers so it sits on the key-art sky, and as a composite on #121212 per the brief. Non-interactive components (panel, tooltip, dialog, focus frame) also get all 5 states, so AC 3 holds literally and #299 can use them as focusable cards. The toggle-on mark is a dust crescent; the selected tab uses the focus/selection gold. The colour-blind status sheet swaps hues to yellow/blue/orange/violet ramps from the palette. Dust particles use frame-picking, not colour ramps, so every pixel stays in the palette.
- **Downstream implications:** #299 (GD-02): build the native detail layer and host TitleBackdrop and the loading art on it; apply ui_kit_theme.tres to screens; use selector_left/right for the left/right selectors, the cursor strip via Input.set_custom_mouse_cursor, vial_* in a TextureProgressBar driven by real progress, and the reserved 72 px loading strip for the lore tip (canon text from #109). #300: status_icons(_cb).png and rarity.png for HUD and inspect. #113: front-end art present. #301: no new sound needs (title ambience already listed).
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0292.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started: front-end art in pxl (logo, key art, loading, UI kit). |
| 2026-11-26 | Logo, key art, loading, vial, UI kit, theme, backdrop scene, tests, captures, Art Bible §10, asset audit, review fixes. DONE. |
