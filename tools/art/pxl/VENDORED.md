# Vendored: pxl

- **What:** pxl, a pixel-art DSL that renders PNGs, sheets and previews. Source: https://github.com/crsolver/claude-pxl
- **Version:** 0.1.0 (`package.json`), copied 2026-11-26 for #292 `P6-ART-00`.
- **Licence:** MIT ([LICENSE](LICENSE)). Copyright (c) 2026 crsolver.
- **Copied:** `bin/`, `src/`, `LICENSE`, `package.json`. Not copied: tests, examples, docs.
- **Needs:** Node >= 22.18 (it runs the TypeScript sources directly, using Node built-ins only).
- **Why vendored:** `python tools/art/build.py` must build the art from a fresh checkout with one command, without a network install.
- **Updating:** replace these files with a newer release, rebuild (`python tools/art/build.py`) and commit any changed outputs with the update.
