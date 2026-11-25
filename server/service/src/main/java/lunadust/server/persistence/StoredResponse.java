package lunadust.server.persistence;

/** A response recorded with its outcome, returned again for every duplicate of the same request. {@code body} is JSON. */
public record StoredResponse(int status, String body) {}
