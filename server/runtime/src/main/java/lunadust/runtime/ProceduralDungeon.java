package lunadust.runtime;

import static lunadust.rules.DungeonGenerator.Direction.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import lunadust.rules.DungeonGenerator.Cell;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Kind;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;

/** Builds passages between authored quest landmarks and supplies the floor mask for rendering and movement. */
final class ProceduralDungeon {
    static final int VERSION = 12;
    static final int VARIANTS = 4096;
    private static final Set<String> LANDMARKS = Set.of("b1", "b2", "v1", "c1", "c2", "x2", "r2");
    private static final Map<String, List<String>> INSERTIONS = Map.of(
            OssuaryDungeon.BOSS, List.of("a1", "a2", "w1", "e1", "l1", "l2"),
            MoonwatchDungeon.BOSS, List.of("a1", "a3", "d1", "d4", "g1", "r1"),
            RiptideDungeon.BOSS, List.of("a1", "a2", "h1", "l1", "g1", "r1"),
            TidewardenDungeon.BOSS, List.of("a1", "a2", "n1", "w1", "g1", "r1"));

    // Each ordinal addresses a physically distinct floor mask. A duplicate would break the history guarantee.
    static final int CATALOGUE_SIZE = validateEntryCatalogue();

    static boolean supports(String scenario) {
        return OssuaryDungeon.WELL.equals(scenario) || INSERTIONS.containsKey(scenario);
    }

    static CantoExpeditions.Route extend(CantoExpeditions.Route route, int variant, boolean shifting) {
        var layout = route.layout();
        var rooms = new HashMap<>(layout.rooms());
        var sites = INSERTIONS.get(route.boss());
        for (int segment = 0; segment < 2; segment++) {
            int roll = segment == 0 ? variant : variant / 9;
            String at = sites.get(segment * 3 + roll % 3);
            addPassage(rooms, at, "gen_" + segment + "_", shifting ? 2 : roll / 3 % 3);
        }
        return new CantoExpeditions.Route(route.boss(), new Layout(layout.entry(), layout.objective(), layout.extraction(), rooms),
                route.light(), route.features(), route.formations(), VERSION);
    }

    private static void addPassage(Map<String, Room> rooms, String at, String prefix, int shape) {
        var origin = rooms.get(at);
        String goal = origin.exits().get(EAST);
        String family = origin.template().substring(0, origin.template().lastIndexOf('.') + 1);
        int x = origin.cell().x();
        int y = rooms.values().stream().mapToInt(room -> room.cell().y()).max().orElseThrow() + 1;
        String junction = prefix + "junction";
        DungeonRotation.link(rooms, at, EAST, junction);
        Map<Direction, String> connections;
        if (shape == 0) {
            connections = Map.of(EAST, goal);
        } else if (shape == 1) {
            String turn = prefix + "turn";
            connections = Map.of(NORTH, turn);
            rooms.put(turn, passage(turn, family, x, y + 1, Map.of(EAST, goal)));
        } else {
            String north = prefix + "north", east = prefix + "east";
            connections = Map.of(NORTH, north, EAST, east);
            rooms.put(north, passage(north, family, x - 1, y + 1, Map.of(SOUTH, goal)));
            rooms.put(east, passage(east, family, x + 1, y + 1, Map.of(EAST, goal)));
        }
        rooms.put(junction, passage(junction, family, x, y, connections));
    }

    private static Room passage(String id, String family, int x, int y, Map<Direction, String> exits) {
        return new Room(id, new Cell(x, y), Kind.PASSAGE, family + "proc_passage", exits);
    }

    static Map<String, String> shiftingPassage(String room, Map<String, String> exits, long phase) {
        if (!room.endsWith("_junction") || exits.size() != 2) return exits;
        String open = phase % 2 == 0 ? "north" : "east";
        return Map.of(open, exits.get(open));
    }

    static boolean generated(Room room) { return !LANDMARKS.contains(room.id()); }

    static Map<String, Object> plan(Room room, int variant, long epoch, Set<String> activeExits) {
        return build(room, variant, epoch, activeExits, null);
    }

    static Map<String, Object> travelPlan(Room room, int variant, long epoch, Set<String> activeExits, String tier) {
        return build(room, variant, "hell".equals(tier) ? epoch : 0, activeExits, tier);
    }

