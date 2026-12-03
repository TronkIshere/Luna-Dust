// Market escrow (seller offline at checkout, one buyer prompt) and funded orders (settle, cancel, expire).
import { test, before } from "node:test";
import assert from "node:assert/strict";
import { Keypair } from "@solana/web3.js";
import anchorPkg from "@anchor-lang/core";
const { BN } = anchorPkg;
import { createMint, getAccount, getAssociatedTokenAddressSync, getOrCreateAssociatedTokenAccount, mintTo, TOKEN_2022_PROGRAM_ID } from "@solana/spl-token";
import { admin, conn, CORE, coreOwner, custody, events, funded, itemKey, opId, pda, program, rejects, setup, sha } from "./helpers.mjs";

const T22 = TOKEN_2022_PROGRAM_ID;
const royalty = Keypair.generate(), reserve = Keypair.generate();
let service, mint;
const ata = (owner) => getAssociatedTokenAddressSync(mint, owner, true, T22);
const tokenAccount = async (owner) => (await getOrCreateAssociatedTokenAccount(conn, admin, mint, owner, true, "confirmed", { commitment: "confirmed" }, T22)).address;
const balance = async (owner) => { try { return Number((await getAccount(conn, ata(owner), "confirmed", T22)).amount); } catch { return 0; } };
const now = () => Math.floor(Date.now() / 1000);

before(async () => {
  ({ service } = await setup());
  mint = await createMint(conn, admin, admin.publicKey, null, 6, Keypair.generate(), { commitment: "confirmed" }, T22);
  await program.methods.setConfig({ service: service.publicKey, treasury: admin.publicKey, royalty: royalty.publicKey, reserve: reserve.publicKey,
    allowedMint: mint, royaltyBps: 300, treasuryBps: 100, burnBps: 100, orderTreasuryBps: 250, orderBurnBps: 250 })
    .accounts({ admin: admin.publicKey }).rpc();
  for (const owner of [admin.publicKey, royalty.publicKey, reserve.publicKey]) await tokenAccount(owner);
});

async function exported(holder) {
  const key = itemKey("market-" + Math.random());
  await program.methods.exportItem(opId(), key, "Knight Sword", "https://example.invalid/sword.json", 0)
    .accounts({ service: service.publicKey, wallet: holder.publicKey, coreProgram: CORE }).signers([service]).rpc();
  return { record: pda("item", Buffer.from(key)), asset: pda("asset", Buffer.from(key)) };
}

async function buyer(amount) {
  const b = await funded();
  await mintTo(conn, admin, mint, await tokenAccount(b.publicKey), admin, amount, [], { commitment: "confirmed" }, T22);
  return b;
}

const buyAccounts = (b, record, asset, seller) => ({ buyer: b.publicKey, record, asset, seller, mint, buyerTokens: ata(b.publicKey),
  royaltyTokens: ata(royalty.publicKey), treasuryTokens: ata(admin.publicKey), coreProgram: CORE, tokenProgram: T22 });

test("seller lists once and stays offline; buyer signs once; split 95/3/1/1; cancel and buy cannot both succeed", async () => {
  const seller = await funded();
  const { record, asset } = await exported(seller);
  const listing = pda("listing", asset.toBuffer());
  const sig = await program.methods.listItem(new BN(100_000_000), new BN(now() + 3600))
    .accounts({ seller: seller.publicKey, record, asset, coreProgram: CORE }).signers([seller]).rpc();
  assert.equal((await events(sig))[0].name, "listed");
  assert.equal((await coreOwner(asset)).toBase58(), custody.toBase58());

  const b = await buyer(150_000_000);
  // Stale quote and wrong mint fail before anything moves.
  await rejects(program.methods.buy(new BN(90_000_000), mint).accounts(buyAccounts(b, record, asset, seller.publicKey)).signers([b]).rpc(), "PriceMismatch");
  await rejects(program.methods.buy(new BN(100_000_000), Keypair.generate().publicKey).accounts(buyAccounts(b, record, asset, seller.publicKey)).signers([b]).rpc(), "MintNotAllowed");
  assert.equal(await balance(b.publicKey), 150_000_000);

  const [treasury0, royalty0] = [await balance(admin.publicKey), await balance(royalty.publicKey)];
  const supply0 = Number((await conn.getTokenSupply(mint, "confirmed")).value.amount);
  const bought = await program.methods.buy(new BN(100_000_000), mint).accounts(buyAccounts(b, record, asset, seller.publicKey)).signers([b]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), b.publicKey.toBase58());
  assert.equal(await balance(seller.publicKey), 95_000_000);
  assert.equal(await balance(royalty.publicKey) - royalty0, 3_000_000);
  assert.equal(await balance(admin.publicKey) - treasury0, 1_000_000);
  assert.equal(supply0 - Number((await conn.getTokenSupply(mint, "confirmed")).value.amount), 1_000_000);
  assert.equal(await balance(b.publicKey), 50_000_000);
  const [sold] = await events(bought);
  assert.equal(sold.name, "sold");
  assert.equal(await conn.getAccountInfo(listing), null);

  // The listing is gone: a late cancel or second buy fails.
  await rejects(program.methods.cancelListing().accounts({ caller: seller.publicKey, record, asset, seller: seller.publicKey, coreProgram: CORE }).signers([seller]).rpc());
  await rejects(program.methods.buy(new BN(100_000_000), mint).accounts(buyAccounts(b, record, asset, seller.publicKey)).signers([b]).rpc());
});

