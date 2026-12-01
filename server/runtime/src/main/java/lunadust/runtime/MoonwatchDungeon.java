package lunadust.runtime;

import static lunadust.rules.DungeonGenerator.Direction.*;
import static lunadust.rules.DungeonGenerator.Kind.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lunadust.rules.DungeonGenerator.Cell;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Kind;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;
import lunadust.rules.Exploration;

/** Temple v2: the authored main route, five annex rooms and two camps. */
final class MoonwatchDungeon {
    static final int VARIANTS = 24;
    static final String BOSS = "canto1:moonwatch_beast";
    static final Set<String> CAMPS = Set.of("c1", "c2");
    private static final List<String> BRANCH_SOCKETS = List.of("a2", "d3", "g2");
    private static final List<String> BRANCHES = List.of("p1", "p2", "p4");
    private static final Set<String> SIDE_ROOMS = Set.of("p1", "p2", "p3", "p4", "p5");
    private static final List<String> GALLERY_SOCKETS = List.of("a1", "a3", "d1", "d4");
    private static final List<String> MAIN = List.of("a1", "a2", "a3", "d1", "d2", "d3", "d4", "g1",
            "g2", "g3", "o1", "o2", "b1", "v1", "r1", "r2");
    private static final Map<String, List<Integer>> MINUTES = Map.ofEntries(
            Map.entry("a1", List.of(1, 2)), Map.entry("a2", List.of(2, 2)), Map.entry("a3", List.of(1, 2, 2)),
            Map.entry("d1", List.of(2, 2)), Map.entry("d2", List.of(2, 3)), Map.entry("d3", List.of(2, 3)),
            Map.entry("d4", List.of(2, 2)), Map.entry("g1", List.of(2, 2)), Map.entry("g2", List.of(2, 3)),
            Map.entry("g3", List.of(2, 3)), Map.entry("o1", List.of(1, 2, 2)), Map.entry("o2", List.of(2, 3)),
            Map.entry("v1", List.of(2, 2)), Map.entry("r1", List.of(2, 3)), Map.entry("r2", List.of(1, 2)));

    private static final Map<String, String> MECHANISMS = Map.ofEntries(
            Map.entry("a1", "lamp"), Map.entry("a2", "counterweight"), Map.entry("a3", "echo"),
            Map.entry("d1", "baffle"), Map.entry("d2", "counterweight"), Map.entry("d3", "echo"),
            Map.entry("d4", "roots"), Map.entry("g1", "baffle"), Map.entry("g2", "bell"),
            Map.entry("g3", "counterweight"), Map.entry("o1", "sluice"), Map.entry("o2", "baffle"),
            Map.entry("v1", "cocoon"), Map.entry("r1", "baffle"), Map.entry("r2", "rope"));
    static final OssuaryDungeon.Progress START = new OssuaryDungeon.Progress(Map.of(), null, 0, MINUTES);

    static OssuaryDungeon.Station mechanism(String room) {
        var mechanic = MECHANISMS.get(room);
        return mechanic == null ? null : new OssuaryDungeon.Station(mechanic, 20_000, 12_000);
    }

    private static Room room(String id, int x, int y, Kind kind, Map<Direction, String> exits) {
        return new Room(id, new Cell(x, y), kind, "canto1:moonwatch." + id, exits);
    }

