package lunadust.server.forge;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Guild-funded crafting orders (P13 §6.2). The guild treasury is the funder's LD balance; escrow is one ledger account
 * counted in the test LD reserve. Settlement moves items and LD in one database transaction.
 */
@Service
public class CraftingOrders {
    public static final String ESCROW = "system:crafting-order-escrow";
    static final int MAX_OPEN = 10;

    private final JdbcClient jdbc;
    private final Forge forge;
    private final Ledger ledger;
    private final Idempotency idempotency;
    private final SequencedCommands commands;
    private final boolean enabled;

    CraftingOrders(JdbcClient jdbc, Forge forge, Ledger ledger, Idempotency idempotency, SequencedCommands commands,
                   @Value("${luna.market.enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.forge = forge;
        this.ledger = ledger;
        this.idempotency = idempotency;
        this.commands = commands;
        this.enabled = enabled;
    }

    Map<String, Object> view(long account) {
        requireEnabled();
        Instant now = now();
        var board = jdbc.sql("SELECT * FROM crafting_orders WHERE status = 'open' AND expires_at > clock_timestamp() ORDER BY id LIMIT 200")
                .query(CraftingOrders::order).list();
        var mine = jdbc.sql("SELECT * FROM crafting_orders WHERE funder_account = ? OR supplier_account = ? ORDER BY id DESC LIMIT 80")
                .params(account, account).query(CraftingOrders::order).list();
        return Map.of("balance", ledger.exactBalance(player(account)).stripTrailingZeros().toPlainString(), "now", now.getEpochSecond(),
                "orders", board.stream().map(row -> show(row, account, now)).toList(),
                "mine", mine.stream().map(row -> show(row, account, now)).toList());
    }

    StoredResponse fund(long account, String item, int quantity, long price, String key) {
        return fund(account, item, quantity, price, key, null, 0);
    }

    /** Funds an order; with an integration key, the key's open escrow must stay within its limit (P13 §6.4). */
    StoredResponse fund(long account, String item, int quantity, long price, String key, Long integration, long limit) {
        requireEnabled();
        String recipe = gearRecipe(item);
        if (!(recipe != null ? forge.hasRecipe(recipe) && quantity <= 5
                : MaterialMarket.mineralTier(item) >= 2 || MaterialMarket.marketSupply(item)))
            throw conflict("order_item_ineligible", "This item cannot be ordered.");
        return idempotency.execute(account, "orders.fund", key, ContentJson.write(List.of(item, quantity, price)),
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    long open = jdbc.sql("SELECT count(*) FROM crafting_orders WHERE funder_account = ? AND status = 'open'")
                            .param(account).query(Long.class).single();
                    if (open >= MAX_OPEN) throw conflict("order_limit", "The guild already has " + MAX_OPEN + " open orders.");
                    if (integration != null && jdbc.sql("""
                            SELECT coalesce(sum(price_minor), 0) FROM crafting_orders WHERE integration_key = ? AND status = 'open'""")
                            .param(integration).query(Long.class).single() + price > limit)
                        throw conflict("integration_limit", "This integration key has reached its LD limit.");
                    long funder = player(account);
                    if (ledger.exactBalance(funder).movePointRight(6).compareTo(BigDecimal.valueOf(price)) < 0)
                        throw conflict("order_insufficient_funds", "The guild treasury cannot cover this order.");
                    var row = jdbc.sql("""
                            INSERT INTO crafting_orders (funder_account, item_id, quantity, price_minor, expires_at, integration_key)
                            VALUES (?, ?, ?, ?, clock_timestamp() + interval '72 hours', ?) RETURNING *""")
                            .params(account, item, quantity, price, integration).query(CraftingOrders::order).single();
                    long before = ledger.balance(funder);
                    long tx = ledger.postMinorDust("crafting-order:" + row.id() + ":fund", "Crafting order funded",
                            List.of(new Ledger.Leg(funder, -price), new Ledger.Leg(escrow(), price)));
                    jdbc.sql("UPDATE crafting_orders SET fund_tx = ? WHERE id = ?").params(tx, row.id()).update();
                    forge.orderMove(account, seq, row.id(), "fund", null, 0, ledger.balance(funder) - before);
                    return receipt(get(row.id(), false), account, 201);
                }));
    }

    StoredResponse accept(long account, long id, String key) {
        requireEnabled();
        return idempotency.execute(account, "orders.accept", key, Long.toString(id),
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    var row = get(id, true);
                    Instant now = now();
                    if (row.funder() == account) throw conflict("order_own", "You funded this order.");
                    if (!row.openAt(now)) throw unavailable();
                    if (row.claimedAt(now) && row.supplier() != account) throw conflict("order_claimed", "Another supplier has claimed this order.");
                    if (!eligible(account, row.item())) throw conflict("order_item_locked", "Your guild has not unlocked this item.");
                    jdbc.sql("""
                            UPDATE crafting_orders SET supplier_account = ?,
                                claim_expires_at = least(clock_timestamp() + interval '24 hours', expires_at) WHERE id = ?""")
                            .params(account, id).update();
                    return receipt(get(id, false), account, 200);
                }));
    }

    StoredResponse deliver(long account, long id, List<String> gear, String key) {
        requireEnabled();
        return idempotency.execute(account, "orders.deliver", key, id + "/" + ContentJson.write(gear), () -> {
            var target = get(id, false);
            if (target.funder() == account) throw conflict("order_own", "You funded this order.");
            return commands.withLockedAccounts("expedition", account, target.funder(), (supplierSeq, funderSeq) -> {
                var row = get(id, true);
                Instant now = now();
                if (!row.openAt(now)) throw unavailable();
                if (row.supplier() == null || row.supplier() != account || !row.claimedAt(now))
                    throw conflict("order_not_claimed", "Accept the order before delivering.");
                if (!forge.marketAvailable(account, supplierSeq)) throw conflict("expedition_active", "Return to Sanctuary first.");
                if (!forge.marketAvailable(row.funder(), funderSeq)) throw conflict("order_funder_away", "The funding guild is on an expedition. Try again later.");
                if (!eligible(account, row.item())) throw conflict("order_item_locked", "Your guild has not unlocked this item.");
                String recipe = gearRecipe(row.item());
                // Without an explicit list, hand over the matching pieces the supplier holds.
                var pieces = recipe != null && gear.isEmpty()
                        ? forge.orderCandidates(account, supplierSeq, recipe).stream().limit(row.quantity()).toList() : gear;
                if (recipe != null ? pieces.size() != row.quantity() || pieces.stream().distinct().count() != pieces.size()
                        : !pieces.isEmpty() || forge.marketStock(account, supplierSeq).getOrDefault(row.item(), 0L) < row.quantity())
                    throw conflict("order_delivery_mismatch", "The delivery does not match the order.");
                long supplier = player(account);
                long before = ledger.balance(supplier);
                long cut = row.price() / 40;
                long tx = ledger.postMinorDust("crafting-order:" + id + ":settle", "Crafting order settled", List.of(
                        new Ledger.Leg(escrow(), -row.price()), new Ledger.Leg(supplier, row.price() - 2 * cut),
                        new Ledger.Leg(ledger.open("system:materials-market-fees", "system", null), cut),
                        new Ledger.Leg(ledger.open("system:materials-market-burn", "system", null), cut)));
                long dust = ledger.balance(supplier) - before;
                Object delivered;
                if (recipe != null) {
                    forge.orderGear(account, supplierSeq, row.funder(), funderSeq, id, pieces, recipe, dust);
                    delivered = Map.of("gear_ids", pieces);
                } else {
                    forge.orderMove(account, supplierSeq, id, "deliver", row.item(), -row.quantity(), dust);
                    forge.orderMove(row.funder(), funderSeq, id, "receive", row.item(), row.quantity(), 0);
                    delivered = Map.of("item", row.item(), "quantity", row.quantity());
                }
                jdbc.sql("""
                        UPDATE crafting_orders SET status = 'settled', closed_at = clock_timestamp(), close_tx = ?, delivered = ?::jsonb,
                            event_seq = nextval('crafting_order_events')
                        WHERE id = ?""").params(tx, ContentJson.write(delivered), id).update();
                return receipt(get(id, false), account, 200);
            });
        });
    }

    StoredResponse cancel(long account, long id, String key) {
        requireEnabled();
        return idempotency.execute(account, "orders.cancel", key, Long.toString(id),
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    var row = get(id, true);
                    Instant now = now();
                    if (row.funder() != account) throw missing();
                    if (!row.status().equals("open")) throw unavailable();
                    if (row.claimedAt(now)) throw conflict("order_claimed", "A supplier holds this order until its claim lapses.");
                    if (!forge.marketAvailable(account, seq)) throw conflict("expedition_active", "Return to Sanctuary first.");
                    refund(row, seq, row.openAt(now) ? "cancelled" : "expired");
                    return receipt(get(id, false), account, 200);
                }));
    }

    /** Refunds expired orders once their guild is back in Sanctuary. */
    @Scheduled(fixedDelayString = "${luna.market.expiry-poll-ms:60000}")
    void expireDue() {
        if (!enabled) return;
        var funders = jdbc.sql("""
                SELECT DISTINCT funder_account FROM crafting_orders WHERE status = 'open' AND expires_at <= clock_timestamp()
                ORDER BY funder_account LIMIT 100""").query(Long.class).list();
        for (long funder : funders) {
            commands.withLockedAccount("expedition", funder, seq -> {
                if (!forge.marketAvailable(funder, seq)) return null;
                for (var row : jdbc.sql("""
                        SELECT * FROM crafting_orders WHERE funder_account = ? AND status = 'open' AND expires_at <= clock_timestamp()
                        ORDER BY id FOR UPDATE""").param(funder).query(CraftingOrders::order).list()) {
                    refund(row, seq, "expired");
                }
                return null;
            });
        }
    }

    private void refund(Order row, long seq, String status) {
        long funder = player(row.funder());
        long before = ledger.balance(funder);
        long tx = ledger.postMinorDust("crafting-order:" + row.id() + ":refund", "Crafting order refunded",
                List.of(new Ledger.Leg(escrow(), -row.price()), new Ledger.Leg(funder, row.price())));
        forge.orderMove(row.funder(), seq, row.id(), "refund", null, 0, ledger.balance(funder) - before);
        jdbc.sql("""
                UPDATE crafting_orders SET status = ?, closed_at = clock_timestamp(), close_tx = ?,
                    event_seq = nextval('crafting_order_events') WHERE id = ?""")
                .params(status, tx, row.id()).update();
    }

    private boolean eligible(long account, String item) {
        String recipe = gearRecipe(item);
        return recipe != null ? forge.canCraft(account, recipe) : MaterialMarket.allowed(forge.unlocked(account), item);
    }

    /** The recipe code for an orderable forged weapon or armour piece, otherwise null. */
    static String gearRecipe(String item) {
        return item.matches("canto1:forge_[vt][0-9]{2}") ? item.substring("canto1:forge_".length()).toUpperCase(Locale.ROOT) : null;
    }

    /** The public order record of contracts/ecosystem/v1 (no account IDs). */
    Map<String, Object> publicOrder(long id) {
        return publicOrder(get(id, false), now());
    }

    static Map<String, Object> publicOrder(Order row, Instant now) {
        long cut = row.price() / 40;
        var view = new LinkedHashMap<String, Object>();
        view.put("id", row.id());
        view.put("item", row.item());
        view.put("quantity", row.quantity());
        view.put("price_minor", row.price());
        view.put("net_minor", row.price() - 2 * cut);
        view.put("fee_minor", cut);
        view.put("burn_minor", cut);
        view.put("status", row.status());
        view.put("expires_at", row.expires().getEpochSecond());
        view.put("claimed", row.claimedAt(now));
        view.put("integration", row.integration());
        return view;
    }

    List<Map<String, Object>> board() {
        requireEnabled();
        Instant now = now();
        return jdbc.sql("SELECT * FROM crafting_orders WHERE status = 'open' AND expires_at > clock_timestamp() ORDER BY id LIMIT 200")
                .query(CraftingOrders::order).list().stream().map(row -> publicOrder(row, now)).toList();
    }

    /** Closed orders after a cursor, in closing order, as unsigned settlement event bodies. */
    List<Map<String, Object>> settlements(long after) {
        requireEnabled();
        Instant now = now();
        return jdbc.sql("""
                SELECT o.*, extract(epoch FROM o.closed_at)::bigint AS closed_epoch,
                    NOT EXISTS (SELECT 1 FROM wallet_links w WHERE w.account_id = o.supplier_account) AS wallet_free
                FROM crafting_orders o WHERE event_seq > ? ORDER BY event_seq LIMIT 100""").param(after)
                .query((rs, n) -> {
                    var row = order(rs, n);
                    var event = new LinkedHashMap<String, Object>();
                    event.put("type", row.status().equals("settled") ? "order.settled" : "order.refunded");
                    event.put("event_id", rs.getLong("event_seq"));
                    event.put("order", publicOrder(row, now));
                    event.put("closed_at", rs.getLong("closed_epoch"));
                    if (row.status().equals("settled")) {
                        event.put("delivered", ContentJson.read(row.delivered()));
                        event.put("supplier_wallet_free", rs.getBoolean("wallet_free"));
                    }
                    return (Map<String, Object>) event;
                }).list();
    }

    Long integrationOf(long id) {
        return get(id, false).integration();
    }

    private Order get(long id, boolean forUpdate) {
        return jdbc.sql("SELECT * FROM crafting_orders WHERE id = ?" + (forUpdate ? " FOR UPDATE" : ""))
                .param(id).query(CraftingOrders::order).optional().orElseThrow(CraftingOrders::missing);
    }

    private StoredResponse receipt(Order row, long account, int status) {
        return new StoredResponse(status, ContentJson.write(show(row, account, now())));
    }

    static Map<String, Object> show(Order row, long account, Instant now) {
        long cut = row.price() / 40;
        var view = new LinkedHashMap<String, Object>();
        view.put("id", row.id());
        view.put("item", row.item());
        view.put("quantity", row.quantity());
        view.put("price_minor", row.price());
        view.put("fee_minor", cut);
        view.put("burn_minor", cut);
        view.put("net_minor", row.price() - 2 * cut);
        view.put("status", row.status());
        view.put("expires_at", row.expires().getEpochSecond());
        view.put("claimed", row.claimedAt(now));
        if (row.claimedAt(now)) view.put("claim_expires_at", row.claimExpires().getEpochSecond());
        view.put("mine", row.funder() == account);
        view.put("supplying", row.supplier() != null && row.supplier() == account && (row.claimedAt(now) || row.status().equals("settled")));
        view.put("gear", gearRecipe(row.item()) != null);
        if (row.delivered() != null) view.put("delivered", ContentJson.read(row.delivered()));
        return view;
    }

    private Instant now() {
        return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
    }

    private long player(long account) { return ledger.open("player:" + account, "player", account); }
    private long escrow() { return ledger.open(ESCROW, "system", null); }

    private void requireEnabled() {
        if (!enabled) throw new ApiException(HttpStatus.NOT_FOUND, "orders_unavailable", "The order board is closed.");
    }

    static Order order(ResultSet rs, int ignored) throws SQLException {
        var claim = rs.getObject("claim_expires_at", OffsetDateTime.class);
        return new Order(rs.getLong("id"), rs.getLong("funder_account"), rs.getObject("supplier_account", Long.class),
                rs.getString("item_id"), rs.getInt("quantity"), rs.getLong("price_minor"), rs.getString("status"),
                rs.getObject("expires_at", OffsetDateTime.class).toInstant(), claim == null ? null : claim.toInstant(),
                rs.getString("delivered"), rs.getObject("integration_key", Long.class));
    }

    private static ApiException unavailable() { return conflict("order_unavailable", "This order is no longer open."); }
    private static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND, "order_missing", "This order does not exist."); }
    private static ApiException conflict(String code, String message) { return new ApiException(HttpStatus.CONFLICT, code, message); }

    record Order(long id, long funder, Long supplier, String item, int quantity, long price, String status, Instant expires,
                 Instant claimExpires, String delivered, Long integration) {
        boolean openAt(Instant now) { return status.equals("open") && expires.isAfter(now); }
        boolean claimedAt(Instant now) { return status.equals("open") && claimExpires != null && claimExpires.isAfter(now); }
    }
}
