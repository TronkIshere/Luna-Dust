package lunadust.server.identity;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class IdentityTest {

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    ApiClient api;

    @BeforeEach
    void client() {
        api = new ApiClient(port);
    }

    private static String email() {
        return UUID.randomUUID() + "@example.test";
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertEquals("application/problem+json", response.headers().firstValue("Content-Type").orElse("").split(";")[0]);
        assertEquals(code, (String) read(response, "$.code"));
    }

    @Test
    void registerLoginAndCallAProtectedEndpoint() {
        HttpResponse<String> login = api.signUp(email());
        assertEquals(200, login.statusCode(), login.body());
        assertEquals(900, ((Number) read(login, "$.expiresIn")).intValue());
        String access = read(login, "$.accessToken");
        HttpResponse<String> me = api.call("GET", "/auth/me", null, "Authorization", "Bearer " + access);
        assertEquals(200, me.statusCode(), me.body());
        assertEquals((String) read(login, "$.accountId"), (String) read(me, "$.accountId"));
        assertError(api.call("GET", "/no-such-path", null, "Authorization", "Bearer " + access), 404, "not_found");
    }

    @Test
    void passwordsAreStoredWithArgon2id() {
        String email = email();
        api.signUp(email);
        String hash = jdbc.sql("SELECT password_hash FROM accounts WHERE email = ?").param(email).query(String.class).single();
        assertTrue(hash.startsWith("$argon2id$"), hash);
        assertTrue(!hash.contains("correct horse"));
    }

    @Test
    void registrationErrorsAreDocumented() {
        String email = email();
        assertError(api.post("/auth/register", credentials("not-an-email", "long enough password")), 400, "invalid_request");
        assertError(api.post("/auth/register", credentials(email, "seven77")), 400, "invalid_request");
        assertEquals(201, api.post("/auth/register", credentials(email(), "eight888")).statusCode());
        assertError(api.post("/auth/register", "{not json"), 400, "invalid_request");
        assertEquals(201, api.post("/auth/register", credentials(email, "long enough password")).statusCode());
        assertError(api.post("/auth/register", credentials(email.toUpperCase(), "long enough password")), 409, "email_taken");
    }

    @Test
    void wrongPasswordAndUnknownAccountLookTheSame() {
        String email = email();
        api.signUp(email);
        assertError(api.post("/auth/login", credentials(email, "wrong password!!")), 401, "invalid_credentials");
        assertError(api.post("/auth/login", credentials(email(), "wrong password!!")), 401, "invalid_credentials");
    }

    @Test
    void tenFailuresLockTheAccountForThisAddress() {
        String email = email();
        api.signUp(email);
        for (int i = 0; i < 10; i++) {
            assertError(api.post("/auth/login", credentials(email, "wrong password!!")), 401, "invalid_credentials");
        }
        HttpResponse<String> locked = api.post("/auth/login", credentials(email, "correct horse battery"));
        assertError(locked, 429, "locked_out");
        assertEquals(Boolean.TRUE, (Boolean) read(locked, "$.retryable"));
        assertTrue(((Number) read(locked, "$.retry_after")).intValue() > 0);
    }

    @Test
    void refreshRotatesAndReuseRevokesTheFamily() {
        HttpResponse<String> login = api.signUp(email());
        String first = read(login, "$.refreshToken");
        HttpResponse<String> rotated = api.post("/auth/refresh", "{\"refreshToken\":\"" + first + "\"}");
        assertEquals(200, rotated.statusCode(), rotated.body());
        String second = read(rotated, "$.refreshToken");
        assertNotEquals(first, second);

        // The first token is replayed (e.g. stolen): the whole family is revoked, including the newest token.
        assertError(api.post("/auth/refresh", "{\"refreshToken\":\"" + first + "\"}"), 401, "refresh_reused");
        assertError(api.post("/auth/refresh", "{\"refreshToken\":\"" + second + "\"}"), 401, "refresh_reused");
        assertEquals(0, jdbc.sql("SELECT count(*) FROM refresh_tokens WHERE account_id = ? AND status = 'active'")
                .param(Long.parseLong(read(login, "$.accountId"))).query(Long.class).single());
    }

    @Test
    void invalidAndExpiredRefreshTokensAreRejected() {
        assertError(api.post("/auth/refresh", "{\"refreshToken\":\"not-a-token\"}"), 401, "invalid_refresh");
        HttpResponse<String> login = api.signUp(email());
        String token = read(login, "$.refreshToken");
        jdbc.sql("UPDATE refresh_tokens SET expires_at = now() - interval '1 hour' WHERE token_hash = ?")
                .param(IdentityService.sha256(token)).update();
        assertError(api.post("/auth/refresh", "{\"refreshToken\":\"" + token + "\"}"), 401, "refresh_expired");
    }

    @Test
    void missingOrTamperedAccessTokenIsRejected() {
        assertError(api.call("GET", "/auth/me", null), 401, "unauthenticated");
        String access = read(api.signUp(email()), "$.accessToken");
        String tampered = access.substring(0, access.length() - 2) + (access.endsWith("A") ? "BB" : "AA");
        assertError(api.call("GET", "/auth/me", null, "Authorization", "Bearer " + tampered), 401, "unauthenticated");
    }

    @Test
    void disabledAccountCannotLogIn() {
        String email = email();
        api.signUp(email);
        jdbc.sql("UPDATE accounts SET status = 'disabled' WHERE email = ?").param(email).update();
        assertError(api.post("/auth/login", credentials(email, "correct horse battery")), 403, "account_disabled");
    }
}
