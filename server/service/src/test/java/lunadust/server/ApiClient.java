package lunadust.server;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Minimal JSON-over-HTTP client for integration tests. */
public record ApiClient(int port) {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public HttpResponse<String> call(String method, String path, String json, String... headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) {
            request.header("Content-Type", "application/json");
        }
        for (int i = 0; i < headers.length; i += 2) {
            request.header(headers[i], headers[i + 1]);
        }
        try {
            return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public HttpResponse<String> post(String path, String json, String... headers) {
        return call("POST", path, json, headers);
    }

    public static <T> T read(HttpResponse<String> response, String path) {
        return JsonPath.read(response.body(), path);
    }

    /** Registers with a complete player profile (#503) and logs in; returns the login response body. */
    public HttpResponse<String> signUpPlayer(String email, String name) {
        post("/auth/register", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\",\"displayName\":\"" + name
                + "\",\"birthDate\":\"2000-01-01\",\"acceptTerms\":true}");
        return post("/auth/login", "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}");
    }

    /** Registers and logs in; returns the login response body. */
    public HttpResponse<String> signUp(String email) {
        String credentials = "{\"email\":\"" + email + "\",\"password\":\"correct horse battery\"}";
        post("/auth/register", credentials);
        return post("/auth/login", credentials);
    }
}
