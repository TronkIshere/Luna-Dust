# Canto I content pack (`canto1`)

This is the Canto I pack (ADR-04 part 2, D-31). It starts empty: the content issues (#105 classes and skills, #288 enemies, #289 items, #106/#291 levels, #109 narrative) add their data files here.

## Rules

- **Manifest:** `manifest.json` uses `pack-manifest-v1`, with `pack`, `version`, `requires` and `deprecated`. The version is an integer and only moves forward. A released version is archived (`LUNA_CONTENT_ARCHIVE/<pack>/<version>/`) and never edited.
- **IDs:** every `"id"` in a JSON data file in this folder is `canto1:<snake_case>`, for example `canto1:dust_root`. A field that references another record holds the full ID, either `canto1:…` or `core:…`. IDs are unique across the whole pack.
- **Deprecate, never delete:** a released ID is never removed or reused. To retire one, add it to `deprecated` as `"canto1:old_id": "canto1:replacement_id"`, or `null` if it has no replacement, and bump `version`.
- **Validation:** `python scripts/ci/validate_packs.py` checks every manifest under `content/` and every ID in each canto pack. `validate_local.py` runs it.
- **Activation:** the server holds whether `canto1` is active, and at which version: `POST /admin/packs/canto1/activate {"version": N}` and `POST /admin/packs/canto1/deactivate`. While the pack is active, `GET /packs/active` lists it, and a client must send `X-Content-Packs: core=N,canto1=M` or it receives `426 update_required`.
