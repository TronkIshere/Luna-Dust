package lunadust.runtime;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lunadust.rules.DungeonGenerator;
import lunadust.rules.ExpeditionConsequences;

/** D-39 custody details kept outside the strict solo v2 wire envelope. */
public final class FallenGear {
    private FallenGear() {}

    public record Item(String id, String template, ExpeditionConsequences.GearKind kind, String member, String room) {}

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
        return new Origin(run.snapshot.exploration().seed(), scenario, run.tier.id(), run.modifier.snapshot(),
                Map.of("entry", run.layout.entry(), "rooms", rooms), List.copyOf(items));
    }

    static List<Item> unclaimed(ExpeditionSessions.Run run) {
        if (run.snapshot.settlement() == null) return List.of();
        var consequences = run.snapshot.consequences();
        return ((List<?>) run.snapshot.settlement().get("burns")).stream().map(Map.class::cast)
                .filter(row -> "fallen".equals(row.get("source")))
                .map(row -> {
                    String member = (String) row.get("member_id");
                    String id = (String) row.get("item_id");
                    var gear = consequences.party().stream().filter(candidate -> candidate.id().equals(member))
                            .flatMap(candidate -> candidate.loadout().stream()).filter(candidate -> candidate.id().equals(id))
                            .findFirst().orElseThrow();
                    return new Item(id, gear.templateId(), gear.kind(), member, consequences.deaths().get(member).memorial().roomId());
                }).toList();
    }

    static Map<String, Object> deferredReceipt(Map<String, Object> receipt) {
        var burns = (List<?>) receipt.get("burns");
        var retained = burns.stream().filter(row -> !"fallen".equals(((Map<?, ?>) row).get("source"))).toList();
        if (burns.size() == retained.size()) return receipt;
        var publicReceipt = new HashMap<>(receipt);
        publicReceipt.put("burns", retained);
        return Map.copyOf(publicReceipt);
    }
}
