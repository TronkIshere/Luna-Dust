package lunadust.runtime;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lunadust.rules.DungeonGenerator.Direction;

public final class CantoExpeditionGrammarTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var legacy = CantoExpeditions.load(root);
        var grammar = CantoExpeditionGrammar.load(root.resolve("content/cantos/canto_01/expedition_grammar.json"));
        var review = new CantoExpeditions(legacy.ranked(), grammar);
        for (String boss : CantoExpeditions.ROUTES.subList(1, 5)) {
            boolean coastal = legacy.ranked().enemies().get(boss).region().equals("tidecaves");
            var layouts = new HashSet<>();
            for (int seed : List.of(Integer.MIN_VALUE, -1, 0, 1, 2, 3, 11, 23, Integer.MAX_VALUE)) {
                var old = legacy.route(boss, "easy", seed);
                var route = review.route(boss, "easy", seed);
                var layout = route.layout();
                layouts.add(layout);
                require(old.layout().rooms().size() == 5 && layout.rooms().size() == (coastal ? 10 : 9),
                        "review must expand only the opted-in routes");
                require(route.equals(review.route(boss, "easy", seed)), "same seed regenerates the route");
                require(old.formations().equals(route.formations()) && old.features().equals(route.features()),
                        "topology seed stream must preserve encounter and room IDs");
                require(layout.rooms().get("room-1").template().equals(old.layout().rooms().get("room-1").template())
                        && layout.rooms().get("room-1").exits().keySet().equals(Set.of(Direction.WEST, Direction.EAST)),
                        "four set pieces must retain the arena template and sockets");
                int edgeCount = layout.rooms().values().stream().mapToInt(room -> room.exits().size()).sum() / 2;
                require(edgeCount == layout.rooms().size() - (coastal ? 0 : 1), "Ruins tree, Tidecaves loop");
                layout.rooms().values().forEach(room -> room.exits().forEach((direction, target) -> {
                    var other = layout.rooms().get(target);
                    require(other.cell().equals(room.cell().step(direction))
                            && room.id().equals(other.exits().get(direction.opposite())),
                            "reciprocal cardinal sockets");
                }));
            }
            require(layouts.size() == 2, "seed set should cover both elevation-independent reflections");
        }
        System.out.println("PASS Canto I expedition grammar: 4 routes, 9 seeds each, stable IDs and encounters");
    }

    private static void require(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }
}
