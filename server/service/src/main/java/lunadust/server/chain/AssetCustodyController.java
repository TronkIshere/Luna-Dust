package lunadust.server.chain;

import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** P14 ADAPTER-01: export to and return from the player's wallet, and operation status. */
@RestController
@RequestMapping("/custody/v1")
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
class AssetCustodyController {
    private final AssetCustody custody;

    AssetCustodyController(AssetCustody custody) { this.custody = custody; }

    record ItemRequest(String item) {}

    @PostMapping("/exports")
    Map<String, Object> export(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key, @RequestBody ItemRequest request) {
        return custody.export(Long.parseLong(jwt.getSubject()), key, request.item());
    }

    @PostMapping("/returns")
    Map<String, Object> prepareReturn(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key, @RequestBody ItemRequest request) {
        return custody.prepareReturn(Long.parseLong(jwt.getSubject()), key, request.item());
    }

    @GetMapping("/operations/{id}")
    Map<String, Object> status(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return custody.status(Long.parseLong(jwt.getSubject()), id);
    }
}
