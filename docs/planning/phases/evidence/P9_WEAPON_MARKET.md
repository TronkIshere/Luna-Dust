# Phase 9 weapon bridge and devnet marketplace

Follow-up to [#283](https://github.com/TronkIshere/Luna-Dust/issues/283) in [PR #390](https://github.com/TronkIshere/Luna-Dust/pull/390). The Phase 9 adapter remains opt-in. See [devnet configuration and wallet linking](../../../DEVELOPMENT_ENVIRONMENT.md).

## Acceptance evidence

| Criterion | Evidence |
|---|---|
| A locked weapon stays home and a deposited weapon can embark | `TradeApiTest` checks locked inventory, trade and expedition handling. `WeaponBridgeTest` deposits into the holder's account, equips the original item ID and checks it in the expedition receipt. |
| Withdraw and deposit are effectively once | `WeaponBridgeTest` injects rollbacks, retries both operations and interrupts signing and broadcasting. The worker commits the signed wire and expiry before sending and resends the same signature after an ambiguous response. |
| Devnet sale pays fee and royalty, burns tokens and transfers ownership | `WeaponMarketDevnetTest` finalizes a 100 tLD sale. The seller receives 95, the issuer receives 3, the treasury receives 1 and 1 is burned. |
| Reconciliation finds ownership drift | `WeaponBridgeTest` returns a mismatching Core owner and checks the reported asset discrepancy. |
| tLD conversion pays devnet SOL | `WeaponMarketDevnetTest` burns 1 tLD and pays 100,000 lamports. `WeaponBridgeTest` rejects an invalid proof and checks that a repeated proof creates one payout intent. |

One run of the opt-in test used a [temporary weapon](https://explorer.solana.com/address/3YDdkfKWoGFsPTfRDADqccA5Dy3nMD1Vo9nchrxdrcx5?cluster=devnet) and temporary wallets. [Mint](https://explorer.solana.com/tx/45fQTye2mgbdCXSFsqBLPcaXnNtXPc1PnETuDg5j18LHCMSPLLXu2bG3U2g8Fj3EKH3rpQqhnk5nBuYgGbEUdH2a?cluster=devnet) · [Sale](https://explorer.solana.com/tx/64NxjKsezufZojJQi7H4ybfptp3Rg1BQzA3ykHDWm3uLW3HiBzS2iYvaQvHEdRVaqucp2sDFNPHAHibEWVqWFXUr?cluster=devnet) · [Deposit](https://explorer.solana.com/tx/2zf11PJ36pZXWfS22EwnvmiWUv3HVvKQNzW2zbYwB4w3zx1JkdsKuQxc7NfEsSCmpJE8356Vwjrz6YbZww6mPk1s?cluster=devnet) · [Conversion burn](https://explorer.solana.com/tx/shSRpdqW9xSrnaEthQXLm4QNmLgEBLMYYKwDC65xjC1kZs8VqHtMibgiwYEJwmqsZddqmDnGQP37SHzQSMGoBKm?cluster=devnet) · [SOL payout](https://explorer.solana.com/tx/275bFLH7cRaSu23EMd214SfYjR3rHDrsTqjyLn6AoswjW5maZUURp3RPStDGF388QvGZzjaF3r3eEV2ARADQBU7U?cluster=devnet)

## Try it

Use a signed-in account with a linked devnet wallet. The bridge endpoints require `luna.chain.enabled=true`, `luna.chain.adapter=solana` and an approved devnet configuration. `WeaponMarketDevnetTest` is a working example of building and signing the returned instructions. It runs only with `LUNA_WEAPON_MARKET_DEVNET=true`, `LUNA_SOLANA_DEVNET_KEYPAIR` pointing to the funded devnet authority file, and `LUNA_SOLANA_DEVNET_MINT` set to its Token-2022 mint.

1. Read the weapon instance ID from `GET /sanctuary/trades/v1/inventory`. In town, send `POST /bridge/v1/weapons` with `{"item":"<instance ID>"}` and `Idempotency-Key`. Poll `GET /bridge/v1/weapons/{id}` until the mint finalizes.
2. As the holder, send `POST /bridge/v1/weapons/{id}/list` with `{"price":100}`. A buyer can find the listing at `GET /bridge/v1/market`. They fetch instructions from `GET /bridge/v1/market/{listing}/buy`, both wallets sign the same transaction, then the buyer submits its finalized signature using `POST` to that path with `{"signature":"<signature>"}`. A listing cancellation removes the offer from the server catalog. A transaction the two wallets already signed may still execute until its blockhash expires.
3. The holder fetches `GET /bridge/v1/weapons/{id}/deposit` and signs the transfer to its custody address. Once finalized, post the signature to that path. The original item ID returns to their game inventory. Equip it with `POST /sanctuary/equipment/v1` using `{"item":"<instance ID>","member":"<roster member ID>"}`.
4. For test conversion, fetch `GET /bridge/v1/conversion?tld=1`, sign and finalize the burn, then post `{"tld":1,"signature":"<signature>"}` to `/bridge/v1/conversion`. Repeating the same request reads the payout status and can requeue it after a definitive failure or expiry.

The co-signed devnet market and conversion are API flows. The Godot shopping flow covers ordinary provisions from the Z5 Quartermaster. See the [online reward and price table](../../../ECONOMY_AND_ITEMS.md#gold-and-luna-dust-in-online-canto-i).
