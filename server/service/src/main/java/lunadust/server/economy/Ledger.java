package lunadust.server.economy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lunadust.server.web.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Generic double-entry ledger (ADR-06, #86). Whole-unit and precise LD callers share the same balances.
 *
 * <p>Invariants: every transaction has at least two non-zero legs that sum to zero; player balances never go negative
 * (database CHECK, checked under row locks); a transaction key is applied at most once; corrections are reversal
 * transactions, never edits (append-only triggers). {@link #reconcile()} re-derives every balance from the entries.
 * Called inside an existing transaction (for example an {@code Idempotency} effect), a post joins it.
 */
@Service
public class Ledger {

    public record Leg(long accountId, long amount) {}
    public record Discrepancy(String kind, long id, BigDecimal difference) {
        public Discrepancy(String kind, long id, long difference) {
            this(kind, id, BigDecimal.valueOf(difference));
        }

        public Discrepancy {
            difference = difference.stripTrailingZeros();
        }
    }
    private record Amount(long accountId, BigDecimal units) {}

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public Ledger(JdbcClient jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** Opens an account, or returns the existing one with the same code. {@code kind} is {@code player} or {@code system}. */
    public long open(String code, String kind, Long ownerAccountId) {
        return open(code, kind, ownerAccountId, "luna_dust");
    }

    public long open(String code, String kind, Long ownerAccountId, String currency) {
        if (!List.of("luna_dust", "gold").contains(currency)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_currency", "Unsupported currency.");
        }
        return jdbc.sql("""
                WITH created AS (
                    INSERT INTO ledger_accounts (code, kind, owner_account_id, currency) VALUES (?, ?, ?, ?)
                    ON CONFLICT (code) DO NOTHING RETURNING id)
                SELECT id FROM created UNION ALL SELECT id FROM ledger_accounts
                WHERE code = ? AND kind = ? AND owner_account_id IS NOT DISTINCT FROM ? AND currency = ? LIMIT 1""")
                .params(code, kind, ownerAccountId, currency, code, kind, ownerAccountId, currency)
                .query(Long.class).optional().orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                        "ledger_account_conflict", "Account code is already assigned to another account."));
    }

    /** Posts a balanced transaction once per key and returns its ID; a repeated key returns the first transaction's ID. */
    public long post(String key, String memo, List<Leg> legs) {
        long sum = 0;
        for (Leg leg : legs) {
            try {
                sum = Math.addExact(sum, leg.amount());
            } catch (ArithmeticException e) {
                throw unbalanced("The legs overflow a 64-bit amount.");
            }
        }
        if (sum != 0) throw unbalanced("A transaction must sum to zero.");
        return post(key, memo, legs.stream()
                .map(leg -> new Amount(leg.accountId(), BigDecimal.valueOf(leg.amount()))).toList(), null, null);
    }

    /** Posts LD in millionths while keeping all balances in the same ledger. */
    public long postMinorDust(String key, String memo, List<Leg> legs) {
        return post(key, memo, legs.stream()
                .map(leg -> new Amount(leg.accountId(), BigDecimal.valueOf(leg.amount(), 6))).toList(), null, "luna_dust");
    }

    /** Reverses a transaction with a new, opposite transaction. The original stays unchanged. */
    public long reverse(long transactionId, String key) {
        List<Amount> original = jdbc.sql("SELECT account_id, amount FROM ledger_entries WHERE transaction_id = ? ORDER BY id")
                .param(transactionId).query((rs, n) -> new Amount(rs.getLong(1), rs.getBigDecimal(2).negate())).list();
        if (original.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ledger_transaction_not_found", "No such ledger transaction.");
        }
        return post(key, "reversal of " + transactionId, original, transactionId, null);
    }

    public long balance(long accountId) {
        return exactBalance(accountId).setScale(0, RoundingMode.DOWN).longValueExact();
    }

    public BigDecimal exactBalance(long accountId) {
        return jdbc.sql("SELECT balance FROM ledger_accounts WHERE id = ?").param(accountId).query(BigDecimal.class).optional()
                .orElseThrow(Ledger::accountNotFound);
    }

    /** Every account whose balance differs from the sum of its entries, and every transaction that does not sum to zero. */
    public List<Discrepancy> reconcile() {
        return jdbc.sql("""
                SELECT 'account', a.id, a.balance - coalesce(sum(e.amount), 0)
                FROM ledger_accounts a LEFT JOIN ledger_entries e ON e.account_id = a.id
                GROUP BY a.id HAVING a.balance <> coalesce(sum(e.amount), 0)
                UNION ALL
                SELECT 'transaction', transaction_id, sum(amount) FROM ledger_entries
                GROUP BY transaction_id HAVING sum(amount) <> 0 OR count(*) < 2""")
                .query((rs, n) -> new Discrepancy(rs.getString(1), rs.getLong(2), rs.getBigDecimal(3))).list();
    }

    private long post(String key, String memo, List<Amount> legs, Long reversalOf, String requiredCurrency) {
        if (key == null || key.isEmpty() || key.length() > 128) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A ledger key of 1 to 128 characters is required.");
        }
        var sum = legs.stream().map(Amount::units).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (legs.size() < 2 || sum.signum() != 0 || legs.stream().anyMatch(leg -> leg.units().signum() == 0)) {
            throw unbalanced("A transaction needs at least two legs that sum to zero.");
        }
        return tx.execute(s -> {
            // Blocks behind a concurrent post with the same key, then finds it committed.
            Optional<Long> created = jdbc.sql("""
                    INSERT INTO ledger_transactions (idempotency_key, reversal_of, memo) VALUES (?, ?, ?)
                    ON CONFLICT (idempotency_key) DO NOTHING RETURNING id""").params(key, reversalOf, memo)
                    .query(Long.class).optional();
            if (created.isEmpty()) {
                return jdbc.sql("SELECT id FROM ledger_transactions WHERE idempotency_key = ?").param(key).query(Long.class).single();
            }
            List<Long> ids = legs.stream().map(Amount::accountId).distinct().sorted(Comparator.naturalOrder()).toList();
            // Lock in ID order so concurrent posts on overlapping accounts cannot deadlock.
            List<Long> locked = jdbc.sql("SELECT id FROM ledger_accounts WHERE id = ANY(?) ORDER BY id FOR UPDATE")
                    .param(ids.toArray(Long[]::new)).query(Long.class).list();
            if (locked.size() != ids.size()) {
                throw accountNotFound();
            }
            var currencies = jdbc.sql("SELECT DISTINCT currency FROM ledger_accounts WHERE id = ANY(?)")
                    .param(ids.toArray(Long[]::new)).query(String.class).list();
            if (currencies.size() != 1 || requiredCurrency != null && !requiredCurrency.equals(currencies.getFirst())) {
                throw unbalanced("A transaction cannot mix currencies.");
            }
            for (Amount leg : legs) {
                jdbc.sql("INSERT INTO ledger_entries (transaction_id, account_id, amount) VALUES (?, ?, ?)")
                        .params(created.get(), leg.accountId(), leg.units()).update();
                try {
                    jdbc.sql("UPDATE ledger_accounts SET balance = balance + ? WHERE id = ?").params(leg.units(), leg.accountId()).update();
                } catch (DataIntegrityViolationException e) {
                    if (String.valueOf(e.getMessage()).contains("player_balance_non_negative")) {
                        throw new ApiException(HttpStatus.CONFLICT, "insufficient_funds", "A player balance cannot go below zero.");
                    }
                    throw e;
                }
            }
            return created.get();
        });
    }

    private static ApiException unbalanced(String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "ledger_unbalanced", detail);
    }

    private static ApiException accountNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ledger_account_not_found", "No such ledger account.");
    }
}
