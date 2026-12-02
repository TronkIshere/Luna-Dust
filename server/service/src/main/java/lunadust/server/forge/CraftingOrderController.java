package lunadust.server.forge;

import java.util.List;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sanctuary/orders/v1")
class CraftingOrderController {
    private final CraftingOrders orders;

    CraftingOrderController(CraftingOrders orders) {
        this.orders = orders;
    }

    @GetMapping
    Map<String, Object> view(@AuthenticationPrincipal Jwt token) {
        return orders.view(Long.parseLong(token.getSubject()));
    }

    @PostMapping
    ResponseEntity<String> fund(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        var data = object(body);
        if (!(data.get("item") instanceof String item) || !item.matches("canto1:[a-z0-9_]{1,70}")
                || !(data.get("quantity") instanceof Long quantity) || quantity < 1 || quantity > 99
                || !(data.get("price_minor") instanceof Long price) || price < 10_000L
                || price > MaterialMarket.MAX_PRICE || price % 10_000L != 0) throw invalid();
        return response(orders.fund(Long.parseLong(token.getSubject()), item, quantity.intValue(), price, key));
    }

    @PostMapping("/{id}/accept")
    ResponseEntity<String> accept(@AuthenticationPrincipal Jwt token, @PathVariable long id,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return response(orders.accept(Long.parseLong(token.getSubject()), id, key));
    }

    @PostMapping("/{id}/deliver")
    ResponseEntity<String> deliver(@AuthenticationPrincipal Jwt token, @PathVariable long id,
                                   @RequestBody(required = false) String body,
                                   @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        List<String> gear = List.of();
        if (body != null && !body.isBlank()) {
            if (!(object(body).get("gear") instanceof List<?> ids) || ids.size() > 5
                    || ids.stream().anyMatch(gearId -> !(gearId instanceof String text) || text.length() > 256)) throw invalid();
            gear = ids.stream().map(String.class::cast).toList();
        }
        return response(orders.deliver(Long.parseLong(token.getSubject()), id, gear, key));
    }

    @PostMapping("/{id}/cancel")
    ResponseEntity<String> cancel(@AuthenticationPrincipal Jwt token, @PathVariable long id,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return response(orders.cancel(Long.parseLong(token.getSubject()), id, key));
    }

    private static Map<?, ?> object(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> data) return data;
        } catch (IllegalArgumentException ignored) {
            // Invalid JSON is reported like any other invalid order.
        }
        throw invalid();
    }

    private static ResponseEntity<String> response(StoredResponse result) {
        return ResponseEntity.status(result.status()).contentType(MediaType.APPLICATION_JSON).body(result.body());
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Enter an item, 1 to 99 units and a valid LD price.");
    }
}
