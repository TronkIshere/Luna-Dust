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

/** The Tidewarden's vault opens when all three moorings hold. */
final class TidewardenDungeon {
    static final String BOSS = "canto1:tidewarden";
    static final int VERSION = 11;
    static final int VARIANTS = 96;
    static final Set<String> CAMPS = Set.of("c1", "c2");
    private static final Map<String, String> ANCHORS = Map.of("n1", "n2", "w1", "w2", "e1", "e2");
    private static final List<String> SIDE_SOCKETS = List.of("a2", "n1", "w1", "e1");
    private static final List<Cell> SIDE_CELLS = List.of(new Cell(1, -1), new Cell(4, -2), new Cell(-1, -2), new Cell(7, -2));
    private static final List<String> SIDES = List.of("p1", "p2", "p3", "p4");
    private static final List<String> GALLERIES = List.of("a1", "a3", "g1", "g2");

    private static final Map<String, List<Integer>> MINUTES = Map.ofEntries(
            Map.entry("a1", List.of(1, 2)), Map.entry("a2", List.of(2, 2)), Map.entry("a3", List.of(2, 2)),
            Map.entry("n1", List.of(2, 2)), Map.entry("n2", List.of(2, 3)),
            Map.entry("w1", List.of(2, 2)), Map.entry("w2", List.of(2, 3)),
            Map.entry("e1", List.of(2, 2)), Map.entry("e2", List.of(2, 3)),
            Map.entry("g1", List.of(2, 3)), Map.entry("g2", List.of(2, 3)), Map.entry("g3", List.of(2, 2)),
            Map.entry("v1", List.of(2, 2)), Map.entry("r1", List.of(3, 3)), Map.entry("r2", List.of(2, 2)));

    private static final Map<String, String> MECHANISMS = Map.ofEntries(
            Map.entry("a1", "rope"), Map.entry("a2", "lamp"), Map.entry("a3", "sluice"),
            Map.entry("n1", "echo"), Map.entry("n2", "bell"),
            Map.entry("w1", "baffle"), Map.entry("w2", "counterweight"),
            Map.entry("e1", "water"), Map.entry("e2", "sluice"),
            Map.entry("g1", "counterweight"), Map.entry("g2", "baffle"), Map.entry("g3", "echo"),
            Map.entry("v1", "cocoon"), Map.entry("r1", "water"), Map.entry("r2", "rope"));
    static final OssuaryDungeon.Progress START = new OssuaryDungeon.Progress(Map.of(), null, 0, MINUTES);

    static OssuaryDungeon.Station mechanism(String room) {
        var mechanism = MECHANISMS.get(room);
        return mechanism == null ? null : new OssuaryDungeon.Station(mechanism, 20_000, 12_000);
    }

    private static Room room(String id, int x, int y, Kind kind, Map<Direction, String> exits) {
        return new Room(id, new Cell(x, y), kind, "canto1:warden_grotto." + id, exits);
    }

