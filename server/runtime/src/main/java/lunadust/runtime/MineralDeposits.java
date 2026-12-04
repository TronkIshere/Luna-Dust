package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.Exploration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lunadust.content.ContentText;

/** Authored room anchors and the per-expedition allocation of each deposit. */
final class MineralDeposits {
    static final int STASH_STACK_SIZE = 99;
    private static final String MOONDEW = "canto1:mineral_moondew_stone";
    private static final int MOONDEW_LIFETIME = 3;
    private static final Set<String> TIERS = Set.of("easy", "medium", "hard", "hell");
    private static final MineralDeposits EMPTY = new MineralDeposits(Map.of());
    private final Map<String, List<Source>> rooms;

    private record Source(String mineral, int minimum, int maximum, Set<String> tiers, boolean requiresEvidence, int lightBelow) {}

    record Deposit(String id, String mineral, int quantity) {}

    private MineralDeposits(Map<String, List<Source>> rooms) {
        this.rooms = Map.copyOf(rooms);
    }

    static MineralDeposits load(Path path) throws IOException {
        if (!Files.isRegularFile(path)) return EMPTY;
        if (!(ContentJson.read(ContentText.read(path)) instanceof Map<?, ?> data)
                || !"canto1-minerals-v1".equals(data.get("format"))
                || !(data.get("minerals") instanceof List<?> values) || values.isEmpty()) {
            throw new IllegalArgumentException("Invalid mineral catalogue: " + path);
        }
        var ids = new HashSet<String>();
        var rooms = new HashMap<String, List<Source>>();
        for (Object value : values) {
            if (!(value instanceof Map<?, ?> row)
                    || !(row.get("id") instanceof String id) || !id.matches("canto1:mineral_[a-z][a-z_]*") || !ids.add(id)
                    || !(row.get("quantity") instanceof List<?> limits) || limits.size() != 2
                    || !(limits.getFirst() instanceof Long minimum) || !(limits.getLast() instanceof Long maximum)
                    || minimum < 1 || maximum < minimum || maximum > Exploration.MINERAL_STACK_SIZE
                    || !(row.get("rooms") instanceof List<?> anchors) || anchors.isEmpty()) {
                throw new IllegalArgumentException("Invalid mineral entry: " + value);
            }
            Set<String> tiers = TIERS;
            if (row.containsKey("tiers")) {
                if (!(row.get("tiers") instanceof List<?> chosen) || chosen.isEmpty() || !TIERS.containsAll(chosen)) {
                    throw new IllegalArgumentException("Invalid mineral difficulty: " + id);
                }
                tiers = Set.copyOf(chosen.stream().map(String.class::cast).toList());
            }
            if (row.containsKey("requires_evidence") && !(row.get("requires_evidence") instanceof Boolean)) {
                throw new IllegalArgumentException("Invalid mineral evidence gate: " + id);
            }
            int lightBelow = 101;
            if (row.containsKey("light_below")) {
                if (!(row.get("light_below") instanceof Long limit) || limit < 1 || limit > 100) {
                    throw new IllegalArgumentException("Invalid mineral light gate: " + id);
                }
                lightBelow = limit.intValue();
            }
            var source = new Source(id, minimum.intValue(), maximum.intValue(), tiers,
                    Boolean.TRUE.equals(row.get("requires_evidence")), lightBelow);
            var seen = new HashSet<String>();
            for (Object anchor : anchors) {
                if (!(anchor instanceof String room) || !room.matches("canto1:(ossuary|moonwatch|riptide|warden_grotto)\\.[a-z][1-9][0-9]*")
                        || !seen.add(room)) throw new IllegalArgumentException("Invalid mineral room for " + id + ": " + anchor);
                rooms.computeIfAbsent(room, ignored -> new ArrayList<>()).add(source);
            }
        }
        rooms.replaceAll((room, sources) -> List.copyOf(sources));
        return new MineralDeposits(rooms);
    }

