# P6.5 — Refactor Assets (Detailed Phase Plan)

> Source: owner ruling **D-50** of 2026-11-26 ([OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)) · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p65--refactor-assets) · Milestone `P6.5 — Refactor Assets` · Label `phase:P6.5`
> Runs alongside [P6](P6_CANTO_I_PRODUCTION.md). It opens only after every Phase 6 asset issue is closed.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Replace every Phase 6 placeholder asset with detailed art that shares one art bible, one material palette and one dynamic lighting system |
| Why it exists | The owner judged the Phase 6 art to be placeholder quality (D-50). Backgrounds are nearly flat with few layers. Characters are flat colour masses without material shading, cast shadow or rim light, so they float off the background. Every pose comes from one body template with stiff joints. |
| Target direction | Close three-quarter top-down exploration (spec §4) and the side-view layered combat stage (D-46), with real depth: foreground, midground and background. Props have volume and cast floor shadows. Each material (stone, wood, cloth, metal, water, crystal) is shaded its own way. Combat characters are detailed large sprites with layered costumes, lit and outlined like the scene around them. **Spirit only:** atmosphere and depth. No asset, character or look of another game is copied or named (D-44). |
| Tool | Pixel Lab through its MCP server. The owner installs it in Claude Code with the owner's API key; generation spends the owner's Pixel Lab credits. The pxl toolchain stays for edits, slicing, sheets and validation. |
| Entry criteria | [#294](https://github.com/TronkIshere/Luna-Dust/issues/294) `P6-ART-03`, [#295](https://github.com/TronkIshere/Luna-Dust/issues/295) `P6-ART-04` and [#297](https://github.com/TronkIshere/Luna-Dust/issues/297) `P6-ART-06` closed (the other Phase 6 asset issues already are), and the Pixel Lab MCP server installed |
| Exit criteria | [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) `P65-GATE-01` accepted: no placeholder asset left, characters and backgrounds share one light, palette and view, and every character has its own poses |
| Feeds | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2`: no placeholder art ships |

## 2. Scope

- **In scope:** every asset in `art/assets.json` that Phase 6 produced. That covers characters, enemies, bosses, portraits, environments, backdrops, title and loading art, the UI kit, FX, skill art and item icons. Also in scope: the art bible v2, the material palette and dynamic lighting.
- **Out of scope:** new content beyond the D-37 envelope. Changes to rules, layouts or sizes.
- **Constraints:** the D-43 sizes and grids (32×32 tiles, 32×48 map sprites, 144–160 px combat sprites, 640×272 stage, 12 px UI) and the D-46 views stay. Changing any of them needs an owner ruling. Light is presentation only: the rules state hash never changes.

## 3. Issues (in order)

| # | Issue | Key | Delivers |
|---|-------|-----|----------|
| 6.5.1 | [#326](https://github.com/TronkIshere/Luna-Dust/issues/326) | `P65-ART-01` | Art bible v2: character cards, three-quarter view rules, lighting rules, the asset inventory in generation groups, the placeholder flag in the manifest. **Blocks every other 6.5 issue.** |
| 6.5.2 | [#327](https://github.com/TronkIshere/Luna-Dust/issues/327) | `P65-ART-02` | Material colour ramps with shadow, highlight, rim and glow colours, as the shared palette |
| 6.5.3 | [#328](https://github.com/TronkIshere/Luna-Dust/issues/328) | `P65-GD-01` | Dynamic lighting: sources, glow, cast shadows and ambient per scene |
| 6.5.4 | [#329](https://github.com/TronkIshere/Luna-Dust/issues/329) | `P65-ART-03` | Every character redrawn, one sheet each with distinct poses, including enemies, bosses and portraits |
| 6.5.5 | [#330](https://github.com/TronkIshere/Luna-Dust/issues/330) | `P65-ART-04` | Backgrounds and environments in layered three-quarter depth with parallax where it suits |
| 6.5.6 | [#331](https://github.com/TronkIshere/Luna-Dust/issues/331) | `P65-ART-05` | Vial, emblem, title, FX, UI kit, skill art, item icons and any remaining placeholder |
| 6.5.7 | [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) | `P65-GATE-01` | Integration and acceptance: the phase gate |

## 4. Dependencies

Native GitHub "blocked by" links are the source of truth.

| Issue | Blocked by | Feeds |
|-------|-----------|-------|
| 6.5.1 #326 | #294, #295, #297 (Phase 6 asset issues) | all 6.5 issues |
| 6.5.2 #327 | 6.5.1 | 6.5.3–6.5.7 |
| 6.5.3 #328 | 6.5.1, 6.5.2 | 6.5.4, 6.5.5, 6.5.7 |
| 6.5.4 #329, 6.5.5 #330 | 6.5.1, 6.5.2, 6.5.3 | 6.5.7 |
| 6.5.6 #331 | 6.5.1, 6.5.2 | 6.5.7 |
| 6.5.7 #332 | 6.5.1–6.5.6 | #126 `P7-GATE-G2` |

**Parallel work:** 6.5.3 and 6.5.6 can run at the same time. After 6.5.3, 6.5.4, 6.5.5 and 6.5.6 can all run in parallel.

## 5. Placeholder tracking

- Every Phase 6 manifest entry carries `"placeholder": true`. The open Phase 6 asset issues add it to their new entries, and #326 adds it to the entries that already exist.
- `scripts/ci/validate_art.py` reports the placeholder count (#326). A 6.5 issue removes the flag only for assets it has replaced.
- The gate #332 needs a count of 0.

## 5a. Specs from Phase 6

The open Phase 6 asset issues ship only shared placeholders, one per function. Their main output is a detailed spec that Phase 6.5 generates from:
- #294 writes `docs/art/specs/skills.md`, which feeds #331.
- #295 writes `docs/art/specs/enemies.md`, which feeds #329.
- #297 writes `docs/art/specs/items.md`, which feeds #331.

#326 folds these specs into the inventory and the generation batches.

## 6. Cost rules (whole phase)

1. **Generate by group, never sprite by sprite.**
   - All poses of one character go in one sheet.
   - The three vial layers are generated in one run.
   - One scene's props are generated in one run.
   - The FX set (dust, glow, shards) is generated in one run.
   - UI pieces that share a style are generated in one run.
2. **Record every group.** Each group's prompt, seed and parameters go in `art/pixellab/<group>.json`, so the group can be remade or edited without starting over.
3. **Review by group.** The owner reviews each group once, never single sprites.

## 7. Testing

- The asset validator runs in CI: palette v2, cell sizes, baseline, outline and frame jumps, plus the placeholder count.
- The existing character, environment, front-end and UI tests keep passing.
- Lighting has its own tests:
  - presentation invariance (the rules state hash is unchanged);
  - each light band gives a distinct tone;
  - flicker reduction works;
  - the frame-time budget is met.
- Each group gets captures under the dynamic lighting.

## 8. Risks

| Risk | Warning signs | Mitigation | Fallback |
|------|---------------|-----------|----------|
| Pixel Lab cannot produce a D-43 size or frame layout | The 6.5.1 limits record shows a gap | Generate at the supported size and cut or assemble the frames by integer steps | Owner ruling on the size |
| Generated colours drift off the palette | Validator palette failures | Pass the palette image to generation; quantise to palette v2 | Hand fix with pxl |
| Characters still look alike | Silhouette comparison shows the same body | Character cards define build and stance before generation | Regenerate that group |
| Credit spend grows | Many re-runs of one group | Group generation, recorded seeds, review by group | Pause and ask the owner |
| Lighting cost on low-end machines | Stress test over budget | Light count limits per scene | Baked light masks |

## 9. Deliverables

- Art bible v2.
- Palette v2.
- Lighting system.
- New character, environment, UI and FX art with generation records.
- The closure record with captures and a placeholder report of 0.

## 10. Phase closure

[#332](https://github.com/TronkIshere/Luna-Dust/issues/332) `P65-GATE-01` accepted, with the owner's approval of every asset group.

## 11. Owner ruling D-50 (2026-11-26)

1. **Phase 6 art is placeholder.** Phase 6 asset issues only have to run and let gameplay and flow be tested.
   - No refinement, no polish and no revision loops.
   - No skills, to save tokens.
   - Each Phase 6 asset issue carries the banner "PLACEHOLDER, sẽ bị thay ở Phase 6.5".
   - Their creative review at #116 is replaced by a functional check.
   - The open asset issues (#294, #295, #297) use one shared placeholder per function and write the detailed specs of §5a.
2. **Phase 6.5 replaces the art** with Pixel Lab through MCP. The phase follows the issue order in §3 and the cost rules in §6.
3. **D-45 is amended for art only.** The producer is Pixel Lab, directed by Claude from the art bible v2. Claude still drafts the text.

## 12. Tools and skills

| Tool | Use |
|------|-----|
| Pixel Lab MCP | All new art (6.5.4–6.5.6) |
| pxl (`tools/art/pxl`) | Edits, slicing, sheets, palette quantising and validation |
| `pxl-pixel-art` skill | Hand fixes on generated art |
| `/asset-audit` | Before each 6.5 merge |
| context7 MCP | Godot 2D lighting API (6.5.3) |
| `ponytail:ponytail-review` | Code review (6.5.3 and validator changes) |

These P6 rules still apply:
- §12 rule 1: write to the paths the issue names.
- §12 rule 2: the never-unattended skills.
- §12 rule 6: validation.
