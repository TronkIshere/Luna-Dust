package lunadust.runtime;

import lunadust.content.ContentJson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import lunadust.content.ContentText;

record WorldModifier(String id, int revision, int decay) {
    private static final String FORMAT = "world-modifier-v1";

    @FunctionalInterface
    interface Source {
        WorldModifier load() throws IOException;
    }

    static WorldModifier load(Path path) throws IOException {
        return parse(ContentJson.read(ContentText.read(path)));
    }

    static WorldModifier parse(Object source) {
        if (!(source instanceof Map<?, ?> fields) ||
                !fields.keySet().equals(Set.of("format", "id", "revision", "light_decay_per_move")) ||
                !FORMAT.equals(fields.get("format")) ||
                !(fields.get("id") instanceof String id) || !id.matches("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}") ||
                !(fields.get("revision") instanceof Long revision) || revision < 1 || revision > Integer.MAX_VALUE ||
                !(fields.get("light_decay_per_move") instanceof Long decay) || decay < 1 || decay > 100) {
            throw new IllegalArgumentException("Unsupported or invalid light modifier");
        }
        return new WorldModifier(id, revision.intValue(), decay.intValue());
    }

    Map<String, Object> snapshot() {
        return Map.of("format", FORMAT, "id", id, "revision", revision, "light_decay_per_move", decay);
    }
}
