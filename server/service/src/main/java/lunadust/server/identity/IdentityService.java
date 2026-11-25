package lunadust.server.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import lunadust.server.audit.AuditLog;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Accounts, login with per-account+IP lockout, and rotating refresh-token families (ADR-11).
 * Refresh tokens are opaque; only their SHA-256 is stored. Reusing a rotated token revokes its family.
 */
@Service
public class IdentityService {

    public record Tokens(String accountId, String accessToken, String refreshToken, long expiresIn) {}

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcClient jdbc;
    private final AuditLog audit;
    private final TransactionTemplate tx;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final String issuer;
    private final String keyId;
    private final Duration accessTtl;
    private final Duration refreshTtl;
    private final int lockoutFailures;
    private final Duration lockoutDuration;
    private final String dummyHash;

    IdentityService(JdbcClient jdbc, AuditLog audit, TransactionTemplate tx, PasswordEncoder passwords, JwtEncoder jwt,
                    @Value("${luna.identity.issuer}") String issuer,
                    @Value("${luna.identity.jwt-key-id}") String keyId,
                    @Value("${luna.identity.access-token-ttl}") Duration accessTtl,
                    @Value("${luna.identity.refresh-token-ttl}") Duration refreshTtl,
                    @Value("${luna.identity.lockout-failures}") int lockoutFailures,
                    @Value("${luna.identity.lockout-duration}") Duration lockoutDuration) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.tx = tx;
        this.passwords = passwords;
        this.jwt = jwt;
        this.issuer = issuer;
        this.keyId = keyId;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
        this.lockoutFailures = lockoutFailures;
        this.lockoutDuration = lockoutDuration;
        this.dummyHash = passwords.encode("timing-equaliser-for-unknown-accounts");
    }

    public long register(String email, String password) {
        if (email == null || email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A valid email address is required.");
        }
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The password must be 12 to 128 characters.");
        }
        try {
            long id = jdbc.sql("INSERT INTO accounts (email, password_hash) VALUES (?, ?) RETURNING id")
                    .params(email, passwords.encode(password)).query(Long.class).single();
            audit.record(id, "account.registered", "account:" + id);
            return id;
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "email_taken", "An account with this email already exists.");
        }
    }

    public Tokens login(String email, String password, String ip) {
        record Account(long id, String passwordHash, String status, String[] roles) {}
        Optional<Account> found = jdbc.sql("SELECT id, password_hash, status, roles FROM accounts WHERE lower(email) = lower(?)")
                .param(email == null ? "" : email)
                .query((rs, n) -> new Account(rs.getLong(1), rs.getString(2), rs.getString(3), (String[]) rs.getArray(4).getArray()))
                .optional();
        if (found.isEmpty()) {
            passwords.matches(password == null ? "" : password, dummyHash);  // same cost as a real check
            throw invalidCredentials();
        }
        Account account = found.get();
        Optional<Instant> lockedUntil = jdbc.sql("SELECT locked_until FROM login_attempts WHERE account_id = ? AND ip = ? AND locked_until > now()")
                .params(account.id(), ip).query(Instant.class).optional();
        if (lockedUntil.isPresent()) {
            audit.record(account.id(), "auth.locked_out", "account:" + account.id(), ipDetails(ip));
            long retryAfter = Math.max(1, Duration.between(Instant.now(), lockedUntil.get()).toSeconds());
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "locked_out", true,
                    "Too many failed logins. Try again later.", Map.of("retry_after", retryAfter));
        }
        if (password == null || !passwords.matches(password, account.passwordHash())) {
            int failures = jdbc.sql("""
                    INSERT INTO login_attempts (account_id, ip, failures) VALUES (?, ?, 1)
                    ON CONFLICT (account_id, ip) DO UPDATE SET failures = login_attempts.failures + 1
                    RETURNING failures""").params(account.id(), ip).query(Integer.class).single();
            if (failures >= lockoutFailures) {
                jdbc.sql("UPDATE login_attempts SET failures = 0, locked_until = now() + make_interval(secs => ?) WHERE account_id = ? AND ip = ?")
                        .params(lockoutDuration.toSeconds(), account.id(), ip).update();
            }
            audit.record(account.id(), "auth.login_failed", "account:" + account.id(), ipDetails(ip));
            throw invalidCredentials();
        }
        if (!"active".equals(account.status())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "account_disabled", "This account is disabled.");
        }
        jdbc.sql("DELETE FROM login_attempts WHERE account_id = ? AND ip = ?").params(account.id(), ip).update();
        audit.record(account.id(), "auth.login", "account:" + account.id(), ipDetails(ip));
        return tx.execute(s -> issue(account.id(), List.of(account.roles()), UUID.randomUUID()));
    }

    public Tokens refresh(String refreshToken) {
        record Row(long id, UUID family, long accountId, String status, Instant expiresAt) {}
        enum Outcome { REUSED, EXPIRED, INVALID }
        Object result = tx.execute(s -> {
            Optional<Row> row = jdbc.sql("SELECT id, family_id, account_id, status, expires_at FROM refresh_tokens WHERE token_hash = ? FOR UPDATE")
                    .param(sha256(refreshToken == null ? "" : refreshToken))
                    .query((rs, n) -> new Row(rs.getLong(1), rs.getObject(2, UUID.class), rs.getLong(3), rs.getString(4),
                            rs.getTimestamp(5).toInstant()))
                    .optional();
            if (row.isEmpty()) {
                return Outcome.INVALID;
            }
            Row r = row.get();
            if (!"active".equals(r.status())) {
                // Reuse of a rotated (or revoked) token: assume theft and revoke the whole family (ADR-11).
                jdbc.sql("UPDATE refresh_tokens SET status = 'revoked' WHERE family_id = ? AND status = 'active'")
                        .param(r.family()).update();
                audit.record(r.accountId(), "auth.refresh_reused", "account:" + r.accountId(),
                        "{\"family\":\"" + r.family() + "\"}");
                return Outcome.REUSED;
            }
            if (r.expiresAt().isBefore(Instant.now())) {
                return Outcome.EXPIRED;
            }
            jdbc.sql("UPDATE refresh_tokens SET status = 'rotated' WHERE id = ?").param(r.id()).update();
            record Acc(String status, String[] roles) {}
            Acc acc = jdbc.sql("SELECT status, roles FROM accounts WHERE id = ?").param(r.accountId())
                    .query((rs, n) -> new Acc(rs.getString(1), (String[]) rs.getArray(2).getArray())).single();
            if (!"active".equals(acc.status())) {
                s.setRollbackOnly();
                return new ApiException(HttpStatus.FORBIDDEN, "account_disabled", "This account is disabled.");
            }
            return issue(r.accountId(), List.of(acc.roles()), r.family());
        });
        // Thrown after commit so the family revocation is kept.
        if (result == Outcome.REUSED) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "refresh_reused", "This refresh token was already used; its session is revoked.");
        }
        if (result == Outcome.EXPIRED) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "refresh_expired", "This refresh token has expired.");
        }
        if (result == Outcome.INVALID) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_refresh", "This refresh token is not valid.");
        }
        if (result instanceof ApiException e) {
            throw e;
        }
        return (Tokens) result;
    }

    private Tokens issue(long accountId, List<String> roles, UUID family) {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        jdbc.sql("INSERT INTO refresh_tokens (family_id, account_id, token_hash, expires_at) VALUES (?, ?, ?, now() + make_interval(secs => ?))")
                .params(family, accountId, sha256(refresh), refreshTtl.toSeconds()).update();
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(Long.toString(accountId))
                .issuedAt(now).notBefore(now).expiresAt(now.plus(accessTtl)).claim("roles", roles).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).keyId(keyId).build();
        String access = jwt.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Tokens(Long.toString(accountId), access, refresh, accessTtl.toSeconds());
    }

    private static String ipDetails(String ip) {
        return "{\"ip\":\"" + ip.replace("\\", "").replace("\"", "") + "\"}";
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials", "The email or password is incorrect.");
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
