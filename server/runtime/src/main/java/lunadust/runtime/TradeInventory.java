package lunadust.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lunadust.rules.ExpeditionConsequences.GearKind;

/** Version-independent company inventory in the server-owned trade journal. */
public record TradeInventory(Map<String, Item> gear, Map<String, Integer> supplies, Set<String> issuedRoster,
                             int observedSettlements) {
    public record Item(String template, GearKind kind, String equippedMember, boolean bound, String lockedBy, ForgeWear wear) {
        public Item(String template, GearKind kind, String equippedMember, boolean bound, String lockedBy) {
            this(template, kind, equippedMember, bound, lockedBy, null);
        }

        public Item equipped(String member) { return new Item(template, kind, member, bound, lockedBy, wear); }
        public Item withWear(ForgeWear condition) { return new Item(template, kind, equippedMember, bound, lockedBy, condition); }
        public ForgeWear condition() { return wear == null ? ForgeWear.starter(template) : wear; }
        public Item(String template, GearKind kind, String equippedMember, boolean bound) {
            this(template, kind, equippedMember, bound, null);
        }

        public Item {
            Objects.requireNonNull(template);
            Objects.requireNonNull(kind);
            if (lockedBy != null && (lockedBy.isBlank() || lockedBy.length() > 128)) {
                throw new IllegalArgumentException("Invalid item lock transaction");
            }
        }
    }

    public TradeInventory {
        gear = Map.copyOf(gear);
        supplies = Map.copyOf(supplies);
        issuedRoster = Set.copyOf(issuedRoster);
        if (observedSettlements < 0 || supplies.values().stream().anyMatch(count -> count <= 0)) {
            throw new IllegalArgumentException("Invalid inventory stock or settlement marker");
        }
    }

    public Map<String, Object> snapshot() {
        var encodedGear = new LinkedHashMap<String, Object>();
        gear.forEach((id, item) -> {
            var row = new LinkedHashMap<String, Object>(Map.of("template", item.template(), "kind", item.kind().name(),
                    "equipped_member", Objects.toString(item.equippedMember(), ""), "bound", item.bound()));
            if (item.lockedBy() != null) row.put("locked_by", item.lockedBy());
            if (item.wear() != null) row.put("wear", item.wear().snapshot());
            encodedGear.put(id, row);
        });
        return Map.of("gear", encodedGear, "supplies", supplies, "issued_roster", issuedRoster.stream().sorted().toList(),
                "settlements", observedSettlements);
    }

    public static TradeInventory read(Object input) {
        if (!(input instanceof Map<?, ?> object) || !(object.get("gear") instanceof Map<?, ?> items)
                || !(object.get("supplies") instanceof Map<?, ?> stacks)) {
            throw new IllegalArgumentException("Invalid company inventory journal payload");
        }
        var gear = new LinkedHashMap<String, Item>();
        var supplies = new LinkedHashMap<String, Integer>();
        items.forEach((id, value) -> {
            Map<?, ?> row = (Map<?, ?>) value;
            String equipped = (String) row.get("equipped_member");
            gear.put((String) id, new Item((String) row.get("template"), GearKind.valueOf((String) row.get("kind")),
                    equipped.isEmpty() ? null : equipped, (boolean) row.get("bound"), (String) row.get("locked_by"), ForgeWear.read(row.get("wear"))));
        });
        stacks.forEach((id, count) -> supplies.put((String) id, Math.toIntExact(((Number) count).longValue())));
        var issued = ((java.util.List<?>) object.get("issued_roster")).stream().map(String.class::cast).toList();
        int settlements = Math.toIntExact(((Number) object.get("settlements")).longValue());
        return new TradeInventory(gear, supplies, Set.copyOf(issued), settlements);
    }
}
