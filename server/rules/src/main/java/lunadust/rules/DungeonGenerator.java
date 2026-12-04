package lunadust.rules;

import lunadust.content.ContentJson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lunadust.content.ContentText;

/** Builds a connected tree of authored room chunks for the first exploration loop. */
public final class DungeonGenerator {
    private static final int ROOM_COUNT = 15;
    private static final int GENERATION_DOMAIN = 0x4C554E41;
    private final Map<Kind, List<String>> templates;

    public DungeonGenerator(Map<Kind, List<String>> templates) {
        var copy = new EnumMap<Kind, List<String>>(Kind.class);
        var unique = new HashSet<String>();
        for (Kind kind : Kind.values()) {
            List<String> entries = templates.get(kind);
            if (entries == null || entries.isEmpty()) {
                throw new IllegalArgumentException("Missing room templates for " + kind);
            }
            for (String id : entries) {
                if (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}") || !unique.add(id)) {
                    throw new IllegalArgumentException("Invalid or duplicate room template ID: " + id);
                }
            }
            copy.put(kind, List.copyOf(entries));
        }
        this.templates = Map.copyOf(copy);
    }

    public static DungeonGenerator load(Path path) throws IOException {
        Object json = ContentJson.read(ContentText.read(path));
        if (!(json instanceof Map<?, ?> data) || data.size() != Kind.values().length) {
            throw new IllegalArgumentException("Expected one template list per room kind");
        }
        var templates = new EnumMap<Kind, List<String>>(Kind.class);
        for (Kind kind : Kind.values()) {
            Object value = data.get(kind.name().toLowerCase(Locale.ROOT));
            if (!(value instanceof List<?> entries) || !entries.stream().allMatch(String.class::isInstance)) {
                throw new IllegalArgumentException("Invalid room template list for " + kind);
            }
            templates.put(kind, entries.stream().map(String.class::cast).toList());
        }
        return new DungeonGenerator(templates);
    }

    public Layout generate(int seed, boolean includeSealed, boolean includeHidden) {
        var random = new CommandRandom(seed ^ GENERATION_DOMAIN, 1);
        var byCell = new LinkedHashMap<Cell, Draft>();
        Draft entry = create(byCell, new Cell(0, 0), Kind.ENTRY, random);
        Draft tail = entry;
        Draft objective = null;
        int routeLength = 8 + random.below(3);
        int objectiveIndex = routeLength - 2;
        var forward = Direction.values()[random.below(4)];
        var bend = Direction.values()[(forward.ordinal() + 1) % 4];
        for (int step = 1; step < routeLength; step++) {
            Kind kind = step == objectiveIndex ? Kind.OBJECTIVE
                    : step == routeLength - 1 ? Kind.EXTRACTION : Kind.PASSAGE;
            Direction direction = random.below(2) == 0 ? forward : bend;
            tail = attach(byCell, tail, direction, kind, random);
            if (kind == Kind.OBJECTIVE) {
                objective = tail;
            }
        }

        if (includeSealed) {
            addBranch(byCell, Kind.SEALED, random);
        }
        if (includeHidden) {
            addBranch(byCell, Kind.HIDDEN, random);
        }
        while (byCell.size() < ROOM_COUNT) {
            addBranch(byCell, Kind.PASSAGE, random);
        }

        var rooms = new LinkedHashMap<String, Room>();
        for (Draft draft : byCell.values()) {
            rooms.put(draft.id, new Room(draft.id, draft.cell, draft.kind, draft.template, draft.exits));
        }
        return new Layout(entry.id, objective.id, tail.id, rooms);
    }

    private void addBranch(LinkedHashMap<Cell, Draft> rooms, Kind kind, CommandRandom random) {
        var candidates = new ArrayList<Socket>();
        for (Draft source : rooms.values()) {
            if (source.kind == Kind.SEALED || source.kind == Kind.HIDDEN) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                if (!rooms.containsKey(source.cell.step(direction))) {
                    candidates.add(new Socket(source, direction));
                }
            }
        }
        var socket = candidates.get(random.below(candidates.size()));
        attach(rooms, socket.source(), socket.direction(), kind, random);
    }

    private Draft attach(Map<Cell, Draft> rooms, Draft source, Direction direction, Kind kind,
                         CommandRandom random) {
        var destination = create(rooms, source.cell.step(direction), kind, random);
        source.exits.put(direction, destination.id);
        destination.exits.put(direction.opposite(), source.id);
        return destination;
    }

    private Draft create(Map<Cell, Draft> rooms, Cell cell, Kind kind, CommandRandom random) {
        var variants = templates.get(kind);
        var room = new Draft("room-" + rooms.size(), cell, kind, variants.get(random.below(variants.size())));
        if (rooms.putIfAbsent(cell, room) != null) {
            throw new IllegalStateException("Dungeon generator tried to reuse a cell");
        }
        return room;
    }

    public enum Kind { ENTRY, PASSAGE, OBJECTIVE, EXTRACTION, SEALED, HIDDEN }

    public enum Direction {
        NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);
        private final int dx;
        private final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        public Direction opposite() {
            return values()[(ordinal() + 2) % 4];
        }

        public String exitId() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Cell(int x, int y) {
        public Cell step(Direction direction) {
            return new Cell(x + direction.dx, y + direction.dy);
        }
    }

    public record Room(String id, Cell cell, Kind kind, String template, Map<Direction, String> exits) {
        public Room {
            exits = Map.copyOf(exits);
        }
    }

    public record Layout(String entry, String objective, String extraction, Map<String, Room> rooms) {
        public Layout {
            rooms = Map.copyOf(rooms);
        }

        public Map<String, Map<String, String>> exitsByRoom() {
            var graph = new LinkedHashMap<String, Map<String, String>>();
            rooms.forEach((id, room) -> {
                var exits = new LinkedHashMap<String, String>();
                room.exits.forEach((direction, target) -> exits.put(direction.exitId(), target));
                graph.put(id, Map.copyOf(exits));
            });
            return Map.copyOf(graph);
        }
    }

    private record Socket(Draft source, Direction direction) {}

    private static final class Draft {
        private final String id;
        private final Cell cell;
        private final Kind kind;
        private final String template;
        private final Map<Direction, String> exits = new EnumMap<>(Direction.class);

        private Draft(String id, Cell cell, Kind kind, String template) {
            this.id = id;
            this.cell = cell;
            this.kind = kind;
            this.template = template;
        }
    }
}