test("cancel returns to the seller only; expiry is permissionless and also returns to the seller", async () => {
  const seller = await funded(), stranger = await funded();
  const { record, asset } = await exported(seller);
  await program.methods.listItem(new BN(1_000), new BN(now() + 3600)).accounts({ seller: seller.publicKey, record, asset, coreProgram: CORE }).signers([seller]).rpc();
  await rejects(program.methods.cancelListing().accounts({ caller: stranger.publicKey, record, asset, seller: seller.publicKey, coreProgram: CORE }).signers([stranger]).rpc(), "NotSeller");
  await rejects(program.methods.expireListing().accounts({ caller: stranger.publicKey, record, asset, seller: seller.publicKey, coreProgram: CORE }).signers([stranger]).rpc(), "NotExpired");
  await program.methods.cancelListing().accounts({ caller: seller.publicKey, record, asset, seller: seller.publicKey, coreProgram: CORE }).signers([seller]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), seller.publicKey.toBase58());

  // A listing that expires quickly; anyone closes it after the deadline, value goes only to the seller.
  await program.methods.listItem(new BN(1_000), new BN(now() + 2)).accounts({ seller: seller.publicKey, record, asset, coreProgram: CORE }).signers([seller]).rpc();
  await new Promise((r) => setTimeout(r, 4000));
  const b = await buyer(10_000);
  await rejects(program.methods.buy(new BN(1_000), mint).accounts(buyAccounts(b, record, asset, seller.publicKey)).signers([b]).rpc(), "ListingExpired");
  await program.methods.expireListing().accounts({ caller: stranger.publicKey, record, asset, seller: seller.publicKey, coreProgram: CORE }).signers([stranger]).rpc();
  assert.equal((await coreOwner(asset)).toBase58(), seller.publicKey.toBase58());
  assert.equal(await balance(b.publicKey), 10_000);
});

test("funded order: fund, accept for a wallet-free supplier, settle 95/2.5/2.5 to the game reserve", async () => {
  const f = await buyer(5_000_000);
  const orderId = opId(), order = pda("order", Buffer.from(orderId));
  await program.methods.fundOrder(orderId, new BN(2_000_000), new BN(now() + 3600))
    .accounts({ funder: f.publicKey, mint, funderTokens: ata(f.publicKey), tokenProgram: T22 }).signers([f]).rpc();
  assert.equal(await balance(order), 2_000_000);
  const supplier = [...sha("supplier-account|salt")];
  await rejects(program.methods.acceptOrder(supplier).accounts({ service: f.publicKey, order }).signers([f]).rpc());
  await program.methods.acceptOrder(supplier).accounts({ service: service.publicKey, order }).signers([service]).rpc();
  await rejects(program.methods.cancelOrder().accounts({ caller: f.publicKey, order, funder: f.publicKey, mint, refundTokens: ata(f.publicKey), tokenProgram: T22 }).signers([f]).rpc(), "BadState");
  const [reserve0, treasury0] = [await balance(reserve.publicKey), await balance(admin.publicKey)];
  const sig = await program.methods.settleOrder().accounts({ service: service.publicKey, order, funder: f.publicKey, mint,
    reserveTokens: ata(reserve.publicKey), treasuryTokens: ata(admin.publicKey), tokenProgram: T22 }).signers([service]).rpc();
  assert.equal(await balance(reserve.publicKey) - reserve0, 1_900_000);
  assert.equal(await balance(admin.publicKey) - treasury0, 50_000);
  assert.equal(await conn.getAccountInfo(order), null);
  const [settled] = await events(sig);
  assert.deepEqual([...settled.data.supplier], supplier);
});

test("funded order: cancel by funder only while unaccepted; expiry by anyone refunds the recorded account", async () => {
  const f = await buyer(5_000_000), stranger = await funded();
  const refund = { funder: f.publicKey, mint, refundTokens: ata(f.publicKey), tokenProgram: T22 };
  const a = opId(), orderA = pda("order", Buffer.from(a));
  await program.methods.fundOrder(a, new BN(1_000_000), new BN(now() + 3600)).accounts({ funder: f.publicKey, mint, funderTokens: ata(f.publicKey), tokenProgram: T22 }).signers([f]).rpc();
  await rejects(program.methods.cancelOrder().accounts({ caller: stranger.publicKey, order: orderA, ...refund }).signers([stranger]).rpc(), "NotSeller");
  await program.methods.cancelOrder().accounts({ caller: f.publicKey, order: orderA, ...refund }).signers([f]).rpc();
  assert.equal(await balance(f.publicKey), 5_000_000);

  const e = opId(), orderE = pda("order", Buffer.from(e));
  await program.methods.fundOrder(e, new BN(1_000_000), new BN(now() + 2)).accounts({ funder: f.publicKey, mint, funderTokens: ata(f.publicKey), tokenProgram: T22 }).signers([f]).rpc();
  await program.methods.acceptOrder([...sha("s")]).accounts({ service: service.publicKey, order: orderE }).signers([service]).rpc();
  await new Promise((r) => setTimeout(r, 4000));
  await rejects(program.methods.settleOrder().accounts({ service: service.publicKey, order: orderE, funder: f.publicKey, mint,
    reserveTokens: ata(reserve.publicKey), treasuryTokens: ata(admin.publicKey), tokenProgram: T22 }).signers([service]).rpc(), "ListingExpired");
  // A refund to any account other than the recorded one is refused.
  await rejects(program.methods.expireOrder().accounts({ caller: stranger.publicKey, order: orderE, ...refund, refundTokens: ata(admin.publicKey) }).signers([stranger]).rpc());
  await program.methods.expireOrder().accounts({ caller: stranger.publicKey, order: orderE, ...refund }).signers([stranger]).rpc();
  assert.equal(await balance(f.publicKey), 5_000_000);
  assert.equal(await conn.getAccountInfo(orderE), null);
});
