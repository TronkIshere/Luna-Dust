package lunadust.server.forge;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Third-party access (P13 §6.4, contracts/ecosystem/v1). Public reads need no credentials; an integration key may only
 * fund orders from its owner's treasury within its limit and cancel the orders it created.
 */
@RestController
class IntegrationController {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcClient jdbc;
    private final CraftingOrders orders;
    private final Attestations attestations;
    private final Ledger ledger;

    IntegrationController(JdbcClient jdbc, CraftingOrders orders, Attestations attestations, Ledger ledger) {
        this.jdbc = jdbc;
        this.orders = orders;
        this.attestations = attestations;
        this.ledger = ledger;
    }

    private record Key(long id, long account, long limit) {}

    // --- Account holder: manage keys (session token) ---

    @PostMapping("/integrations/v1/keys")
    ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal Jwt token, @RequestBody String body) {
        var data = object(body);
        if (!(data.get("name") instanceof String name) || name.isBlank() || name.length() > 60
                || !(data.get("limit_minor") instanceof Long limit) || limit < 10_000L || limit > MaterialMarket.MAX_PRICE) throw invalid();
        byte[] secret = new byte[32];
        RANDOM.nextBytes(secret);
        String key = "ldk_" + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        long id = jdbc.sql("INSERT INTO integration_keys (account_id, name, key_hash, limit_minor) VALUES (?, ?, ?, ?) RETURNING id")
                .params(Long.parseLong(token.getSubject()), name.strip(), hash(key), limit).query(Long.class).single();
        return ResponseEntity.status(201).body(Map.of("id", id, "name", name.strip(), "limit_minor", limit, "key", key));
    }

    @GetMapping("/integrations/v1/keys")
    Map<String, Object> keys(@AuthenticationPrincipal Jwt token) {
        return Map.of("keys", jdbc.sql("""
                SELECT id, name, limit_minor, revoked_at IS NOT NULL AS revoked FROM integration_keys WHERE account_id = ? ORDER BY id""")
                .param(Long.parseLong(token.getSubject())).query().listOfRows());
    }

    @PostMapping("/integrations/v1/keys/{id}/revoke")
    Map<String, Object> revoke(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        int changed = jdbc.sql("UPDATE integration_keys SET revoked_at = coalesce(revoked_at, clock_timestamp()) WHERE id = ? AND account_id = ?")
                .params(id, Long.parseLong(token.getSubject())).update();
        if (changed == 0) throw new ApiException(HttpStatus.NOT_FOUND, "integration_key_missing", "No such integration key.");
        return Map.of("id", id, "revoked", true);
    }

    // --- Integration key: the only writes a third party may make ---

    @PostMapping("/integrations/v1/orders")
    ResponseEntity<String> fund(@RequestHeader(value = "X-Integration-Key", required = false) String secret, @RequestBody String body,
                                @RequestHeader(value = "Idempotency-Key", required = false) String idempotency) {
        var key = authenticate(secret);
        var data = object(body);
        if (!(data.get("item") instanceof String item) || !item.matches("canto1:[a-z0-9_]{1,70}")
                || !(data.get("quantity") instanceof Long quantity) || quantity < 1 || quantity > 99
                || !(data.get("price_minor") instanceof Long price) || price < 10_000L
                || price > MaterialMarket.MAX_PRICE || price % 10_000L != 0) throw invalid();
        StoredResponse result = orders.fund(key.account(), item, quantity.intValue(), price, idempotency, key.id(), key.limit());
        long id = ((Number) ((Map<?, ?>) ContentJson.read(result.body())).get("id")).longValue();
        return json(result.status(), attestations.sign("order.funded", Map.of("order", orders.publicOrder(id))));
    }

    @PostMapping("/integrations/v1/orders/{id}/cancel")
    ResponseEntity<String> cancel(@RequestHeader(value = "X-Integration-Key", required = false) String secret, @PathVariable long id,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String idempotency) {
        var key = authenticate(secret);
        if (!Long.valueOf(key.id()).equals(orders.integrationOf(id)))
            throw new ApiException(HttpStatus.NOT_FOUND, "order_missing", "This order does not exist.");
        var result = orders.cancel(key.account(), id, idempotency);
        return json(result.status(), Map.of("order", orders.publicOrder(id)));
    }

    // --- Anonymous reads ---

    @GetMapping("/integrations/v1/public/attestation-key")
    Map<String, Object> attestationKey() {
        return attestations.key();
    }

    @GetMapping("/integrations/v1/public/orders")
    Map<String, Object> board() {
        return Map.of("schema", "luna-ecosystem-v1", "orders", orders.board());
    }

    @GetMapping("/integrations/v1/public/settlements")
    Map<String, Object> settlements(@RequestParam(defaultValue = "0") long after) {
        return Map.of("events", orders.settlements(after).stream().map(event -> {
            var body = new LinkedHashMap<>(event);
            return attestations.sign((String) body.remove("type"), body);
        }).toList());
    }

    @GetMapping("/integrations/v1/public/assets/{asset}")
    Map<String, Object> asset(@PathVariable String asset) {
        var row = jdbc.sql("""
                SELECT w.item_id, w.expected_owner, w.deposited_to IS NOT NULL AS deposited, o.status
                FROM weapon_withdrawals w LEFT JOIN chain_outbox o ON o.intent_key = 'weapon:' || w.id::text
                WHERE w.asset = ?""").param(asset).query().listOfRows().stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "asset_missing", "No such Luna-Dust asset."));
        String state = Boolean.TRUE.equals(row.get("deposited")) ? "deposited"
                : "finalized".equals(row.get("status")) ? "withdrawn" : "minting";
        return attestations.sign("asset.ownership", Map.of("asset", asset, "instance", row.get("item_id"),
                "state", state, "holder", row.get("expected_owner")));
    }

    // --- Operator: demand and safety metrics for the 13.4 review (§6.5) ---

    @GetMapping("/admin/orders/v1/metrics")
    Map<String, Object> metrics(@RequestParam(defaultValue = "14") int days) {
        if (days < 1 || days > 365) throw invalid();
        var totals = jdbc.sql("""
                WITH window_orders AS (
                    SELECT o.*, NOT EXISTS (SELECT 1 FROM wallet_links w WHERE w.account_id = o.supplier_account) AS wallet_free
                    FROM crafting_orders o WHERE created_at > clock_timestamp() - make_interval(days => ?))
                SELECT count(*) AS funded,
                    count(*) FILTER (WHERE status = 'settled') AS fulfilled,
                    count(*) FILTER (WHERE status IN ('cancelled', 'expired')) AS refunded,
                    count(*) FILTER (WHERE status = 'open') AS open,
                    coalesce(sum(price_minor) FILTER (WHERE status = 'settled'), 0) AS settled_minor,
                    count(DISTINCT supplier_account) FILTER (WHERE status = 'settled') AS suppliers,
                    count(DISTINCT supplier_account) FILTER (WHERE status = 'settled' AND wallet_free) AS wallet_free_suppliers,
                    count(*) FILTER (WHERE status = 'settled' AND wallet_free) AS wallet_free_fulfilled,
                    (SELECT count(*) FROM (SELECT funder_account FROM window_orders WHERE status = 'settled'
                        GROUP BY funder_account HAVING count(*) >= 2) repeat) AS repeat_funders,
                    count(*) FILTER (WHERE integration_key IS NOT NULL) AS integration_funded,
                    count(*) FILTER (WHERE integration_key IS NOT NULL AND status = 'settled') AS integration_fulfilled
                FROM window_orders""").param(days).query().singleRow();
        var integrations = jdbc.sql("""
                SELECT k.id, k.name, count(o.id) AS funded, count(o.id) FILTER (WHERE o.status = 'settled') AS fulfilled
                FROM integration_keys k JOIN crafting_orders o ON o.integration_key = k.id
                WHERE o.created_at > clock_timestamp() - make_interval(days => ?) GROUP BY k.id, k.name ORDER BY k.id""")
                .param(days).query().listOfRows();
        var report = new LinkedHashMap<String, Object>(totals);
        report.put("window_days", days);
        report.put("active_integrations", integrations.stream().filter(row -> ((Number) row.get("funded")).longValue() >= 5).count());
        report.put("integrations", integrations);
        report.put("ledger_discrepancies", ledger.reconcile().size());
        report.put("chain_mismatches", jdbc.sql("SELECT mismatches FROM chain_reconciliations ORDER BY id DESC LIMIT 1")
                .query(Integer.class).optional().orElse(null));
        return report;
    }

    private Key authenticate(String secret) {
        if (secret == null || secret.length() > 100) throw unauthorized();
        return jdbc.sql("SELECT id, account_id, limit_minor FROM integration_keys WHERE key_hash = ? AND revoked_at IS NULL")
                .param(hash(secret)).query((rs, n) -> new Key(rs.getLong(1), rs.getLong(2), rs.getLong(3)))
                .optional().orElseThrow(IntegrationController::unauthorized);
    }

    private static byte[] hash(String secret) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<?, ?> object(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> data) return data;
        } catch (IllegalArgumentException ignored) {
            // Invalid JSON is reported like any other invalid request.
        }
        throw invalid();
    }

    private static ResponseEntity<String> json(int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(ContentJson.write(body));
    }

    private static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "integration_key_invalid", "A valid integration key is required.");
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The integration request is invalid.");
    }
}
