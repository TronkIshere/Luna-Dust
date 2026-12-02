# Luna-Dust ecosystem contract v1 (devnet)

Published by [#423](https://github.com/TronkIshere/Luna-Dust/issues/423) for the [P13 permission matrix](../../../docs/planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md#64-third-party-permission-matrix). Devnet only. Nothing here carries real value. [schema.json](schema.json) is the structural specification.

## Endpoints

| Request | Caller | Returns |
|---|---|---|
| `GET /integrations/v1/public/attestation-key` | anyone | `attestation_key` |
| `GET /integrations/v1/public/orders` | anyone | `{"schema", "orders": [order]}` (open orders, unsigned) |
| `GET /integrations/v1/public/settlements?after=<event_id>` | anyone | `{"events": [envelope of settlement_event]}`, up to 100 in closing order |
| `GET /integrations/v1/public/assets/{asset}` | anyone | envelope of `asset_ownership` for a withdrawn or deposited weapon |
| `POST /integrations/v1/orders` `{item, quantity, price_minor}` | `X-Integration-Key` | 201, envelope of `order_funded` |
| `POST /integrations/v1/orders/{id}/cancel` | `X-Integration-Key` that created the order | `{"order": order}` |
| `POST /integrations/v1/keys` `{name, limit_minor}`, `GET /integrations/v1/keys`, `POST /integrations/v1/keys/{id}/revoke` | the account holder's session | The new key is shown once (`ldk_…`). The server stores only its SHA-256 hash. |

Every `POST` takes an `Idempotency-Key`. A key funds orders from its owner's guild treasury. The total price of the key's open orders may not exceed its `limit_minor`; above the limit the request fails with `integration_limit`. A key cannot accept, deliver, withdraw or move LD.

Public payloads contain no account IDs. `supplier_wallet_free` reports only whether the supplier has ever linked a wallet.

## Verifying an attestation

```json
{"alg": "Ed25519", "key_id": "…", "payload": "{\"event_id\":3,\"order\":{…},\"schema\":\"luna-ecosystem-v1\",\"type\":\"order.settled\"}", "signature": "base64…"}
```

1. Fetch the key once and check `key_id`.
2. Verify the signature over the UTF-8 bytes of `payload`, exactly as received.
3. Only then parse `payload`. Never re-serialize JSON before verifying.

The reference client is [`tools/integrations/guild-order-bot.mjs`](../../../tools/integrations/guild-order-bot.mjs) (Node 20+, no dependencies).

The server signs with `luna.attestation.private-key` and `luna.attestation.public-key` (base64 PKCS#8 and SPKI). Without them, it uses a temporary key and old signatures stop verifying after a restart.

## Versioning

New optional fields may be added to v1. Removing or renaming a field, or changing its meaning, requires `contracts/ecosystem/v2` and a new `schema` value in signed payloads.
