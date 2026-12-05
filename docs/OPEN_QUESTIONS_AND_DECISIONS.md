# Luna Dust — Open Questions and Decisions

> Labels: [/README.md](../README.md). The single register of what is decided, what awaits approval, and what is deferred. To change a decision, add a dated note here and update the affected docs in the same change.
> Question IDs are kept stable from the v1 draft. IDs not listed here were retired or folded into deferred topics (see `archive/v1/OPEN_QUESTIONS_AND_DECISIONS.md`).
> Technical architecture decisions are detailed in [planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md) (ADR-01…ADR-12). Phases are in [planning/PHASE_BREAKDOWN.md](planning/PHASE_BREAKDOWN.md).

ADR-03 format and projection were approved on 2026-11-23. The [contract v0](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/README.md) is frozen after [client and rules sign-off](https://github.com/TronkIshere/Luna-Dust/pull/190#issuecomment-7107624874).

## 0. Status (updated 2026-11-20, after the Phase Breakdown alignment audit)

- **C-13 recorded:** the backend is Java (owner direction).
- **Withdrawn:** D-23 (C# client and Rules Engine), D-24 (ASP.NET Core with a shared C# rules engine), and PA-2 (shared .NET stack). ADR-01 selects Java-authoritative rules and a thin Godot client. ADR-02 (client language) and ADR-08 (Java framework) remain open. [ADR-01 approval](https://github.com/TronkIshere/Luna-Dust/issues/30#issuecomment-7107033815)
- **OQ-32 resolved** (Project Owner, 2026-11-21; §3.1): 3 people, flexible roles, urgency-driven availability; experience not yet confirmed (recorded as a risk). Items previously marked blocking for plan approval (D-31, D-32, D-33, D-34, OQ-40) are now **provisional until their evidence points** (§2, §3).

**Classes used below:**
- **P0 blocker**: needed to start P1.
- **Evidence point**: stays provisional or open until the named phase or experiment.
- **Deferred**: deliberately postponed.

## 1. Confirmed directions

| ID | Direction |
|----|-----------|
| C-1 | Permanent character death. No ordinary resurrection. |
| C-2 | Luna Dust is the single primary currency |
| C-3 | Permanent item destruction (burning) is a core economic direction |
| C-4 | Top-down pixel art |
| C-5 | Godot engine |
| C-6 | A dedicated backend/server, owning important persistent and economic outcomes |
| C-7 | Dark fantasy, turn-based tactical RPG, dungeon exploration, psychological stress and tension |
| C-8 | A player-driven economy, aimed at the Solana ecosystem: players trade gear for LD and other in-game currencies on an in-game marketplace first, with a Solana bridge for items later. Blockchain work stays on devnet (approved for P9) with no real money, mainnet, token launch or valued NFT trading until G3/G4. Updated 2026-11-25 ([approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). |
| C-9 | The game must be enjoyable without cryptocurrency speculation: fun first, earning optional. Clarified 2026-11-25 ([approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). |
| C-10 | Episodic releases as **Cantos**. Canto I targets approximately 90 minutes for a normal human first playthrough, measured at #306 before G2. Number of Cantos remains open. [Delegated Owner revision, 2026-11-28 ICT](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7233653777). |
| C-11 | A **World Director** live-operations concept. The team controls canon. |
| C-12 | The owner holds canon and creative sign-off. Claude produces final art and animation with dedicated tools and drafts story text from the owner's Canon Bible for owner approval. The music and sound producer is chosen in [#301](https://github.com/TronkIshere/Luna-Dust/issues/301). Revised 2026-11-26 by D-45 (Project Owner, [approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358)). |
| C-13 | **The backend is Java.** Java also runs the authoritative rules and previews under ADR-01. ADR-08 selects Spring Boot, Maven and Java 25 LTS (2026-11-25). |
| C-14 | **Review policy: Hybrid** (Project Owner, 2026-11-21, [#151](https://github.com/TronkIshere/Luna-Dust/issues/151)). Independent review by a qualified reviewer is the default. A documented owner solo-review exception applies only while no qualified independent reviewer is available. Merge authorization is separate. Full rules: [GITHUB_WORKFLOW §5.1](planning/execution/GITHUB_WORKFLOW.md#51-review-policy-hybrid). |

## 2. Proposals awaiting approval

| ID | Proposal | Class | Affects | Note |
|----|----------|-------|---------|------|
| D-31 | Canto content packs, stable namespaced IDs, server-side activation | Decided 2026-11-25 under [owner approval](https://github.com/TronkIshere/Luna-Dust/issues/96#issuecomment-7159675214) after [E-16](research/experiments/E-16.md) | Architecture, saves | [ADR-04 part 2](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-04-part-2-decision-and-evidence): `<pack>:<id>`, integer versions, deprecate never delete |
| D-32 | Canon tiers and a team-owned Canon Bible | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/101#issuecomment-7170867789), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)): the owner's Lore Bible is the Canto I Canon Bible, imported to [docs/canon/LORE_BIBLE_CANTO_I.md](canon/LORE_BIBLE_CANTO_I.md) with errata for D-37…D-47; the owner canonises | Narrative process | Who canonises live-event outcomes stays OQ-39 |
| D-33 | World Director events as data from a modifier vocabulary, pinned at Embark | Decided 2026-11-24 under [owner approval](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037) after [E-15](research/experiments/E-15.md) | Rules layer, live ops | [ADR-12](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-12--world-director-modifier-hook-shape) selects light decay only for P2. |
| D-34 | Canto I envelope: 1 hub, 1 region, 3–4 classes, 6–8 enemies, 1 mini-boss + 1 boss | Superseded 2026-11-26 by D-37 | Roadmap | A planning estimate |
| D-01 | Original working class names and the prototype four (with OQ-01) | Superseded 2026-11-26 by D-41 (five classes, working names kept) | Prototype content | Team may rename |
| D-03 | Stress 75–99 = "Fraying" | Confirmed 2026-11-25 by the Project Owner at G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)) | Stress | |
| D-04 | Temperament-based breaks | Confirmed 2026-11-25 by the Project Owner at G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)) | Stress | |
| D-05 | Collapse (second 100 → Last Breath) | Confirmed 2026-11-25 by the Project Owner at G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)) | Stress, death | |
| D-06 | Item loss "Fall and Recover" (with OQ-07) | Revised 2026-11-26 by D-39. Confirmed 2026-11-25 by the Project Owner at G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)), on test evidence (not exercised in play) | Items, death | Interprets C-3 without changing it |
| D-07 | Loadouts fixed at Embark | Confirmed 2026-11-25 by the Project Owner at G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)) | Items | |
| D-08 | Unsecured loot forfeited, not burned | Confirmed 2026-11-25 by the Project Owner at G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)) | Items, economy | |
| D-13 | No NPC buyback of loot | Evidence point: P5 (economy) | Economy | |
| D-14 | Cost-relative reward scaling | Evidence point: P4–P6 tuning | Economy | |
| D-21 | Weeks advance per expedition | Decided 2026-11-25 under [owner approval](https://github.com/TronkIshere/Luna-Dust/issues/91#issuecomment-7160407096): the Week advances by one when an expedition settles | Hub | Settled server-side by #91 |
| D-26 | Deterministic per-action RNG | Decided 2026-11-23 by the Project Owner. Per-accepted-command xorshift32, integer arithmetic and ordered golden replay checks. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/35#issuecomment-7107161704) | Rules layer | Commit-reveal/replay verifier **deferred** to the chain phase |
| D-36 | 640×360, 16 px tiles, staged combat view | Superseded 2026-11-26 by D-43 | Art | Final art direction is the team's |
| D-37 | Canto I envelope: prologue + Sanctuary, Ancient Ruins and Tidecaves, 4–5 enemy types and 2 two-rank bosses per region, 5 classes, named NPCs, 20–25 items. Supersedes D-34. | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/100#issuecomment-7170867115), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); [decision record](#d-37-decision-record) | Roadmap, all P6 content | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §1 |
| D-38 | The Awakened is an observer avatar who never dies permanently and fights only in the prologue. Town and guild NPCs cannot be attacked or die. Recruited adventurers keep C-1. | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)) | Rules, narrative | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §2 |
| D-39 | Fallen gear: the co-op partner may loot it; otherwise a 60-minute real-time recovery window on the same map, then burned. Revises D-06. | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); built in [#290](https://github.com/TronkIshere/Luna-Dust/issues/290) | Items, economy, server | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §2 |
| D-40 | Dust infection is the Blight status in Canto I (Moonmark stays [B]) | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)) | Combat | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §2 |
| D-41 | Five classes: Knight, Rogue, Barber-Surgeon, Dustreader, Priestess; 6–7 rank-restricted skills each. Julian (knight) and Alice (priestess) are story NPCs. Resolves OQ-01 and OQ-37. | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)) | Classes | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §2 |
| D-42 | English (default) and Vietnamese; the title "Luna Dust" is never translated | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)) | Client, content | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §2 |
| D-43 | Presentation grid: 640×360, 32 px tiles, 32×48 exploration, 144–160 px combat sprites, 12 px Vietnamese-capable pixel font, 2× detail tier for logo, key art and portraits. Supersedes D-36. | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/286#issuecomment-7170869200), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); [decision record](#d-43-d-44-and-d-46-decision-record) | Art, UI | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §4.1 |
| D-44 | Visual distinctiveness: no other game named in prompts or specs; original turn, target, health, stress and decision-bar signifiers | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/286#issuecomment-7170869200), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); [decision record](#d-43-d-44-and-d-46-decision-record) | Art, UI | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §4.2 |
| D-45 | Production ownership (revises C-12) | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)) | Process | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §3 |
| D-46 | Side-view layered combat stage, 11 backdrops with 4 light tones by overlay | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/286#issuecomment-7170869200), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); [decision record](#d-43-d-44-and-d-46-decision-record) | Art, client | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §4.3 |
| D-47 | Expression portraits are a separate asset class, shown on the left of the decision bar | **Decided** 2026-11-26 by the Project Owner ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358), [P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)) | Art, UI | [CANTO_I_PRODUCTION_SPEC](CANTO_I_PRODUCTION_SPEC.md) §3 |
| D-48 | Canto I plan proposals beyond canon: the Tidewarden's grotto and the waking niche under the Z0 cliff; the first contract goes to the Ruins; Maddened Merfolk retreat at 0 HP and are never killed on screen; Julian carries a shield and the Awakened does not; ITM_010 is a readable and ITM_011 folds into the Tide-Eye tooth charm; roster renames Maddened Merfolk and Dust-Drowned Miner (canon conflicts with Q30 and Q14) | **Decided under delegation 2026-11-26** ([P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); owner review batched at [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) | Narrative, art, rules content | [CANTO_I_PLAN.md](canon/CANTO_I_PLAN.md) §2, §3, §6.2, §7 |
| D-49 | Detail tier at 1080p: keep 2× density and present the detail layer at 1080p with sharp-bilinear scaling (×3 nearest, then ÷2 box filter); 720p, 1440p and 4K stay nearest. Applies D-43's 1080p check: nearest 1.5× was measured uneven (1/2 px art pixels); 3× density would make 720p and 1440p uneven instead. | **Decided under delegation 2026-11-26** ([P6 plan §11](planning/phases/P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26)); owner review batched at [#116](https://github.com/TronkIshere/Luna-Dust/issues/116); the 3× alternative stays open until #296 and #298 draw | Art, UI | [ART_BIBLE §9.4](ART_BIBLE.md#94-1080p-detail-tier-check-ac-4--d-49) |
| D-50 | Phase 6 art is placeholder and Phase 6.5 "Refactor Assets" replaces it. Phase 6 asset issues only need to run and let gameplay and flow be tested: no polish, no revision loops and no skills. Each carries "PLACEHOLDER, sẽ bị thay ở Phase 6.5", and every Phase 6 manifest entry carries `"placeholder": true`. Phase 6.5 opens after the Phase 6 asset issues close and runs alongside P6. Its art comes from Pixel Lab through its MCP server, generated by group and recorded with prompt, seed and parameters, then reviewed by the owner group by group. It ends at #332, and #126 (G2) waits for it. Amends D-45 for art only: Pixel Lab, directed by Claude from the art bible v2, produces the art. **Amended the same day:** the open Phase 6 asset issues #294, #295 and #297 use one shared placeholder for everything with the same function (per skill type, one enemy, one boss, per item slot). Their main deliverable is a detailed spec per skill, enemy and item in `docs/art/specs/`, which Phase 6.5 generates from. | **Decided by the owner 2026-11-26** (chat ruling; Pixel Lab integration chosen as MCP) | Art, all P6 asset issues, P7 release | [P6.5 plan](planning/phases/P6_5_REFACTOR_ASSETS.md) §11 |
| D-51 | Spec-first for the Phase 6 asset issues #294, #295 and #297 while Docker is unavailable: they start before the rules issues #105, #288 and #289 merge, from a provisional ID roster in their placeholder mappings (`game/assets/art/*/…_art.json`). Each rules issue reconciles its pack IDs with the roster and the spec as one of its own acceptance criteria (`scripts/ci/check_art_specs.py`). **Skill roster (#294), decided under delegation:** the 25 prototype skills of `content/core/characters.json` carried into `canto1:` under the same names; the Priestess kit from Lore XIII-F (Holy Rod Strike, Mending Touch, Uncertain Prayer, Cleanse Dust) plus two working skills, Vigil Hymn (party stress relief, which the Tidewarden needs) and Benediction (a blessing that can fail); the Awakened, Julian and Alice kits are the four Lore XIII-F skills each. 43 skills in all, within D-41's 6–7 per class (the spec's 47 assumed 7 each). Ranks of the new skills are provisional. **Enemy roster (#295), decided under delegation:** the 10 types and 4 bosses of CANTO_I_PLAN §2 as `canto1:<snake_case name>` (e.g. `canto1:dust_drowned_miner`); the placeholder boss phase change is a tint shown at HP ≤ 50 %, the threshold every Canto I boss card uses, because the wire view carries no phase field. **Item roster (#297), decided under delegation:** the 24 spec §6 items plus the prologue gear ITM_001 and ITM_002 (26, the CANTO_I_PLAN scope count) as `canto1:<snake_case name>`, the Lore Bible ITM number kept as a field; a sixth placeholder slot `material` because spec §6 lists materials as their own group; rarity treatment Common for gear, consumables and materials, Uncommon for the three monster trinkets, Story for the ITM story and lore items. | **Decided by the owner 2026-11-26** (chat: spec-first path); roster contents **decided under delegation 2026-11-26**, owner review batched at [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) | Art, rules content | [skills spec](art/specs/skills.md) |
| D-52 | Phase 6.5 may raise the art-pixel density where it helps: an asset can be drawn at 2× or more and shown scaled to its D-43 world size on the detail layer, so art pixels need not all be the same size on one screen (like a layer laid over the background). World sizes, grids and views stay (D-43, D-46). Icons are authored at 2×. Generation is minimised: one generation per batch in the P6.5 plan §6a (about 46 for the phase), palette-only variants recoloured with pxl, a reference sheet passed between related batches. The specs in `docs/art/specs/` may gain detail and the P6.5 plan may be changed by the team when that lowers cost or improves quality. Phase 6.5 is done by team members: a team member other than the generator reviews each asset group, and the owner's approval is not needed (amends D-50's owner review by group and the #332 owner approval). | **Decided by the owner 2026-11-26** (chat) | Art, P6.5 | [P6.5 plan §6–§6b](planning/phases/P6_5_REFACTOR_ASSETS.md#6-cost-rules-whole-phase), [ART_BIBLE §2](ART_BIBLE.md#2-grid-scale-and-density-tiers) |
| D-53 | Dynamic lighting is the game's job, not the art's: in Phase 6.5 everything the game lights (characters, enemies, props, tiles, backdrops, VFX) is drawn neutral-lit, with form and material shading from soft ambient only and no baked scene light, cast shadow, rim, glow halo or scene tint. #328 adds light, glow, cast shadows, rim and ambient at runtime; normal maps and occluders are derived from sprites by tools; emissive parts are drawn in their palette colours and lit from palette keys. UI and icons keep the fixed upper-left light (no runtime light reaches them). Generated sheets go through `tools/art/ingest.py` (cut by sheet cells, snap to the palette and binary alpha) before pxl fixes and validation (P6.5 plan §6c). A team member installs and runs Pixel Lab. Docker-dependent work stays parked. | **Decided by the owner 2026-11-26** (chat) | Art, lighting, P6.5 | [P6.5 plan §6c](planning/phases/P6_5_REFACTOR_ASSETS.md#6c-from-generation-to-the-game-d-53), [ART_BIBLE §3](ART_BIBLE.md#3-silhouette-proportion-and-light) |
| D-54 | Canto I telemetry (#112) is derived on the server from accepted, authoritative command replies, inside the command's transaction: four allow-listed events (`expedition_started`, `expedition_outcome`, `stress_break`, `dust_changed`), no client telemetry endpoint and no external analytics service. Rows hold only the pseudonymous account ID, session ID and game IDs, and are deletable for retention (not a source of truth). Playtest consent (#73) covers recording during P6; a player-facing opt-out and the retention period go to the P7 privacy and security review (#118). | **Decided under delegation** 2026-11-26 (P6 run, #112) | Telemetry, privacy | [LIVE_OPERATIONS §6.1](LIVE_OPERATIONS.md) |
| D-55 | World Director foundation (#111): the Canto I world-state variable is the world modifier in force for each region (append-only `world_modifier_activations`; only `ruins` until Canto I regions are playable, #114). An admin activation is validated by ADR-12 (`world-modifier-v1`, `light_decay_per_move` 1–100) and audited in the same transaction; `null` returns the region to the pack's modifier file; reusing a modifier ID and revision with a different value is refused (409), so a changed value needs a new revision. Embark pins the modifier like the pack version, and the Sanctuary view shows it as the risk preview. OQ-38 (world-state scope) and OQ-39 (canonisation) stay open. | **Decided under delegation** 2026-11-26 (P6 run, #111) | World Director, live ops | [LIVE_OPERATIONS §7](LIVE_OPERATIONS.md) |
| D-56 | Canto I items (#289): the pack holds the 26 D-51 roster items (the 24 first-stage items the issue's "20–25" counts, plus the prologue gear ITM_001/ITM_002) in `content/cantos/canto_01/items.json` (`canto1-items-v1`). Only non-story gear is tradeable (11 items: 5 class weapons, 3 armours, 3 trinkets); story items, prologue gear, consumables and materials (including the dust shard) are bound. The armour shard's lore varies on `canto1:moonwatch_beast_defeated` (B22). Saved bare p3 gear IDs migrate to the canto1 starter that lists them in `replaces`, the rest to `core:<id>`. Starters keep the p3 numbers; the provisional new numbers (Priestess rod 3–5 and +3 accuracy, the wick +3 % stress taken, the shell-scale ward −1 speed, bitter herbs −5 stress outside combat, murky water heals 3 in combat) are tuned with the simulator in #113. Lore text is drafted under D-48; owner review at #116. | **Decided under delegation** 2026-11-27 (P6 run, #289) | Items, economy, trade | [canto_01 README](../content/cantos/canto_01/README.md) |
| D-57 | Prologue and Sanctuary layout (#106): T01–T15 form one strict chain (so the T03 puddle is mandatory); new flags `FLAG_JOURNAL` (T03) and `FLAG_SEA_SEEN` (T04), and the Z0 exit needs `FLAG_GEAR` and `FLAG_SEA_SEEN`; T15 fires on using the fireplace (G17), entering the hall is the sign camera beat. Z0–Z2 are per-player instances (the issue's scope over Lore §1's "to Z1"); Z3 uses the cliff kit. Sanctuary (Z4 street, Z5 guild hall) is safe and shared; the south gate is its only exit, opens on `FLAG_GUILD_NAMED` and is marked by two lantern posts and Pell's bounty board; Corwin stands at the hall door, the well square is the trade spot, Odo, Marta and Sister Ines with the memorial. Owner review at #116. | **Decided under delegation** 2026-11-27 (P6 run, #106) | Level design | [walkthrough](level/PROLOGUE_AND_SANCTUARY_WALKTHROUGH.md) |
| D-58 | Canto I narrative data (#109): all Canto I text is `luna-narrative-v1` JSON in `content/cantos/canto_01/narrative/` referenced by `canto1:` IDs, and its EN/VI strings live in the shared `game/i18n/canto1.{en,vi}.json` tables (one pair per Canto pack, also holding item and enemy names) rather than a pack `strings/` folder. Story state uses `FLAG_*` names defined once (prologue flags in `triggers.json`, later flags in `narrative/flags.json`); dialogue only requests flags through `emits` and never sets state (R-6). The Vietnamese canon lines of Lore XVII/XVIII are used as written (three typo fixes flagged); the English is a translation. Additions to the canon dialogue (names given in Dialogue B, a choice-1 line in C, extra lines in D and the merchant scene, two lines for Julian when downed) are drafted under D-48 for the owner's review at #116. | **Decided under delegation** 2026-11-27 (P6 run, #109) | Narrative, localisation | [narrative checklist](canon/CANTO_I_NARRATIVE_CHECKLIST.md) |
| D-59 | Shared Sanctuary (#307): presence uses HTTP request-response polled by the client every 0.2 s (ADR-09, no push). The server is authoritative: each call acts only for the token's account; moves are ordered by `seq` and clamped to the area and to 140 px/s plus 24 px of jitter slack earned over one poll interval; presence is one row per account that expires 15 s after the last contact, so a reconnect replaces it and the seq carries on. A party is two players: the inviter leads, only the leader embarks it, each member then embarks their own company, and leaving disbands it (#309 decides co-op disbanding). Other players are shown by account ID only ("Wayfarer <id>"), never by email. One shared instance (shortcut until P7). | **Decided under delegation** 2026-11-27 (P6 run, #307) | Online co-op | [TECHNICAL_ARCHITECTURE §6](TECHNICAL_ARCHITECTURE.md) |
| D-60 | Canto I classes and skills (#105): `content/cantos/canto_01/classes.json` holds the 43 D-51 skills: the four prototype classes carried into `canto1:` with their numbers unchanged, the Priestess (HP 17, speed 4; Mending Touch heals 5–8 at 90 %; Uncertain Prayer is one 50 % roll healing the party 3–5 and relieving 3 stress; Vigil Hymn relieves 4 party stress; Benediction gives a 30 % damage ward for 2 turns at 70 %; Holy Rod Strike from ranks 1–4 at 1–3 with a 40 % Stun; Cleanse Dust removes Blight, D-40), and the Awakened, Julian and Alice prologue kits on Lore XVIII §6 numbers over the older spec values. New rules: a `party` target with one success roll; support skills now succeed at their accuracy so prayers can fail (every older support skill is at 100); `empower` and `ward` statuses; an `advance` movement. Prologue: "turn 4 of fight 2" is round 4; a fallen member is at 0 HP with no death roll and enemies skip them; everyone fallen = defeat and the fight resets. "Inside the GDD §11 bands" for a class means its death rate stays within the span of the accepted prototype classes. Numbers are re-tuned with #288/#289 content in #113. | **Decided under delegation** 2026-11-27 (P6 run, #105) | Classes, combat rules, balance | [class simulation](planning/phases/evidence/P6_105_CLASS_SIMULATION.md) |
| D-61 | Canto I enemies and bosses (#288): `content/cantos/canto_01/enemies.json` holds the 10 D-51 types and 4 two-rank bosses with region and tier spawn tables (D-37: 4–5 spawnable types and 2 bosses per region). A boss's phase change is announced by a dedicated tell skill, committed as an intent at ≤ 50 % HP; the phase changes when the tell resolves. Tidewarden heart tiers follow the party's highest stress (0–24 Calm, 25–49 Uneasy, 50–74 Distressed, 75+ Fraying; in Calm it Marks itself and does not attack). Fleeing merfolk are reported as `unit_died` with `source: "fled"`. Enemy combatants carry `type_id` and the exploration view `expedition.foe_type_id` (the lead type of the room's pool) so art is looked up by type. The Lamp-Keeper's light drain is modelled as Blind, and Howl, Murmur and High Tide hit one target, until arena interactions and area attacks get a contract change (#291/#113). Bosses are re-tuned with the #105 classes and #289 items in #113 (competent wins 100 % today). | **Decided under delegation** 2026-11-27 (P6 run, #288) | Enemies, bosses, combat rules | [boss simulation](planning/phases/evidence/P6_288_BOSS_SIMULATION.md) |
| D-62 | P14 asset program design (ADR-13, #435): one Anchor program with canonical PDA Core assets per game item, a single program custody PDA, on-chain listing escrow (seller signs once, buyer signs once), optional on-chain funded orders settled by service attestation, finalized-only application in Java, account-bound playable character rights with frozen records and transferable memorials after death (OQ-08 default, OQ-08/OQ-09 stay open), legacy memo-PDA custody assets kept as historical. | **Decided under delegation** 2026-12-03 (P14 run, #435) | Solana, custody, market, characters | [P14 program design](planning/phases/P14_PROGRAM_DESIGN.md) |
| D-63 | P14 pilot latency budget and indexing cadence (#451): visible pending within 2 s of a wallet resolving and game inventory within 5 s of finalized status reaching the service, on a healthy RPC, are the pilot budgets. Receipts are indexed every 1 s (`luna.chain.index-ms=1000` in the devnet pilot) and the wallet-gift holder refresh runs on its own 30 s schedule (`luna.chain.holder-refresh-ms`), because running that refresh on every index tick rate-limited the public devnet RPC. No batching is proposed and no fee sponsorship is activated. Measured after the change: 37 single-item attempts with an inventory step (10 new exports, 10 re-exports, 17 returns), 0 over either budget. | **Decided** by the Owner 2026-12-03 (#451: 2 s pending, 5 s inventory, 1 s / 30 s cadence, no batching or sponsorship in P14) | Solana, performance, operations | [PERF-01 evidence](planning/phases/evidence/P14_PERF.md) |
| D-64 | P14 devnet activation against P13 (#452 AC4): **HOLD**. Devnet stays restricted to the P14 qualification candidate. That means team-run private test wallets, the test mint and the local pilot stack, including demo data the team creates. Not available: invited or public players, a hosted public server and any wider devnet activation. Reason: the P13 §6.5 14-day measurement window with invited players has never run, so there is no data that meets the expansion column. Widening needs that window (hosted server, invited players, metrics read against §6.5) and a new Owner decision. Mainnet and real value stay out of scope (G3/G4). | **Decided** by the Owner 2026-12-03 (#452) | Solana, operations, rollout | [P14 gate evidence](planning/phases/evidence/P14_GATE.md#ac4-owner-activation-decision), [P13 §6.5](planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md) |
| D-65 | P15 browser architecture (ADR-14, #437 AC1/AC2): **code migration** to Vite 8.4.1 + TypeScript 6.0.3 strict + Phaser 4.2.1 with DOM/CSS UI, porting GDScript by behaviour. No Godot Web export is built; the Godot desktop package stays the parity reference until the P16 gate. Same-origin `/api` proxy, tokens in memory only, strict CSP, static hosting with hashed immutable assets, previous deploy kept for rollback, desktop Chrome/Edge/Firefox (current and previous major) and Safari 17+, mobile outside the baseline. Phaser 4 replaces the plan's Phaser 3 because 3.90.0 is the last 3.x release and Light2D parity needs Phaser 4 lighting with normal maps. | **Decided under delegation** 2026-12-04 (P15 run, #437; decision-maker role: Owner, delegated to the P15 runner by the instruction to execute P15 issue by issue) | Client, architecture, hosting | [ADR-14](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-14--p15-browser-architecture), [E-18](research/experiments/E-18.md) |
| D-66 | P15 local and offline rules (#437 AC3/AC5): **TeaVM 0.17.0 is feasible** and is the LOCAL path. The actual `server/rules` and `server/runtime` source, built at `--release 21` with I/O adapters (SHA-256 class-library shim, `ContentText.read`/`hex`, no OS file locks), runs in one module Worker. On the real `core` + `canto1` packs it gives the same content hash and replays all six #434 traces to the JVM state hashes. It settles seed 11 live, writes `settlements-v1.json` unchanged, restores it in a new instance, and opens a real desktop save. Storage: IndexedDB via `idb` 8.0.4, with a Web Lock for single ownership. Fallback if a later parity check fails: LOCAL stops and asks the Owner for a scope decision. The options are hosted-Java local play or keeping the desktop client for offline. A second rules implementation is never a fallback, and no local behaviour is dropped silently. | **Decided under delegation** 2026-12-04 (P15 run, #437; decision-maker role: Owner, delegated to the P15 runner by the instruction to execute P15 issue by issue) | Rules, offline, persistence | [E-18 §3](research/experiments/E-18.md#3-teavm-result) |
| D-67 | P15 reuse order and libraries (#437 AC4): for each need, take existing workspace code first (Java rules through TeaVM, `contracts/wire/schema.json`, content packs, localization IDs, Godot source assets through Node exporters), then a built-in browser API (`fetch` with `AbortController`, IndexedDB, Web Locks, Web Audio, DOM/CSS, `Intl`, service worker), then an already selected library (Phaser 4.2.1, Ajv 8.20.0, `idb` 8.0.4, `@solana/kit` 8.6.0 with `@solana/kit-plugin-wallet` 0.23.0 and `@wallet-standard/app` 1.1.1), and only then a new dependency or custom code, with the reason recorded in the issue. Bundle cost measured in E-18: Phaser + Ajv + spike code 395 KB gzip, `rules.js` 272 KB gzip, `idb` about 1 KB. Wallet cost is measured by WALLET (#453) before merge. No decorators: none of the selected libraries needs them, so `experimentalDecorators` stays off and the TypeScript decorator mode is "none". | **Decided under delegation** 2026-12-04 (P15 run, #437; decision-maker role: Owner, delegated to the P15 runner by the instruction to execute P15 issue by issue) | Client, dependencies | [ADR-14 versions](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-14--p15-browser-architecture) |
| D-68 | Browser error handling and session strategy (#442 AC8/AC11). One `ApiClient` normalises every failure at the transport into typed results: `rejected` (problem+json code), `unauthorized`, `update_required`, `unavailable`, `unknown_outcome`, `invalid_response` and `aborted`. Screens render them and never catch and rethrow. Reads retry on a network error, timeout or 5xx (4 attempts, 250 ms × 2ⁿ). A write retries only when the service deduplicates it by `Idempotency-Key`, and always with the same key and payload bytes. A write without a definitive answer is `unknown_outcome`, and the screen reads authoritative state before it allows a repeat. Tokens stay in memory per tab, so tabs never share a session (Java revokes a reused refresh token). Concurrent 401s share one refresh, and sign-out clears the tokens, aborts in-flight calls and drops late replies from the old session. | **Decided under delegation** 2026-12-04 (P15 run, #442; decision-maker role: Owner, delegated to the P15 runner by the instruction to execute P15 issue by issue) | Client, security, networking | [CONVENTIONS.md §5](../web-game/CONVENTIONS.md#5-talking-to-java), [BASE-01 evidence](planning/phases/evidence/p15-base/README.md) |
| D-69 | Browser local save and offline policy (#444 AC2, AC4, AC5). The local save is IndexedDB `luna-local` with two slots, `current` and `previous`, written together in one transaction. The record (`luna-local-save`, save version 1) holds the desktop save directory unchanged plus the journal of the run in progress. A run in progress is restored by replaying its journal from the files taken before it started, and only if the replay ends on the same reply and files; otherwise the last settled save opens. A save from a newer build, or one that cannot be read, is never overwritten without the player choosing export, restore previous or a new save. Desktop `settlements-v1.json` files import through Java's own migration. Local saves hold no credentials and reach no online state. The service worker pins one build per cache and never caches `/api`. | **Decided under delegation** 2026-12-05 (P15 run, #444; decision-maker role: Owner, delegated to the P15 runner by the instruction to execute P15 issue by issue) | Client, saves, offline | [CONVENTIONS.md §6](../web-game/CONVENTIONS.md#6-local-play), [LOCAL-01 evidence](planning/phases/evidence/p15-local/README.md) |
| D-70 | P15 closes with the browser wallet routes R32 (wallet link), R33 (item custody) and R34 (LD counter) as an approved exception. Under D-64 HOLD they stay in the desktop pilot only. The browser game is complete without a wallet: every other inventoried route passed the P15 gate. #453 is closed as deferred; its work (browser wallet pages, Java preparation and receipt paths for sale, funded orders and character records) restarts in the phase after an Owner decision that reopens devnet. Hosting for P15 is the local host (`web-game/deploy/serve.mjs`). | **Decided by the Owner** 2026-12-05 | Wallet, P15 scope, hosting | [P15_GATE.md](planning/phases/evidence/P15_GATE.md), [#453](https://github.com/TronkIshere/Luna-Dust/issues/453) |
| D-71 | The browser game is online-only. Playing needs a signed-in account with a complete player profile: an in-game name (guild naming rules, unique), a date of birth at or over the minimum age of 13 (checked by the service), and accepted terms (version recorded). Accounts made before this, or through the API with email and password only, complete the profile after signing in. The rules still run in the browser Worker, but the single-player save lives on the account (`/saves/v1`: current and previous slots, compare-and-set revision, 409 on a save changed elsewhere), not in IndexedDB. There is no offline mode: the service worker only retires the old offline cache. Supersedes the offline and local-save parts of ADR-14 and D-69 for the browser build; the Godot desktop client is unchanged. | **Decided by the Owner** 2026-12-05 | Accounts, saves, offline | [#503](https://github.com/TronkIshere/Luna-Dust/issues/503) |
| D-72 | Players meet and befriend each other online. Friends are mutual (request, then accept; a request back accepts), capped at 200, and found by in-game name. Players on the same story-map zone see each other through `/world/v1/presence` (position about once a second, seen for 15 s); the Sanctuary shows names and friends. A friend can be invited to a party from anywhere; accepting still needs both players in the Sanctuary, and parties stay two players. The co-op service keeps each expedition's replayed state between reads and replays only new events (writes still replay in full); test stacks check it against a full replay. | **Decided by the Owner** 2026-12-05 | Social, co-op | [#505](https://github.com/TronkIshere/Luna-Dust/issues/505) |
| D-35 | Daily allowance as Bound Dust (with OQ-10) | Deferred | Economy | Only once LD has trade value |
| ~~D-23~~ | ~~C# client and Rules Engine~~ | **Withdrawn** → ADR-01/02 | | Conflicts with C-13 |
| ~~D-24~~ | ~~ASP.NET Core with a shared C# rules engine~~ | **Withdrawn** → ADR-01/08 | | Conflicts with C-13 |

## 3. Open questions

| ID | Question | Recommendation | Class |
|----|----------|----------------|-------|
| ~~OQ-32~~ | ~~Team size, roles, availability, experience~~ | **Resolved** (Project Owner, 2026-11-21): 3 people working across all areas, flexible urgency-driven availability; experience not yet confirmed. See §3.1. | Resolved |
| OQ-02 | Client language | Folded into **ADR-02** | Evidence point: end of P1 |
| OQ-03 | Backend stack | Java confirmed (C-13). The Project Owner decided ADR-01 A on 2026-11-23. The Project Owner decided **ADR-08** on 2026-11-25: Spring Boot modular monolith, Maven, Java 25 LTS. | [ADR-01 approval](https://github.com/TronkIshere/Luna-Dust/issues/30#issuecomment-7107033815) · [ADR-08 approval](https://github.com/TronkIshere/Luna-Dust/issues/79#issuecomment-7156294561) |
| OQ-40 | Is an account and online connection required for Canto I? | **Yes: online-only with an account** (Project Owner, 2026-11-25, after G1) | [Approval](https://github.com/TronkIshere/Luna-Dust/issues/89#issuecomment-7160422421) · [Decision record](#oq-40-p5-decision-record) |
| ~~OQ-01~~ | ~~Class names and the prototype four~~ | **Resolved** (Project Owner, 2026-11-26, [approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358)) by D-41: Knight, Rogue, Barber-Surgeon, Dustreader, Priestess | Resolved |
| OQ-07 | Item loss model | Fall and Recover (D-06, confirmed at G1), revised 2026-11-26 by D-39 | Resolved by D-06 and D-39 |
| ~~OQ-37~~ | ~~Canto I: 3 or 4 classes~~ | **Resolved** (Project Owner, 2026-11-25, [#77](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)): **4 classes**. The barber surgeon gets a survivability check in [#257](https://github.com/TronkIshere/Luna-Dust/issues/257). **Superseded 2026-11-26 by D-41: five classes** ([approval](https://github.com/TronkIshere/Luna-Dust/issues/285#issuecomment-7170868358)) | Evidence point: P4 |
| OQ-41 | Dialogue and quest authoring tool | **Deferred to P6 entry** (Project Owner, 2026-11-22, [record](https://github.com/TronkIshere/Luna-Dust/issues/15#issuecomment-7082346340)): narrative production starts in P6 and there is no team writer yet. Input: [R-6](research/R-6_CONTENT_TOOLING.md) recommends Dialogue Manager for dialogue text, with quests and outcomes as server-readable ID-keyed data | Evidence point: P6 entry |
| OQ-21 | Business model, including free vs. paid Cantos | All mainline Cantos are free. Future NFT marketplace and external token revenue stay behind G3/G4. | Owner decided 2026-11-28. [Decision rationale](planning/phases/evidence/P7_99_BUSINESS_MODEL.md) · [#99](https://github.com/TronkIshere/Luna-Dust/issues/99). |
| OQ-39 | Who can canonise live-event outcomes | Narrative lead + creative director | Evidence point: before the first canonical event |
| OQ-05 | Canto I distribution and future blockchain channels | itch.io first, GitHub Releases mirror if safe, Epic conditional on publisher and submission requirements | Owner decided 2026-11-28. [Decision and policy evidence](planning/phases/evidence/P7_122_DISTRIBUTION.md) · [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) |
| OQ-36 | Canto release cadence | After Canto I telemetry | Evidence point: P8 |
| OQ-38 | One global world state or shards | One global world with regional variables | Evidence point: P8 (Canto I needs one variable) |
| OQ-42 | Player trading off-chain, before or without NFTs? | Direct barter and in-game LD sales in Sanctuary: resolved by the owner, built in P6 (`P6-BE-02`, deferred from P5). Public listings: direction 2026-11-25, off-chain in-game marketplace first, NFT bridge later ([approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)); those systems wait until gameplay and the Solana module are stable | Barter: P6 ([P5 two-client checkpoint](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) spec). Listings: P9 / future G3 · [P9 findings](#oq-08-oq-09-oq-10-and-oq-42-p9-findings) |
| OQ-08 | Dead characters' NFTs transferable? | Transferable, zero use | Deferred · [P9 findings](#oq-08-oq-09-oq-10-and-oq-42-p9-findings) |
| OQ-09 | "Stranger" penalty for traded veterans | Yes, briefly | Deferred · [P9 findings](#oq-08-oq-09-oq-10-and-oq-42-p9-findings) |
| OQ-10 | Bound Dust vs. single currency | A non-tradable credit | Deferred · [P9 findings](#oq-08-oq-09-oq-10-and-oq-42-p9-findings) |
| OQ-33 | Real-calendar lunar phases | Real calendar | Deferred |

### D-37 decision record

> **Status: DECIDED** (Project Owner, 2026-11-26, [approval](https://github.com/TronkIshere/Luna-Dust/issues/100#issuecomment-7170867115)). The envelope and asset budget of [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §1 and §5 replace the D-34 estimate. Recorded by [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`.

**Options and consequences.**

| Option | Content | Consequence |
|--------|---------|-------------|
| Keep D-34 | 1 hub, 1 region, 3–4 classes, 6–8 enemy types, 1 mini-boss + 1 boss | Fits ≈ 1 hour with margin, but drops the Tidecaves and the Priestess that the Lore Bible builds on |
| **D-37 (chosen)** | Prologue Z0–Z5 + Sanctuary; Ancient Ruins and Tidecaves; 4–5 enemy types and 2 two-rank bosses per region; 5 classes; named NPCs; 20–25 items with lore | Matches the canon. About +40 % content units over D-34 (`/scope-check`): 21 against 15, counted as regions + classes + enemy types + bosses. **Playtime may exceed ≈ 1 hour (C-10).** The owner accepted this risk: QA-02 re-measures it and the owner decides cuts at #116. |
| D-37 minus one region | Ruins only, with the Tidecaves in Canto II | Lowest risk, but contradicts the owner's ruling. Kept as the last step of the cut order, for the owner only. |

**Capacity check** (`/estimate`, 2026-11-26). Spec §5 budgets about **1,330–1,525 drawn pieces**:

| Group | Pieces |
|-------|--------|
| Combat rigs (8 × 30–40) | 240–320 |
| Exploration sets (8 full sets, 8 NPCs) | ≈ 240 |
| Enemies (10 × 8–12) and bosses (4 × 20–24) | 160–216 |
| Skills (47 icons, ≈ 118 key frames, ≈ 20 VFX strips) | ≈ 285 |
| Portraits | ≈ 60 |
| Item icons | 25 |
| Environment (tiles, overlays, prop variants, masks, 11 backdrops) | ≈ 280 |
| Front end | ≈ 40 |

Art is the critical path. At an assumed ≈ 75 pieces a week after the style slice, P6 takes **16 / 20 / 28 weeks** (optimistic / expected / pessimistic), against the 16–24-week plan. The code workstreams run in parallel: co-op BE-01…04, rules RL-01…04, client GD-01…03, LO-01. **Confidence: low.** There is no velocity history, and #292 `P6-ART-00` measures the real throughput. A slice pass rate below one half, or a budget overrun above 15 %, triggers the cut order.

### D-43, D-44 and D-46 decision record

> **Status: DECIDED** (Project Owner, 2026-11-26, [approval](https://github.com/TronkIshere/Luna-Dust/issues/286#issuecomment-7170869200)). The owner approved Claude's proposal in [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §4 as written. Recorded by [#286](https://github.com/TronkIshere/Luna-Dust/issues/286) `P6-DEC-43`.

| Question | Options considered | Chosen | Consequences |
|----------|--------------------|--------|--------------|
| World grid (D-43) | (a) the Lore Bible's 480×270; (b) 640×360; (c) a non-integer 960×540 for more text room | **(b) 640×360** | The only base size that scales by whole numbers to 720p, 1080p, 1440p and 4K. Matches the prototype, so no rework of P2–P4 scenes. Less room than (c) for Vietnamese text; the fallback is to raise the UI layer only. |
| Tiles and sprites (D-43) | 16 px tiles (D-36) or 32 px tiles; combat 120–144 px (Lore Bible) or 144–160 px | **32 px tiles, 32×48 exploration, 144–160 px combat, bosses 2 ranks up to 208 px** | More detail per character (owner request). About 30–40 drawn frames per combat rig, so in-betweens are done by code and rigs are paper-doll layers. Throughput is proven in the #292 style slice. |
| Text (D-43) | 8 px, 10 px or 12 px body line | **12 px pixel font with full Vietnamese** | Stacked marks (ệ, ở, ữ, ặ) need headroom that 8–10 px lines lack. Licence must be OFL, CC0 or CC-BY. Fit is tested in #287. |
| Detail tier (D-43) | (a) everything at world density; (b) 2× density for logo, key art, illustrations and portraits; (c) 3× | **(b) 2×**, with **(c) 3× as the fallback** | Finer front-end art without changing the world grid. **Risk:** 1080p is a 1.5× scale, so a 2× piece may show uneven pixels. #292 `P6-ART-00` checks it at 1080p; if pixels look uneven, the tier moves to 3×. World sprites never mix densities. |
| Combat stage (D-46) | (a) top-down combat in the room; (b) a side-view layered stage | **(b) side view, 640×272 over an 88 px decision bar, ranks 72 px apart** | Large sprites read clearly. 11 backdrops (1 prologue, 3 + 3 regions, 4 boss arenas), each in 4 light tones by overlay rather than redrawn art. |
| Distinctiveness (D-44) | Reuse common genre signifiers, or original ones | **Original signifiers:** dust halo and moon-shard turn marker, crescent target brackets, dust-vial HP bar, cracked stress crescent, initiative ribbon with intents | Mechanics may be shared, but the look and UI are ours. No other game is named in art prompts or specs. Each signifier must keep a non-colour cue (spec §4.4 item 9). |

**Engine compatibility:** Godot 4.7.2 (pinned). Integer scaling uses the project stretch settings (viewport mode, integer scale mode), and the detail tier uses a separate native-resolution CanvasLayer. #292 verifies both in the 1080p check. **ADR dependencies:** ADR-01 (the client is presentation only, so none of D-43, D-44 or D-46 may change the rules state hash) and ADR-04 part 2 (art ships in Canto packs). **GDD requirements:** GDD §10 (presentation) and §6.1 (enemy intents on the initiative ribbon).

**Review notes** (`/ux-review` on spec §4.2–§4.5, 2026-11-26): no blocking issues. Advisory items are carried to the screen issues. (1) The initiative ribbon overlays the top of the 272 px stage, because there is no separate band: [#300](https://github.com/TronkIshere/Luna-Dust/issues/300). (2) Skills in the 88 px decision bar are icons with tooltip names, to fit Vietnamese text: [#300](https://github.com/TronkIshere/Luna-Dust/issues/300). (3) The 12 px line needs ascender headroom for stacked marks: [#287](https://github.com/TronkIshere/Luna-Dust/issues/287). The accessibility dimension was not assessed, because no accessibility tier is committed. Spec §4.4 items 5 and 9 set the baseline.

### 3.1 OQ-32 decision record

> **Status: RESOLVED** (Project Owner, 2026-11-21). The answers are recorded below as given. Technical experience is **not yet confirmed**: it is recorded as a delivery risk, not as a skill level. Record roles, not personal data.

**Project Owner answers** (2026-11-21, decision maker: Project Owner)

| Field | Answer (as given) | Status |
|---|---|---|
| D3: team capacity | "Small team" | Confirmed **category only**. No headcount, roles per person, hours or experience given. |
| Qualified independent reviewer available | "None currently available" | Confirmed. The solo-review exception of the review policy applies (C-14, §1; [#151](https://github.com/TronkIshere/Luna-Dust/issues/151)). The policy text itself lives there, not here (decision D8). |
| D4: machine register | "AM-1 only" | Confirmed |
| D6: decision owners | "Project Owner owns all decision-owner responsibilities" | Confirmed |
| D7: PA-3 | "Replan" | Confirmed. PA-3 is replaced (§4). The re-plan direction is in [PHASE_BREAKDOWN §8](planning/PHASE_BREAKDOWN.md#8-timeline-assumptions-unverified-not-a-commitment). |
| Headcount | 3 people | Confirmed |
| Role coverage | All three work across every project area as needed. No fixed role boundaries, no mandatory role-to-person assignments, no permanent issue ownership. Anyone takes the most urgent or suitable task at the time. | Confirmed |
| Availability | Urgent, rush-oriented project. The team prioritizes it and increases working time as needed. No fixed weekly hours and no full-/part-time split for planning. | Confirmed: flexible and urgency-driven. No hour figures are recorded. |
| Experience (Godot 4, Java servers, PostgreSQL, Solana) | Not provided | **Not yet confirmed.** No repository evidence exists. Recorded as a delivery risk (below), not as skill levels. |

**Options and consequences.** The consequences are taken from the existing plan. They are not recommendations.

| If the confirmed team… | Consequence | Source |
|---|---|---|
| matches PA-3 (4–6 FTE, ≥ 1 Godot dev, ≥ 1 Java dev, 1–2 artists, designer/writer, part-time audio and production) | PA-3 kept with a reason. The §8 estimates stay as stated (still unverified). The P1 time-box stays provisional at 5–8 weeks until [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01` sets it. | [PHASE_BREAKDOWN §8](planning/PHASE_BREAKDOWN.md#8-timeline-assumptions-unverified-not-a-commitment), [P1 plan](planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md) |
| is smaller than 3 FTE, or mostly part-time | P0 replanning trigger: re-plan the P1 time-box and the phase estimates. Durations scale with the inverse of the FTE ratio. Fewer P1 areas can run in parallel (the #6 capacity check). | [P0 plan §2](planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md#2-scope), [PHASE_BREAKDOWN §8](planning/PHASE_BREAKDOWN.md#8-timeline-assumptions-unverified-not-a-commitment) |
| has no Godot or no Java capability | P0 replanning trigger. Team learning-curve risk: P1 is sized from OQ-32, with pairing on unfamiliar areas. Under ADR-01 A/C, Java rules work competes with Java backend work. | [P0 plan §2](planning/phases/P0_ALIGNMENT_AND_ENVIRONMENT.md#2-scope), [PHASE_BREAKDOWN §9](planning/PHASE_BREAKDOWN.md#9-capacity-and-timeline-risks) |
| has less art capacity than PA-3 | Art production risk: P6 slips. Mitigations: validate the pipeline at G0, fallback scaling, early asset budget. | [PHASE_BREAKDOWN §9](planning/PHASE_BREAKDOWN.md#9-capacity-and-timeline-risks) |
| is larger than PA-3 | More P1 areas can run in parallel. Estimates are re-done after OQ-32 and P1, not before. | [PHASE_BREAKDOWN §8](planning/PHASE_BREAKDOWN.md#8-timeline-assumptions-unverified-not-a-commitment) |
| has only one contributor, who is also the owner | The rows above apply as relevant. Also, the rule "≥ 1 approving review by someone other than the author" cannot be met, so the review policy covers it: C-14 (§1), [#151](https://github.com/TronkIshere/Luna-Dust/issues/151). | [GITHUB_WORKFLOW §5–§6.1](planning/execution/GITHUB_WORKFLOW.md) |

**P1 matching (#1 AC 3).** Every P1 research area (R-1…R-6) and experiment (E-01…E-14) is matched to the **flexible team pool** (any of the 3 people). The pool has capacity for each item: up to 3 items can be in progress at once, one per person. Items are pulled by urgency and readiness, not assigned permanently. [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01` sets the order, the time-box and the capacity check.

**Delivery risks from unconfirmed experience** (no skill levels assumed):
- Godot 4, Java servers, PostgreSQL and Solana familiarity is unknown, so P1 effort per item is uncertain. Mitigation: P1 is research-first (verified references before experiments), and #6 keeps time-box contingency.
- Learning a stack and building on it compete for the same 3 people. Mitigation: pair on the first item in an unfamiliar stack, then work solo.
- The Solana spikes (E-12–E-14) and the rules-boundary prototypes (E-07/E-08) are the most experience-sensitive. Mitigation: their time-box overrun rule (P1 plan, more than 25 % → Project Owner review) applies.

**Machines to verify for [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02`** (Project Owner: "AM-1 only")

| Machine | Role | OS and version | Runs the Solana validator |
|---|---|---|---|
| AM-1 | Project Owner's authoring workstation | Windows 11 Home Single Language 10.0.26300, x64 (read-only inventory, 2026-11-21) | Yes: required by #4 AC 1 on every registered machine |

**Decision ownership** (Project Owner: "Project Owner owns all decision-owner responsibilities")

| Decision area | Decision-owner role |
|---|---|
| ADR-01…ADR-12 | Project Owner |
| Owner-only decisions | Project Owner |
| Gate acceptance G1 / G2 | Project Owner |
| Other phase gates | Project Owner |

**PA-3:** replaced. Reason: Project Owner decision D7, "Replan". New text in §4: 3 people, flexible, urgency-driven.

**Phases flagged for re-planning:** every phase estimate in PHASE_BREAKDOWN §8 (re-planned there for 3 people), and the P1 time-box (set by [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01`).

**Decision:** OQ-32 **resolved**, 2026-11-21, decision maker: Project Owner. Experience is not yet confirmed; this does not block resolution. It is handled as a risk above and should be confirmed by the Project Owner when it is known.

## 4. Provisional assumptions

| ID | Assumption | Resolved by |
|----|-----------|-------------|
| PA-1 | Canto I is online-only with an account | Confirmed by OQ-40 on 2026-11-25 ([approval](https://github.com/TronkIshere/Luna-Dust/issues/89#issuecomment-7160422421)) |
| ~~PA-2~~ | ~~Client, Rules Engine, and server share .NET/C#~~ | **Withdrawn** (C-13). ADR-01 selects Java rules and a thin Godot client. |
| PA-3 | ~~A team of 4–6 FTE (at least 1 Godot dev, at least 1 Java dev, 1–2 artists, designer/writer, part-time audio and production)~~ **Replaced** (Project Owner, D7 and OQ-32, 2026-11-21): **3 people**. Anyone works on any area; there is no fixed role ownership. Availability is flexible and urgency-driven, with no fixed hours. Experience is not yet confirmed. The Project Owner holds every decision role, separately from task execution. Planning model: [PHASE_BREAKDOWN §8](planning/PHASE_BREAKDOWN.md#8-timeline-assumptions-unverified-not-a-commitment). | OQ-32 (resolved), §3.1 |
| PA-4 | The Canto I envelope targets approximately 90 minutes of normal human first play and 16–24 weeks of production | D-37 envelope, revised C-10 playtime. #306 measures first play before G2. |
| PA-5 | Godot desktop builds meet the PC-first target | E-06 / P1 |

## 5. Deferred [C] (documented possibilities, not requirements)

Mainnet token launch · token supply and allocation · large-scale economy simulation · production marketplace and withdrawals · NFT delegate-authority models · commit-reveal seeds and a public replay verifier · on-chain governance · royalties · custody and proof-of-reserves · an autonomous AI game master · a live-operations dashboard UI · event scheduler and community goals (post-launch [B], P8) · large-scale multiplayer and co-op · guilds · deep endgame · detailed content for unreleased Cantos · a DLC store or runtime content download · modding · mobile and web builds · positional stealth validation.

*Not deferred:* Solana **learning and standalone spikes** happen in P1. The complete **simulated** module is P9.

## 6. Rejected

| Idea | Reason |
|------|--------|
| Resurrection, paid revival, item insurance | Violates C-1/C-3 |
| Transferable daily LD, login rewards, per-kill or time-online LD | Bots, claim-and-sell loops |
| NPC buyback of loot | A farmable faucet |
| A second token, dungeon marks, settlement vouchers | Fragmentation. Violates C-2. |
| Paid random packs | Gambling risk |
| Open or competitive PvP | Unfair with permadeath and a traded economy. [Bounty hunts](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#62-abandonment-bounties) are limited turn-based encounters that preserve characters and gear. |
| History/renown granting stats | Inflation |
| Unchecked duplication of critical rules across languages | Divergence risk for death and burns. Any multi-implementation option (ADR-01 B) **requires** a shared specification and conformance tests. |
| Pay to skip time | Pay-to-win |
| A/B testing reward rates or death odds | Fairness |
| Corpse runs | Exploitable. Long-lived locks. |

## 7. Resolved inconsistencies

| ID | Issue | Resolution |
|----|-------|-----------|
| R-01 | "Afflicted" for stress 75–99 vs. Affliction at 100 | 75–99 = Fraying |
| R-02 | Four brief class names are Darkest Dungeon's | Original working names |
| R-03 | Placeholder rewards ignored costs | Cost-relative reward principle |
| R-04 | A login-based daily allowance contradicts "play because you want to" | Play-triggered, non-transferable (when introduced) |
| R-05 | README titled "dev3pack" | README rewritten |
| R-12 | v1 docs designed the whole long-term game | Consolidated to 8 docs. v1 archived. |
| R-13 | v1 MVP assumed long content | Canto I scope |
| R-14 | Solana and marketplace rules labelled confirmed | Relabelled as preferred and proposed |
| R-15 | Unlabelled proposals in the World/Live Ops/Economy docs | PROPOSED labels added |
| R-16 | GDD implied server authority in the offline prototype | Reworded |
| R-17 | Desperate Retreat vs. recovered gear | Aligned |
| R-18 | "Contract"/"Week" undefined | Glossary |
| R-19 | Live-event rewards vs. a nonexistent Canto I emission budget | Pre-approved ranges until a budget exists |
| R-20 | `world_events`/WebSocket listed as Canto I infrastructure | Post-launch |
| R-21 | G1 needed prototype logging | Local play logs added |
| R-22 | Dangling shared-seed contract pointer | Removed |
| R-23 | C-8 vs. NFT-only trading | OQ-42 permits direct in-game trade. NFT marketplace listings are a separate future feature. |
| R-24 | The Phase Breakdown assumed ADR-01 option A (Java-only rules, thin client) in P2–P5 | P2–P5 made architecture-neutral. Comparative E-07 added. ADR-01/05 kept open. |
| R-25 | All Solana learning postponed to P9 | Source-code research and standalone spikes (E-12…E-14) in P1. P9 = complete simulated module. |
| R-26 | Godot RPG-system research narrowed to Java projects | R-2 covers Godot RPG systems regardless of ADR-01. E-01…E-05 added. |
| R-27 | P0 required decisions that need research evidence | P0 now needs only OQ-32, C-13, and environment. Others moved to their evidence points. |
| R-28 | ADR-06/08/11 decided at P5 start, while the platform track begins earlier | Decided at platform-track start |
| R-29 | "Exactly-once" presented as a simple guarantee | Replaced by effectively-once outcomes via transactions, idempotency, deduplication, and recovery (ADR-07) |
| R-30 | Modifier hooks and pack conventions came only in P6 | Hooks in P2/P3 (ADR-12). Pack conventions and migration validated before P6 (E-16). |
| R-31 | Reference list was unnamed and unverified | Concrete URLs. Verification status marked. Facts checked in P1. |

## 8. Top risks

| Risk | Mitigation |
|------|-----------|
| The core loop isn't fun | G1 before content and game-specific backend work |
| Rules-boundary choice made on bias rather than evidence | E-07 with criteria fixed before implementation |
| Java rules work competing with Java backend work | Capacity-aware ADR-01. Generic-only P5 work before G1. |
| Godot ↔ Java integration overhead | Contract tests, IP-1 early, E-11 |
| Team learning curve | P1 sized from OQ-32 |
| Art production capacity | G0 validation, fallback scaling |
| Canto I scope creep | D-37 envelope, cut order (ROADMAP §8) |
| Canon contradictions across Cantos | Canon tiers, Canon Bible, Mystery ledger |
| Save breakage across Cantos | E-16 before P6, stable IDs, migrations |
| Settlement bugs (wrongful deaths, burns) | Effectively-once design, chaos tests, deterministic replay |
| Blockchain stigma, storefront bans | Chain optional and late (OQ-05) |
| Regulatory exposure | No token without G3/G4 and a legal review |

### G1 P4 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). **G1: iterate.** The [P4 report](planning/phases/evidence/P4_PLAYTEST_REPORT.md) has machine data only:
- M3 passes as a baseline.
- M5m trace coverage is 98.1 %, and the remaining gaps are fixed in `p4-74-playtest-3`.
- M4 is a machine timing baseline.
- M1a, M1b, M2 and M5 have no human data, so G1 is not demonstrated.

Options considered:
- **Pass on the machine baseline.** The fun criteria would stay unmeasured into P5.
- **Iterate.** One time-boxed week.
- **Pivot.** Re-plan P5–P7, with no evidence that the loop fails.

Consequence: a time-boxed P3/P4 repeat, [#257](https://github.com/TronkIshere/Luna-Dust/issues/257) `P4-ITER-01`, runs until 2026-12-02:
1. Tune darkness stress (53 % of breaks).
2. Check barber surgeon survivability (20.8 % deaths).
3. Play 3 developer sessions on the tuned build.
4. Re-score G1.

The owner makes the final G1 call at the gate ([#78](https://github.com/TronkIshere/Luna-Dust/issues/78)). D-03…D-08 are confirmed, and stress numbers stay tunable. OQ-37 is resolved as 4 classes. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)

**Amended 2026-11-25** ([#257](https://github.com/TronkIshere/Luna-Dust/issues/257#issuecomment-7158983973)): there is no tuning. The darkness and barber surgeon findings were machine-agent artifacts ([report §6](planning/phases/evidence/P4_PLAYTEST_REPORT.md#6-iteration-addendum-257)). The iteration is now the 3 developer sessions and the re-score.

**Gate, 2026-11-25** ([#78](https://github.com/TronkIshere/Luna-Dust/issues/78#issuecomment-7159112440)): **G1 = pass, human data owed.** After #257 closed without logged human sessions, the owner passed G1 on the machine baseline and their own play. M1a, M1b, M2 and M5 stay unmeasured and are owed before G2 in [#265](https://github.com/TronkIshere/Luna-Dust/issues/265).

### ADR-02 P1 decision record

2026-11-23 · Project Owner. Use typed GDScript throughout the P1/P2 Godot client. A C# module requires a new recorded exception with measured benefit and supported export targets. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/31#issuecomment-7107489158) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-02-decision-and-evidence)

### ADR-04 P1 decision record

2026-11-23 · Project Owner. Use versioned JSON for authoritative gameplay definitions and Godot Resources for presentation, joined by stable content IDs. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/33#issuecomment-7107499560) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-04-decision-and-evidence)

### ADR-05 P1 decision record

2026-11-23 · Project Owner. Bundle a Java process for the prototype and use HTTP/JSON request-response over loopback. Keep online transport for P5. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/34#issuecomment-7107509951) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-05-decision-and-evidence)

### ADR-10 P1 decision record

2026-11-23 · Project Owner. Use a Java BlockchainPort behind a transactional outbox with a deterministic mock and an optional local-validator adapter. Gameplay remains fully playable with the adapter disabled. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/36#issuecomment-7107520497) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-decision-and-evidence)

### ADR-11 P5 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Own accounts with Argon2id password hashing, short-lived JWT access tokens validated by Spring Security, opaque rotating refresh tokens with family revocation on reuse, and rate-limited login with temporary lockout. Wallet linking later attaches to an existing account through signed messages. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/81#issuecomment-7156659523) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-11-decision-and-evidence)

### ADR-04 part 2 P5 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Canto content ships as packs with `<pack>:<id>` IDs, an integer version per pack, deprecation instead of deletion, server-side activation with versions pinned at Embark, and idempotent per-character save migration outside active expeditions. Confirms D-31. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/96#issuecomment-7159675214) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-04-part-2-decision-and-evidence)

### OQ-40 P5 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Canto I is online-only with an account; PA-1 is confirmed. Options considered: online-only (selected); online plus an offline mode without persistent economy (two play paths to build and keep apart); deferring the choice (blocks #90). Consequences: P5 delivers the online loop only (#93) and keeps the bundled local runtime for tests, the simulator and development, not as a player mode; P6 content assumes server-side activation (ADR-04 part 2); P7 must provide hosted infrastructure with TLS and availability targets, including the hosted staging deferred to P7. No P5/P6 issue needs re-scoping. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/89#issuecomment-7160422421)

### Economy direction and ADR-10 P9 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Economy direction: a player-driven gear economy in the Solana ecosystem, fun first and earning optional; an in-game marketplace first and a Solana item bridge later; real value only after G3/G4 with an economic model, legal review, storefront strategy and anti-bot controls. ADR-10 final: devnet approved for P9 as the on-chain verification network behind a default-off flag; solanaj; tLD (decimals 0) on devnet; Metaplex Core NFTs conditional on a Java spike; weapon withdraw/deposit bridge; devnet marketplace and conversion simulation; one wallet per account. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9)

### OQ-21 business model decision

2026-11-28 · Project Owner (recorded from the owner's chat instruction). All mainline Cantos are free on the normal game account. Authored chapters and between-Canto activities support long-term play and community participation. The project intends to explore NFT marketplace and external token revenue after G3/G4, following the off-chain-first sequence from Phase 9. Eligible gear acquired with other Solana ecosystem tokens may be used in expeditions after deposit and approval of combat eligibility rules. Powerful bonuses carry meaningful drawbacks and loadouts are capped and tested to prevent a systematic advantage from spending. Direct studio token sales, payment assets, marketplace fees and royalty terms remain separate decisions. [Evidence and alternatives](planning/phases/evidence/P7_99_BUSINESS_MODEL.md) · [PR #369](https://github.com/TronkIshere/Luna-Dust/pull/369).

### OQ-05 distribution decision

2026-11-28 · Project Owner (recorded from the owner's chat instruction). Distribute free, wallet-free Canto I on itch.io. Add a GitHub Releases mirror in a separate public release-only repository if the downloadable packages and repository can be safely separated from private development material. Skip the mirror if that condition cannot be met. Revisit Epic Games Store if the paperwork and submission requirements are practical. Explore Solana ecosystem support by contacting its gaming team. Any endorsement, funding or commercial relationship requires a response and agreement from Solana. Future token or NFT distribution stays behind G3/G4 and a separate platform policy review. [Policy evidence and outreach draft](planning/phases/evidence/P7_122_DISTRIBUTION.md) · [PR #370](https://github.com/TronkIshere/Luna-Dust/pull/370).

### OQ-08, OQ-09, OQ-10 and OQ-42 P9 findings

2026-11-26 · Findings from the P9 simulation ([#143](https://github.com/TronkIshere/Luna-Dust/issues/143)). No decision: all four stay open and their status above is unchanged. OQ-08: P9 bridges weapons, not characters; a Core asset can be frozen or burned on chain (E-17), so either answer is enforceable if characters ever become NFTs. OQ-09: not exercised, because the current direction trades gear, not characters. OQ-10: the game ledger and tLD are separate and settlement mints only to a linked wallet; a bound credit could stay ledger-only while a tradable share is minted, once an emission model exists. OQ-42: the chain lock for a bridge works on a real validator; the in-game marketplace and bridge wait for the item-ownership model ([#283](https://github.com/TronkIshere/Luna-Dust/issues/283)). [Gap analysis](planning/SOLANA_REAL_INTEGRATION_GAPS.md)

### ADR-08 P5 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Use Spring Boot as the online shell of a single-deployable modular monolith, built with Maven as a multi-module project on Java 25 LTS. The rules module stays framework-free. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/79#issuecomment-7156294561) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-08-decision-and-evidence)

### ADR-09 P5 online decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Confirm HTTP/JSON request-response over TLS for online commands, with the same request types as the loopback transport. Server push stays deferred until live events need it. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/79#issuecomment-7156294561) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-09-online-decision-and-evidence)

### ADR-06 P5 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). PostgreSQL is the source of truth, accessed with explicit SQL through Spring JdbcClient and migrated with Flyway. Expeditions keep an append-only command log keyed by `(expedition_id, seq)` with snapshots at suspend and settlement. The ledger is double-entry in integer minor units with reversal-only corrections and no hard deletes. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/80#issuecomment-7156659002) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-06-decision-and-evidence)

### ADR-07 part 2 P5 decision record

2026-11-25 · Project Owner (recorded on the owner's behalf). Exactly-once execution is not assumed. Outcomes are effectively-once: one transaction per outcome, client-supplied keys or `seq`, stored responses for duplicates, and settlement keyed by expedition ID. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/80#issuecomment-7156659002) · [Decision details](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-07-part-2-decision-and-evidence)