    static Layout layout(boolean easy, int variant) {
        var rooms = new HashMap<String, Room>();
        for (int i = 0; i < MAIN.size(); i++) {
            String id = MAIN.get(i);
            Kind kind = switch (id) {
                case "a1" -> ENTRY;
                case "v1" -> OBJECTIVE;
                case "r2" -> EXTRACTION;
                default -> PASSAGE;
            };
            rooms.put(id, room(id, i, 0, kind, i + 1 == MAIN.size() ? Map.of() : Map.of(EAST, MAIN.get(i + 1))));
        }
        var order = easy ? BRANCHES : DungeonRotation.permutation(BRANCHES, variant / 4);
        for (int slot = 0; slot < order.size(); slot++) {
            String anchor = BRANCH_SOCKETS.get(slot);
            String branch = order.get(slot);
            int x = rooms.get(anchor).cell().x();
            DungeonRotation.link(rooms, anchor, NORTH, branch);
            rooms.put(branch, room(branch, x, -1, PASSAGE,
                    branch.equals("p2") ? Map.of(WEST, anchor, EAST, "p3") : Map.of(WEST, anchor)));
            if (branch.equals("p2")) rooms.put("p3", room("p3", x, -2, PASSAGE, Map.of(WEST, "p2")));
        }
        rooms.put("p5", room("p5", rooms.get("v1").cell().x(), -1, PASSAGE, Map.of(WEST, "v1")));
        DungeonRotation.link(rooms, "v1", NORTH, "p5");
        for (var camp : Map.of("c1", "d2", "c2", "g3").entrySet()) {
            String anchor = camp.getValue();
            rooms.put(camp.getKey(), room(camp.getKey(), rooms.get(anchor).cell().x(), 1, PASSAGE, Map.of(WEST, anchor)));
            DungeonRotation.link(rooms, anchor, SOUTH, camp.getKey());
        }
        DungeonRotation.link(rooms, "o1", WEST, "g3");
        DungeonRotation.link(rooms, "o2", WEST, "o1");
        if (!easy) {
            String anchor = GALLERY_SOCKETS.get(variant % 4);
            String next = rooms.get(anchor).exits().get(EAST);
            rooms.put("gallery", room("gallery", rooms.get(anchor).cell().x(), 2, PASSAGE, Map.of(EAST, next)));
            DungeonRotation.link(rooms, anchor, EAST, "gallery");
        }
        return new Layout("a1", "v1", "r2", Map.copyOf(rooms));
    }

    static CantoExpeditions.Route route(int light, List<String> boss, String patrol, String tier, int variant) {
        var features = new HashMap<String, Exploration.Feature>();
        for (String id : List.of("a2", "g2")) features.put(id, new Exploration.Encounter(OssuaryDungeon.PATROL, false, 0));
        features.put("b1", new Exploration.Encounter(BOSS, false, 0));
        CAMPS.forEach(id -> features.put(id, new Exploration.Camp()));
        for (String id : BRANCHES) features.put(id, new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        features.put("p5", new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        features.put("p3", new Exploration.Treasure("canto1:dust_shard"));
        return new CantoExpeditions.Route(BOSS, layout("easy".equals(tier), variant), light,
                Map.copyOf(features), Map.of(OssuaryDungeon.PATROL, List.of(patrol), BOSS, boss), DungeonRotation.VERSION);
    }

    static Map<String, String> shifted(Exploration.State state, Layout layout, Map<String, String> visible, long phase, String entry) {
        var exits = DungeonRotation.shiftedAnnex(layout, state.roomId(), visible, phase, BRANCH_SOCKETS, BRANCHES, entry);
        return DungeonRotation.rotateDoors(exits, phase);
    }

    static String annexEntry(String from, String to, String entry) {
        return !SIDE_ROOMS.contains(to) ? null : BRANCH_SOCKETS.contains(from) ? from : entry;
    }

    static Map<String, String> gated(Exploration.State state, Map<String, String> exits, OssuaryDungeon.Progress progress) {
        var permitted = new java.util.TreeMap<>(exits);
        String room = state.roomId();
        if (!progress.complete(room)) {
            permitted.values().removeIf(to -> !SIDE_ROOMS.contains(to)
                    && !(room.equals("o2") && to.equals("o1")) && !(room.equals("o1") && to.equals("g3")));
        }
        if (room.equals("v1") && !state.objectiveDone()) permitted.values().removeIf(to -> !SIDE_ROOMS.contains(to));
        return permitted;
    }

    private MoonwatchDungeon() {}
}
