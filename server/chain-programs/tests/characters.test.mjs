// Character records: frozen while alive, snapshot updates, final retirement into a transferable memorial.
import { test } from "node:test";
import assert from "node:assert/strict";
import { characters, CORE, coreOwner, coreTransfer, events, funded, opId, pda, program, rejects, setup, sha } from "./helpers.mjs";

const BASE = "https://raw.githubusercontent.com/TronkIshere/Luna-Dust/master/docs/chain/characters/";
const characterKey = (id) => [...sha("luna:character:" + id)];

test("living record is frozen; retirement makes a memorial that grants nothing and never returns", async () => {
  const { service } = await setup();
  const a = await funded(), b = await funded();
  const key = characterKey("knight-" + Date.now());
  const record = pda("character", Buffer.from(key)), asset = pda("character-asset", Buffer.from(key));
  const update = (method, uri) => program.methods[method](opId(), uri)
    .accounts({ service: service.publicKey, record, asset, coreProgram: CORE }).signers([service]).rpc();

  const sig = await program.methods.enrolCharacter(opId(), key, "Ser Aldric", BASE + "example-active.json")
    .accounts({ service: service.publicKey, wallet: a.publicKey, coreProgram: CORE }).signers([service]).rpc();
  assert.equal((await events(sig))[0].name, "characterEnrolled");
  assert.equal((await coreOwner(asset)).toBase58(), a.publicKey.toBase58());

  // One record per character; only the service enrols.
  await rejects(program.methods.enrolCharacter(opId(), key, "Ser Aldric", "u")
    .accounts({ service: service.publicKey, wallet: b.publicKey, coreProgram: CORE }).signers([service]).rpc(), "already in use");
  await rejects(program.methods.enrolCharacter(opId(), characterKey("x" + Date.now()), "X", "u")
    .accounts({ service: a.publicKey, wallet: a.publicKey, coreProgram: CORE }).signers([a]).rpc());

  // A living character's record cannot move to another wallet (Core permanent freeze).
  await rejects(coreTransfer(asset, a, b.publicKey, characters));
  assert.equal((await coreOwner(asset)).toBase58(), a.publicKey.toBase58());

  await update("snapshotCharacter", BASE + "example-active.json");
  assert.equal((await program.account.characterRecord.fetch(record)).snapshot, 2);

  // Death: memorial metadata, thawed, final. Repeating is a no-op; a snapshot cannot revive it.
  const retired = await update("retireCharacter", BASE + "example-memorial.json");
  assert.equal((await events(retired))[0].name, "characterRetired");
  await update("retireCharacter", BASE + "example-memorial.json");
  await rejects(update("snapshotCharacter", BASE + "example-active.json"), "BadState");
  assert.deepEqual((await program.account.characterRecord.fetch(record)).state, { retired: {} });

  // The memorial is transferable; the recipient gets a collectible only (no instruction reads it for play).
  await coreTransfer(asset, a, b.publicKey, characters);
  assert.equal((await coreOwner(asset)).toBase58(), b.publicKey.toBase58());
});
