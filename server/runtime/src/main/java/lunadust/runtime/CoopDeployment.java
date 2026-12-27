package lunadust.runtime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lunadust.runtime.HostedCoopExpedition.Refused;

/** One room, one four-rank line. Only each hero's owner may change its selection. */
final class CoopDeployment {
    final long initiator;
    final Map<?, ?> approach;
    final long battle;
    final long helper;
    final List<Long> participants;
    private final Map<Long, List<String>> candidates = new HashMap<>();
    private final Map<Long, List<String>> picked = new HashMap<>();
    private final Set<Long> ready = new HashSet<>();
    private long extra;

    static int firstGroupSize(int count) {
        if (count < 1 || count > HostedCoopExpedition.MAX_ACCOUNTS) throw new Refused("invalid_party");
        return count <= 4 ? count : (count + 1) / 2;
    }

    CoopDeployment(List<Long> owners, Map<?, ?> approach, long battle) {
        if (owners.isEmpty() || owners.size() > 4 || new HashSet<>(owners).size() != owners.size())
            throw new Refused("invalid_formation");
        this.participants = new ArrayList<>(owners);
        this.initiator = owners.getFirst();
        this.approach = Map.copyOf(approach);
        this.battle = battle;
        this.helper = battle == 0 ? 0 : owners.getLast();
    }

    void offer(long owner, List<String> choices) {
        if (choices.equals(candidates.get(owner))) return;
        candidates.put(owner, List.copyOf(choices));
        if (extra == owner && choices.size() < 2) extra = 0;
        suggest();
    }

    void standDown(long owner) {
        if (battle != 0 || owner == initiator || !participants.remove(Long.valueOf(owner)))
            throw new Refused("invalid_formation");
        extra = 0;
        suggest();
    }

    void propose(String account) {
        if (participants.size() != 3) throw new Refused("invalid_formation");
        long holder = participants.stream().filter(id -> id.toString().equals(account)).findFirst()
                .orElseThrow(() -> new Refused("invalid_owner"));
        if (candidates.get(holder).size() < 2) throw new Refused("not_enough_heroes");
        if (extra != holder) {
            extra = holder;
            suggest();
        }
    }

    private int slots(long owner) {
        return switch (participants.size()) {
            case 1 -> candidates.get(owner).size();
            // #521: at the start of a fight one hero left is enough, or the party could never open its boss fight.
            case 2 -> battle == 0 ? Math.min(2, candidates.get(owner).size()) : 2;
            case 3 -> owner == extra ? 2 : 1;
            default -> 1;
        };
    }

    private void suggest() {
        ready.clear();
        for (long owner : participants) {
            var options = candidates.get(owner);
            if (options == null) continue;
            var selected = participants.size() == 1 ? List.<String>of() : picked.getOrDefault(owner, List.of());
            picked.put(owner, java.util.stream.Stream.concat(selected.stream(), options.stream())
                    .filter(options::contains).distinct().limit(slots(owner)).toList());
        }
    }

    void pick(long owner, String first, String second) {
        var selection = second.equals("none") ? List.of(first) : List.of(first, second);
        if (!participants.contains(owner) || selection.size() != slots(owner)
                || selection.stream().distinct().count() != selection.size()
                || !candidates.get(owner).containsAll(selection)) throw new Refused("invalid_formation");
        if (!selection.equals(picked.put(owner, selection))) ready.clear();
    }

    private boolean valid() {
        return (participants.size() != 3 || extra != 0 || battle == 0 && participants.stream().allMatch(id -> candidates.get(id).size() < 2))
                && participants.stream()
                .allMatch(id -> !picked.get(id).isEmpty() && picked.get(id).size() == slots(id));
    }

    boolean confirmed() { return valid() && ready.containsAll(participants); }
    void resetConsent() { ready.clear(); }

    boolean confirm(long owner) {
        if (!participants.contains(owner) || !valid()) throw new Refused("formation_incomplete");
        ready.add(owner);
        return ready.size() == participants.size();
    }

    private List<Integer> ranks(long owner) {
        int index = participants.indexOf(owner);
        int first = participants.size() == 2 && index == 1 ? slots(participants.getFirst()) + 1 : index + 1;
        if (participants.size() == 3 && owner == extra) return List.of(first, 4);
        return java.util.stream.IntStream.range(first, first + slots(owner)).boxed().toList();
    }

    List<CoopPartyRules.Actor> actors() {
        if (!valid() || !ready.containsAll(participants)) throw new Refused("formation_incomplete");
        var result = new ArrayList<CoopPartyRules.Actor>();
        for (long owner : participants) {
            var positions = ranks(owner);
            var line = picked.get(owner);
            for (int i = 0; i < line.size(); i++) {
                String id = line.get(i);
                result.add(new CoopPartyRules.Actor(owner + ":" + id, owner, id, positions.get(i), 1));
            }
        }
        result.sort(java.util.Comparator.comparingInt(CoopPartyRules.Actor::rank));
        return List.copyOf(result);
    }

    Map<String,Object> view(long viewer, Map<Long, List<String>> rosters) {
        var rows = new ArrayList<Map<String,Object>>();
        for (long owner : participants) {
            var line = picked.get(owner);
            rows.add(Map.of("account", Long.toString(owner), "self", viewer == owner,
                    "slots", slots(owner), "ranks", ranks(owner), "picked", line, "ready", ready.contains(owner),
                    "eligible", candidates.get(owner), "reserve", rosters.get(owner).stream()
                            .filter(id -> !line.contains(id)).toList()));
        }
        return Map.of("members", rows, "can_confirm", valid(), "reinforcing", battle != 0,
                "lead", initiator == viewer, "extra", Long.toString(extra));
    }
}
