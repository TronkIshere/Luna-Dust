# P13.3 ecosystem integration

Evidence for [#423](https://github.com/TronkIshere/Luna-Dust/issues/423) `P13-ECO-01`. It implements [§6.4 of the phase plan](../P13_SOLANA_ECOSYSTEM_EXPANSION.md#64-third-party-permission-matrix).

## Published contract

[contracts/ecosystem/v1](../../../../contracts/ecosystem/v1/README.md) defines the following:

- **Schemas:** the asset ownership record, the order, the order receipt and the settlement events (`order.settled`, `order.refunded`).
- **Attestations:** Ed25519 signatures in an envelope that carries the exact signed payload.
- **Endpoints:** anonymous reads, and writes made with an integration key.

## The integration: a guild order bot

[`tools/integrations/guild-order-bot.mjs`](../../../../tools/integrations/guild-order-bot.mjs) is a standalone Node process that shares no code with the server.

- **What it does:** it funds orders with an integration key and follows the public settlement feed, verifying every signature.
- **The end-to-end test:** `IntegrationApiTest` runs the bot against a live server:
  1. The guild creates a key with a 3 LD limit.
  2. The bot funds an order for 4 Quartz.
  3. A supplier with no wallet accepts the order and delivers in game.
  4. The bot verifies the signed settlement.

Transcript from the run on 2026-12-02:

```text
funded order 1: 4 x canto1:mineral_quartz for 1000000 minor LD
verified order.refunded order=2 status=cancelled supplier_wallet_free=undefined
verified order.refunded order=3 status=cancelled supplier_wallet_free=undefined
verified order.settled order=1 status=settled supplier_wallet_free=true
```

The bot has since been changed to print `-` for refunds. Order 2 was funded by the key and cancelled through the key. Order 3 was funded and cancelled from the guild's own session; the key cannot cancel it (404).

To run the bot against a server with `luna.market.enabled=true`:

```sh
LUNA_URL=http://localhost:8080 LUNA_INTEGRATION_KEY=ldk_... node tools/integrations/guild-order-bot.mjs post canto1:mineral_quartz 4 1000000
LUNA_URL=http://localhost:8080 node tools/integrations/guild-order-bot.mjs watch 0
```

## Acceptance evidence

| Criterion | Evidence |
|---|---|
| Versioned schemas for asset metadata, orders and settlement events under `contracts/` | `contracts/ecosystem/v1/schema.json` and its README |
| Endpoints limited to the permitted actions; attested actions signed | `IntegrationController` covers the paths below. A wrong key gets 401 and a revoked key gets 401. Another account cannot revoke the key (404). The per-key limit is enforced (`integration_limit`). A key cannot cancel an order it did not create (404). A tampered payload fails `Attestations.verify`. <ul><li>Public: `/integrations/v1/public/**`</li><li>Key-only: fund and cancel</li><li>Session: managing keys</li></ul> |
| One external integration end to end | The bot transcript above. The order went from bot funding to settlement in game, and its settlement signature was verified. |
| Demand reaching the in-game LD market | `GET /admin/orders/v1/metrics?days=14` (admin, audited) reports the following for the window: <ul><li>funded, fulfilled, refunded and open orders</li><li>LD settled</li><li>repeat funders</li><li>suppliers, and suppliers with no wallet, with their fulfilled orders</li><li>per-key funded and fulfilled counts, and active integrations (≥ 5 funded)</li><li>ledger discrepancies and the latest chain mismatch count</li></ul> In the test run the integration had 1 fulfilled order and the wallet-free supplier fulfilled it. The 14-day devnet measurement for §6.5 belongs to #424. |

## Verification

- `./mvnw -pl service -am test -Dtest=IntegrationApiTest,CraftingOrderApiTest,AuditTest,MarketDustBridgeApiTest`: all passed. `AuditTest` confirms that the new admin endpoint writes an audit record.
- `node --check tools/integrations/guild-order-bot.mjs`.

## Limits

- The bot ran against the test server, not a hosted devnet server, and created no on-chain transactions. Orders and escrow live in the ledger by design (§6.2). Asset records read the P9 and P13.1 custody data, which have no new devnet assets on this machine.
- Without a configured attestation key, the server signs with a temporary key, so a shared devnet must set `luna.attestation.private-key` and `luna.attestation.public-key`.
