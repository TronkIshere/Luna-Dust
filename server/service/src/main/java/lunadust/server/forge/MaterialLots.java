package lunadust.server.forge;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import lunadust.runtime.HostedCoopExpedition.MineralSource;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Source and quantity journal for Forge materials. Mutations use the existing expedition account locks. */
@Service
public class MaterialLots {
    private static final String MOONDEW = "canto1:mineral_moondew_stone";
    private static final Set<String> PERSONAL_ORE = Set.of("canto1:mineral_iron_ore", "canto1:mineral_copper_ore",
            "canto1:mineral_coal", MOONDEW);

    private final JdbcClient jdbc;
    private final long lockSeconds;
    private final boolean enforceDaily;

    MaterialLots(JdbcClient jdbc, @Value("${luna.market.mineral-lock-seconds:3600}") long lockSeconds,
                 @Value("${luna.market.enforce-daily-limit:false}") boolean enforceDaily) {
        if (lockSeconds < 0 || lockSeconds > 86_400) throw new IllegalArgumentException("Invalid mineral lock time");
        this.jdbc = jdbc;
        this.lockSeconds = lockSeconds;
        this.enforceDaily = enforceDaily;
    }

    public void extracted(long account, String run, OffsetDateTime at, List<?> pack, Long coopRun, List<MineralSource> sources) {
        var totals = new TreeMap<String, Long>();
        for (Object entry : pack) {
            var item = (Map<?, ?>) entry;
            if ("mineral".equals(item.get("kind")) && item.get("id") instanceof String id
                    && item.get("quantity") instanceof Number quantity && quantity.longValue() > 0) {
                totals.merge(id, quantity.longValue(), Math::addExact);
            }
        }
        if (totals.isEmpty()) return;
        var dayStart = at.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate().atStartOfDay().atOffset(ZoneOffset.UTC);
        long ordinal = jdbc.sql("""
                SELECT count(*) FROM settlements WHERE account_id = ? AND settled_at >= ? AND settled_at <= ?
                AND ending IN ('partial_extraction', 'full_extraction')""")
                .params(account, dayStart, at).query(Long.class).single();
        for (var entry : totals.entrySet()) {
            String item = entry.getKey();
            long left = entry.getValue();
            boolean restricted = MaterialMarket.mineralTier(item) > 0;
            long allowed = restricted ? ordinal <= 3 ? left : ordinal <= 6 ? left / 2 : 0 : 0;
            for (var part : sources) {
                if (!part.item().equals(item) || left == 0) continue;
                long count = Math.min(left, part.quantity());
                long eligible = Math.min(count, allowed);
                extractedPart(account, item, run, part.deposit(), coopRun, at, ordinal, restricted, count, eligible);
                left -= count;
                allowed -= eligible;
            }
            if (left > 0) extractedPart(account, item, run, null, coopRun, at, ordinal, restricted, left, allowed);
        }
    }

    private void extractedPart(long account, String item, String run, String deposit, Long coopRun, OffsetDateTime at,
                               long ordinal, boolean restricted, long count, long qualified) {
        var tradeAt = restricted ? at.plusSeconds(lockSeconds) : at;
        if (qualified > 0) create(account, item, qualified, "extraction", run, deposit, coopRun, at, tradeAt,
                true, true, true, ordinal);
        if (count > qualified) create(account, item, count - qualified, "extraction", run, deposit, coopRun, at, tradeAt,
                restricted, restricted && !enforceDaily, false, ordinal);
    }

    /** Existing inventories and off-market consumption remain usable. Unknown incoming units stay personal. */
    void synchronize(long account, Map<StockKey, Long> physical) {
        var tracked = new LinkedHashMap<StockKey, Long>();
        for (var lot : owned(account)) tracked.merge(new StockKey(lot.item(), lot.reference()), lot.quantity(), Math::addExact);
        var now = now();
        physical.forEach((key, quantity) -> {
            long difference = quantity - tracked.getOrDefault(key, 0L);
            if (difference > 0) create(account, key.item(), difference, "legacy", key.reference(), null, null, now, now,
                    !PERSONAL_ORE.contains(key.item()), false, false, null);
        });
        tracked.forEach((key, quantity) -> {
            long difference = quantity - physical.getOrDefault(key, 0L);
            if (difference > 0) take(account, key.item(), difference,
                    lot -> key.equals(new StockKey(lot.item(), lot.reference())));
        });
    }

