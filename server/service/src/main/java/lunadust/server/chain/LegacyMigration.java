package lunadust.server.chain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * P14 MIG-01 (#447): moves legacy P9 weapon assets (one keypair asset per withdrawal, deposits parked in an immovable
 * memo-PDA custody) onto canonical `luna_assets` records. {@link #ledger()} is the reproducible dry run: one row per
 * legacy address with its observed owner, listing, obligations, disposition and reason. {@link #cutover()} runs only
 * with legacy writes frozen and no blocking row; {@link #reconcile()} compares after with before. Nothing is ever
 * transferred out of a player's wallet and no replacement asset is minted here.
 */
@Service
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
public class LegacyMigration {
    static final String IMPORT = "import canonical", HOLDER = "holder action required", LEGACY = "close/settle in legacy",
            QUARANTINE = "quarantine", HISTORICAL = "historical";

    private final JdbcClient db;
    private final TransactionTemplate tx;
    private final Expeditions expeditions;
    private final ChainOutbox outbox;
    private final WeaponChain weapons;
    private final AssetChain assets;
    private final BlockchainPort port;
    private final boolean legacyWrites;

    public LegacyMigration(JdbcClient db, TransactionTemplate tx, Expeditions expeditions, ChainOutbox outbox, WeaponChain weapons,
                           AssetChain assets, BlockchainPort port, @Value("${luna.chain.legacy-writes:true}") boolean legacyWrites) {
        this.db = db;
        this.tx = tx;
        this.expeditions = expeditions;
        this.outbox = outbox;
        this.weapons = weapons;
        this.assets = assets;
        this.port = port;
        this.legacyWrites = legacyWrites;
    }

    /** Dry run: computes and stores the ledger, changes nothing else. */
    public Map<String, Object> ledger() {
        var report = build();
        store("dry_run", report);
        return report;
    }

    private Map<String, Object> build() {
        var rows = new ArrayList<Map<String, Object>>();
        var withdrawals = db.sql("""
                SELECT w.id,w.account_id,w.item_id,w.asset,w.expected_owner,w.deposited_to,o.status AS mint,
                       l.id AS listing,l.price,
                       EXISTS (SELECT 1 FROM chain_assets c WHERE c.item_id=w.item_id AND c.asset=w.asset) AS imported
                FROM weapon_withdrawals w
                LEFT JOIN chain_outbox o ON o.intent_key='weapon:'||w.id::text
                LEFT JOIN weapon_listings l ON l.withdrawal=w.id AND l.buyer IS NULL AND NOT l.cancelled
                ORDER BY w.item_id,w.id""").query().listOfRows();
        long openListingTotal = 0;
        for (var w : withdrawals) {
            String asset = (String) w.get("asset"), item = (String) w.get("item_id");
            boolean active = w.get("deposited_to") == null;
            String owner = weapons.assetOwner(asset);
            String disposition, reason;
            long obligation = 0;
            if (!active) {
                boolean parked = Objects.equals(owner, w.get("expected_owner"));
                disposition = parked ? HISTORICAL : QUARANTINE;
                reason = parked ? "deposited: parked in legacy custody for good, not playable, kept for lineage"
                        : "legacy custody address no longer holds the asset (" + (owner == null ? "missing" : "owner " + owner) + ")";
            } else if (Boolean.TRUE.equals(w.get("imported"))) {
                // Governed by the new program from here on: a return through it unlocks the game item (GATE-01 finding).
                disposition = IMPORT;
                reason = "already imported";
            } else if (!"finalized".equals(w.get("mint"))) {
                disposition = LEGACY;
                reason = "legacy mint not finalized (" + w.get("mint") + "): let it finalize or expire before cutover";
            } else if (owner == null) {
                disposition = QUARANTINE;
                reason = "unmatched holder: the withdrawn asset is missing on chain";
            } else if (!lockedBy(((Number) w.get("account_id")).longValue(), item, w.get("id").toString())) {
                disposition = QUARANTINE;
                reason = "additional playable copy: the game item is not locked by this withdrawal";
            } else if (w.get("listing") != null) {
                obligation = ((Number) w.get("price")).longValue();
                openListingTotal += obligation;
                disposition = LEGACY;
                reason = "open legacy listing: cancelled at cutover (no LD is escrowed; a sale needs both signatures), then imported canonical";
            } else if (db.sql("SELECT count(*) FROM wallet_links WHERE address=?").param(owner).query(Long.class).single() > 0) {
                disposition = IMPORT;
                reason = "held by a linked wallet: register_legacy records it as the item's asset";
            } else {
                disposition = HOLDER;
                reason = "held by a wallet linked to no account: registered, the holder links a wallet and returns it";
            }
            var row = new LinkedHashMap<String, Object>();
            row.put("item", item);
            row.put("withdrawal", w.get("id").toString());
            row.put("asset", asset);
            row.put("role", active ? "withdrawn" : "deposited");
            row.put("owner", owner == null ? "missing" : owner);
            row.put("legacy_custody", active ? null : w.get("expected_owner"));
            row.put("listing", w.get("listing") == null ? null : w.get("listing").toString());
            row.put("ld_obligation", obligation);
            row.put("disposition", disposition);
            row.put("reason", reason);
            rows.add(row);
        }
        var counts = new LinkedHashMap<String, Long>();
        for (var r : rows) counts.merge((String) r.get("disposition"), 1L, Long::sum);
        var blocking = rows.stream().filter(r -> QUARANTINE.equals(r.get("disposition"))
                || LEGACY.equals(r.get("disposition")) && ((String) r.get("reason")).startsWith("legacy mint")).toList();
        var report = new LinkedHashMap<String, Object>();
        report.put("items", rows.stream().map(r -> r.get("item")).distinct().count());
        report.put("addresses", rows.size());
        report.put("dispositions", counts);
        report.put("open_listing_total", openListingTotal);
        report.put("pending_legacy_intents", db.sql("""
                SELECT count(*) FROM chain_outbox WHERE status NOT IN ('finalized','failed','expired')
                AND (kind IN ('weapon_mint','devnet_sol') OR intent_key LIKE 'convert:%')""").query(Long.class).single());
        report.put("treasury_balance", port.balance(port.treasury()));
        report.put("blocking", blocking.size());
        report.put("rows", rows);
        return report;
    }

    private boolean lockedBy(long account, String item, String lock) {
        var gear = expeditions.detachedCompany(account, 0).tradeCompany(account).inventory().gear().get(item);
        return gear != null && lock.equals(gear.lockedBy());
    }

    /** Ordered cutover: refuses unless legacy writes are frozen and the dry run has no blocking row. */
    public Map<String, Object> cutover() {
        if (legacyWrites) throw conflict("legacy_writes_open", "Set luna.chain.legacy-writes=false and restart before the cutover.");
        if (!outbox.enabled() || !assets.assetsEnabled()) throw conflict("custody_disabled", "The assets program is not configured.");
        var before = build();
        if (((Number) before.get("blocking")).longValue() > 0) {
            store("cutover", before, "aborted");
            throw conflict("migration_aborted", "The dry run has blocking rows; see the stored report.");
        }
        int imported = tx.execute(status -> {
            int n = 0;
            for (var row : rowsOf(before)) {
                if (!"withdrawn".equals(row.get("role")) || "already imported".equals(row.get("reason"))) continue;
                if (row.get("listing") != null) {
                    db.sql("UPDATE weapon_listings SET cancelled=true WHERE id=? AND buyer IS NULL").param(UUID.fromString((String) row.get("listing"))).update();
                }
                String item = (String) row.get("item"), asset = (String) row.get("asset"), key = AssetCustody.itemKey(item);
                var w = db.sql("SELECT account_id FROM weapon_withdrawals WHERE id=?").param(UUID.fromString((String) row.get("withdrawal")))
                        .query(Long.class).single();
                var op = UUID.randomUUID();
                db.sql("INSERT INTO chain_assets (item_id,item_key,asset,locked_by,lock_id,state,holder,legacy) VALUES (?,?,?,?,?,'exporting',?,true)")
                        .params(item, key, asset, w, row.get("withdrawal"), row.get("owner")).update();
                db.sql("INSERT INTO asset_operations (id,account_id,request_key,kind,item_id,wallet) VALUES (?,?,?,'import',?,?)")
                        .params(op, w, "mig01:" + row.get("withdrawal"), item, row.get("owner")).update();
                outbox.enqueue("asset:" + op, BlockchainPort.Kind.ASSET_REGISTER_LEGACY,
                        Map.of("op", AssetCustody.opHex(op), "item_key", key, "asset", asset));
                n++;
            }
            return n;
        });
        before.put("imports_queued", imported);
        store("cutover", before, "ok");
        return summary(before);
    }

    /** After the cutover: every import applied, no extra playable copy, nothing lost; compared with the last cutover report. */
    public Map<String, Object> reconcile() {
        var cut = db.sql("SELECT report::text FROM migration_runs WHERE mode='cutover' AND outcome='ok' ORDER BY id DESC LIMIT 1")
                .query(String.class).optional().orElseThrow(() -> conflict("no_cutover", "No completed cutover to reconcile."));
        @SuppressWarnings("unchecked") var before = (Map<String, Object>) ContentJson.read(cut);
        var after = build();
        var problems = new ArrayList<String>();
        var imports = db.sql("SELECT o.item_id,o.status,c.state FROM asset_operations o JOIN chain_assets c USING (item_id) WHERE o.kind='import'")
                .query().listOfRows();
        long pending = imports.stream().filter(r -> "pending".equals(r.get("status"))).count();
        imports.stream().filter(r -> "quarantine".equals(r.get("status"))).forEach(r -> problems.add("import quarantined: " + r.get("item_id")));
        if (!Objects.equals(num(before.get("addresses")), num(after.get("addresses")))) problems.add("legacy address count changed");
        if (!Objects.equals(num(before.get("treasury_balance")), num(after.get("treasury_balance")))) problems.add("treasury balance changed");
        if (num(after.get("open_listing_total")) != 0) problems.add("legacy listing still open");
        for (var row : rowsOf(after)) {
            if (QUARANTINE.equals(row.get("disposition"))) problems.add(row.get("item") + ": " + row.get("reason"));
        }
        var report = new LinkedHashMap<String, Object>();
        report.put("imports", imports.size());
        report.put("imports_pending", pending);
        report.put("addresses_before", num(before.get("addresses")));
        report.put("addresses_after", num(after.get("addresses")));
        report.put("treasury_before", num(before.get("treasury_balance")));
        report.put("treasury_after", num(after.get("treasury_balance")));
        report.put("problems", problems);
        String outcome = problems.isEmpty() && pending == 0 ? "ok" : "aborted";
        report.put("outcome", outcome);
        store("reconcile", report, outcome);
        return report;
    }

    private static long num(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rowsOf(Map<String, Object> report) { return (List<Map<String, Object>>) report.get("rows"); }

    private static Map<String, Object> summary(Map<String, Object> report) {
        var out = new LinkedHashMap<>(report);
        out.remove("rows");
        return out;
    }

    private void store(String mode, Map<String, Object> report) { store(mode, report, ((Number) report.get("blocking")).longValue() == 0 ? "ok" : "aborted"); }

    private void store(String mode, Map<String, Object> report, String outcome) {
        db.sql("INSERT INTO migration_runs (mode,outcome,report) VALUES (?,?,?::jsonb)").params(mode, outcome, ContentJson.write(report)).update();
    }

    private static ApiException conflict(String code, String detail) { return new ApiException(HttpStatus.CONFLICT, code, detail); }
}
