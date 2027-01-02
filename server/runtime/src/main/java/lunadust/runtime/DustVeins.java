package lunadust.runtime;

import lunadust.rules.DungeonGenerator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A dungeon's finite supply. Co-op explorers share the same strike counts. */
final class DustVeins {
    static final int STRIKES = 8;
    static final int YIELD = 2;
    static final int MAX_DUST = 110;
    static final String PREFIX = "luna_dust_vein_";

    record Hit(String id, int strikes) {}

    private final Map<String, List<String>> sites = new HashMap<>();
    private final Map<String, Integer> progress = new HashMap<>();
    final int budget;

    DustVeins(DungeonGenerator.Layout layout, String tier) {
        budget = switch (tier) {
            case "easy" -> 10;
            case "medium" -> 30;
            case "hard" -> 60;
            case "hell" -> MAX_DUST;
            default -> throw new IllegalArgumentException("Unknown tier " + tier);
        };
        var rooms = layout.rooms().values().stream().filter(room -> room.kind() == DungeonGenerator.Kind.PASSAGE)
                .sorted(Comparator.comparing((DungeonGenerator.Room room) -> !room.template().equals("canto1:ossuary.p3"))
                        .thenComparing(DungeonGenerator.Room::id)).toList();
        for (int i = 0; i < budget / YIELD; i++) {
            String room = rooms.isEmpty() ? layout.objective() : rooms.get(i % rooms.size()).id();
            sites.computeIfAbsent(room, ignored -> new ArrayList<>()).add(PREFIX + (i + 1));
        }
    }

    static boolean isVein(Object id) {
        return id instanceof String name && name.startsWith(PREFIX);
    }

    Hit strike(String room, Object target) {
        if (!sites.getOrDefault(room, List.of()).contains(target)) return null;
        String id = (String) target;
        int current = progress.getOrDefault(id, 0);
        return current == STRIKES ? null : new Hit(id, current + 1);
    }

    int accept(Hit hit) {
        if (hit.strikes() > STRIKES || progress.getOrDefault(hit.id(), 0) + 1 != hit.strikes())
            throw new IllegalStateException("Duplicate or out-of-order Dust strike");
        progress.put(hit.id(), hit.strikes());
        return hit.strikes() == STRIKES ? YIELD : 0;
    }

    List<Map<String, Object>> view(String room, Hit pending) {
        return sites.getOrDefault(room, List.of()).stream().map(id -> Map.<String, Object>of("id", id,
                "strikes", pending != null && id.equals(pending.id()) ? pending.strikes() : progress.getOrDefault(id, 0))).toList();
    }
}
