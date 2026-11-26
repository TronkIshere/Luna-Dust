<!-- issue-context
issue: 109
key: P6-NAR-02
schema: 1
generated: 2026-11-26
-->
# Issue #109 — P6-NAR-02: execution context

> Execution and handoff packet for [#109](https://github.com/TronkIshere/Luna-Dust/issues/109). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 109 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#109](https://github.com/TronkIshere/Luna-Dust/issues/109) |
| Title | [P6-NAR-02] Canto I dialogue, readables, barks and quest steps in EN and VI as ID-keyed data |
| Key | `P6-NAR-02` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Narrative |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The prologue dialogue A–D and the journal are canon (Lore XVII–XVIII). Claude drafts the rest from the planning page and translates the canon to English. The owner approves (D-45).
- **Expected result:** All Canto I text is present as data in both languages and referenced by ID.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Prologue dialogue A–D, the merchant, the villagers and the journal
- Sanctuary NPC lines, region events, curios, boss lines, recruit barks by Temperament and stress tier
- Readables and loading-screen lore tips
- Quest steps and flags

**Excluded**

- Item lore (P6-RL-03)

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
| #103 `P6-NAR-01` Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook | Hard dependency | A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. | [ISSUE-0103.md](ISSUE-0103.md) | OPEN |
| #104 `P6-DATA-01` Canto I content pack setup on the validated conventions (manifest, namespaces, activation) | Hard dependency | An empty but valid Canto I pack wired into validation and activation. | [ISSUE-0104.md](ISSUE-0104.md) | OPEN |
| #287 `P6-LOC-01` Bilingual text pipeline — EN default and VI string tables, language switch, Vietnamese-capable pixel font | Hard dependency | Every player-facing string comes from EN/VI tables, the language switches at runtime, and both languages render crisply. | [ISSUE-0287.md](ISSUE-0287.md) | OPEN |

#### #103 `P6-NAR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/canon/CANTO_I_PLAN.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #103 is CLOSED with accepted evidence; [ISSUE-0103.md](ISSUE-0103.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #104 `P6-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** content/cantos/canto_01 skeleton
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #104 is CLOSED with accepted evidence; [ISSUE-0104.md](ISSUE-0104.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #287 `P6-LOC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** String tables and loader; Font resources with licence record
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #287 is CLOSED with accepted evidence; [ISSUE-0287.md](ISSUE-0287.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#96](ISSUE-0096.md) `P5-ADR-04B` — ADR-04: the recorded decision constrains this issue.
- [#15](ISSUE-0015.md) `P1-NAR-R6` — same workstream (NAR): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 109 --json state,title` and `gh api repos/{owner}/{repo}/issues/109/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/109-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/109-p6-nar-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/team-narrative` for writing, `/localize` for string extraction and the VI/EN tables, `/consistency-check` before merge
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 109 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-NAR-02] …" --body "Closes #109 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Narrative data in the Canto I pack, EN and VI
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0109.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every dialogue/quest ID referenced in content resolves (validation) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Every string exists in EN and VI (validation) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Every planned beat is present (checklist against the planning page) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 4 | Text: self-review recorded against the spec checklist; owner review batched at #116 (delegation, P6 plan §11) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#103](ISSUE-0103.md) `P6-NAR-01` (OPEN), [#104](ISSUE-0104.md) `P6-DATA-01` (OPEN), [#287](ISSUE-0287.md) `P6-LOC-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #103, #104, #287.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0109.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/109-canto1-narrative`
- **PR:** see the closing comment on #109 (squash merge of the PR that carries this §M)
- **Last verified commit:** branch head (see the final report), rebased on origin/master 600f53e
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #109)
- **Work completed:** All Canto I narrative text as ID-keyed data in `content/cantos/canto_01/narrative/` (format `luna-narrative-v1`): prologue dialogues A–D, merchant, whisper, villagers and the other prologue scenes (17), Sanctuary scenes (6), Ruins and Tidecaves set pieces, ending and Canto II hook (12), keeper line sets (6 keepers, 64 lines), boss stage text (4 bosses, 18), recruit barks (4 Temperaments × calm/uneasy/distressed/fraying/breaking, 120), readables (13, incl. `torn_page`), journal (XVII scenes 1–6 canon + 6 Canto entries), loading lore tips (16), region events (4), curios (10), quests (6, 24 steps), Canto flags (14), speakers (18). 543 strings in EN and VI, added to `game/i18n/canto1.{en,vi}.json`. New validator `scripts/ci/validate_narrative.py` (+ unit tests), run by validate_local step 3e. Beat checklist and spec self-review: `docs/canon/CANTO_I_NARRATIVE_CHECKLIST.md`.
- **Files changed:** content/cantos/canto_01/narrative/*.json (14 new); content/cantos/canto_01/README.md (strings rule); game/i18n/canto1.en.json, canto1.vi.json (new; #289 adds item strings to the same tables); scripts/ci/validate_narrative.py, test_validate_narrative.py (new); scripts/ci/validate_local.py (step 3e); docs/canon/CANTO_I_NARRATIVE_CHECKLIST.md (new); this §M.
- **Tests run and results:** `python scripts/ci/validate_narrative.py`: 251 IDs, 543 strings, 0 errors. `python -m unittest discover -s scripts/ci -p test_*.py`: 48 OK. `python scripts/ci/validate_strings.py`: 1160 IDs in 3 packs, 0 errors. `python scripts/ci/validate_packs.py`: 0 errors. `python scripts/ci/check_links.py`: 0 broken. `python scripts/ci/check_art_specs.py`: 0 errors. Godot `--script res://tests/i18n_test.gd`: PASS (686 strings in boxes; canto1 strings load). Trial merge with origin/feature/106-prologue-sanctuary-layout and origin/feature/289-canto1-items-lore (tables regenerated over #289's): validate_narrative 0 errors (triggers.json dialogue/scene/readable refs and FLAG_* resolve), validate_strings 0 errors, validate_packs 0 errors. Full validate_local not run (brief).
- **AC status:** 4/4 verified locally: (1) every dialogue/quest/readable/flag ID referenced in content resolves: validate_narrative `ref`/`flag` + test_validate_narrative seeded cases; (2) every string exists in EN and VI: validate_narrative `string` + validate_strings parity; (3) every planned beat present: validate_narrative `beat` (B01–B31 read from CANTO_I_PLAN.md) + checklist §2; (4) self-review recorded against the spec checklist: checklist §3, owner review batched at #116 (§4 lists additions and canon changes).
- **Final interfaces and contracts:** Narrative files `{"format": "luna-narrative-v1", "note", <records>}`. Record IDs: dialogues `canto1:prologue_*` (prologue, the IDs triggers.json uses) and `canto1:dlg_*` (others), keepers `canto1:dlg_keeper_<name>` with `sets[{context, requires?, lines[]}]`, bark sets `canto1:barks_<temperament>_<tier>`, `canto1:boss_<enemy>` (`enemy`, `lines{intro, tell, phase2, defeat, calm?, stilled?}`), readables `canto1:torn_page` and `canto1:read_*`, `canto1:journal_*`, `canto1:tip_NN`, `canto1:event_*` (`modifiers`, name/board/town), `canto1:curio_*` (`region`, name/look/good/bad), `canto1:quest_*` with steps `canto1:quest_<q>_<step>` (`done_when` FLAG), speakers `canto1:spk_*` (`runtime_name`, `enemy`). Dialogue line: `{speaker, expression?, text}` or `{choices[{text, then?}]}`; `requires`/`emits` hold FLAG_* names; dialogue only requests flags (R-6). Flags: `FLAG_*` names, prologue ones in triggers.json (#106; narrative/flags.json lists them only while triggers.json is absent), Canto ones in narrative/flags.json. Strings: `canto1:<area>.<name>` with areas dlg, keeper, bark, read, journal, boss, tip, quest, event, curio, speaker in game/i18n/canto1.<locale>.json. Validator codes: format, ref, flag, string, table, orphan, enum, beat.
- **Known limitations / remaining work:** No runtime player for the data yet (dialogue UI and wiring are #113/#300; OQ-41 default Dialogue Manager not adopted here: the data is engine-neutral JSON the runtime can import). Box fitting of dialogue lines is not checked (11 of 543 VI strings exceed 1.35 × EN). Trigger IDs in `trigger` fields are labels (T01–T15), not references. Lines for party members use runtime names. When #106 merges, regenerate or drop the 10 prologue FLAG_* entries from narrative/flags.json (harmless duplicates otherwise). When #289 merges, `game/i18n/canto1.*.json` conflicts add/add: resolve by the union of both `strings` objects (no shared keys).
- **Blockers:** —
- **Decisions made during execution:** (proposed for a D-row) Narrative data format `luna-narrative-v1` as above; Canto strings live in game/i18n/canto1.<locale>.json rather than a pack `strings/` folder (one table per pack, shared with #289; coordinator ruling); flags use the `FLAG_*` names of triggers.json; non-canon additions to Dialogues B, C, D and the merchant, and three typo fixes in XVII VI (checklist §4), all for owner review at #116.
- **Downstream implications:** #113/#300: play dialogues by ID (lines, choices, expressions D-47), show keeper sets by context and flag, barks by Temperament and stress tier, boss text in the combat log, readables, journal, tips (after `requires`). #106: triggers already reference prologue_* and torn_page; prologue_gear, prologue_julian_downed, prologue_corridor, prologue_hall and prologue_named have no trigger yet. #288: boss_lines reference canto1:root_mother, moonwatch_beast, tide_eye_matriarch, tidewarden; speaker miner references canto1:dust_drowned_miner. #111: events name modifier types only. #291/#110: the later FLAG_* (ruins_open … canto_complete) must be set by rules/levels. #301: one sound need, a whisper cue for the shard voice (B13, B29).
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; docs/canon/CANTO_I_NARRATIVE_CHECKLIST.md; ISSUE-0103.md, ISSUE-0287.md

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Narrative data, EN/VI tables, validator, checklist; aligned IDs, flags and tables with #106 and #289. IN REVIEW. |
| 2026-11-27 | Orchestrator: rebased on 6158c42 (canto1 tables merged as a union with #289; 10 prologue flags now defined only in #106's triggers.json), D-58, full validate_local, PR, merge. |
