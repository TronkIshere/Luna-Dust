package lunadust.server.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import lunadust.server.TestDatabase;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestDatabase.class)
class MigrationTest {

    @Autowired Flyway flyway;
    @Autowired JdbcClient jdbc;

    @Test
    void migrationsApplyFromAnEmptyDatabaseAndValidate() {
        assertTrue(flyway.info().applied().length > 0);
        for (var migration : flyway.info().all()) {
            assertEquals(MigrationState.SUCCESS, migration.getState(), migration.getScript());
        }
        flyway.validate();
        assertEquals(0, flyway.migrate().migrationsExecuted, "a second run must be a no-op roll-forward");
        List<String> tables = jdbc.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'")
                .query(String.class).list();
        assertTrue(tables.containsAll(List.of("accounts", "audit_log", "idempotency_records", "sequenced_resources",
                "command_log", "ledger_accounts", "ledger_transactions", "ledger_entries")), tables.toString());
    }

    @Test
    void appendOnlyTablesRejectUpdateDeleteAndTruncate() {
        long account = jdbc.sql("INSERT INTO accounts (email, password_hash) VALUES ('ao@example.test', 'x') RETURNING id")
                .query(Long.class).single();
        jdbc.sql("INSERT INTO audit_log (actor_account_id, action) VALUES (?, 'test')").param(account).update();
        long tx = jdbc.sql("INSERT INTO ledger_transactions (idempotency_key) VALUES ('ao-1') RETURNING id")
                .query(Long.class).single();
        long ledgerAccount = jdbc.sql("INSERT INTO ledger_accounts (code, kind) VALUES ('ao-system', 'system') RETURNING id")
                .query(Long.class).single();
        jdbc.sql("INSERT INTO ledger_entries (transaction_id, account_id, amount) VALUES (?, ?, 5)")
                .params(tx, ledgerAccount).update();
        jdbc.sql("INSERT INTO sequenced_resources (resource_type, resource_id) VALUES ('t', 'ao')").update();
        jdbc.sql("INSERT INTO command_log (resource_type, resource_id, seq, command, response) VALUES ('t', 'ao', 1, '{}', '{}')").update();
        jdbc.sql("INSERT INTO world_modifier_activations (region) VALUES ('ao')").update();

        Map<String, String> updates = Map.of(
                "audit_log", "UPDATE audit_log SET action = 'changed'",
                "ledger_transactions", "UPDATE ledger_transactions SET memo = 'changed'",
                "ledger_entries", "UPDATE ledger_entries SET amount = 6",
                "command_log", "UPDATE command_log SET response = '{\"changed\":true}'",
                "world_modifier_activations", "UPDATE world_modifier_activations SET region = 'changed'");
        updates.forEach((table, update) -> {
            assertProtected(update);
            assertProtected("DELETE FROM " + table);
            assertProtected("TRUNCATE " + table + " CASCADE");
        });
    }

    @Test
    void deleteFreeTablesAllowStatusChangesButNotDeletes() {
        jdbc.sql("INSERT INTO accounts (email, password_hash) VALUES ('nd@example.test', 'x')").update();
        assertEquals(1, jdbc.sql("UPDATE accounts SET status = 'disabled' WHERE email = 'nd@example.test'").update());
        jdbc.sql("INSERT INTO ledger_accounts (code, kind) VALUES ('nd-system', 'system')").update();
        jdbc.sql("INSERT INTO sequenced_resources (resource_type, resource_id) VALUES ('t', 'nd')").update();
        for (String table : List.of("accounts", "ledger_accounts", "sequenced_resources")) {
            assertProtected("DELETE FROM " + table);
            assertProtected("TRUNCATE " + table + " CASCADE");
        }
    }

    @Test
    void playerBalanceCannotGoNegative() {
        DataAccessException e = assertThrows(DataAccessException.class, () -> jdbc
                .sql("INSERT INTO ledger_accounts (code, kind, balance) VALUES ('neg-player', 'player', -1)").update());
        assertTrue(e.getMessage().contains("player_balance_non_negative"), e.getMessage());
    }

    private void assertProtected(String sql) {
        DataAccessException e = assertThrows(DataAccessException.class, () -> jdbc.sql(sql).update(), sql);
        assertTrue(e.getMessage().contains("is not allowed"), sql + " -> " + e.getMessage());
    }
}
