# Client and rules contract v0

Status: frozen for P2. The Project Owner approved v0 for both consuming roles on 2026-11-23. [Sign-off](https://github.com/TronkIshere/Luna-Dust/pull/190#issuecomment-7107624874) · [ADR-03](../../docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-03--clientserver-contract) · [JSON Schema](schema.json)

## Vertical slice coverage

| Flow | Request | Events and views |
|---|---|---|
| Start and walk the rooms | `start_run`, `move` | `run_started`, `room_entered`, exploration view with visible exits and encounters |
| Enter a fight | `engage` | `battle_started`, round and turn start, combat view with visible intents and action options |
| Inspect and act | `preview`, `use_skill`, `pass_turn` | Projected preview, ordered resolution/HP/status events, skip and last-breath events, updated view |
| End a turn, battle or run | Authoritative result of the preceding command | Turn or round transitions, `unit_died`, `battle_ended`, `run_ended`, victory or defeat |
| Resync | `get_view` | Latest visible snapshot and authoritative revision |

## Requests and results

The client keeps the initiating `session_id` stable across retries. For `start_run` it chooses a fresh opaque ID and sends revision zero. The server owns session authority, starting data and seed. A session pins `rules` and `content` versions. `request_id` correlates an HTTP exchange. An idempotency key identifies a command within its session and is scoped to the same canonical command and expected revision. A matching retry returns the same committed result with the new request ID. Reusing a key with different input returns `idempotency_conflict`. An unknown or stale revision does not mutate the session. A client can resync with `get_view` before choosing a new command.

On a newly accepted command the server advances the view revision once. The ordered `events` array is the presentation sequence for that revision. The client deduplicates a retried result by session and revision and does not replay its animation twice. Queries are read-only. The rules replay sequence from ADR-07 is server-owned and distinct from the wire revision. Identifiers are opaque strings. Numeric values are bounded to JSON-safe integers for consistent Java and Godot decoding. Gameplay range and state validation belongs to the rules engine beyond the structural schema.

## Hidden information and projection

Project snapshots, action options, previews and events for the active viewer before serialization, from explicit allowlists. Keep the authoritative data model separate from the DTO. Source IDs and private status timing, enemy rolls and seeds, true intent, unrevealed rooms and per-intent distortion markers stay on the rules side. Visible status stacks and remaining durations follow the visibility policy. Enemy intent and previews expose only their presented fields. `frame` describes the view, while a resolved event exposes only the outcome the player actually observes.

All payload objects are closed. The server sends stable error codes and a retryability flag, keeping exception and validation details out of wire responses. Schema validation constrains field names and types. Verify projection using negative tests with known hidden truth, because a valid public field can still hold the wrong value.

## Versioning and change notes

Record the old/new contract version, affected messages and issues, compatibility impact, migration and positive/negative tests in a change-note PR. Both consuming roles approve changes. Update the affected issue contexts and run both Godot and Java contract checks before merge once those consumers exist. [Repository shared-contract policy](../../docs/planning/execution/GITHUB_WORKFLOW.md#8-shared-contracts-coordinating-conflicting-changes)
