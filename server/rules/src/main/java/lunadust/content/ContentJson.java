package lunadust.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Integer-only JSON reader for versioned Luna Dust data. */
public final class ContentJson {
    private final String text;
    private int index;

    private ContentJson(String text) {
        this.text = text;
    }

    public static Object read(String text) {
        var reader = new ContentJson(text);
        Object value = reader.value(0);
        reader.whitespace();
        if (reader.index != text.length()) {
            throw reader.invalid("Extra data after the document");
        }
        return value;
    }

    /** Emits JSON in a stable key order for transport and replay evidence. */
    public static String write(Object value) {
        var output = new StringBuilder();
        append(output, value);
        return output.toString();
    }

    private static void append(StringBuilder output, Object value) {
        switch (value) {
            case null -> output.append("null");
            case String text -> appendQuoted(output, text);
            case Boolean bool -> output.append(bool);
            case Integer integer -> output.append(integer);
            case Long integer -> output.append(integer);
            case List<?> array -> {
                output.append('[');
                for (int index = 0; index < array.size(); index++) {
                    if (index != 0) {
                        output.append(',');
                    }
                    append(output, array.get(index));
                }
                output.append(']');
            }
            case Map<?, ?> object -> {
                output.append('{');
                var keys = object.keySet().stream().map(String.class::cast).sorted().toList();
                for (int index = 0; index < keys.size(); index++) {
                    if (index != 0) {
                        output.append(',');
                    }
                    String key = keys.get(index);
                    appendQuoted(output, key);
                    output.append(':');
                    append(output, object.get(key));
                }
                output.append('}');
            }
            default -> throw new IllegalArgumentException("Unsupported JSON value " + value.getClass().getName());
        }
    }

    private static void appendQuoted(StringBuilder output, String text) {
        output.append('"');
        for (int index = 0; index < text.length(); index++) {
            char next = text.charAt(index);
            if (next == '"' || next == '\\') {
                output.append('\\').append(next);
            } else if (next < 32 || Character.isSurrogate(next)) {
                output.append(String.format("\\u%04x", (int) next));
            } else {
                output.append(next);
            }
        }
        output.append('"');
    }

    private Object value(int depth) {
        whitespace();
        if (index == text.length() || depth > 64) {
            throw invalid("Incomplete or too deeply nested value");
        }
        return switch (text.charAt(index)) {
            case '{' -> object(depth + 1);
            case '[' -> array(depth + 1);
            case '"' -> string();
            case 't' -> literal("true", true);
            case 'f' -> literal("false", false);
            case 'n' -> literal("null", null);
            default -> integer();
        };
    }

    private Map<String, Object> object(int depth) {
        expect('{');
        var fields = new LinkedHashMap<String, Object>();
        if (!take('}')) {
            do {
                String key = string();
                if (fields.containsKey(key)) {
                    throw invalid("Duplicate field: " + key);
                }
                expect(':');
                fields.put(key, value(depth));
            } while (take(','));
            expect('}');
        }
        return fields;
    }

    private List<Object> array(int depth) {
        expect('[');
        var items = new ArrayList<>();
        if (!take(']')) {
            do {
                items.add(value(depth));
            } while (take(','));
            expect(']');
        }
        return items;
    }

    private String string() {
        expect('"');
        var value = new StringBuilder();
        while (index < text.length()) {
            char next = text.charAt(index++);
            if (next == '"') {
                return value.toString();
            }
            if (next < 32) {
                throw invalid("Unescaped control character");
            }
            value.append(next == '\\' ? escape() : next);
        }
        throw invalid("Unterminated string");
    }

    private char escape() {
        if (index == text.length()) {
            throw invalid("Unterminated escape");
        }
        return switch (text.charAt(index++)) {
            case '"', '\\', '/' -> text.charAt(index - 1);
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> unicodeEscape();
            default -> throw invalid("Unknown escape");
        };
    }

    private char unicodeEscape() {
        int value = 0;
        for (int step = 0; step < 4; step++) {
            if (index == text.length()) {
                throw invalid("Incomplete Unicode escape");
            }
            char next = text.charAt(index++);
            int digit = "0123456789abcdef".indexOf(Character.toLowerCase(next));
            if (digit < 0) {
                throw invalid("Invalid Unicode escape");
            }
            value = value * 16 + digit;
        }
        return (char) value;
    }

    private long integer() {
        int start = index;
        if (text.charAt(index) == '-') {
            index++;
        }
        boolean zero = index < text.length() && text.charAt(index) == '0';
        if (zero) {
            index++;
        }
        if (!zero) {
            while (index < text.length() && text.charAt(index) >= '0' && text.charAt(index) <= '9') {
                index++;
            }
        }
        try {
            return Long.parseLong(text.substring(start, index));
        } catch (NumberFormatException e) {
            throw invalid("Expected a signed 64-bit integer");
        }
    }

    private Object literal(String token, Object value) {
        if (!text.startsWith(token, index)) {
            throw invalid("Invalid literal");
        }
        index += token.length();
        return value;
    }

    private boolean take(char token) {
        whitespace();
        if (index < text.length() && text.charAt(index) == token) {
            index++;
            return true;
        }
        return false;
    }

    private void expect(char token) {
        if (!take(token)) {
            throw invalid("Expected " + token);
        }
    }

    private void whitespace() {
        while (index < text.length() && " \n\r\t".indexOf(text.charAt(index)) >= 0) {
            index++;
        }
    }

    private IllegalArgumentException invalid(String explanation) {
        return new IllegalArgumentException(explanation + " at offset " + index);
    }
}
