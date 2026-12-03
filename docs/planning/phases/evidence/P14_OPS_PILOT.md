# P14 OPS-01 controlled devnet pilot

Evidence for [#439](https://github.com/TronkIshere/Luna-Dust/issues/439) `P14-OPS-01`. Run on 2026-12-03 (12:26 UTC) from build `ca68e5b2` plus this issue's branch, with [`server/compose.devnet.yml`](../../../../server/compose.devnet.yml) on the developer machine (Docker Desktop). Operations: [runbook § Devnet pilot](../../../OPERATIONS_RUNBOOK.md#devnet-pilot-p14).

## Deployment

| Item | Devnet value |
|---|---|
| Cluster identity (`getGenesisHash`) | `EtWTRABZaYq6iMfeYKouRu166VU2xqa1wcaWoxPkrZBG` |
| `luna_assets` program | [`GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56`](https://explorer.solana.com/address/GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56?cluster=devnet), deployed in slot 529021369, 496,320 bytes ([deploy](https://explorer.solana.com/tx/57NtxuUrnxMQBPF41soG7CbtZixM7n9S1EmWbgPhqrPdRtbSwrijRAQi6n5dyUiGn22xv73C4VVnFmkpUcUSXDm7?cluster=devnet)) |
| Upgrade authority | `3SZuhTGotq4VsP8bzAs1inDXFfjXK3rkRhg9AZpdzXnk` (offline file, not mounted in the service) |
| Admin | `8sbKHAh2P4gMKTLUKpR6sKMfgdg7FCZbpxQztgxXfzXy` (offline file, not mounted) |
| Service signer | `mzvn2N6wxWxKndxSZdWSv4o5yejcRmQgyCCJWfuNEa3` (the only key mounted in the container) |
| Config | `ChS45zA1ve4pitTRn7wkXASr8oevxnjGXcDEVqZ1JBtp` ([initialize](https://explorer.solana.com/tx/zQ7pCzrqp98hvWzGGjGaqVkSHG139h7f2LyPbe9e6BAyGY3bBWFDq3Ghth7452wBzmoRfaYiCv27LKKbNpFuncf?cluster=devnet), [unpause](https://explorer.solana.com/tx/2nUEdrweWiicHF6wnYJUdudbEnu6wagMFQ6rtna3B9Rj8Eut52TZgeQvxp7PsaTz5CtkLqSivApEGHHheAkP5YYE?cluster=devnet)) |
| Collections | Equipment `8j2QWH7RS5f6WwpaTHXsaKEZdnvnmR7cTuQK9TVkbsBp`, characters `48RykZAqNbBpR7Jpmxudp1tu2WiTincZFS8xMMFFuzcQ` |
| Test mint (Token-2022, 6 decimals) | [`F17MYzzeHW1wZ8obidydUbR7PS6SVcK1kVdin85YN1J2`](https://explorer.solana.com/address/F17MYzzeHW1wZ8obidydUbR7PS6SVcK1kVdin85YN1J2?cluster=devnet), mint authority = service signer |
| Treasury, royalty, reserve token accounts | `A87jtBFg6BZYMUmTuzBTb3dq6Qeeqmx8fDxQVWUSyVqE` (admin, treasury), `D2vKeKsgiyiVmerWBK3KcvPaGCJgjcK1nawpv7afJxhM` (royalty wallet `GxyVTMJMH9aKoReUAY5WsTQkZfzbegKR6UhDhGPRes87`, since GATE-01: royalty and treasury must differ, see [P14_GATE.md](P14_GATE.md#findings)), `7CxBYHM8TRnTD19R2wCqzNv8bm1JqcBzL3e8RR8VZcdv` (service, reserve) |

## Qualification run

The run script started the stack, injected three test intents directly into `chain_outbox` (operator test mints of 1 tLD each to fresh addresses, not a player flow), restarted the service while one was still `submitted`, then changed the RPC configuration.

| Check | Result |
|---|---|
| Cold start (new database volume) to readiness 200 | **13.1 s**; `chain` health `UP`, state `healthy` (cluster, program and mint verified) |
| Warm start (same volume) to readiness 200 | **9.8 s** |
| Service and worker restart with intents in flight | Before restart: 2 `finalized`, 1 `submitted`. Readiness after **9.9 s**. All 3 `finalized` **13.6 s** after the restart began, each with `attempts = 1` and the same signature it had before the restart. |
| No duplicate effect | Each address holds exactly 1,000,000 minor units at `finalized`: [first](https://explorer.solana.com/tx/GWHDv4a9djEFQbJ76Cq4KLo8anVBqESfa5hZ3Z1zZ4NzSNvjUe7mGjSGQ2UmqXoDaer3N1U7ncJFTr7y2tsZGar?cluster=devnet) · [second](https://explorer.solana.com/tx/4xB7HFscdcEWA28hnKii6ULLUtnJJ1bBAk8jBJvt1fQ63ciHVLqgHQB4YEGjFohgAa3fKc8mLo6Hz67EkjBHWPYi?cluster=devnet) · [in flight at restart](https://explorer.solana.com/tx/2UuVXrsDybeFV3jtuiXvYhF9ER1sMPkLGsLx6ZUodnJZYV8cj2BhjexVh4Z6YBGgMVivvp2hpQyjizJY222ukRdZ?cluster=devnet) |
| Chain degraded (primary RPC unreachable) | Readiness 200 after 7.4 s. Health HTTP 200, overall `DEGRADED`, `chain` `DEGRADED`. Wallet-free registration `POST /auth/register` → 201. |
| Incompatible configuration (mainnet RPC) | The service refuses to start (`Solana endpoint not allowed`); readiness never answers. No request reached mainnet. |
| Restore healthy configuration | Readiness 200 after 8.8 s |

The cluster-identity, fallback and mismatch cases are also covered without a network by `ChainNetworkTest` (an endpoint of another cluster receives no `getLatestBlockhash` or `sendTransaction`; an unreachable primary fails over to a verified fallback). Alert thresholds are tested with promtool (`server/ops/alerts.test.yml`).

## Status and limits

- Availability: the pilot ran on a developer machine for the qualification only. Public access, hosting, extended uptime and spend are separate owner decisions and were not part of this evidence.
- The program and mint are devnet test assets with no value.
