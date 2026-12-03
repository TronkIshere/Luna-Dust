package lunadust.server.chain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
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
    record GiftRequest(String item, String to) {}

    @GetMapping("/items")
    List<Map<String, Object>> items(@AuthenticationPrincipal Jwt jwt) { return custody.items(Long.parseLong(jwt.getSubject())); }

    @PostMapping("/gifts")
    Map<String, Object> gift(@AuthenticationPrincipal Jwt jwt, @RequestBody GiftRequest request) {
        return custody.gift(Long.parseLong(jwt.getSubject()), request.item(), request.to());
    }

    @GetMapping(path = "/items.html", produces = MediaType.TEXT_HTML_VALUE)
    String page() throws IOException { return new ClassPathResource("wallet/items.html").getContentAsString(StandardCharsets.UTF_8); }

    @GetMapping(path = {"/items.js", "/custody-core.mjs"}, produces = "text/javascript")
    String script(jakarta.servlet.http.HttpServletRequest request) throws IOException {
        String name = request.getRequestURI().endsWith(".mjs") ? "custody-core.mjs" : "items.js";
        return new ClassPathResource("wallet/" + name).getContentAsString(StandardCharsets.UTF_8);
    }

    @PostMapping("/exports")
    Map<String, Object> export(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key, @RequestBody ItemRequest request) {
        return custody.export(Long.parseLong(jwt.getSubject()), key, request.item());
    }

    @PostMapping("/returns")
    Map<String, Object> prepareReturn(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key, @RequestBody ItemRequest request) {
        return custody.prepareReturn(Long.parseLong(jwt.getSubject()), key, request.item());
    }

    @PostMapping("/operations/{id}/cancel")
    Map<String, Object> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return custody.cancel(Long.parseLong(jwt.getSubject()), id);
    }

    @GetMapping("/operations/{id}")
    Map<String, Object> status(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return custody.status(Long.parseLong(jwt.getSubject()), id);
    }
}
