package lunadust.server.forge;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

@Service
class MaterialMarket {
    static final long MAX_PRICE = 100_000_000_000_000L;
    private static final Set<String> REGIONAL = Set.of("bone_calcite", "moon_echo_silver", "tide_shell_stone",
            "deep_anchor_stone", "azure_crystal");
    private static final Set<String> GENERAL = Set.of("tin", "zinc", "nickel", "manganese", "borax", "limestone",
            "rock_salt", "quartz", "mica", "garnet", "flint", "volcanic_stone");
    private static final Set<String> SUPPLIES = Set.of("l13", "s03", "s04", "s05", "s06", "d01", "d03", "d04",
            "d05", "d06", "d07", "d08", "d09", "d10");

    private final JdbcClient jdbc;
    private final Forge forge;
    private final MaterialLots lots;
    private final Ledger ledger;
    private final Idempotency idempotency;
    private final SequencedCommands commands;
    private final boolean enabled;

    MaterialMarket(JdbcClient jdbc, Forge forge, MaterialLots lots, Ledger ledger, Idempotency idempotency, SequencedCommands commands,
                   @Value("${luna.market.enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.forge = forge;
        this.lots = lots;
        this.ledger = ledger;
        this.idempotency = idempotency;
        this.commands = commands;
        this.enabled = enabled;
    }

    Map<String, Object> view(long account) {
        requireEnabled();
        return commands.withLockedAccount("expedition", account, seq -> {
            expireLocked(account, seq);
            var gates = forge.unlocked(account);
            boolean available = forge.marketAvailable(account, seq);
            if (available) forge.syncMarketLots(account, seq);
            var sellable = available ? lots.sellable(account) : Map.<String, Long>of();
            var stock = sellable.entrySet().stream().filter(entry -> allowed(gates, entry.getKey()))
                    .map(entry -> Map.<String, Object>of("item", entry.getKey(), "quantity", entry.getValue())).toList();
            var open = jdbc.sql("""
                    SELECT * FROM sanctuary_market_listings listing WHERE status = 'open' AND expires_at > clock_timestamp()
                        AND EXISTS (SELECT 1 FROM material_listing_lots WHERE listing_id = listing.id)
                    ORDER BY price_minor::numeric / quantity, id LIMIT 200""").query(MaterialMarket::listing).list();
            var mine = jdbc.sql("SELECT * FROM sanctuary_market_listings WHERE seller_account = ? OR buyer_account = ? ORDER BY id DESC LIMIT 80")
                    .params(account, account).query(MaterialMarket::listing).list();
            return Map.of("balance", decimal(ledger.exactBalance(player(account))), "smith", gates.contains("smith"),
                    "stock", stock, "stock_lots", available ? lots.stock(account) : List.of(), "now", now().getEpochSecond(),
                    "listings", open.stream().map(row -> show(row, account, gates)).toList(),
                    "history", mine.stream().map(row -> show(row, account, gates)).toList());
        });
    }

    StoredResponse list(long account, String item, int quantity, long price, String key) {
        requireEnabled();
        return idempotency.execute(account, "market.list", key, ContentJson.write(List.of(item, quantity, price)),
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    expireLocked(account, seq);
                    var gates = forge.unlocked(account);
                    if (!allowed(gates, item)) throw conflict("market_item_locked", "This item cannot be listed by this account.");
                    if (!forge.marketAvailable(account, seq)) throw conflict("expedition_active", "Return to Sanctuary first.");
                    long open = jdbc.sql("SELECT count(*) FROM sanctuary_market_listings WHERE seller_account = ? AND status = 'open'")
                            .param(account).query(Long.class).single();
                    if (open >= 30) throw conflict("market_listing_limit", "The account already has 30 open lots.");
                    forge.syncMarketLots(account, seq);
                    long stock = lots.sellable(account).getOrDefault(item, 0L);
                    if (stock < quantity) throw conflict("market_stock_unavailable", "Insufficient eligible stock.");
                    var row = jdbc.sql("""
                            WITH issued AS (SELECT clock_timestamp() AS instant)
                            INSERT INTO sanctuary_market_listings (seller_account, item_id, quantity, price_minor, posted_at, expires_at)
                            SELECT ?, ?, ?, ?, instant, instant + interval '24 hours' FROM issued RETURNING *""")
                            .params(account, item, quantity, price).query(MaterialMarket::listing).single();
                    lots.reserve(account, row.id(), item, quantity);
                    forge.marketMove(account, seq, row.id(), "hold", item, -quantity, 0);
                    return receipt(row, account, gates, 201);
                }));
    }

    StoredResponse buy(long account, long id, long expectedPrice, String key) {
        requireEnabled();
        return idempotency.execute(account, "market.buy", key, id + "/" + expectedPrice, () -> {
            var target = get(id, false);
            if (target.seller() == account) throw conflict("market_own_listing", "You own this lot.");
            return commands.withLockedAccounts("expedition", account, target.seller(), (buyerSeq, sellerSeq) -> {
                var row = get(id, true);
                if (!row.openAt(now()) || row.price() != expectedPrice)
                    throw conflict("market_listing_unavailable", "This lot is no longer available at the quoted price.");
                if (!lots.hasReservation(id)) throw conflict("market_legacy_listing", "Ask the seller to cancel this older lot.");
                var gates = forge.unlocked(account);
                if (!allowed(gates, row.item())) throw conflict("market_item_locked", "The account has not unlocked this item tier.");
                if (!forge.marketAvailable(account, buyerSeq)) throw conflict("expedition_active", "Return to Sanctuary first.");
                forge.syncMarketLots(account, buyerSeq);
                long buyer = player(account);
                long seller = player(row.seller());
                long buyerBefore = ledger.balance(buyer);
                long sellerBefore = ledger.balance(seller);
                long halfFee = row.price() / 40;
                long fee = ledger.open("system:materials-market-fees", "system", null);
                long burn = ledger.open("system:materials-market-burn", "system", null);
                long tx = ledger.postMinorDust("materials-market:" + id, "Sanctuary material sale",
                        List.of(new Ledger.Leg(buyer, -row.price()), new Ledger.Leg(seller, row.price() - 2 * halfFee),
                                new Ledger.Leg(fee, halfFee), new Ledger.Leg(burn, halfFee)));
                // The existing company journal exposes whole LD. Carry only the change in that view.
                forge.marketMove(account, buyerSeq, id, "purchase", row.item(), row.quantity(), ledger.balance(buyer) - buyerBefore);
                forge.marketMove(row.seller(), sellerSeq, id, "sale", row.item(), 0, ledger.balance(seller) - sellerBefore);
                lots.receive(account, id);
                var sold = jdbc.sql("""
                        UPDATE sanctuary_market_listings SET status = 'sold', closed_at = clock_timestamp(),
                            buyer_account = ?, ledger_tx = ? WHERE id = ? RETURNING *""")
                        .params(account, tx, id).query(MaterialMarket::listing).single();
                return receipt(sold, account, gates, 200);
            });
        });
    }

    StoredResponse cancel(long account, long id, String key) {
        requireEnabled();
        return idempotency.execute(account, "market.cancel", key, Long.toString(id),
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    var row = get(id, true);
                    if (row.seller() != account) throw missing();
                    if (!row.status().equals("open")) throw conflict("market_listing_unavailable", "This lot is already closed.");
                    if (!forge.marketAvailable(account, seq)) throw conflict("expedition_active", "Return to Sanctuary first.");
                    forge.syncMarketLots(account, seq);
                    var closed = release(row, seq, row.openAt(now()) ? "cancelled" : "expired");
                    return receipt(closed, account, forge.unlocked(account), 200);
                }));
    }

    @Scheduled(fixedDelayString = "${luna.market.expiry-poll-ms:60000}")
    void expireDue() {
        if (!enabled) return;
        var sellers = jdbc.sql("""
                SELECT DISTINCT seller_account FROM sanctuary_market_listings
                WHERE status = 'open' AND expires_at <= clock_timestamp() ORDER BY seller_account LIMIT 100""")
                .query(Long.class).list();
        for (long seller : sellers) {
            commands.withLockedAccount("expedition", seller, seq -> {
                expireLocked(seller, seq);
                return null;
            });
        }
    }

    private void expireLocked(long account, long seq) {
        var rows = jdbc.sql("""
                SELECT * FROM sanctuary_market_listings WHERE seller_account = ? AND status = 'open'
                AND expires_at <= clock_timestamp() ORDER BY id FOR UPDATE""")
                .param(account).query(MaterialMarket::listing).list();
        // Buying stops at expires_at. Bank the return after field supplies have been accounted for.
        if (rows.isEmpty() || !forge.marketAvailable(account, seq)) return;
        forge.syncMarketLots(account, seq);
        for (var row : rows) release(row, seq, "expired");
    }

    private Listing release(Listing row, long seq, String status) {
        forge.marketMove(row.seller(), seq, row.id(), "return", row.item(), row.quantity(), 0);
        lots.receive(row.seller(), row.id());
        return jdbc.sql("""
                UPDATE sanctuary_market_listings SET status = ?, closed_at = clock_timestamp() WHERE id = ? RETURNING *""")
                .params(status, row.id()).query(MaterialMarket::listing).single();
    }

    private Listing get(long id, boolean forUpdate) {
        return jdbc.sql("SELECT * FROM sanctuary_market_listings WHERE id = ?" + (forUpdate ? " FOR UPDATE" : ""))
                .param(id).query(MaterialMarket::listing).optional().orElseThrow(MaterialMarket::missing);
    }

    Map<String, Object> trace(long account, long id) {
        requireEnabled();
        var row = get(id, false);
        if (row.seller() != account && !Long.valueOf(account).equals(row.buyer()) && !row.openAt(now())) throw missing();
        return lots.trace(id);
    }

    private Instant now() {
        return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
    }

    private long player(long account) {
        return ledger.open("player:" + account, "player", account);
    }

    private void requireEnabled() {
        if (!enabled) throw new ApiException(HttpStatus.NOT_FOUND, "market_unavailable", "The materials market is closed.");
    }

    private static boolean allowed(Set<String> gates, String item) {
        if (!gates.contains("smith")) return false;
        int tier = mineralTier(item);
        return tier == 2 || tier == 3 && gates.size() > 2 || marketSupply(item);
    }

    static int mineralTier(String item) {
        if (!item.startsWith("canto1:mineral_")) return 0;
        String mineral = item.substring("canto1:mineral_".length());
        if (GENERAL.contains(mineral)) return 2;
        return REGIONAL.contains(mineral) ? 3 : 0;
    }

    static boolean marketSupply(String item) {
        return item.startsWith("canto1:forge_") && SUPPLIES.contains(item.substring("canto1:forge_".length()));
    }

    private static StoredResponse receipt(Listing row, long account, Set<String> gates, int status) {
        return new StoredResponse(status, ContentJson.write(show(row, account, gates)));
    }

    private static Map<String, Object> show(Listing row, long account, Set<String> gates) {
        long cut = row.price() / 40;
        return Map.ofEntries(Map.entry("id", row.id()), Map.entry("item", row.item()), Map.entry("quantity", row.quantity()),
                Map.entry("price_minor", row.price()), Map.entry("burn_minor", cut), Map.entry("fee_minor", cut),
                Map.entry("net_minor", row.price() - 2 * cut), Map.entry("status", row.status()),
                Map.entry("posted_at", row.posted().getEpochSecond()), Map.entry("expires_at", row.expires().getEpochSecond()),
                Map.entry("mine", row.seller() == account), Map.entry("buyable", row.seller() != account && allowed(gates, row.item())));
    }

    private static String decimal(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }

    private static Listing listing(ResultSet rs, int ignored) throws SQLException {
        return new Listing(rs.getLong("id"), rs.getLong("seller_account"), rs.getObject("buyer_account", Long.class),
                rs.getString("item_id"), rs.getInt("quantity"),
                rs.getLong("price_minor"), rs.getString("status"), rs.getObject("posted_at", OffsetDateTime.class).toInstant(),
                rs.getObject("expires_at", OffsetDateTime.class).toInstant());
    }

    private static ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "market_listing_missing", "This lot does not exist.");
    }

    private static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    private record Listing(long id, long seller, Long buyer, String item, int quantity, long price, String status, Instant posted, Instant expires) {
        boolean openAt(Instant now) {
            return status.equals("open") && expires.isAfter(now);
        }
    }
}
