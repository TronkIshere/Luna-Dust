#!/usr/bin/env node
// External integration demo for P13 (#423): a guild bot that funds crafting orders with an integration key and
// verifies Luna-Dust settlement attestations. Node 20+, no dependencies. Contract: contracts/ecosystem/v1.
//
//   LUNA_URL=http://localhost:8080 LUNA_INTEGRATION_KEY=<key> node guild-order-bot.mjs post canto1:forge_v01 1 2000000
//   LUNA_URL=http://localhost:8080 node guild-order-bot.mjs watch [after-event-id] [wait-for-order-id]
import { createPublicKey, verify, randomUUID } from "node:crypto";

const base = (process.env.LUNA_URL ?? "http://localhost:8080").replace(/\/$/, "");
const [command, ...args] = process.argv.slice(2);

async function call(method, path, body) {
  const headers = { "Content-Type": "application/json", "Idempotency-Key": randomUUID() };
  if (process.env.LUNA_INTEGRATION_KEY) headers["X-Integration-Key"] = process.env.LUNA_INTEGRATION_KEY;
  const response = await fetch(base + path, { method, headers, body: body && JSON.stringify(body) });
  const data = await response.json();
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${data.code ?? ""}`);
  return data;
}

// Verifies the exact payload string, then parses it. Returns null when the signature does not check.
function open(envelope, key) {
  const ok = envelope.alg === "Ed25519" && envelope.key_id === key.key_id
    && verify(null, Buffer.from(envelope.payload, "utf8"), key.publicKey, Buffer.from(envelope.signature, "base64"));
  return ok ? JSON.parse(envelope.payload) : null;
}

async function attestationKey() {
  const key = await call("GET", "/integrations/v1/public/attestation-key");
  return { ...key, publicKey: createPublicKey({ key: Buffer.from(key.public_key_spki, "base64"), format: "der", type: "spki" }) };
}

if (command === "post") {
  const [item, quantity, price] = args;
  const receipt = open(await call("POST", "/integrations/v1/orders",
    { item, quantity: Number(quantity), price_minor: Number(price) }), await attestationKey());
  if (!receipt) throw new Error("order receipt signature did not verify");
  console.log(`funded order ${receipt.order.id}: ${receipt.order.quantity} x ${receipt.order.item} for ${receipt.order.price_minor} minor LD`);
} else if (command === "watch") {
  const key = await attestationKey();
  let [after = "0", waitFor] = args;
  // Exits by finishing: process.exit() right after fetch aborts Node 24 on Windows (libuv async.c assertion).
  let done = false;
  for (let attempt = 0; attempt < 30 && !done; attempt++) {
    const { events } = await call("GET", `/integrations/v1/public/settlements?after=${after}`);
    let seen = false;
    for (const envelope of events) {
      const event = open(envelope, key);
      if (!event) throw new Error(`event signature did not verify: ${envelope.payload}`);
      console.log(`verified ${event.type} order=${event.order.id} status=${event.order.status} supplier_wallet_free=${event.supplier_wallet_free ?? "-"}`);
      if (String(event.order.id) === waitFor) seen = true;
      after = String(event.event_id);
    }
    done = !waitFor || seen;
    if (!done) await new Promise((resolve) => setTimeout(resolve, 1000));
  }
  if (!done) throw new Error(`no settlement for order ${waitFor}`);
} else {
  console.error("usage: guild-order-bot.mjs post <item> <quantity> <price_minor> | watch [after] [order-id]");
  process.exit(2);
}
