package lunadust.runtime;

import static lunadust.rules.DungeonGenerator.Direction.EAST;
import static lunadust.rules.DungeonGenerator.Direction.NORTH;
import static lunadust.rules.DungeonGenerator.Direction.SOUTH;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import lunadust.rules.CommandRandom;
import lunadust.rules.DungeonGenerator.Cell;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Kind;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;
import lunadust.rules.Exploration;
import lunadust.content.ContentText;

/** The Canto I review generator. Only the approach can branch around a junction. */
final class CantoDungeon {
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<Cell, Room> at = new LinkedHashMap<>();
    private final Map<String, EnumMap<Direction, String>> doors = new LinkedHashMap<>();
    private final CommandRandom random;
    private final boolean tidal;
    private final String landmark;

    CantoDungeon(String region, String boss, int seed) {
        tidal = region.equals("tidecaves");
        landmark = switch (boss) {
            case "canto1:moonwatch_beast" -> "canto1:moonwatch_dial";
            case "canto1:tidewarden" -> "canto1:tidewarden_seep";
            case "canto1:tide_eye_matriarch" -> "canto1:tide_gauge";
            default -> "canto1:ossuary_vault";
        };
        random = new CommandRandom(seed ^ 0x36CC8D75 ^ region.hashCode(), 1);
    }

    Layout build(String bossStage) {
        var entry = place(0, new Cell(0, 0), Kind.ENTRY, name("ruin_gate", "tide_mouth"));
        var clue = step(entry, EAST, 5, Kind.PASSAGE, landmark);
        var bend = step(clue, random.below(2) == 0 ? NORTH : SOUTH, 10, Kind.PASSAGE, passage());
        var camp = step(bend, EAST, 6, Kind.PASSAGE, name("ruin_refuge", "tide_workshop"));
        var threshold = step(camp, random.below(3) == 0 ? (bend.cell().y() < 0 ? SOUTH : NORTH) : EAST,
                11, Kind.PASSAGE, passage());

        // A second way around the entrance leads through a hazard and a small cache.
        Direction side = bend.cell().y() < 0 ? SOUTH : NORTH;
        var hazard = step(entry, side, 7, Kind.PASSAGE, passage());
        var cache = step(hazard, EAST, 8, Kind.PASSAGE, passage());
        connect(cache, side.opposite(), clue);

        int beforeBoss = 13 + random.below(6);
        for (int id = 12; rooms.size() < beforeBoss; id++) {
            // Only the approach is present here. Pick an unused adjacent cell at a seeded frontier.
            var frontier = new ArrayList<Socket>();
            for (Room room : rooms.values()) {
                for (Direction direction : Direction.values()) {
                    Cell next = room.cell().step(direction);
                    if (!at.containsKey(next) && next.x() <= threshold.cell().x()) {
                        frontier.add(new Socket(room, direction));
                    }
                }
            }
            var socket = frontier.get(random.below(frontier.size()));
            var wing = step(socket.room(), socket.direction(), id == 12 ? 4 : id, Kind.PASSAGE, passage());
            for (Direction direction : Direction.values()) {
                var neighbor = at.get(wing.cell().step(direction));
                if (neighbor != null && !doors.get(wing.id()).containsKey(direction)
                        && doors.get(neighbor.id()).size() < 3 && random.below(4) == 0) {
                    connect(wing, direction, neighbor);
                    break;
                }
            }
        }
        var boss = step(threshold, EAST, 1, Kind.PASSAGE, bossStage);
        var goal = step(boss, EAST, 2, Kind.OBJECTIVE, name("ruin_reliquary", "tide_chamber"));
        step(goal, EAST, 3, Kind.EXTRACTION, name("ruin_escape", "tide_escape"));

        var finished = new LinkedHashMap<String, Room>();
        rooms.forEach((id, room) -> finished.put(id,
                new Room(id, room.cell(), room.kind(), room.template(), doors.get(id))));
        return new Layout("room-0", "room-2", "room-3", finished);
    }

