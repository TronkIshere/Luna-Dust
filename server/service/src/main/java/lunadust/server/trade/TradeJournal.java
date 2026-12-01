package lunadust.server.trade;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Interleaves committed trade and co-op company effects with the client command log. */
@Component
public final class TradeJournal {
    public record Event(long id, long trade, long afterSequence, String effect, String type) {}

    private final JdbcClient jdbc;

    public TradeJournal(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long tail(long account, long throughSequence) {
        return jdbc.sql("""
                SELECT greatest(
                    (SELECT coalesce(max(id), 0) FROM sanctuary_trade_events WHERE account_id = ? AND after_seq <= ?),
                    (SELECT coalesce(max(id), 0) FROM coop_company_settlements WHERE account_id = ? AND after_seq <= ?),
                    (SELECT coalesce(max(id), 0) FROM fallen_recovery_effects WHERE account_id = ? AND after_seq <= ?),
                    (SELECT coalesce(max(id), 0) FROM bounty_payouts WHERE account_id = ? AND after_seq <= ?),
                    (SELECT coalesce(max(id), 0) FROM item_lock_events WHERE account_id = ? AND after_seq <= ?),
                    (SELECT coalesce(max(id), 0) FROM provision_purchases WHERE account_id = ? AND after_seq <= ?),
                    (SELECT coalesce(max(id), 0) FROM forge_inventory_events WHERE account_id = ? AND after_seq <= ?))""")
                .params(account, throughSequence, account, throughSequence, account, throughSequence, account, throughSequence,
                        account, throughSequence, account, throughSequence, account, throughSequence).query(Long.class).single();
    }

    public List<Event> through(long account, long throughSequence, long tail) {
        return jdbc.sql("""
                SELECT id, trade_id, after_seq, effect::text, 'trade' AS type FROM sanctuary_trade_events
                WHERE account_id = ? AND after_seq <= ? AND id <= ?
                UNION ALL
                SELECT id, 0, after_seq, effect::text, 'coop' FROM coop_company_settlements
                WHERE account_id = ? AND after_seq <= ? AND id <= ?
                UNION ALL
                SELECT id, 0, after_seq, effect::text, 'recovery' FROM fallen_recovery_effects
                WHERE account_id = ? AND after_seq <= ? AND id <= ?
                UNION ALL
                SELECT id, 0, after_seq, jsonb_build_object('dust_delta', CASE WHEN currency='luna_dust' THEN amount ELSE 0 END)::text, 'bounty' FROM bounty_payouts
                WHERE account_id = ? AND after_seq <= ? AND id <= ?
                UNION ALL
                SELECT id, 0, after_seq, effect::text, 'item_lock' FROM item_lock_events
                WHERE account_id = ? AND after_seq <= ? AND id <= ?
                UNION ALL
                SELECT id, 0, after_seq, effect::text, 'purchase' FROM provision_purchases
                WHERE account_id = ? AND after_seq <= ? AND id <= ?
                UNION ALL
                SELECT id, 0, after_seq, effect::text, 'forge' FROM forge_inventory_events
                WHERE account_id = ? AND after_seq <= ? AND id <= ? ORDER BY after_seq, id""")
                .params(account, throughSequence, tail, account, throughSequence, tail, account, throughSequence, tail,
                        account, throughSequence, tail, account, throughSequence, tail, account, throughSequence, tail,
                        account, throughSequence, tail)
                .query((rs, n) -> new Event(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getString(4), rs.getString(5))).list();
    }

    /** The caller holds the common account sequence lock and records both sides in the same transaction. */
    public void append(long account, long trade, long afterSequence, String effect) {
        jdbc.sql("INSERT INTO sanctuary_trade_events (account_id, trade_id, after_seq, effect) VALUES (?, ?, ?, ?::jsonb)")
                .params(account, trade, afterSequence, effect).update();
    }
}
