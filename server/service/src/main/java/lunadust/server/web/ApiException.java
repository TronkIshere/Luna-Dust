package lunadust.server.web;

import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * A documented API error. It is rendered as application/problem+json with a stable {@code code} and a
 * {@code retryable} flag (ADR-09, R-4 REC-6). Clients branch on {@code code}, never on the message.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final boolean retryable;
    private final Map<String, Object> properties;

    public ApiException(HttpStatus status, String code, boolean retryable, String detail, Map<String, Object> properties) {
        super(detail);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
        this.properties = properties;
    }

    public ApiException(HttpStatus status, String code, String detail) {
        this(status, code, false, detail, Map.of());
    }

    public HttpStatus status() { return status; }
    public String code() { return code; }
    public boolean retryable() { return retryable; }
    public Map<String, Object> properties() { return properties; }
}
