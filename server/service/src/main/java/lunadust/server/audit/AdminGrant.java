package lunadust.server.audit;

import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Grants the admin role from the server command line only (owner decision on #87); there is no HTTP grant.
 * Usage: {@code java -jar luna-dust-service.jar --spring.main.web-application-type=none --luna.admin.grant=<email>}.
 */
@Component
public class AdminGrant implements ApplicationRunner {

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final AuditLog audit;
    private final String email;

    AdminGrant(JdbcClient jdbc, TransactionTemplate tx, AuditLog audit, @Value("${luna.admin.grant:}") String email) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.audit = audit;
        this.email = email;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!email.isBlank()) {
            grant(email);
        }
    }

    public void grant(String accountEmail) {
        tx.executeWithoutResult(s -> {
            Long id = jdbc.sql("""
                    UPDATE accounts SET roles = array_append(roles, 'ADMIN')
                    WHERE lower(email) = lower(?) AND NOT ('ADMIN' = ANY(roles)) RETURNING id""")
                    .param(accountEmail).query(Long.class).optional()
                    .or(() -> jdbc.sql("SELECT id FROM accounts WHERE lower(email) = lower(?)").param(accountEmail).query(Long.class).optional())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "account_not_found", "No account with this email."));
            audit.record(null, "admin.granted", "account:" + id);
        });
    }
}
