package lunadust.server.trade;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map;
import java.util.Set;
import lunadust.content.ContentJson;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Tradeability comes from the reviewed Canto I item definitions. */
@Component
public final class TradeCatalogue {
    private final java.util.Map<String, Map<?, ?>> weapons = new java.util.HashMap<>();
    private final Set<String> eligible;

    TradeCatalogue(@Value("${luna.content-root}") String contentRoot) throws IOException {
        Path source = Path.of(contentRoot, "content", "cantos", "canto_01", "items.json");
        if (!Files.exists(source)) {
            eligible = Set.of();
            return;
        }
        var items = (Map<?, ?>) ContentJson.read(Files.readString(source));
        var selected = new HashSet<String>();
        for (Object row : (List<?>) items.get("items")) {
            var item = (Map<?, ?>) row;
            if (!Boolean.TRUE.equals(item.get("tradeable"))) continue;
            if ("weapon".equals(item.get("slot"))) {
                weapons.put((String) item.get("id"), item);
                if (item.get("replaces") instanceof List<?> aliases) aliases.forEach(id -> weapons.put((String) id, item));
            }
            selected.add((String) item.get("id"));
            if (item.get("replaces") instanceof List<?> legacy) legacy.forEach(id -> selected.add((String) id));
        }
        eligible = Set.copyOf(selected);
    }

    public Map<?, ?> weapon(String template) { return weapons.get(template); }

    boolean tradeable(String template) {
        return eligible.contains(template);
    }
}
