package lunadust.rules;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;

import static lunadust.rules.DungeonGenerator.Kind;

public final class DungeonGeneratorTest {
    public static void main(String[] args) throws Exception {
        var generator = DungeonGenerator.load(Path.of(args[0]));
        var digests = new HashSet<Integer>();
        for (int index = 0; index < 12000; index++) {
            int seed = index - 6000;
            boolean sealed = (index & 1) != 0;
            boolean hidden = (index & 2) != 0;
            var layout = generator.generate(seed, sealed, hidden);
            require(layout.equals(generator.generate(seed, sealed, hidden)), "Seed mismatch: " + seed);
            require(layout.rooms().size() == 15 && layout.rooms().get(layout.entry()).kind() == Kind.ENTRY
                    && layout.rooms().get(layout.objective()).kind() == Kind.OBJECTIVE
                    && layout.rooms().get(layout.extraction()).kind() == Kind.EXTRACTION,
                    "Required rooms missing: " + seed);
            require(layout.rooms().values().stream().filter(r -> r.kind() == Kind.SEALED).count() == (sealed ? 1 : 0),
                    "Sealed option: " + seed);
            require(layout.rooms().values().stream().filter(r -> r.kind() == Kind.HIDDEN).count() == (hidden ? 1 : 0),
                    "Hidden option: " + seed);
            require(reachable(layout, layout.entry(), false).size() == 15, "Disconnected room: " + seed);
            var fromEntry = reachable(layout, layout.entry(), true);
            require(fromEntry.contains(layout.objective()) && fromEntry.contains(layout.extraction()),
                    "Sealed branch gates the main route: " + seed);
            require(reachable(layout, layout.objective(), true).contains(layout.extraction()), "No exit from objective: " + seed);
            verifyEdges(layout);
            if (index < 500) {
                digests.add(layout.hashCode());
            }
        }
        require(digests.size() > 475, "The generator produced too few distinct layouts");
        var card = generator.generate(797, true, true);
        var graph = card.exitsByRoom();
        var movement = new Expedition(graph);
        var state = movement.start(797, card.entry());
        var exit = graph.get(card.entry()).keySet().iterator().next();
        require(movement.apply(state, new Expedition.Move(exit)) instanceof Expedition.Accepted,
                "The generated graph does not work with the expedition reducer");
        rejectsBadTemplates();
        System.out.println("PASS 12,000 seeded dungeons: objective reachable, extraction reachable without sealed rooms");
        System.out.println("PASS exact repeated layouts, reciprocal edges, declared branch options and invalid templates");
    }

    private static HashSet<String> reachable(DungeonGenerator.Layout layout, String start, boolean excludeSealed) {
        var seen = new HashSet<String>();
        var pending = new ArrayDeque<String>();
        pending.push(start);
        seen.add(start);
        while (!pending.isEmpty()) {
            var room = layout.rooms().get(pending.pop());
            for (String destination : room.exits().values()) {
                boolean sealed = layout.rooms().get(destination).kind() == Kind.SEALED;
                if ((!excludeSealed || !sealed) && seen.add(destination)) {
                    pending.push(destination);
                }
            }
        }
        return seen;
    }

    private static void verifyEdges(DungeonGenerator.Layout layout) {
        int edges = 0;
        var cells = new HashSet<DungeonGenerator.Cell>();
        for (var room : layout.rooms().values()) {
            require(cells.add(room.cell()), "Duplicate room location");
            if (room.kind() == Kind.SEALED || room.kind() == Kind.HIDDEN) {
                require(room.exits().size() == 1, "Optional locked room was used as a corridor");
            }
            for (var door : room.exits().entrySet()) {
                var direction = door.getKey();
                var target = layout.rooms().get(door.getValue());
                require(target != null && target.cell().equals(room.cell().step(direction))
                        && room.id().equals(target.exits().get(direction.opposite())), "Nonreciprocal room exit");
                edges++;
            }
        }
        require(edges == 2 * (layout.rooms().size() - 1), "Unexpected graph loop");
    }

    private static void rejectsBadTemplates() {
        var bad = new EnumMap<Kind, List<String>>(Kind.class);
        for (Kind type : Kind.values()) {
            bad.put(type, List.of(type.name()));
        }
        bad.remove(Kind.EXTRACTION);
        expectBad(bad, "Missing");
        bad.put(Kind.EXTRACTION, bad.get(Kind.ENTRY));
        expectBad(bad, "duplicate");
    }

    private static void expectBad(EnumMap<Kind, List<String>> templates, String reason) {
        try {
            new DungeonGenerator(templates);
            throw new AssertionError("Invalid templates were accepted");
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(reason), "Wrong room template failure");
        }
    }

    private static void require(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }
}
