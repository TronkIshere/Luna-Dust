package lunadust.server.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * E-16 prototype (#95): Canto pack versioning and save migration on real prototype gear IDs and real PostgreSQL.
 * Pack v1 is the 12 gear items of content/core/characters.json under the {@code core:} namespace. Pack v2 deprecates
 * {@code core:barber_saw} (replacement {@code core:barber_bonesaw}) and changes {@code core:knight_sword} damage.
 * Saves written before packs existed hold bare IDs. Run with {@code -De16.ignorePin=true} for the deliberate failure.
 */
@SpringBootTest
@Import(TestDatabase.class)
class E16PackMigrationTest {

    record Item(Object stats, boolean deprecated, String replacement) {}
    record Pack(int version, Map<String, Item> items) {}

    static final int SAVES = 1_000;

    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;
    Pack v1;
    Pack v2;

    @BeforeEach
    void packsAndTables() throws Exception {
        String characters = Files.readString(Path.of("../../content/core/characters.json"));
        Map<String, Item> items = new LinkedHashMap<>();
        for (Map<String, Object> gear : JsonPath.<List<Map<String, Object>>>read(characters, "$.gear")) {
            items.put("core:" + gear.get("id"), new Item(gear.get("damage") != null ? gear.get("damage") : gear, false, null));
        }
        v1 = new Pack(1, Map.copyOf(items));
        items.put("core:barber_saw", new Item(items.get("core:barber_saw").stats(), true, "core:barber_bonesaw"));
        items.put("core:barber_bonesaw", new Item(List.of(5, 9), false, null));
        items.put("core:knight_sword", new Item(List.of(7, 12), false, null));
        v2 = new Pack(2, Map.copyOf(items));

        jdbc.sql("DROP TABLE IF EXISTS e16_saves, e16_expeditions").update();
        jdbc.sql("CREATE TABLE e16_saves (character_id text PRIMARY KEY, content_version int NOT NULL, inventory text[] NOT NULL)").update();
        jdbc.sql("CREATE TABLE e16_expeditions (id text PRIMARY KEY, content_version int NOT NULL, active boolean NOT NULL, party text[] NOT NULL)").update();
    }

    /** Deprecation rule (D-31): a successor never deletes an ID and keeps a deprecated item's data resolvable. */
    static List<String> successorViolations(Pack older, Pack newer) {
        List<String> violations = new ArrayList<>();
        older.items().forEach((id, item) -> {
            Item next = newer.items().get(id);
            if (next == null) {
                violations.add(id + " deleted");
            } else if (next.deprecated() && !newer.items().containsKey(next.replacement())) {
                violations.add(id + " deprecated without a replacement in the pack");
            }
        });
        return violations;
    }

    /** Migrates every save below the target version, except characters in an active expedition (pinned). */
    int migrate(Pack target) {
        return tx.execute(s -> {
            List<String> pinned = jdbc.sql("SELECT unnest(party) FROM e16_expeditions WHERE active").query(String.class).list();
            record Save(String id, String[] inventory) {}
            List<Save> saves = jdbc.sql("SELECT character_id, inventory FROM e16_saves WHERE content_version < ? ORDER BY character_id FOR UPDATE")
                    .param(target.version()).query((rs, n) -> new Save(rs.getString(1), (String[]) rs.getArray(2).getArray())).list();
            int migrated = 0;
            for (Save save : saves) {
                if (pinned.contains(save.id())) {
                    continue;
                }
                String[] inventory = new String[save.inventory().length];
                for (int i = 0; i < inventory.length; i++) {
                    String id = save.inventory()[i].contains(":") ? save.inventory()[i] : "core:" + save.inventory()[i];
                    if (!target.items().containsKey(id)) {
                        throw new IllegalStateException("save " + save.id() + " holds unknown ID " + id);
                    }
                    inventory[i] = id;  // deprecated items stay: owned items are never removed
                }
                jdbc.sql("UPDATE e16_saves SET inventory = ?, content_version = ? WHERE character_id = ?")
                        .params(inventory, target.version(), save.id()).update();
                migrated++;
            }
            return migrated;
        });
    }

    /** Resolves an item for an expedition against the pack version pinned at Embark. */
    Object resolve(String expeditionId, String itemId, Pack active) {
        int pinned = jdbc.sql("SELECT content_version FROM e16_expeditions WHERE id = ?").param(expeditionId).query(Integer.class).single();
        Pack pack = Boolean.getBoolean("e16.ignorePin") ? active : (pinned == v1.version() ? v1 : v2);
        return pack.items().get(itemId).stats();
    }

    private void seedSaves() {
        List<String> bare = v1.items().keySet().stream().map(id -> id.substring("core:".length())).sorted().toList();
        Random random = new Random(16);
        for (int i = 0; i < SAVES; i++) {
            String[] inventory = random.ints(3, 0, bare.size()).mapToObj(bare::get).toArray(String[]::new);
            jdbc.sql("INSERT INTO e16_saves VALUES (?, 0, ?)").params("char_" + i, inventory).update();
        }
        jdbc.sql("INSERT INTO e16_saves VALUES ('knight_1', 0, ?)").param(new String[] {"knight_sword", "barber_saw"}).update();
    }

    private Map<String, String> snapshot() {
        Map<String, String> rows = new LinkedHashMap<>();
        jdbc.sql("SELECT character_id, content_version || ':' || array_to_string(inventory, ',') FROM e16_saves ORDER BY character_id")
                .query((rs, n) -> rows.put(rs.getString(1), rs.getString(2))).list();
        return rows;
    }

    @Test
    void v2IsAValidSuccessorAndADeletionIsCaught() {
        assertEquals(12, v1.items().size(), "all prototype gear IDs are in pack v1");
        assertEquals(List.of(), successorViolations(v1, v2));
        Map<String, Item> dropped = new LinkedHashMap<>(v2.items());
        dropped.remove("core:river_glass");
        assertEquals(List.of("core:river_glass deleted"), successorViolations(v1, new Pack(3, dropped)));
    }

    @Test
    void anOldSaveLoadsAfterTheBumpAndKeepsItsDeprecatedItem() {
        seedSaves();
        long start = System.nanoTime();
        assertEquals(SAVES + 1, migrate(v2));
        long millis = (System.nanoTime() - start) / 1_000_000;
        assertEquals("2:core:knight_sword,core:barber_saw", snapshot().get("knight_1"));
        assertTrue(v2.items().get("core:barber_saw").deprecated());
        long deprecatedKept = jdbc.sql("SELECT count(*) FROM e16_saves WHERE 'core:barber_saw' = ANY(inventory)").query(Long.class).single();
        long unresolved = jdbc.sql("SELECT count(*) FROM e16_saves, unnest(inventory) AS id WHERE id NOT LIKE 'core:%'").query(Long.class).single();
        assertEquals(0, unresolved);
        System.out.printf("E16 RESULT migrated=%d saves in %d ms, saves keeping deprecated core:barber_saw=%d, bare IDs left=%d%n",
                SAVES + 1, millis, deprecatedKept, unresolved);
    }

    @Test
    void theMigrationIsIdempotent() {
        seedSaves();
        migrate(v2);
        Map<String, String> once = snapshot();
        assertEquals(0, migrate(v2), "a second run migrates nothing");
        assertEquals(once, snapshot(), "a second run changes nothing");
        System.out.printf("E16 RESULT second run migrated=0, %d rows identical%n", once.size());
    }

    @Test
    void anActiveExpeditionStaysPinnedToItsContentVersion() {
        seedSaves();
        jdbc.sql("INSERT INTO e16_expeditions VALUES ('exp_1', 1, true, ?)").param(new String[] {"knight_1"}).update();
        migrate(v2);  // v2 is now the active pack
        assertEquals(List.of(6, 11), resolve("exp_1", "core:knight_sword", v2),
                "pinned expedition must resolve core:knight_sword with its v1 damage");
        assertEquals("0:knight_sword,barber_saw", snapshot().get("knight_1"), "a pinned character's save is not migrated mid-expedition");

        jdbc.sql("UPDATE e16_expeditions SET active = false WHERE id = 'exp_1'").update();
        assertEquals(1, migrate(v2), "after the expedition ends, the character migrates");
        assertEquals("2:core:knight_sword,core:barber_saw", snapshot().get("knight_1"));
        System.out.println("E16 RESULT pinned expedition resolved core:knight_sword=[6, 11] while pack v2 was active");
    }
}