    Map<String, Exploration.Feature> features() {
        String discovery = switch (landmark) {
            case "canto1:moonwatch_dial" -> "canto1:clue_moon_dial";
            case "canto1:tide_gauge" -> "canto1:clue_tide_marks";
            case "canto1:tidewarden_seep" -> "canto1:clue_rising_dust";
            default -> "canto1:clue_ossuary_roots";
        };
        var features = new LinkedHashMap<String, Exploration.Feature>();
        features.put("room-5", new Exploration.AuthoredEvent(discovery, 0));
        features.put("room-6", new Exploration.Camp());
        features.put("room-7", new Exploration.Trap(0, 4, 3));
        features.put("room-8", new Exploration.Treasure("canto1:dust_shard"));

        // Give the farther cul-de-sacs a reason to visit. The same props also dress ordinary rooms.
        var alcoves = rooms.values().stream()
                .filter(room -> Integer.parseInt(room.id().substring(5)) >= 13)
                .sorted(Comparator.comparingInt((Room room) -> doors.get(room.id()).size())
                        .thenComparingInt(room -> -Math.abs(room.cell().x()) - Math.abs(room.cell().y())))
                .toList();
        features.put(alcoves.get(0).id(), new Exploration.AuthoredEvent(
                name("clue_ruin_lintel", "clue_tide_shelter"), 0));
        features.put(alcoves.get(1).id(), new Exploration.Curio("lantern_oil", 0, "canto1:dust_shard"));
        features.put(alcoves.get(2).id(), new Exploration.Camp());
        return Map.copyOf(features);
    }

    static int roomSeed(int expeditionSeed, String room) {
        return expeditionSeed ^ Integer.rotateLeft(room.hashCode(), 11);
    }

    /** Allocate each seed once per local profile; the odd multiplier permutes all 32-bit values. */
    static IntSupplier localSeeds(Path cursor) {
        return () -> (int) reserveOrdinal(cursor) * 0x9E3779B1 + 0x6AB79621;
    }

    static synchronized long reserveOrdinal(Path cursor) {
        Path lock = cursor.resolveSibling(cursor.getFileName() + ".lock");
        try (var channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var held = channel.lock()) {
            long next = Files.exists(cursor) ? Long.parseLong(ContentText.read(cursor).strip()) : 0L;
            if (next < 0 || next == Long.MAX_VALUE) throw new IllegalStateException("Canto dungeon seeds exhausted");
            Path pending = Files.createTempFile(cursor.toAbsolutePath().getParent(), "canto-seed-", ".tmp");
            try {
                Files.writeString(pending, Long.toString(next + 1));
                Files.move(pending, cursor, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(pending);
            }
            return next;
        } catch (IOException error) {
            throw new UncheckedIOException("Could not reserve a Canto dungeon seed", error);
        }
    }

    private String passage() {
        return "canto1:" + (tidal
                ? List.of("tide_channel", "tide_basin", "tide_shelf", "tide_workshop")
                : List.of("ruin_gallery", "ruin_collapse", "ruin_cistern", "ruin_reliquary")).get(random.below(4));
    }

    private String name(String ruin, String tide) {
        return "canto1:" + (tidal ? tide : ruin);
    }

    private Room step(Room source, Direction direction, int id, Kind kind, String template) {
        var target = place(id, source.cell().step(direction), kind, template);
        connect(source, direction, target);
        return target;
    }

    private Room place(int id, Cell cell, Kind kind, String template) {
        var room = new Room("room-" + id, cell, kind, template, Map.of());
        if (at.putIfAbsent(cell, room) != null || rooms.putIfAbsent(room.id(), room) != null) {
            throw new IllegalStateException("Canto dungeon has a duplicate room: " + cell);
        }
        doors.put(room.id(), new EnumMap<>(Direction.class));
        return room;
    }

    private void connect(Room a, Direction direction, Room b) {
        doors.get(a.id()).put(direction, b.id());
        doors.get(b.id()).put(direction.opposite(), a.id());
    }

    private record Socket(Room room, Direction direction) {}
}