    static Layout layout(boolean easy, int variant) {
        var rooms = new HashMap<>(Map.ofEntries(
                Map.entry("a1", room("a1", 0, 0, ENTRY, Map.of(EAST, "a2"))),
                Map.entry("a2", room("a2", 1, 0, PASSAGE, Map.of(EAST, "a3"))),
                Map.entry("a3", room("a3", 2, 0, PASSAGE, Map.of(EAST, "h0", SOUTH, "c1"))),
                Map.entry("c1", room("c1", 2, 1, PASSAGE, Map.of(WEST, "a3"))),
                Map.entry("h0", room("h0", 3, 0, PASSAGE, Map.of(NORTH, "n1", WEST, "w1", EAST, "e1", SOUTH, "g1"))),
                Map.entry("n1", room("n1", 3, -2, PASSAGE, Map.of(EAST, "n2"))),
                Map.entry("n2", room("n2", 3, -3, PASSAGE, Map.of(EAST, "h0"))),
                Map.entry("w1", room("w1", 0, -2, PASSAGE, Map.of(EAST, "w2"))),
                Map.entry("w2", room("w2", 0, -3, PASSAGE, Map.of(EAST, "h0"))),
                Map.entry("e1", room("e1", 6, -2, PASSAGE, Map.of(EAST, "e2"))),
                Map.entry("e2", room("e2", 6, -3, PASSAGE, Map.of(EAST, "h0"))),
                Map.entry("g1", room("g1", 3, 1, PASSAGE, Map.of(EAST, "g2"))),
                Map.entry("g2", room("g2", 4, 1, PASSAGE, Map.of(EAST, "g3", SOUTH, "c2"))),
                Map.entry("c2", room("c2", 4, 2, PASSAGE, Map.of(WEST, "g2"))),
                Map.entry("g3", room("g3", 5, 1, PASSAGE, Map.of(EAST, "b1", WEST, "g2"))),
                Map.entry("b1", room("b1", 6, 1, PASSAGE, Map.of(EAST, "v1"))),
                Map.entry("v1", room("v1", 7, 1, OBJECTIVE, Map.of(EAST, "r1"))),
                Map.entry("r1", room("r1", 7, 2, PASSAGE, Map.of(EAST, "h_return"))),
                Map.entry("h_return", room("h_return", 7, 3, PASSAGE, Map.of(EAST, "r2"))),
                Map.entry("r2", room("r2", 8, 3, EXTRACTION, Map.of()))));
        var order = easy ? SIDES : DungeonRotation.permutation(SIDES, variant / GALLERIES.size());
        for (int i = 0; i < order.size(); i++) {
            String side = order.get(i);
            String socket = SIDE_SOCKETS.get(i);
            var cell = SIDE_CELLS.get(i);
            rooms.put(side, room(side, cell.x(), cell.y(), PASSAGE, Map.of(WEST, socket)));
            DungeonRotation.link(rooms, socket, NORTH, side);
        }
        if (!easy) {
            String socket = GALLERIES.get(variant % GALLERIES.size());
            var from = rooms.get(socket);
            rooms.put("gallery", room("gallery", from.cell().x(), 4, PASSAGE, Map.of(EAST, from.exits().get(EAST))));
            DungeonRotation.link(rooms, socket, EAST, "gallery");
        }
        return new Layout("a1", "v1", "r2", Map.copyOf(rooms));
    }

    static CantoExpeditions.Route route(int light, List<String> boss, String patrol, String tier, int variant) {
        var features = new HashMap<String, Exploration.Feature>();
        for (String id : List.of("a2", "n2", "w2", "e2", "g3")) features.put(id, new Exploration.Encounter(OssuaryDungeon.PATROL, false, 0));
        features.put("b1", new Exploration.Encounter(BOSS, false, 0));
        CAMPS.forEach(id -> features.put(id, new Exploration.Camp()));
        features.put("p1", new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        features.put("p2", new Exploration.Curio("ration", 0, "canto1:dust_shard"));
        features.put("p3", new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        features.put("p4", new Exploration.Treasure("canto1:dust_shard"));
        return new CantoExpeditions.Route(BOSS, layout("easy".equals(tier), variant), light,
                Map.copyOf(features), Map.of(OssuaryDungeon.PATROL, List.of(patrol), BOSS, boss), VERSION);
    }

    static int anchors(OssuaryDungeon.Progress progress) {
        return (int) ANCHORS.values().stream().filter(progress::complete).count();
    }

    static Map<String, String> shifted(Exploration.State state, Layout layout, Map<String, String> visible, long phase, String entry) {
        var exits = DungeonRotation.shiftedAnnex(layout, state.roomId(), visible, phase, SIDE_SOCKETS, SIDES, entry);
        return DungeonRotation.rotateDoors(exits, phase);
    }

    static String annexEntry(String from, String to, String entry) {
        return !SIDES.contains(to) ? null : SIDE_SOCKETS.contains(from) ? from : entry;
    }

    static Map<String, String> gated(Exploration.State state, Map<String, String> exits, OssuaryDungeon.Progress progress) {
        var permitted = new TreeMap<>(exits);
        String room = state.roomId();
        if (!progress.complete(room)) {
            permitted.values().removeIf(to -> !SIDES.contains(to) && !(room.equals("g3") && to.equals("g2")));
        }
        if (room.equals("h0")) {
            ANCHORS.forEach((entry, anchor) -> {
                if (progress.complete(anchor)) permitted.values().remove(entry);
            });
            if (anchors(progress) < ANCHORS.size()) permitted.values().remove("g1");
        }
        if (room.equals("v1") && !state.objectiveDone()) permitted.clear();
        return permitted;
    }

    private TidewardenDungeon() {}
}
