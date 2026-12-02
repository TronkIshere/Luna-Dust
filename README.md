# Luna Dust

![Luna Dust banner showing Aeloria across the sea beneath a fractured moon](docs/media/luna-dust-banner.png)

**Luna Dust** is an online dark fantasy RPG with top-down pixel art and turn-based tactical combat. Lead a company of adventurers into ruins left by a lunar catastrophe. Read enemy intent, manage stress and supplies, and decide when to push deeper or extract. Death is permanent. Fallen equipment can be recovered in the same expedition or lost forever.

The story unfolds through **Cantos**, authored chapters that introduce new regions, characters and expeditions. Every mainline Canto is free through a standard game account. **Canto I has a verified private release candidate.** The public release is on hold. [Release evidence](docs/planning/phases/evidence/P7_PRIVATE_RC.md) · [Development status](docs/planning/PHASE_STATUS.md)

## Gameplay

- **Prepare at Sanctuary.** Recruit adventurers, assemble a party, and choose a contract, equipment and supplies.
- **Explore changing dungeons.** Follow story landmarks through seeded rooms with branching routes, discoveries and extraction points.
- **Fight in ranks.** Read enemy intent, use class skills, and choose when to guard, reposition or commit to an attack. Light, stress and attrition carry weight between fights.
- **Extract and rebuild.** Secure what you found, recover what you can, and bring home a company with a history. The Chronicle records the expeditions and losses that shaped it.

## Screenshots

### Fallen Shrine

![Top-down exploration at the Fallen Shrine in Canto I](docs/media/fallen-shrine.png)

### Sanctuary Guild Hall

![The Sanctuary Guild Hall with NPCs, an oak floor and the lit Luna Dust hearth](docs/planning/phases/evidence/P65_GUILD_HALL_OAK.png)

### Tidewarden

![A turn-based boss encounter with Tidewarden, showing the party formation and combat HUD](docs/media/tidewarden.png)

## Logo

![Transparent Luna Dust wordmark with a fractured moon forming the letter D](game/assets/art/phase65/title/wordmark.png)

## Long-Term Play and Community

Luna Dust aims to extend its lifespan by giving players reasons to return for tactical combat, the next chapter, and the people they play with. The game is designed to welcome players who have no interest in play-to-earn (P2E). An expedition should be worth repeating for its choices, discoveries and consequences. The Chronicle preserves the stories players build around their companies, including runs that end in loss.

Free mainline Cantos keep friends on the same story. Between chapters, the long-term plan is to use the World Director for rotating expedition conditions and shared objectives. Guild challenges, newcomer runs and creator showcases can give players practical ways to participate. The team is exploring how collective choices could leave visible consequences in later story beats. The closed beta will measure voluntary repeat play, return after a loss, and day-7 and day-30 retention to learn what brings players back. [Business model and player retention](docs/planning/phases/evidence/P7_99_BUSINESS_MODEL.md) · [Live operations plan](docs/LIVE_OPERATIONS.md)

## Solana Technical Implementation

Luna Dust uses Solana for weapon ownership and for moving Luna Dust (LD) in and out of the game. All gameplay, the economy ledger and crafting remain with the game server. Every chain feature is switched off by default and runs only on Solana devnet.

### Network and asset standards

