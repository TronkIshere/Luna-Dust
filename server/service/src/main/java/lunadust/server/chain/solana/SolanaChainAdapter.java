package lunadust.server.chain.solana;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.p2p.solanaj.utils.Base58;
import org.p2p.solanaj.utils.ShortvecEncoding;
import org.p2p.solanaj.utils.TweetNaclFast;
import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lunadust.server.chain.BlockchainPort;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.core.TransactionInstruction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Solana adapter (#138, ADR-10, E-14, E-17) for a local validator or, with explicit approval, devnet. Mainnet is never
 * accepted. The server authority (a keypair file outside the repository) pays fees, holds the tLD mint authority and
 * the Core collection update authority.
 *
 * <p>Payloads: MINT {owner, amount} mints tLD to the owner's token account; TRANSFER {to, amount} and BURN {amount}
 * move or burn tLD held by the authority; FREEZE / THAW {asset, collection} set a Core asset's PermanentFreezeDelegate.
 * A preflight rejection or an invalid payload is a definite FAILED; a network error while sending throws (unknown).
 * Status reads the execution error from raw JSON-RPC, and a signature missing past its blockhash expiry is EXPIRED.
 */
@Component
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
public class SolanaChainAdapter implements BlockchainPort, lunadust.server.chain.WeaponChain, lunadust.server.chain.MarketDustChain,
        lunadust.server.chain.AssetChain {

    static final PublicKey SYSTEM = new PublicKey("11111111111111111111111111111111");
    static final PublicKey ATA = new PublicKey("ATokenGPvbdGVxr1b2hvZbsiqW5xWH25efTNsLJA8knL");
    static final PublicKey CORE = new PublicKey("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");
    static final String DEVNET = "https://api.devnet.solana.com";
    private static final PublicKey COMPUTE_BUDGET = new PublicKey("ComputeBudget111111111111111111111111111111");
    private static final int MAX_MARKET_COMPUTE_UNITS = 1_400_000;
    private static final long MAX_MARKET_PRIORITY_FEE_MICROLAMPORTS = 100_000_000_000L;

    private final SolanaRpc rpc;
    private final Account authority;
    private final PublicKey mint;
    private final PublicKey tokenProgram;
    private final int decimals;
    private final Map<String, Long> expiries = new ConcurrentHashMap<>();  // signature -> last valid block height

    /** Devnet cluster identity (`getGenesisHash`). */
    public static final String DEVNET_GENESIS = "EtWTRABZaYq6iMfeYKouRu166VU2xqa1wcaWoxPkrZBG";
    private final String assetsProgram;
    private final AssetProgram assets;  // null when no assets program is configured

    public SolanaChainAdapter(String url, boolean devnetApproved, String keypair, String mint, String tokenProgram, int decimals) throws IOException {
        this(url, "", DEVNET.equals(url.replaceAll("/+$", "")) ? DEVNET_GENESIS : "", "", devnetApproved, keypair, mint, tokenProgram, decimals);
    }

    /**
     * P14 OPS-01: {@code fallback-rpc} is a comma-separated list tried only when the primary is unreachable. Every
     * non-local endpoint needs devnet approval and {@code expected-genesis} equal to the devnet genesis; each endpoint
     * proves that identity before use. {@code assets-program} is checked by {@link #network()} when set; its IDL is read from
     * {@code contracts/chain-assets/v1} under the content root (P14 ADAPTER-01).
     */
    public SolanaChainAdapter(@Value("${luna.chain.solana.rpc}") String url,
                              @Value("${luna.chain.solana.fallback-rpc:}") String fallback,
                              @Value("${luna.chain.solana.expected-genesis:}") String genesis,
                              @Value("${luna.chain.solana.assets-program:}") String assetsProgram,
                              @Value("${luna.chain.solana.devnet-approved:false}") boolean devnetApproved,
                              @Value("${luna.chain.solana.authority-keypair}") String keypair,
                              @Value("${luna.chain.solana.mint}") String mint,
                              @Value("${luna.chain.solana.token-program:TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb}") String tokenProgram,
                              @Value("${luna.chain.solana.decimals:0}") int decimals) throws IOException {
        this(url, fallback, genesis, assetsProgram, devnetApproved, keypair, mint, tokenProgram, decimals, "../..");
    }

    @Autowired
    public SolanaChainAdapter(@Value("${luna.chain.solana.rpc}") String url,
                              @Value("${luna.chain.solana.fallback-rpc:}") String fallback,
                              @Value("${luna.chain.solana.expected-genesis:}") String genesis,
                              @Value("${luna.chain.solana.assets-program:}") String assetsProgram,
                              @Value("${luna.chain.solana.devnet-approved:false}") boolean devnetApproved,
                              @Value("${luna.chain.solana.authority-keypair}") String keypair,
                              @Value("${luna.chain.solana.mint}") String mint,
                              @Value("${luna.chain.solana.token-program:TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb}") String tokenProgram,
                              @Value("${luna.chain.solana.decimals:0}") int decimals,
                              @Value("${luna.content-root}") String contentRoot) throws IOException {
        var urls = new java.util.ArrayList<String>(List.of(url));
        for (String extra : fallback.split(",")) if (!extra.isBlank()) urls.add(extra.trim());
        for (String u : urls) requireAllowed(u, devnetApproved, genesis);
        this.rpc = new SolanaRpc(urls, genesis);
        this.assetsProgram = assetsProgram;
        this.assets = assetsProgram.isBlank() ? null
                : new AssetProgram(assetsProgram, Path.of(contentRoot, "contracts", "chain-assets", "v1", "luna_assets.json"));
        this.authority = Account.fromJson(Files.readString(Path.of(keypair)));
        this.mint = new PublicKey(mint);
        this.tokenProgram = new PublicKey(tokenProgram);
        this.decimals = decimals;
    }

    /** Local validators always; devnet only with the approval flag (ADR-10); anything else, including mainnet, never. */
    static void requireAllowed(String url, boolean devnetApproved) {
        requireAllowed(url, devnetApproved, DEVNET.equals(url.replaceAll("/+$", "")) ? DEVNET_GENESIS : "");
    }

    /**
     * As above; another HTTPS devnet provider (an RPC fallback) is allowed only with approval and the devnet genesis
     * configured, because each endpoint must then prove it serves devnet before any call. A non-local endpoint without
     * an expected genesis is refused: a missing network identity fails startup.
     */
    static void requireAllowed(String url, boolean devnetApproved, String genesis) {
        URI uri = URI.create(url);
        String host = uri.getHost();
        boolean local = "127.0.0.1".equals(host) || "localhost".equals(host);
        if (local) {
            return;
        }
        boolean devnetIdentity = DEVNET_GENESIS.equals(genesis);
        boolean provider = "https".equals(uri.getScheme()) && host != null && host.contains("devnet");
        if (devnetApproved && devnetIdentity && (DEVNET.equals(url.replaceAll("/+$", "")) || provider)) {
            return;
        }
        throw new IllegalStateException("Solana endpoint not allowed: " + url
                + (DEVNET.equals(url.replaceAll("/+$", "")) ? " (set luna.chain.solana.devnet-approved=true)" : " (local validator or approved devnet only)"));
    }

    public record Signed(String signature, String wire, long expiry) {}

    @Override
    public Attempt submit(Intent intent) {
        TransactionInstruction[] instructions;
        try {
            instructions = instructions(intent);
        } catch (RuntimeException invalid) {
            return new Attempt("invalid:" + intent.key(), Status.FAILED);
        }
        var signed = sign(intent, instructions);
        return broadcast(signed);
    }

    public Signed prepare(Intent intent) { return sign(intent, instructions(intent)); }

    private Signed sign(Intent intent, TransactionInstruction[] instructions) {
        Map<?, ?> latest = latestBlockhash();
        Transaction tx = new Transaction();
        for (TransactionInstruction instruction : instructions) {
            tx.addInstruction(instruction);
        }
        tx.setRecentBlockHash(String.valueOf(latest.get("blockhash")));
        if (intent.kind() == Kind.WEAPON_MINT) tx.sign(List.of(authority, assetSigner(intent.key())));
        else tx.sign(authority);
        byte[] serialized = tx.serialize();
        String encoded = Base64.getEncoder().encodeToString(serialized);
        // The fee payer is the first signer, after the one-byte signature count.
        String signature = org.p2p.solanaj.utils.Base58.encode(java.util.Arrays.copyOfRange(serialized, 1, 65));
        return new Signed(signature, encoded, ((Number) latest.get("lastValidBlockHeight")).longValue());
    }

    private Map<?, ?> latestBlockhash() {
        return (Map<?, ?>) ((Map<?, ?>) rpc.call("getLatestBlockhash", List.of(Map.of("commitment", "confirmed")))).get("value");
    }

    public Attempt broadcast(Signed signed) {
        String signature = signed.signature();
        String encoded = signed.wire();
        expiries.put(signature, signed.expiry());
        try {
            rpc.call("sendTransaction", List.of(encoded, Map.of("encoding", "base64", "preflightCommitment", "confirmed")));
            return new Attempt(signature, Status.SUBMITTED);
        } catch (SolanaRpc.RpcError rejected) {
            expiries.remove(signature);
            org.slf4j.LoggerFactory.getLogger(SolanaChainAdapter.class).warn("preflight rejected {}: {}", signature, rejected.getMessage());
            return new Attempt("rejected:" + signature, Status.FAILED);  // preflight failed: nothing was broadcast
        } catch (RuntimeException lost) {
            throw new AmbiguousSubmit(signature, "send reply lost: " + lost.getMessage(), lost);  // may have landed
        }
    }

    public Status status(Signed signed) {
        expiries.put(signed.signature(), signed.expiry());
        return status(signed.signature());
    }

    @Override
    public Status status(String attemptId) {
        if (attemptId.startsWith("invalid:") || attemptId.startsWith("rejected:")) {
            return Status.FAILED;
        }
        Map<?, ?> result = (Map<?, ?>) rpc.call("getSignatureStatuses", List.of(List.of(attemptId), Map.of("searchTransactionHistory", true)));
        Object entry = ((List<?>) result.get("value")).getFirst();
        if (entry instanceof Map<?, ?> status) {
            return switch (String.valueOf(status.get("confirmationStatus"))) {
                case "finalized" -> status.get("err") == null ? Status.FINALIZED : Status.FAILED;
                case "confirmed" -> Status.CONFIRMED;
                default -> Status.SUBMITTED;
            };
        }
        Long expiry = expiries.get(attemptId);
        if (expiry == null) {
            return Status.UNKNOWN;  // not seen and no expiry known (for example after a restart): reconcile
        }
        long height = ((Number) rpc.call("getBlockHeight", List.of(Map.of("commitment", "finalized")))).longValue();
        return height > expiry ? Status.EXPIRED : Status.SUBMITTED;
    }

    @Override
    public long balance(String owner) {
        try {
            Map<?, ?> result = (Map<?, ?>) rpc.call("getTokenAccountBalance",
                    List.of(tokenAccount(new PublicKey(owner)).toBase58(), Map.of("commitment", "finalized")));
            return Long.parseLong(String.valueOf(((Map<?, ?>) result.get("value")).get("amount")));
        } catch (SolanaRpc.RpcError missing) {
            if (String.valueOf(missing.getMessage()).contains("could not find account")) {
                return 0;  // no token account yet
            }
            throw missing;
        }
    }

    @Override
    public String treasury() {
        return authority.getPublicKey().toBase58();
    }

    TransactionInstruction[] instructions(Intent intent) {
        Map<String, Object> p = intent.payload();
        return switch (intent.kind()) {
            case MINT -> {
                PublicKey owner = new PublicKey(String.valueOf(p.get("owner")));
                PublicKey account = tokenAccount(owner);
                yield new TransactionInstruction[] {createTokenAccount(owner, account), token(7, amount(p), null,
                        new AccountMeta(mint, false, true), new AccountMeta(account, false, true), new AccountMeta(authority.getPublicKey(), true, false))};
            }
            case TRANSFER -> {
                PublicKey to = new PublicKey(String.valueOf(p.get("to")));
                PublicKey destination = tokenAccount(to);
                var transfer = token(12, amount(p), (byte) decimals,
                        new AccountMeta(tokenAccount(authority.getPublicKey()), false, true), new AccountMeta(mint, false, false),
                        new AccountMeta(destination, false, true), new AccountMeta(authority.getPublicKey(), true, false));
                yield intent.key().startsWith("market-ld:") ? new TransactionInstruction[] {
                        createTokenAccount(to, destination), transfer, memo(intent.key())}
                        : new TransactionInstruction[] {createTokenAccount(to, destination), transfer};
            }
            case BURN -> new TransactionInstruction[] {token(8, amount(p), null,
                    new AccountMeta(tokenAccount(authority.getPublicKey()), false, true), new AccountMeta(mint, false, true),
                    new AccountMeta(authority.getPublicKey(), true, false))};
            case WEAPON_MINT -> new TransactionInstruction[] {createWeapon(intent)};
            case DEVNET_SOL -> new TransactionInstruction[] {new TransactionInstruction(SYSTEM,
                    List.of(new AccountMeta(authority.getPublicKey(), true, true), new AccountMeta(new PublicKey((String) p.get("to")), false, true)),
                    ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).putInt(2).putLong(amount(p)).array()), memo(intent.key())};
            case ASSET_EXPORT -> new TransactionInstruction[] {assets().exportItem(authority.getPublicKey(), hex(p, "op"), hex(p, "item_key"),
                    new PublicKey(String.valueOf(p.get("wallet"))), String.valueOf(p.get("name")), String.valueOf(p.get("uri")))};
            case ASSET_RELEASE -> new TransactionInstruction[] {assets().releaseItem(authority.getPublicKey(), hex(p, "op"), hex(p, "item_key"),
                    new PublicKey(String.valueOf(p.get("asset"))), new PublicKey(String.valueOf(p.get("wallet"))))};
            case ASSET_REGISTER_LEGACY -> new TransactionInstruction[] {assets().registerLegacy(authority.getPublicKey(), hex(p, "op"),
                    hex(p, "item_key"), new PublicKey(String.valueOf(p.get("asset"))))};
            case FREEZE, THAW -> new TransactionInstruction[] {coreFreeze(new PublicKey(String.valueOf(p.get("asset"))),
                    new PublicKey(String.valueOf(p.get("collection"))), intent.kind() == Kind.FREEZE)};
        };
    }

    private Account assetSigner(String withdrawal) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(authority.getSecretKey(), "HmacSHA256"));
            var seed = mac.doFinal(("LunaDust/Core/v1/" + withdrawal).getBytes(StandardCharsets.UTF_8));
            return new Account(TweetNaclFast.Signature.keyPair_fromSeed(seed).getSecretKey());
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private AssetProgram assets() {
        if (assets == null) throw new IllegalStateException("No assets program is configured (luna.chain.solana.assets-program).");
        return assets;
    }

    private static byte[] hex(Map<String, Object> payload, String field) {
        return java.util.HexFormat.of().parseHex(String.valueOf(payload.get(field)));
    }

    @Override public boolean assetsEnabled() { return assets != null; }

    @Override public List<String> programSignatures(String after) {
        var out = new ArrayList<String>();
        String before = null;
        while (true) {
            var options = new java.util.HashMap<String, Object>(Map.of("commitment", "finalized", "limit", 1000));
            if (after != null) options.put("until", after);
            if (before != null) options.put("before", before);
            var page = (List<?>) rpc.call("getSignaturesForAddress", List.of(assets().id.toBase58(), options));
            for (Object o : page) out.add(String.valueOf(((Map<?, ?>) o).get("signature")));
            if (page.size() < 1000) break;
            before = out.getLast();
        }
        java.util.Collections.reverse(out);  // the RPC answers newest first
        return out;
    }

    @Override public List<Event> programEvents(String signature) {
        var tx = (Map<?, ?>) rpc.call("getTransaction", List.of(signature,
                Map.of("encoding", "json", "commitment", "finalized", "maxSupportedTransactionVersion", 0)));
        // A receipt needs the cluster's own finalized status, not only the RPC honouring the commitment parameter.
        if (tx == null || status(signature) != Status.FINALIZED && ((Map<?, ?>) tx.get("meta")).get("err") == null) return null;
        var meta = (Map<?, ?>) tx.get("meta");
        if (meta == null || meta.get("err") != null) return List.of();
        return assets().events(signature, ((Number) tx.get("slot")).longValue(), (List<?>) meta.get("logMessages"));
    }

    @Override public String canonicalAsset(String itemKeyHex) {
        return assets().asset(java.util.HexFormat.of().parseHex(itemKeyHex)).toBase58();
    }

    @Override public String custody() { return assets().custody().toBase58(); }

    @Override public String unsignedTransaction(String feePayer, List<Instruction> steps) {
        byte[] message = depositMessage(feePayer, (String) latestBlockhash().get("blockhash"), steps, null);
        var wire = new ByteArrayOutputStream();
        wire.write(1);
        wire.writeBytes(new byte[64]);
        wire.writeBytes(message);
        return java.util.Base64.getEncoder().encodeToString(wire.toByteArray());
    }

    @Override public List<Instruction> giftInstructions(String asset, boolean legacy, String holder, String recipient) {
        // Legacy P9 assets have no collection; canonical assets belong to the equipment collection.
        var collection = legacy ? CORE : assets().equipment();
        var holderKey = new PublicKey(holder);
        return List.of(describe(new TransactionInstruction(CORE, List.of(new AccountMeta(new PublicKey(asset), false, true),
                new AccountMeta(collection, false, false), new AccountMeta(holderKey, true, true), new AccountMeta(holderKey, true, false),
                new AccountMeta(new PublicKey(recipient), false, false), new AccountMeta(CORE, false, false), new AccountMeta(CORE, false, false)),
                new byte[] {14, 0})));
    }

    @Override public List<Instruction> returnInstructions(String opIdHex, String itemKeyHex, String asset, String holder, String destCommitmentHex) {
        var h = java.util.HexFormat.of();
        return List.of(describe(assets().returnItem(new PublicKey(holder), h.parseHex(opIdHex), h.parseHex(itemKeyHex), new PublicKey(asset),
                h.parseHex(destCommitmentHex))));
    }

    @Override public String assetAddress(String withdrawal) { return assetSigner(withdrawal).getPublicKeyBase58(); }

    @Override public String assetOwner(String asset) {
        var response = (Map<?, ?>) rpc.call("getAccountInfo", List.of(asset, Map.of("encoding", "base64", "commitment", "finalized")));
        if (response.get("value") == null) return null;
        var info = (Map<?, ?>) response.get("value");
        if (!CORE.toBase58().equals(info.get("owner"))) throw new IllegalStateException("Unexpected Core program");
        byte[] bytes = Base64.getDecoder().decode((String) ((List<?>) info.get("data")).getFirst());
        if (bytes.length < 34 || bytes[0] != 1) throw new IllegalStateException("Invalid Core asset");
        return new PublicKey(Arrays.copyOfRange(bytes, 1, 33)).toBase58();
    }

    @Override public String depositAddress(String asset, String wallet) {
        // An off-curve address under the memo program: no private key or instruction can move the deposited asset.
        return PublicKey.findProgramAddress(List.of("LunaDust/deposit".getBytes(StandardCharsets.UTF_8),
                new PublicKey(asset).toByteArray(), new PublicKey(wallet).toByteArray()), MEMO).getAddress().toBase58();
    }

    private static void word(ByteArrayOutputStream out, int value) {
        out.writeBytes(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array());
    }

    private static void string(ByteArrayOutputStream out, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        word(out, bytes.length);
        out.writeBytes(bytes);
    }

    private TransactionInstruction createWeapon(Intent intent) {
        var p = intent.payload();
        var asset = assetSigner(intent.key()).getPublicKey();
        if (!asset.toBase58().equals(p.get("asset"))) throw new IllegalArgumentException("Asset signer mismatch");
        var bytes = new ByteArrayOutputStream();
        bytes.writeBytes(new byte[]{20, 0}); // CreateV2, AccountState
        string(bytes, (String) p.get("template"));
        String metadata = (String) p.get("metadata");
        if (metadata == null || !metadata.matches("[a-z0-9_]+")) throw new IllegalArgumentException("Invalid weapon metadata");
        string(bytes, "https://raw.githubusercontent.com/TronkIshere/Luna-Dust/master/docs/chain/weapons/" + metadata + ".json");
        bytes.write(1);
        word(bytes, 1);
        bytes.write(6); // Attributes
        var attributes = new TreeMap<String, String>();
        ((Map<?, ?>) p.get("attributes")).forEach((k,v) -> attributes.put((String) k, (String) v));
        word(bytes, attributes.size());
        attributes.forEach((k,v) -> { string(bytes,k); string(bytes,v); });
        bytes.writeBytes(new byte[]{0,0});
        return new TransactionInstruction(CORE, List.of(new AccountMeta(asset,true,true), new AccountMeta(CORE,false,false),
                new AccountMeta(CORE,false,false), new AccountMeta(authority.getPublicKey(),true,true),
                new AccountMeta(new PublicKey((String) p.get("owner")),false,false), new AccountMeta(authority.getPublicKey(),false,false),
                new AccountMeta(SYSTEM,false,false), new AccountMeta(CORE,false,false)), bytes.toByteArray());
    }

    private static final PublicKey MEMO = new PublicKey("MemoSq4gqABAXKb96qnH8TysNcWxMyWCqXgDLGmfcHr");

    private static TransactionInstruction memo(String tag) {
        return new TransactionInstruction(MEMO,List.of(),tag.getBytes(StandardCharsets.UTF_8));
    }

    private static TransactionInstruction coreTransfer(String asset, String from, String to, String payer) {
        return new TransactionInstruction(CORE, List.of(new AccountMeta(new PublicKey(asset), false, true),
                new AccountMeta(CORE,false,false), new AccountMeta(new PublicKey(payer),true,true),
                new AccountMeta(new PublicKey(from),true,false), new AccountMeta(new PublicKey(to),false,false),
                new AccountMeta(CORE,false,false),new AccountMeta(CORE,false,false)), new byte[]{14,0});
    }

    private static Instruction describe(TransactionInstruction ix) {
        return new Instruction(ix.getProgramId().toBase58(), ix.getKeys().stream()
                .map(k -> new Address(k.getPublicKey().toBase58(), k.isSigner(), k.isWritable())).toList(), Base58.encode(ix.getData()));
    }

    @Override public List<Instruction> depositInstructions(String asset, String wallet) {
        return List.of(describe(coreTransfer(asset, wallet, depositAddress(asset, wallet), wallet)));
    }

    private TransactionInstruction burn(PublicKey buyer, long amount) {
        return token(8, amount, null, new AccountMeta(tokenAccount(buyer),false,true),
                new AccountMeta(mint,false,true),new AccountMeta(buyer,true,false));
    }

    @Override public List<Instruction> conversionInstructions(String wallet, long tld) {
        if (tld <= 0) throw new IllegalArgumentException("Positive conversion amount required");
        return List.of(describe(burn(new PublicKey(wallet),tld)),describe(memo("LunaDust/devnet-convert/v1/" + treasury())));
    }

    @Override public void verifyMarketMint() {
        var result = (Map<?, ?>) rpc.call("getAccountInfo", List.of(mint.toBase58(), Map.of("encoding", "base64", "commitment", "finalized")));
        if (!(result.get("value") instanceof Map<?, ?> account) || !tokenProgram.toBase58().equals(account.get("owner"))) {
            throw new IllegalStateException("The configured market mint is unavailable.");
        }
        byte[] data = Base64.getDecoder().decode((String) ((List<?>) account.get("data")).getFirst());
        if (decimals != 6 || data.length != 82 || data[44] != 6 || data[45] != 1) {
            throw new IllegalStateException("The market requires an initialized six-decimal test mint without extensions.");
        }
    }

    @Override public List<Instruction> marketDeposit(String wallet, long amount, String intent) {
        var owner = new PublicKey(wallet);
        var custodian = authority.getPublicKey();
        if (amount <= 0 || owner.equals(custodian)) throw new IllegalArgumentException("Invalid market deposit");
        var transfer = token(12, amount, (byte) decimals, new AccountMeta(tokenAccount(owner), false, true),
                new AccountMeta(mint, false, false), new AccountMeta(tokenAccount(custodian), false, true),
                new AccountMeta(owner, true, false));
        return List.of(describe(createTokenAccount(owner, custodian, tokenAccount(custodian))),
                describe(transfer), describe(memo(intent)));
    }

    @Override public DepositTransaction prepareMarketDeposit(String wallet, long amount, String intent) {
        String blockhash = (String) latestBlockhash().get("blockhash");
        byte[] message = depositMessage(wallet, blockhash, marketDeposit(wallet, amount, intent), null);
        byte[] wire = ByteBuffer.allocate(65 + message.length).put((byte) 1).position(65).put(message).array();
        return new DepositTransaction(blockhash, Base64.getEncoder().encodeToString(wire));
    }

    @Override public String marketDepositSignature(String wallet, long amount, String intent, String blockhash, String transaction) {
        return marketDepositSignature(wallet, amount, intent, blockhash, Base64.getDecoder().decode(transaction));
    }

    private String marketDepositSignature(String wallet, long amount, String intent, String blockhash, byte[] wire) {
        if (wire.length <= 65 || wire[0] != 1) throw new IllegalArgumentException("Expected one transaction signature.");
        byte[] message = Arrays.copyOfRange(wire, 65, wire.length);
        var steps = marketDeposit(wallet, amount, intent);
        var instructions = marketPriorityInstructions(message, steps.size());
        instructions.addAll(steps);
        if (!Arrays.equals(message, depositMessage(wallet, blockhash, instructions, message))) {
            throw new IllegalArgumentException("Signed transaction does not match the deposit.");
        }
        byte[] signature = Arrays.copyOfRange(wire, 1, 65);
        if (!new TweetNaclFast.Signature(Base58.decode(wallet), null).detached_verify(message, signature)) {
            throw new IllegalArgumentException("Invalid wallet signature.");
        }
        return Base58.encode(signature);
    }

    @Override public boolean marketDepositFinalized(String signature, String wallet, long amount, String intent) {
        var result = (Map<?, ?>) rpc.call("getTransaction", List.of(signature, Map.of("encoding", "base64", "commitment", "finalized")));
        if (result == null || !(result.get("meta") instanceof Map<?, ?> meta) || meta.get("err") != null
                || !(result.get("transaction") instanceof List<?> tx) || tx.isEmpty() || !(tx.getFirst() instanceof String encoded)) {
            return false;
        }
        try {
            byte[] wire = Base64.getDecoder().decode(encoded);
            if (wire.length <= 65 || wire[0] != 1) return false;
            byte[] message = Arrays.copyOfRange(wire, 65, wire.length);
            int offset = marketBlockhashOffset(message);
            String blockhash = Base58.encode(Arrays.copyOfRange(message, offset, offset + 32));
            return signature.equals(marketDepositSignature(wallet, amount, intent, blockhash, wire));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    @Override public void broadcastMarketDeposit(String transaction, String signature) {
        // Retries submit identical bytes. A preflight rejection can also follow an earlier successful submission.
        try {
            rpc.call("sendTransaction", List.of(transaction, Map.of("encoding", "base64", "preflightCommitment", "confirmed")));
        } catch (SolanaRpc.RpcError rejected) {
            var observed = status(signature);
            if (observed != Status.CONFIRMED && observed != Status.FINALIZED) {
                throw new IllegalStateException("Devnet has not accepted this signed transaction.", rejected);
            }
        }
    }

    private static int marketBlockhashOffset(byte[] message) {
        // The market uses a legacy message with one signer and a single-byte account count.
        if (message.length < 4 || message[0] != 1 || message[3] <= 0) {
            throw new IllegalArgumentException("Expected a legacy market transaction.");
        }
        int offset = 4 + 32 * message[3];
        if (message.length <= offset + 32) throw new IllegalArgumentException("Missing transaction instructions.");
        return offset;
    }

    private static ArrayList<Instruction> marketPriorityInstructions(byte[] message, int depositInstructions) {
        int offset = marketBlockhashOffset(message) + 32;
        int optionalCount = Byte.toUnsignedInt(message[offset++]) - depositInstructions;
        if (optionalCount < 0 || optionalCount > 2) throw new IllegalArgumentException("Unexpected instruction count.");
        var instructions = new ArrayList<Instruction>();
        Long unitPrice = null;
        Integer unitLimit = null;
        for (int i = 0; i < optionalCount; i++) {
            if (message.length - offset < 3) throw new IllegalArgumentException("Missing priority instruction.");
            int program = Byte.toUnsignedInt(message[offset++]);
            int accounts = Byte.toUnsignedInt(message[offset++]);
            int size = Byte.toUnsignedInt(message[offset++]);
            int programOffset = 4 + 32 * program;
            byte[] budgetKey = COMPUTE_BUDGET.toByteArray();
            if (program >= message[3] || !Arrays.equals(message, programOffset, programOffset + 32, budgetKey, 0, 32)
                    || accounts != 0 || (size != 5 && size != 9) || message.length - offset < size) {
                throw new IllegalArgumentException("Unexpected market priority instruction.");
            }
            byte[] data = Arrays.copyOfRange(message, offset, offset + size);
            offset += size;
            if (data[0] == 2 && size == 5 && unitLimit == null) {
                unitLimit = ByteBuffer.wrap(data, 1, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
                if (unitLimit <= 0 || unitLimit > MAX_MARKET_COMPUTE_UNITS) throw new IllegalArgumentException("Invalid compute limit.");
            } else if (data[0] == 3 && size == 9 && unitPrice == null) {
                unitPrice = ByteBuffer.wrap(data, 1, 8).order(ByteOrder.LITTLE_ENDIAN).getLong();
                if (unitPrice < 0) throw new IllegalArgumentException("Invalid compute price.");
            } else {
                throw new IllegalArgumentException("Unexpected compute instruction or duplicate.");
            }
            instructions.add(new Instruction(COMPUTE_BUDGET.toBase58(), List.of(), Base58.encode(data)));
        }
        int cappedUnits = unitLimit == null ? MAX_MARKET_COMPUTE_UNITS : unitLimit;
        if (unitPrice != null && unitPrice > MAX_MARKET_PRIORITY_FEE_MICROLAMPORTS / cappedUnits) {
            throw new IllegalArgumentException("Market priority fee exceeds the test limit.");
        }
        return instructions;
    }

    private static byte[] depositMessage(String wallet, String blockhash, List<Instruction> steps, byte[] signedMessage) {
        byte[] hash = Base58.decode(blockhash);
        if (hash.length != 32) throw new IllegalArgumentException("Invalid recent blockhash.");
        // A legacy transaction with one writable signer. Order the fee payer first, then writable and readonly accounts.
        var accounts = new LinkedHashMap<String, Boolean>();
        accounts.put(wallet, true);
        for (var step : steps) {
            for (var account : step.accounts()) accounts.merge(account.address(), account.writable(), Boolean::logicalOr);
            accounts.putIfAbsent(step.program(), false);
        }
        int readonly = (int) accounts.values().stream().filter(writable -> !writable).count();
        byte[] keyCount = ShortvecEncoding.encodeLength(accounts.size());
        List<String> keys;
        if (signedMessage == null) {
            keys = new ArrayList<>(accounts.keySet());
            keys.sort(java.util.Comparator.comparing(key -> !accounts.get(key)));
        } else {
            // Phantom can recompile the same legacy instructions with a different order within each privilege group.
            int offset = 3 + keyCount.length;
            if (signedMessage.length < offset + accounts.size() * 32) throw new IllegalArgumentException("Missing transaction accounts.");
            var ordered = new java.util.LinkedHashSet<String>();
            for (int i = 0; i < accounts.size(); i++) {
                String key = Base58.encode(Arrays.copyOfRange(signedMessage, offset, offset + 32));
                offset += 32;
                if (!Boolean.valueOf(i < accounts.size() - readonly).equals(accounts.get(key))
                        || (i == 0 && !wallet.equals(key)) || !ordered.add(key)) {
                    throw new IllegalArgumentException("Unexpected transaction account or privilege.");
                }
            }
            keys = List.copyOf(ordered);
        }
        var message = new ByteArrayOutputStream();
        message.writeBytes(new byte[]{1, 0, (byte) readonly});
        message.writeBytes(keyCount);
        keys.forEach(key -> message.writeBytes(Base58.decode(key)));
        message.writeBytes(hash);
        message.writeBytes(ShortvecEncoding.encodeLength(steps.size()));
        for (var step : steps) {
            message.write(keys.indexOf(step.program()));
            message.writeBytes(ShortvecEncoding.encodeLength(step.accounts().size()));
            step.accounts().forEach(account -> message.write(keys.indexOf(account.address())));
            byte[] data = Base58.decode(step.data());
            message.writeBytes(ShortvecEncoding.encodeLength(data.length));
            message.writeBytes(data);
        }
        return message.toByteArray();
    }

    @Override public List<Instruction> saleInstructions(Sale sale) {
        var buyer = new PublicKey(sale.buyer());
        var instructions = new ArrayList<TransactionInstruction>();
        var payments = new java.util.LinkedHashMap<String,Long>();
        payments.merge(sale.seller(),sale.proceeds(),Long::sum);
        payments.merge(sale.artist(),sale.royalty(),Long::sum);
        payments.merge(treasury(),sale.fee(),Long::sum);
        payments.forEach((wallet, payment) -> {
            PublicKey owner = new PublicKey(wallet);
            PublicKey destination = tokenAccount(owner);
            instructions.add(createTokenAccount(buyer,owner,destination));
            instructions.add(token(12,payment,(byte) decimals, new AccountMeta(tokenAccount(buyer),false,true),
                    new AccountMeta(mint,false,false), new AccountMeta(destination,false,true),new AccountMeta(buyer,true,false)));
        });
        instructions.add(burn(buyer,sale.burned()));
        instructions.add(coreTransfer(sale.asset(),sale.seller(),sale.buyer(),sale.buyer()));
        instructions.add(memo("LunaDust/listing/" + sale.listing()));
        return instructions.stream().map(SolanaChainAdapter::describe).toList();
    }

    @Override public boolean finalized(String signature, List<Instruction> expected) {
        var result = (Map<?, ?>) rpc.call("getTransaction",List.of(signature,Map.of("encoding","json","commitment","finalized")));
        if (result == null || !(result.get("meta") instanceof Map<?,?> meta) || meta.get("err") != null) return false;
        var transaction = (Map<?,?>) result.get("transaction");
        var message = (Map<?,?>) transaction.get("message");
        var keys = (List<?>) message.get("accountKeys");
        var instructions = (List<?>) message.get("instructions");
        int signers = ((Number) ((Map<?,?>) message.get("header")).get("numRequiredSignatures")).intValue();
        if (instructions.size() != expected.size()) return false;
        for (int i = 0; i < expected.size(); i++) {
            var actual = (Map<?,?>) instructions.get(i);
            var want = expected.get(i);
            var accounts = (List<?>) actual.get("accounts");
            if (!want.program().equals(keys.get(((Number) actual.get("programIdIndex")).intValue()))
                    || !want.data().equals(actual.get("data")) || accounts.size() != want.accounts().size()) return false;
            for (int j = 0; j < accounts.size(); j++) {
                int index = ((Number) accounts.get(j)).intValue();
                var key = want.accounts().get(j);
                if (!key.address().equals(keys.get(index)) || key.signer() && index >= signers) return false;
            }
        }
        return true;
    }

    private static long amount(Map<String, Object> payload) {
        long amount = ((Number) payload.get("amount")).longValue();
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        return amount;
    }

    /** The owner's associated token account for the tLD mint under the configured token program. */
    PublicKey tokenAccount(PublicKey owner) {
        return PublicKey.findProgramAddress(List.of(owner.toByteArray(), tokenProgram.toByteArray(), mint.toByteArray()), ATA).getAddress();
    }

    private TransactionInstruction createTokenAccount(PublicKey owner, PublicKey account) {
        return createTokenAccount(authority.getPublicKey(), owner, account);
    }

    private TransactionInstruction createTokenAccount(PublicKey payer, PublicKey owner, PublicKey account) {
        return new TransactionInstruction(ATA, List.of(new AccountMeta(payer, true, true),
                new AccountMeta(account, false, true), new AccountMeta(owner, false, false), new AccountMeta(mint, false, false),
                new AccountMeta(SYSTEM, false, false), new AccountMeta(tokenProgram, false, false)), new byte[] {1});  // idempotent
    }

    private TransactionInstruction token(int instruction, long amount, Byte decimalsOrNull, AccountMeta... accounts) {
        ByteBuffer data = ByteBuffer.allocate(decimalsOrNull == null ? 9 : 10).order(ByteOrder.LITTLE_ENDIAN);
        data.put((byte) instruction).putLong(amount);
        if (decimalsOrNull != null) {
            data.put(decimalsOrNull);
        }
        return new TransactionInstruction(tokenProgram, List.of(accounts), data.array());
    }

    /** Core UpdatePluginV1 (6) with PermanentFreezeDelegate { frozen } (E-17 encoding). */
    private TransactionInstruction coreFreeze(PublicKey asset, PublicKey collection, boolean frozen) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.writeBytes(new byte[] {6, 5, (byte) (frozen ? 1 : 0)});
        return new TransactionInstruction(CORE, List.of(new AccountMeta(asset, false, true), new AccountMeta(collection, false, true),
                new AccountMeta(authority.getPublicKey(), true, true), new AccountMeta(authority.getPublicKey(), true, false),
                new AccountMeta(SYSTEM, false, false), new AccountMeta(CORE, false, false)), data.toByteArray());
    }

    /** Chain readiness for health (OPS-01): {@code healthy}, {@code degraded} (no endpoint reachable) or {@code mismatch}. */
    public Map<String, Object> network() {
        var endpoints = rpc.probe();
        String expected = rpc.expectedGenesis();
        boolean mismatch = expected != null && endpoints.values().stream().anyMatch(h -> h != null && !expected.equals(h));
        boolean reachable = endpoints.values().stream().anyMatch(java.util.Objects::nonNull);
        var details = new java.util.LinkedHashMap<String, Object>();
        details.put("endpoints", endpoints.keySet());
        details.put("reachable", endpoints.values().stream().filter(java.util.Objects::nonNull).count());
        details.put("mint", mint.toBase58());
        if (!assetsProgram.isBlank()) details.put("assets_program", assetsProgram);
        if (!mismatch && reachable) {
            try {
                if (!assetsProgram.isBlank() && !Boolean.TRUE.equals(accountField(assetsProgram, "executable"))) {
                    details.put("problem", "assets program not deployed");
                    mismatch = true;
                }
                if (!tokenProgram.toBase58().equals(accountField(mint.toBase58(), "owner"))) {
                    details.put("problem", "mint not found under the token program");
                    mismatch = true;
                }
            } catch (RuntimeException unavailable) {
                reachable = false;
            }
        }
        details.put("state", mismatch ? "mismatch" : reachable ? "healthy" : "degraded");
        return details;
    }

    private Object accountField(String address, String field) {
        var response = (Map<?, ?>) rpc.call("getAccountInfo", List.of(address, Map.of("encoding", "base64", "commitment", "confirmed")));
        return response.get("value") instanceof Map<?, ?> value ? value.get(field) : null;
    }
}