    List<Deposit> available(String room, String tier, int seed, boolean hasEvidence, int light) {
        return rooms.getOrDefault(room, List.of()).stream()
                .filter(source -> source.tiers().contains(tier) && (!source.requiresEvidence() || hasEvidence)
                        && light < source.lightBelow())
                .map(source -> {
                    String id = room + ":" + source.mineral();
                    int quantity = source.minimum() + Math.floorMod(31L * seed + id.hashCode(),
                            source.maximum() - source.minimum() + 1);
                    return new Deposit(id, source.mineral(), quantity);
                }).toList();
    }

    record Claim(Map<Long, Integer> remaining) {
        Claim { remaining = Map.copyOf(remaining); }
    }

    record Harvest(Claim claim, Map<Long, Integer> collected, Long nextOddRecipient) {}

    /**
     * Allocate an unopened deposit once. A later visit can only claim the requester's reserved share.
     * A failed pickup produces no mutation, including when both packs are full.
     */
    static Harvest collect(Deposit deposit, Claim previous, long actor, Map<Long, Integer> capacity, Long oddRecipient) {
        var remaining = new HashMap<Long, Integer>();
        Long nextOdd = null;
        if (previous == null) {
            if (capacity.size() == 1) {
                remaining.put(actor, deposit.quantity());
            } else {
                var pair = capacity.keySet().stream().sorted().toList();
                long first = pair.getFirst(), second = pair.getLast();
                int half = deposit.quantity() / 2;
                remaining.put(first, half);
                remaining.put(second, half);
                if (deposit.quantity() % 2 != 0) {
                    long extra = oddRecipient != null && capacity.containsKey(oddRecipient) ? oddRecipient
                            : pair.get(Math.floorMod(Long.hashCode(first) ^ Long.hashCode(second) ^ deposit.mineral().hashCode(), 2));
                    remaining.merge(extra, 1, Integer::sum);
                    nextOdd = extra == first ? second : first;
                }
            }
        } else {
            remaining.putAll(previous.remaining());
        }
        var collected = new HashMap<Long, Integer>();
        for (long account : previous == null ? capacity.keySet() : Set.of(actor)) {
            int taken = Math.min(remaining.getOrDefault(account, 0), capacity.getOrDefault(account, 0));
            if (taken > 0) {
                collected.put(account, taken);
                remaining.compute(account, (id, size) -> size - taken);
            }
        }
        if (collected.isEmpty()) return null;
        remaining.values().removeIf(left -> left == 0);
        return new Harvest(new Claim(remaining), Map.copyOf(collected), nextOdd);
    }

    static List<Map<String, Object>> stash(java.util.Collection<? extends Map<?, ?>> receipts) {
        var totals = new java.util.TreeMap<String, Long>();
        var perishable = new java.util.TreeMap<Integer, Long>();
        int runsRemaining = receipts.size();
        for (var receipt : receipts) {
            int lifetime = MOONDEW_LIFETIME - --runsRemaining;
            if (!(receipt.get("returned_pack") instanceof List<?> pack)) continue;
            for (Object item : pack) {
                if (item instanceof Map<?, ?> row && "mineral".equals(row.get("kind"))
                        && row.get("id") instanceof String id && row.get("quantity") instanceof Number size) {
                    if (!id.equals(MOONDEW)) {
                        totals.merge(id, size.longValue(), Math::addExact);
                    } else if (lifetime > 0) {
                        perishable.merge(lifetime, size.longValue(), Math::addExact);
                    }
                }
            }
        }
        var stacks = new ArrayList<Map<String, Object>>();
        totals.forEach((id, total) -> {
            for (long left = total; left > 0; left -= STASH_STACK_SIZE) {
                stacks.add(Map.of("id", id, "quantity", Math.min(left, STASH_STACK_SIZE)));
            }
        });
        perishable.forEach((lifetime, total) -> {
            for (long left = total; left > 0; left -= STASH_STACK_SIZE) {
                stacks.add(Map.of("id", MOONDEW, "quantity", Math.min(left, STASH_STACK_SIZE),
                        "expires_in_runs", (long) lifetime));
            }
        });
        return List.copyOf(stacks);
    }
}