- **Network:** Solana devnet. The server refuses to start against mainnet, and devnet access requires an explicit approval flag. A local validator and a mock adapter cover development and tests.
- **Weapons:** [Metaplex Core](https://developers.metaplex.com/core) assets.
- **Luna Dust:** an SPL Token-2022 test mint with six decimals.
- **Wallets:** any Wallet Standard wallet, such as Phantom, Solflare or MetaMask with a Solana account. To link a wallet, the player signs a single-use server challenge, and the server verifies the Ed25519 signature.

### On-chain asset architecture

- A withdrawn weapon becomes a Core asset in the player's linked wallet. The server keeps the asset address against the original in-game item ID, template and issuer.
- While the asset is outside the game, the in-game item is locked. It cannot be equipped, traded or taken on an expedition.
- The chain records who owns the asset. Stats, durability, equipment and combat stay in the game's own records.
- Chain writes go through a transactional outbox. The worker stores the signed transaction before sending it and resends the same signature after an ambiguous response, so a retry never mints or pays twice.

### Weapon ownership lifecycle

`Mint → Withdraw → Transfer → Deposit → Verify → Reconcile`

| Step | What happens |
|---|---|
| Mint and withdraw | In town, the holder withdraws an eligible weapon. The server mints a Core asset straight into the linked wallet and locks the in-game item. |
| Transfer | The asset can move between wallets. The devnet marketplace sells it for test LD in a transaction both wallets sign. The seller receives 95 %, the issuer 3 % and the treasury 1 %, and the remaining 1 % is burned. |
| Deposit | The current holder signs a transfer to the game's custody address. The weapon returns, under its original item ID, to the account that deposited it, which can be a buyer rather than the original owner. |
| Verify | The server credits a deposit or a sale only after the transaction is `finalized` and the asset's on-chain owner matches the expected address. |
| Reconcile | `ChainReconciler` runs every 10 minutes and on demand. It compares asset owners and token balances with the server's records and stores each run. |

### Security and ownership verification

- Deposits, withdrawals and LD transfers are credited only after a finalized transaction whose instructions match what the server issued.
- Every operation is idempotent, keyed by an idempotency key or a transaction signature. A repeated deposit, payout or proof is applied once.
- Wallet links use single-use challenges that are bound to one account and expire after 5 minutes. One wallet can link to only one account.
- While any reconciliation run reports a mismatch, the weapon bridge stops withdrawals, deposits and listings with `bridge_reconciliation` until an operator resolves it. Mismatches also write an audit alert.
- No private key is stored in the repository. The devnet authority keypair and the attestation signing key are configured outside the code.

### Phase 13: ecosystem expansion

**Portable weapon ownership**
- Weapons move between the game and external wallets in both directions.
- The game tracks the holder of a withdrawn weapon across transfers and records drift without blocking a legitimate sale.
- A deposited weapon keeps its identity and returns under its original item ID.

**Guild-funded crafting orders**
- A guild or player locks LD in escrow to order gear. Another player accepts the order and delivers from their Forge inventory to get paid. Suppliers need no wallet.
- Orders expire after 72 hours and refund the escrow. Settlement, the 2.5 % fee and the 2.5 % burn are recorded in the game ledger, not in an on-chain program.
- The Sanctuary market has an **Orders** tab.

**External ecosystem integration**
- [Ecosystem contract v1](contracts/ecosystem/v1/README.md) is a versioned schema for asset ownership records, orders, receipts and settlement events.
- Integration keys are revocable and carry a spending limit. A key can fund and cancel only its own orders.
- Anyone can read public orders, asset ownership and a settlement event feed without an account.
- Each settlement event carries an Ed25519 attestation that a third party can verify.
- [`guild-order-bot.mjs`](tools/integrations/guild-order-bot.mjs) is a standalone integration. It funds an order, follows the feed and verifies each signature.

[Ownership](docs/planning/phases/evidence/P13_OWNERSHIP.md) · [Funded orders](docs/planning/phases/evidence/P13_FUNDED_ORDERS.md) · [Integration](docs/planning/phases/evidence/P13_INTEGRATION.md) · [Phase plan and closure](docs/planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)

### On-chain and off-chain responsibilities

| On chain (Solana devnet) | Off chain (game server) |
|---|---|
| Weapon assets (Metaplex Core) | Combat, exploration and expedition rules |
| Wallet ownership | Inventory, equipment and item locks |
| Weapon transfers and marketplace sales | Crafting, Forge and crafting orders with escrow |
| Test LD deposits, withdrawals and burns | The double-entry LD ledger, fees and settlement |
| Finalized transaction records | Verification, reconciliation and the audit log |

The game stays playable without a wallet, and reconciliation never changes gameplay state.

### Development scope

Luna Dust targets Solana devnet for its hackathon build. The integration demonstrates working ownership, transfer and settlement flows. It does not claim production readiness, a mainnet deployment or a completed security audit. Real-value trading and new tokens stay behind separate approval gates. Expansion beyond Phase 13 is **on hold** until a 14-day devnet measurement window meets the phase thresholds.

Devnet receipts: [weapon mint, sale and deposit](docs/planning/phases/evidence/P9_WEAPON_MARKET.md) · [LD deposit and withdrawal](docs/planning/phases/evidence/P12_3C_MARKET_LD_PILOT.md)

## Financial Plan

The studio budgets each free Canto against unrestricted cash and committed funding, with **zero assumed crypto proceeds or NFT marketplace fees** in the base case. Production includes writing, engineering, art, audio, localization, and QA. Operating costs cover hosting, backups, support, moderation, software, and contingency. Each scope review protects an operating reserve. Optional cosmetics and supporter offers are candidates for testing. Real-value trading remains conditional on separate approval and G3/G4 validation.

### Four-Month Canto Budget

Illustrative USD scenarios with **$24,000 in opening cash**. The reserve equals two months of operating costs.

| Scenario | Canto production | Monthly operations | Monthly settled receipts | Closing cash by month (M1 / M2 / M3 / M4) | Required reserve |
| --- | ---: | ---: | ---: | --- | ---: |
| Zero crypto, no other receipts | $12,000 | $2,000 | $0 | $19,000 / $14,000 / $9,000 / $4,000 | $4,000 |
| Conditional future marketplace | $12,000 | $2,000 | $1,000 | $20,000 / $16,000 / $12,000 / $8,000 | $4,000 |
| Cost overrun, no receipts | $14,400 | $2,500 | $0 | $17,900 / $11,800 / $5,700 / −$400 | $5,000 |

The base case reaches its reserve exactly. The overrun case needs **$5,400** in additional unrestricted cash or equivalent savings to preserve its reserve.

### Twelve-Month Operating Example

This separate zero-revenue scenario requires **$52,000** in opening cash, including $24,000 for two Cantos, $24,000 for a year of operations, and a $4,000 year-end reserve.

| Quarter | Planned work in the example | Production | Operations | Closing cash |
| --- | --- | ---: | ---: | ---: |
| Q1 | Build the first chapter | $9,000 | $6,000 | $37,000 |
| Q2 | Finish the chapter, support players, and review scope | $3,000 | $6,000 | $28,000 |
| Q3 | Build the second chapter if funding and delivery checks pass | $9,000 | $6,000 | $13,000 |
| Q4 | Finish the second chapter, support players, and plan the next cycle | $3,000 | $6,000 | $4,000 |

At $24,000 in opening cash, this schedule has a $28,000 funding gap against the reserve. Both tables use illustrative figures. Actual costs, committed cash, payment timing, and settled receipts determine when a chapter can be funded. [Detailed financial model and approval criteria](docs/planning/phases/evidence/P7_371_FINANCIAL_PLAN.md)

## Docs

| Document | What it covers |
|----------|----------------|
| [GAME_VISION.md](docs/GAME_VISION.md) | Identity, pillars, player experience, principles |
| [GAME_DESIGN_DOCUMENT.md](docs/GAME_DESIGN_DOCUMENT.md) | Core gameplay systems: loop, exploration, combat, characters, stress, death, extraction, presentation |
| [WORLD_AND_CANTOS.md](docs/WORLD_AND_CANTOS.md) | World premise, canon rules, narrative frameworks, the Canto template, Canto I framework, what the team authors |
| [ECONOMY_AND_ITEMS.md](docs/ECONOMY_AND_ITEMS.md) | Luna Dust, currencies, equipment, item loss and burning, the future marketplace and NFT layer |
| [TECHNICAL_ARCHITECTURE.md](docs/TECHNICAL_ARCHITECTURE.md) | Godot client, Rules Engine, backend, persistence, Canto content architecture, future blockchain integration |
| [LIVE_OPERATIONS.md](docs/LIVE_OPERATIONS.md) | The World Director, world state, live events, monitoring |
| [Development Environment](docs/DEVELOPMENT_ENVIRONMENT.md) | Local setup, testing and exports |
| [Art Bible](docs/ART_BIBLE.md) | Pixel art direction, lighting, materials and asset standards |
| [Financial and Economy Plan](docs/planning/phases/evidence/P7_371_FINANCIAL_PLAN.md) | Cash runway, funding assumptions, player incentives and decision gates |
| [ROADMAP.md](docs/ROADMAP.md) | Development milestones vs. Canto releases, gates, priorities |
| [OPEN_QUESTIONS_AND_DECISIONS.md](docs/OPEN_QUESTIONS_AND_DECISIONS.md) | Confirmed directions, decisions awaiting approval, open questions, deferred and rejected ideas, risks |

### Planning

| Document | What it covers |
|----------|----------------|
| [PHASE_BREAKDOWN.md](docs/planning/PHASE_BREAKDOWN.md) | Development phases P0–P9, dependencies, integration points, estimates |
| [PHASE_STATUS.md](docs/planning/PHASE_STATUS.md) | Phase status tracker |
| [RESEARCH_AND_REFERENCE_PLAN.md](docs/planning/RESEARCH_AND_REFERENCE_PLAN.md) | Research areas, reference repositories (verification pending), experiments E-01…E-16 |
| [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md) | Open architecture decisions ADR-01…12 (rules boundary, client language, contracts, persistence, Solana simulation) |
| [phases/](docs/planning/phases/) | Detailed Phase Plans P0–P9 (scope, workstreams, dependencies, parallel groups, integration checkpoints, tests, risks, closure) |
| [execution/PHASE_ISSUE_INDEX.md](docs/planning/execution/PHASE_ISSUE_INDEX.md) | Every GitHub issue by phase, with dependencies and readiness |
| [execution/ISSUE_DEPENDENCY_GRAPH.md](docs/planning/execution/ISSUE_DEPENDENCY_GRAPH.md) | Phase and cross-phase dependency graphs |
| [execution/PARALLEL_EXECUTION_PLAN.md](docs/planning/execution/PARALLEL_EXECUTION_PLAN.md) | Parallel work groups and the critical path |
| [execution/INTEGRATION_CHECKPOINTS.md](docs/planning/execution/INTEGRATION_CHECKPOINTS.md) | All integration issues and their combined acceptance |
| [execution/GITHUB_WORKFLOW.md](docs/planning/execution/GITHUB_WORKFLOW.md) | Labels, milestones, branches, PRs, integration and merge rules |
| [issue-context/INDEX.md](docs/planning/issue-context/INDEX.md) | One execution-context and handoff document per GitHub issue (#1–#144) |
| [execution/PROJECT_CONTEXT.md](docs/planning/execution/PROJECT_CONTEXT.md) | Stable cross-project facts and hard constraints for every work session |
| [execution/CLAUDE_SESSION_STARTUP.md](docs/planning/execution/CLAUDE_SESSION_STARTUP.md) | Paste-ready session start, continuation and recovery procedure |
| [execution/ISSUE_CONTEXT_WORKFLOW.md](docs/planning/execution/ISSUE_CONTEXT_WORKFLOW.md) | When and how context documents are created, updated and invalidated |
| [execution/SESSION_HANDOFF_TEMPLATE.md](docs/planning/execution/SESSION_HANDOFF_TEMPLATE.md) | Handoff formats: single issue, multiple prerequisites, integration, recovery |
| [execution/EXECUTION_READINESS_AUDIT.md](docs/planning/execution/EXECUTION_READINESS_AUDIT.md) | Execution-readiness audit and verdict (2026-11-20); issue audit matrix in [ISSUE_AUDIT_REPORT.md](docs/planning/execution/ISSUE_AUDIT_REPORT.md) |

Validate the context system with `python scripts/planning/issue_context.py check` (needs `gh`), or `check --offline` (files only).

`docs/archive/v1/` is **archived, historical material and not the current source of truth.** It holds the earlier, much longer draft documents: full skill tables, formulas, database schema, tokenomics, and draft lore. They are **non-authoritative**: nothing in them is canon or an approved requirement. Use them only as optional reference when a topic is picked up. The owner decided on 2026-11-21 to keep the archive in the repository, so do not delete it.

### How to read the labels

**Status** (what has been decided):

| Label | Meaning |
|-------|---------|
| **CONFIRMED** | A project direction set by the project owner. Change only via the decision log. |
| **PROPOSED** | A recommendation awaiting team approval |
| **OPEN** | Unresolved. Tracked as `OQ-xx`. |
| **DEFERRED** | Intentionally postponed |
| **REJECTED** | Considered and rejected, with a reason |

**Planning level** (how much design it gets now):

| Level | Meaning |
|-------|---------|
| **[A] Design now** | Defined enough for the team to start building |
| **[B] Framework only** | Purpose, place, and relationships are defined. Details come later, mostly from the team. |
| **[C] Deferred / research later** | Recorded so it isn't forgotten. It must not consume development time now. |

A documented future possibility is **not** an approved requirement. **All numbers are provisional** unless marked CONFIRMED.

### Glossary

| Term | Meaning |
|------|---------|
| **Luna Dust (LD)** | The primary currency, and the lunar residue in the lore. A server-side currency until a blockchain integration is justified. |
| **Canto** | A narrative release that adds a defined portion of story, locations, and content |
| **World Director** | The team's ability to schedule and steer live world events and conditions (LIVE_OPERATIONS) |
| **World state** | Server-held variables describing the live world (regional threat, faction pressure, active modifiers) |
| **Modifier** | A data-defined change to gameplay conditions (e.g., "darker dungeons") built from a fixed vocabulary the Rules Engine supports |
| **Company / Captain** | The player's roster and account. The player is the Captain. |
| **Sanctuary** | The hub settlement between expeditions (working name). The team names it. |
| **Expedition** | One run into a dungeon, from Embark to Settlement |
| **Contract** | An expedition offer chosen at the Sanctuary: region, objective, reward preview |
| **Week** | Hub time step. One Week passes per completed expedition, not in real time. |
| **Embark** | Commit a party, gear, and supplies. They become locked. |
| **Extraction** | Leaving through an extraction point. It secures loot. |
| **Desperate Retreat** | Leaving anywhere outside combat. Survivors live, but found loot is forfeited. |
| **Settlement (of an expedition)** | The server step that finalises outcomes **effectively once**: retries and crash recovery never duplicate effects |
| **Stress / Break** | 0–100 psychological pressure. At 100 a character Breaks into an Affliction (or, rarely, a Clarity). |
| **Temperament** | A character's hidden stress-response type (Fight, Flight, Freeze, Fawn) |
| **Last Breath** | The state at 0 HP. Further harm can kill. |
| **Fallen** | Gear of a dead character. It can be recovered during the expedition, or it is burned. |
| **Burn** | Permanent destruction. An on-chain burn for items minted as NFTs. **A transfer to a treasury is never a burn.** |
| **Authoritative rules layer** (also "Rules Engine") | The deterministic rules that decide or validate gameplay outcomes. The Java backend is the final authority for persistent outcomes (C-13). Where the rules execute is open (ADR-01). |
| **Chronicle** | The automatically recorded history of a character or item |
