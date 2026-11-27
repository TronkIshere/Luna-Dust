package lunadust.runtime;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Ownership and reward rules shared by the co-op exploration and encounter authorities. */
final class CoopPartyRules {
    static final int MEMBERS_PER_ACCOUNT = 2;
    static final int COMBAT_RANKS = 4;

    record Member(String localId, int size) {
        Member {
            if (localId == null || localId.isBlank() || size < 1 || size > 2) {
                throw new IllegalArgumentException("Invalid formation member");
            }
        }
    }

    record Company(long account, List<Member> members) {
        Company {
            members = List.copyOf(members);
            if (account <= 0 || members.size() != MEMBERS_PER_ACCOUNT
                    || new HashSet<>(members.stream().map(Member::localId).toList()).size() != MEMBERS_PER_ACCOUNT) {
                throw new IllegalArgumentException("Each account must choose two different members");
            }
        }
    }

    record Actor(String id, long account, String localId, int rank, int size) {}
    record Position(String room, boolean inEncounter) {}

    private CoopPartyRules() {}

    static void validateBoth(Company first, Company second) {
        if (first.account() == second.account()) throw new IllegalArgumentException("Co-op needs two distinct accounts");
        int ranks = usedRanks(first) + usedRanks(second);
        if (ranks > COMBAT_RANKS) throw new IllegalArgumentException("Combined formation exceeds four ranks");
    }

    static List<Actor> engage(Company initiating, Position first, Company partner, Position second) {
        validateBoth(initiating, partner);
        if (first.inEncounter() || first.room() == null || first.room().isBlank()) {
            throw new IllegalStateException("Triggering company is unavailable for a new encounter");
        }
        var formation = new ArrayList<Actor>();
        append(formation, initiating, 1);
        if (!second.inEncounter() && Objects.equals(first.room(), second.room())) {
            append(formation, partner, usedRanks(initiating) + 1);
        }
        return List.copyOf(formation);
    }

    private static int usedRanks(Company company) {
        return company.members().stream().mapToInt(Member::size).sum();
    }

    private static void append(List<Actor> formation, Company company, int firstRank) {
        int rank = firstRank;
        for (Member member : company.members()) {
            formation.add(new Actor(company.account() + ":" + member.localId(), company.account(), member.localId(), rank, member.size()));
            rank += member.size();
        }
    }
}
