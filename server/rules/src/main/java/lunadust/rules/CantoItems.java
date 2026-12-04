package lunadust.rules;

import lunadust.content.ContentJson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import lunadust.content.ContentText;

/**
 * Canto I item definitions ({@code content/cantos/canto_01/items.json}, format {@code canto1-items-v1}, #289).
 * Gear keeps the prototype gear fields of {@code p3-characters-v1} (classes, damage, stat modifiers); every item adds
 * rarity, EN/VI name and lore string IDs, an optional lore variant keyed by a world flag, and a trade flag.
 * Class references are pack IDs owned by the class content (#105) and are checked there, not here.
 */
public final class CantoItems {
    public static final String FORMAT = "canto1-items-v1";
    public enum Slot { WEAPON, ARMOUR, TRINKET, CONSUMABLE, STORY, MATERIAL }
    public enum Rarity { COMMON, UNCOMMON, RARE, STORY }

    public record LoreVariant(String flag, String lore) {}
    /** A consumable's effect: flat heal, light gained, stress change, statuses cleared, usable in combat. */
    public record Use(int heal, int light, int stress, List<RankedBattle.Status> clears, boolean inCombat) {}
    public record Item(String id, Slot slot, Rarity rarity, boolean tradeable, String name, String lore,
                       LoreVariant loreVariant, List<String> classes, int minDamage, int maxDamage,
                       CharacterRules.Modifiers modifiers, Use use, List<String> replaces) {}

    private static final Pattern PACK_ID = Pattern.compile("canto1:[a-z][a-z0-9_]*");
    private static final Pattern BARE_ID = Pattern.compile("[a-z][a-z0-9_]*");
    private static final Pattern REF = Pattern.compile("[a-z][a-z0-9_]*:[a-z][a-z0-9_]*");

    private final Map<String, Item> items;
    private final Map<String, String> replacements;

    CantoItems(String document) {
        var root = object(ContentJson.read(document), "item content");
        fields(root, Set.of("format", "items"), Set.of());
        if (!FORMAT.equals(root.get("format"))) throw new IllegalArgumentException("Unknown item format " + root.get("format"));
        var table = new LinkedHashMap<String, Item>();
        var replaced = new LinkedHashMap<String, String>();
        for (Object raw : array(root.get("items"), "items")) {
            Item item = item(object(raw, "item"));
            if (table.putIfAbsent(item.id(), item) != null) throw new IllegalArgumentException("Duplicate item " + item.id());
            for (String old : item.replaces()) {
                if (replaced.putIfAbsent(old, item.id()) != null) throw new IllegalArgumentException("Legacy ID replaced twice: " + old);
            }
        }
        items = Collections.unmodifiableMap(table);
        replacements = Collections.unmodifiableMap(replaced);
    }

    public static CantoItems load(Path path) throws IOException { return new CantoItems(ContentText.read(path)); }

    public Map<String, Item> items() { return items; }

    /** Whether the item may be traded between players (#308). Unknown IDs are refused, never assumed tradeable. */
    public boolean tradeable(String id) { return require(id).tradeable(); }

    /** The lore string ID to show: the variant once its world flag is set, otherwise the base lore. */
    public String loreId(String id, Set<String> worldFlags) {
        Item item = require(id);
        return item.loreVariant() != null && worldFlags.contains(item.loreVariant().flag()) ? item.loreVariant().lore() : item.lore();
    }

    /**
     * Migrates the item IDs of a save to this pack. Pack IDs stay as they are (a deprecated ID stays defined, so owned
     * items are never removed). A bare prototype gear ID from before packs maps to the canto1 item that replaces it, or
     * to {@code core:<id>} (the core pack keeps it). Other namespaced IDs pass through. Idempotent.
     */
    public List<String> migrate(List<String> saved) {
        var result = new ArrayList<String>(saved.size());
        for (String id : saved) {
            if (id.startsWith("canto1:")) result.add(require(id).id());
            else if (BARE_ID.matcher(id).matches()) result.add(replacements.getOrDefault(id, "core:" + id));
            else if (REF.matcher(id).matches()) result.add(id);
            else throw new IllegalArgumentException("Invalid saved item ID " + id);
        }
        return List.copyOf(result);
    }

    private Item require(String id) {
        Item item = items.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown item " + id);
        return item;
    }

