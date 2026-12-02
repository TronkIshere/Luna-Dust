package lunadust.runtime;

import java.util.Map;

/** Error envelopes and request IDs shared by the ranked and expedition authorities. */
final class WireReplies {
    private WireReplies() {}

    static Map<String, Object> error(String id, String code, boolean retryable) {
        return Map.of("type", "error", "request_id", id, "error", Map.of("code", code, "retryable", retryable));
    }

    static String requestId(Object payload) {
        return payload instanceof Map<?, ?> message && message.get("request_id") instanceof String id
                && id.matches("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}") ? id : "invalid";
    }
}
