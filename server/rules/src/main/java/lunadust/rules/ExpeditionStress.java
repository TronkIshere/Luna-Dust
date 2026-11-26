package lunadust.rules;

import java.util.List;

/** Optional ordered channel between the expedition's mind state and the two rules engines. */
@FunctionalInterface
public interface ExpeditionStress {
    enum Cause { DIRECT, CRITICAL, LAST_BREATH, DEATH, ACTIVE_TURN, REVEAL, VICTORY }
    record Member(String id, int hp, int maxHp, boolean dead) {}
    record Frame(int seed, long sequence, int round, List<Member> party) {
        public Frame { party = List.copyOf(party); }
    }
    record Source(Cause cause, String actor, String target, int amount, String tag) {
        public static Source direct(String actor, String target, int amount, String tag) {
            return new Source(Cause.DIRECT, actor, target, amount, tag);
        }
        public static Source event(Cause cause, String actor, String target) {
            return new Source(cause, actor, target, 0, "");
        }
    }
    record Vitals(String id, int stress, int hp) {}
    record Effect(List<Vitals> vitals, List<StressMind.Event> events) {
        public Effect {
            vitals = List.copyOf(vitals);
            events = List.copyOf(events);
        }
    }
    Effect apply(Frame frame, Source source);

    default int checkModifier(String memberId) { return 0; }

    /** The member's current stress, read by the Tidewarden heart (#288). */
    default int stress(String memberId) { return 0; }
}
