package lunadust.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lunadust.rules.Exploration;
import lunadust.content.ContentJson;
import lunadust.rules.CommandRandom;
import lunadust.rules.DungeonGenerator.Cell;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Kind;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;
import lunadust.content.ContentText;

/** Versioned local review layouts. Geometry and patrol selection have independent seed streams. */
record CantoExpeditionGrammar(int version, Map<String, Profile> regions) {
    private static final int LAYOUT_DOMAIN = 0x19B4DE;
    private static final String BOSS = "@boss";

    static CantoExpeditionGrammar load(Path path) throws IOException {
        if (!(ContentJson.read(ContentText.read(path)) instanceof Map<?, ?> document)
                || !(document.get("regions") instanceof Map<?, ?> raw)) {
            throw new IllegalArgumentException("Invalid Canto I expedition grammar");
        }
        int version = switch (String.valueOf(document.get("format"))) {
            case "canto1-expedition-v2" -> 2;
            case "canto1-expedition-v3" -> 3;
            default -> throw new IllegalArgumentException("Unknown Canto I expedition grammar format");
        };
        var regions = new HashMap<String, Profile>();
        for (var item : raw.entrySet()) {
            String region = (String) item.getKey();
            var definition = (Map<?, ?>) item.getValue();
            if (version == 2) {
                regions.put(region, new Profile(List.of(readRegion(region, definition)), Map.of(), Map.of()));
                continue;
            }
            var layouts = new ArrayList<Region>();
            for (Object row : (List<?>) definition.get("layouts")) {
                layouts.add(readRegion(region, (Map<?, ?>) row));
            }
            var options = new HashMap<String, List<String>>();
            ((Map<?, ?>) definition.get("options")).forEach((id, candidates) -> options.put((String) id,
                    ((List<?>) candidates).stream().map(String.class::cast).toList()));
            var features = new HashMap<String, String>();
            ((Map<?, ?>) definition.get("features")).forEach((id, kind) -> features.put((String) id, (String) kind));
            var profile = new Profile(List.copyOf(layouts), Map.copyOf(options), Map.copyOf(features));
            profile.validate(region);
            regions.put(region, profile);
        }
        return new CantoExpeditionGrammar(version, Map.copyOf(regions));
    }

    private static Region readRegion(String region, Map<?, ?> definition) {
        var rooms = new HashMap<String, Chunk>();
        for (Object value : (List<?>) definition.get("rooms")) {
            var row = (List<?>) value;
            var id = (String) row.get(0);
            var cell = new Cell(Math.toIntExact((Long) row.get(1)), Math.toIntExact((Long) row.get(2)));
            var kind = Kind.valueOf(((String) row.get(3)).toUpperCase(Locale.ROOT));
            var chunk = new Chunk(cell, kind, (String) row.get(4), new EnumMap<>(Direction.class));
            if (rooms.put(id, chunk) != null) throw invalid(region, "duplicate room " + id);
        }
        var used = new HashSet<Cell>();
        for (Chunk room : rooms.values()) {
            if (!used.add(room.cell())) throw invalid(region, "chunk overlap at " + room.cell());
        }
        for (Object link : (List<?>) definition.get("links")) {
            var edge = (List<?>) link;
            var from = (String) edge.get(0);
            var to = (String) edge.get(1);
            var a = rooms.get(from);
            var b = rooms.get(to);
            if (a == null || b == null) throw invalid(region, "unknown socket target " + edge);
            var direction = directionBetween(a.cell(), b.cell());
            if (direction == null || a.exits().putIfAbsent(direction, to) != null
                    || b.exits().putIfAbsent(direction.opposite(), from) != null) {
                throw invalid(region, "non-adjacent or reused socket " + edge);
            }
        }
        var validated = new Region(Map.copyOf(rooms));
        validated.validate(region);
        return validated;
    }

    Layout generate(String region, String bossTemplate, int seed) {
        if (!regions.containsKey(region)) throw invalid(region, "missing region");
        var profile = regions.get(region);
        var topology = new CommandRandom(seed ^ LAYOUT_DOMAIN, 1);
        boolean flip = topology.below(2) == 1; // Retain the v2 stream for existing review traces.
        var regionLayout = profile.layouts().get(topology.below(profile.layouts().size()));
        var rooms = new HashMap<String, Room>();
        regionLayout.chunks().forEach((id, chunk) -> {
            var cell = flip ? new Cell(chunk.cell().x(), -chunk.cell().y()) : chunk.cell();
            var exits = new EnumMap<Direction, String>(Direction.class);
            chunk.exits().forEach((direction, to) -> exits.put(flip ? reflect(direction) : direction, to));
            String template = BOSS.equals(chunk.template()) ? bossTemplate : chunk.template();
            var candidates = profile.options().get(id);
            if (candidates != null) {
                var material = new CommandRandom(seed ^ 0x4F19C7AB ^ id.hashCode(), 1);
                template = candidates.get(material.below(candidates.size()));
            }
            rooms.put(id, new Room(id, cell, chunk.kind(), template, exits));
        });
        return new Layout("room-0", "room-2", "room-3", rooms);
    }

