package lunadust.server.audit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Append-only audit records (#87). Rows cannot be updated, deleted or truncated (database triggers, SQLSTATE LD001).
 * A record written inside a transaction commits or rolls back with it.
 */
@Service
public class AuditLog {

    private final JdbcClient jdbc;

    public AuditLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** {@code actor} is the account that acted, or null for the system; {@code detailsJson} is a JSON object. */
    public void record(Long actor, String action, String subject, String detailsJson) {
        jdbc.sql("INSERT INTO audit_log (actor_account_id, action, subject, details) VALUES (?, ?, ?, ?::jsonb)")
                .params(actor, action, subject, detailsJson == null ? "{}" : detailsJson).update();
    }

    public void record(Long actor, String action, String subject) {
        record(actor, action, subject, null);
    }
}
