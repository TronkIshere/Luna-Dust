package lunadust.rules;

import lunadust.content.ContentJson;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static lunadust.rules.CantoItems.*;

/** #289: Canto I items, EN/VI lore, the world-flag lore variant, trade flags, art roster parity and save migration. */
public final class CantoItemsTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Path pack = root.resolve("content/cantos/canto_01/items.json");
        var items = CantoItems.load(pack);
        String document = Files.readString(pack).replace("\r\n", "\n");  // a Windows checkout may have CRLF

        // 24 first-stage items (spec §6, the 20–25 AC) plus the Awakened's two prologue pieces (ITM_001, ITM_002).
        var prologue = items.items().values().stream().filter(item -> item.classes().contains("canto1:awakened")).map(Item::id).collect(Collectors.toSet());
        int firstStage = items.items().size() - prologue.size();
        require(prologue.equals(Set.of("canto1:rusted_sword", "canto1:holed_plate")), "Prologue gear is ITM_001 and ITM_002: " + prologue);
        require(firstStage == 24 && firstStage >= 20 && firstStage <= 25, "First-stage item count " + firstStage);
        var perSlot = new TreeMap<Slot, Long>(items.items().values().stream().collect(Collectors.groupingBy(Item::slot, Collectors.counting())));
        require(perSlot.equals(new TreeMap<>(Map.of(Slot.WEAPON, 6L, Slot.ARMOUR, 4L, Slot.TRINKET, 4L, Slot.CONSUMABLE, 5L,
            Slot.STORY, 5L, Slot.MATERIAL, 2L))), "Items per slot " + perSlot);

        // Every name, lore and variant line exists, non-empty, in EN and VI.
        var en = strings(root, "en");
        var vi = strings(root, "vi");
        int lines = 0;
        for (Item item : items.items().values()) {
            var ids = new java.util.ArrayList<>(List.of(item.name(), item.lore()));
            if (item.loreVariant() != null) ids.add(item.loreVariant().lore());
            for (String id : ids) {
                require(!en.getOrDefault(id, "").isBlank() && !vi.getOrDefault(id, "").isBlank(), "EN and VI text for " + id);
                lines++;
            }
        }

        // Spec-first reconciliation (D-51): the pack and the art mapping list the same IDs with the same slots.
        var art = (Map<?, ?>) ((Map<?, ?>) ContentJson.read(Files.readString(root.resolve("game/assets/art/items/item_art.json")))).get("items");
        var artSlots = new TreeMap<String, String>();
        art.forEach((id, row) -> artSlots.put((String) id, (String) ((Map<?, ?>) row).get("slot")));
        var packSlots = new TreeMap<String, String>();
        items.items().values().forEach(item -> packSlots.put(item.id(), item.slot().name().toLowerCase()));
        require(packSlots.equals(artSlots), "Pack and item_art.json differ: " + packSlots + " vs " + artSlots);

        // The armour shard's text changes once its world flag is set (spec §6, Lore XVIII §7).
        var shard = items.items().get("canto1:remembering_armour_shard");
        require(items.loreId(shard.id(), Set.of()).equals("canto1:item.remembering_armour_shard.lore"), "Shard base lore");
        require(items.loreId(shard.id(), Set.of(shard.loreVariant().flag())).equals("canto1:item.remembering_armour_shard.lore_dimmed"), "Shard variant");
        require(items.items().values().stream().filter(item -> item.loreVariant() != null).count() == 1, "Only the shard has a variant");

        // Trade eligibility (#308): an explicit flag on every item; only non-story gear outside the prologue may trade.
        var tradeable = items.items().values().stream().filter(Item::tradeable).map(Item::id).collect(Collectors.toSet());
        require(tradeable.size() == 11 && tradeable.stream().allMatch(id -> items.items().get(id).rarity() != Rarity.STORY
            && !prologue.contains(id)), "Tradeable set " + tradeable);
        require(!items.tradeable("canto1:debt_note") && items.tradeable("canto1:knight_longsword"), "Trade flag readable");
        expectIllegal(() -> items.tradeable("canto1:missing"), "Unknown item");
        expectIllegal(() -> new CantoItems(document.replaceFirst("\"tradeable\": true,", "")), "fields");
        expectIllegal(() -> new CantoItems(document.replace("\"tradeable\": false,\n   \"name\": \"canto1:item.debt_note.name\"",
            "\"tradeable\": true,\n   \"name\": \"canto1:item.debt_note.name\"")), "Only non-story gear");

        // Schema validation: versioned format, the string-ID convention (name and lore follow the item ID), slot vocabulary.
        expectIllegal(() -> new CantoItems(document.replace(FORMAT, "canto1-items-v0")), "Unknown item format");
        expectIllegal(() -> new CantoItems(document.replace("canto1:item.hard_bread.lore", "canto1:item.bread.lore")), "Expected string ID");
        expectIllegal(() -> new CantoItems(document.replace("\"id\": \"canto1:hard_bread\"", "\"id\": \"canto1:murky_water\"")), "Expected string ID");
        expectIllegal(() -> new CantoItems(document.replace("\"slot\": \"story\"", "\"slot\": \"relic\"")), "No enum constant");

        // Old saves migrate (ADR-04 part 2, the E-16 rules): bare prototype gear IDs from before packs map to the canto1
        // item that replaces them or to core:<id>; pack IDs stay; a second run changes nothing.
        var p3 = (Map<?, ?>) ContentJson.read(Files.readString(root.resolve("content/core/characters.json")));
        var oldSave = ((List<?>) p3.get("gear")).stream().map(gear -> (String) ((Map<?, ?>) gear).get("id")).toList();
        var migrated = items.migrate(oldSave);
        require(migrated.size() == 12 && migrated.stream().allMatch(id -> items.items().containsKey(id) || id.startsWith("core:")), "Every p3 gear ID resolves: " + migrated);
        require(migrated.equals(List.of("canto1:knight_longsword", "canto1:temple_plate", "canto1:rogue_paired_knives", "canto1:patched_leathers",
            "canto1:barber_bone_saw", "canto1:patched_leathers", "canto1:dustreader_dust_lens", "canto1:pilgrim_robe",
            "core:measured_edge", "core:reinforced_mail", "core:etched_charm", "core:river_glass")), "Migrated save " + migrated);
        require(items.migrate(migrated).equals(migrated), "Migration is idempotent");
        expectIllegal(() -> items.migrate(List.of("canto1:missing")), "Unknown item");
        expectIllegal(() -> items.migrate(List.of("Knight Sword")), "Invalid saved item ID");
        // A later pack version keeps the old ID defined (deprecate, never delete), so a save from v1 still resolves its lore.
        var v2 = new CantoItems(document.replace("\"items\": [", """
            "items": [
              {"id": "canto1:knight_oathsword", "slot": "weapon", "rarity": "uncommon", "tradeable": true,
               "name": "canto1:item.knight_oathsword.name", "lore": "canto1:item.knight_oathsword.lore",
               "classes": ["canto1:knight"], "damage": [7, 11]},"""));
        require(v2.migrate(migrated).equals(migrated) && v2.loreId("canto1:knight_longsword", Set.of()).equals("canto1:item.knight_longsword.lore"),
            "A v1 save loads on v2 and keeps its items");

        System.out.printf("PASS %d items (%d first-stage + %d prologue), %d EN/VI lore lines, %d tradeable, art roster parity, "
            + "shard variant, %d-item p3 save migrated%n", items.items().size(), firstStage, prologue.size(), lines, tradeable.size(), oldSave.size());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> strings(Path root, String locale) throws Exception {
        var table = (Map<?, ?>) ContentJson.read(Files.readString(root.resolve("game/i18n/canto1." + locale + ".json")));
        return (Map<String, String>) table.get("strings");
    }

    private static void expectIllegal(Runnable operation, String message) {
        try { operation.run(); } catch (IllegalArgumentException expected) {
            require(expected.getMessage() != null && expected.getMessage().contains(message), "Different error: " + expected.getMessage());
            return;
        }
        throw new AssertionError("Expected validation error " + message);
    }

    private static void require(boolean passed, String message) { if (!passed) throw new AssertionError(message); }
}
