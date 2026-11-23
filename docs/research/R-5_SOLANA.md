# R-5 — Solana source-code research

Issue [#14](https://github.com/TronkIshere/Luna-Dust/issues/14) · 2026-11-23 · Educational simulation input to [ADR-10](../planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md)

## References and files studied

Revisions, last activity at the pinned snapshot, licences and versions come from the [verified P1 reference list](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-5-solana-source-code-study--p1-spikes-complete-module-in-p9). Source files were inspected at those revisions on 2026-11-23.

| Reference and commit studied | Snapshot date | Licence and version | Source files |
|---|---|---|---|
| Solana documentation · `82d49aed1934` | 2026-11-20 | GPL-3.0 site, study only | [Accounts](https://github.com/solana-foundation/solana-com/blob/82d49aed1934/apps/docs/content/docs/en/core/accounts/index.mdx), [transactions](https://github.com/solana-foundation/solana-com/blob/82d49aed1934/apps/docs/content/docs/en/core/transactions/index.mdx), [transaction pipeline](https://github.com/solana-foundation/solana-com/blob/82d49aed1934/apps/docs/content/docs/en/core/transactions/transaction-pipeline.mdx) |
| Solana program examples · `b8008ebc18d6` | 2026-11-20 | MIT, Rust, Anchor examples use 1.2.1 | [Native account-data entrypoint](https://github.com/solana-foundation/program-examples/blob/b8008ebc18d6/basics/account-data/native/program/src/lib.rs), [Anchor counter](https://github.com/solana-foundation/program-examples/blob/b8008ebc18d6/basics/counter/anchor/programs/counter_anchor/src/lib.rs), [token example](https://github.com/solana-foundation/program-examples/blob/b8008ebc18d6/tokens/transfer-tokens/anchor/programs/transfer-tokens/src/lib.rs) |
| Wallet Adapter · `3663416165b9` | 2026-10-05 | Apache-2.0, TypeScript base 0.9.28 | [Signer interfaces](https://github.com/anza-xyz/wallet-adapter/blob/3663416165b9/packages/core/base/src/signer.ts) |
| SPL Token · `fbdc5dadcc25` | 2026-11-20 | Apache-2.0, Rust workspace | [Processor](https://github.com/solana-program/token/blob/fbdc5dadcc25/program/src/processor.rs), [instructions](https://github.com/solana-program/token/blob/fbdc5dadcc25/interface/src/instruction.rs) |
| Metaplex Core · `baa67cc0c77a` | 2026-11-10 | Metaplex NFT Open Source License v1.0, program 0.2.0 | [Licence](https://github.com/metaplex-foundation/mpl-core/blob/baa67cc0c77a/LICENSE), [asset state](https://github.com/metaplex-foundation/mpl-core/blob/baa67cc0c77a/programs/mpl-core/src/state/asset.rs), [freeze delegate](https://github.com/metaplex-foundation/mpl-core/blob/baa67cc0c77a/programs/mpl-core/src/plugins/internal/owner_managed/freeze_delegate.rs) |
| Agave · `07289a669228` | 2026-11-21 | Apache-2.0, 5.0.0-alpha.1 snapshot, Rust 1.99.1 | [Test validator entrypoint](https://github.com/anza-xyz/agave/blob/07289a669228/validator/src/bin/solana-test-validator.rs) |
| solanaj · `7dd94c702d88` | 2026-02-09 | MIT, Java 17 | [Maven configuration](https://github.com/skynetcap/solanaj/blob/7dd94c702d88/pom.xml), [Transaction](https://github.com/skynetcap/solanaj/blob/7dd94c702d88/src/main/java/org/p2p/solanaj/core/Transaction.java), [RpcApi](https://github.com/skynetcap/solanaj/blob/7dd94c702d88/src/main/java/org/p2p/solanaj/rpc/RpcApi.java) |
| Sava · `e75586765bf3` | 2026-11-20 | Apache-2.0, Java 25 | [Java configuration](https://github.com/sava-software/sava/blob/e75586765bf3/gradle/sava.properties), [Transaction](https://github.com/sava-software/sava/blob/e75586765bf3/sava-core/src/main/java/software/sava/core/tx/Transaction.java), [SolanaRpcClient](https://github.com/sava-software/sava/blob/e75586765bf3/sava-rpc/src/main/java/software/sava/rpc/json/http/client/SolanaRpcClient.java), [build settings](https://github.com/sava-software/sava/blob/e75586765bf3/settings.gradle.kts) |

## Patterns found

- **Accounts, programs and instructions.** A Solana account has an address, lamports, data and an owner program. Runtime ownership controls writes to the account data. The native example dispatches instructions through its program entrypoint. The Anchor counter initializes a state account through the System Program and increments it through a separate instruction with a writable account. An instruction specifies a program, account metadata and instruction data. Keep runtime account ownership distinct from a wallet's authority stored inside account data. See the Accounts source and the native and Anchor examples above.
- **Wallets and signing.** The wallet adapter separates signing a byte message from signing a transaction. For wallet linking, Java can issue a single-use, expiring challenge tied to the game account, wallet, purpose and environment, then verify the signature over those exact bytes and consume the challenge atomically. Transaction signatures authorize the serialized transaction message, including its instructions and blockhash. Wallet private keys stay with the wallet. See Signer interfaces and both Java Transaction sources.
- **Construction, lifecycle and expiry.** A typical transaction gathers instructions, account metadata and a fee payer, sets a recent blockhash, signs the message and submits the serialized bytes. An RPC submission response supplies a signature for tracking. Track processing errors separately from commitment. `processed` is the node's observed execution, `confirmed` has stake-weighted confirmation and `finalized` has reached maximum lockout. Use the reported last valid block height to evaluate expiration of an ordinary recent blockhash. A missing status or transport timeout leaves the outcome uncertain. Reconcile the original signature before creating a replacement that could apply the same intent again. See Transactions, Transaction pipeline, solanaj RpcApi and Sava SolanaRpcClient.
- **SPL Token and NFTs.** A mint records supply, precision and applicable mint/freeze authorities. A token account records a balance for one mint and its wallet authority. Minting increases supply, transferring changes balances and burning reduces supply. Metaplex Core represents an asset with its own owner and update authority and checks lifecycle operations through its plugin model. Freeze, transfer and burn permissions depend on the program and authority configuration, so a mock should make those assumptions explicit. See SPL Token Processor, the token example and Metaplex asset state and freeze delegate.

## What we learn

An adapter needs separate records for the durable game intent, each submitted attempt and observed chain state. The intent's idempotency key survives retries even when a new blockhash produces a new signature. The game database owns inventory and settlement. The chain adapter observes the ownership and existence of simulated minted assets, and reconciliation records mismatches for recovery.

A deterministic mock can exercise dropped responses, expiry, execution errors, duplicate delivery and delayed commitment without a network. A stable Agave test validator can supply disposable local state through its own ledger and loopback RPC endpoint. Use a fresh local ledger and local test identities to compare operation outcomes and RPC statuses. A single-node validator cannot measure public-network fork behavior or prove production reliability. See the test validator entrypoint and the [P1 experiment criteria](../planning/RESEARCH_AND_REFERENCE_PLAN.md#54-solana-spikes-p1-standalone-isolated-from-the-game-economy).

### Java client comparison

| Option | Features found | Maturity and adoption considerations | Licence and Java |
|---|---|---|---|
| solanaj | Transaction assembly and signing, blockhash and transaction RPC methods, commitment parameters | Existing Maven build and broad RPC surface. Pinned activity was Feb 2026. Verify coverage of the exact token commands and wire formats in E-14. | MIT, Java 17 target |
| Sava | Transaction serialization and signing, asynchronous typed RPC, explicit commitments | Pinned activity was Nov 2026. Its Gradle build can resolve its build plugin via configured GitHub Packages credentials or a local test repository. Check reproducible dependency resolution before adopting. | Apache-2.0, Java 25 target |
| Raw JSON-RPC | Java HTTP transport for submitting already serialized transactions and querying blockhashes and status | Protocol-level fallback with no Solana SDK dependency. Luna Dust would own JSON mapping, encoding/signing dependencies, error classification and compatibility tests. | Project-owned adapter with JDK 25; audit any chosen JSON or signing dependency separately |

Both SDK comparisons are source-level. Runtime compatibility, operation coverage and language/toolchain integration are E-14 measurements.

## What we must not copy

The Solana documentation source is study-only under the project licence policy. Metaplex Core uses the non-standard **Metaplex NFT Open Source License v1.0** (SPDX status `NOASSERTION` in the project reference list), with restrictions on modifications. Keep it concepts-only pending licence review. Keep MIT and Apache-2.0 examples as references unless reuse is separately approved and attributed under [CONTRIBUTING.md](../../CONTRIBUTING.md). This note contains no imported source code.

## Applicability to Luna Dust

Proposed simulation boundary based on [Technical Architecture §10](../TECHNICAL_ARCHITECTURE.md#10-future-blockchain-integration-b-framework--c-research).

```mermaid
flowchart LR
    Client["Godot client"] --> Backend["Java gameplay and settlement"]
    Backend --> DB["Game DB and transactional outbox"]
    DB --> Worker["Outbox worker"]
    Worker --> Port["BlockchainPort (proposed)"]
    Port --> Mock["Deterministic in-memory mock"]
    Port --> Local["Local-validator adapter"]
    Local --> Validator["Local Agave validator"]
    Port --> Reconcile["Reconcile status and asset ownership"]
    Reconcile --> DB
```

The worker executes decisions committed by Java. The adapter can remain disabled for ordinary play. P1 runs standalone experiments with simulated assets and no public-cluster access. P9 evaluates the integration without placing it on Canto I's critical path.

## Recommended decisions → ADR-10

Keep the simulation boundary behind a Java port and let the outbox own retries and recovery. Retain a mock as the baseline and use the local validator to check its assumptions. Compare SDKs through the same operations before selecting a default. These are inputs to [#36](https://github.com/TronkIshere/Luna-Dust/issues/36).

## Open doubts → E-12, E-13 and E-14

- [E-12](https://github.com/TronkIshere/Luna-Dust/issues/27): Can the mock expose every lifecycle state and prevent duplicate effects under injected retries?
- [E-13](https://github.com/TronkIshere/Luna-Dust/issues/28): Can Java verify the browser wallet's exact signed bytes and reject replayed or altered challenges?
- [E-14](https://github.com/TronkIshere/Luna-Dust/issues/29): Which clients support the agreed operations on Temurin 25, and which mock states can the local validator actually demonstrate?
