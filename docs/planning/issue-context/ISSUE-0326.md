<!-- issue-context
issue: 326
key: P65-ART-01
schema: 1
generated: 2026-11-26
-->
# Issue #326 — P65-ART-01: execution context

> Execution and handoff packet for [#326](https://github.com/TronkIshere/Luna-Dust/issues/326). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 326 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#326](https://github.com/TronkIshere/Luna-Dust/issues/326) |
| Title | [P65-ART-01] 6.5.1 Art Bible v2 — one document for characters, three-quarter view, lighting and the asset inventory with generation groups |
| Key | `P65-ART-01` |
| Phase | P65 — Refactor Assets ([plan](../phases/P6_5_REFACTOR_ASSETS.md)) |
| Workstream | Art |
| Type | content |
| Estimate | M (≤ 2 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **Owner ruling D-53 (2026-11-26):** lighting is the game's job. Everything the game lights is drawn **neutral-lit** (form shading only; no baked scene light, cast shadow, rim, glow halo or tint). #328 adds them at runtime; normal maps and occluders are derived by tools, never generated. UI and icons keep the fixed upper-left light.

> **Owner ruling D-52 (2026-11-26):** art-pixel density may rise (draw at 2× or more, show at the D-43 world size on the detail layer; icons at 2×). Generate with the fewest runs: the batch plan and density table are `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §6a–§6b, and the team may change them when that lowers cost. Phase 6.5 is done by team members; a team member reviews each asset group and the owner's approval is not needed.

Owner ruling D-50 (2026-11-26): every Phase 6 asset is a placeholder. Backgrounds are flat with few layers, characters are flat colour masses with no material shading, cast shadow or rim light, and every pose comes from one body template. Phase 6.5 replaces them with detailed art made with Pixel Lab (MCP). This issue writes the single specification every later 6.5 issue follows. It must be finished before any other 6.5 issue starts.
- **Expected result:** One art bible that a generation run can follow without asking: who each character is and how they look, how the camera and light work, and which assets are generated together.
- **Contribution to the phase:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- **Feeds:** [#332](ISSUE-0332.md) `P65-GATE-01` (integration/acceptance checkpoint).

**Included**

- Rewrite `docs/ART_BIBLE.md` as v2 (the v1 placeholder sections §9–§13 move to an appendix marked superseded)
- Per character (the Awakened, the 5 classes and their 2 recruit variants each, Julian, Alice, the dust merchant, the old woman, the child, the 5 Sanctuary keepers, every Canto I enemy and boss): short lore biography (Lore Bible + `docs/canon/CANTO_I_PLAN.md`), build and silhouette, costume layer by layer with materials, small details (dirt, scars, accessories), stance and temperament, and the required expressions (at least steady, pain, exhausted, determined, afraid, dying; more where the plan needs them)
- Three-quarter view rules: facing convention, character-to-environment scale, horizon line, and the neutral-lit drawing rule (D-53: cast shadows are runtime, never drawn); exploration stays close three-quarter top-down and combat stays the side-view layered stage (D-46)
- Runtime lighting rules per scene for #328: light sources (moonlight/teal, warm lamps, glowing crystal), direction, colour, falloff, cast shadow, rim light, glow, and how dynamic light falls on neutral-lit sprites (D-53); which palette keys are emissive
- Phase 6 weakness audit: for each inventory group, the concrete weaknesses of the current placeholder (from captures and the §M notes of #107, #292, #293, #294, #295, #296, #297, #298) and how its batch fixes them
- Inventory of every current asset in `art/assets.json`, sorted into groups: characters, backgrounds/scenes, props, FX/light, UI, title/emblem; for each group the generation batches (one generate/sheet/atlas per batch) and the record format for prompt, seed and parameters
- Pixel Lab MCP: the installed server's tools and limits (canvas sizes, directions, animation, palette input) recorded from the server itself, and how each D-43 size (32×32 tiles, 32×48 map sprites, 144–160 px combat sprites, 640×272 stages, 12 px UI grid) is produced within them
- Add `"placeholder": true` to every Phase 6 entry in `art/assets.json` and make `scripts/ci/validate_art.py` report the placeholder count
- Start the generation batches from the P6.5 plan §6a batch plan and §6b density table (D-52); add a `"density"` field to `art/assets.json` and teach `scripts/ci/validate_art.py` and the presenter to scale 2× assets to their world size
- Fold the Phase 6 specs `docs/art/specs/skills.md`, `enemies.md` and `items.md` (from #294, #295, #297) into the inventory and the generation batches; the bible links them rather than copying them

**Excluded**

- Producing final art (6.5.4–6.5.6)
- The palette file (6.5.2) and the lighting code (6.5.3)
- Changing a decided size, grid or view (D-43, D-46): that needs an owner ruling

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
| #294 `P6-ART-03` Canto I skill art — 47 skill icons, caster key frames and the shared VFX library | Hard dependency | Combat can be played and tested with shared placeholders, and every skill has a detailed art spec that #331 (Phase 6.5) generates from. | [ISSUE-0294.md](ISSUE-0294.md) | CLOSED |
| #295 `P6-ART-04` Canto I enemy and boss art — 8–10 enemy types and four two-rank bosses | Hard dependency | Combat and the visible-foe chase can be played and tested with shared placeholders, and every enemy and boss has a detailed art spec that #329 (Phase 6.5) generates from. | [ISSUE-0295.md](ISSUE-0295.md) | CLOSED |
| #297 `P6-ART-06` Canto I item icons — 20–25 icons for the first item stage | Hard dependency | The inventory can be played and tested with shared placeholder icons, and every item has a detailed art spec that #331 (Phase 6.5) generates from. | [ISSUE-0297.md](ISSUE-0297.md) | CLOSED |

#### #294 `P6-ART-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** The shared placeholders and the skill-to-placeholder mapping; `docs/art/specs/skills.md`
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #294 is CLOSED with accepted evidence; [ISSUE-0294.md](ISSUE-0294.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #295 `P6-ART-04`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** The shared placeholders and the enemy-to-placeholder mapping; `docs/art/specs/enemies.md`
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #295 is CLOSED with accepted evidence; [ISSUE-0295.md](ISSUE-0295.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #297 `P6-ART-06`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** The shared placeholder icons and the item-to-icon mapping; `docs/art/specs/items.md`
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #297 is CLOSED with accepted evidence; [ISSUE-0297.md](ISSUE-0297.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#293](ISSUE-0293.md) `P6-ART-02` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#292](ISSUE-0292.md) `P6-ART-00` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#44](ISSUE-0044.md) `P2-ART-01` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/ART_BIBLE.md` — EXISTS
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/art/specs/skills.md` — EXISTS
  - `docs/canon/CANTO_I_PLAN.md` — EXISTS
  - `docs/canon/LORE_BIBLE_CANTO_I.md` — EXISTS
  - `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` — EXISTS
  - `scripts/ci/validate_art.py` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 326 --json state,title` and `gh api repos/{owner}/{repo}/issues/326/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/326-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/326-p65-art-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Art bible v2 (from 6.5.1) and the shared palette (from 6.5.2) are binding for every asset. Tool: Pixel Lab through its MCP server, installed and run by a team member (D-53). Generated sheets go through `tools/art/ingest.py` before pxl fixes and validation (P6.5 plan §6c).
9. Issue guidance: Sources: `docs/canon/LORE_BIBLE_CANTO_I.md`, `docs/canon/CANTO_I_PLAN.md`, `docs/CANTO_I_PRODUCTION_SPEC.md` §4–§5, decisions D-43, D-44, D-46, D-50.
10. Issue guidance: Spirit only: atmosphere and depth. Prompts and the bible never name or copy another game, its characters or its assets (D-44).
11. Issue guidance: Cost rules for the whole phase: generate by group, never sprite by sprite; record prompt, seed and parameters for every group; review by group.
12. Issue guidance: Phase rules: `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §11–§12.
13. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 326 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
14. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P65-ART-01] …" --body "Closes #326 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** `docs/ART_BIBLE.md` v2; `art/pixellab/README.md` (record format and batch list); `art/assets.json` with placeholder flags; validator placeholder report (paths: `docs/ART_BIBLE.md`)
- **Modify (documentation):** `docs/ART_BIBLE.md` v2, `art/pixellab/README.md`.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0326.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every character in the inventory has a complete card (biography, build, silhouette, costume layers and materials, details, expressions) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | The view, scale and horizon rules, the neutral-lit drawing rule and the per-scene runtime lighting rules are written with a reference sketch or capture for each | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 3 | Every inventory group lists the Phase 6 weaknesses it fixes, with evidence (capture or §M quote) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | Every asset in `art/assets.json` is assigned to exactly one generation batch (checked by a script against the manifest) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | The Pixel Lab tool limits are recorded from the installed MCP server and every D-43 size has a production route within them | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | The validator reports the placeholder count in CI and the current count equals the number of Phase 6 assets | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator reports the placeholder count in CI and the current count equals the number of Phase 6 assets
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#294](ISSUE-0294.md) `P6-ART-03` (CLOSED), [#295](ISSUE-0295.md) `P6-ART-04` (CLOSED), [#297](ISSUE-0297.md) `P6-ART-06` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#332](ISSUE-0332.md) `P65-GATE-01`
- **Downstream consumers (wait for this issue):** [#327](ISSUE-0327.md) `P65-ART-02`, [#328](ISSUE-0328.md) `P65-GD-01`, [#329](ISSUE-0329.md) `P65-ART-03`, [#330](ISSUE-0330.md) `P65-ART-04`, [#331](ISSUE-0331.md) `P65-ART-05`, [#332](ISSUE-0332.md) `P65-GATE-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author; asset groups reviewed group by group by a team member other than the generator, not sprite by sprite; no owner approval needed (D-52)
- [ ] Documentation updated: `docs/ART_BIBLE.md` v2, `art/pixellab/README.md`
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Prompt, seed and parameters recorded for every generation batch (`art/pixellab/`)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0326.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `codex/326-art-bible-v2`, updated to `master` at `b065030`
- **PR:** [#359](https://github.com/TronkIshere/Luna-Dust/pull/359)
- **Last verified commit:** `6214d21` on `master`. The delivered #326 files match review head `00dd782`, with runtime validation on `e5b4af3`.
- **Merged commit:** [`6214d21`](https://github.com/TronkIshere/Luna-Dust/commit/6214d215ed8a9ca7b6e0df003a29ebbacceee194)
- **Work completed:** Verified GitHub's native dependencies #294, #295 and #297 are closed. Consolidated gothic comic pixel direction, the approved lead proportions, camera and depth, D-53 scene lighting, species and equipment continuity, character cards, and the horizontal loading vial direction into Art Bible v2. Recorded the known Phase 6 gaps against baseline captures and assigned one batch to every manifest entry. Verified the tool limits through the live PixelLab MCP schema and connected the source density rule to title and loading presentation.
- **Files changed:** `docs/ART_BIBLE.md`, `art/pixellab/README.md`, `art/assets.json`, `scripts/ci/validate_art.py`, `scripts/ci/test_validate_art.py`, the frontend detail presentation and its tests, and this handoff.
- **Tests run and results:** See the validation section below.
- **AC status:** Reviewed and accepted under the requester's instruction to self-review and close completed work. The Art Bible and linked references cover AC 1–3. The inventory and local validator cover AC 4 and AC 6. The live PixelLab schema audit and D-43 production routes cover AC 5.
- **Final interfaces and contracts:** `art-manifest-v2` requires one nonempty `batch` per unique path. Optional positive integer `density` defaults to 1. The validator checks that both cell dimensions divide evenly and prints the placeholder count.
- **Known limitations / remaining work:** Recruit stances and secondary NPC attire are visual briefs for later production. PixelLab mode and canvas limits came from the configured endpoint's live tool schemas. Account-specific entitlement was outside the schema check. The approved lead SpriteFrames use their existing runtime paths and source register.
- **Blockers:** None. GitHub records #326 as closed and completed. #327 is ready. The remaining issues follow their own prerequisites.
- **Decisions made during execution:** Flag the 241 runtime paths from the Phase 6 art baseline at `3ba02b1`. The 16 baseline evidence images use their own batch. Density records the source pixel tier. The title and loading art convert source pixels to world pixels through DetailLayer.
- **Downstream implications:** Use the batch IDs and D-53 lighting rules once each consuming issue is ready. Each replacement can clear its flag once the asset or fallback is replaced or the former path retires. After #329 is ready, add map walks for all ten regular enemies and render them in Godot. After #331 is ready, add Guard and Bleed effects on the affected unit for their authoritative remaining turns, capture application through expiry in Godot, and implement the horizontal vial fill.
- **Next exact action:** #327 can use the Art Bible v2 material and lighting inputs.
- **Recommended next-session reading list:** The [Art Bible](../../ART_BIBLE.md), [production inventory](../../../art/pixellab/README.md), and the accepted prerequisite handoffs above.

#### Validation

- `python scripts/ci/validate_art.py` passed for 342 assets with 0 errors. It reports 241 placeholder flags, matching all runtime paths from the Phase 6 baseline.
- `python -m unittest discover -s scripts/ci -p test_validate_art.py -v` passed all seven tests, including the v2 inventory and density checks.
- `python scripts/ci/check_art_specs.py` passed for 43 skills, 14 enemies and bosses, and 26 items.
- `python scripts/ci/check_links.py` and `python scripts/planning/issue_context.py check --issue 326 --offline` passed.
- On `e5b4af3`, `python scripts/ci/validate_local.py` passed the first ten steps including Java, backend and staging health. The initial Godot run used an existing local playtest preference, which caused the foundation test to enter a consent branch during scene teardown. Re-running the same final two steps with an isolated Windows AppData profile passed Godot 4.7.2 tests, Windows and Linux exports, and three online expeditions with matching client and database results.
- The frontend regression test verified the 2× title and loading illustrations occupy 640×360 and 640×288 world pixels.
- See [PR #359](https://github.com/TronkIshere/Luna-Dust/pull/359) for the check summaries and scope.

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Confirmed all hard prerequisites are closed and prepared Art Bible v2 and the Phase 6 baseline audit on the #326 review branch. |
| 2026-11-27 | Aligned the branch with current master, audited the live PixelLab schema and verified the detail-layer sizing in the frontend. |
| 2026-11-27 | Completed requester-directed self-review. Squash-merged PR #359, matched the delivered files on master to the reviewed head, and confirmed GitHub closed #326 as completed. |