    private static Map<String, Object> build(Room room, int variant, long epoch, Set<String> activeExits, String travelTier) {
        boolean entry = room.kind() == Kind.ENTRY;
        var random = new Random(variant * 0x6A09E667L ^ ((long) room.template().hashCode() << 32) ^ room.id().hashCode() ^ (epoch * 0x9E3779B97F4A7C15L));
        var grid = entry ? entryGrid(variant) : new Grid(23 + 2 * random.nextInt(4), 15 + 2 * random.nextInt(3));
        int centerY = grid.height() / 2;
        int centerX = grid.width() / 2;
        var left = new Cell(6, entry ? centerY : centerY + random.nextInt(5) - 2);
        var right = new Cell(grid.width() - 7, entry ? centerY : centerY + random.nextInt(5) - 2);
        var middle = new Cell(centerX, centerY);
        if (!entry) {
            int leftHalf = 2 + random.nextInt(3);
            int rightHalf = 2 + random.nextInt(3);
            grid.box(left.x() - leftHalf, left.y() - 2, left.x() + leftHalf, left.y() + 2);
            grid.box(right.x() - rightHalf, right.y() - 2, right.x() + rightHalf, right.y() + 2);
            grid.connect(left, middle, random.nextBoolean());
            grid.connect(middle, right, random.nextBoolean());
            var bend = new Cell(centerX + random.nextInt(5) - 2, random.nextBoolean() ? 3 : grid.height() - 4);
            grid.box(bend.x() - 2, bend.y() - 1, bend.x() + 2, bend.y() + 1);
            grid.connect(left, bend, true);
            if (random.nextBoolean() || room.id().endsWith("_junction")) grid.connect(bend, right, false);
            // On Hard a narrow gallery runs behind the far wall. On Hell its return
            // opens into a different wing when the authority changes the room epoch.
            if ("hard".equals(travelTier) || "hell".equals(travelTier)) {
                int y = bend.y() < centerY ? grid.height() - 3 : 1;
                int west = left.x() - 2;
                int east = right.x() + 2;
                if ("hell".equals(travelTier)) {
                    if ((epoch & 1) == 0) east = centerX + 1;
                    else west = centerX - 1;
                }
                grid.gallery(west, east, y, left.y(), right.y());
            }

            if (room.template().contains("riptide") || room.template().contains("grotto")) grid.fillPools();
        }
        // This approach lands in the western chamber. Its footprint is also the entry catalogue fingerprint.
        var spawn = new Cell(2, centerY);
        if (!entry) grid.connect(spawn, left, true);
        var doors = new TreeMap<String, List<Integer>>();
        for (Direction direction : Direction.values()) {
            if (!room.exits().containsKey(direction)) continue;
            var position = switch (direction) {
                case EAST -> new Cell(grid.width() - 2, entry ? centerY : right.y());
                case WEST -> new Cell(1, left.y());
                case NORTH -> new Cell(centerX, 1);
                case SOUTH -> new Cell(centerX, grid.height() - 2);
            };
            if (!entry) grid.connect(position, direction == WEST ? left : direction == EAST ? right : middle, direction != SOUTH);
            String key = direction.name().toLowerCase(Locale.ROOT);
            if (activeExits.contains(key)) doors.put(key, point(position));
        }
        if (travelTier != null) {
            if ("hard".equals(travelTier) || "hell".equals(travelTier)) {
                // Leave a continuous aisle around each pier and keep the eastern encounter clear.
                grid.pier(left.x() - 1, left.y(), left.x(), left.y());
                grid.pier(right.x() + 1, right.y(), right.x() + 2, right.y());
            }
            if ("hell".equals(travelTier)) {
                // The central crossing bends around the same masonry, changing sides on re-entry.
                int side = ((variant ^ epoch ^ room.id().hashCode()) & 1) == 0 ? 1 : -1;
                int outer = centerY + 4 * side;
                grid.box(centerX - 3, Math.min(outer, centerY), centerX + 3, Math.max(outer, centerY));
                if (entry) {
                    // Only the entry has no north/south branches to preserve.
                    grid.block(centerX - 1, centerY - 1, centerX + 1, centerY + 1);
                } else {
                    grid.pier(centerX - 1, centerY - 1, centerX + 1, centerY + 1);
                }
            }
            return Map.of("rows", grid.rows(), "doors", doors, "spawn", point(spawn), "foe", point(right),
                    "stations", List.of(), "relays", List.of(), "resonators", List.of(), "current", List.of());
        }
        return Map.of("rows", grid.rows(), "doors", doors, "spawn", point(spawn),
                "stations", List.of(point(left), point(right), point(middle)),
                "relays", List.of(point(middle), point(left), point(right)),
                "resonators", List.of(point(right), point(middle), point(left)),
                "current", List.of(point(new Cell(left.x() + 1, left.y() - 1)), point(new Cell(right.x() - 1, right.y() + 1))),
                "foe", point(right));
    }

