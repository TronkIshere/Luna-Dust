package lunadust.server.identity;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Identity endpoints (ADR-11). Errors: see IdentityService and DEVELOPMENT_ENVIRONMENT §4.7. */
@RestController
class AuthController {

    /** The profile fields are required by the browser sign-up (#503); API-only accounts complete them later. */
    record Credentials(String email, String password, String displayName, String birthDate, Boolean acceptTerms) {}
    record RefreshRequest(String refreshToken) {}

    private final IdentityService identity;
    private final PlayerProfiles profiles;
    private final TransactionTemplate tx;

    AuthController(IdentityService identity, PlayerProfiles profiles, TransactionTemplate tx) {
        this.identity = identity;
        this.profiles = profiles;
        this.tx = tx;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> register(@RequestBody Credentials body) {
        var request = new PlayerProfiles.Request(body.displayName(), body.birthDate(), body.acceptTerms());
        // Validated before anything is written, then the account and its profile are created together.
        PlayerProfiles.Valid profile = request.empty() ? null : profiles.validate(request);
        long id = tx.execute(s -> {
            long account = identity.register(body.email(), body.password());
            if (profile != null) profiles.insert(account, profile);
            return account;
        });
        return Map.of("accountId", Long.toString(id));
    }

    @GetMapping("/account/v1/profile")
    Map<String, Object> profile(@AuthenticationPrincipal Jwt token) {
        return PlayerProfiles.view(profiles.find(Long.parseLong(token.getSubject())));
    }

    /** Completes the profile of an account that has none (made before #503 or through the API). */
    @PutMapping("/account/v1/profile")
    Map<String, Object> completeProfile(@AuthenticationPrincipal Jwt token, @RequestBody PlayerProfiles.Request body) {
        long account = Long.parseLong(token.getSubject());
        PlayerProfiles.Valid profile = profiles.validate(body);
        tx.executeWithoutResult(s -> profiles.insert(account, profile));
        return PlayerProfiles.view(profiles.find(account));
    }

    @PostMapping("/auth/login")
    IdentityService.Tokens login(@RequestBody Credentials body, HttpServletRequest request) {
        // Release Tomcat resolves the client address only for explicitly trusted proxy peers.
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
