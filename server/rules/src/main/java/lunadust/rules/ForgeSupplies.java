package lunadust.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Field items shared by the solo and co-op authorities. */
public final class ForgeSupplies {
    public static final String RAW = "canto1:mineral_moondew_stone";
    public static final String MOON_TONIC = "canto1:forge_d09";
    public static final String CLOT_TONIC = "canto1:forge_d10";
    public static final String SHIM = "canto1:forge_d03";
    public static final String WHETSTONE = "canto1:forge_d04";
    public static final String TONGS = "canto1:forge_d08";
    public static final String SPLINT = "canto1:forge_d05";
    public static final String TINDER = "canto1:forge_d01";
    public static final String WICK = "canto1:forge_d07";
    public static final List<String> COMBAT = List.of(RAW, MOON_TONIC, CLOT_TONIC);

    private ForgeSupplies() {}

    public static boolean carryable(String id) {
        return id != null && (List.of("ration", "bandage", "lantern_oil", "key", "tool").contains(id)
                || id.matches("canto1:forge_(d(0[1-9]|10)|s0[1-5])"));
    }

    public static boolean field(String id) {
        return COMBAT.contains(id) || SPLINT.equals(id) || TINDER.equals(id) || WICK.equals(id) || SHIM.equals(id) || WHETSTONE.equals(id);
    }

    public static String equivalent(String id) {
        return switch (id) {
            case "canto1:forge_d02" -> "tool";
            case "canto1:forge_d06" -> "key";
            default -> id;
        };
    }

    public static int count(List<Exploration.PackItem> pack, String id) {
        return pack.stream().filter(item -> matches(item, id)).mapToInt(Exploration.PackItem::quantity).sum();
    }

    public static List<Exploration.PackItem> spend(List<Exploration.PackItem> pack, Map<String, Integer> used) {
        var remaining = new java.util.HashMap<>(used);
        var result = new ArrayList<Exploration.PackItem>();
        for (var item : pack) {
            int take = matches(item, item.id()) ? Math.min(item.quantity(), remaining.getOrDefault(item.id(), 0)) : 0;
            if (take > 0) remaining.merge(item.id(), -take, Integer::sum);
            if (take < item.quantity()) result.add(new Exploration.PackItem(item.id(), item.kind(), item.quantity() - take));
        }
        if (remaining.values().stream().anyMatch(quantity -> quantity != 0)) throw new IllegalStateException("Field use exceeds pack stock");
        return List.copyOf(result);
    }

    private static boolean matches(Exploration.PackItem item, String id) {
        return id.equals(item.id()) && item.kind() == (RAW.equals(id)
                ? Exploration.ItemKind.MINERAL : Exploration.ItemKind.SUPPLY);
    }
}