    private static List<Integer> point(Cell cell) { return List.of(cell.x(), cell.y()); }

    private static Grid entryGrid(int variant) {
        int width = 23 + 2 * (variant & 3);
        int height = 13 + 2 * (variant >>> 2 & 3);
        int y = height / 2;
        var grid = new Grid(width, height);
        grid.box(1, y - 1, width - 2, y + 1);
        // Four independently sized side chambers project off the main route.
        grid.box(3, y - 2 - (variant >>> 4 & 3), 7, y - 1);
        grid.box(width - 8, y - 2 - (variant >>> 6 & 3), width - 4, y - 1);
        grid.box(4, y + 1, 8, y + 2 + (variant >>> 8 & 3));
        grid.box(width - 9, y + 1, width - 5, y + 2 + (variant >>> 10 & 3));
        return grid;
    }

    private static int validateEntryCatalogue() {
        var signatures = new HashSet<List<String>>();
        for (int variant = 0; variant < VARIANTS; variant++) {
            if (!signatures.add(entryGrid(variant).rows())) throw new IllegalStateException("Duplicate procedural floor plan");
        }
        return signatures.size();
    }

    private record Grid(char[][] cells) {
        Grid(int width, int height) {
            this(new char[height][width]);
            for (char[] row : cells) Arrays.fill(row, '#');
        }
        int width() { return cells[0].length; }
        int height() { return cells.length; }

        void box(int x1, int y1, int x2, int y2) {
            for (int y = Math.max(1, y1); y <= Math.min(height() - 2, y2); y++) {
                Arrays.fill(cells[y], Math.max(1, x1), Math.min(width() - 1, x2 + 1), '.');
            }
        }

        void connect(Cell a, Cell b, boolean acrossFirst) {
            var bend = acrossFirst ? new Cell(b.x(), a.y()) : new Cell(a.x(), b.y());
            carve(a, bend);
            carve(bend, b);
        }

        void pier(int x1, int y1, int x2, int y2) {
            box(x1 - 1, y1 - 1, x2 + 1, y2 + 1);
            block(x1, y1, x2, y2);
        }

        void gallery(int west, int east, int y, int leftY, int rightY) {
            box(west, y, east, y + 1);
            box(west, Math.min(y, leftY), west + 1, Math.max(y, leftY));
            box(east - 1, Math.min(y, rightY), east, Math.max(y, rightY));
        }

        void block(int x1, int y1, int x2, int y2) {
            for (int y = y1; y <= y2; y++) Arrays.fill(cells[y], x1, x2 + 1, '#');
        }

        private void carve(Cell a, Cell b) {
            box(Math.min(a.x(), b.x()) - 1, Math.min(a.y(), b.y()) - 1,
                    Math.max(a.x(), b.x()) + 1, Math.max(a.y(), b.y()) + 1);
        }

        void fillPools() {
            for (int y = 2; y < height() - 2; y++) {
                for (int x = 3; x < width() - 3; x++) {
                    if (cells[y][x] == '#' && (cells[y][x - 1] == '.' || cells[y][x + 1] == '.')
                            && (cells[y - 1][x] == '.' || cells[y + 1][x] == '.')) cells[y][x] = '~';
                }
            }
        }

        List<String> rows() {
            var rows = new ArrayList<String>();
            for (char[] row : cells) rows.add(new String(row));
            return List.copyOf(rows);
        }
    }

    private ProceduralDungeon() {}
}
