# R-6 — Dialogue and quest authoring tooling: research note

> Issue: [#15](https://github.com/TronkIshere/Luna-Dust/issues/15) `P1-NAR-R6` · Studied 2026-11-22 · Area: [RESEARCH_AND_REFERENCE_PLAN.md §4 R-6](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-6-content-and-dialogue-tooling-supports-oq-41) · Template: [§3](../planning/RESEARCH_AND_REFERENCE_PLAN.md#3-research-record-template).
> **Status of this note:** research input only. The OQ-41 recommendation in §5 is **INPUT, not a decision**. OQ-41 stays OPEN in [OPEN_QUESTIONS_AND_DECISIONS.md §3](../OPEN_QUESTIONS_AND_DECISIONS.md#3-open-questions) until the decision owner records it. ADR-04 ([#33](https://github.com/TronkIshere/Luna-Dust/issues/33)) is not assumed. No story, dialogue or quest content is written here (C-12): the examples describe syntax, not content.

## 0. Method and conventions

- Sources: the two R-6 references marked **VERIFIED** in [§4](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-6-content-and-dialogue-tooling-supports-oq-41), at the commit listed there, plus the localisation pages of the VERIFIED Godot documentation reference from [R-1](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-1-godot-architecture) for the spreadsheet/JSON pipeline. Files were read read-only through `gh api repos/OWNER/REPO/contents/PATH?ref=SHA` on 2026-11-22. No forks, issues or PRs on external projects.
- Citation format: `owner/repo@commit:path` (12-character SHA from §4). No newer commit was used. Release tags were checked with `gh api repos/OWNER/REPO/releases/latest` for context only.
- Both tools are MIT; godot-docs is CC BY 3.0. None is study-only. Still, **no code is reproduced here**: the note names APIs and describes structure. Adopting a plugin means vendoring it under its MIT licence with attribution and team approval (§1 policy).
- §4 paths are a starting set (§2). Files beyond them were read in the same repositories and commits; each record lists every file read.
- Nothing was run. Claims come from reading source at the listed commits; writer usability claims are the reader's assessment and need the writer review (AC 2, §6).

## 1. Comparison (AC 1)

Two tools and one data-pipeline option, against the criteria of #15: writer usability, branching/conditions/variables, ID referencing, localisation, export/data format, version control, Godot integration, server readability and licence.

| Criterion | A. Dialogic 2 | B. Dialogue Manager 4 | C. Spreadsheet/CSV → JSON pipeline |
|---|---|---|---|
| **Writer usability** | Visual timeline editor (event blocks) plus a text editor mode over the same `.dtl` file; character editor with portraits. Most approachable for non-programmers, but writers work inside the Godot editor | Screenplay-like text script (`Character: line`, `- response`, `~ cue`, `=> jump`) edited in a Godot editor tab or any text editor. Fast for writers comfortable with plain text and indentation | Spreadsheet rows (id, speaker, text, next/choices, condition). Familiar tool, no Godot needed; **branching is hard to read** as rows, so it suits barks, quest text and linear lines better than trees |
| **Branching, conditions, variables** | Choice and condition events; variables declared in a project-wide variable store, or read from autoloads by name | `if/elif/else`, conditional responses, `match`, weighted random lines, inline `[if]`, `{{expression}}` interpolation, mutations (`do`/`set`) that call methods on game state | Only what the schema defines (e.g. a `condition` column naming a flag ID); no expression language unless one is built |
| **ID referencing** | Timelines and characters found by a **unique identifier = file name** (folder prefix on clashes) in a lookup table stored in `project.godot`. Renaming a file changes its identifier. Save state stores the timeline **path** and an **event index** | Game code loads a `.dialogue` resource by path and starts at a named cue. Lines can carry **static IDs** `[ID:KEY]`; a lookup maps a static ID to line IDs. Cross-file `import` uses `res://` paths | Fully under our control: namespaced stable IDs as in E-02 (`<ns>:<kind>.<name>`), references by ID, rename-safe (E-02 criterion e PASS) |
| **Localisation** | Editor button writes CSV files (per project or per timeline) for timelines, characters and glossary; adds a translation ID to each event and re-saves the timelines | Lines go through Godot `tr()`; `.dialogue` files are added to Godot's POT generation (gettext or CSV). With static IDs the key is the ID and the text becomes a translator note; `##` comments become `#. TRANSLATORS:` notes | Godot's CSV translation import (`keys,<lang>…`, `?context`, `?plural` columns) or gettext PO; the docs state PO diffs better in Git than CSV |
| **Export / data format** | `.dtl`: plain-text timeline (the saver writes `as_text()`). `.dch` characters: a Godot `var_to_str` dictionary (`Color(...)`, `NodePath(...)`), not JSON | `.dialogue`: plain text, compiled on import into a `DialogueResource` (cues, character names, encoded `lines` dictionary) | JSON (and the CSV source), the format E-02 measured |
| **Version control / diff** | `.dtl` diffs as text. Risks: identifier table, variables and the translation **ID counter** all live in `project.godot`; two branches that each add translatable lines take the same next counter value, so merges can collide | Text diffs line by line; no shared counter. Static IDs are written by hand (or by a lint), so uniqueness must be checked | JSON diffs per field (E-02 criterion c); CSV cells with commas or line breaks need quoting, and a row edit is a whole-line diff |
| **Godot integration** | Large addon: one game-handler node (`DialogicGameHandler.gd`) with 19 subsystems (text, portraits, audio, backgrounds, save, styles, voice…). It brings its own presentation and save system | Autoload runtime that is stateless (game owns state, per its `docs/State.md`); returns `DialogueLine` objects; UI ("balloon") is a replaceable scene. Has a C# bridge and an in-repo test suite (`tests/`) | Custom loader (≈ the E-02 JSON loader) plus our own runtime and UI; most code to write |
| **Server can read it** | Text `.dtl` needs a Dialogic-specific parser in Java; `.dch` needs a Godot Variant parser | `.dialogue` needs a parser for a custom language with an expression grammar; not practical in Java | Yes: JSON read by Java 25 with the same values as Godot (E-02 criterion d PASS) |
| **Licence, maturity** | MIT. `2.0-Alpha-21 WIP`, Godot 4.5+; latest release tag `2.0-alpha-20` (2026-07-21). **Still alpha** | MIT. Addon 4.2.0 (`plugin.cfg`), Godot 4.7 project; release `v4.2.0` (2026-10-30) | No dependency; engine features only |

Evidence: §2.1–§2.3 below.

## 2. Research records (RESEARCH_AND_REFERENCE_PLAN §3 template)

### 2.1 Dialogic

```
Reference: Dialogic — https://github.com/dialogic-godot/dialogic
Verified on 2026-11-22: MIT / 2026-11-19 / 2.0-Alpha-21 WIP, Godot 4.5+ (plugin.cfg) / a16087fc9fdf
```

**Modules and files studied (actual paths):** `addons/dialogic/plugin.cfg`, `addons/dialogic/Core/DialogicGameHandler.gd`, `Core/save_state.gd`, `Core/DialogicResourceUtil.gd`, `Core/DialogicUtil.gd` (`get_next_translation_id`), `Modules/Text/subsystem_text.gd`, `Modules/Variable/subsystem_variables.gd`, `Resources/character.gd`, `Resources/timeline.gd`, `Resources/event.gd`, `Resources/TimelineResourceSaver.gd`, `Editor/Settings/CoreSettingsPages/settings_translation.gd`, `Tests/Resources/unit_test_character.dch`; file tree for `Tests/Unit/`.

**Patterns found, what we learn, what we must NOT copy:**

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Timeline as an ordered event list with a text form (`timeline.gd` `from_text`/`as_text`; `TimelineResourceSaver.gd` writes the text) | A visual editor and a text format can share one file, so writers get blocks and Git gets text | — |
| Lookup by unique identifier derived from the file name, stored in `project.godot` (`DialogicResourceUtil.gd` `add_resource_to_directory`, `set_directory`) | Short names for writers | Identity depends on file name and location; renames change it. Luna Dust IDs are stable and never reused (PROJECT_CONTEXT §4.4) |
| Save state = timeline **path** + **event index** + per-subsystem dictionaries (`save_state.gd`, `DialogicGameHandler.gd` `get_full_state`) | Mid-dialogue save is possible | An index into an edited timeline points to a different event after a content update; saves must never be invalidated. Luna Dust saves should hold quest state by ID, not dialogue cursors |
| Variables from a project-wide store (`ProjectSettings` `dialogic/variables`) or any autoload property by name (`subsystem_variables.gd` `set_variable`, `get_autoloads`) | Writers can test conditions without code | A dialogue file could write any autoload property, including outcome-bearing state. Java owns outcomes (constraint 1) |
| CSV translation generation that assigns IDs from a global counter in `project.godot` and re-saves timelines (`settings_translation.gd` `update_csv_files`; `DialogicUtil.gd` `get_next_translation_id`) | One button produces translator files | Parallel branches generate the same IDs; `project.godot` becomes a merge hotspot |
| Character resource with translated display name and nicknames (`character.gd`) | Translatable speaker names keyed by a translation ID | `.dch` is a Godot Variant text, so it is Godot-only data |

**Applicability to Luna Dust:** medium. Best writer experience on paper, but alpha status, path/index-based identity and the shared counter conflict with stable IDs, unbroken saves and parallel branches.
**Recommended decision(s):** input to OQ-41 (§5) and ADR-04 part 1 (#33): not preferred.
**Open doubts → experiments:** whether writers prefer the visual editor strongly enough to accept these costs → writer trial (§6).

### 2.2 Dialogue Manager

```
Reference: Dialogue Manager — https://github.com/nathanhoad/godot_dialogue_manager
Verified on 2026-11-22: MIT / 2026-11-20 / addon 4.2.0, Godot 4.7 / 1a9a37967b46
```

**Modules and files studied (actual paths):** `addons/dialogue_manager/plugin.cfg`, `dialogue_manager.gd`, `dialogue_resource.gd`, `dialogue_line.gd`, `compiler/compiler.gd`, `compiler/expression_parser.gd`, `docs/Translations.md`, `docs/State.md`, `docs/Conditions_Mutations.md`, `tests/main.dialogue`; file tree for `tests/` and `docs/`.

**Patterns found, what we learn, what we must NOT copy:**

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Plain-text script compiled on import (`compiler/compiler.gd` `compile_string` → cues, character names, lines, errors; `dialogue_resource.gd`) | Writers edit text; the compiler reports errors with the file; compile can run headless in a lint step | — |
| Stateless runtime: the game is the authority and exposes state through autoloads, `DialogueStateContext` nodes or `extra_game_states` (`docs/State.md`; `dialogue_manager.gd` `_get_next_dialogue_line`, `using` states) | Matches Luna Dust: the dialogue layer reads state it does not own | By default **every autoload and class is reachable**, and mutations can call any method (`include_singletons`, `include_classes`). Expose only one read-only facade |
| `validate_member_access` hook (allow-all by default) checked on property get/set and method calls (`dialogue_manager.gd`) | A built-in place to enforce an allow-list | The default allows everything; Luna Dust must set a deny-by-default filter |
| Static line IDs `[ID:KEY]` used as POT `msgctxt`/key, text as translator note; `##` → `#. TRANSLATORS:` (`docs/Translations.md`; `compiler.gd` `get_static_line_id`) | Stable translation keys independent of the source text; voice-over matching | Without static IDs the source text is the key, so fixing a typo orphans every translation. Require static IDs |
| Own RNG seeded from wall-clock time for weighted random lines and `[[a|b]]` options (`dialogue_manager.gd` `_ready`, `reseed_randomizer`) | Variety for barks | Must stay presentation-only: never let a random branch pick an outcome (determinism, constraint 2) |
| `DialogueLine.to_serialized` / `new_from_serialized` (`dialogue_line.gd`) | A line can be restored | Same save risk as 2.1: do not persist dialogue positions across content updates |

**Applicability to Luna Dust:** high for dialogue text and branching, with the restrictions above. Not for quest definitions: its data is not server-readable.
**Recommended decision(s):** input to OQ-41 (§5).
**Open doubts → experiments:** writer speed and comfort with the text syntax → writer trial (§6); a headless lint that compiles every `.dialogue`, requires static IDs and checks referenced IDs → a P2/P6 tooling task, not P1.

### 2.3 Spreadsheet/CSV → JSON pipeline (Godot documentation + E-02)

```
Reference: Godot documentation, localisation — https://github.com/godotengine/godot-docs
Verified on 2026-11-22 (R-1 row): CC BY 3.0 / 2026-11-22 / Godot 4.x master docs / 0f8142bf7252
```

**Modules and files studied (actual paths):** `tutorials/i18n/localization_using_spreadsheets.rst`, `tutorials/i18n/localization_using_gettext.rst`; and this repository's [E-02 report](experiments/E-02.md) (measured JSON results).

**Patterns found, what we learn, what we must NOT copy:**

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| CSV translation table: first column `keys`, one column per locale, optional `?context` and `?plural` columns (`localization_using_spreadsheets.rst`) | Writers and translators can work in a spreadsheet; keys are IDs, not text | Commas and line breaks need quoting; long multi-line lines are awkward |
| gettext PO/POT with `msgctxt`, plurals, `msgmerge` (`localization_using_gettext.rst`) | The docs list better Git behaviour (one file per locale) and translation-platform support | — |
| JSON definitions with namespaced IDs, one rules file read by Godot and Java ([E-02 §4](experiments/E-02.md#4-measured-result)) | Quest steps, triggers, rewards and dialogue **references** can be server-readable data (criterion d PASS), rename-safe (criterion e PASS) | Godot's JSON parser is lenient and Godot-written JSON turns ints into floats (E-02 §4.2, §4.3), so validation must be strict and outside the game |

**Applicability to Luna Dust:** high for quests and for anything Java must read; low as the main **dialogue-tree** editor (branching in rows is hard for writers).
**Recommended decision(s):** input to ADR-04 part 1 (#33) and OQ-41 (§5).
**Open doubts → experiments:** none new; the format question is ADR-04 / E-02.

## 3. Must the server read the dialogue and quest data?

Constraint 1 (PROJECT_CONTEXT §4): Java decides persistent and economic outcomes. [TECHNICAL_ARCHITECTURE §4](../TECHNICAL_ARCHITECTURE.md#4-canto-content-architecture-a) stores quests as steps referencing triggers and world-state conditions, and dialogue by ID.

| Data | Read by Java? | Why |
|---|---|---|
| Dialogue text, speakers, portraits, presentation tags | No | Presentation only; never changes an outcome |
| Dialogue branch **conditions** (e.g. "quest step reached", "standing ≥ n") | No, but they read state the server owns | The client evaluates them against a read-only snapshot. A wrong branch only changes what is shown |
| Anything a dialogue line **causes** (accept a quest, give an item, change standing, pay Luna Dust) | **Yes** | It is an outcome. Dialogue may only emit a request with an ID (e.g. `quest.accept <quest_id>`); Java validates and applies it |
| Quest definitions: steps, triggers, objectives, rewards, world-state effects | **Yes** | Rewards and world state are outcomes; Java must validate against the same definition |

So the authoring tool for **dialogue text** may use a Godot-only format, as long as every outcome is a separate, server-readable data record referenced by ID. This holds under every ADR-01 option, because none lets the client decide outcomes.

## 4. Findings in one place

- F-1: Neither plugin's data is practical for Java to read (custom text grammars, Godot Variant text). Quest and outcome data must therefore live outside the dialogue tool (§3).
- F-2: Dialogic keeps identity, variables and a translation ID counter in `project.godot` and stores save positions as path + event index; this conflicts with stable IDs, unbroken saves and parallel branches (§2.1).
- F-3: Dialogue Manager is stateless, text-based, release-tagged (non-alpha) and supports static translation IDs; its default state access is allow-all and must be restricted (§2.2).
- F-4: Localisation works through Godot's own pipeline in all three options; static keys (not source text) are needed so text edits do not orphan translations (§2.2, §2.3).
- F-5: A spreadsheet pipeline is the best fit for server-readable quest data and bark/string tables, the weakest for branching dialogue (§2.3).

## 5. Recommendations (INPUT to OQ-41, not a decision)

| # | Recommendation (proposal) | Maps to | Evidence |
|---|---|---|---|
| REC-1 | **OQ-41 INPUT:** author dialogue in **Dialogue Manager** (pin 4.2.0), and author quests and every dialogue-triggered outcome as **ID-keyed data in the ADR-04 format** (JSON per E-02 evidence, if ADR-04 confirms it). Dialogic is the fallback only if the writer trial shows a strong preference for a visual editor and the team accepts F-2. | OQ-41 (owner); ADR-04 part 1 (#33) | §1, §2.1, §2.2, §3 |
| REC-2 | Restrict Dialogue Manager: deny-by-default `validate_member_access`; one read-only state facade (no autoload or class access); mutations limited to emitting request events by ID. | Architecture baseline (#37); ADR-01 (#30) | §2.2 state and hook rows; §3 |
| REC-3 | Require a static ID on every line and response; generate translations from the IDs (gettext preferred for Git per the Godot docs). | ADR-04 part 2 / pack conventions (#96) | §2.2 translation row; §2.3 |
| REC-4 | Do not persist dialogue positions in saves; persist quest state by quest/step ID, and restart dialogue at a cue. | ADR-06 persistence (#80); save rules | §2.1, §2.2 save rows |
| REC-5 | Add a headless lint before content is merged: compile every `.dialogue`, check static-ID uniqueness, and check that every referenced quest/flag ID exists in the data. | Content pipeline (#46) | §2.2 compiler row; E-02 validation |
| REC-6 | **Timing for the owner:** if a writer has not reviewed this comparison by the end of P1, defer OQ-41 to **P6 entry**, with the reason "no writer trial yet; nothing before P6 needs authored dialogue". If a writer approves it, OQ-41 can be decided at the end of P1. | OQ-41 (owner), AC 3 of #15 | PHASE_BREAKDOWN lists OQ-41 as unresolved at P1 and at P6 |

## 6. Open doubts and what the team must do

| Item | Who | How |
|---|---|---|
| Writer review of §1 (AC 2 of #15) | A writer from the team | Read §1 and §5; optionally try both plugins on a throwaway scene (time to write one short branching exchange with one condition, in each tool, like E-02 criterion (a)); post an approval or objections on #15 |
| OQ-41 decision or deferral (AC 3 of #15) | Decision owner for OQ-41 | Record in OPEN_QUESTIONS_AND_DECISIONS.md either the decision or "deferred to P6 entry" with the reason, dated, naming the decision-maker role; link the approval on #15 |
| Content data format | ADR-04 owner | #33 (part 1) and #96 (part 2, E-16) |

## 7. Limitations

- Nothing was run; no plugin was installed in a Godot project. Writer usability is the reader's assessment, not a measurement.
- Dialogic's visual editor (`Editor/TimelineEditor/VisualEditor/`) and Dialogue Manager's import plugin (`import_plugin.gd`) and C# bridge were read by name only.
- Only the two verified tools were studied. Other tools (e.g. Ink, Yarn Spinner) are not verified references and are not assessed.
- Plugin versions move fast (Dialogic is alpha); findings hold for the commits cited.
