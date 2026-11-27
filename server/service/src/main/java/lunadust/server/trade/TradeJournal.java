package lunadust.server.trade;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Interleaves committed bilateral effects with a company's client command log. */
@Component
public final class TradeJournal {
    public record Event(long id, long trade, long afterSequence, String effect) {}

    private final JdbcClient jdbc;

    public TradeJournal(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long tail(long account, long throughSequence) {
        return jdbc.sql("SELECT coalesce(max(id), 0) FROM sanctuary_trade_events WHERE account_id = ? AND after_seq <= ?")
                .params(account, throughSequence).query(Long.class).single();
    }

    public List<Event> through(long account, long throughSequence, long tail) {
        return jdbc.sql("""
                SELECT id, trade_id, after_seq, effect::text FROM sanctuary_trade_events
                WHERE account_id = ? AND after_seq <= ? AND id <= ? ORDER BY after_seq, id""")
                .params(account, throughSequence, tail)
                .query((rs, n) -> new Event(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getString(4))).list();
    }

    /** The caller holds the common account sequence lock and records both sides in the same transaction. */
    public void append(long account, long trade, long afterSequence, String effect) {
        jdbc.sql("INSERT INTO sanctuary_trade_events (account_id, trade_id, after_seq, effect) VALUES (?, ?, ?, ?::jsonb)")
                .params(account, trade, afterSequence, effect).update();
    }
}
