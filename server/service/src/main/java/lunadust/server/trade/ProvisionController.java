package lunadust.server.trade;

import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProvisionController {
    private final ProvisionShop shop;

    private final ItemLocks locks;

    ProvisionController(ProvisionShop shop, ItemLocks locks) {
        this.shop = shop;
        this.locks = locks;
    }

    record Equip(String item,String member) {}

    @PostMapping("/sanctuary/equipment/v1")
    void equip(@AuthenticationPrincipal Jwt token, @RequestBody Equip body) {
        locks.equip(Long.parseLong(token.getSubject()),body.item(),body.member());
    }

    @GetMapping("/sanctuary/provisions/v1")
    Map<String, Object> catalog(@AuthenticationPrincipal Jwt token) {
        return shop.catalog(Long.parseLong(token.getSubject()));
    }

    @PostMapping("/sanctuary/provisions/v1")
    Map<String, Object> buy(@AuthenticationPrincipal Jwt token, @RequestHeader(value = "Idempotency-Key", required = false) String key,
                            @RequestBody String body) {
        Object parsed;
        try { parsed = ContentJson.read(body); } catch (RuntimeException invalid) { parsed = null; }
        if (!(parsed instanceof Map<?, ?> request) || !(request.get("item") instanceof String item)
                || !(request.get("quantity") instanceof Long quantity) || quantity < 1 || quantity > 99) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Invalid provision purchase.");
        }
        return shop.buy(Long.parseLong(token.getSubject()), key, item, quantity.intValue());
    }
}
