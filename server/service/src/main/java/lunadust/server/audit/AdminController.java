package lunadust.server.audit;

import java.time.LocalDate;
import java.time.ZoneOffset;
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

    @GetMapping("/admin/market/v1/daily")
    Map<String, Object> marketDay(@RequestParam LocalDate day) {
        var start = day.atStartOfDay().atOffset(ZoneOffset.UTC);
        var end = start.plusDays(1);
        long trips = jdbc.sql("""
                SELECT count(*) FROM settlements WHERE settled_at >= ? AND settled_at < ?
                AND ending IN ('partial_extraction', 'full_extraction')""").params(start, end).query(Long.class).single();
        var ore = jdbc.sql("""
                SELECT item_id, run_number, sum(quantity) AS extracted,
                    coalesce(sum(quantity) FILTER (WHERE NOT daily_allowed), 0) AS would_bind,
                    coalesce(sum(quantity) FILTER (WHERE NOT market_allowed), 0) AS bound
                FROM material_lots WHERE origin = 'extraction' AND needs_proof AND created_at >= ? AND created_at < ?
                GROUP BY item_id, run_number ORDER BY item_id, run_number""").params(start, end).query().listOfRows();
        var sales = jdbc.sql("""
                SELECT item_id, count(*) AS sales, sum(quantity) AS units, sum(price_minor) AS volume_minor
                FROM sanctuary_market_listings WHERE status = 'sold' AND closed_at >= ? AND closed_at < ?
                GROUP BY item_id ORDER BY item_id""").params(start, end).query().listOfRows();
        return Map.of("day_utc", day.toString(), "valid_extractions", trips, "minerals", ore, "sales", sales);
    }
}
