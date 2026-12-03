package lunadust.server.chain.solana;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.stereotype.Component;

/**
 * Health contributor {@code chain} (P14 OPS-01). {@code UP}: the configured cluster, program and mint answer.
 * {@code DEGRADED}: no RPC endpoint reachable; wallet-free play continues and the outbox waits. {@code OUT_OF_SERVICE}:
 * an endpoint serves another cluster or the program or mint is missing, so readiness fails and nothing is sent.
 * Probes are cached for 30 seconds to spare the public RPC.
 */
@Component("chain")
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
class ChainHealth implements HealthIndicator {

    static final Status DEGRADED = new Status("DEGRADED", "Solana RPC unreachable; wallet-free play continues");
    private final SolanaChainAdapter adapter;
    private volatile Health last;
    private volatile Instant at = Instant.EPOCH;

    ChainHealth(SolanaChainAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public Health health() {
        if (last == null || Instant.now().isAfter(at.plus(Duration.ofSeconds(30)))) {
            Map<String, Object> network = adapter.network();
            Status status = switch ((String) network.get("state")) {
                case "healthy" -> Status.UP;
                case "degraded" -> DEGRADED;
                default -> Status.OUT_OF_SERVICE;
            };
            last = Health.status(status).withDetails(network).build();
            at = Instant.now();
        }
        return last;
    }
}
