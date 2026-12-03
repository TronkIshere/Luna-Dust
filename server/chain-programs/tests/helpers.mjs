// Shared setup for the luna_assets tests on a local validator (anchor test clones Metaplex Core from devnet).
import * as anchor from "@anchor-lang/core";
import { Keypair, LAMPORTS_PER_SOL, PublicKey, SystemProgram, Transaction, TransactionInstruction } from "@solana/web3.js";
import { createHash, randomBytes } from "node:crypto";
import { readFileSync } from "node:fs";

export const CORE = new PublicKey("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");
const env = anchor.AnchorProvider.env();
export const provider = new anchor.AnchorProvider(env.connection, env.wallet, { commitment: "confirmed", preflightCommitment: "confirmed" });
anchor.setProvider(provider);
export const idl = JSON.parse(readFileSync(new URL("../target/idl/luna_assets.json", import.meta.url)));
export const program = new anchor.Program(idl, provider);
export const conn = provider.connection;
export const admin = provider.wallet.payer;

export const pda = (...seeds) => PublicKey.findProgramAddressSync(seeds.map((s) => (typeof s === "string" ? Buffer.from(s) : s)), program.programId)[0];
export const sha = (s) => createHash("sha256").update(s).digest();
export const itemKey = (instance) => [...sha("luna:item:" + instance)];
export const opId = () => [...randomBytes(16)];
export const config = pda("config");
export const custody = pda("custody");
export const equipment = pda("collection", "equipment");
export const characters = pda("collection", "character");

export async function funded() {
  const k = Keypair.generate();
  const sig = await conn.requestAirdrop(k.publicKey, 2 * LAMPORTS_PER_SOL);
  await conn.confirmTransaction(sig, "confirmed");
  return k;
}

/** Owner field of a Core AssetV1 account, or null when it does not exist / was burned. */
export async function coreOwner(asset) {
  const info = await conn.getAccountInfo(asset, "confirmed");
  if (!info || info.data[0] !== 1) return null;
  return new PublicKey(info.data.subarray(1, 33));
}

/** Plain Core TransferV1 signed by the holder: a direct wallet gift with no program call. */
export async function coreTransfer(asset, holder, to, collection) {
  const opt = (k) => ({ pubkey: k ?? CORE, isSigner: false, isWritable: false });
  const ix = new TransactionInstruction({ programId: CORE, data: Buffer.from([14, 0]), keys: [
    { pubkey: asset, isSigner: false, isWritable: true }, opt(collection),
    { pubkey: holder.publicKey, isSigner: true, isWritable: true }, { pubkey: holder.publicKey, isSigner: true, isWritable: false },
    { pubkey: to, isSigner: false, isWritable: false }, opt(), opt()] });
  return provider.sendAndConfirm(new Transaction().add(ix), [holder]);
}

/** A P9-style keypair asset with no collection (CreateV2), for legacy import tests. */
export async function legacyAsset(owner) {
  const asset = Keypair.generate();
  const str = (s) => { const b = Buffer.from(s); const l = Buffer.alloc(4); l.writeUInt32LE(b.length); return Buffer.concat([l, b]); };
  const data = Buffer.concat([Buffer.from([20, 0]), str("Legacy Sword"), str("https://example.invalid/legacy.json"), Buffer.from([0, 0])]);
  const opt = { pubkey: CORE, isSigner: false, isWritable: false };
  const ix = new TransactionInstruction({ programId: CORE, data, keys: [
    { pubkey: asset.publicKey, isSigner: true, isWritable: true }, opt, opt,
    { pubkey: admin.publicKey, isSigner: true, isWritable: true }, { pubkey: owner, isSigner: false, isWritable: false },
    { pubkey: admin.publicKey, isSigner: false, isWritable: false }, { pubkey: SystemProgram.programId, isSigner: false, isWritable: false }, opt] });
  await provider.sendAndConfirm(new Transaction().add(ix), [asset]);
  return asset.publicKey;
}

/** Program events of a confirmed transaction. */
export async function events(signature) {
  const tx = await conn.getTransaction(signature, { commitment: "confirmed", maxSupportedTransactionVersion: 0 });
  const parser = new anchor.EventParser(program.programId, program.coder);
  return [...parser.parseLogs(tx.meta.logMessages)];
}

export async function rejects(promise, code) {
  try { await promise; } catch (e) {
    const text = String(e?.error?.errorCode?.code ?? "") + " " + String(e) + " " + (e?.logs ?? e?.transactionLogs ?? []).join("\n");
    if (!code || text.includes(code)) return;
    throw new Error(`expected ${code}, got ${text}`);
  }
  throw new Error(`expected failure ${code ?? ""}`);
}

let ready;
/** Initializes Config once per validator, with the admin as provider wallet. Returns the service key. */
export function setup() {
  ready ??= (async () => {
    // Fixed test service key: each test file runs in its own process against the same validator.
    const service = Keypair.fromSeed(sha("luna-assets-test-service"));
    await conn.confirmTransaction(await conn.requestAirdrop(service.publicKey, 5 * LAMPORTS_PER_SOL), "confirmed");
    if (!(await conn.getAccountInfo(config))) {
      const args = { service: service.publicKey, treasury: admin.publicKey, royalty: admin.publicKey, reserve: admin.publicKey,
        allowedMint: PublicKey.default, royaltyBps: 300, treasuryBps: 100, burnBps: 100, orderTreasuryBps: 250, orderBurnBps: 250 };
      await program.methods.initialize(args).accounts({ admin: admin.publicKey, coreProgram: CORE }).rpc();
      await program.methods.setPaused(false).accounts({ admin: admin.publicKey }).rpc();
    }
    return { service };
  })();
  return ready;
}