    Map<String, Exploration.Feature> features(String region) {
        var result = new HashMap<String, Exploration.Feature>();
        regions.get(region).features().forEach((room, kind) -> result.put(room, switch (kind) {
            case "landmark" -> new Exploration.AuthoredEvent("canto1:" + region + "_landmark", 0);
            case "camp" -> new Exploration.Camp();
            case "hazard" -> new Exploration.Trap(0, 4, 3);
            case "resource" -> new Exploration.Treasure("canto1:dust_shard");
            default -> throw invalid(region, "invalid feature " + kind);
        }));
        return result;
    }

    record Profile(List<Region> layouts, Map<String, List<String>> options, Map<String, String> features) {
        void validate(String name) {
            if (layouts.size() < 2) throw invalid(name, "expected multiple layouts");
            var reserved = Set.of("room-0", "room-1", "room-2", "room-3", "room-4");
            var ids = layouts.getFirst().chunks().keySet();
            for (Region layout : layouts) {
                if (!layout.chunks().keySet().equals(ids)) throw invalid(name, "layout changes stable room IDs");
            }
            if (options.entrySet().stream().anyMatch(row -> !ids.contains(row.getKey())
                    || reserved.contains(row.getKey()) || row.getValue().isEmpty())) {
                throw invalid(name, "invalid template options");
            }
            features.forEach((id, kind) -> {
                if (!ids.contains(id) || reserved.contains(id)
                        || !Set.of("landmark", "camp", "hazard", "resource").contains(kind)) {
                    throw invalid(name, "invalid feature role " + id);
                }
                for (Region layout : layouts) {
                    boolean beforeBoss = layout.reachableWithout(List.of("room-1")).contains(id);
                    if (Set.of("landmark", "camp").contains(kind) && !beforeBoss
                            || kind.equals("hazard") && layout.chunks().get(id).exits().size() < 2) {
                        throw invalid(name, "invalid pacing for " + id);
                    }
                }
            });
        }
    }

    private static Direction reflect(Direction direction) {
        return switch (direction) {
            case NORTH -> Direction.SOUTH;
            case SOUTH -> Direction.NORTH;
            case EAST, WEST -> direction;
        };
    }

    private static Direction directionBetween(Cell from, Cell to) {
        for (Direction direction : Direction.values()) {
            if (from.step(direction).equals(to)) return direction;
        }
        return null;
    }

    private static IllegalArgumentException invalid(String region, String detail) {
        return new IllegalArgumentException("Invalid Canto I " + region + " layout: " + detail);
    }

    record Region(Map<String, Chunk> chunks) {
        void validate(String name) {
            var roles = Map.of("room-0", Kind.ENTRY, "room-1", Kind.PASSAGE, "room-2", Kind.OBJECTIVE,
                    "room-3", Kind.EXTRACTION, "room-4", Kind.PASSAGE);
            for (var role : roles.entrySet()) {
                var chunk = chunks.get(role.getKey());
                if (chunk == null || chunk.kind() != role.getValue()) throw invalid(name, "missing " + role);
            }
            for (var entry : chunks.entrySet()) {
                if (BOSS.equals(entry.getValue().template()) != "room-1".equals(entry.getKey())) {
                    throw invalid(name, "the boss template must be owned by room-1");
                }
            }
            var boss = chunks.get("room-1");
            if (!boss.exits().keySet().equals(Set.of(Direction.WEST, Direction.EAST))) {
                throw invalid(name, "the painted boss stage needs west and east sockets");
            }
            if (reachableWithout(List.of()).size() != chunks.size()) {
                throw invalid(name, "unreachable chunks");
            }
            var beforeBoss = reachableWithout(List.of("room-1"));
            if (beforeBoss.contains("room-2") || beforeBoss.contains("room-3")) {
                throw invalid(name, "boss can be bypassed");
            }
            if (reachableWithout(List.of("room-2")).contains("room-3")) {
                throw invalid(name, "extraction bypasses objective");
            }
        }

        private HashSet<String> reachableWithout(List<String> blocked) {
            var pending = new ArrayDeque<String>();
            var seen = new HashSet<String>();
            pending.add("room-0");
            seen.add("room-0");
            while (!pending.isEmpty()) {
                for (String next : chunks.get(pending.removeFirst()).exits().values()) {
                    if (!blocked.contains(next) && seen.add(next)) pending.addLast(next);
                }
            }
            return seen;
        }
    }

    record Chunk(Cell cell, Kind kind, String template, Map<Direction, String> exits) {}
}
