package lunadust.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.IntStream;
import lunadust.rules.DungeonGenerator.Direction;
import lunadust.rules.DungeonGenerator.Layout;
import lunadust.rules.DungeonGenerator.Room;

/** Draws every layout in a dungeon's catalogue once per cycle. The owner stores the draw ordinal. */
public final class DungeonRotation {
    public static final int VERSION = 9;
    static final int STANDARD_VARIANTS = 32;
    static final long SHIFT_MS = 120_000;
    static final long REINFORCEMENT_MS = 240_000;
    private static final List<Integer> ANNEX_BLOCKS = List.of(6, 2, 1, 1);

    public static String key(String scenario) {
        return OssuaryDungeon.WELL.equals(scenario) ? OssuaryDungeon.BOSS : scenario;
    }

    public static int currentVersion(String scenario) {
        return ProceduralDungeon.supports(scenario) || "canto1:quest_ruins".equals(scenario)
                ? CantoExpeditions.EXPLORE_AND_FIGHT : VERSION;
    }

    static int authoredVersion(String scenario) {
        if (TidewardenDungeon.BOSS.equals(scenario)) return TidewardenDungeon.VERSION;
        return RiptideDungeon.BOSS.equals(scenario) ? RiptideDungeon.VERSION : VERSION;
    }

    public static String historyKey(String scenario, int version) {
        if (version >= ProceduralDungeon.VERSION && ProceduralDungeon.supports(scenario)) return key(scenario) + ":" + ProceduralDungeon.VERSION;
        int authored = authoredVersion(scenario);
        return authored > VERSION && version >= authored ? scenario + ":" + authored : key(scenario);
    }

    public static int count(String scenario, int version) {
        if (version >= ProceduralDungeon.VERSION && ProceduralDungeon.supports(scenario)) return ProceduralDungeon.CATALOGUE_SIZE;
        if (TidewardenDungeon.BOSS.equals(scenario) && version >= TidewardenDungeon.VERSION) return TidewardenDungeon.VARIANTS;
        return RiptideDungeon.BOSS.equals(scenario) && version >= RiptideDungeon.VERSION ? RiptideDungeon.VARIANTS : count(scenario);
    }

    public static boolean tracksHistory(String tier) { return "medium".equals(tier) || "hard".equals(tier); }

    public static int count(String scenario) {
        String key = key(scenario);
        if (OssuaryDungeon.BOSS.equals(key)) return OssuaryDungeon.VARIANTS;
        return MoonwatchDungeon.BOSS.equals(key) ? MoonwatchDungeon.VARIANTS : STANDARD_VARIANTS;
    }

    public static int pick(String scenario, String tier, String owner, long ordinal, int randomSeed) {
        return pick(scenario, tier, owner, ordinal, randomSeed, VERSION);
    }

    public static int pick(String scenario, String tier, String owner, long ordinal, int randomSeed, int version) {
        int size = count(scenario, version);
        if ("easy".equals(tier) || tier == null) return 0;
        if (!tracksHistory(tier)) return Integer.remainderUnsigned(randomSeed, size);
        if (ordinal < 0) throw new IllegalArgumentException("Invalid dungeon history ordinal");
        long cycle = ordinal / size;
        var deck = new ArrayList<>(IntStream.range(0, size).boxed().toList());
        long seed = ((long) owner.hashCode() << 32) ^ historyKey(scenario, version).hashCode() ^ (cycle * 0x9E3779B97F4A7C15L);
        Collections.shuffle(deck, new Random(seed));
        return deck.get((int) (ordinal % size));
    }

    static <T> List<T> permutation(List<T> branches, int index) {
        var pool = new ArrayList<>(branches);
        var result = new ArrayList<T>();
        for (int block : ANNEX_BLOCKS.subList(4 - branches.size(), 4)) {
            result.add(pool.remove(index / block));
            index %= block;
        }
        return result;
    }

    static Map<String, String> shiftedAnnex(Layout layout, String room, Map<String, String> visible, long shift,
                                            List<String> sockets, List<String> roots, String entry) {
        var exits = new TreeMap<>(visible);
        if (entry != null && roots.contains(room)) exits.put("west", entry);
        int slot = sockets.indexOf(room);
        if (slot >= 0) {
            var other = sockets.get((slot + (int) (shift % sockets.size())) % sockets.size());
            exits.put("north", layout.rooms().get(other).exits().get(Direction.NORTH));
        }
        return exits;
    }

    static Map<String, String> rotateDoors(Map<String, String> exits, long shift) {
        if (exits.size() < 2) return exits;
        var sorted = new TreeMap<>(exits);
        var destinations = new ArrayList<>(sorted.values());
        Collections.rotate(destinations, -(int) (shift % destinations.size()));
        var values = destinations.iterator();
        sorted.replaceAll((direction, old) -> values.next());
        return sorted;
    }

    static void link(Map<String, Room> rooms, String from, Direction direction, String to) {
        var room = rooms.get(from);
        var exits = new java.util.EnumMap<Direction, String>(Direction.class);
        exits.putAll(room.exits());
        exits.put(direction, to);
        rooms.put(from, new Room(room.id(), room.cell(), room.kind(), room.template(), exits));
    }

    private DungeonRotation() {}
}
