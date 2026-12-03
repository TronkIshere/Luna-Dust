package lunadust.server.chain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.trade.ItemLocks;
import lunadust.server.trade.TradeCatalogue;
import lunadust.server.wallet.Wallets;
import lunadust.server.web.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * P14 ADAPTER-01 (#446): game side of canonical Core custody (ADR-13). An operation is persisted before any lock or
 * chain intent; gameplay state changes only when a finalized receipt from the program matches the operation exactly.
 * Receipts are keyed by (signature, event index) and indexed from a durable cursor, so missed or duplicate
 * notifications and restarts converge to the same state. Wallet-free play never calls this class.
 */
@Service
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
public class AssetCustody {
    private static final Logger log = LoggerFactory.getLogger(AssetCustody.class);
    private static final HexFormat HEX = HexFormat.of();
    static final String CURSOR = "luna_assets";
    /** Devnet base fee for one signature; the custody instructions request no priority fee. */
    static final long SIGNATURE_FEE = 5_000;
    private static final java.util.regex.Pattern ADDRESS = java.util.regex.Pattern.compile("[1-9A-HJ-NP-Za-km-z]{32,44}");

    private final JdbcClient db;
    private final TransactionTemplate tx;
    private final SequencedCommands commands;
    private final Expeditions expeditions;
    private final ItemLocks locks;
    private final TradeCatalogue catalogue;
    private final Wallets wallets;
    private final ChainOutbox outbox;
    private final AssetChain chain;
    private final HealthIndicator network;

    public AssetCustody(JdbcClient db, TransactionTemplate tx, SequencedCommands commands, Expeditions expeditions, ItemLocks locks,
                        TradeCatalogue catalogue, Wallets wallets, ChainOutbox outbox, AssetChain chain,
                        @Qualifier("chain") HealthIndicator network) {
        this.network = network;
        this.db = db;
        this.tx = tx;
        this.commands = commands;
        this.expeditions = expeditions;
        this.locks = locks;
        this.catalogue = catalogue;
        this.wallets = wallets;
        this.outbox = outbox;
        this.chain = chain;
    }

    static String itemKey(String itemId) { return HEX.formatHex(sha256("luna:item:" + itemId)); }

    static String destCommitment(long account, UUID op) { return HEX.formatHex(sha256("luna:dest:" + account + ":" + op)); }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String opHex(UUID id) {
        return HEX.formatHex(java.nio.ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array());
    }

    private static UUID opId(String hex) {
        var b = java.nio.ByteBuffer.wrap(HEX.parseHex(hex));
        return new UUID(b.getLong(), b.getLong());
    }

    /** Export an eligible item to the linked wallet: first export mints the canonical asset, later ones release it from custody. */
    public Map<String, Object> export(long account, String requestKey, String itemId) {
        requireReady(requestKey, itemId);
        return commands.withLockedAccount("expedition", account, seq -> {
            var previous = previous(account, requestKey, "export", itemId);
            if (previous != null) return previous;
            requireReconciled();
            String wallet = wallet(account);
            var item = expeditions.detachedCompany(account, seq).tradeCompany(account).inventory().gear().get(itemId);
            var spec = item == null ? null : catalogue.weapon(item.template());
            if (spec == null) throw conflict("ineligible_item");
            var row = db.sql("SELECT state,asset,holder FROM chain_assets WHERE item_id=? FOR UPDATE").param(itemId)
                    .query((rs, n) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).optional();
            if (row.isPresent() && !row.get()[0].equals("in_game")) throw conflict("item_in_transition");
            // No holder while in game: a cancelled first export (#472), the asset was never minted.
            var known = row.filter(r -> r[2] != null).map(r -> r[0]);
            String recorded = known.isEmpty() ? null : row.get()[1];
            var id = UUID.randomUUID();
            locks.lock(account, itemId, id.toString());
            String key = itemKey(itemId);
            String asset = recorded != null ? recorded : chain.canonicalAsset(key);
            if (row.isEmpty()) {
                db.sql("INSERT INTO chain_assets (item_id,item_key,asset,locked_by,lock_id,state) VALUES (?,?,?,?,?,'exporting')")
                        .params(itemId, key, asset, account, id.toString()).update();
            } else {
                db.sql("UPDATE chain_assets SET locked_by=?, lock_id=?, state='exporting', updated_at=now() WHERE item_id=?")
                        .params(account, id.toString(), itemId).update();
            }
            db.sql("INSERT INTO asset_operations (id,account_id,request_key,kind,item_id,wallet) VALUES (?,?,?,'export',?,?)")
                    .params(id, account, requestKey, itemId, wallet).update();
            var payload = new LinkedHashMap<String, Object>(Map.of("op", opHex(id), "item_key", key, "wallet", wallet, "asset", asset));
            if (known.isEmpty()) {
                String metadata = ((String) spec.get("id")).substring("canto1:".length());
                if (metadata.length() > 32) throw conflict("ineligible_item"); // program limit MAX_NAME
                payload.put("name", metadata);
                payload.put("uri", "https://raw.githubusercontent.com/TronkIshere/Luna-Dust/master/docs/chain/weapons/" + metadata + ".json");
            }
            outbox.enqueue("asset:" + id, known.isEmpty() ? BlockchainPort.Kind.ASSET_EXPORT : BlockchainPort.Kind.ASSET_RELEASE, payload);
            log.info("asset operation {} export item {} queued", id, itemId);
            return status(id);
        });
    }

    /**
     * #472: gives an export back to the game when its transaction failed or expired and the chain shows it never took
     * effect (first export: no asset; release: still in program custody). Without this a payload the program always
     * rejects would keep the item locked forever. {@code account} null is the operator path.
     */
    public Map<String, Object> cancel(Long account, UUID id) {
        long owner = db.sql("SELECT account_id FROM asset_operations WHERE id=?").param(id).query(Long.class).optional()
                .filter(a -> account == null || a.equals(account))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "unknown_operation", "Unknown operation."));
        return commands.withLockedAccount("expedition", owner, seq -> {
            var op = op(id);
            var intent = db.sql("SELECT kind,status FROM chain_outbox WHERE intent_key=?").param("asset:" + id)
                    .query((rs, n) -> new String[] {rs.getString(1), rs.getString(2)}).optional().orElse(null);
            boolean received = db.sql("SELECT count(*) FROM chain_receipts WHERE op_id=?").param(id).query(Long.class).single() > 0;
            if (!"export".equals(op.kind()) || !"pending".equals(op.status()) || intent == null
                    || !List.of("failed", "expired").contains(intent[1]) || received) throw conflict("not_cancellable");
            var a = asset(op.item());
            boolean first = "asset_export".equals(intent[0]);
            String onChain = chain.assetOwner(a[1]);
            if (first ? onChain != null : !chain.custody().equals(onChain)) throw conflict("chain_state_unexpected");
            if (first) {
                // The row stays (operations reference it); no holder marks "never minted" for the next export.
                db.sql("UPDATE chain_assets SET state='in_game', holder=NULL, locked_by=?, lock_id=NULL, updated_at=now() WHERE item_id=?")
                        .params(op.account(), op.item()).update();
            } else {
                db.sql("UPDATE chain_assets SET state='in_game', holder=?, locked_by=?, lock_id=NULL, updated_at=now() WHERE item_id=?")
                        .params(chain.custody(), op.account(), op.item()).update();
            }
            locks.unlock(op.account(), op.item(), id.toString());
            db.sql("UPDATE asset_operations SET status='abandoned', detail=?, updated_at=now() WHERE id=?")
                    .params("cancelled after " + intent[1], id).update();
            log.info("asset operation {} export of {} cancelled after {}", id, op.item(), intent[1]);
            return status(id);
        });
    }

    /** Unsigned `return_item` for the holder's wallet; the item comes back to this account when the receipt finalizes. */
    public Map<String, Object> prepareReturn(long account, String requestKey, String itemId) {
        requireReady(requestKey, itemId);
        String wallet = wallet(account);
        return tx.execute(status -> {
            var previous = previous(account, requestKey, "return", itemId);
            if (previous == null) {
                requireReconciled();
                var row = db.sql("SELECT item_key,asset,state FROM chain_assets WHERE item_id=? FOR UPDATE").param(itemId)
                        .query((rs, n) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).optional()
                        .orElseThrow(() -> conflict("unknown_item"));
                if (!"at_wallet".equals(row[2]) || !wallet.equals(chain.assetOwner(row[1]))) throw conflict("wallet_not_holder");
                var id = UUID.randomUUID();
                db.sql("INSERT INTO asset_operations (id,account_id,request_key,kind,item_id,wallet,dest_commitment) VALUES (?,?,?,'return',?,?,?)")
                        .params(id, account, requestKey, itemId, wallet, destCommitment(account, id)).update();
                log.info("asset operation {} return item {} prepared", id, itemId);
                previous = status(id);
            }
            var id = (UUID) previous.get("operation");
            var op = db.sql("SELECT a.item_key,o.dest_commitment,a.asset FROM asset_operations o JOIN chain_assets a USING (item_id) WHERE o.id=?")
                    .param(id).query((rs, n) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).single();
            var out = new LinkedHashMap<>(previous);
            var steps = chain.returnInstructions(opHex(id), op[0], op[2], wallet, op[1]);
            out.put("instructions", steps);
            out.put("transaction", unsigned(wallet, steps));
            out.put("fee", Map.of("payer", "wallet", "lamports", SIGNATURE_FEE));
            return out;
        });
    }

    /** The caller's custody items: exported by or returned to this account, or held by its linked wallet. */
    public List<Map<String, Object>> items(long account) {
        String wallet = wallets.active(account).orElse("");
        var rows = db.sql("""
                SELECT c.item_id,c.asset,c.state,c.holder,c.legacy,
                       (SELECT o.id FROM asset_operations o WHERE o.item_id=c.item_id AND o.account_id=? ORDER BY o.created_at DESC LIMIT 1) AS op
                FROM chain_assets c WHERE c.locked_by=? OR c.holder=? ORDER BY c.updated_at DESC""")
                .params(account, account, wallet).query().listOfRows();
        var out = new java.util.ArrayList<Map<String, Object>>();
        for (var r : rows) {
            var item = new LinkedHashMap<String, Object>();
            item.put("item", r.get("item_id"));
            item.put("asset", r.get("asset"));
            item.put("state", r.get("state"));
            item.put("legacy", r.get("legacy"));
            item.put("held_by_you", wallet.equals(r.get("holder")));
            if (r.get("op") != null) {
                item.put("operation", r.get("op"));
                item.put("operation_state", status((UUID) r.get("op")).get("state"));
            }
            // Receipt view: every operation on this item with its wallet and transaction (A/B ownership evidence).
            item.put("history", db.sql("""
                    SELECT id AS operation,kind,status,wallet,signature FROM asset_operations WHERE item_id=? ORDER BY created_at""")
                    .param(r.get("item_id")).query().listOfRows());
            out.add(item);
        }
        return out;
    }

    /**
     * Unsigned Core transfer for a wallet gift. Nothing is persisted: a gift has no game effect; the recipient returns the
     * item to their own account later. {@code recipient_linked} confirms the address belongs to a Luna Dust account
     * without naming it.
     */
    public Map<String, Object> gift(long account, String itemId, String recipient) {
        if (!chain.assetsEnabled()) throw conflict("custody_disabled");
        if (recipient == null || !ADDRESS.matcher(recipient).matches()) throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_recipient", "Invalid Solana address.");
        String wallet = wallet(account);
        if (wallet.equals(recipient)) throw conflict("gift_to_self");
        var row = db.sql("SELECT asset,state,legacy FROM chain_assets WHERE item_id=?").param(itemId)
                .query((rs, n) -> new Object[] {rs.getString(1), rs.getString(2), rs.getBoolean(3)}).optional().orElseThrow(() -> conflict("unknown_item"));
        if (!"at_wallet".equals(row[1]) || !wallet.equals(chain.assetOwner((String) row[0]))) throw conflict("wallet_not_holder");
        var steps = chain.giftInstructions((String) row[0], (Boolean) row[2], wallet, recipient);
        var out = new LinkedHashMap<String, Object>();
        out.put("item", itemId);
        out.put("asset", row[0]);
        out.put("recipient", recipient);
        out.put("recipient_linked", db.sql("SELECT count(*) FROM wallet_links WHERE address=?").param(recipient).query(Long.class).single() > 0);
        out.put("instructions", steps);
        out.put("transaction", unsigned(wallet, steps));
        out.put("fee", Map.of("payer", "wallet", "lamports", SIGNATURE_FEE));
        return out;
    }

    private String unsigned(String wallet, List<WeaponChain.Instruction> steps) {
        try {
            return chain.unsignedTransaction(wallet, steps);
        } catch (RuntimeException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "chain_unavailable", true, "Solana RPC is unavailable; retry the same request.", Map.of());
        }
    }

    private Map<String, Object> previous(long account, String requestKey, String kind, String itemId) {
        var row = db.sql("SELECT id,kind,item_id FROM asset_operations WHERE account_id=? AND request_key=?").params(account, requestKey)
                .query((rs, n) -> new Object[] {rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3)}).optional();
        if (row.isEmpty()) return null;
        if (!kind.equals(row.get()[1]) || !itemId.equals(row.get()[2])) throw conflict("idempotency_key_reused");
        UUID id = (UUID) row.get()[0];
        // A retried export whose transaction expired or failed is resent under the same operation identity.
        db.sql("""
                UPDATE chain_outbox SET status='created',attempt_id=NULL,signed_wire=NULL,last_valid_height=NULL,last_error=NULL,updated_at=now()
                WHERE intent_key=? AND status IN ('failed','expired')
                AND EXISTS (SELECT 1 FROM asset_operations WHERE id=? AND status='pending')""").params("asset:" + id, id).update();
        return status(id);
    }

    /** Status of the caller's own operation; another account's operation is reported as unknown. */
    public Map<String, Object> status(long account, UUID id) {
        boolean own = db.sql("SELECT count(*) FROM asset_operations WHERE id=? AND account_id=?").params(id, account).query(Long.class).single() > 0;
        if (!own) throw new ApiException(HttpStatus.NOT_FOUND, "unknown_operation", "Unknown operation.");
        return status(id);
    }

    /**
     * Player-visible status. {@code state}: {@code submitted} (queued or sent, outcome unknown), {@code incomplete} (the
     * transaction expired or failed; retry with the same request key), {@code finalized_not_applied} (receipt recorded,
     * game change waiting), {@code applied}, {@code quarantine}. {@code network} reports RPC degradation separately.
     */
    public Map<String, Object> status(UUID id) {
        var op = db.sql("""
                SELECT o.kind,o.item_id,o.status,o.signature,o.detail,c.attempt_id,c.status
                FROM asset_operations o LEFT JOIN chain_outbox c ON c.intent_key='asset:'||o.id::text WHERE o.id=?""")
                .param(id).query((rs, n) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7)}).optional().orElseThrow(() -> conflict("unknown_operation"));
        boolean received = db.sql("SELECT count(*) FROM chain_receipts WHERE op_id=? AND outcome IS NULL").param(id).query(Long.class).single() > 0;
        String state = switch (op[2]) {
            case "applied" -> "applied";
            case "quarantine" -> "quarantine";
            case "abandoned" -> "cancelled";
            default -> received ? "finalized_not_applied"
                    : op[6] != null && List.of("failed", "expired").contains(op[6]) ? "incomplete" : "submitted";
        };
        var out = new LinkedHashMap<String, Object>();
        out.put("operation", id);
        out.put("kind", op[0]);
        out.put("item", op[1]);
        out.put("state", state);
        if (op[3] != null) out.put("signature", op[3]);
        if (op[4] != null) out.put("detail", op[4]);
        out.put("network", networkState());
        return out;
    }

    /** Index new finalized program transactions from the cursor, then apply recorded receipts. RPC errors stay here. */
    @Scheduled(initialDelayString = "${luna.chain.initial-delay-ms:5000}", fixedDelayString = "${luna.chain.index-ms:5000}")
    public void index() {
        if (!chain.assetsEnabled()) return;
        try {
            String cursor = db.sql("SELECT signature FROM chain_cursors WHERE name=?").param(CURSOR).query(String.class).optional().orElse(null);
            for (String signature : chain.programSignatures(cursor)) {
                var events = chain.programEvents(signature);
                if (events == null) break; // not finalized yet: keep order, retry next tick
                tx.executeWithoutResult(s -> {
                    long slot = events.isEmpty() ? 0 : events.getFirst().slot();
                    for (var e : events) {
                        String op = e.fields().get("op_id");
                        db.sql("""
                                INSERT INTO chain_receipts (signature,event_index,slot,name,op_id,payload) VALUES (?,?,?,?,?,?::jsonb)
                                ON CONFLICT DO NOTHING""")
                                .params(e.signature(), e.index(), e.slot(), e.name(), op == null ? null : opId(op),
                                        lunadust.content.ContentJson.write(e.fields())).update();
                    }
                    db.sql("""
                            INSERT INTO chain_cursors (name,signature,slot) VALUES (?,?,?)
                            ON CONFLICT (name) DO UPDATE SET signature=excluded.signature, slot=greatest(chain_cursors.slot,excluded.slot), updated_at=now()""")
                            .params(CURSOR, signature, slot).update();
                });
            }
        } catch (RuntimeException e) {
            log.warn("asset indexing paused: {}", e.getMessage());
        }
        apply();
    }

    /** Separate and slower than indexing: PERF-01 traced RPC rate limiting to running this batch on every index tick. */
    @Scheduled(initialDelayString = "${luna.chain.initial-delay-ms:5000}", fixedDelayString = "${luna.chain.holder-refresh-ms:30000}")
    public void refreshHolders() {
        if (chain.assetsEnabled()) refreshHolders(20);
    }

    /**
     * Wallet gifts emit no event: the holder of assets at wallets is re-read from chain, least recently checked first.
     * shortcut: a fixed batch per tick, fine for the pilot's few hundred assets; use an owner index (DAS) beyond that.
     */
    void refreshHolders(int batch) {
        try {
            for (var row : db.sql("SELECT item_id,asset FROM chain_assets WHERE state='at_wallet' ORDER BY updated_at LIMIT ?").param(batch)
                    .query((rs, n) -> new String[] {rs.getString(1), rs.getString(2)}).list()) {
                String owner = chain.assetOwner(row[1]);
                db.sql("UPDATE chain_assets SET holder=coalesce(?,holder), updated_at=now() WHERE item_id=? AND state='at_wallet'")
                        .params(owner, row[0]).update();
            }
        } catch (RuntimeException e) {
            log.warn("holder refresh paused: {}", e.getMessage());
        }
    }

    /** Applies recorded receipts in chain order; a receipt whose game change is refused stays recorded and is retried. */
    public void apply() {
        var pending = db.sql("SELECT signature,event_index FROM chain_receipts WHERE applied_at IS NULL ORDER BY slot,signature,event_index")
                .query((rs, n) -> new Object[] {rs.getString(1), rs.getInt(2)}).list();
        for (var r : pending) {
            try {
                tx.executeWithoutResult(s -> applyOne((String) r[0], (Integer) r[1]));
            } catch (ApiException e) {
                db.sql("UPDATE asset_operations SET detail=?, updated_at=now() WHERE id=(SELECT op_id FROM chain_receipts WHERE signature=? AND event_index=?)")
                        .params(e.code(), r[0], r[1]).update();
                log.warn("receipt {}#{} waits: {}", r[0], r[1], e.code());
            }
        }
    }

    private void applyOne(String signature, int index) {
        var receipt = db.sql("SELECT name,op_id,payload::text FROM chain_receipts WHERE signature=? AND event_index=? AND applied_at IS NULL FOR UPDATE")
                .params(signature, index).query((rs, n) -> new Object[] {rs.getString(1), rs.getObject(2, UUID.class), rs.getString(3)}).optional();
        if (receipt.isEmpty()) return;
        String name = (String) receipt.get()[0];
        UUID opId = (UUID) receipt.get()[1];
        @SuppressWarnings("unchecked") var f = (Map<String, String>) lunadust.content.ContentJson.read((String) receipt.get()[2]);
        String outcome = switch (name) {
            case "ItemExported", "ItemReleased" -> applyExport(opId, f, signature, name);
            case "ItemReturned" -> applyReturn(opId, f, signature);
            case "LegacyRegistered" -> applyImport(opId, f, signature);
            default -> "recorded";
        };
        db.sql("UPDATE chain_receipts SET outcome=?, applied_at=now() WHERE signature=? AND event_index=?").params(outcome, signature, index).update();
    }

    private record Op(UUID id, long account, String kind, String item, String wallet, String dest, String status) {}

    private Op op(UUID id) {
        return id == null ? null : db.sql("SELECT id,account_id,kind,item_id,wallet,dest_commitment,status FROM asset_operations WHERE id=? FOR UPDATE")
                .param(id).query((rs, n) -> new Op(id, rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7)))
                .optional().orElse(null);
    }

    private String[] asset(String itemId) {
        return db.sql("SELECT item_key,asset,locked_by,lock_id,state,legacy::text FROM chain_assets WHERE item_id=? FOR UPDATE").param(itemId)
                .query((rs, n) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)}).single();
    }

    private String applyExport(UUID opId, Map<String, String> f, String signature, String name) {
        var op = op(opId);
        if (op != null && "applied".equals(op.status())) return "recorded"; // duplicate receipt for an applied operation
        if (op == null || !"export".equals(op.kind())) return quarantineByKey(f.get("item_key"), signature, name + " without a matching export");
        var a = asset(op.item());
        boolean exact = a[0].equals(f.get("item_key")) && a[1].equals(f.get("asset")) && op.wallet().equals(f.get("owner"))
                && ("true".equals(a[5]) || chain.canonicalAsset(a[0]).equals(f.get("asset")));
        if (!exact) return quarantine(op, signature, name + " does not match the operation");
        db.sql("UPDATE chain_assets SET state='at_wallet', holder=?, updated_at=now() WHERE item_id=?").params(op.wallet(), op.item()).update();
        done(op, signature);
        return "applied";
    }

    private String applyReturn(UUID opId, Map<String, String> f, String signature) {
        var op = op(opId);
        if (op != null && "applied".equals(op.status())) return "recorded";
        if (op == null || !"return".equals(op.kind())) return quarantineByKey(f.get("item_key"), signature, "ItemReturned without a matching return");
        var a = asset(op.item());
        boolean exact = a[0].equals(f.get("item_key")) && a[1].equals(f.get("asset")) && op.dest().equals(f.get("dest_commitment"))
                && "at_wallet".equals(a[4]);
        if (!exact) return quarantine(op, signature, "ItemReturned does not match the operation");
        // Inventory restoration: the lock taken at export moves the item to the destination account, unlocked.
        locks.redeem(Long.parseLong(a[2]), op.account(), op.item(), a[3]);
        db.sql("UPDATE chain_assets SET state='in_game', holder=?, locked_by=?, lock_id=NULL, updated_at=now() WHERE item_id=?")
                .params(chain.custody(), op.account(), op.item()).update();
        done(op, signature);
        return "applied";
    }

    /** MIG-01: a legacy asset registered as the item's record; the holder observed on chain is kept as is. */
    private String applyImport(UUID opId, Map<String, String> f, String signature) {
        var op = op(opId);
        if (op != null && "applied".equals(op.status())) return "recorded";
        if (op == null || !"import".equals(op.kind())) return quarantineByKey(f.get("item_key"), signature, "LegacyRegistered without a matching import");
        var a = asset(op.item());
        if (!a[0].equals(f.get("item_key")) || !a[1].equals(f.get("asset")) || !"true".equals(a[5])) {
            return quarantine(op, signature, "LegacyRegistered does not match the operation");
        }
        db.sql("UPDATE chain_assets SET state='at_wallet', holder=?, updated_at=now() WHERE item_id=?").params(f.get("owner"), op.item()).update();
        done(op, signature);
        return "applied";
    }

    private void done(Op op, String signature) {
        db.sql("UPDATE asset_operations SET status='applied', signature=?, detail=NULL, updated_at=now() WHERE id=?").params(signature, op.id()).update();
        log.info("asset operation {} {} applied from {}", op.id(), op.kind(), signature);
    }

    private String quarantine(Op op, String signature, String reason) {
        db.sql("UPDATE asset_operations SET status='quarantine', signature=?, detail=?, updated_at=now() WHERE id=?").params(signature, reason, op.id()).update();
        db.sql("UPDATE chain_assets SET state='quarantine', updated_at=now() WHERE item_id=?").param(op.item()).update();
        log.warn("asset operation {} quarantined: {} ({})", op.id(), reason, signature);
        return "quarantine";
    }

    private String quarantineByKey(String itemKey, String signature, String reason) {
        int n = db.sql("UPDATE chain_assets SET state='quarantine', updated_at=now() WHERE item_key=?").param(itemKey).update();
        log.warn("receipt {} quarantined: {}{}", signature, reason, n == 0 ? " (unknown item)" : "");
        return "quarantine";
    }

    /** {@code up}, {@code degraded} (RPC unreachable: the operation waits), {@code out_of_service} or {@code unknown}. */
    private String networkState() {
        try {
            return network.health().getStatus().getCode().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException e) {
            return "unknown";
        }
    }

    private void requireReady(String requestKey, String itemId) {
        if (!outbox.enabled() || !chain.assetsEnabled()) throw conflict("custody_disabled");
        if (requestKey == null || requestKey.isBlank() || requestKey.length() > 128 || itemId == null || itemId.isBlank() || itemId.length() > 256) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Invalid custody request.");
        }
    }

    private void requireReconciled() {
        int open = db.sql("SELECT mismatches FROM chain_reconciliations ORDER BY id DESC LIMIT 1").query(Integer.class).optional().orElse(0);
        if (open > 0) throw conflict("bridge_reconciliation");
    }

    private String wallet(long account) { return wallets.active(account).orElseThrow(() -> conflict("link_wallet_first")); }

    private static ApiException conflict(String code) { return new ApiException(HttpStatus.CONFLICT, code, "Custody request refused."); }
}
