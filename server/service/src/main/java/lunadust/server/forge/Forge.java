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
import lunadust.rules.ExpeditionConsequences.GearKind;
import lunadust.runtime.ForgeWear;
import lunadust.runtime.HostedAuthority;
import lunadust.runtime.TradeInventory;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.SequencedCommands;
import org.springframework.context.annotation.Lazy;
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
    private final Expeditions expeditions;
    private final SequencedCommands commands;
    private final MaterialLots materialLots;
    private final int wave;

    Forge(JdbcClient jdbc, Ledger ledger, Idempotency idempotency, @Lazy Expeditions expeditions, SequencedCommands commands,
          MaterialLots materialLots,
          @Value("${luna.content-root}") String root, @Value("${luna.forge.wave:1}") int wave)
            throws IOException {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.idempotency = idempotency;
        this.expeditions = expeditions;
        this.commands = commands;
        this.materialLots = materialLots;
        if (wave < 1 || wave > 2) throw new IllegalArgumentException("Unsupported forge wave");
        this.wave = wave;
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
                    || !(recipe.get("wave") instanceof Long recipeWave) || recipeWave < 1 || recipeWave > 2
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
        return commands.withLockedAccount("expedition", account, seq -> view(account, expeditions.detachedCompany(account, seq)));
    }

    private Map<String, Object> view(long account, HostedAuthority authority) {
        var lots = stock(account);
        var gates = unlocked(account);
        var inventory = withStarterKits(account, authority.tradeCompany(account).inventory());
        var visible = recipes.stream().map(recipe -> {
            var entry = new HashMap<Object, Object>(recipe);
            entry.put("availability", availability(recipe, gates));
            return Map.copyOf(entry);
        }).toList();
        long gold = jdbc.sql("SELECT balance FROM ledger_accounts WHERE code = ?").param("player:gold:" + account)
                .query(Long.class).optional().orElse(0L);
        var totals = new HashMap<String, Long>();
        lots.forEach(lot -> totals.merge(lot.id(), lot.quantity(), Math::addExact));
        inventory.supplies().forEach((id, amount) -> {
            if (id.startsWith("canto1:forge_")) totals.put(id.substring("canto1:forge_".length()).toUpperCase(Locale.ROOT), amount.longValue());
        });
        var equipment = inventory.gear().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .filter(row -> row.getValue().condition() != null)
                .map(row -> Map.of("id", row.getKey(), "template", row.getValue().template(),
                        "member", Objects.toString(row.getValue().equippedMember(), ""), "wear", row.getValue().condition().snapshot())).toList();
        return Map.of("recipes", visible, "stock", totals, "gold", gold, "equipment", equipment, "roster", authority.forgeRoster());
    }

    StoredResponse submit(long account, String code, int batch, String key) {
        return idempotency.execute(account, "forge.craft", key, code + "/" + batch,
                () -> commands.withLockedAccount("expedition", account, seq -> craft(account, seq, code, batch, key)));
    }

    private StoredResponse craft(long account, long seq, String code, int batch, String key) {
        var prior = jdbc.sql("SELECT recipe, batches, receipt::text FROM forge_batches WHERE account_id = ? AND request_key = ?")
                .params(account, key).query((rs, row) -> new Prior(rs.getString(1), rs.getInt(2), rs.getString(3))).optional();
        if (prior.isPresent()) {
            var saved = prior.get();
            if (!saved.code().equals(code) || saved.batch() != batch) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "idempotency_key_reused", "The craft key is already used.");
            }
            return new StoredResponse(200, saved.receipt());
        }

        var recipe = recipe(code);
        var inventory = availableInventory(account, seq);
        String status = availability(recipe, unlocked(account));
        if (!status.equals("available")) throw new ApiException(HttpStatus.CONFLICT, status, "This recipe cannot be crafted yet.");

        materialLots.synchronize(account, physicalStock(account, inventory));
        var moves = materialDebit(account, (Map<?, ?>) recipe.get("ingredients"), batch);
        long cost = (long) recipe.get("gold") * batch;
        long ledgerId = charge(account, "craft:" + key, cost);
        int output = Math.toIntExact((long) recipe.get("quantity") * batch);
        String itemId = (String) recipe.get("id");
        var produced = new ArrayList<String>();
        var gear = new LinkedHashMap<>(inventory.gear());
        var supplies = new LinkedHashMap<>(inventory.supplies());
        switch (code.charAt(0)) {
            case 'V', 'T' -> {
                var wear = newWear(recipe, code);
                String template = recipe.get("template") instanceof String base ? base : itemId;
                var kind = kind(code);
                for (int index = 0; index < output; index++) {
                    String instance = "account:" + account + ":forge:" + ledgerId + ":" + (index + 1);
                    gear.put(instance, new TradeInventory.Item(template, kind, null, true, null, wear));
                    produced.add(instance);
                }
            }
            case 'S', 'D' -> supplies.merge(itemId, output, Math::addExact);
            default -> moves.add(Map.of("id", code, "source", "", "delta", output));
        }
        if (slots(gear, supplies) > Math.max(16, slots(inventory.gear(), inventory.supplies())))
            throw rejected("insufficient_capacity");
        long lot = materialLots.forged(account, produced.isEmpty() ? itemId : null, output, code + "#" + ledgerId, moves);
        var receipt = new LinkedHashMap<>(Map.<String, Object>of("recipe", code, "batches", batch, "quantity", output, "gold", cost,
                "ledger_id", Long.toString(ledgerId), "recipe_version", 1, "materials", moves, "gear_ids", produced));
        if (lot != 0) receipt.put("material_lot", lot);
        append(account, seq, "craft:" + key, "craft", receipt, new TradeInventory(gear, supplies, inventory.issuedRoster(),
                inventory.observedSettlements()));
        return new StoredResponse(200, saveBatch(account, key, code, batch, receipt));
    }

    private ArrayList<Map<String, Object>> materialDebit(long account, Map<?, ?> required, int batch) {
        var lots = stock(account);
        var moves = new ArrayList<Map<String, Object>>();
        for (var ingredient : required.entrySet()) {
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

        return moves;
    }

    private long charge(long account, String key, long cost) {
        if (cost == 0) return 0;
        long player = ledger.open("player:gold:" + account, "player", account, "gold");
        long sink = ledger.open("system:gold-sink", "system", null, "gold");
        return ledger.post("forge:" + account + ":" + key, "Sanctuary forge",
                List.of(new Ledger.Leg(player, -cost), new Ledger.Leg(sink, cost)));
    }

    private String saveBatch(long account, String key, String code, int batch, Map<String, Object> receipt) {
        return jdbc.sql("""
                INSERT INTO forge_batches (account_id, request_key, recipe, batches, receipt)
                VALUES (?, ?, ?, ?, ?::jsonb)
                RETURNING receipt::text""").params(account, key, code, batch, ContentJson.write(receipt)).query(String.class).single();
    }

    private Map<?, ?> recipe(String code) {
        return recipes.stream().filter(row -> code.equals(row.get("code"))).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "forge_recipe_missing", "Unknown recipe."));
    }

    private TradeInventory availableInventory(long account, long seq) {
        var company = expeditions.detachedCompany(account, seq).tradeCompany(account);
        if (company.inExpedition() || expeditions.cooperativeActive(account) || expeditions.huntActive(account))
            throw rejected("expedition_active");
        return withStarterKits(account, company.inventory());
    }

    private TradeInventory withStarterKits(long account, TradeInventory inventory) {
        if (jdbc.sql("SELECT EXISTS(SELECT 1 FROM forge_inventory_events WHERE account_id = ?)")
                .param(account).query(Boolean.class).single()) return inventory;
        var stock = new LinkedHashMap<>(inventory.supplies());
        stock.merge("canto1:forge_s01", 2, Math::addExact);
        stock.merge("canto1:forge_s02", 2, Math::addExact);
        return new TradeInventory(inventory.gear(), stock, inventory.issuedRoster(), inventory.observedSettlements());
    }

    private void append(long account, long seq, String key, String operation, Map<String, Object> receipt, TradeInventory inventory) {
        append(account, seq, key, operation, receipt, inventory, 0);
    }

    private void append(long account, long seq, String key, String operation, Map<String, Object> receipt,
                        TradeInventory inventory, long dustDelta) {
        jdbc.sql("""
                INSERT INTO forge_inventory_events (account_id, after_seq, request_key, operation, receipt, effect)
                VALUES (?, ?, ?, ?, ?::jsonb, ?::jsonb)""").params(account, seq, key, operation, ContentJson.write(receipt),
                ContentJson.write(Map.of("inventory", inventory.snapshot(), "dust_delta", dustDelta))).update();
    }

    Map<String, Long> marketStock(long account, long seq) {
        var totals = new java.util.TreeMap<String, Long>();
        physicalStock(account, expeditions.detachedCompany(account, seq).tradeCompany(account).inventory())
                .forEach((key, amount) -> totals.merge(key.item(), amount, Math::addExact));
        return totals;
    }

    void syncMarketLots(long account, long seq) {
        materialLots.synchronize(account, physicalStock(account, expeditions.detachedCompany(account, seq).tradeCompany(account).inventory()));
    }

    private Map<MaterialLots.StockKey, Long> physicalStock(long account, TradeInventory inventory) {
        var result = new LinkedHashMap<MaterialLots.StockKey, Long>();
        for (var lot : stock(account)) {
            result.merge(new MaterialLots.StockKey(MaterialLots.canonical(lot.id()), lot.source()), lot.quantity(), Math::addExact);
        }
        inventory.supplies().forEach((id, quantity) -> {
            if (id.startsWith("canto1:forge_")) result.put(new MaterialLots.StockKey(id, null), quantity.longValue());
        });
        return result;
    }

    boolean marketAvailable(long account, long seq) {
        return !expeditions.detachedCompany(account, seq).tradeCompany(account).inExpedition()
                && !expeditions.cooperativeActive(account) && !expeditions.huntActive(account);
    }

    void marketMove(long account, long seq, long listing, String operation, String item, int delta, long dustDelta) {
        stockMove(account, seq, "market:" + listing + ":" + operation, "market", Map.of("listing", listing, "action", operation),
                operation.equals("purchase"), item, delta, dustDelta);
    }

    void orderMove(long account, long seq, long order, String operation, String item, int delta, long dustDelta) {
        stockMove(account, seq, "order:" + order + ":" + operation, "order", Map.of("order", order, "action", operation),
                operation.equals("receive"), item, delta, dustDelta);
    }

    /** Moves forged gear for an order settlement in one journal event per account. Only the order path moves bound gear. */
    void orderGear(long from, long fromSeq, long to, long toSeq, long order, List<String> gearIds, String recipe, long supplierDust) {
        var source = withStarterKits(from, expeditions.detachedCompany(from, fromSeq).tradeCompany(from).inventory());
        var target = withStarterKits(to, expeditions.detachedCompany(to, toSeq).tradeCompany(to).inventory());
        var sent = new LinkedHashMap<>(source.gear());
        var received = new LinkedHashMap<>(target.gear());
        for (String id : gearIds) {
            var item = sent.remove(id);
            if (item == null || item.wear() == null || !recipe.equals(item.wear().recipe()) || item.wear().broken()
                    || item.lockedBy() != null || item.equippedMember() != null || received.containsKey(id))
                throw rejected("order_delivery_mismatch");
            received.put(id, item);
        }
        if (slots(received, target.supplies()) > Math.max(16, slots(target.gear(), target.supplies())))
            throw rejected("insufficient_capacity");
        var receipt = Map.<String, Object>of("order", order, "gear_ids", gearIds);
        append(from, fromSeq, "order:" + order + ":send", "order", receipt,
                new TradeInventory(sent, source.supplies(), source.issuedRoster(), source.observedSettlements()), supplierDust);
        append(to, toSeq, "order:" + order + ":receive", "order", receipt,
                new TradeInventory(received, target.supplies(), target.issuedRoster(), target.observedSettlements()), 0);
    }

    /** Forged pieces of one recipe that a supplier can hand over now, in a stable order. */
    List<String> orderCandidates(long account, long seq, String recipe) {
        return expeditions.detachedCompany(account, seq).tradeCompany(account).inventory().gear().entrySet().stream()
                .filter(row -> row.getValue().wear() != null && recipe.equals(row.getValue().wear().recipe())
                        && !row.getValue().wear().broken() && row.getValue().lockedBy() == null && row.getValue().equippedMember() == null)
                .map(Map.Entry::getKey).sorted().toList();
    }

    boolean hasRecipe(String code) {
        return recipes.stream().anyMatch(row -> code.equals(row.get("code")));
    }

    boolean canCraft(long account, String code) {
        return availability(recipe(code), unlocked(account)).equals("available");
    }

    private void stockMove(long account, long seq, String key, String operation, Map<String, Object> label, boolean receiving,
                           String item, int delta, long dustDelta) {
        var inventory = withStarterKits(account, expeditions.detachedCompany(account, seq).tradeCompany(account).inventory());
        var materials = new ArrayList<Map<String, Object>>();
        if (delta != 0) {
            if (item.startsWith("canto1:mineral_") || item.equals("canto1:forge_l13")) {
                materials.add(Map.of("id", item.equals("canto1:forge_l13") ? "L13" : item, "source", "", "delta", delta));
            } else {
                var supplies = new LinkedHashMap<>(inventory.supplies());
                int next = Math.addExact(supplies.getOrDefault(item, 0), delta);
                if (next < 0) throw rejected("forge_insufficient_materials");
                if (next == 0) supplies.remove(item); else supplies.put(item, next);
                if (receiving && slots(inventory.gear(), supplies) > Math.max(16, slots(inventory.gear(), inventory.supplies())))
                    throw rejected("insufficient_capacity");
                inventory = new TradeInventory(inventory.gear(), supplies, inventory.issuedRoster(), inventory.observedSettlements());
            }
        }
        var receipt = new LinkedHashMap<String, Object>(label);
        receipt.put("materials", materials);
        append(account, seq, key, operation, receipt, inventory, dustDelta);
    }

    void bridgeDust(long account, long seq, String key, long dustDelta) {
        var inventory = withStarterKits(account, expeditions.detachedCompany(account, seq).tradeCompany(account).inventory());
        append(account, seq, "market-bridge:" + key, "market_bridge", Map.of("transfer", key), inventory, dustDelta);
    }

    StoredResponse maintain(long account, String operation, String itemId, String member, String key) {
        String fingerprint = ContentJson.write(List.of(operation, itemId, member));
        return idempotency.execute(account, "forge.maintenance", key, fingerprint,
                () -> commands.withLockedAccount("expedition", account, seq -> maintainLocked(account, seq, operation,
                        itemId, member, key, fingerprint)));
    }

    private StoredResponse maintainLocked(long account, long seq, String operation, String itemId, String member,
                                          String key, String fingerprint) {
        String journalKey = "maintenance:" + key;
        var prior = jdbc.sql("SELECT receipt::text FROM forge_inventory_events WHERE account_id = ? AND request_key = ?")
                .params(account, journalKey).query(String.class).optional();
        if (prior.isPresent()) {
            var receipt = (Map<?, ?>) ContentJson.read(prior.get());
            if (!fingerprint.equals(receipt.get("request"))) throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "idempotency_key_reused", "The maintenance key is already used.");
            return new StoredResponse(200, prior.get());
        }
        var inventory = availableInventory(account, seq);
        var gear = new LinkedHashMap<>(inventory.gear());
        var supplies = new LinkedHashMap<>(inventory.supplies());
        var item = gear.get(itemId);
        if (item == null || item.lockedBy() != null || item.condition() == null) throw rejected("item_unavailable");
        var wear = item.condition();
        var recipe = recipe(wear.recipe());
        var profile = (Map<?, ?>) recipe.get("maintenance");
        var moves = new ArrayList<Map<String, Object>>();
        boolean touchesMaterials = List.of("patch", "overhaul", "salvage").contains(operation);
        if (touchesMaterials) materialLots.synchronize(account, physicalStock(account, inventory));
        long cost = 0;
        switch (operation) {
            case "equip" -> {
                if (wear.broken()) throw rejected("forge_broken");
                String role = expeditions.detachedCompany(account, seq).rosterRole(member);
                var allowed = (List<?>) recipe.get("classes");
                if (role == null || !(allowed.contains(role) || allowed.contains("all")
                        || allowed.contains("frontline") && (role.equals("knight") || role.equals("barber_surgeon"))))
                    throw rejected("incompatible_weapon");
                gear.replaceAll((id, old) -> member.equals(old.equippedMember()) && old.kind() == item.kind()
                        ? old.equipped(null) : old);
                gear.put(itemId, item.equipped(member));
            }
            case "unequip" -> gear.put(itemId, item.equipped(null));
            case "patch" -> {
                try { wear = wear.patch(item.kind()); }
                catch (IllegalStateException invalid) { throw rejected(invalid.getMessage()); }
                takeSupply(supplies, wear.kit(), 1);
                gear.put(itemId, item.withWear(wear));
            }
            case "overhaul" -> {
                if (!availability(recipe, unlocked(account)).equals("available")) throw rejected("forge_milestone_required");
                try { wear = wear.overhaul(); }
                catch (IllegalStateException invalid) { throw rejected(invalid.getMessage()); }
                var ingredients = new LinkedHashMap<>();
                ((Map<?, ?>) profile.get("overhaul_ingredients")).forEach((id, amount) -> {
                    String part = (String) id;
                    if (part.startsWith("S")) takeSupply(supplies, part, ((Number) amount).intValue());
                    else ingredients.put(part, amount);
                });
                moves.addAll(materialDebit(account, ingredients, 1));
                cost = ((Number) profile.get("overhaul_gold")).longValue();
                gear.put(itemId, item.withWear(wear));
            }
            case "salvage" -> {
                if (!wear.broken() || !(profile.get("salvage") instanceof Map<?, ?> returned)) throw rejected("forge_not_scrap");
                returned.forEach((id, quantity) -> moves.add(Map.of("id", id, "source", "", "delta", quantity)));
                gear.remove(itemId);
            }
            default -> throw rejected("invalid_request");
        }
        if (slots(gear, supplies) > Math.max(16, slots(inventory.gear(), inventory.supplies())))
            throw rejected("insufficient_capacity");
        if (touchesMaterials) {
            var debits = new ArrayList<>(moves);
            inventory.supplies().forEach((id, quantity) -> {
                int spent = quantity - supplies.getOrDefault(id, 0);
                if (spent > 0) debits.add(Map.of("id", id, "delta", -spent));
            });
            materialLots.forged(account, null, 0, null, debits);
            if (operation.equals("salvage")) materialLots.salvaged(account, itemId, moves);
        }
        long ledgerId = charge(account, journalKey, cost);
        var receipt = Map.<String, Object>of("request", fingerprint, "operation", operation, "gear_id", itemId,
                "recipe", wear.recipe(), "wear", wear.snapshot(), "materials", moves, "gold", cost, "ledger_id", Long.toString(ledgerId));
        append(account, seq, journalKey, operation, receipt, new TradeInventory(gear, supplies, inventory.issuedRoster(),
                inventory.observedSettlements()));
        return new StoredResponse(200, ContentJson.write(receipt));
    }

    private static long slots(Map<String, TradeInventory.Item> gear, Map<String, Integer> supplies) {
        return gear.values().stream().filter(item -> item.equippedMember() == null).count()
                + supplies.entrySet().stream().mapToLong(row -> row.getKey().startsWith("canto1:forge_")
                        ? (row.getValue().longValue() + 19) / 20 : 1).sum();
    }

    private static void takeSupply(Map<String, Integer> supplies, String code, int count) {
        String id = "canto1:forge_" + code.toLowerCase(Locale.ROOT);
        int remainder = supplies.getOrDefault(id, 0) - count;
        if (remainder < 0) throw rejected("forge_insufficient_materials");
        if (remainder == 0) supplies.remove(id); else supplies.put(id, remainder);
    }

    /** Snapshot all mutable recipe inputs so an ongoing raid survives catalogue changes. */
    public Map<String,Object> bossPrize(String code, long rollSeed) {
        var row = recipe(code);
        return Map.of("template",row.get("id"), "name_en",row.get("name_en"), "name_vi",row.get("name_vi"),
                "role",((List<?>)row.get("classes")).getFirst(), "wear",newWear(row,code).snapshot(), "seed",rollSeed);
    }

    private static ForgeWear newWear(Map<?, ?> recipe, String code) {
        var profile = (Map<?, ?>) recipe.get("maintenance");
        int durability = ((Number) profile.get("durability")).intValue();
        int patches = ((Number) profile.get("patches")).intValue();
        int overhauls = profile.get("overhauls") instanceof Number number ? number.intValue() : -1;
        return new ForgeWear(code, durability, durability, patches, patches, overhauls, (String) profile.get("kit"));
    }

    private static GearKind kind(String code) {
        if (code.startsWith("V")) return GearKind.WEAPON;
        return List.of("T01", "T03", "T05", "T06").contains(code) ? GearKind.ARMOR : GearKind.TRINKET;
    }

    private static ApiException rejected(String code) {
        return new ApiException(HttpStatus.CONFLICT, code, "The requested forge action could not be applied.");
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
                    UNION ALL
                    SELECT change->>'id', change->>'source', 0, (change->>'delta')::bigint
                    FROM forge_inventory_events
                    CROSS JOIN LATERAL jsonb_array_elements(receipt->'materials') change
                    WHERE account_id = :account AND operation <> 'craft'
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

    java.util.Set<String> unlocked(long account) {
        var result = new java.util.HashSet<>(List.of("basic"));
        if (!isSmith(account)) return result;
        result.add("smith");
        var routeGates = Map.of("canto1:root_mother", "ossuary", "canto1:moonwatch_beast", "moonwatch",
                "canto1:tide_eye_matriarch", "riptide", "canto1:tidewarden", "tidewarden");
        jdbc.sql("""
                WITH solo AS (
                    SELECT COALESCE(command->'request', command) AS action
                    FROM command_log WHERE resource_type = 'expedition' AND resource_id = :player
                ), routes AS (
                    SELECT action->>'session_id' AS session_id, action->'command'->>'scenario_id' AS scenario,
                        action->'command'->>'tier' AS tier
                    FROM solo WHERE action->'command'->>'type' = 'start_run'
                    UNION ALL
                    SELECT pinned_inputs->>'session_id', pinned_inputs->>'scenario', pinned_inputs->>'difficulty'
                    FROM coop_expeditions WHERE EXISTS (
                        SELECT 1 FROM coop_expedition_members WHERE expedition_id = coop_expeditions.id AND account_id = :account)
                )
                SELECT DISTINCT scenario, tier FROM routes
                JOIN settlements ON expedition_id = session_id AND account_id = :account AND ending = 'full_extraction'
                """).param("player", Long.toString(account)).param("account", account)
                .query((row, number) -> {
                    String gate = routeGates.get(row.getString("scenario"));
                    if (gate != null) {
                        result.add(gate);
                        if ("hard".equals(row.getString("tier")) || "hell".equals(row.getString("tier"))) result.add("azure");
                    }
                    return gate;
                }).list();
        return result;
    }

    private String availability(Map<?, ?> recipe, java.util.Set<String> gates) {
        if ((long) recipe.get("wave") > wave) return "forge_in_preparation";
        String gate = (String) recipe.get("unlock");
        return gates.contains(gate) ? "available" : gate.equals("smith") ? "forge_smith_required" : "forge_milestone_required";
    }

    private record Lot(String id, String source, int life, long quantity) {}
    private record Prior(String code, int batch, String receipt) {}
}
