# Luna Dust — Live Operations and the World Director

> Labels: [/README.md](../README.md). The World Director is a CONFIRMED direction. The principles and framework below are PROPOSED (D-33). Everything here is a **[B] framework**, except the Canto I foundation (§7), which is **[A]**. Specific events are content, created by the team.

## 1. Purpose

The **World Director** is the team's ability to schedule, run, and steer world events and global conditions after release, so the world keeps moving between Cantos. It is a **controlled live-operations system**: people decide, and automation executes. It is not an AI game master (an autonomous AI director is DEFERRED [C], and there is no strong reason for one).

Principles:
1. **The team owns canon.** Players influence outcomes. The team decides what becomes canonical (WORLD_AND_CANTOS §3).
2. **Events are data.** Most events need no client update. They combine existing modifier types, regions, enemies, and rewards (TECHNICAL_ARCHITECTURE §3).
3. **Fair and pinned.** An event's modifiers and rewards are pinned at Embark. A change never alters an expedition already in progress.
4. **No fear of missing out on power.** Events can offer unusual rewards, risks, cosmetics, and story. They never offer power unobtainable later. Missing an event is never a punishment.
5. **Inside the economy.** Once an emission budget exists (ECONOMY_AND_ITEMS §2), event rewards draw from it like everything else. Until then (Canto I), reward modifiers stay within pre-approved ranges.
6. **Nothing kills you offline.** World changes never affect characters who are not in an expedition.

## 2. Scales of consequence

| Scale | Example | Driven by | Persistence | Canon? |
|-------|---------|-----------|-------------|--------|
| **Individual** | Your character died. Your company completed a contract. | Rules Engine | Permanent for that company | No: it is *history* (memorials, Chronicles) |
| **Regional world state** | Threat level in a region rises. A route becomes dangerous. | Automated rules + Director settings | Temporary, decays or resets | No |
| **Global community event** | All players contribute to holding back an incursion | Aggregated player activity | For the event's duration, then archived | No, unless canonised |
| **Canonical development** | The outcome of an event changes the world in the story | **Team decision** after an event concludes | Permanent | Yes (Live canon → referenced in a Canto) |

Not every player action affects the world. Only actions an event or world-state variable explicitly counts (e.g., "successful extractions in region X") feed aggregation.

## 3. Building blocks

| Block | What it is | Notes |
|-------|-----------|-------|
| **World state** | Named variables held by the server: global (e.g., `eclipse_active`) or regional (e.g., `c01.catacombs.threat` 0–5) | Each Canto declares the variables it introduces (WORLD_AND_CANTOS §5.2 "Live hooks") |
| **Modifier** | A data-defined gameplay change built from the Rules Engine's modifier vocabulary (light decay ×1.2, enemy family weight, reward ×, hazard on) | Applied to expeditions at Embark when their conditions match |
| **Event** | A scheduled or triggered package: `id, name, description/fiction (team), schedule or trigger, scope (region/global), modifiers, participation goal (optional), rewards, outcome rules, canon status` | Defined in data and reviewed before scheduling |
| **Community goal** | A server-side counter aggregated from qualifying actions, with thresholds | Counted at Settlement, so it is effectively-once (deduplicated) and cheat-resistant |
| **Outcome** | What happens when an event ends: automatic world-state changes, plus *proposed* canon outcomes awaiting team confirmation | Canon is never applied automatically |
| **Announcement** | In-game presentation: a Sanctuary notice, NPC line, banner, or region marker | Uses existing assets. New art and music ship with client updates. |

Pre-approved content: an event may only use released places, factions, and enemies, or new ones the team has already approved and shipped in the client.

## 4. Event lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT: team defines event data
    DRAFT --> SCHEDULED: reviewed and approved
    SCHEDULED --> ACTIVE: start time or trigger reached
    ACTIVE --> RESOLVING: end time / goal met / cancelled
    RESOLVING --> CONCLUDED: automatic outcomes applied, rewards settled
    CONCLUDED --> CANONIZED: team confirms a canon outcome (optional)
    SCHEDULED --> CANCELLED
    ACTIVE --> CANCELLED: emergency stop (in-progress expeditions keep pinned conditions)
