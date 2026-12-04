package lunadust.content;

import lunadust.rules.EnemyAi.Archetype;
import lunadust.rules.EnemyAi.Family;
import lunadust.rules.EnemyAi.Profile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Loads the prototype enemy action weights. Encounters assign these profiles to spawned enemy IDs. */
public final class EnemyAiProfiles {
    private EnemyAiProfiles() {}

    public static Map<Archetype, Profile> load(Path path) throws IOException {
        Object parsed = ContentJson.read(ContentText.read(path));
        if (!(parsed instanceof Map<?, ?> root) || !root.keySet().equals(Set.of("format", "weights"))
                || !"p3-enemy-ai-v1".equals(root.get("format")) || !(root.get("weights") instanceof Map<?, ?> rows)) {
            throw new IllegalArgumentException("Expected p3-enemy-ai-v1 weights in " + path);
        }
        var profiles = new EnumMap<Archetype, Profile>(Archetype.class);
        for (Archetype archetype : Archetype.values()) {
            String name = key(archetype);
            if (!(rows.get(name) instanceof Map<?, ?> values) || values.size() != Family.values().length) {
                throw new IllegalArgumentException("Missing or unexpected action weights for " + name);
            }
            var weights = new EnumMap<Family, Integer>(Family.class);
            for (Family family : Family.values()) {
                Object value = values.get(key(family));
                if (!(value instanceof Long number) || number < 0L || number > 1000L) {
                    throw new IllegalArgumentException("Invalid " + key(family) + " weight for " + name);
                }
                weights.put(family, number.intValue());
            }
            profiles.put(archetype, new Profile(archetype, weights));
        }
        if (rows.size() != profiles.size()) {
            throw new IllegalArgumentException("Unknown enemy archetype in " + path);
        }
        return Collections.unmodifiableMap(profiles);
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
