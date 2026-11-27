package lunadust.server.trade;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lunadust.content.ContentJson;

/** Input boundary of the approved Sanctuary trade v1 proposal. The authenticated principal supplies the acting account. */
final class TradeWire {
    record Edit(long revision, TradeExchange.Contribution contribution) {}

    static final class InvalidRequest extends RuntimeException {
        InvalidRequest(String field) { super(field); }
    }

    static long invite(String request) {
        Map<?, ?> fields = body(request, Set.of("to"));
        String recipient = identifier(fields.get("to"), "to");
        try {
            long account = Long.parseLong(recipient);
            if (account > 0 && recipient.equals(Long.toString(account))) return account;
        } catch (NumberFormatException invalid) {
            throw new InvalidRequest("to");
        }
        throw new InvalidRequest("to");
    }

    static long expectRevision(String request) {
        return nonNegative(body(request, Set.of("revision")).get("revision"), "revision");
    }

    static Edit edit(String request) {
        Map<?, ?> fields = body(request, Set.of("revision", "contribution"));
        long revision = nonNegative(fields.get("revision"), "revision");
        return new Edit(revision, contribution(fields.get("contribution")));
    }

    static TradeExchange.Contribution contribution(Object rawContribution) {
        Map<?, ?> input = object(rawContribution, Set.of("gear", "supplies", "ld"), "contribution");
        var gear = new LinkedHashSet<String>();
        for (Object raw : list(input.get("gear"), "gear")) {
            if (!gear.add(identifier(raw, "gear"))) throw new InvalidRequest("duplicate_gear_id");
        }
        var supplies = new LinkedHashMap<String, Integer>();
        for (Object raw : list(input.get("supplies"), "supplies")) {
            Map<?, ?> line = object(raw, Set.of("item_id", "quantity"), "supplies");
            String item = identifier(line.get("item_id"), "item_id");
            long quantity = nonNegative(line.get("quantity"), "quantity");
            if (quantity == 0 || quantity > Integer.MAX_VALUE) throw new InvalidRequest("quantity");
            if (supplies.putIfAbsent(item, (int) quantity) != null) throw new InvalidRequest("duplicate_supply_id");
        }
        return new TradeExchange.Contribution(gear, supplies, nonNegative(input.get("ld"), "ld"));
    }

    private static Map<?, ?> body(String text, Set<String> fields) {
        Object value;
        try {
            value = ContentJson.read(text);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRequest("body");
        }
        return object(value, fields, "body");
    }

    private static Map<?, ?> object(Object value, Set<String> fields, String name) {
        if (value instanceof Map<?, ?> map && map.keySet().equals(fields)) return map;
        throw new InvalidRequest(name);
    }

    private static List<?> list(Object value, String field) {
        if (value instanceof List<?> values) return values;
        throw new InvalidRequest(field);
    }

    private static String identifier(Object value, String field) {
        if (value instanceof String id && !id.isBlank() && id.equals(id.strip())) return id;
        throw new InvalidRequest(field);
    }

    private static long nonNegative(Object value, String field) {
        if (value instanceof Long n && n >= 0) return n;
        throw new InvalidRequest(field);
    }
}
