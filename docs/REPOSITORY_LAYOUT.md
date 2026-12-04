# Repository Layout and Naming

This page defines where code, content and assets belong and how to name them. `python scripts/ci/check_layout.py` enforces the rules marked **[checked]**. CI runs the same check through the unit tests.

## 1. Top-level folders [checked]

| Folder | Contents |
|---|---|
| `game/` | Godot client: `src/` scripts, `scenes/`, `assets/`, `i18n/`, `tests/` |
| `server/` | Java backend (Maven): `rules/` deterministic rules, `runtime/` local authority host, `service/` Spring Boot service, `ops/`, `chain-programs/` Solana (Anchor) programs |
| `content/` | Data the rules load: `core/` base data, `cantos/canto_NN/` Canto packs, `schemas/`, `manifest.json` |
| `contracts/` | Wire and API contracts shared by more than one component |
| `art/` | Art sources and provenance: `src/` pxl sources, `ref/` reference images, `pixellab/` generation records, `assets.json`, `palette.json` |
| `tools/` | Developer tools that produce or check files: `art/`, `audio/`, `fonts/`, `sim/`, `integrations/` |
| `scripts/` | Automation: `ci/` validators and their tests, `planning/`, `canon/`, `env-check/` |
| `docs/` | Design, planning and evidence documents |
| `landing-page/` | Static landing site |
| `web-game/` | Browser client (Vite, TypeScript, Phaser): `src/app/`, `src/features/`, `src/local/`, `src/render/`, `src/shared/`, `tools/`, and `rules/` (TeaVM build of `server/rules` + `server/runtime` for local play). Separate from `landing-page/`; rules in [web-game/CONVENTIONS.md](../web-game/CONVENTIONS.md) |
| `old_files/` | Retired art sources, drawing tools and reference images that nothing reads ([README](../old_files/README.md)). Do not add to it. |
| `.github/`, `.claude/` | Repository automation and agent configuration |

Add a new top-level folder only together with a row in this table and in `TOP_LEVEL` of the check.

## 2. Where code goes

**Godot client (`game/`)**
- `src/<area>/` holds scripts grouped by area: `exploration/`, `presentation/`, `session/`, `ui/`, `content/`, `settings/`, `i18n/`, `qa/` (automation drivers). Only app-wide scripts live directly in `src/`: boot, scene routing, launch options, the playtest log and the ranked combat scene.
- Each script that a scene uses is attached from `scenes/` or `scenes/ui/`. Tests live in `tests/` as `<subject>_test.gd`, and capture tools as `capture_<subject>.gd`. Fixtures go in `tests/fixtures/`.
- `assets/` is grouped by kind, then by subject: `art/{characters,enemies,environment,items,skills,ui,fx,vfx,boss_skills,portraits,placeholder}`, `audio/`, `fonts/`, `maps/`, `ui/` (themes). Art indexes (`ui/ui_art.json`, `characters/combat/registry.json`) store paths relative to `assets/art/`.

**Browser client (`web-game/`)**
- `src/app/` boot and routing, `src/features/<feature>/` one screen and its typed Java calls, `src/local/` the local rules Worker and save, `src/render/` Phaser, `src/shared/` transport, settings, input and text. `rules/` holds only the TeaVM entry point and JDK stand-ins; the rules themselves stay in `server/`. The allowed imports between them are checked by ESLint ([CONVENTIONS.md §2](../web-game/CONVENTIONS.md#2-folders-and-allowed-imports)).
- TypeScript files are `kebab-case.ts`; tests sit beside the code as `<name>.test.ts`. Godot assets are referenced through stable IDs in `tools/assets.json`, never copied by hand.

**Java backend (`server/`)**
- Packages follow `lunadust.<module>.<area>`, for example `lunadust.server.forge`. Tests mirror the main package.
- Flyway migrations are `service/src/main/resources/db/migration/V<N>__<snake_case_description>.sql`, and are never renamed after merge.

**Content (`content/`)**
- `core/` is the base pack, and `cantos/canto_NN/` holds one folder per Canto. The runtime, the service and the packaged build all read the same layout.

**Contracts (`contracts/`)**
- An internal contract lives in `contracts/<name>/` with a `README.md` and a `schema.json`, for example `contracts/wire/`.
- A published external API keeps every released version side by side as `contracts/<name>/v<N>/` or `contracts/<name>/v<N>.md`, for example `contracts/ecosystem/v1/`.

## 3. Naming rules

1. **No phase, issue or iteration markers in names [checked].** Do not put names such as `phase65`, `p3`, `v2`, `d54` or `_v4` in folders or files under `game/`, `server/`, `content/`, `contracts/`, `tools/` or `scripts/`. Name a folder after what it holds, such as `ui/controls` or `characters/heroes`. A phase belongs in the commit, the issue and `docs/`, not in the tree.
   - A wire or data format carries its version inside the payload instead (`"format": "luna-content-v1"`, `"contract": "v2"`).
   - Replace a folder by moving its contents and deleting it in the same change. Never keep `old`/`new` or `v1`/`v2` folders next to each other.
2. **The only version markers allowed [checked]:**
   - Flyway migrations (`V<N>__`).
   - Published API versions (`contracts/<name>/v<N>`).
   - Older Canto pack data that must stay loadable for saves (`expedition_grammar_v<N>.json`).
   - Content IDs that contain digits, such as the Forge item codes `items/forge/v06.png`.
3. **Godot scripts, scenes, tests and string tables are `snake_case` [checked]:** lower case, digits and underscores, such as `ranked_combat_hud.tscn`.
4. **Assets are lower case with no spaces [checked].** Generated frame names may use the generator's separators (`-`, `--`, `~~`). Licence and notes files (`*.md`, `*.txt`) are exempt.
5. Java types are `PascalCase` in files of the same name. Python and GDScript modules are `snake_case`. A Node tool may use `kebab-case.mjs`.
6. Delete dead code instead of commenting it out or moving it aside. Git history keeps the old version, and a document that must cite it links a permalink at a fixed commit.

## 4. Before adding a folder

- Check this page for an existing home.
- Name the folder after its contents, not after the phase or the tool that created it.
- If the folder is new at the top level, update §1 and `TOP_LEVEL` in `scripts/ci/check_layout.py` in the same pull request.
