import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

class Server {
    public static void main(String[] args) throws Exception {
        String version = args[0];
        JsonArray commands = JsonParser.parseString(Files.readString(Path.of(args[1]))).getAsJsonArray();
        Map<String, String> fields = Map.of("embark", "route", "act", "action", "extract", "exit");
        Set<String> seen = new HashSet<>();
        for (JsonElement item : commands) {
            JsonObject command = item.getAsJsonObject();
            String type = command.get("type").getAsString();
            if (!fields.containsKey(type) || !seen.add(type)) {
                throw new IllegalArgumentException("Unexpected command: " + type);
            }
            requireString(command, fields.get(type));
            if (version.equals("command") && type.equals("act")) {
                requireString(command, "turn");
            }
        }
        if (seen.size() != fields.size()) {
            throw new IllegalArgumentException("Missing command examples");
        }
        JsonArray events = new JsonArray();
        events.add(event("embarked", "route", "ruin"));
        events.add(event("acted", "action", "wait"));
        events.add(event("hurt", version.equals("event") ? "target" : "actor", "scout"));
        events.add(event("extracted", "exit", "gate"));
        events.add(event("settled", "receipt", "receipt-1"));
        Files.writeString(Path.of(args[2]), events.toString());
    }

    private static void requireString(JsonObject message, String key) {
        JsonElement value = message.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Missing or invalid command field: " + key);
        }
    }

    private static JsonObject event(String type, String field, String value) {
        JsonObject message = new JsonObject();
        message.addProperty("type", type);
        message.addProperty(field, value);
        return message;
    }
}
