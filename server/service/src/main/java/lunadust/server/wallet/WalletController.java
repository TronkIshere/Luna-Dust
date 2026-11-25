package lunadust.server.wallet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.web.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Wallet linking endpoints (#139). The signed-in client creates a challenge and opens {@code /wallet/link.html?c=<id>}
 * in the browser; that page asks a Solana wallet (MetaMask, Phantom, …) to sign the message and posts the signature.
 * The challenge ID is the page's only credential: single use, bound to one account, valid for five minutes.
 */
@RestController
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
class WalletController {

    private final Wallets wallets;

    WalletController(Wallets wallets) {
        this.wallets = wallets;
    }

    @PostMapping("/wallet/challenge")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> challenge(@AuthenticationPrincipal Jwt token) {
        return Wallets.view(wallets.challenge(Long.parseLong(token.getSubject())));
    }

    @GetMapping("/wallet/challenges/{id}")
    Map<String, Object> message(@PathVariable String id) {
        return Map.of("message", wallets.message(id));
    }

    @PostMapping("/wallet/link")
    Map<String, Object> link(@RequestBody String body) {
        Object parsed;
        try {
            parsed = ContentJson.read(body);
        } catch (RuntimeException e) {
            parsed = null;
        }
        if (!(parsed instanceof Map<?, ?> request) || !(request.get("challengeId") instanceof String id)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be {challengeId, publicKey, signature}.");
        }
        String address = wallets.link(id, String.valueOf(request.get("publicKey")), String.valueOf(request.get("signature")));
        return Map.of("address", address);
    }

    @GetMapping("/wallet")
    Map<String, Object> current(@AuthenticationPrincipal Jwt token) {
        return wallets.active(Long.parseLong(token.getSubject()))
                .<Map<String, Object>>map(address -> Map.of("address", address))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "no_wallet", "No wallet is linked to this account."));
    }

    @DeleteMapping("/wallet")
    Map<String, Object> unlink(@AuthenticationPrincipal Jwt token) {
        wallets.unlink(Long.parseLong(token.getSubject()));
        return Map.of("unlinked", true);
    }

    @GetMapping(path = "/wallet/link.html", produces = MediaType.TEXT_HTML_VALUE)
    String page() throws IOException {
        return new ClassPathResource("wallet/link.html").getContentAsString(StandardCharsets.UTF_8);
    }
}