    private static Item item(Map<?, ?> value) {
        String id = matching(value.get("id"), PACK_ID, "item ID");
        Slot slot = token(Slot.class, value.get("slot"));
        boolean gear = slot == Slot.WEAPON || slot == Slot.ARMOUR || slot == Slot.TRINKET;
        var optional = new HashSet<>(Set.of("lore_variant", "replaces"));
        if (gear) optional.addAll(CharacterRules.withModifiers(Set.of("damage")));
        if (slot == Slot.CONSUMABLE) optional.add("use");
        var required = new HashSet<>(Set.of("id", "slot", "rarity", "tradeable", "name", "lore"));
        if (gear) required.add("classes");
        fields(value, required, optional);
        if ((slot == Slot.WEAPON) != value.containsKey("damage")) throw new IllegalArgumentException("Only weapons have damage: " + id);
        if ((slot == Slot.CONSUMABLE) != value.containsKey("use")) throw new IllegalArgumentException("Only consumables have a use: " + id);

        Rarity rarity = token(Rarity.class, value.get("rarity"));
        if (!(value.get("tradeable") instanceof Boolean tradeable)) throw new IllegalArgumentException("tradeable must be true or false: " + id);
        if (tradeable && (!gear || rarity == Rarity.STORY)) throw new IllegalArgumentException("Only non-story gear can be tradeable: " + id);

        String strings = "canto1:item." + id.substring("canto1:".length()) + ".";
        String name = text(value.get("name"), strings + "name");
        String lore = text(value.get("lore"), strings + "lore");
        LoreVariant variant = null;
        if (value.containsKey("lore_variant")) {
            var raw = object(value.get("lore_variant"), "lore_variant");
            fields(raw, Set.of("flag", "lore"), Set.of());
            String line = matching(raw.get("lore"), Pattern.compile(Pattern.quote(strings) + "lore_[a-z0-9_]+"), "variant lore ID");
            variant = new LoreVariant(matching(raw.get("flag"), REF, "world flag"), line);
        }

        var classes = gear ? ids(value.get("classes"), REF, "class") : List.<String>of();
        var damage = slot == Slot.WEAPON ? ints(value.get("damage"), 2, 1, 1000) : List.of(0, 0);
        if (damage.getFirst() > damage.getLast()) throw new IllegalArgumentException("Weapon damage range reversed: " + id);
        Use use = slot == Slot.CONSUMABLE ? use(object(value.get("use"), "use"), id) : null;
        var replaces = value.containsKey("replaces") ? ids(value.get("replaces"), BARE_ID, "legacy") : List.<String>of();
        return new Item(id, slot, rarity, tradeable, name, lore, variant, classes, damage.getFirst(), damage.getLast(),
            gear ? CharacterRules.modifiers(value) : CharacterRules.Modifiers.ZERO, use, replaces);
    }

    private static Use use(Map<?, ?> value, String id) {
        fields(value, Set.of("in_combat"), Set.of("heal", "light", "stress", "clears"));
        if (!(value.get("in_combat") instanceof Boolean inCombat)) throw new IllegalArgumentException("in_combat must be true or false: " + id);
        var clears = value.containsKey("clears")
            ? array(value.get("clears"), "clears").stream().map(raw -> token(RankedBattle.Status.class, raw)).toList() : List.<RankedBattle.Status>of();
        if (new HashSet<>(clears).size() != clears.size()) throw new IllegalArgumentException("Duplicate cleared status: " + id);
        var use = new Use(optional(value, "heal", 0, 100), optional(value, "light", 0, 100), optional(value, "stress", -100, 100), clears, inCombat);
        if (use.heal() == 0 && use.light() == 0 && use.stress() == 0 && clears.isEmpty()) throw new IllegalArgumentException("A consumable needs an effect: " + id);
        return use;
    }

    private static String text(Object raw, String expected) {
        if (!expected.equals(raw)) throw new IllegalArgumentException("Expected string ID " + expected + ", got " + raw);
        return expected;
    }

    private static String matching(Object raw, Pattern pattern, String field) {
        if (raw instanceof String text && pattern.matcher(text).matches()) return text;
        throw new IllegalArgumentException("Invalid " + field + ": " + raw);
    }

    private static List<String> ids(Object raw, Pattern pattern, String field) {
        var list = array(raw, field).stream().map(value -> matching(value, pattern, field + " ID")).toList();
        if (new HashSet<>(list).size() != list.size()) throw new IllegalArgumentException("Duplicate " + field + " ID");
        return list;
    }

    private static List<Integer> ints(Object raw, int size, int low, int high) {
        var list = array(raw, "integer vector");
        if (list.size() != size) throw new IllegalArgumentException("Expected " + size + " integers");
        return list.stream().map(value -> integer(value, low, high)).toList();
    }

    private static int optional(Map<?, ?> value, String key, int low, int high) {
        return value.containsKey(key) ? integer(value.get(key), low, high) : 0;
    }

    private static int integer(Object raw, int low, int high) {
        if (raw instanceof Long value && value >= low && value <= high) return value.intValue();
        throw new IllegalArgumentException("Expected an integer between " + low + " and " + high);
    }

    private static <T extends Enum<T>> T token(Class<T> type, Object raw) {
        if (raw instanceof String text && BARE_ID.matcher(text).matches()) return Enum.valueOf(type, text.toUpperCase(Locale.ROOT));
        throw new IllegalArgumentException("Invalid " + type.getSimpleName() + ": " + raw);
    }

    private static Map<?, ?> object(Object raw, String field) {
        if (raw instanceof Map<?, ?> map) return map;
        throw new IllegalArgumentException("Expected object for " + field);
    }

    private static List<?> array(Object raw, String field) {
        if (raw instanceof List<?> list) return list;
        throw new IllegalArgumentException("Expected array for " + field);
    }

    private static void fields(Map<?, ?> data, Set<String> required, Set<String> optional) {
        if (!data.keySet().containsAll(required) || data.keySet().stream().anyMatch(key -> !required.contains(key) && !optional.contains(key))) {
            throw new IllegalArgumentException("Missing or unexpected item fields in " + data.keySet());
        }
    }
}
