import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.core.TransactionInstruction;
import org.p2p.solanaj.rpc.RpcApi;
import org.p2p.solanaj.rpc.RpcClient;

/**
 * P9 spike (ADR-10 condition): Metaplex Core from Java with solanaj and hand-written Borsh, no Core SDK.
 * Creates a collection, a transferable weapon asset with stats (Attributes plugin) and a non-transferable achievement
 * (PermanentFreezeDelegate frozen=true); transfers the weapon (must succeed) and the achievement (must fail with
 * AssetIsFrozen, error 10). Usage: CoreSpike <rpc-url> <authority-keypair.json>. Devnet or a local validator only.
 */
class CoreSpike {

    static final PublicKey CORE = new PublicKey("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");
    static final PublicKey SYSTEM = new PublicKey("11111111111111111111111111111111");

    public static void main(String[] args) throws Exception {
        String url = args[0];
        if (!url.startsWith("http://127.0.0.1:") && !url.equals("https://api.devnet.solana.com")) {
            throw new IllegalArgumentException("Local validator or devnet only");
        }
        RpcApi api = new RpcClient(url).getApi();
        Account authority = Account.fromJson(Files.readString(Path.of(args[1])));
        Account player = new Account();
        Account other = new Account();
        if (url.startsWith("http://127.0.0.1:")) {
            confirm(api, api.requestAirdrop(authority.getPublicKey(), 2_000_000_000L));
            confirm(api, api.requestAirdrop(player.getPublicKey(), 100_000_000L));
        } else {
            send(api, List.of(authority), transferLamports(authority.getPublicKey(), player.getPublicKey(), 20_000_000L));
        }

        Account collection = new Account();
        String created = send(api, List.of(authority, collection), new TransactionInstruction(CORE, List.of(
                new AccountMeta(collection.getPublicKey(), true, true),
                new AccountMeta(authority.getPublicKey(), false, false),   // update authority
                new AccountMeta(authority.getPublicKey(), true, true),     // payer
                new AccountMeta(SYSTEM, false, false)),
                createCollectionV2("LunaDust Devnet Test Collection", "https://example.invalid/luna/collection.json")));
        report("collection", collection.getPublicKey(), created);

        Account weapon = new Account();
        String weaponTx = send(api, List.of(authority, weapon), createAsset(weapon, collection, authority, player.getPublicKey(),
                "Knight Sword (devnet test)", "https://example.invalid/luna/knight_sword.json",
                attributes(Map.of("template", "core:knight_sword", "damage", "6-11", "crit", "3", "history", "test"))));
        report("weapon", weapon.getPublicKey(), weaponTx);

        Account badge = new Account();
        String badgeTx = send(api, List.of(authority, badge), createAsset(badge, collection, authority, player.getPublicKey(),
                "First Extraction (devnet test)", "https://example.invalid/luna/badge.json", permanentFreeze(true)));
        report("achievement", badge.getPublicKey(), badgeTx);

        String moved = send(api, List.of(authority, player), transfer(weapon.getPublicKey(), collection.getPublicKey(),
                authority.getPublicKey(), player.getPublicKey(), other.getPublicKey()));
        System.out.println("PASS weapon transfer " + moved + " owner now " + owner(api, weapon.getPublicKey()));
        if (!owner(api, weapon.getPublicKey()).equals(other.getPublicKey().toBase58())) {
            throw new AssertionError("weapon owner did not change");
        }
        String attempt = null;
        String rejection;
        try {
            attempt = send(api, List.of(authority, player), transfer(badge.getPublicKey(), collection.getPublicKey(),
                    authority.getPublicKey(), player.getPublicKey(), other.getPublicKey()));
            rejection = err(url, attempt);  // solanaj reports no execution error; read it from raw JSON-RPC
        } catch (RuntimeException preflight) {
            rejection = String.valueOf(preflight.getMessage());
        }
        System.out.println("achievement transfer attempt " + attempt + " -> error " + rejection);
        if (rejection == null || rejection.equals("null")) {
            throw new AssertionError("a frozen achievement was transferred");
        }
        System.out.println("PASS achievement transfer rejected on chain: " + rejection);
        if (!owner(api, badge.getPublicKey()).equals(player.getPublicKey().toBase58())) {
            throw new AssertionError("achievement owner changed");
        }
        // Control: the same achievement with frozen=false must transfer, so the rejection above is the freeze itself.
        Account control = new Account();
        send(api, List.of(authority, control), createAsset(control, collection, authority, player.getPublicKey(),
                "Control badge (devnet test)", "https://example.invalid/luna/control.json", permanentFreeze(false)));
        String controlMove = send(api, List.of(authority, player), transfer(control.getPublicKey(), collection.getPublicKey(),
                authority.getPublicKey(), player.getPublicKey(), other.getPublicKey()));
        String controlErr = err(url, controlMove);
        if (controlErr != null || !owner(api, control.getPublicKey()).equals(other.getPublicKey().toBase58())) {
            throw new AssertionError("control (frozen=false) did not transfer: " + controlErr);
        }
        System.out.println("PASS control: the same badge with frozen=false transfers (" + controlMove + ")");
        System.out.println("PASS spike: collection, weapon with attributes, frozen achievement; transfer allowed and blocked as designed");
    }

    // --- Borsh encoding from the mpl-core IDL (version 0.2.0) ---

    static byte[] createCollectionV2(String name, String uri) {
        Borsh b = new Borsh().u8(21).string(name).string(uri);
        b.u8(0);  // plugins: None
        b.u8(0);  // externalPluginAdapters: None
        return b.bytes();
    }

