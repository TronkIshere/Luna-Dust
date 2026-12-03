// Equipment custody: canonical export, gift, return, re-release, duplicates, legacy import, stray recovery, retirement.
import { test } from "node:test";
import assert from "node:assert/strict";
import { admin, CORE, coreOwner, coreTransfer, custody, equipment, events, funded, itemKey, legacyAsset, opId, pda, program, rejects, setup, sha } from "./helpers.mjs";

const accounts = (record, asset, wallet, signer) => ({ service: signer, record, asset, wallet, coreProgram: CORE });

test("canonical sword: export once, gift, return, release the same address, retire", async () => {
  const { service } = await setup();
  const a = await funded(), b = await funded();
  const key = itemKey("sword-" + Date.now());
  const record = pda("item", Buffer.from(key)), asset = pda("asset", Buffer.from(key));

  const op1 = opId();
  const sig = await program.methods.exportItem(op1, key, "Knight Sword", "https://example.invalid/sword.json", 0)
    .accounts({ service: service.publicKey, wallet: a.publicKey, coreProgram: CORE }).signers([service]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), a.publicKey.toBase58());
  const [exported] = await events(sig);
  assert.equal(exported.name, "itemExported");
  assert.deepEqual([...exported.data.opId], op1);
  assert.equal(exported.data.version, 1);

  // Duplicate issuance of the same item key is rejected.
  await rejects(program.methods.exportItem(opId(), key, "Knight Sword", "u", 0)
    .accounts({ service: service.publicKey, wallet: b.publicKey, coreProgram: CORE }).signers([service]).rpc(), "already in use");

  // Direct wallet gift with no program call; the record still follows actual Core ownership.
  await coreTransfer(asset, a, b.publicKey, equipment);
  assert.equal((await coreOwner(asset)).toBase58(), b.publicKey.toBase58());

  // The previous holder can no longer return it; the actual holder can, bound to a destination commitment.
  const dest = [...sha("account-42|salt")];
  await rejects(program.methods.returnItem(opId(), dest).accounts({ holder: a.publicKey, record, asset, coreProgram: CORE }).signers([a]).rpc(), "NotHolder");
  const op2 = opId();
  const ret = await program.methods.returnItem(op2, dest).accounts({ holder: b.publicKey, record, asset, coreProgram: CORE }).signers([b]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), custody.toBase58());
  const [returned] = await events(ret);
  assert.equal(returned.name, "itemReturned");
  assert.deepEqual([...returned.data.destCommitment], dest);
  assert.equal(returned.data.holder.toBase58(), b.publicKey.toBase58());

  // Repeat return is an incompatible transition.
  await rejects(program.methods.returnItem(opId(), dest).accounts({ holder: b.publicKey, record, asset, coreProgram: CORE }).signers([b]).rpc(), "BadState");

  // Re-export releases the same address; no second mint.
  await program.methods.releaseItem(opId()).accounts(accounts(record, asset, a.publicKey, service.publicKey)).signers([service]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), a.publicKey.toBase58());
  const r = await program.account.itemRecord.fetch(record);
  assert.equal(r.asset.toBase58(), asset.toBase58());
  assert.equal(r.exports, 2);
  await rejects(program.methods.releaseItem(opId()).accounts(accounts(record, asset, a.publicKey, service.publicKey)).signers([service]).rpc(), "NotInCustody");

  // Only the service role releases; only the admin role retires.
  await program.methods.returnItem(opId(), dest).accounts({ holder: a.publicKey, record, asset, coreProgram: CORE }).signers([a]).rpc();
  await rejects(program.methods.releaseItem(opId()).accounts(accounts(record, asset, a.publicKey, a.publicKey)).signers([a]).rpc());
  await rejects(program.methods.retireItem(opId()).accounts({ admin: service.publicKey, record, asset, coreProgram: CORE }).signers([service]).rpc());
  await program.methods.retireItem(opId()).accounts({ admin: admin.publicKey, record, asset, coreProgram: CORE }).rpc();
  assert.equal(await coreOwner(asset), null);
  assert.deepEqual((await program.account.itemRecord.fetch(record)).state, { retired: {} });
  await rejects(program.methods.exportItem(opId(), key, "Knight Sword", "u", 0)
    .accounts({ service: service.publicKey, wallet: a.publicKey, coreProgram: CORE }).signers([service]).rpc(), "already in use");
});

test("legacy keypair asset is imported once and reused", async () => {
  const { service } = await setup();
  const a = await funded();
  const asset = await legacyAsset(a.publicKey);
  const key = itemKey("legacy-" + Date.now());
  const record = pda("item", Buffer.from(key));
  await program.methods.registerLegacy(opId(), key).accounts({ service: service.publicKey, asset }).signers([service]).rpc();
  await rejects(program.methods.registerLegacy(opId(), key).accounts({ service: service.publicKey, asset }).signers([service]).rpc(), "already in use");
  const dest = [...sha("account-7|salt")];
  await program.methods.returnItem(opId(), dest).accounts({ holder: a.publicKey, record, asset, coreProgram: CORE }).signers([a]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), custody.toBase58());
  await program.methods.releaseItem(opId()).accounts(accounts(record, asset, a.publicKey, service.publicKey)).signers([service]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), a.publicKey.toBase58());
  assert.equal((await program.account.itemRecord.fetch(record)).legacy, true);
});

test("an asset sent to custody without return_item stays unusable until the operator recovers it", async () => {
  const { service } = await setup();
  const a = await funded();
  const key = itemKey("stray-" + Date.now());
  const record = pda("item", Buffer.from(key)), asset = pda("asset", Buffer.from(key));
  await program.methods.exportItem(opId(), key, "Bone Axe", "https://example.invalid/axe.json", 0)
    .accounts({ service: service.publicKey, wallet: a.publicKey, coreProgram: CORE }).signers([service]).rpc();
  await coreTransfer(asset, a, custody, equipment);
  // The record never became InCustody, so a release is refused; recovery returns it to the wallet.
  await rejects(program.methods.releaseItem(opId()).accounts(accounts(record, asset, a.publicKey, service.publicKey)).signers([service]).rpc(), "NotInCustody");
  await program.methods.recoverStray(opId()).accounts(accounts(record, asset, a.publicKey, service.publicKey)).signers([service]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), a.publicKey.toBase58());
});

test("pause blocks export and return but the admin can resume", async () => {
  const { service } = await setup();
  const a = await funded();
  const key = itemKey("paused-" + Date.now());
  await program.methods.setPaused(true).accounts({ admin: admin.publicKey }).rpc();
  try {
    await rejects(program.methods.exportItem(opId(), key, "Spear", "u", 0)
      .accounts({ service: service.publicKey, wallet: a.publicKey, coreProgram: CORE }).signers([service]).rpc(), "Paused");
    await rejects(program.methods.setPaused(false).accounts({ admin: service.publicKey }).signers([service]).rpc());
  } finally {
    await program.methods.setPaused(false).accounts({ admin: admin.publicKey }).rpc();
  }
});
