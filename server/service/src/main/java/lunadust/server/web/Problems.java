package lunadust.server.web;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Renders every error as application/problem+json with a stable {@code code} and {@code retryable}
 * (ADR-09, R-4 REC-6). Codes: {@code invalid_request}, {@code not_found}, {@code method_not_allowed},
 * {@code internal_error}, plus the domain codes thrown as {@link ApiException}.
 */
@RestControllerAdvice
public class Problems extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(Problems.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemDetail> api(ApiException e) {
        ProblemDetail problem = of(e.status(), e.code(), e.retryable(), e.getMessage());
        e.properties().forEach(problem::setProperty);
        return ResponseEntity.status(e.status()).body(problem);
    }

    /** Anything unexpected is logged server-side and never leaked; the client may retry with the same key. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception e) {
        LOG.error("Unhandled request failure", e);
        return ResponseEntity.internalServerError()
                .body(of(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", true, "Unexpected server error."));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(of(HttpStatus.BAD_REQUEST, "invalid_request", false, "Malformed request body."));
    }

    /** Adds {@code code} and {@code retryable} to the framework's own problem bodies (404, 405, 415, …). */
    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (body instanceof ProblemDetail problem
                && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
            problem.setProperty("code", switch (status.value()) {
                case 404 -> "not_found";
                case 405 -> "method_not_allowed";
                default -> "invalid_request";
            });
            problem.setProperty("retryable", false);
        }
        return super.createResponseEntity(body, headers, status, request);
    }

    public static ProblemDetail of(HttpStatus status, String code, boolean retryable, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        problem.setProperty("retryable", retryable);
        return problem;
    }

    /** For the security filter chain, which writes 401/403 before any controller advice runs. */
    public static void write(HttpServletResponse response, HttpStatus status, String code, String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        // code and detail are constants from this codebase, never request data.
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + status.getReasonPhrase() + "\",\"status\":"
                + status.value() + ",\"detail\":\"" + detail + "\",\"code\":\"" + code + "\",\"retryable\":false}");
    }
}
