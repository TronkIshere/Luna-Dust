package lunadust.server.forge;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lunadust.content.ContentJson;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class Forge {
    private static final String MOONDEW = "canto1:mineral_moondew_stone";
    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final Idempotency idempotency;
    private final List<Map<?, ?>> recipes;

    Forge(JdbcClient jdbc, Ledger ledger, Idempotency idempotency, @Value("${luna.content-root}") String root)
            throws IOException {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.idempotency = idempotency;
        Path data = Path.of(root).resolve("content/cantos/canto_01/forge.json");
        if (!Files.isRegularFile(data)) {
            recipes = List.of();
            return;
        }
        if (!(ContentJson.read(Files.readString(data)) instanceof Map<?, ?> catalog)
                || !"canto1-forge-v1".equals(catalog.get("format"))
                || !(catalog.get("recipes") instanceof List<?> rows)) {
            throw new IllegalArgumentException("Invalid forge catalogue");
        }
        var loaded = new ArrayList<Map<?, ?>>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> recipe) || !(recipe.get("code") instanceof String code)
                    || !code.matches("[LKSVTD][0-9]{2}") || loaded.stream().anyMatch(prior -> code.equals(prior.get("code")))
                    || !("canto1:forge_" + code.toLowerCase(Locale.ROOT)).equals(recipe.get("id"))
                    || !(recipe.get("unlock") instanceof String gate)
                    || !List.of("basic", "smith", "ossuary", "moonwatch", "riptide", "tidewarden", "azure").contains(gate)
                    || !(recipe.get("wave") instanceof Long wave) || wave < 1 || wave > 2
                    || !(recipe.get("gold") instanceof Long gold) || gold < 1 || gold > 1000
                    || !(recipe.get("quantity") instanceof Long quantity) || quantity < 1 || quantity > 50
                    || !(recipe.get("ingredients") instanceof Map<?, ?> ingredients) || ingredients.isEmpty()
                    || ingredients.values().stream().anyMatch(amount -> !(amount instanceof Long value) || value < 1 || value > 99)) {
                throw new IllegalArgumentException("Invalid forge recipe: " + row);
            }
            loaded.add(recipe);
        }
        recipes = List.copyOf(loaded);
    }

    Map<String, Object> view(long account) {
        var lots = stock(account);
        boolean smith = isSmith(account);
        var visible = recipes.stream().map(recipe -> {
            var entry = new HashMap<Object, Object>(recipe);
            entry.put("availability", availability(recipe, smith));
            return Map.copyOf(entry);
        }).toList();
        long gold = jdbc.sql("SELECT balance FROM ledger_accounts WHERE code = ?").param("player:gold:" + account)
                .query(Long.class).optional().orElse(0L);
        var totals = new HashMap<String, Long>();
        lots.forEach(lot -> totals.merge(lot.id(), lot.quantity(), Math::addExact));
        return Map.of("recipes", visible, "stock", totals, "gold", gold);
    }

    StoredResponse submit(long account, String code, int batch, String key) {
        return idempotency.execute(account, "forge.craft", key, code + "/" + batch, () -> craft(account, code, batch, key));
    }

    private StoredResponse craft(long account, String code, int batch, String key) {
        // Serialize different craft requests for one warehouse without blocking the receipt's foreign-key lock.
        jdbc.sql("SELECT id FROM accounts WHERE id = ? FOR NO KEY UPDATE").param(account).query(Long.class).single();
        var prior = jdbc.sql("SELECT recipe, batches, receipt::text FROM forge_batches WHERE account_id = ? AND request_key = ?")
                .params(account, key).query((rs, row) -> new Prior(rs.getString(1), rs.getInt(2), rs.getString(3))).optional();
        if (prior.isPresent()) {
            var saved = prior.get();
            if (!saved.code().equals(code) || saved.batch() != batch) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "idempotency_key_reused", "The craft key is already used.");
            }
            return new StoredResponse(200, saved.receipt());
        }

        var recipe = recipes.stream().filter(row -> code.equals(row.get("code"))).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "forge_recipe_missing", "Unknown recipe."));
        String status = availability(recipe, isSmith(account));
        if (!status.equals("available")) throw new ApiException(HttpStatus.CONFLICT, status, "This recipe cannot be crafted yet.");

        var lots = stock(account);
        var moves = new ArrayList<Map<String, Object>>();
        for (var ingredient : ((Map<?, ?>) recipe.get("ingredients")).entrySet()) {
            long remaining = (long) ingredient.getValue() * batch;
            for (var lot : lots) {
                if (remaining == 0) break;
                if (!lot.id().equals(ingredient.getKey())) continue;
                long amount = Math.min(remaining, lot.quantity());
                remaining -= amount;
                moves.add(Map.of("id", lot.id(), "source", lot.source(), "delta", -amount));
            }
            if (remaining != 0) throw new ApiException(HttpStatus.CONFLICT, "forge_insufficient_materials", "Insufficient materials.");
        }

        long cost = (long) recipe.get("gold") * batch;
        long player = ledger.open("player:gold:" + account, "player", account, "gold");
        long sink = ledger.open("system:gold-sink", "system", null, "gold");
        long ledgerId = ledger.post("forge:" + account + ":" + key, "Sanctuary forge",
                List.of(new Ledger.Leg(player, -cost), new Ledger.Leg(sink, cost)));

        long output = (long) recipe.get("quantity") * batch;
        moves.add(Map.of("id", code, "source", "", "delta", output));
        String receipt = jdbc.sql("""
                INSERT INTO forge_batches (account_id, request_key, recipe, batches, receipt)
                VALUES (?, ?, ?, ?, ?::jsonb)
                RETURNING receipt::text""").params(account, key, code, batch, ContentJson.write(Map.of(
                        "recipe", code, "batches", batch, "quantity", output, "gold", cost,
                        "ledger_id", Long.toString(ledgerId), "recipe_version", 1, "materials", moves))).query(String.class).single();
        return new StoredResponse(200, receipt);
    }

    /** The mineral projection uses the same accounting as Forge, including deposits extracted before this feature. */
    public List<Map<String, Object>> mineralStash(long account) {
        var result = new ArrayList<Map<String, Object>>();
        for (var lot : stock(account)) {
            if (!lot.id().startsWith("canto1:mineral_")) continue;
            for (long left = lot.quantity(); left > 0; left -= 99) {
                var entry = new LinkedHashMap<String, Object>();
                entry.put("id", lot.id());
                entry.put("quantity", Math.min(left, 99));
                if (lot.life() > 0) entry.put("expires_in_runs", (long) lot.life());
                result.add(Map.copyOf(entry));
            }
        }
        return List.copyOf(result);
    }

    private List<Lot> stock(long account) {
        return jdbc.sql("""
                WITH history AS (
                    SELECT expedition_id, receipt,
                        row_number() OVER (ORDER BY settled_at DESC, expedition_id DESC) - 1 AS age
                    FROM settlements WHERE account_id = :account
                ), sources AS (
                    SELECT item->>'id' AS id,
                        CASE WHEN item->>'id' = :moondew THEN history.expedition_id ELSE '' END AS source,
                        CASE WHEN item->>'id' = :moondew THEN 3 - history.age ELSE 0 END AS life,
                        (item->>'quantity')::bigint AS delta
                    FROM history
                    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(history.receipt->'returned_pack', '[]'::jsonb)) item
                    WHERE item->>'kind' = 'mineral' AND (item->>'id' <> :moondew OR history.age < 3)
                ), moves AS (
                    SELECT change->>'id' AS id, change->>'source' AS source, 0 AS life,
                        (change->>'delta')::bigint AS delta
                    FROM forge_batches
                    CROSS JOIN LATERAL jsonb_array_elements(receipt->'materials') change
                    WHERE account_id = :account
                )
                SELECT id, source, max(life) AS life, sum(delta) AS quantity
                FROM (SELECT * FROM sources UNION ALL SELECT * FROM moves) AS inventory
                GROUP BY id, source HAVING sum(delta) > 0
                ORDER BY id, life, source""").param("account", account).param("moondew", MOONDEW)
                .query((rs, row) -> new Lot(rs.getString("id"), rs.getString("source"), rs.getInt("life"),
                        rs.getLong("quantity"))).list();
    }

    private boolean isSmith(long account) {
        return jdbc.sql("""
                SELECT EXISTS(SELECT 1 FROM settlements WHERE account_id = ?
                AND ending IN ('partial_extraction', 'full_extraction')
                AND receipt->'returned_pack' @> '[{"kind":"mineral"}]'::jsonb)""").param(account).query(Boolean.class).single();
    }

    private static String availability(Map<?, ?> recipe, boolean smith) {
        String code = Objects.toString(recipe.get("code"));
        Object gate = recipe.get("unlock");
        if (!Long.valueOf(1).equals(recipe.get("wave")) || !(code.startsWith("L") || code.startsWith("K"))
                || !List.of("basic", "smith").contains(gate)) return "forge_in_preparation";
        return gate.equals("basic") || smith ? "available" : "forge_smith_required";
    }

    private record Lot(String id, String source, int life, long quantity) {}
    private record Prior(String code, int batch, String receipt) {}
}
