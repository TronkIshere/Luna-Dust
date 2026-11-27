<!-- issue-context
issue: 328
key: P65-GD-01
schema: 1
generated: 2026-11-26
-->
# Issue #328 — P65-GD-01: execution context

> Execution and handoff packet for [#328](https://github.com/TronkIshere/Luna-Dust/issues/328). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 328 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#328](https://github.com/TronkIshere/Luna-Dust/issues/328) |
| Title | [P65-GD-01] 6.5.3 Dynamic lighting — light sources, glow, cast shadows and per-scene ambient for sprites and backgrounds |
| Key | `P65-GD-01` |
| Phase | P65 — Refactor Assets ([plan](../phases/P6_5_REFACTOR_ASSETS.md)) |
| Workstream | Godot client |
| Type | implementation |
| Estimate | M (≤ 2 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **Owner ruling D-53 (2026-11-26):** lighting is the game's job. Everything the game lights is drawn **neutral-lit** (form shading only; no baked scene light, cast shadow, rim, glow halo or tint). #328 adds them at runtime; normal maps and occluders are derived by tools, never generated. UI and icons keep the fixed upper-left light.

> **Owner ruling D-52 (2026-11-26):** art-pixel density may rise (draw at 2× or more, show at the D-43 world size on the detail layer; icons at 2×). Generate with the fewest runs: the batch plan and density table are `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §6a–§6b, and the team may change them when that lowers cost. Phase 6.5 is done by team members; a team member reviews each asset group and the owner's approval is not needed.

D-50. Phase 6 light is a flat overlay per light band, so characters do not sit in their scene. Spec §4 already names Godot 2D lights and occluders; this issue builds them.
- **Expected result:** Scenes lit by real light sources that fall the same way on characters, props and backgrounds.
- **Contribution to the phase:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- **Feeds:** [#332](ISSUE-0332.md) `P65-GATE-01` (integration/acceptance checkpoint).

**Included**

- Light sources (moon/teal, warm lamp, glowing crystal, fire, skill flashes) as reusable scenes with colour, energy and falloff from the art bible v2
- Glow, cast shadows and occluders for walls and props; ambient per scene (CanvasModulate or equivalent)
- Sprite response: normal maps and light occluders **derived from the sprites by tools** (pxl normals/bump, alpha to occluder), emission from palette keys; nothing drawn or generated for lighting (D-53). Rim light and cast shadows of sprites are produced here at runtime
- The four light bands of the rules (bright, dim, dark, pitch; `RankedArena.LIGHT_BANDS`) drive the lighting instead of the flat overlay
- Settings: flicker reduction and distortion off keep working (GameSettings)

**Excluded**

- New art (6.5.4–6.5.6 supply it)
- Rule changes: light stays presentation, the rules state is untouched

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P65:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md)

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

- [#30](ISSUE-0030.md) `P1-ADR-01` — ADR-01: the recorded decision constrains this issue.
- [#31](ISSUE-0031.md) `P1-ADR-02` — ADR-02: the recorded decision constrains this issue.
- [#32](ISSUE-0032.md) `P1-ADR-03` — ADR-03: the recorded decision constrains this issue.
- [#67](ISSUE-0067.md) `P3-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#65](ISSUE-0065.md) `P3-GD-03` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#62](ISSUE-0062.md) `P3-GD-02` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#58](ISSUE-0058.md) `P3-GD-01` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.
- [#43](ISSUE-0043.md) `P2-GD-04` — same workstream (GD): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Paths named by the issue:**
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
  - `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` — EXISTS
  - `game/src/presentation/lighting/**` — PLANNED (not yet created)
  - `tools/art/ingest.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 328 --json state,title` and `gh api repos/{owner}/{repo}/issues/328/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/328-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/328-p65-gd-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Art bible v2 (from 6.5.1) and the shared palette (from 6.5.2) are binding for every asset. Tool: Pixel Lab through its MCP server, installed and run by a team member (D-53). Generated sheets go through `tools/art/ingest.py` before pxl fixes and validation (P6.5 plan §6c).
10. Issue guidance: Look up the Godot 4.7 2D lighting API with context7 before using it.
11. Issue guidance: Performance budget: the stress presentation test still meets its frame target.
12. Issue guidance: Phase rules: `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §11–§12.
13. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 328 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
14. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P65-GD-01] …" --body "Closes #328 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** `game/src/presentation/lighting/**`, light scenes, tests, captures (paths: `game/src/presentation/lighting/**`)
- **Modify (documentation):** `docs/TECHNICAL_ARCHITECTURE.md` presentation section.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0328.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A test scene with the three main light sources shows light, glow and cast shadow on a sprite and a background (captures) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 2 | Each light band produces a distinct, measured tone in combat and exploration (test) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | The rules state hash is unchanged with lighting on or off (presentation invariance test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Flicker reduction removes flicker from every light (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Frame time on the stress presentation test stays within its budget (measured) | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** A test scene with the three main light sources shows light, glow and cast shadow on a sprite and a background (captures) · Each light band produces a distinct, measured tone in combat and exploration (test) · The rules state hash is unchanged with lighting on or off (presentation invariance test) · Flicker reduction removes flicker from every light (test) · Frame time on the stress presentation test stays within its budget (measured)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#326](ISSUE-0326.md) `P65-ART-01` (OPEN), [#327](ISSUE-0327.md) `P65-ART-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#331](ISSUE-0331.md) `P65-ART-05`
- **Integration point:** [#332](ISSUE-0332.md) `P65-GATE-01`
- **Downstream consumers (wait for this issue):** [#329](ISSUE-0329.md) `P65-ART-03`, [#330](ISSUE-0330.md) `P65-ART-04`, [#332](ISSUE-0332.md) `P65-GATE-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #326, #327.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author; asset groups reviewed group by group by a team member other than the generator, not sprite by sprite; no owner approval needed (D-52)
- [ ] Documentation updated: `docs/TECHNICAL_ARCHITECTURE.md` presentation section
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Prompt, seed and parameters recorded for every generation batch (`art/pixellab/`)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0328.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `codex/328-scene-lighting`, based on `f153219`
- **PR:** [#362](https://github.com/TronkIshere/Luna-Dust/pull/362)
- **Last verified commit:** `6c26dd2` on master. The lighting paths match the reviewed head `072cbc6`. The shared validator also retains the Sanctuary trade test from the concurrent #308 merge. The full pre-merge run started from `f153219` with the `fdf936c` implementation already present in the worktree.
- **Merged commit:** [`6c26dd2`](https://github.com/TronkIshere/Luna-Dust/commit/6c26dd2340fd5059e9cb66941e2b9dee34c322c3)
- **Work completed:** Wired palette v2 into exploration and combat. Added shared light sources, ambient bands, soft shadows and actor normals.
- **Files changed:** Godot exploration room, ranked arena, shared scene lighting, the four approved hero SpriteFrames and their normal maps, scene lighting and expedition tests, architecture notes and visual evidence.
- **Tests run and results:** `python scripts/ci/validate_local.py` passed 12 groups including Godot 4.7.2, Windows and Linux exports, and three online expeditions whose results matched staging. `python scripts/ci/package_local.py --output build/review-328/windows` passed the packaged runtime smoke checks. `python scripts/ci/validate_expedition.py build/review-328/windows --output build/review-328/replay --case seed-11 --compare-lighting` passed both full extractions and Java replays. Both runs used 9 moves and 2 fights and returned hash `c554c2c6e5e2d3d8746c8ac0271be5f418526115ed0e7bee9a56cafad330a99d`. Regenerating the four hero normal atlases reproduced the tracked files byte for byte. After merge, `python scripts/ci/validate_local.py --godot-only` passed the master Godot suite and both exports.
- **AC status:** All five criteria verified in the requester-authorized self-review. [Map and combat bands](../phases/evidence/P65_GD01_LIGHTING.png) and [lighting comparison](../phases/evidence/P65_GD01_LIGHT_COMPARE.png) show the warm key, cold moonlight, crystal glow and cast shadows. `scene_lighting_test.gd` measures four distinct ambient values per scene and checks that reduced flicker steadies every active light. The paired packaged replay proves state hash parity. [120 stress frame samples](../phases/evidence/P65_GD01_FRAME_TIMINGS.json) show median 1.403 ms and p95 2.776 ms at 640×360 against a 16.667 ms budget.
- **Final interfaces and contracts:** Runtime lighting draws from `game/assets/art/palette.tres`. The four authoritative light bands select presentation energy. `--no-scene-lighting` is a validation-only argument used by the paired replay.
- **Known limitations / remaining work:** The measured timing applies to the local Intel Graphics Compatibility renderer at 640×360.
- **Blockers:** None. #326 and #327 are closed and accepted.
- **Decisions made during execution:** Generated technical normals deterministically from the approved source atlases. No new art generation or audio needs.
- **Downstream implications:** #329 and #330 have all GitHub prerequisites closed. Both can use the shared palette lights. #331 was unblocked by #327.
- **Next exact action:** #329 can proceed with the requested 10 regular enemy walks. #330 and #331 are also ready under GitHub's dependencies.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0326.md, ISSUE-0327.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Integrated the shared lighting into both gameplay scenes and rendered Godot evidence for the four bands, shadows and frame budget. |
| 2026-11-27 | Verified all 12 local check groups and the packaged lighting-on/off replay. Recorded the requester-authorized self-review in PR #362. |
| 2026-11-27 | Squash-merged PR #362, confirmed #328 closed as completed and reran the Godot suite and both exports on master. |
