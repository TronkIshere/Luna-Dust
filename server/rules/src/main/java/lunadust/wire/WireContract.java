package lunadust.wire;

import lunadust.content.ContentJson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import lunadust.content.ContentText;

/** Validates closed request and response shapes for a bundled wire schema. */
public final class WireContract {
    private final Map<?, ?> definitions;

    public WireContract(Path schema) throws IOException {
        Object document = ContentJson.read(ContentText.read(schema));
        definitions = (Map<?, ?>) ((Map<?, ?>) document).get("$defs");
    }

    public boolean validRequest(Object value) {
        return validate(value, (Map<?, ?>) definitions.get("request"));
    }

    public boolean validResponse(Object value) {
        return validate(value, (Map<?, ?>) definitions.get("response"));
    }

    private boolean validate(Object value, Map<?, ?> shape) {
        if (shape.get("$ref") instanceof String reference) {
            return validate(value, (Map<?, ?>) definitions.get(reference.substring("#/$defs/".length())));
        }
        if (shape.get("oneOf") instanceof List<?> choices) {
            int matches = 0;
            for (Object choice : choices) {
                if (validate(value, (Map<?, ?>) choice)) {
                    matches++;
                }
            }
            return matches == 1;
        }
        if (shape.containsKey("const") && !shape.get("const").equals(value)) {
            return false;
        }
        if (shape.get("enum") instanceof List<?> values && !values.contains(value)) {
            return false;
        }
        return switch ((String) shape.get("type")) {
            case null -> true;
            case "object" -> value instanceof Map<?, ?> object && objectMatches(object, shape);
            case "array" -> value instanceof List<?> array && arrayMatches(array, shape);
            case "string" -> value instanceof String string && stringMatches(string, shape);
            case "integer" -> value instanceof Number number && integerMatches(number, shape);
            case "boolean" -> value instanceof Boolean;
            default -> throw new IllegalArgumentException("Unsupported wire schema type: " + shape.get("type"));
        };
    }

    private boolean objectMatches(Map<?, ?> value, Map<?, ?> shape) {
        var required = (List<?>) shape.get("required");
        if (!value.keySet().containsAll(required)) {
            return false;
        }
        var properties = (Map<?, ?>) shape.get("properties");
        for (var field : value.entrySet()) {
            if (shape.get("propertyNames") instanceof Map<?, ?> keyShape && !validate(field.getKey(), keyShape))
                return false;
            Object fieldShape = properties.getOrDefault(field.getKey(), null);
            if (fieldShape == null) fieldShape = shape.get("additionalProperties");
            if (!(fieldShape instanceof Map<?, ?> property) || !validate(field.getValue(), property)) {
                return false;
            }
        }
        return true;
    }

    private boolean arrayMatches(List<?> values, Map<?, ?> shape) {
        if ((shape.get("minItems") instanceof Long min && values.size() < min)
                || (shape.get("maxItems") instanceof Long max && values.size() > max)) {
            return false;
        }
        var items = (Map<?, ?>) shape.get("items");
        for (Object element : values) {
            if (!validate(element, items)) {
                return false;
            }
        }
        return true;
    }

    private static boolean stringMatches(String value, Map<?, ?> shape) {
        return (!(shape.get("minLength") instanceof Long min) || value.length() >= min)
                && (!(shape.get("maxLength") instanceof Long max) || value.length() <= max)
                && (!(shape.get("pattern") instanceof String pattern) || Pattern.matches(pattern, value));
    }

    private static boolean integerMatches(Number value, Map<?, ?> shape) {
        if (!(value instanceof Integer || value instanceof Long)) {
            return false;
        }
        return (!(shape.get("minimum") instanceof Long min) || value.longValue() >= min)
                && (!(shape.get("maximum") instanceof Long max) || value.longValue() <= max);
    }
}