    long forged(long account, String output, long quantity, String batch, List<Map<String, Object>> debits) {
        var inputs = new ArrayList<Lot>();
        for (var move : debits) {
            long amount = ((Number) move.get("delta")).longValue();
            if (amount >= 0) continue;
            String item = canonical((String) move.get("id"));
            String reference = (String) move.getOrDefault("source", "");
            inputs.addAll(take(account, item, -amount, lot -> reference.isEmpty() || reference.equals(lot.reference())));
        }
        if (output == null) return 0;
        var restricted = inputs.stream().filter(Lot::needsProof).toList();
        boolean needsProof = !restricted.isEmpty();
        boolean marketAllowed = needsProof && restricted.stream().allMatch(Lot::marketAllowed);
        boolean dailyAllowed = marketAllowed && restricted.stream().allMatch(Lot::dailyAllowed);
        var now = now();
        var tradeAt = restricted.stream().map(Lot::tradeAt).max(OffsetDateTime::compareTo).orElse(now);
        long id = create(account, output, quantity, "forge", batch, null, null, now, tradeAt, needsProof, marketAllowed,
                dailyAllowed, null);
        var links = new TreeMap<Long, Long>();
        for (var lot : inputs) links.merge(lot.id(), lot.quantity(), Math::addExact);
        links.forEach((parent, amount) -> jdbc.sql("INSERT INTO material_lot_inputs (output_lot,input_lot,quantity) VALUES (?,?,?)")
                .params(id, parent, amount).update());
        return id;
    }

    void salvaged(long account, String gear, List<Map<String, Object>> gains) {
        var at = now();
        for (var move : gains) {
            long amount = ((Number) move.get("delta")).longValue();
            if (amount <= 0) continue;
            String item = canonical((String) move.get("id"));
            create(account, item, amount, "salvage", gear, null, null, at, at,
                    !PERSONAL_ORE.contains(item), false, false, null);
        }
    }

    Map<String, Long> sellable(long account) {
        var result = new TreeMap<String, Long>();
        var now = now();
        for (var lot : owned(account)) {
            if (sellable(lot, now)) result.merge(lot.item(), lot.quantity(), Math::addExact);
        }
        return result;
    }

    List<Map<String, Object>> stock(long account) {
        var now = now();
        return owned(account).stream().filter(lot -> MaterialMarket.mineralTier(lot.item()) > 0
                        || MaterialMarket.marketSupply(lot.item()))
                .map(lot -> Map.<String, Object>of("lot", lot.id(), "item", lot.item(), "quantity", lot.quantity(),
                        "origin", lot.origin(), "trade_at", lot.tradeAt().toEpochSecond(), "sale_allowed", sellable(lot, now),
                        "daily_allowed", lot.dailyAllowed(), "bound", !lot.marketAllowed() || enforceDaily && !lot.dailyAllowed()))
                .toList();
    }

    void reserve(long account, long listing, String item, int quantity) {
        var now = now();
        for (var lot : take(account, item, quantity, row -> sellable(row, now))) {
            jdbc.sql("INSERT INTO material_listing_lots (listing_id, lot_id, quantity) VALUES (?, ?, ?)")
                    .params(listing, lot.id(), lot.quantity()).update();
        }
    }

    boolean hasReservation(long listing) {
        return jdbc.sql("SELECT EXISTS(SELECT 1 FROM material_listing_lots WHERE listing_id = ?)")
                .param(listing).query(Boolean.class).single();
    }

    void receive(long account, long listing) {
        jdbc.sql("""
                INSERT INTO material_lot_stock (account_id, lot_id, quantity)
                SELECT ?, lot_id, quantity FROM material_listing_lots WHERE listing_id = ?
                ON CONFLICT (account_id, lot_id) DO UPDATE SET quantity = material_lot_stock.quantity + excluded.quantity""")
                .params(account, listing).update();
    }

    Map<String, Object> trace(long listing) {
        var nodes = jdbc.sql("""
                WITH RECURSIVE ancestry(lot_id) AS (
                    SELECT lot_id FROM material_listing_lots WHERE listing_id = ?
                    UNION
                    SELECT input_lot FROM material_lot_inputs JOIN ancestry ON output_lot = ancestry.lot_id
                )
                SELECT lot.*, reserved.quantity AS listed_quantity,
                    (SELECT coalesce(jsonb_agg(jsonb_build_object('lot', input_lot, 'quantity', quantity)
                        ORDER BY input_lot), '[]'::jsonb)::text FROM material_lot_inputs WHERE output_lot = lot.id) inputs,
                    (SELECT coalesce(jsonb_agg(jsonb_build_object('listing', sale.id, 'quantity', transferred.quantity)
                         ORDER BY sale.closed_at, sale.id), '[]'::jsonb)::text
                     FROM material_listing_lots transferred JOIN sanctuary_market_listings sale ON sale.id = transferred.listing_id
                     WHERE transferred.lot_id = lot.id AND sale.status = 'sold'
                         AND sale.closed_at <= coalesce(target.closed_at, target.posted_at)) sales
                FROM ancestry JOIN material_lots lot ON lot.id = ancestry.lot_id
                JOIN sanctuary_market_listings target ON target.id = ?
                LEFT JOIN material_listing_lots reserved ON reserved.listing_id = target.id AND reserved.lot_id = lot.id
                ORDER BY lot.id""").params(listing, listing).query((rs, row) -> {
                    var node = new LinkedHashMap<String, Object>();
                    node.put("lot", rs.getLong("id"));
                    node.put("item", rs.getString("item_id"));
                    node.put("origin", rs.getString("origin"));
                    node.put("quantity", rs.getLong("quantity"));
                    node.put("inputs", lunadust.content.ContentJson.read(rs.getString("inputs")));
                    node.put("sales", lunadust.content.ContentJson.read(rs.getString("sales")));
                    if (rs.getObject("listed_quantity") != null) node.put("listed_quantity", rs.getLong("listed_quantity"));
                    if (rs.getString("origin_ref") != null) node.put("source", rs.getString("origin_ref"));
                    if (rs.getString("deposit_id") != null) node.put("deposit", rs.getString("deposit_id"));
                    if (rs.getObject("coop_run") != null) node.put("coop", true);
                    if (rs.getObject("run_number") != null) node.put("run_number", rs.getLong("run_number"));
                    node.put("trade_at", rs.getObject("trade_at", OffsetDateTime.class).toEpochSecond());
                    node.put("daily_allowed", rs.getBoolean("daily_allowed"));
                    return Map.copyOf(node);
                }).list();
        return Map.of("listing", listing, "lots", nodes);
    }

