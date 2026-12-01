package lunadust.runtime;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;
import lunadust.rules.DungeonGenerator.Layout;

public final class DungeonRotationTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var canto = CantoExpeditions.load(root, DungeonRotation.VERSION);
        var core = ExpeditionContent.load(root, RankedEncounterContent.load(root));
        for (String scenario : canto.soloRoutes()) {
            verify(scenario, variant -> scenario.equals("expedition")
                    ? core.generator().generate(variant, true, true) : canto.route(scenario, "medium", 0, variant).layout());
        }
        var current = CantoExpeditions.load(root, RiptideDungeon.VERSION);
        verify(RiptideDungeon.BOSS, RiptideDungeon.VERSION, variant -> current.route(RiptideDungeon.BOSS, "medium", 0, variant).layout());
        var finale = CantoExpeditions.load(root, TidewardenDungeon.VERSION);
        verify(TidewardenDungeon.BOSS, TidewardenDungeon.VERSION, variant -> finale.route(TidewardenDungeon.BOSS, "medium", 0, variant).layout());
        var grotto = finale.route(TidewardenDungeon.BOSS, "easy", 1, 0).layout();
        check(grotto.equals(finale.route(TidewardenDungeon.BOSS, "easy", 1000, 0).layout()), "Tidewarden Easy remains fixed");
        check(grotto.rooms().size() == 24 && path(grotto, "g3", "c2") && path(grotto, "v1", "r2"), grotto);
        check(DungeonRotation.historyKey(RiptideDungeon.BOSS, TidewardenDungeon.VERSION).equals(
                DungeonRotation.historyKey(RiptideDungeon.BOSS, RiptideDungeon.VERSION)), "Riptide keeps its history");
        var coast = current.route(RiptideDungeon.BOSS, "easy", 1, 0).layout();
        check(coast.equals(current.route(RiptideDungeon.BOSS, "easy", 100, 0).layout()), "Riptide Easy remains fixed");
        check(coast.rooms().size() == 23 && path(coast, "h1", "b1") && path(coast, "l1", "b1")
                && path(coast, "g4", "c2") && path(coast, "v1", "r2"), coast);
        check(!DungeonRotation.historyKey(RiptideDungeon.BOSS, RiptideDungeon.VERSION).equals(
                DungeonRotation.historyKey(RiptideDungeon.BOSS, DungeonRotation.VERSION)), "Riptide uses a separate catalogue");
        check(DungeonRotation.historyKey(MoonwatchDungeon.BOSS, RiptideDungeon.VERSION).equals(
                DungeonRotation.historyKey(MoonwatchDungeon.BOSS, DungeonRotation.VERSION)), "Moonwatch keeps its history");
        var easy = canto.route(MoonwatchDungeon.BOSS, "easy", 45, 0).layout();
        check(easy.equals(canto.route(MoonwatchDungeon.BOSS, "easy", 87, 0).layout()), "Easy remains fixed");
        check(easy.rooms().size() == 23 && easy.rooms().get("d2").exits().containsValue("c1")
                && easy.rooms().get("g3").exits().containsValue("c2") && easy.rooms().get("v1").exits().containsValue("p5"), easy);
        check(path(easy, "o2", "c2") && path(easy, "a1", "r2"), "Moonwatch retreat and surface routes");
        check(DungeonRotation.key(OssuaryDungeon.WELL).equals(DungeonRotation.key(OssuaryDungeon.BOSS)), "One Ossuary history");
        var dir = Files.createTempDirectory("luna-layout-history-");
        var cursor = dir.resolve("cycle");
        try {
            int count = DungeonRotation.count(MoonwatchDungeon.BOSS);
            for (long ordinal = 0; ordinal <= count; ordinal++) {
                check(CantoDungeon.reserveOrdinal(cursor) == ordinal, "Persisted draw position after reopening");
            }
        } finally {
            Files.deleteIfExists(cursor);
            Files.deleteIfExists(dir.resolve("cycle.lock"));
            Files.delete(dir);
        }
        System.out.println("DUNGEON ROTATION PASS all route catalogues, 2 cycles per route, shared tier history, persistent draws and Moonwatch Easy");
    }

    private static void verify(String scenario, java.util.function.IntFunction<Layout> generate) {
        verify(scenario, DungeonRotation.VERSION, generate);
    }

    private static void verify(String scenario, int version, java.util.function.IntFunction<Layout> generate) {
        int count = DungeonRotation.count(scenario, version);
        for (int cycle = 0; cycle < 2; cycle++) {
            var layouts = new HashSet<>();
            for (int draw = 0; draw < count; draw++) {
                int variant = DungeonRotation.pick(scenario, draw % 2 == 0 ? "medium" : "hard", "test", cycle * count + draw, draw, version);
                var layout = generate.apply(variant);
                var graph = new TreeMap<String, Object>();
                for (var room : layout.rooms().values()) {
                    var exits = new TreeMap<String, Object>();
                    room.exits().forEach((direction, target) -> exits.put(direction.name(), layout.rooms().get(target).cell()));
                    graph.put(room.cell().toString(), List.of(room.template(), exits));
                }
                check(layouts.add(graph), scenario + " duplicate graph at draw " + draw + " (" + variant + ")");
                check(path(layout, layout.entry(), layout.objective()) && path(layout, layout.objective(), layout.extraction()),
                        scenario + " unreachable objective or exit at " + variant);
            }
            check(layouts.size() == count, scenario);
        }
        check(DungeonRotation.pick(scenario, "easy", "test", 19, 101) == 0, scenario);
    }

    private static boolean path(Layout layout, String from, String goal) {
        var visited = new HashSet<String>();
        var pending = new ArrayDeque<String>();
        pending.add(from);
        while (!pending.isEmpty()) {
            var room = pending.removeFirst();
            if (room.equals(goal)) return true;
            if (visited.add(room)) pending.addAll(layout.rooms().get(room).exits().values());
        }
        return false;
    }

    private static void check(boolean valid, Object detail) {
        if (!valid) throw new AssertionError(detail);
    }
}
