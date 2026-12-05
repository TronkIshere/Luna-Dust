package lunadust.server.saves;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneOffset;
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

/** #503: the sign-up profile (name, minimum age, terms) and the per-account browser save. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class ProfileAndSaveTest {

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    ApiClient api;

    @BeforeEach
    void client() {
        api = new ApiClient(port);
    }

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String adult() {
        return LocalDate.now(ZoneOffset.UTC).minusYears(20).toString();
    }

    private static String signUp(String email, String name, String birth, boolean terms) {
        return "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\",\"displayName\":\"" + name
                + "\",\"birthDate\":\"" + birth + "\",\"acceptTerms\":" + terms + "}";
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertEquals(code, (String) read(response, "$.code"));
    }

    private String login(String email) {
        HttpResponse<String> login = api.post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}");
        assertEquals(200, login.statusCode(), login.body());
        return "Bearer " + read(login, "$.accessToken");
    }

    @Test
    void signUpCreatesTheProfileOrNothing() {
        String email = unique() + "@example.test";
        String name = "Hero " + unique();
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        String twelve = LocalDate.now(ZoneOffset.UTC).minusYears(13).plusDays(1).toString();
        String thirteen = LocalDate.now(ZoneOffset.UTC).minusYears(13).toString();
        assertError(api.post("/auth/register", signUp(email, name, twelve, true)), 403, "age_restricted");
        assertError(api.post("/auth/register", signUp(email, name, today + "x", true)), 400, "birth_date_invalid");
        assertError(api.post("/auth/register", signUp(email, name, thirteen, false)), 400, "terms_required");
        assertError(api.post("/auth/register", signUp(email, "x", thirteen, true)), 400, "display_name_length");
        assertError(api.post("/auth/register", signUp(email, "shit lord", thirteen, true)), 400, "display_name_filtered");
        // Nothing was written by the refusals: the email is still free.
        assertEquals(201, api.post("/auth/register", signUp(email, name, thirteen, true)).statusCode());
        // A taken name rolls back the new account with it.
        String other = unique() + "@example.test";
        assertError(api.post("/auth/register", signUp(other, name.toUpperCase(), adult(), true)), 409, "display_name_taken");
        assertEquals(0, jdbc.sql("SELECT count(*) FROM accounts WHERE email = ?").param(other).query(Integer.class).single());

        HttpResponse<String> profile = api.call("GET", "/account/v1/profile", null, "Authorization", login(email));
        assertEquals(true, read(profile, "$.complete"));
        assertEquals(name, (String) read(profile, "$.displayName"));
    }

    @Test
    void anAccountWithoutAProfileCompletesItBeforeSaving() {
        String email = unique() + "@example.test";
        api.signUp(email); // the API-only shape: email and password
        String auth = login(email);
        assertEquals(false, read(api.call("GET", "/account/v1/profile", null, "Authorization", auth), "$.complete"));
        assertError(api.call("GET", "/saves/v1", null, "Authorization", auth), 403, "profile_required");
        String complete = "{\"displayName\":\"Late " + unique() + "\",\"birthDate\":\"" + adult() + "\",\"acceptTerms\":true}";
        assertEquals(200, api.call("PUT", "/account/v1/profile", complete, "Authorization", auth).statusCode());
        assertError(api.call("PUT", "/account/v1/profile", complete, "Authorization", auth), 409, "profile_exists");
        assertEquals(200, api.call("GET", "/saves/v1", null, "Authorization", auth).statusCode());
    }

    @Test
    void savesAreComparedAndSetPerAccount() {
        String email = unique() + "@example.test";
        assertEquals(201, api.post("/auth/register", signUp(email, "Saver " + unique(), adult(), true)).statusCode());
        String auth = login(email);
        HttpResponse<String> empty = api.call("GET", "/saves/v1", null, "Authorization", auth);
        assertEquals(0, ((Number) read(empty, "$.revision")).intValue());
        assertNull(read(empty, "$.current"));

        String first = "{\"revision\":0,\"current\":\"{\\\"a\\\":1}\",\"previous\":null}";
        HttpResponse<String> wrote = api.call("PUT", "/saves/v1", first, "Authorization", auth, "Idempotency-Key", "k1");
        assertEquals(1, ((Number) read(wrote, "$.revision")).intValue(), wrote.body());
        // A lost reply resent with the same key gets the same answer; a stale revision is a conflict.
        assertEquals(wrote.body(), api.call("PUT", "/saves/v1", first, "Authorization", auth, "Idempotency-Key", "k1").body());
        assertError(api.call("PUT", "/saves/v1", first, "Authorization", auth, "Idempotency-Key", "k2"), 409, "save_conflict");

        String second = "{\"revision\":1,\"current\":\"{\\\"a\\\":2}\",\"previous\":\"{\\\"a\\\":1}\"}";
        assertEquals(200, api.call("PUT", "/saves/v1", second, "Authorization", auth, "Idempotency-Key", "k3").statusCode());
        HttpResponse<String> read = api.call("GET", "/saves/v1", null, "Authorization", auth);
        assertEquals(2, ((Number) read(read, "$.revision")).intValue());
        assertEquals("{\"a\":2}", (String) read(read, "$.current"));
        assertEquals("{\"a\":1}", (String) read(read, "$.previous"));

        // Another account sees only its own (empty) save.
        String stranger = unique() + "@example.test";
        api.post("/auth/register", signUp(stranger, "Other " + unique(), adult(), true));
        assertEquals(0, ((Number) read(api.call("GET", "/saves/v1", null, "Authorization", login(stranger)), "$.revision")).intValue());
    }
}
