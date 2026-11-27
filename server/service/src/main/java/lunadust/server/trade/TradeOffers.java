package lunadust.server.trade;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lunadust.content.ContentJson;
import lunadust.server.sanctuary.Sanctuary.TradePresence;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Durable invitation and offer state. Final writes join the caller's account locks and authority transaction. */
@Component
final class TradeOffers {
    private static final String SELECT = """
            SELECT id, sender_id, recipient_id, sender_visit, recipient_visit, revision, phase, sender_confirmed, recipient_confirmed,
                   sender_offer::text, recipient_offer::text, invalid_reason
            FROM sanctuary_trades WHERE (sender_id = ? OR recipient_id = ?)""";

    record Entry(long id, TradeConfirmation.Offer offer, TradePresence presence) {
        Entry withOffer(TradeConfirmation.Offer next) { return new Entry(id, next, presence); }
    }

    private final JdbcClient jdbc;

    TradeOffers(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long invite(long sender, long recipient, TradePresence presence) {
        TradeOffer invited = TradeOffer.invite(sender, recipient);
        return jdbc.sql("INSERT INTO sanctuary_trades (sender_id, recipient_id, sender_visit, recipient_visit) VALUES (?, ?, ?, ?) RETURNING id")
                .params(invited.sender(), invited.recipient(), presence.senderVisit(), presence.recipientVisit()).query(Long.class).single();
    }

    Optional<Entry> current(long id, long account) {
        return jdbc.sql(SELECT + " AND id = ?").params(account, account, id).query(TradeOffers::read).optional();
    }

    Optional<Entry> lock(long id, long account) {
        return jdbc.sql(SELECT + " AND id = ? FOR UPDATE").params(account, account, id).query(TradeOffers::read).optional();
    }

    List<Entry> active(long account) {
        return jdbc.sql(SELECT + " AND phase IN ('invited', 'open') ORDER BY id")
                .params(account, account).query(TradeOffers::read).list();
    }

    List<Entry> recent(long account) {
        return jdbc.sql(SELECT + " AND phase IN ('committed', 'invalidated', 'cancelled') ORDER BY id DESC LIMIT 10")
                .params(account, account).query(TradeOffers::read).list();
    }

    void update(Entry current, TradeConfirmation.Offer next) {
        TradeOffer before = current.offer().status();
        TradeOffer after = next.status();
        if (before.sender() != after.sender() || before.recipient() != after.recipient()) {
            throw new IllegalArgumentException("Offer participants are immutable");
        }
        var reason = after.invalidReason() == null ? null : token(after.invalidReason());
        int rows = jdbc.sql("""
                UPDATE sanctuary_trades SET revision = ?, phase = ?, sender_confirmed = ?, recipient_confirmed = ?,
                     sender_offer = ?::jsonb, recipient_offer = ?::jsonb, invalid_reason = ?
                WHERE id = ? AND revision = ? AND phase = ? AND sender_confirmed = ? AND recipient_confirmed = ?""")
                .param(after.revision()).param(token(after.status())).param(after.senderConfirmed()).param(after.recipientConfirmed())
                .param(encode(next.sender())).param(encode(next.recipient())).param(reason)
                .param(current.id()).param(before.revision()).param(token(before.status()))
                .param(before.senderConfirmed()).param(before.recipientConfirmed()).update();
        if (rows != 1) throw new IllegalStateException("Trade changed before persistence");
    }

    private static Entry read(ResultSet row, int number) throws SQLException {
        String reason = row.getString("invalid_reason");
        TradeOffer status = new TradeOffer(row.getLong("sender_id"), row.getLong("recipient_id"), row.getLong("revision"),
                TradeOffer.Status.valueOf(row.getString("phase").toUpperCase(Locale.ROOT)), row.getBoolean("sender_confirmed"),
                row.getBoolean("recipient_confirmed"), reason == null ? null : TradeOffer.InvalidReason.valueOf(reason.toUpperCase(Locale.ROOT)));
        return new Entry(row.getLong("id"), new TradeConfirmation.Offer(status,
                TradeWire.contribution(ContentJson.read(row.getString("sender_offer"))),
                TradeWire.contribution(ContentJson.read(row.getString("recipient_offer")))),
                new TradePresence(row.getLong("sender_visit"), row.getLong("recipient_visit")));
    }

    private static String encode(TradeExchange.Contribution lines) {
        return ContentJson.write(Map.of("gear", lines.gear().stream().sorted().toList(), "ld", lines.dust(),
                "supplies", lines.supplies().entrySet().stream().sorted(Map.Entry.comparingByKey())
                        .map(line -> Map.of("item_id", line.getKey(), "quantity", line.getValue())).toList()));
    }

    private static String token(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
