package lunadust.content;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Loads the authoritative catalogue used by the rules runtime. */
public final class ContentCatalog {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");

    public final String hash;
    public final String entryRoom;
    public final String partyMember;
    public final Map<String, Unit> characters;
    public final Map<String, Unit> enemies;
    public final Map<String, Skill> skills;
    public final Map<String, Status> statuses;
    public final Map<String, Room> rooms;

    private ContentCatalog(byte[] bytes, Map<?, ?> root) {
        fields(root, "format", "entry_room", "party_member", "characters", "enemies", "skills", "statuses", "rooms");
        if (!"luna-content-v1".equals(root.get("format"))) {
            throw new IllegalArgumentException("Unsupported content format");
        }
        hash = sha256(bytes);
        entryRoom = id(root.get("entry_room"));
        partyMember = id(root.get("party_member"));
        characters = table(root.get("characters"), ContentCatalog::parseUnit);
        enemies = table(root.get("enemies"), ContentCatalog::parseUnit);
        skills = table(root.get("skills"), ContentCatalog::parseSkill);
        statuses = table(root.get("statuses"), ContentCatalog::parseStatus);
        rooms = table(root.get("rooms"), ContentCatalog::parseRoom);
        validateReferences();
    }

    public static ContentCatalog load(Path source) throws IOException {
        byte[] bytes = Files.readAllBytes(source);
        String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        return new ContentCatalog(bytes, object(ContentJson.read(text)));
    }

    private void validateReferences() {
        requireRef(characters, partyMember);
        exactCoverage(characters, Set.of(partyMember), "character");
        requireRef(rooms, entryRoom);
        var visited = new HashSet<String>();
        var usedEnemies = new HashSet<String>();
        var pending = new ArrayDeque<String>();
        pending.add(entryRoom);
        visited.add(entryRoom);
        while (!pending.isEmpty()) {
            var room = rooms.get(pending.removeFirst());
            for (String foe : room.enemyIds()) {
                requireRef(enemies, foe);
                usedEnemies.add(foe);
            }
            for (String destination : room.exits().values()) {
                requireRef(rooms, destination);
                if (visited.add(destination)) {
                    pending.add(destination);
                }
            }
        }
        exactCoverage(rooms, visited, "room");
        exactCoverage(enemies, usedEnemies, "enemy");

        var usedSkills = new HashSet<String>();
        for (var units : List.of(characters, enemies)) {
            for (Unit unit : units.values()) {
                for (String skill : unit.skillIds()) {
                    requireRef(skills, skill);
                    usedSkills.add(skill);
                }
            }
        }
        exactCoverage(skills, usedSkills, "skill");
        var usedStatuses = new HashSet<String>();
        for (Skill skill : skills.values()) {
            for (String status : skill.statusIds()) {
                requireRef(statuses, status);
                usedStatuses.add(status);
            }
        }
        exactCoverage(statuses, usedStatuses, "status");
    }

    private static Unit parseUnit(Object raw) {
        var unit = object(raw);
        fields(unit, "max_hp", "accuracy", "dodge", "crit", "prot", "deathblow_resist",
                "damage_min", "damage_max", "skill_ids");
        int minimum = number(unit, "damage_min", 0, 10000);
        int maximum = number(unit, "damage_max", minimum, 10000);
        var skills = ids(unit.get("skill_ids"));
        if (skills.isEmpty()) {
            throw new IllegalArgumentException("A unit needs at least one skill");
        }
        return new Unit(number(unit, "max_hp", 1, 10000), percent(unit, "accuracy"), percent(unit, "dodge"),
                percent(unit, "crit"), percent(unit, "prot"), percent(unit, "deathblow_resist"),
                minimum, maximum, skills);
    }

    private static Skill parseSkill(Object raw) {
        var skill = object(raw);
        fields(skill, "target_side", "accuracy_bonus", "crit_bonus", "damage_percent", "status_ids");
        String side = id(skill.get("target_side"));
        if (!side.equals("enemy") && !side.equals("ally")) {
            throw new IllegalArgumentException("Unknown skill target side: " + side);
        }
        return new Skill(side, number(skill, "accuracy_bonus", -100, 100),
                number(skill, "crit_bonus", -100, 100), number(skill, "damage_percent", 0, 500),
                ids(skill.get("status_ids")));
    }

    private static Status parseStatus(Object raw) {
        var status = object(raw);
        fields(status, "duration_turns");
        return new Status(number(status, "duration_turns", 1, 20));
    }

    private static Room parseRoom(Object raw) {
        var room = object(raw);
        fields(room, "exits", "enemy_ids");
        return new Room(table(room.get("exits"), ContentCatalog::id), ids(room.get("enemy_ids")));
    }

    private static Map<?, ?> object(Object value) {
        if (value instanceof Map<?, ?> result) {
            return result;
        }
        throw new IllegalArgumentException("Expected an object");
    }

    private static <T> Map<String, T> table(Object value, Function<Object, T> decode) {
        var entries = new LinkedHashMap<String, T>();
        object(value).forEach((key, row) -> entries.put(id(key), decode.apply(row)));
        return Map.copyOf(entries);
    }

    private static void fields(Map<?, ?> value, String... keys) {
        if (!value.keySet().equals(Set.of(keys))) {
            throw new IllegalArgumentException("Wrong fields: " + value.keySet());
        }
    }

    private static String id(Object value) {
        if (value instanceof String text && ID.matcher(text).matches()) {
            return text;
        }
        throw new IllegalArgumentException("Invalid content ID: " + value);
    }

    private static List<String> ids(Object value) {
        if (!(value instanceof List<?> items)) {
            throw new IllegalArgumentException("Expected an array of IDs");
        }
        var result = items.stream().map(ContentCatalog::id).toList();
        if (new HashSet<>(result).size() != result.size()) {
            throw new IllegalArgumentException("Duplicate IDs in collection");
        }
        return result;
    }

    private static int percent(Map<?, ?> record, String field) {
        return number(record, field, 0, 100);
    }

    private static int number(Map<?, ?> record, String field, int min, int max) {
        if (record.get(field) instanceof Long value && value >= min && value <= max) {
            return value.intValue();
        }
        throw new IllegalArgumentException("Out-of-range or non-integer content field " + field);
    }

    private static void requireRef(Map<String, ?> table, String key) {
        if (!table.containsKey(key)) {
            throw new IllegalArgumentException("Missing content ID: " + key);
        }
    }

    private static void exactCoverage(Map<String, ?> table, Set<String> used, String category) {
        if (!table.keySet().equals(used)) {
            var extra = new HashSet<>(table.keySet());
            extra.removeAll(used);
            throw new IllegalArgumentException("Orphan " + category + " IDs: " + extra);
        }
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
        }
    }

    public record Unit(int maxHp, int accuracy, int dodge, int crit, int prot, int deathblowResistance,
                       int damageMin, int damageMax, List<String> skillIds) {}
    public record Skill(String targetSide, int accuracyBonus, int critBonus, int damagePercent,
                         List<String> statusIds) {}
    public record Status(int durationTurns) {}
    public record Room(Map<String, String> exits, List<String> enemyIds) {}
}
