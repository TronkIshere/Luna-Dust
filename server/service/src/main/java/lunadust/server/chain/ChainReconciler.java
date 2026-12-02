package lunadust.server.chain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lunadust.content.ContentJson;
import lunadust.server.audit.AuditLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Compares game records with chain state (#140, ADR-10). For every wallet the outbox has touched, the tLD balance
 * expected from finalized intents must equal the chain balance. An {@code unknown} intent whose effect the balance
 * proves landed is recorded as finalized (bookkeeping only); one that provably did not land is reported. Gameplay
 * outcomes are never changed. Every run is stored; a run with mismatches also writes an audit alert.
 */
@Component
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
public class ChainReconciler {

    private static final Logger LOG = LoggerFactory.getLogger(ChainReconciler.class);

    private final JdbcClient jdbc;
    private final BlockchainPort port;
    private final AuditLog audit;

    public ChainReconciler(JdbcClient jdbc, BlockchainPort port, AuditLog audit) {
        this.jdbc = jdbc;
        this.port = port;
        this.audit = audit;
    }

    record Intent(String key, String kind, String status, String owner, String to, long amount, boolean sent) {}

    @Scheduled(fixedDelayString = "${luna.chain.reconcile-ms:600000}", initialDelayString = "${luna.chain.reconcile-ms:600000}")
    public void scheduled() {
        reconcile();
    }

    /** Runs one comparison and returns the stored report. */
    public Map<String, Object> reconcile() {
        String treasury = port.treasury();
        List<String> resolved = resolveByAttempt();
        List<Intent> intents = jdbc.sql("""
                SELECT intent_key, kind, status, payload->>'owner', payload->>'to', coalesce((payload->>'amount')::bigint, 0),
                       attempt_id IS NOT NULL
                FROM chain_outbox WHERE kind IN ('mint', 'transfer', 'burn') AND intent_key NOT LIKE 'market-ld:%' ORDER BY id""")
                .query((rs, n) -> new Intent(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getLong(6), rs.getBoolean(7)))
                .list();
        Map<String, Long> expected = new TreeMap<>();
        Map<String, Long> pending = new TreeMap<>();
        Map<String, List<Intent>> unknown = new TreeMap<>();
        List<Map<String, Object>> mismatches = new ArrayList<>();
        for (Intent intent : intents) {
            Map<String, Long> effect = effect(intent, treasury);
            switch (intent.status()) {
                case "finalized" -> effect.forEach((wallet, delta) -> expected.merge(wallet, delta, Long::sum));
                // No attempt ID: nothing identifies a sent transaction, so no effect is expected; an operator decides.
                case "unknown" -> {
                    if (intent.sent()) {
                        effect.forEach((wallet, delta) -> unknown.computeIfAbsent(wallet, w -> new ArrayList<>()).add(intent));
                    } else {
                        mismatches.add(row("not_landed", effect.keySet().iterator().next(), 0, 0, intent.key()));
                    }
                }
                case "submitted", "confirmed", "submitting", "created" -> effect.forEach((wallet, delta) -> pending.merge(wallet, delta, Long::sum));
                default -> { }  // failed or expired: no effect expected
            }
            effect.keySet().forEach(wallet -> expected.putIfAbsent(wallet, 0L));
        }
        String error = null;
        if (port instanceof WeaponChain chain) {
            try {
                for (var pendingMint : jdbc.sql("""
                        SELECT w.asset,o.intent_key FROM weapon_withdrawals w JOIN chain_outbox o ON o.intent_key='weapon:' || w.id::text
                        WHERE o.status='unknown' AND o.attempt_id IS NULL""").query().listOfRows()) {
                    String asset = (String) pendingMint.get("asset");
                    if (chain.assetOwner(asset) != null) {
                        String key = (String) pendingMint.get("intent_key");
                        jdbc.sql("UPDATE chain_outbox SET status='finalized',last_error='Core asset found' WHERE intent_key=? AND status='unknown'")
                                .param(key).update();
                        resolved.add(key);
                    }
                }
                for (var asset : jdbc.sql("""
                        SELECT w.id,w.asset,w.expected_owner,w.deposited_to IS NULL AS withdrawn FROM weapon_withdrawals w JOIN chain_outbox o
                        ON o.intent_key = 'weapon:' || w.id::text WHERE o.status='finalized'""").query().listOfRows()) {
                    String actual = chain.assetOwner((String) asset.get("asset"));
                    // A withdrawn asset may move between wallets freely (P13 §6.1): record the holder, flag only a missing asset.
                    if (actual != null && Boolean.TRUE.equals(asset.get("withdrawn"))) {
                        jdbc.sql("UPDATE weapon_withdrawals SET expected_owner=? WHERE id=?").params(actual,asset.get("id")).update();
                    } else if (!java.util.Objects.equals(actual,asset.get("expected_owner"))) {
                        mismatches.add(Map.of("kind","asset_owner_mismatch","asset",asset.get("asset"),
                                "expected",asset.get("expected_owner"),"actual",actual == null ? "missing" : actual));
                    }
                }
                for (var row : jdbc.sql("""
                        SELECT l.id,l.price,l.seller,l.buyer,w.asset,w.issuer FROM weapon_listings l
                        JOIN weapon_withdrawals w ON w.id=l.withdrawal WHERE l.signature IS NOT NULL""").query().listOfRows()) {
                    var sale = new WeaponChain.Sale(row.get("id").toString(),(String) row.get("asset"),
                            (String) row.get("seller"),(String) row.get("buyer"),(String) row.get("issuer"),((Number)row.get("price")).longValue());
                    expected.merge(sale.buyer(),-sale.price(),Long::sum);
                    expected.merge(sale.seller(),sale.proceeds(),Long::sum);
                    expected.merge(sale.artist(),sale.royalty(),Long::sum);
                    expected.merge(treasury,sale.fee(),Long::sum);
                }
                dbConversionBurns(expected);
            } catch (RuntimeException unavailable) {
                error = "chain_unavailable";
            }
        }
        for (Map.Entry<String, Long> entry : expected.entrySet()) {
            String wallet = entry.getKey();
            long actual;
            try {
                actual = port.balance(wallet);
            } catch (RuntimeException e) {
                error = "chain_unavailable";
                LOG.warn("Reconciliation could not read the balance of {}", wallet, e);
                break;
            }
            long want = entry.getValue();
            long inFlight = pending.getOrDefault(wallet, 0L);
            List<Intent> open = unknown.getOrDefault(wallet, List.of());
            long ambiguous = open.stream().mapToLong(i -> effect(i, treasury).get(wallet)).sum();
            if (!open.isEmpty() && actual == want + ambiguous) {
                for (Intent intent : open) {  // the chain proves these landed
                    jdbc.sql("UPDATE chain_outbox SET status = 'finalized', last_error = 'reconciled: landed', updated_at = now() WHERE intent_key = ? AND status = 'unknown'")
                            .param(intent.key()).update();
                    resolved.add(intent.key());
                }
                continue;
            }
            long low = want + Math.min(0, inFlight);   // transactions still in flight may or may not have landed yet
            long high = want + Math.max(0, inFlight);
            if (actual >= low && actual <= high) {
                if (!open.isEmpty()) {
                    open.forEach(intent -> mismatches.add(row("not_landed", wallet, want, actual, intent.key())));
                }
                continue;  // equal, or explained by transactions still in flight
            }
            mismatches.add(row("balance_mismatch", wallet, want, actual, null));
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("wallets", expected.size());
        report.put("mismatches", mismatches);
        report.put("resolved_unknown", resolved);
        if (error != null) {
            report.put("error", error);
        }
        int count = mismatches.size() + (error == null ? 0 : 1);
        jdbc.sql("INSERT INTO chain_reconciliations (mismatches, report) VALUES (?, ?::jsonb)").params(count, ContentJson.write(report)).update();
        if (count > 0) {
            LOG.error("Chain reconciliation found {} problem(s): {}", count, report);
            audit.record(null, "chain.reconciliation_alert", "chain", ContentJson.write(Map.of("problems", count)));
        }
        return report;
    }

    private void dbConversionBurns(Map<String,Long> expected) {
        jdbc.sql("SELECT wallet, sum(tld) AS burned FROM devnet_conversions GROUP BY wallet").query().listOfRows()
                .forEach(row -> expected.merge((String)row.get("wallet"),-((Number)row.get("burned")).longValue(),Long::sum));
    }

    /** Looks up every unknown intent that has an attempt ID and records what the chain says. */
    private List<String> resolveByAttempt() {
        record Open(String key, String attempt) {}
        List<String> resolved = new ArrayList<>();
        for (Open open : jdbc.sql("SELECT intent_key, attempt_id FROM chain_outbox WHERE status = 'unknown' AND attempt_id IS NOT NULL")
                .query((rs, n) -> new Open(rs.getString(1), rs.getString(2))).list()) {
            BlockchainPort.Status status;
            try {
                status = port.status(open.attempt());
            } catch (RuntimeException e) {
                continue;  // still unknown; the balance check below may resolve it
            }
            String next = switch (status) {
                case FINALIZED -> "finalized";
                case CONFIRMED -> "confirmed";
                case FAILED -> "failed";
                case EXPIRED -> "expired";
                default -> null;
            };
            if (next != null) {
                jdbc.sql("UPDATE chain_outbox SET status = ?, last_error = 'reconciled by status', updated_at = now() WHERE intent_key = ? AND status = 'unknown'")
                        .params(next, open.key()).update();
                resolved.add(open.key());
            }
        }
        return resolved;
    }

    /** The balance change an intent makes per wallet. */
    private static Map<String, Long> effect(Intent intent, String treasury) {
        return switch (intent.kind()) {
            case "mint" -> intent.owner() == null ? Map.of() : Map.of(intent.owner(), intent.amount());
            case "transfer" -> Map.of(treasury, -intent.amount(), intent.to(), intent.amount());
            case "burn" -> Map.of(treasury, -intent.amount());
            default -> Map.of();
        };
    }

    private static Map<String, Object> row(String kind, String wallet, long expected, long actual, String intent) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("kind", kind);
        row.put("wallet", wallet);
        row.put("expected", expected);
        row.put("actual", actual);
        if (intent != null) {
            row.put("intent", intent);
        }
        return row;
    }
}
