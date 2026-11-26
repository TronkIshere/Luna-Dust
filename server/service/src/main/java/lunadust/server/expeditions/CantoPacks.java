package lunadust.server.expeditions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import lunadust.content.ContentJson;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Canto content packs beside the core pack (#104, ADR-04 part 2). Each {@code content/cantos/<dir>/manifest.json}
 * deploys one pack at one version. The server holds whether a pack is on and at which version
 * ({@code canto_pack_switches}, append-only). A pack is off until an admin activates it, so deploying a pack changes
 * nothing for players. Content loading into the rules comes with the first content issue (#105).
 */
@Service
public class CantoPacks {

    private static final Pattern NAME = Pattern.compile("[a-z][a-z0-9_]*");
    private final JdbcClient jdbc;
    private final Map<String, Integer> deployed = new TreeMap<>();
    private final Map<String, Integer> requiredCore = new TreeMap<>();

    public CantoPacks(JdbcClient jdbc, @Value("${luna.content-root}") String contentRoot) throws IOException {
        this.jdbc = jdbc;
        Path cantos = Path.of(contentRoot, "content", "cantos");
        if (!Files.isDirectory(cantos)) {
            return;
        }
        try (Stream<Path> dirs = Files.list(cantos)) {
            for (Path manifest : dirs.map(d -> d.resolve("manifest.json")).filter(Files::isRegularFile).sorted().toList()) {
                Object parsed = ContentJson.read(Files.readString(manifest));
                if (!(parsed instanceof Map<?, ?> m) || !"pack-manifest-v1".equals(m.get("format"))
                        || !(m.get("pack") instanceof String pack) || !NAME.matcher(pack).matches() || Expeditions.PACK.equals(pack)
                        || !(m.get("version") instanceof Number v) || v.intValue() < 1 || deployed.containsKey(pack)) {
                    // Fail at startup rather than serve a pack the validator (scripts/ci/validate_packs.py) would reject.
                    throw new IOException("invalid canto pack manifest: " + manifest);
                }
                deployed.put(pack, v.intValue());
                requiredCore.put(pack, m.get("requires") instanceof Map<?, ?> r && r.get("core") instanceof Number c ? c.intValue() : 1);
            }
        }
    }

    /** Packs that are on, with their active version. */
    public Map<String, Integer> active() {
        Map<String, Integer> on = new TreeMap<>();
        jdbc.sql("SELECT DISTINCT ON (pack) pack, version FROM canto_pack_switches ORDER BY pack, id DESC")
                .query((rs, n) -> {
                    int version = rs.getInt("version");
                    if (!rs.wasNull() && deployed.containsKey(rs.getString("pack"))) {
                        on.put(rs.getString("pack"), version);
                    }
                    return null;
                }).list();
        return on;
    }

    public boolean deployed(String pack) {
        return deployed.containsKey(pack);
    }

    /** Switches a deployed pack on at its deployed version. Versions only move forward; re-activating is a no-op. */
    public void activate(String pack, int version, long actor, int activeCore) {
        require(pack);
        if (requiredCore.get(pack) > activeCore) {
            throw new ApiException(HttpStatus.CONFLICT, "pack_requires_newer", "This pack needs a newer core pack version.");
        }
        if (version != deployed.get(pack)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "pack_version_not_found", "This pack version is not deployed.");
        }
        int highest = jdbc.sql("SELECT coalesce(max(version), 0) FROM canto_pack_switches WHERE pack = ?").param(pack).query(Integer.class).single();
        if (version < highest) {
            throw new ApiException(HttpStatus.CONFLICT, "version_not_newer", "Pack versions only move forward.");
        }
        if (Integer.valueOf(version).equals(active().get(pack))) {
            return;
        }
        jdbc.sql("INSERT INTO canto_pack_switches (pack, version, switched_by) VALUES (?, ?, ?)").params(pack, version, actor).update();
    }

    /** Switches a pack off. New clients no longer need it; the row history keeps the earlier activation. */
    public void deactivate(String pack, long actor) {
        require(pack);
        if (!active().containsKey(pack)) {
            throw new ApiException(HttpStatus.CONFLICT, "pack_not_active", "This pack is not active.");
        }
        jdbc.sql("INSERT INTO canto_pack_switches (pack, version, switched_by) VALUES (?, NULL, ?)").params(pack, actor).update();
    }

    private void require(String pack) {
        if (!deployed.containsKey(pack)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "pack_not_found", "No such Canto pack is deployed.");
        }
    }
}
