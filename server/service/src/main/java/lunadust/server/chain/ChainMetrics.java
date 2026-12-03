package lunadust.server.chain;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * P14 OPS-01 alert inputs: age of the oldest unfinished outbox intent and the open problems in the latest
 * reconciliation report ({@code server/ops/alerts.yml}).
 */
@Component
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
class ChainMetrics {

    ChainMetrics(JdbcClient jdbc, MeterRegistry meters) {
        Gauge.builder("luna.chain.outbox.oldest", () -> jdbc.sql("""
                SELECT coalesce(extract(epoch FROM now() - min(created_at)), 0) FROM chain_outbox
                WHERE status IN ('created','submitting','submitted','confirmed','unknown')""").query(Double.class).single())
                .baseUnit("seconds").description("Age of the oldest unfinished chain intent").register(meters);
        Gauge.builder("luna.chain.reconciliation.mismatches", () -> jdbc.sql("""
                SELECT coalesce((SELECT mismatches FROM chain_reconciliations ORDER BY id DESC LIMIT 1), 0)""").query(Double.class).single())
                .description("Open problems in the latest chain reconciliation report").register(meters);
    }
}