    static String canonical(String id) {
        return id.matches("[LK][0-9]{2}") ? "canto1:forge_" + id.toLowerCase(Locale.ROOT) : id;
    }

    record StockKey(String item, String reference) {
        StockKey {
            if (!item.equals(MOONDEW)) reference = null;
        }
    }

    private boolean sellable(Lot lot, OffsetDateTime at) {
        return lot.marketAllowed() && (!enforceDaily || lot.dailyAllowed()) && !lot.tradeAt().isAfter(at);
    }

    private List<Lot> take(long account, String item, long quantity, Predicate<Lot> eligible) {
        var parts = new ArrayList<Lot>();
        long remain = quantity;
        for (var lot : owned(account)) {
            if (!lot.item().equals(item) || !eligible.test(lot)) continue;
            long amount = Math.min(lot.quantity(), remain);
            int count = jdbc.sql("UPDATE material_lot_stock SET quantity = quantity - ? WHERE account_id = ? AND lot_id = ? AND quantity >= ?")
                    .params(amount, account, lot.id(), amount).update();
            if (count != 1) throw insufficient();
            parts.add(lot.taken(amount));
            remain -= amount;
            if (remain == 0) return List.copyOf(parts);
        }
        throw insufficient();
    }

    private static ApiException insufficient() {
        return new ApiException(HttpStatus.CONFLICT, "market_stock_unavailable", "Insufficient material lot quantity.");
    }

    private List<Lot> owned(long account) {
        return jdbc.sql("""
                SELECT lot.*, stock.quantity AS available FROM material_lot_stock stock
                JOIN material_lots lot ON lot.id = stock.lot_id
                WHERE stock.account_id = ? AND stock.quantity > 0 ORDER BY lot.created_at, lot.id""")
                .param(account).query(MaterialLots::lot).list();
    }

    private long create(long account, String item, long quantity, String type, String reference, String deposit, Long coopRun,
                        OffsetDateTime createdAt, OffsetDateTime tradeAt, boolean proof, boolean market, boolean daily, Long runNumber) {
        long lot = jdbc.sql("""
                INSERT INTO material_lots (origin_account,item_id,quantity,origin,origin_ref,deposit_id,coop_run,created_at,
                    trade_at,needs_proof,market_allowed,daily_allowed,run_number)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id""")
                .params(account,item,quantity,type,reference,deposit,coopRun,createdAt,tradeAt,proof,market,daily,runNumber)
                .query(Long.class).single();
        jdbc.sql("INSERT INTO material_lot_stock (account_id, lot_id, quantity) VALUES (?, ?, ?)")
                .params(account, lot, quantity).update();
        return lot;
    }

    private OffsetDateTime now() {
        return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single();
    }

    private static Lot lot(ResultSet row, int ignored) throws SQLException {
        return new Lot(row.getLong("id"), row.getString("item_id"), row.getLong("available"), row.getString("origin"),
                row.getString("origin_ref"), row.getObject("trade_at", OffsetDateTime.class), row.getBoolean("needs_proof"),
                row.getBoolean("market_allowed"), row.getBoolean("daily_allowed"));
    }

    private record Lot(long id, String item, long quantity, String origin, String reference, OffsetDateTime tradeAt,
                       boolean needsProof, boolean marketAllowed, boolean dailyAllowed) {
        Lot taken(long amount) {
            return new Lot(id, item, amount, origin, reference, tradeAt, needsProof, marketAllowed, dailyAllowed);
        }
    }
}
