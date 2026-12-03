# Luna Dust chain assets v1 (devnet)

On-chain contract of the `luna_assets` program ([ADR-13](../../../docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-13--p14-asset-program), [design](../../../docs/planning/phases/P14_PROGRAM_DESIGN.md)). Source: [`server/chain-programs/`](../../../server/chain-programs/). [luna_assets.json](luna_assets.json) is the Anchor IDL generated from that source and is the structural specification. Devnet and localnet only. Nothing here carries real value.

## Addresses and authorities

| Name | Derivation (program = `luna_assets`) | Role |
|---|---|---|
| Program | see [Deployments](#deployments) | Upgrade authority: offline deploy key, never on the service host |
| `config` | `["config"]` | Admin key (`set_config`, `set_paused`, `retire_item`), service key, fee schedule, allowed mint, collections, `paused` |
| `custody` | `["custody"]` | Core owner of every returned or listed asset; update authority of both collections. Only the program signs for it |
| Equipment collection | `["collection", "equipment"]` | Core collection of exported gear |
| Canonical asset | `["asset", item_key]`, `item_key = sha256("luna:item:" + instance_id)` | One address per game item forever |
| `ItemRecord` | `["item", item_key]` | `asset`, `state` (`AtWallet`, `InCustody`, `Listed`, `Retired`), `last_op`, `exports`, `legacy` |
| Character collection | `["collection", "character"]` | Core collection of character records |
| Character asset | `["character-asset", character_key]`, `character_key = sha256("luna:character:" + character_id)` | One record per character, frozen while alive |
| `CharacterRecord` | `["character", character_key]` | `asset`, `state` (`Active`, `Retired`), `snapshot`, `last_op` |

The service key signs `export_item`, `release_item`, `register_legacy` and `recover_stray`. It cannot change the config, fees, mint or admin. A holder signs `return_item`. A direct wallet gift is a plain Core `TransferV1` (pass the equipment collection); it calls no program and pays no fee.

## Instructions (equipment custody)

| Instruction | Signer | Requires | Effect | Event |
|---|---|---|---|---|
| `export_item(op_id, item_key, name, uri, historical)` | service | not paused; no record for `item_key` | Creates the canonical asset owned by `wallet` | `ItemExported` |
| `register_legacy(op_id, item_key)` | service | not paused; asset is a Core asset outside any other collection | Records a P9 keypair asset as the item's canonical asset | `LegacyRegistered` |
| `return_item(op_id, dest_commitment)` | holder | not paused; record `AtWallet`; signer is the Core owner | Asset → `custody`; record `InCustody` | `ItemReturned` |
| `release_item(op_id)` | service | not paused; record `InCustody`; owner is `custody` | Same asset → `wallet`; `exports += 1` | `ItemReleased` |
| `recover_stray(op_id)` | service | record `AtWallet` but owner is `custody` (plain transfer, no `return_item`) | Asset → `wallet` after an operator decision | `StrayRecovered` |
| `retire_item(op_id)` | admin | record `InCustody` | Burns the asset; record `Retired`, item key can never export again | `ItemRetired` |
| `set_paused(paused)` / `set_config(args)` | admin | — | Pause or change roles and fees (fees ≤ 20 %) | `Paused` |

`dest_commitment = sha256(account_id + "|" + server_salt)`. No game account ID appears on chain. Java applies a `ItemReturned` only when `op_id` matches its pending return operation and the commitment matches that account; anything else is quarantined.

Every event has `version` (1) and `op_id` (16 bytes, the Java operation UUID). Java decodes events from `getTransaction` at `finalized` commitment and keys them by `(signature, event index)`. Errors are Anchor custom codes from 6000 in the order of `LunaError` in the IDL; new codes are only appended.

## Instructions (character records)

| Instruction | Signer | Requires | Effect | Event |
|---|---|---|---|---|
| `enrol_character(op_id, character_key, name, uri)` | service | not paused; no record for the key | Creates the record asset in the character collection, owned by the linked wallet, with a Core PermanentFreezeDelegate set to frozen | `CharacterEnrolled` |
| `snapshot_character(op_id, uri)` | service | not paused; `Active` | New approved metadata URI; `snapshot += 1` | `CharacterSnapshot` |
| `retire_character(op_id, uri)` | service | — (not blocked by pause) | Memorial URI, freeze lifted, state `Retired`. Repeating is a no-op. No instruction leaves `Retired` | `CharacterRetired` |

Metadata always carries `status` (`active-record` or `memorial`) and `grants_gameplay: false`. Examples: [active](../../../docs/chain/characters/example-active.json), [memorial](../../../docs/chain/characters/example-memorial.json).

Adapter mapping (design §6): the roster, progression, permadeath and loadouts are read only from PostgreSQL. A character record is never exported, equipped, sent on an expedition or returned; Java calls `enrol_character` only for a living character of a playable class after its first completed expedition, on the player's opt-in, `snapshot_character` on an approved request, and `retire_character` in the same worker pass that records the death. Receiving a memorial creates nothing in the game. Prologue kits are never enrolled.

## Integration example (Java adapter)

1. Withdraw: lock the item, write the operation (`op_id`, `item_key`, wallet), enqueue an outbox intent. The worker builds `export_item` (or `release_item` when the record is `InCustody`) with the service key as fee payer, commits the signed wire, then sends it.
2. Return: create a pending return with a new `op_id` and the commitment, give the client the unsigned `return_item` instruction with accounts `holder, config, record, asset, custody, equipment_collection, core_program`. The holder signs once. The worker sees the finalized `ItemReturned` and restores the item.
3. Gift outside Luna Dust: no event. The reconciler reads the Core owner (bytes 1..33 of the asset account) and updates the expected holder.

Account order for each instruction is in the IDL. [`tests/custody.test.mjs`](../../../server/chain-programs/tests/custody.test.mjs) builds every call.

## Deployments

| Cluster | Program ID | IDL SHA-256 |
|---|---|---|
| localnet (tests) | `GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56` | recorded per release in the gate evidence |

The program keypair is kept outside the repository (`%USERPROFILE%\.luna-dust\luna_assets-program.json`). Devnet deployment is recorded by OPS-01.

## Build and test

In WSL or Linux with Anchor 1.2.2, the Solana CLI and Node 22, from `server/chain-programs/`:

```sh
npm ci
anchor build
anchor test --validator legacy   # solana-test-validator, Metaplex Core cloned from devnet
```

Copy `target/idl/luna_assets.json` here after an interface change.
