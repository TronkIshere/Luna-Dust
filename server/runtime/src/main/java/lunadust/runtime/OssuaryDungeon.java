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

/** The fixed Ossuary Well layout. Room IDs match the level design. */
final class OssuaryDungeon {
    static final String BOSS = "canto1:root_mother";
    static final String WELL = "canto1:quest_ruins_well";
    static final String PATROL = "canto1:patrol";
    static final String OPERATION = "ossuary_operation";
    static final int VERSION = 8;
    static final int VARIANTS = 96;
    static final long SHIFT_MS = 120_000;
    static final long REINFORCEMENT_MS = 240_000;
    private static final List<String> ANNEX_DOORS = List.of("a2", "w2", "e2", "l2");
    private static final List<List<String>> ANNEXES = List.of(List.of("p1"), List.of("p2", "p3"),
            List.of("p4", "p5"), List.of("p6"));
    private static final Set<String> SIDE_ROOMS = Set.of("p1", "p2", "p3", "p4", "p5", "p6");
    private static final List<String> GALLERY_DOORS = List.of("a2", "w1", "e1", "l1");
    static final Set<String> PATROL_ROOMS = Set.of("a2", "w3", "e2", "l3");
    static final Set<String> CAMPS = Set.of("c1", "c2");

    private static final Set<String> ACTIVE_ROOMS = Set.of("w2", "w3", "x1", "x2");
    static final int BEAT_MS = 15_000;
    static final int WINDOW_MS = 12_000;
    private static final Map<String, List<Integer>> MINUTES = Map.ofEntries(
            Map.entry("a1", List.of(1, 1)), Map.entry("a2", List.of(2, 2)),
            Map.entry("w1", List.of(2, 2)), Map.entry("w2", List.of(2, 2, 2)), Map.entry("w3", List.of(2, 2, 2)),
            Map.entry("e1", List.of(2, 2)), Map.entry("e2", List.of(2, 2, 2)), Map.entry("e3", List.of(2, 2, 2)),
            Map.entry("l2", List.of(2, 3, 2)), Map.entry("l3", List.of(2, 3, 2)),
            Map.entry("b2", List.of(1, 1)), Map.entry("x1", List.of(2, 2, 1)), Map.entry("x2", List.of(1, 1, 1)));

    record Station(String mechanism, int interval, int window) {}
    private static final Station WATER = new Station("water", BEAT_MS, WINDOW_MS);
    private static final Map<String, Station> MECHANISMS = Map.ofEntries(
            Map.entry("a1", new Station("rope", 20_000, 12_000)),
            Map.entry("a2", new Station("counterweight", 20_000, 10_000)),
            Map.entry("w1", new Station("lamp", 15_000, 12_000)),
            Map.entry("w2", WATER), Map.entry("w3", WATER),
            Map.entry("e1", new Station("baffle", 20_000, 9_000)),
            Map.entry("e2", new Station("echo", 12_000, 8_000)),
            Map.entry("e3", new Station("bell", 15_000, 8_000)),
            Map.entry("l2", new Station("roots", 20_000, 11_000)),
            Map.entry("l3", new Station("sluice", 15_000, 10_000)),
            Map.entry("b2", new Station("cocoon", 20_000, 12_000)),
            Map.entry("x1", WATER), Map.entry("x2", WATER));

    static Station mechanism(String room, int version) {
        if (version >= 7) return MECHANISMS.get(room);
        return version >= 6 && ACTIVE_ROOMS.contains(room) ? WATER : null;
    }

