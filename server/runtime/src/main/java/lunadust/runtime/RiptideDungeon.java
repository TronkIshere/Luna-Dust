package lunadust.runtime;

import static lunadust.rules.DungeonGenerator.Direction.*;
import static lunadust.rules.DungeonGenerator.Kind.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lunadust.rules.DungeonGenerator.Cell;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Kind;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;
import lunadust.rules.Exploration;

/** The Matriarch's cave has two tide routes that meet at the pressure lock. */
final class RiptideDungeon {
    static final String BOSS = "canto1:tide_eye_matriarch";
    static final int VERSION = 10;
    static final int VARIANTS = 48;
    static final Set<String> CAMPS = Set.of("c1", "c2");
    private static final List<String> BRANCH_SOCKETS = List.of("a2", "a3", "g2");
    private static final List<String> BRANCHES = List.of("p1", "p2", "p3");
    private static final List<String> GALLERIES = List.of("a1", "a2", "g1", "g2");
    private static final Map<String, List<Integer>> MINUTES = Map.ofEntries(
            Map.entry("a1", List.of(1, 2)), Map.entry("a2", List.of(2, 2)),
            Map.entry("a3", List.of(2, 3)), Map.entry("a4", List.of(2, 2)),
            Map.entry("h1", List.of(2, 3)), Map.entry("h2", List.of(2, 3)), Map.entry("h3", List.of(3, 3)),
            Map.entry("l1", List.of(2, 2)), Map.entry("l2", List.of(3, 3)), Map.entry("l3", List.of(3, 3)),
            Map.entry("g1", List.of(2, 3)), Map.entry("g2", List.of(2, 3)), Map.entry("g3", List.of(2, 3)),
            Map.entry("g4", List.of(2, 3)), Map.entry("v1", List.of(2, 2)),
            Map.entry("r1", List.of(2, 3)), Map.entry("r2", List.of(2, 2)));
    private static final Map<String, String> MECHANISMS = Map.ofEntries(
            Map.entry("a1", "rope"), Map.entry("a2", "counterweight"), Map.entry("a3", "baffle"), Map.entry("a4", "bell"),
            Map.entry("h1", "baffle"), Map.entry("h2", "echo"), Map.entry("h3", "counterweight"),
            Map.entry("l1", "water"), Map.entry("l2", "sluice"), Map.entry("l3", "water"),
            Map.entry("g1", "sluice"), Map.entry("g2", "bell"), Map.entry("g3", "counterweight"), Map.entry("g4", "water"),
            Map.entry("v1", "cocoon"), Map.entry("r1", "water"), Map.entry("r2", "rope"));

    static final OssuaryDungeon.Progress START = new OssuaryDungeon.Progress(Map.of(), null, 0, MINUTES);

    static OssuaryDungeon.Station mechanism(String room) {
        var mechanism = MECHANISMS.get(room);
        return mechanism == null ? null : new OssuaryDungeon.Station(mechanism, 20_000, 12_000);
    }

    private static Room room(String id, int x, int y, Kind kind, Map<Direction, String> exits) {
        return new Room(id, new Cell(x, y), kind, "canto1:riptide." + id, exits);
    }

