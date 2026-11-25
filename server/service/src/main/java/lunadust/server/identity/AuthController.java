package lunadust.server.identity;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Identity endpoints (ADR-11). Errors: see IdentityService and DEVELOPMENT_ENVIRONMENT §4.7. */
@RestController
class AuthController {

    record Credentials(String email, String password) {}
    record RefreshRequest(String refreshToken) {}

    private final IdentityService identity;

    AuthController(IdentityService identity) {
        this.identity = identity;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> register(@RequestBody Credentials body) {
        return Map.of("accountId", Long.toString(identity.register(body.email(), body.password())));
    }

    @PostMapping("/auth/login")
    IdentityService.Tokens login(@RequestBody Credentials body, HttpServletRequest request) {
        // shortcut: the socket address is the client IP; behind a proxy use a trusted forwarded header (P7).
        return identity.login(body.email(), body.password(), request.getRemoteAddr());
    }

    @PostMapping("/auth/refresh")
    IdentityService.Tokens refresh(@RequestBody RefreshRequest body) {
        return identity.refresh(body.refreshToken());
    }

    @GetMapping("/auth/me")
    Map<String, Object> me(@AuthenticationPrincipal Jwt token) {
        return Map.of("accountId", token.getSubject(), "roles", token.getClaimAsStringList("roles"));
    }
}
