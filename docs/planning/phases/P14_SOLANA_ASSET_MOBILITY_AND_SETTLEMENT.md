# P14 — Solana Asset Mobility and Settlement

> Planned against `550fbdf`. The deliverable is simpler, recoverable asset movement and enforceable settlement. Devnet and test assets provide the qualification environment. Mainnet, real-value trading, token launch and production custody are outside this phase. [P13 §6.5 and closure](P13_SOLANA_ECOSYSTEM_EXPANSION.md#65-thresholds-for-the-134-review) govern wider activation. Design and isolated qualification can begin while that decision is pending. Hosted operation during the pilot is a dependency, not an always-on infrastructure milestone or a reason to reopen the rollout gate.

## 1. Overview

| Entry | Exit | Gate |
|---|---|---|
| P13 baseline, P9/P12 receipts and current Java adapter. | One canonical Core asset per eligible game item in the new flow, low-friction gift/sale/return, verified authority and atomic settlement, an auditable legacy migration, and a recoverable two-wallet walkthrough. | `P14-GATE-01` |

References: [technical architecture](../../TECHNICAL_ARCHITECTURE.md), [economy and items](../../ECONOMY_AND_ITEMS.md), [existing ownership proof](evidence/P9_WEAPON_MARKET.md), [Phantom pilot](evidence/P12_3C_MARKET_LD_PILOT.md), [P13 ownership evidence](evidence/P13_OWNERSHIP.md), [operations runbook](../../OPERATIONS_RUNBOOK.md).

## 2. Authority and proposed contract coverage

| Surface | Solana responsibility | Game responsibility |
|---|---|---|
| Equipment and eligible item NFTs | Canonical Metaplex Core asset issued once on first export, custody PDA, external ownership and transfer, receipts keyed to stable item identity. Subsequent withdrawals release the same asset from custody. | Eligibility attestation, stats/provenance, equip/trade/expedition locks and restoration after finalized proof that names the destination player. Ordinary consumables and internal items stay in the game unless a design need justifies export. |
| Characters | Opt-in character records backed by Core and separate collection/asset policy. Record issue, snapshot/version and retirement. Bind playable character rights to the game account. A portable character collectible carries no roster, revival, power or account rights. Any change to transfer gameplay rights requires an explicit product and custody decision. | Roster, progression, permadeath, recovery rules, loadouts and narrative. No NFT action revives a dead character or copies a playable slot. |
| Gifts, listings and funded orders | A holder can directly gift an exported Core asset. Fixed-price escrow uses atomic Core + Token-2022 settlement, fees, cancel/expiry/refund. Optional funding of custody-backed orders uses a bounded instruction. | Wallet-free gifting where game rules permit, catalog and eligibility, forge, delivery validation, ordinary LD ledger and wallet-free supplier flow. |
| Test currency | Explicitly supported Token-2022 mint, finalized deposit/withdrawal receipts, bounded test SOL conversion where retained. | Gold, LD issuance and sinks, internal purchases, rewards and accounting. |

Propose one versioned Rust/Anchor program under `server/chain-programs/` with separate instruction modules for registry/custody, market and funded custody. Publish IDL and external event contracts under `contracts/`. Reuse Metaplex Core and SPL Token-2022 through CPI. Split programs only if interface, authority or upgrade isolation warrants it in the accepted ADR. Contract instructions enforce the ownership and settlement conditions of the transaction they receive. A worker observes state and submits eligible actions such as expiry. Wallets sign actions that move their assets. Java keeps existing persistence, `BlockchainPort`, outbox and reconciliation seams wherever they fit.

### 2.1 Player routes and signature budget

| Intent | Proposed route | Target prompts and expected result |
|---|---|---|
| Give an item to a game friend | Use existing eligible in-game transfer where supported. Offer a direct wallet gift only when the player chooses external ownership. | Zero blockchain prompts for internal transfer. Exported direct gift needs one holder wallet transaction, no marketplace listing, no extra contract fee. Recipient sees wallet/network preview before the sender signs. |
| Withdraw an eligible item for the first time | In-game authorization and a single operator-owned issuance path with a request ID. Keep the item locked until chain state is known. | Zero player transaction prompts when already linked and the service pays issuance. A wallet being linked for the first time proves ownership with a message signature, clearly separate from a value transfer. |
| Sell on the marketplace | Seller escrows the exported asset and sets a fixed price. Buyer signs one transaction; the program validates price and payment mint, transfers Core asset, pays seller and emits settlement. | One seller listing prompt and one buyer purchase prompt. Seller presence is not required at time of purchase. Buyer sees price, fee and any token-account/rent cost before signing. Cancel and buy never both succeed. |
| Bring an exported item back into play | B starts from the item detail or receipt, confirms the destination game account and signs a deposit into program custody. A persisted operation binds linked wallet, asset and intended game recipient. | One transaction prompt for the linked holder. The server watches the receipt and restores play access once finalized without a second manual confirmation. A gift alone does not create an in-game item. |
| Withdraw a returned item again | Release the canonical asset from custody to the linked wallet after the Java lock is recorded. | Reuse the same Core address and provenance. Whether the player needs a transaction prompt depends on the accepted custody release design. No new mint, listing or second claim for that item. |

In the normal flow, status is visible from the item detail: in game, reconciling, at wallet, listed, or returning. A quote shows the irreversible step, network and estimated fee in the relevant units. Ambiguous submission means “check status” rather than “sign again.” Keep an operation receipt so a reload or wallet disconnect can resume without the user pasting a signature. Do not bind gameplay effects to ability to pay real fees or use a wallet.

### 2.2 Weaknesses in the current design and resolutions

| Observed or unresolved weakness | Consequence | Required correction |
|---|---|---|
| The RC2 evidence shows separate Core addresses for successive withdrawals of the same sword. | An outsider can confuse historical custody records with two playable items. Migrating by current wallet alone can also reissue an already-registered item. | Canonical reuse in ASSET-01. Inventory all old asset IDs before mapping in MIG-01. |
| Current market sale is co-signed and listing is a server record. | Buyer must coordinate with seller for sale completion. A UI improvement alone cannot remove the second signer. | Program escrow at listing time, buy/cancel/expiry serialized by listing state in MKT-01. Direct wallet gifts bypass listing. |
| Browser deposit UI tells the player to click a separate check after submitting. | A player can reload, misread a pending deposit or sign again before old status is known. | Durable operation status and automatic receipt watching in ADAPTER-01/UX-01. |
| Off-chain locks and on-chain effects settle at different times. | Premature unlock can make an item usable twice; unchecked failover can lose or duplicate credits. | State transition and recovery table in ADR-01, finality and durable deduplication in ADAPTER-01. Failed operations are either proven safe to unlock or quarantined for reconciliation. |
| Frontend and backend make several calls and users pay rent/fee overhead that can vary with action and wallet state. | Small gifts feel like purchases; batches may require multiple prompts or hit packet/compute limits. | Record baseline and candidate prompt count, latency, wire size, fee and rent in PERF-01. Keep single-item core paths small; batch only where measurable benefit outweighs impact and each chunk has a resumption key. |
| A transferable collectible for a character could be mistaken for playable ownership or revival. | A buyer may assume they own someone else's roster or bypass permadeath. | Explicit character policy and enforced distinction in CHAR-01. |

Review verdict: the earlier plan covered custody and settlement, but did not constrain the player journey or migration enough to approve construction. The revised ACs are the proposed decision baseline. Implementation and live transfer performance remain unverified.

## 3. Workstreams and dependencies

| Key | Type | Depends on |
|---|---|---|
| [P14-ADR-01](#p14-adr-01--audit-and-freeze-the-program-design) | design | P13 baseline |
| [P14-OPS-01](#p14-ops-01--operate-a-controlled-devnet-pilot) | implementation | ADR-01 |
| [P14-ASSET-01](#p14-asset-01--equipment-and-core-custody) | implementation | ADR-01 |
| [P14-CHAR-01](#p14-char-01--character-nfts-and-character-state) | implementation | ADR-01, ASSET-01 interfaces |
| [P14-MKT-01](#p14-mkt-01--market-escrow-and-funded-orders) | implementation | ADR-01, ASSET-01 interfaces |
| [P14-ADAPTER-01](#p14-adapter-01--connect-java-and-reconcile-finalized-operations) | integration | OPS-01, ASSET-01, CHAR-01, MKT-01 |
| [P14-MIG-01](#p14-mig-01--migrate-legacy-assets-and-roll-back-safely) | integration | ADR-01, ASSET-01, ADAPTER-01 |
| [P14-UX-01](#p14-ux-01--wallet-flow-and-automatic-status) | implementation | ADR-01, ADAPTER-01 contract |
| [P14-PERF-01](#p14-perf-01--reduce-signing-fees-and-waiting) | implementation | ASSET-01, MKT-01, ADAPTER-01, UX-01 |
| [P14-GATE-01](#p14-gate-01--one-integrated-devnet-qualification) | gate | all P14 work |

OPS and the program can proceed in parallel after the ADR. UX may implement against the frozen API contract before Java integration lands. P15 source reading can begin in parallel with P14 design; P15 wallet integration consumes the accepted P14 interface.

Initial migration inventory: `BridgeController` exposes `/bridge/v1` for weapons, listing, sale/deposit and test conversion. `WalletController` exposes wallet challenge/link/read/unlink. `MarketDustBridgeController` owns test LD deposits, confirmations, withdrawals and reserve reporting. `CraftingOrderController` and `IntegrationController` cover funded orders and signed external receipts. Use these as compatibility inputs. `ChainOutboxWorker`, `ChainReconciler` and `SolanaChainAdapter` are the current lifecycle seams; the ADR records which endpoints stay aliases, which gain a version, and which can retire only after old clients and records are accounted for.

## 4. Issue specifications

### P14-ADR-01 — Audit and freeze the program design

Inventory the current Java endpoints, migrations, outbox, signer custody, P9/P12/P13 receipts and what runs only through server-side claims. Define defaults for character rights and compatibility with existing Core assets.

**AC**

- [ ] A before/after ledger of operations records the API, program instruction or Java transaction, signer, authoritative owner, expected event and recovery action for each row in §2.
- [ ] The ADR fixes account identities and derivation, authority/upgrade roles, allowed cluster and mint, custody transitions, stable item ID and canonical Core address, fees, finality, pause and expiry behavior. For each pending state record the deadline, legal next transitions and evidence needed before unlocking.
- [ ] No path can use an equipped/expedition-locked item outside the game and in the game at the same time. The ADR explains two distinct Core assets created from successive legacy withdrawals and how both historical receipts are represented.
- [ ] The character matrix records which classes are eligible, which are reenterable, which are commemorative, who can transfer, and how death/retirement works. Default is account-bound playable rights.
- [ ] Publish an IDL/event/versioning plan, migration ledger and deploy/rollback plan. Record the P13 expansion disposition separately from the devnet design.

### P14-OPS-01 — Operate a controlled devnet pilot

Run the game service, database and receipt worker in a controlled devnet environment for qualification. Reuse an approved deployment where feasible; host uptime policy and spend are operational choices, not phase gates. Keep mock/local profiles for work outside the pilot.

**AC**

- [ ] The hosted profile enables the Solana adapter with devnet-only RPC, expected network identity, known program and mint IDs; incompatible or missing configuration fails readiness and cannot route writes to another cluster.
- [ ] The service and outbox worker restart automatically and retain database, signed transaction records and cursors. Health distinguishes healthy, chain degraded and unavailable. Core wallet-free play remains available during chain degradation.
- [ ] Operator runbook covers signer storage/rotation, separate upgrade and service authority, treasury/faucet limits, RPC fallback with the same network checks, alerting for queue age and reconciliation drift, and backup/restore.
- [ ] The qualification publishes build, cluster and availability status. Record a cold/warm startup and an intentional worker restart using the same persisted operation IDs. Record the observed time to recover. Public access, extended uptime and spend are decided separately from evidence that the revised asset flow works.

### P14-ASSET-01 — Equipment and Core custody

Implement the versioned registry and equipment issue, custody and return instructions for eligible weapons, gear and any approved item class. Existing ineligible items stay in the game.

**AC**

- [ ] The program binds one canonical Core asset, approved collection and issuer to a stable game identity. First export issues the asset. Return takes it into custody and later release transfers the same address. Duplicate issuance and incompatible custody transitions are rejected.
- [ ] Withdrawal and return emit versioned receipts. Transfers through Luna Dust have an operation ID and verifiable ownership. Direct transfers outside Luna Dust can be recognized from actual Core ownership on receipt or reconciliation. Return binds the actual holder and the authorized game destination; no arbitrary deposit may credit a different game account.
- [ ] The design covers quarantine of an unknown asset, repeat mint/return requests, unusable game items during custody transitions, and burn/retirement under an explicit role.
- [ ] IDL, address/authority map and integration examples are ready for the Java adapter.

### P14-CHAR-01 — Character NFTs and character state

Implement the approved Core character policy with a collection distinct from equipment and the ability to issue and retire records without disclosing private game-account IDs.

**AC**

- [ ] Mint/enrol, approved snapshot update and retire/read instructions link a character record to a versioned identity and policy. The allowed holder actions are enforced rather than implied by UI copy.
- [ ] A playable account-bound character cannot gain a second usable roster slot, transfer progress to another account by moving a collectible, or regain a dead character from a receipt.
- [ ] Metadata distinguishes a snapshot/collectible from authoritative roster status. If memorabilia is transferable, the recipient obtains memorabilia only. Export, equip and expedition behavior is mapped explicitly in the adapter contract.
- [ ] A supported character example and a retired-character example can be shown from public test data at the gate.

### P14-MKT-01 — Market escrow and funded orders

Move custody-backed obligations to instructions. Reuse the in-game orders and ledger for wallet-free supply and internal purchases.

**AC**

- [ ] Eligible fixed-price listings support create, cancel, buy and expire with defined custody and refund destinations. Seller signs at listing; buyer signs once to purchase while the seller is offline. One atomic settlement verifies expected price, mint, asset and listing state, transfers Core, distributes the approved amounts and emits a receipt.
- [ ] Buy, cancel and expiry resolve against the same state. A stale quote is rejected without charging the buyer; expired or cancelled escrow can only exit to the recorded destination. Direct wallet gifts require no listing or platform fee.
- [ ] Funded orders define fund, accept/deliver, settle, cancel and expire ownership and prerequisites. An allowed expiry action can be triggered without the original worker; it returns value only to the recorded destination.
- [ ] Supported mint, fee/burn schedule, maximum amounts, amount precision and rent behavior appear in the IDL/contract notes. New sale modes and auction mechanics are outside this phase unless separately scoped.
- [ ] The design explains how an off-chain supplier completes work without a wallet, which service attests delivery and which on-chain leg, if any, funds the order.

### P14-ADAPTER-01 — Connect Java and reconcile finalized operations

Consume versioned receipts through the existing outbox and reconciler. Persist an operation identity before any action can alter custody or gameplay state.

**AC**

- [ ] Game credit and inventory restoration occur once after a finalized transaction whose program, accounts, mint, amounts and operation identity match the expected action. Duplicate events, late receipts and timeout/restart keep the durable status consistent.
- [ ] Indexing can recover from missed events and duplicate notifications using a durable cursor and deterministic receipt keys. It can reconstruct the current state after restart without player action.
- [ ] Provide explicit status for incomplete withdrawal, RPC degradation, signed-but-unknown, finalized-but-not-applied and quarantine. Inventory never becomes usable until its transition is unambiguous. Preserve traces for affected account/item without publishing private IDs.
- [ ] Wallet-free trade, crafting and expedition do not acquire a hidden dependency on successful Solana RPC.

### P14-MIG-01 — Migrate legacy assets and roll back safely

Inventory legacy Core addresses, listings, test-LD obligations and outbox history before enabling the new program. Reuse claims and actual holders as far as supported. Treat material conflicts as reconciliation work.

**AC**

- [ ] Reproducible dry-run produces one row for every legacy game ID, all corresponding Core addresses and custody, listing/receipt, any LD obligation, disposition and reason. The disposition is one of import canonical, holder action required, close/settle in legacy, or quarantine.
- [ ] A historical address in old custody remains traceable without representing a second playable item. Never force transfer from a player's wallet or silently mint a replacement. The list of no-longer-applicable claims needs evidence and explicit policy.
- [ ] Reconcile identities, balances and outstanding escrow totals before and after. Cut over new writes in a defined order, keeping old receipts readable and recovery available for already confirmed obligations. Abort on any unmatched holder, lost balance or additional playable copy.
- [ ] A rollback restores the previous read and service entry points while freezing new writes as required. On-chain changes cannot be rolled back by restoring a database backup. Record the recovery action for each committed operation.

### P14-UX-01 — Wallet flow and automatic status

Make the existing wallet and market UI useful for the demo and expose the same API/state contract to the P15 browser client.

**AC**

- [ ] One inventory or market entry point covers wallet link, recipient account/wallet confirmation, quote/fee preview, signing, submitted, finalized and return-to-game status. Make in-game transfer, wallet gift and sale distinct intents without forcing gifts through the market.
- [ ] Wallet Standard handles absence, wrong account, unsupported devnet and cancelled signing. Gold, LD, test LD and test SOL are distinguishable.
- [ ] Status follows receipts automatically when the RPC recovers; reload and cancellation preserve a recoverable operation link. Retry rechecks the prior request before prompting a new signature.
- [ ] A receipt view links the same item ID, A/B ownership evidence and Explorer transactions. The API documents the stable code and retry action for each expected error.

### P14-PERF-01 — Reduce signing, fees and waiting

Measure the shipped P9/P12 flow and the candidate on corresponding transfer scenarios. Optimize the single-item path first. Treat chain finality and user decision time as separate from backend delay.

**AC**

- [ ] Record before/after wallet transaction prompts, RPC submissions, serialized size, compute use, network fee, account rent, time to visible pending and time from finality to game inventory. Report environment and median/p95 with sample size, including a returning holder and a new recipient.
- [ ] The listed fixed-price buy needs no seller at checkout, wallet gifting has no extra listing step or project fee, deposit needs at most one holder transaction and no “check deposit” click. Re-withdrawal reuses the canonical Core address and does not pay mint costs a second time.
- [ ] Use a proposed pilot budget of visible pending within 2 seconds of a wallet resolving and game inventory projected within 5 seconds of finalized status reaching the service, on a healthy RPC. Measure against at least ten controlled single-item attempts and record raw counts; chain inclusion/finality latency itself is reported separately. Missing a budget requires a traced bottleneck and a decision, not an assumed pass.
- [ ] If batching is proposed, benchmark actual transaction capacity, fee/compute and partial-failure resumption against single-item transfers. Publish a bounded batch policy only if it improves a measured player path. Never promise a batch will fit for all wallets or assets. Optional sponsorship is quoted, rate-limited and approved before activation.

### P14-GATE-01 — One integrated devnet qualification

Qualify the private devnet candidate as a single integrated unit. Reuse existing scenarios and recorded checks. New formal test cases live in P16.

**AC**

- [ ] Saved evidence on a single build covers canonical sword export, direct gifting, return, repeat release and a seller-offline sale. Show character issue/retire, funded-order settlement or expiry, and wallet-free gameplay with healthy and degraded chain.
- [ ] Reconciliation after wrong holder, duplicate delivery, one worker restart and legacy dry-run shows no duplicate asset/credit, lost item or unresolved mismatch in the tested scope.
- [ ] Keep baseline SHA, program ID/IDL hash, checkout receipts, schema version, pilot recovery, migration/rollback evidence and PERF-01 before/after results together. Verify the documented result limits with two wallets and two independent browsers.
- [ ] Separately record the Owner's devnet activation decision against P13. If the 14-day widening condition is not met or revised, keep evidence on the restricted candidate and state which rollout is unavailable.

## 5. Sources and risks

[Solana PDAs](https://solana.com/developers/docs/core/pda), [Anchor CPI](https://www.anchor-lang.com/docs/basics/cpi), [Metaplex Core transfer](https://www.metaplex.com/docs/smart-contracts/core/transfer), [Solana frontend SDK](https://solana.com/developers/docs/frontend), [Render free service limitations](https://render.com/docs/free). Main risks are mixed custody after partial writes, assigning more authority than a role needs, and legacy findings discovered after new issuance. Freeze writes, preserve read/reconcile access and correct records with evidence before activation. No new formal cases in feature issues. Build/type/schema checks remain part of integration.