    static Layout layout(boolean easy, int variant) {
        var rooms = new HashMap<String, Room>();
        addPassages(rooms, 0, 0, List.of("a1", "a2", "a3", "a4"));
        addPassages(rooms, 4, -1, List.of("h1", "h2", "h3"));
        addPassages(rooms, 4, 1, List.of("l1", "l2", "l3"));
        addPassages(rooms, 7, 0, List.of("g1", "g2", "g3", "g4", "b1", "v1", "r1", "r2"));
        boolean reverse = !easy && variant % 2 == 1;
        DungeonRotation.link(rooms, "a4", EAST, reverse ? "l1" : "h1");
        DungeonRotation.link(rooms, "a4", SOUTH, reverse ? "h1" : "l1");
        DungeonRotation.link(rooms, "h3", EAST, "g1");
        DungeonRotation.link(rooms, "l3", EAST, "g1");
        DungeonRotation.link(rooms, "g4", WEST, "g3");

        rooms.put("c1", room("c1", 3, -1, PASSAGE, Map.of(WEST, "a4")));
        rooms.put("c2", room("c2", 9, 1, PASSAGE, Map.of(WEST, "g3")));
        DungeonRotation.link(rooms, "a4", NORTH, "c1");
        DungeonRotation.link(rooms, "g3", SOUTH, "c2");

        var order = easy ? BRANCHES : DungeonRotation.permutation(BRANCHES, variant / 8);
        for (int i = 0; i < order.size(); i++) {
            String branch = order.get(i);
            String anchor = BRANCH_SOCKETS.get(i);
            rooms.put(branch, room(branch, rooms.get(anchor).cell().x(), -1, PASSAGE, Map.of(WEST, anchor)));
            DungeonRotation.link(rooms, anchor, NORTH, branch);
        }
        if (!easy) {
            String anchor = GALLERIES.get(variant / 2 % GALLERIES.size());
            String next = rooms.get(anchor).exits().get(EAST);
            rooms.put("gallery", room("gallery", rooms.get(anchor).cell().x(), 2, PASSAGE, Map.of(EAST, next)));
            DungeonRotation.link(rooms, anchor, EAST, "gallery");
        }
        return new Layout("a1", "v1", "r2", Map.copyOf(rooms));
    }

    private static void addPassages(Map<String, Room> rooms, int column, int row, List<String> ids) {
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            Kind kind = switch (id) {
                case "a1" -> ENTRY;
                case "v1" -> OBJECTIVE;
                case "r2" -> EXTRACTION;
                default -> PASSAGE;
            };
            rooms.put(id, room(id, column + i, row, kind, i + 1 == ids.size() ? Map.of() : Map.of(EAST, ids.get(i + 1))));
        }
    }

    static CantoExpeditions.Route route(int light, List<String> boss, String patrol, String tier, int variant) {
        var features = new HashMap<String, Exploration.Feature>();
        for (String id : List.of("a2", "h2", "l2", "g2")) features.put(id, new Exploration.Encounter(OssuaryDungeon.PATROL, false, 0));
        features.put("b1", new Exploration.Encounter(BOSS, false, 0));
        CAMPS.forEach(id -> features.put(id, new Exploration.Camp()));
        features.put("p1", new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        features.put("p2", new Exploration.Curio("ration", 0, "canto1:dust_shard"));
        features.put("p3", new Exploration.Treasure("canto1:dust_shard"));
        return new CantoExpeditions.Route(BOSS, layout("easy".equals(tier), variant), light,
                Map.copyOf(features), Map.of(OssuaryDungeon.PATROL, List.of(patrol), BOSS, boss), VERSION);
    }

    static Map<String, String> shifted(Exploration.State state, Layout layout, Map<String, String> visible, long phase, String entry) {
        var exits = DungeonRotation.shiftedAnnex(layout, state.roomId(), visible, phase, BRANCH_SOCKETS, BRANCHES, entry);
        return DungeonRotation.rotateDoors(exits, phase);
    }

    static String annexEntry(String from, String to, String entry) {
        return !BRANCHES.contains(to) ? null : BRANCH_SOCKETS.contains(from) ? from : entry;
    }

    static Map<String, String> gated(Exploration.State state, Map<String, String> exits, OssuaryDungeon.Progress progress) {
        var permitted = new TreeMap<>(exits);
        String room = state.roomId();
        if (!progress.complete(room)) {
            permitted.values().removeIf(to -> !BRANCHES.contains(to) && !(room.equals("g4") && to.equals("g3")));
        }
        if (room.equals("v1") && !state.objectiveDone()) permitted.clear();
        return permitted;
    }

    private RiptideDungeon() {}
}
