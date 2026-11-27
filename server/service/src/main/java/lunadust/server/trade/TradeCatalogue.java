package lunadust.server.trade;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lunadust.content.ContentJson;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Tradeability comes from the reviewed Canto I item definitions. */
@Component
final class TradeCatalogue {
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
            selected.add((String) item.get("id"));
            if (item.get("replaces") instanceof List<?> legacy) legacy.forEach(id -> selected.add((String) id));
        }
        eligible = Set.copyOf(selected);
    }

    boolean tradeable(String template) {
        return eligible.contains(template);
    }
}
