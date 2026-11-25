package lunadust.server.platform;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.http.HttpResponse;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** The transport-test endpoints are absent unless explicitly enabled. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class TestCommandsTest {

    @Value("${local.server.port}") int port;

    @Test
    void testEndpointsAreOffByDefault() {
        ApiClient api = new ApiClient(port);
        String token = read(api.signUp(UUID.randomUUID() + "@example.test"), "$.accessToken");
        HttpResponse<String> response = api.post("/test/commands", "{\"seq\":1}", "Authorization", "Bearer " + token);
        assertEquals(404, response.statusCode());
        assertEquals("not_found", (String) read(response, "$.code"));
    }
}
