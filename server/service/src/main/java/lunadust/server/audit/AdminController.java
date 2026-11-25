package lunadust.server.audit;

import java.util.List;
import java.util.Map;
import lunadust.server.economy.Ledger;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin endpoints: ROLE_ADMIN only (SecurityConfig) and audited by {@link AdminAudit}. Live-ops tooling is P6/P8. */
@RestController
class AdminController {

    private final JdbcClient jdbc;
    private final Ledger ledger;

    AdminController(JdbcClient jdbc, Ledger ledger) {
        this.jdbc = jdbc;
        this.ledger = ledger;
    }

    @GetMapping("/admin/audit")
    List<Map<String, Object>> audit(@RequestParam(defaultValue = "50") int limit) {
        return jdbc.sql("""
                SELECT id::text AS id, at, actor_account_id::text AS actor, action, subject, details::text AS details
                FROM audit_log ORDER BY id DESC LIMIT ?""").param(Math.clamp(limit, 1, 500)).query().listOfRows();
    }

    @GetMapping("/admin/ledger/reconciliation")
    Map<String, Object> reconciliation() {
        List<Ledger.Discrepancy> discrepancies = ledger.reconcile();
        return Map.of("discrepancies", discrepancies, "count", discrepancies.size());
    }
}