    static TransactionInstruction createAsset(Account asset, Account collection, Account authority, PublicKey owner,
                                              String name, String uri, byte[] plugin) {
        Borsh b = new Borsh().u8(20).u8(0).string(name).string(uri);  // CreateV2, DataState::AccountState
        b.u8(1).u32(1).raw(plugin);  // plugins: Some(vec![pair])
        b.u8(0);                     // externalPluginAdapters: None
        return new TransactionInstruction(CORE, List.of(
                new AccountMeta(asset.getPublicKey(), true, true),
                new AccountMeta(collection.getPublicKey(), false, true),
                new AccountMeta(authority.getPublicKey(), true, false),   // collection update authority
                new AccountMeta(authority.getPublicKey(), true, true),    // payer
                new AccountMeta(owner, false, false),
                new AccountMeta(CORE, false, false),                      // updateAuthority: none (the collection)
                new AccountMeta(SYSTEM, false, false),
                new AccountMeta(CORE, false, false)), b.bytes());         // logWrapper: none
    }

    /** PluginAuthorityPair { plugin: Attributes { attribute_list }, authority: None }. */
    static byte[] attributes(Map<String, String> values) {
        Borsh b = new Borsh().u8(6).u32(values.size());
        values.forEach((key, value) -> b.string(key).string(value));
        return b.u8(0).bytes();
    }

    /** PluginAuthorityPair { plugin: PermanentFreezeDelegate { frozen }, authority: Some(UpdateAuthority) }. */
    static byte[] permanentFreeze(boolean frozen) {
        return new Borsh().u8(5).u8(frozen ? 1 : 0).u8(1).u8(2).bytes();
    }

    static TransactionInstruction transfer(PublicKey asset, PublicKey collection, PublicKey payer, PublicKey owner, PublicKey to) {
        return new TransactionInstruction(CORE, List.of(
                new AccountMeta(asset, false, true),
                new AccountMeta(collection, false, false),
                new AccountMeta(payer, true, true),
                new AccountMeta(owner, true, false),
                new AccountMeta(to, false, false),
                new AccountMeta(CORE, false, false),     // systemProgram: none
                new AccountMeta(CORE, false, false)),    // logWrapper: none
                new Borsh().u8(14).u8(0).bytes());       // TransferV1 { compressionProof: None }
    }

    static TransactionInstruction transferLamports(PublicKey from, PublicKey to, long lamports) {
        byte[] data = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).putInt(2).putLong(lamports).array();
        return new TransactionInstruction(SYSTEM, List.of(new AccountMeta(from, true, true), new AccountMeta(to, false, true)), data);
    }

    // --- RPC helpers ---

    static String send(RpcApi api, List<Account> signers, TransactionInstruction instruction) throws Exception {
        Transaction tx = new Transaction();
        tx.addInstruction(instruction);
        return confirm(api, api.sendTransaction(tx, signers, null));
    }

    static String confirm(RpcApi api, String signature) throws Exception {
        for (int i = 0; i < 120; i++) {
            List<org.p2p.solanaj.rpc.types.SignatureStatuses.Value> statuses;
            try {
                statuses = api.getSignatureStatuses(List.of(signature), true).getValue();
            } catch (org.p2p.solanaj.rpc.RpcException limited) {
                if (!String.valueOf(limited.getMessage()).contains("Too many requests")) throw limited;
                Thread.sleep(3_000);  // public devnet RPC rate limit: back off and poll again
                continue;
            }
            var status = statuses.isEmpty() ? null : statuses.get(0);
            // solanaj 1.28.0 exposes no `err` on a signature status; program errors surface at preflight in send().
            if (status != null && "finalized".equals(status.getConfirmationStatus())) {  // reads below use finalized state
                return signature;
            }
            Thread.sleep(1_500);
        }
        throw new IllegalStateException("not confirmed: " + signature);
    }

    /** The execution error of a finalized transaction, from raw JSON-RPC (solanaj 1.28.0 does not expose it). */
    static String err(String url, String signature) throws Exception {
        String body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"getSignatureStatuses\",\"params\":[[\"" + signature
                + "\"],{\"searchTransactionHistory\":true}]}";
        var request = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url)).header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body)).build();
        String reply = java.net.http.HttpClient.newHttpClient().send(request, java.net.http.HttpResponse.BodyHandlers.ofString()).body();
        int at = reply.indexOf("\"err\":");
        String rest = reply.substring(at + 6);
        return rest.startsWith("null") ? null : rest.substring(0, Math.min(rest.length(), 120));
    }

    /** BaseAssetV1: key (u8), owner (32 bytes), ... */
    static String owner(RpcApi api, PublicKey asset) throws Exception {
        List<String> data = api.getAccountInfo(asset).getValue().getData();
        byte[] bytes = Base64.getDecoder().decode(data.get(0));
        byte[] owner = new byte[32];
        System.arraycopy(bytes, 1, owner, 0, 32);
        return new PublicKey(owner).toBase58();
    }

    static void report(String what, PublicKey address, String signature) {
        System.out.println("PASS " + what + " " + address.toBase58() + " tx " + signature);
    }

    static final class Borsh {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        Borsh u8(int value) { out.write(value); return this; }
        Borsh u32(int value) { out.writeBytes(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()); return this; }
        Borsh string(String value) { byte[] b = value.getBytes(StandardCharsets.UTF_8); u32(b.length); out.writeBytes(b); return this; }
        Borsh raw(byte[] value) { out.writeBytes(value); return this; }
        byte[] bytes() { return out.toByteArray(); }
    }
}