    private static final Layout LAYOUT = new Layout("a1", "b2", "x2", Map.ofEntries(
            room("a1", 0, 0, ENTRY, Map.of(EAST, "a2")),
            room("a2", 0, 1, PASSAGE, Map.of(EAST, "h1", NORTH, "p1")),
            room("h1", 0, 2, PASSAGE, Map.of(WEST, "w1", EAST, "e1", NORTH, "c1", SOUTH, "l1")),
            room("c1", 1, 1, PASSAGE, Map.of(WEST, "h1")),
            room("w1", -1, 2, PASSAGE, Map.of(EAST, "w2")),
            room("w2", -2, 2, PASSAGE, Map.of(EAST, "w3", NORTH, "p2")),
            room("w3", -2, 3, PASSAGE, Map.of(EAST, "h1")),
            room("e1", 1, 2, PASSAGE, Map.of(EAST, "e2")),
            room("e2", 2, 2, PASSAGE, Map.of(EAST, "e3", NORTH, "p4")),
            room("e3", 2, 3, PASSAGE, Map.of(EAST, "h1")),
            room("l1", 0, 3, PASSAGE, Map.of(EAST, "l2")),
            room("l2", 0, 4, PASSAGE, Map.of(EAST, "l3", NORTH, "p6")),
            room("l3", 0, 5, PASSAGE, Map.of(EAST, "b1", SOUTH, "c2")),
            room("c2", 1, 5, PASSAGE, Map.of(WEST, "l3")),
            room("b1", 0, 6, SEALED, Map.of(EAST, "b2")),
            room("b2", 0, 7, OBJECTIVE, Map.of(EAST, "x1")),
            room("x1", 1, 7, PASSAGE, Map.of(EAST, "h1_flood")),
            room("h1_flood", 2, 7, PASSAGE, Map.of(EAST, "x2")),
            room("x2", 3, 7, EXTRACTION, Map.of()),
            room("p1", -1, 1, PASSAGE, Map.of(WEST, "a2")),
            room("p2", -2, 1, PASSAGE, Map.of(WEST, "w2", EAST, "p3")),
            room("p3", -3, 1, PASSAGE, Map.of(WEST, "p2")),
            room("p4", 2, 1, PASSAGE, Map.of(WEST, "e2", EAST, "p5")),
            room("p5", 3, 1, PASSAGE, Map.of(WEST, "p4")),
            room("p6", -1, 4, PASSAGE, Map.of(WEST, "l2"))));

    private static Map.Entry<String, Room> room(String id, int x, int y, Kind kind, Map<Direction, String> exits) {
        return Map.entry(id, new Room(id, new Cell(x, y), kind, "canto1:ossuary." + id, exits));
    }

    static int variant(int seed) { return Integer.remainderUnsigned(seed, VARIANTS); }

    static boolean usesVariants(String scenario, String tier) {
        return (BOSS.equals(scenario) || WELL.equals(scenario)) && !"easy".equals(tier);
    }

    private static Layout vary(int variant) {
        var rooms = new HashMap<>(LAYOUT.rooms());
        int gallery = variant % GALLERY_DOORS.size();
        var order = DungeonRotation.permutation(ANNEXES, variant / GALLERY_DOORS.size());
        for (int slot = 0; slot < ANNEX_DOORS.size(); slot++) {
            String anchor = ANNEX_DOORS.get(slot);
            var annex = order.get(slot);
            var parent = rooms.get(anchor);
            var doors = new HashMap<>(parent.exits());
            doors.put(NORTH, annex.getFirst());
            rooms.put(anchor, new Room(anchor, parent.cell(), parent.kind(), parent.template(), Map.copyOf(doors)));
            for (int floor = 0; floor < annex.size(); floor++) {
                String id = annex.get(floor);
                var original = rooms.get(id);
                var links = new HashMap<>(original.exits());
                if (floor == 0) links.put(WEST, anchor);
                rooms.put(id, new Room(id, new Cell(slot * 2 - 3, -1 - floor),
                        original.kind(), original.template(), Map.copyOf(links)));
            }
        }
        String anchor = GALLERY_DOORS.get(gallery);
        var from = rooms.get(anchor);
        var doors = new HashMap<>(from.exits());
        String next = doors.put(EAST, "gallery");
        rooms.put(anchor, new Room(anchor, from.cell(), from.kind(), from.template(), Map.copyOf(doors)));
        rooms.put("gallery", room("gallery", 5 + gallery, from.cell().y(), PASSAGE, Map.of(EAST, next)).getValue());
        return new Layout(LAYOUT.entry(), LAYOUT.objective(), LAYOUT.extraction(), Map.copyOf(rooms));
    }

    static Map<String, String> exits(Exploration.State state, Layout layout, Map<String, String> base, long shift,
                                     String enteredFrom) {
        var roots = ANNEXES.stream().map(List::getFirst).toList();
        var exits = DungeonRotation.shiftedAnnex(layout, state.roomId(), base, shift, ANNEX_DOORS, roots, enteredFrom);
        if (state.roomId().equals("h1")) {
            var sockets = List.of("west", "east", "north", "south");
            int turn = (int) (shift % sockets.size());
            for (int i = 0; i < sockets.size(); i++) {
                exits.put(sockets.get(i), base.get(sockets.get((i + turn) % sockets.size())));
            }
        }
        if (state.roomId().equals("l3") && shift % 2 == 1) {
            exits.put("east", base.get("south"));
            exits.put("south", base.get("east"));
        }
        return exits;
    }

