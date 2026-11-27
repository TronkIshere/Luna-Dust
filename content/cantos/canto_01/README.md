# Canto I content pack (`canto1`)

This is the Canto I pack (ADR-04 part 2, D-31). It starts empty: the content issues (#105 classes and skills, #288 enemies, #289 items, #106/#291 levels, #109 narrative) add their data files here.

## Local game

The Windows and Linux builds ship this pack. From Sanctuary, choose a Canto I
route in the Route selector, form a party, and embark. Each of the four routes
uses the Canto I classes and authored boss formation, with an optional patrol
drawn from its regional spawn table. The east path leads through the boss
chamber to the objective and extraction.

Run the four routes against an exported local build with
`python scripts/ci/validate_canto_bosses.py build/packages/canto-main --output build/canto-live-bosses --render`.

## Rules

- **Manifest:** `manifest.json` uses `pack-manifest-v1`, with `pack`, `version`, `requires` and `deprecated`. The version is an integer and only moves forward. A released version is archived (`LUNA_CONTENT_ARCHIVE/<pack>/<version>/`) and never edited.
- **IDs:** every `"id"` in a JSON data file in this folder is `canto1:<snake_case>`, for example `canto1:dust_root`. A field that references another record holds the full ID, either `canto1:…` or `core:…`. IDs are unique across the whole pack.
- **Deprecate, never delete:** a released ID is never removed or reused. To retire one, add it to `deprecated` as `"canto1:old_id": "canto1:replacement_id"`, or `null` if it has no replacement, and bump `version`.
- **Strings:** player-facing text lives in the `luna-strings-v1` tables `game/i18n/canto1.en.json` and `canto1.vi.json` (IDs `canto1:<area>.<name>`); data files hold only the string IDs. `python scripts/ci/validate_narrative.py` checks that every referenced ID resolves, every string exists in both languages and every planned beat has narrative (#109).
- **Validation:** `python scripts/ci/validate_packs.py` checks every manifest under `content/` and every ID in each canto pack. `validate_local.py` runs it.
- **Activation:** the server holds whether `canto1` is active, and at which version: `POST /admin/packs/canto1/activate {"version": N}` and `POST /admin/packs/canto1/deactivate`. While the pack is active, `GET /packs/active` lists it, and a client must send `X-Content-Packs: core=N,canto1=M` or it receives `426 update_required`.

## Items (`items.json`, #289)

- **Format** `canto1-items-v1`: `{"format": "canto1-items-v1", "items": [...]}`. A change to the item fields gets a new format version and a loader that still reads the old one; `CantoItems` (server/rules) rejects any other format.
- **Every item:** `id`, `slot` (`weapon`, `armour`, `trinket`, `consumable`, `story`, `material`; the same slots as `game/assets/art/items/item_art.json`), `rarity` (`common`, `uncommon`, `rare`, `story`), `tradeable` (required, `true` or `false`), `name` and `lore` string IDs (`canto1:item.<id>.name`, `canto1:item.<id>.lore`, text in `game/i18n/canto1.{en,vi}.json`).
- **Gear** (weapon, armour, trinket) keeps the prototype gear fields of `p3-characters-v1`: `classes` (class IDs, empty = any class), `damage` `[min, max]` (weapons only) and the stat modifiers `accuracy`, `crit`, `protection`, `dodge`, `speed`, `deathblow`, `stress_percent`. Equip slots follow ECONOMY_AND_ITEMS §3.1: one weapon, one armour, two trinkets; consumables and materials sit in the pack.
- **Consumables** have `use`: `in_combat` plus at least one of `heal`, `light`, `stress`, `clears` (status names).
- **Lore variant:** optional `lore_variant` `{"flag": <world flag ID>, "lore": "canto1:item.<id>.lore_<name>"}`; once the flag is set the variant line replaces the lore (`CantoItems.loreId`). Only the Remembering armour shard has one (`canto1:moonwatch_beast_defeated`, CANTO_I_PLAN B22).
- **Trade (#308):** only non-story gear may be `tradeable: true`; `CantoItems.tradeable(id)` refuses unknown IDs.
- **Migration notes:** saves hold item IDs, not item data. `CantoItems.migrate` keeps pack IDs (a deprecated ID stays defined, so owned items are never removed), maps a bare prototype gear ID from before packs to the canto1 item whose `replaces` lists it (for example `knight_sword` -> `canto1:knight_longsword`), and any other bare ID to `core:<id>`. It is idempotent. Nothing calls it yet: wiring it into the company save is #114/#113.
