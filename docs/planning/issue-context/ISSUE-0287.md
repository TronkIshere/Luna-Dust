<!-- issue-context
issue: 287
key: P6-LOC-01
schema: 1
generated: 2026-11-26
-->
# Issue #287 — P6-LOC-01: execution context

> Execution and handoff packet for [#287](https://github.com/TronkIshere/Luna-Dust/issues/287). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 287 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#287](https://github.com/TronkIshere/Luna-Dust/issues/287) |
| Title | [P6-LOC-01] Bilingual text pipeline — EN default and VI string tables, language switch, Vietnamese-capable pixel font |
| Key | `P6-LOC-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Localisation |
| Type | implementation |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** D-42: English is the default and Vietnamese the second language. D-43: a pixel font with full Vietnamese at a 12 px body line. Lore XIII-G's 8 px font cannot fit stacked Vietnamese marks.
- **Expected result:** Every player-facing string comes from EN/VI tables, the language switches at runtime, and both languages render crisply.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- String-table format and ID conventions shared by client and content packs
- Language setting (default EN), persisted
- Font: a licensed pixel font with verified Vietnamese coverage, or glyphs drawn with pxl; 12/16/24 px
- Coverage and overflow tests: every Vietnamese letter renders; no string overflows its box in either language

**Excluded**

- Writing the text (P6-NAR-02)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md)

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #102 `P6-GATE-ENTRY` P6 entry check — G1 passed, online loop and pack conventions validated, decisions recorded | Phase gate | Verify the P6 entry criteria before any production work starts. | [ISSUE-0102.md](ISSUE-0102.md) | OPEN |
| #285 `P6-DEC-38` Record the Canto I gameplay and production rulings (D-38…D-42, D-45, D-47) | Hard dependency | The rulings are recorded, the affected documents agree, and downstream issues can rely on them. | [ISSUE-0285.md](ISSUE-0285.md) | CLOSED |
| #286 `P6-DEC-43` Decide the Canto I presentation spec — grid, sprite sizes, font, detail tier, combat staging, visual distinctiveness (D-43, D-44, D-46) | Hard dependency | One presentation spec that the art, UI and localisation work builds on. | [ISSUE-0286.md](ISSUE-0286.md) | CLOSED |

#### #102 `P6-GATE-ENTRY`

- **Why required:** Phase entry: the previous phase's exit evidence (decisions, contracts, artifacts) must be accepted.
- **Outputs needed:** Entry record in the P6 plan
- **Decisions/contracts it establishes:** Phase exit evidence and every decision/contract recorded during that phase.
- **Check before starting:** #102 is CLOSED with accepted evidence; [ISSUE-0102.md](ISSUE-0102.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #285 `P6-DEC-38`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Decision rows and `docs/CANTO_I_PRODUCTION_SPEC.md` §2–§3
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #285 is CLOSED with accepted evidence; [ISSUE-0285.md](ISSUE-0285.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #286 `P6-DEC-43`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** GDD §10 and ART_PIPELINE.md updated to the spec
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #286 is CLOSED with accepted evidence; [ISSUE-0286.md](ISSUE-0286.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
  - `docs/TECHNICAL_ARCHITECTURE.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 287 --json state,title` and `gh api repos/{owner}/{repo}/issues/287/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/287-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/287-p6-loc-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
10. Issue guidance: **Skills:** `/localize` (string tables, hard-coded string scan, overflow), the godot-specialist agent; use the context7 MCP for current Godot TranslationServer and font APIs
11. Issue guidance: Skill rules for this phase: P6 plan §12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 287 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-LOC-01] …" --body "Closes #287 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/TECHNICAL_ARCHITECTURE.md`.
- **Create / deliver:** String tables and loader; Font resources with licence record
- **Modify (documentation):** docs/TECHNICAL_ARCHITECTURE.md (localisation).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0287.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Switching language changes all visible text without a restart | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | A glyph test renders every Vietnamese precomposed letter at 12 and 16 px (capture) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 3 | The overflow test passes for every string in both languages | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | The title "Luna Dust" renders in English in both languages | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 5 | Automated tests for the new behaviour pass in CI (link) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** A glyph test renders every Vietnamese precomposed letter at 12 and 16 px (capture) · The overflow test passes for every string in both languages
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#102](ISSUE-0102.md) `P6-GATE-ENTRY` (OPEN), [#285](ISSUE-0285.md) `P6-DEC-38` (CLOSED), [#286](ISSUE-0286.md) `P6-DEC-43` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#109](ISSUE-0109.md) `P6-NAR-02`, [#113](ISSUE-0113.md) `P6-INT-01`, [#299](ISSUE-0299.md) `P6-GD-02`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #102.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/TECHNICAL_ARCHITECTURE.md (localisation)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0287.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/287-p6-loc-01`
- **PR:** see the closing comment (opened from `feature/287-p6-loc-01`)
- **Last verified commit:** origin/master fafb145 at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** String-table format `luna-strings-v1` and ID conventions (client `ui.<screen>.<name>`, content `<pack>:<area>.<name>`); `Loc` autoload + `Localization` class (game/src/i18n/loc.gd): loads tables into Godot Translations, static set_language/language (persisted in user://settings.cfg [general] language, default EN), `display(id)` for content names. Every player-facing string in game/src (QA drivers excluded) and game/scenes moved to IDs: 274 `ui.` IDs and 274 `core:` content names, each in EN and VI. Formatted texts re-render on NOTIFICATION_TRANSLATION_CHANGED. Language selector in the Settings panel. Fonts: Ark Pixel 12 px (body; titles 24 px) and GNU Unifont 16 px (headings, fallback), both OFL 1.1, subset by tools/fonts/subset_fonts.py, imported without antialiasing; theme default 12 px, type variations HeadingLabel and TitleLabel; font sizes below 12 removed. Title label "Luna Dust" on the boot menu, never translated.
- **Files changed:** game/src/i18n/loc.gd (new); game/i18n/ui.{en,vi}.json, ui.boxes.json, core.{en,vi}.json (new); game/assets/fonts/** (fonts, .import, body_12.tres, heading_16.tres, LICENSES.md, OFL texts); game/assets/ui/panel_theme.tres; game/project.godot (autoload, theme, fallback locale); 14 scripts in game/src; 9 scenes in game/scenes; game/tests/i18n_test.gd, capture_glyphs.gd, capture_language.gd (new) and 5 updated tests; scripts/ci/validate_strings.py + test_validate_strings.py (new), validate_local.py (step 3c, i18n test); tools/fonts/subset_fonts.py; docs/TECHNICAL_ARCHITECTURE.md §2.1; evidence P6_LOC01_glyphs.png, P6_LOC01_language_switch.png; ISSUE-0318.md (follow-up)
- **Tests run and results:** `validate_local.py --godot-only`: PASS (i18n: 334 glyphs in 2 fonts, 546 strings in both languages inside their boxes, runtime switch changed every visible translatable text in 7 scenes, title in both languages). `python -m unittest discover -s scripts/ci -p test_*.py`: 34 OK. `validate_strings.py`: 547 IDs, 0 errors. `check_links.py`: 0 broken. `issue_context.py check --offline`: 0 errors. Pre-existing flaky check found (presentation_queue_test flicker, fails 1 in 2 on master too) → #318. Backend step not run (Docker down, #104); no server change.
- **AC status:** 5/5 verified: (1) i18n_test runtime switch + capture P6_LOC01_language_switch.png; (2) capture P6_LOC01_glyphs.png (all 134 Vietnamese letters at 12 and 16 px) + glyph coverage check; (3) i18n_test overflow, 546 strings, both languages; (4) i18n_test title check (boot title in EN and VI) + validate_strings `title` rule; (5) i18n_test and test_validate_strings in validate_local / CI unit tests.
- **Final interfaces and contracts:** Table: `{"format": "luna-strings-v1", "pack", "locale": "en"|"vi", "strings": {id: text}}`; client tables game/i18n/<pack>.<locale>.json; Canto packs ship content/cantos/<dir>/strings/<locale>.json and load them with `Loc.load_table(path)` (pack `canto1`, IDs `canto1:<area>.<name>`). Boxes: game/i18n/ui.boxes.json `{"boxes": {id: {w, lines, font: body|heading|title, args?}}}`. API: `Localization.set_language(code, persist)`, `Localization.language()`, `Localization.display(id)` (core:<id>, numbered ids), `Localization.TITLE`, `Localization.LANGUAGES`; static Control text = ID (auto-translated); formatted = `tr(id) % args` + re-render on NOTIFICATION_TRANSLATION_CHANGED. Fonts: res://assets/fonts/body_12.tres, heading_16.tres; theme variations HeadingLabel (16), TitleLabel (24). Checks: validate_strings.py codes format, id, parity, empty, placeholder, title, box, hardcoded.
- **Known limitations / remaining work:** Ark Pixel lacks ✦ (Story rarity glyph); it renders from the Unifont fallback, so #298 should draw the rarity glyphs as UI-kit icons. Short-lived cues, barks and banners keep the language they were shown in until they fade. Content names of the prototype core pack ship with the client (game/i18n/core.*); Canto content names come with their packs (#289, #109). Vietnamese text is Claude's translation; owner review batched at #116.
- **Blockers:** —
- **Decisions made during execution:** Fonts: Ark Pixel 12 px (Ark's 16 px build has no Vietnamese) + GNU Unifont 16 px for headings, both OFL; titles are the 12 px font at ×2. Tables are runtime JSON (content packs load the same way), not Godot's import-time CSV. `Localization` is a class with static API because test scripts compile scenes before autoloads exist. Class-prefixed core skill and gear names keep the short English forms the HUD showed before.
- **Downstream implications:** #109: write dialogue, readables and barks as luna-strings-v1 tables with `canto1:` IDs, EN and VI, and boxes for UI-shown lines. #289: item names and lore as `canto1:item.<id>.name/.lore` strings. #299 Settings: move the Language selector into Settings › Language (today in the existing panel). #298: draw rarity glyphs as icons (✦ missing from the body font). #300/#110: new UI text uses IDs and boxes; the validator fails on hard-coded literals. #301: no new sound needs.
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0102.md, ISSUE-0285.md, ISSUE-0286.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Fonts, tables, Loc, migration of all client UI strings to EN/VI (548 IDs), Settings language selector, validators and tests, captures. Follow-up #318 (pre-existing flaky test). DONE. |
