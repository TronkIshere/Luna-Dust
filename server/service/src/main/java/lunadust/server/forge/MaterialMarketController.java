package lunadust.server.forge;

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
@RequestMapping("/sanctuary/market/v1")
class MaterialMarketController {
    private final MaterialMarket market;

    MaterialMarketController(MaterialMarket market) {
        this.market = market;
    }

    @GetMapping
    Map<String, Object> view(@AuthenticationPrincipal Jwt token) {
        return market.view(Long.parseLong(token.getSubject()));
    }

    @GetMapping("/listings/{id}/trace")
    Map<String, Object> trace(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        return market.trace(Long.parseLong(token.getSubject()), id);
    }

    @PostMapping("/listings")
    ResponseEntity<String> list(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        var data = object(body);
        if (!(data.get("item") instanceof String item) || !item.matches("canto1:[a-z0-9_]{1,70}")
                || !(data.get("quantity") instanceof Long quantity) || quantity < 1 || quantity > 99) throw invalid();
        return response(market.list(Long.parseLong(token.getSubject()), item, quantity.intValue(), price(data), key));
    }

    @PostMapping("/listings/{id}/buy")
    ResponseEntity<String> buy(@AuthenticationPrincipal Jwt token, @PathVariable long id, @RequestBody String body,
                               @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return response(market.buy(Long.parseLong(token.getSubject()), id, price(object(body)), key));
    }

    @PostMapping("/listings/{id}/cancel")
    ResponseEntity<String> cancel(@AuthenticationPrincipal Jwt token, @PathVariable long id,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return response(market.cancel(Long.parseLong(token.getSubject()), id, key));
    }

    private static long price(Map<?, ?> data) {
        if (!(data.get("price_minor") instanceof Long amount) || amount < 10_000L
                || amount > MaterialMarket.MAX_PRICE || amount % 10_000L != 0) throw invalid();
        return amount;
    }

    private static Map<?, ?> object(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> data) return data;
        } catch (IllegalArgumentException ignored) {
            // Invalid JSON shares the same request error as an invalid quote.
        }
        throw invalid();
    }

    private static ResponseEntity<String> response(StoredResponse result) {
        return ResponseEntity.status(result.status()).contentType(MediaType.APPLICATION_JSON).body(result.body());
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Enter a lot of 1 to 99 units and a valid fixed LD price.");
    }
}