```

Every transition is audited. Rollback is allowed only for world state and pending rewards, and only where it cannot touch settled player outcomes. Deaths and burns are never rolled back, except for verified bugs (GDD §9).

## 5. Human direction vs. automation

| Human (team) | Automated (systems) |
|--------------|---------------------|
| Plans major events and their fiction | Starts and ends scheduled events |
| Decides when narrative developments happen | Applies modifiers when conditions match |
| Chooses canonical outcomes | Aggregates community progress at Settlement |
| Responds to unexpected community behaviour | Decays regional world state over time |
| Approves new event templates and parameter ranges | Distributes rewards within the budget |
| Can pause or cancel anything | Monitors, alerts, and logs everything |

**Proposed automated rhythm:** a light background cadence that runs without staff, such as recurring lunar-phase modifiers (possibly tied to the real lunar calendar, OQ-33) and regional threat that rises when a region is neglected and falls when it is cleared. Human-planned events layer on top.

## 6. Monitoring ("world health")

Watched per region and globally, with alerts on out-of-band values:

- **Gameplay:** active players, expeditions, extraction rate, wipe rate, character death rate, expedition length, class usage, break frequency, return-after-death rate.
- **Events:** participation, goal progress, reward totals vs. budget, drop-off.
- **Economy:** LD emitted vs. burned (net supply change), median balance, sink mix. Later: trade volume and concentration.
- **Retention:** D1 / D7 / D30, returning players after events and after Canto releases.

A detailed metric catalogue with trigger actions is in `archive/v1/BALANCING_AND_ANALYTICS.md` §5.

### 6.1 Basic telemetry (Canto I, #112)

The server records gameplay and economy events in `telemetry_events` (migration `V10__telemetry.sql`). `Telemetry.observe` derives them from the authoritative request and reply of each accepted command, inside that command's transaction: a rolled-back command records nothing, and a replayed command (stored reply) records nothing again. The client sends no telemetry, so there is no ingestion endpoint and no external analytics service.

| Event | Recorded when | Data |
|---|---|---|
| `expedition_started` | `start_run` accepted | `pack_version`, `tier`, `roles` (classes, party order) |
| `expedition_outcome` | the reply carries a settlement receipt | `ending`, `dust_awarded`, `deaths`, `survivors`, `burns` (counts), `causes` (death causes) |
| `stress_break` | a `stress_break` event in the reply | `source`, `result` (affliction or clarity) |
| `dust_changed` | a settlement award, or a Sanctuary balance change the ledger mirrors | `delta` (signed), `source` (`settlement` or the command, e.g. `recruit`, `rest`) |

Each row also holds the pseudonymous `account_id`, the `session_id` and `occurred_at`. No email, name, character name, address, IP or free text is stored. The event list is an allow-list, checked in code and by a table CHECK; `data` is limited to 2048 bytes. A violation throws (`unknown telemetry event: <name>`, `telemetry data over 2048 bytes: <event>`) and the command fails with `500 internal_error` rather than dropping the event. Telemetry is not a source of truth: rows may be deleted for retention.

The queries for the core metrics above are in `server/service/src/main/resources/telemetry/metrics.sql`, one per metric, each over a `:since`/`:until` window: `active_players`, `expeditions`, `extraction_rate`, `wipe_rate`, `character_death_rate`, `expedition_length_seconds` (median), `class_usage`, `break_frequency` (breaks per expedition), `return_after_death_rate`, `dust_emitted`, `dust_burned`, `net_supply_change`, `median_balance` and `sink_mix`. `TelemetryTest` runs every query against seeded events. Event and retention metrics and trade metrics are later work; dashboards and alerts are P8.

## 7. Phasing

P8 work is temporarily stopped. The team is using the pause to develop the story and study how community actions can produce visible consequences in the shared world and later Cantos. See the [P8 research direction](planning/phases/P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md#temporary-pause--2026-11-28) for the scope of the pause and its relationship to canon approval.

| Stage | Capability | Level |
|-------|-----------|-------|
| **Canto I foundation** | Server-driven config (`active_cantos`, content flags), at least one regional world-state variable, a small modifier vocabulary, modifiers pinned at Embark and shown in the risk preview, an audit log. Operated by config deploy or an admin API. | **A** |
| Post-launch v1 | Event definitions and a scheduler, announcements, event rewards within the budget | B |
| Post-launch v2 | Community goals, outcomes, regional threat automation, archived event history visible to players | B |
| Later | Live operations dashboard: view world state, schedule and edit events within approved parameter ranges, monitor participation and rewards, audit view, safe rollback of event state | C |
| Rejected for now | An autonomous AI game master | C / deferred |

**Canto I foundation as built (#111).** World state is one regional variable per playable region: the World Director modifier in force (`world_modifier_activations`, append-only; only `ruins` is playable). The vocabulary is ADR-12 `world-modifier-v1` (`light_decay_per_move`, 1–100). An admin sets it with `POST /admin/world/regions/{region}/modifier {"modifier": <definition> | null}` (null returns the region to the pack's `content/core/modifier.json`) and reads it with `GET /admin/world`. Out-of-range or unknown fields are rejected (`invalid_modifier`), a changed value needs a new revision (`modifier_revision_conflict`), and an unknown region is `region_not_found`. Each activation writes a `world.modifier_activated` audit row with the value, in the same transaction, besides the `admin.request` row. An Embark pins the modifier in force, the command log records it, and replay uses the logged one, so an activation affects only expeditions embarked afterwards. The Sanctuary view carries the modifier the next Embark pins, and the client shows it in the risk preview. `active_cantos` and content flags are the pack activation of #97. Events, scheduling and world-state scope beyond this (OQ-38) remain later work.

## 8. Example event categories (illustrative, not content)

| Category | Built from |
|----------|-----------|
| Celestial event (e.g., an eclipse) changes dungeon conditions | Global world-state flag + light/enemy modifiers |
| Surge of monster activity in a region | Regional threat variable + enemy weight modifiers + reward × |
| Faction operation against another faction | Event with faction-tagged contracts + community goal + outcome |
| A visitor arrives at the Sanctuary | Event-gated NPC and dialogue (assets already in the client) |
| A new threat or boss becomes available | Event that unlocks pre-shipped content via a content flag |
| A safe route becomes dangerous | Regional modifier on specific room tags |
| A limited event with unusual risks and rewards | Event modifiers + cosmetic or story rewards |
| Community progress advances world state | Community goal → outcome → (optional) canon |
