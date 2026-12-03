// One-time deployment setup: Config (paused), collections, role token accounts, then unpause.
// usage: node scripts/initialize.mjs <rpc> <admin.json> <service.json> <mint> <royalty> [--unpause]
// Treasury goes to the admin wallet, royalty to its own wallet, the game reserve to the service wallet (devnet test values).
// Royalty must differ from the treasury: `buy` takes both token accounts as mutable and Anchor refuses a duplicate.
import anchorPkg from "@anchor-lang/core";
import { Connection, Keypair, PublicKey } from "@solana/web3.js";
import { getOrCreateAssociatedTokenAccount, TOKEN_2022_PROGRAM_ID } from "@solana/spl-token";
import { readFileSync } from "node:fs";

const { AnchorProvider, Program, Wallet } = anchorPkg;
const [rpc, adminPath, servicePath, mintArg, royaltyArg] = process.argv.slice(2);
const load = (p) => Keypair.fromSecretKey(Uint8Array.from(JSON.parse(readFileSync(p))));
const admin = load(adminPath), service = load(servicePath), mint = new PublicKey(mintArg), royalty = new PublicKey(royaltyArg);
if (royalty.equals(admin.publicKey)) throw new Error("royalty must differ from the treasury (admin)");
const conn = new Connection(rpc, "confirmed");
const provider = new AnchorProvider(conn, new Wallet(admin), { commitment: "confirmed" });
const program = new Program(JSON.parse(readFileSync(new URL("../target/idl/luna_assets.json", import.meta.url))), provider);
const CORE = new PublicKey("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");
const [config] = PublicKey.findProgramAddressSync([Buffer.from("config")], program.programId);

const args = { service: service.publicKey, treasury: admin.publicKey, royalty, reserve: service.publicKey,
  allowedMint: mint, royaltyBps: 300, treasuryBps: 100, burnBps: 100, orderTreasuryBps: 250, orderBurnBps: 250 };
if (!(await conn.getAccountInfo(config))) {
  console.log("initialize", await program.methods.initialize(args).accounts({ admin: admin.publicKey, coreProgram: CORE }).rpc());
} else {
  console.log("set_config", await program.methods.setConfig(args).accounts({ admin: admin.publicKey }).rpc());
}
for (const owner of [admin.publicKey, royalty, service.publicKey]) {
  const a = await getOrCreateAssociatedTokenAccount(conn, admin, mint, owner, false, "confirmed", { commitment: "confirmed" }, TOKEN_2022_PROGRAM_ID);
  console.log("token account", owner.toBase58(), a.address.toBase58());
}
if (process.argv.includes("--unpause")) console.log("unpause", await program.methods.setPaused(false).accounts({ admin: admin.publicKey }).rpc());
const c = await program.account.config.fetch(config);
console.log(JSON.stringify({ program: program.programId, config, paused: c.paused, equipment: c.equipmentCollection, characters: c.characterCollection,
  mint: c.allowedMint, admin: c.admin, service: c.service }, null, 1));
