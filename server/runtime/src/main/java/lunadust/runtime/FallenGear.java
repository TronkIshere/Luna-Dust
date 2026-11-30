package lunadust.runtime;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lunadust.rules.DungeonGenerator;
import lunadust.rules.ExpeditionConsequences;

/** D-39 custody details kept outside the strict solo v2 wire envelope. */
public final class FallenGear {
    private FallenGear() {}

    public record Item(String id, String template, ExpeditionConsequences.GearKind kind, String member, String room, ForgeWear wear) {
        public Item(String id, String template, ExpeditionConsequences.GearKind kind, String member, String room) {
            this(id, template, kind, member, room, null);
        }
    }

    public record Origin(int seed, String scenario, String difficulty, Map<String, Object> modifier,
                         Map<String, Object> layout, List<Item> items) {}

    public record Transfer(long owner, long recipient, Item item, Origin origin) {
        String packId() { return inventoryId(owner, item.id()); }
    }

    public static String inventoryId(long owner, String id) {
        return id.startsWith("account:") ? id : "account:" + owner + ":" + id;
    }

    static Origin origin(ExpeditionSessions.Run run, String scenario, List<Item> items) {
        var rooms = new TreeMap<String, Object>();
        var discovered = run.snapshot.exploration().discoveredHidden();
        run.layout.rooms().forEach((id, room) -> {
            if (room.kind() == DungeonGenerator.Kind.HIDDEN && !discovered.contains(id)) return;
            var exits = new TreeMap<String, String>();
            room.exits().forEach((direction, destination) -> {
                if (run.layout.rooms().get(destination).kind() != DungeonGenerator.Kind.HIDDEN || discovered.contains(destination)) {
                    exits.put(direction.name().toLowerCase(java.util.Locale.ROOT), destination);
                }
            });
            rooms.put(id, Map.of("x", room.cell().x(), "y", room.cell().y(), "exits", exits, "template", room.template()));
        });
        var records = items.stream().map(item -> {
            String id = inventoryId(run.gearAccount, item.id());
            var wear = item.wear();
            if (wear == null && run.snapshot.settlement() != null
                    && run.snapshot.settlement().get("gear_wear") instanceof Map<?, ?> rows) wear = ForgeWear.read(rows.get(id));
            return new Item(item.id(), item.template(), item.kind(), item.member(), item.room(), wear);
        }).toList();
        return new Origin(run.snapshot.exploration().seed(), scenario, run.tier.id(), run.modifier.snapshot(),
                Map.of("entry", run.layout.entry(), "rooms", rooms), records);
    }

    static List<Item> unclaimed(ExpeditionSessions.Snapshot snapshot) {
        if (snapshot.settlement() == null) return List.of();
        var consequences = snapshot.consequences();
        return ((List<?>) snapshot.settlement().get("burns")).stream().map(Map.class::cast)
                .filter(row -> "fallen".equals(row.get("source")) && !consequences.recovered().containsKey(row.get("item_id")))
                .map(row -> {
                    String member = (String) row.get("member_id");
                    String id = (String) row.get("item_id");
                    var gear = consequences.party().stream().filter(candidate -> candidate.id().equals(member))
                            .flatMap(candidate -> candidate.loadout().stream()).filter(candidate -> candidate.id().equals(id))
                            .findFirst().orElseThrow();
                    return new Item(id, gear.templateId(), gear.kind(), member, consequences.deaths().get(member).memorial().roomId());
                }).toList();
    }

    static Set<String> deferredIds(ExpeditionSessions.Snapshot snapshot) {
        return unclaimed(snapshot).stream().map(Item::id).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    static Map<String, Object> deferredReceipt(Map<String, Object> receipt, Set<String> deferred) {
        if (deferred.isEmpty()) return receipt;
        var burns = (List<?>) receipt.get("burns");
        var retained = burns.stream().map(Map.class::cast).filter(row -> !"fallen".equals(row.get("source"))
                || !deferred.contains(row.get("item_id"))).toList();
        var publicReceipt = new HashMap<>(receipt);
        publicReceipt.put("burns", retained);
        return Map.copyOf(publicReceipt);
    }

    static void removeCargoFromOrdinaryLoot(Map<String, Object> receipt, Set<String> cargo) {
        if (cargo.isEmpty()) return;
        for (String key : List.of("secured_loot", "forfeited_loot")) {
            receipt.put(key, ((List<?>) receipt.get(key)).stream().filter(id -> !cargo.contains(id)).toList());
        }
        receipt.put("returned_pack", ((List<?>) receipt.get("returned_pack")).stream().map(Map.class::cast)
                .filter(row -> !cargo.contains(row.get("id"))).toList());
    }
}