    static String annexEntry(String from, String to, String enteredFrom) {
        if (!SIDE_ROOMS.contains(to)) return null;
        return ANNEX_DOORS.contains(from) ? from : enteredFrom;
    }

    static CantoExpeditions.Route route(int light, List<String> bossFormation, String patrol, int version,
                                        String tier, int seed) {
        var formation = new HashMap<String, Exploration.Feature>();
        for (String room : PATROL_ROOMS) {
            formation.put(room, new Exploration.Encounter(PATROL, false, 0));
        }
        formation.put("b1", new Exploration.Encounter(BOSS, false, 0));
        CAMPS.forEach(room -> formation.put(room, new Exploration.Camp()));
        for (String room : List.of("p1", "p2", "p4", "p6")) {
            formation.put(room, new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        }
        for (String room : List.of("p3", "p5")) {
            formation.put(room, new Exploration.Treasure("canto1:dust_shard"));
        }
        var layout = version >= VERSION && !"easy".equals(tier) ? vary(variant(seed)) : LAYOUT;
        return new CantoExpeditions.Route(BOSS, layout, light, Map.copyOf(formation),
                Map.of(BOSS, bossFormation, PATROL, List.of(patrol)), version);
    }

    record Progress(Map<String, Integer> finished, Long startedAt, int beats, Map<String, List<Integer>> minutes) {
        static final Progress EMPTY = new Progress(Map.of(), null, 0, MINUTES);

        private int count(String room) { return finished.getOrDefault(room, 0); }

        boolean complete(String room) { return count(room) == minutes.getOrDefault(room, List.of()).size(); }

        long duration(String room) { return minutes.get(room).get(count(room)) * 60_000L; }

        long remaining(String room, long now) {
            return startedAt == null ? duration(room) : Math.max(0, duration(room) - (now - startedAt));
        }

        String input(String room, Station mechanism) {
            return mechanism != null ? OPERATION + "_" + room + "_" + (count(room) + 1) + "_" + beats : OPERATION;
        }

        Progress advance(String room, long now, Station mechanism) {
            if (startedAt == null) return new Progress(finished, now, 0, minutes);
            if (mechanism != null) {
                long elapsed = now - startedAt;
                if (elapsed < mechanism.interval()) return null;
                if (elapsed > mechanism.interval() + mechanism.window()) return new Progress(finished, now, beats, minutes);
                if (beats + 1 < duration(room) / mechanism.interval()) return new Progress(finished, now, beats + 1, minutes);
            } else if (remaining(room, now) > 0) return null;
            var steps = new HashMap<>(finished);
            steps.put(room, count(room) + 1);
            return new Progress(Map.copyOf(steps), null, 0, minutes);
        }

        Map<String, Object> station(String room, long now, Station mechanism, int version) {
            if (mechanism == null) return Map.of("step", count(room) + 1, "started", startedAt != null,
                    "remaining_ms", remaining(room, now));
            long elapsed = startedAt == null ? 0 : Math.max(0, now - startedAt);
            long window = Math.max(0, mechanism.interval() + mechanism.window() - elapsed);
            var result = new HashMap<String, Object>(Map.of("step", count(room) + 1, "started", startedAt != null,
                    "remaining_ms", Math.max(0, mechanism.interval() - elapsed), "window_ms", window,
                    "beats", beats, "total", duration(room) / mechanism.interval(), "input", input(room, mechanism)));
            if (version >= 7) result.put("mechanism", mechanism.mechanism());
            return Map.copyOf(result);
        }

        Map<String, String> exits(Exploration.State state, Map<String, String> exits) {
            String room = state.roomId();
            var visible = new TreeMap<>(exits);
            if (!complete(room)) visible.values().removeIf(destination -> !SIDE_ROOMS.contains(destination));
            if (room.equals("h1")) {
                if (complete("w3")) visible.values().remove("w1");
                if (complete("e3")) visible.values().remove("e1");
                if (!complete("w3") || !complete("e3")) visible.values().remove("l1");
            }
            if (room.equals("b2") && !state.objectiveDone()) visible.clear();
            return visible;
        }
    }

    private OssuaryDungeon() {}
}
