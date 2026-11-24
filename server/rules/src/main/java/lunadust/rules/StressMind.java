package lunadust.rules;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Pure, replayable stress rules. Presentation only receives the projected intent list. */
public final class StressMind {
    private static final int BREAK_ROLL = 0xC68EBA4D;
    private static final int TIC_ROLL = 0xA53C93E3;
    private static final int PROJECTION_ROLL = 0xBF7319AD;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");

    private StressMind() {}

    public enum Tier {
        CALM(0), UNEASY(0), DISTRESSED(10), FRAYING(20), BREAKING_POINT(0);

        private final int ticChance;

        Tier(int ticChance) { this.ticChance = ticChance; }

        public int ticChance() { return ticChance; }
    }

    public enum Affliction { WRATHFUL, PARANOID, HAUNTED, DEVOTED }
    public enum Clarity { LUCID, KINDLED }
    public enum Directive { NONE, FORCE_ATTACK, BOOST_DAMAGE, REFUSE_HELP, DISTORT_INTENT, HESITATE,
        PROTECT_WOUNDED_ALLY, PROTECT_WEAKEST_ALLY, REVEAL_TRUTH, RELIEVE_ALLIES }
    public enum TicKind { CLENCHED_FIST, LOOKS_FOR_EXIT, FREEZES, SEEKS_REASSURANCE }
    public enum IntentKind { ATTACK, DEBUFF, OTHER }
    public enum Frame { NORMAL, FRACTURED }

    private enum Trigger { HARM, LOSS, STRAIN, RELIEF }

    public enum Source {
        DARKNESS(2, 4, Trigger.STRAIN), TAKING_CRIT(8, Trigger.HARM), LANDING_CRIT(-3, Trigger.RELIEF),
        ALLY_LAST_BREATH(5, Trigger.LOSS), SELF_LAST_BREATH(10, Trigger.HARM), ALLY_DIED(20, Trigger.LOSS),
        ENEMY_STRESS(4, 15, Trigger.HARM), HUNGER(3, 12, Trigger.STRAIN), TRAP(3, 12, Trigger.HARM),
        FAILED_CHECK(3, 12, Trigger.STRAIN), DESPERATE_RETREAT(15, Trigger.STRAIN),
        COMBAT_RETREAT(0, 100, Trigger.STRAIN), BOSS_KILL(-15, Trigger.RELIEF),
        SUPPORT_SKILL(-100, 0, Trigger.RELIEF), CAMP(-100, 0, Trigger.RELIEF),
        WEEK_RECOVERY(-100, 0, Trigger.RELIEF), SANCTUARY_SERVICE(-100, 0, Trigger.RELIEF),
        RESTLESS_NIGHT(0, 100, Trigger.STRAIN), ISOLATION(0, 100, Trigger.STRAIN),
        OATH_WARD_DIED(25, Trigger.LOSS), OATH_WARD_PROTECTED(-15, Trigger.RELIEF),
        CHARACTER_TRAIT(-100, 100, Trigger.STRAIN), AUTHORED_EVENT(-100, 100, Trigger.STRAIN),
        KINDLED(-5, Trigger.RELIEF), RECOVERED_GEAR(5, Trigger.LOSS);

        private final int minimum;
        private final int maximum;
        private final Trigger trigger;

        Source(int amount, Trigger trigger) { this(amount, amount, trigger); }

        Source(int minimum, int maximum, Trigger trigger) {
            this.minimum = minimum;
            this.maximum = maximum;
            this.trigger = trigger;
        }
    }

    public record Profile(String memberId, CharacterRules.Temperament temperament, int wisdom, int stressPercent,
                          int clarityBonus) {
        public Profile {
            identifier(memberId);
            Objects.requireNonNull(temperament, "temperament");
            range("wisdom", wisdom, 0, 1000);
            range("stress multiplier percent", stressPercent, 60, 150);
            range("clarity bonus", clarityBonus, -100, 100);
        }
    }

    public record State(int stress, Affliction affliction, Clarity clarity, Source breakSource, boolean collapsed) {
        public State {
            range("stress", stress, 0, 100);
            if ((affliction != null && clarity != null) || (affliction != null || clarity != null) != (breakSource != null)
                    || (collapsed && breakSource == null) || (stress == 100 && !collapsed)
                    || (breakSource != null && breakSource.maximum <= 0)) {
                throw new IllegalArgumentException("Inconsistent mind break state");
            }
        }

        public Tier tier() { return StressMind.tier(stress); }
        public boolean broken() { return breakSource != null; }

        /** Prototype behavior requested by the break, for the next engine action or projection. */
        public Directive directive() {
            if (clarity == Clarity.LUCID) return Directive.REVEAL_TRUTH;
            if (clarity == Clarity.KINDLED) return Directive.RELIEVE_ALLIES;
            if (affliction == null) return Directive.NONE;
            boolean strain = breakSource.trigger == Trigger.STRAIN;
            return switch (affliction) {
                case WRATHFUL -> strain ? Directive.BOOST_DAMAGE : Directive.FORCE_ATTACK;
                case PARANOID -> strain ? Directive.DISTORT_INTENT : Directive.REFUSE_HELP;
                case HAUNTED -> strain ? Directive.DISTORT_INTENT : Directive.HESITATE;
                case DEVOTED -> strain ? Directive.PROTECT_WEAKEST_ALLY : Directive.PROTECT_WOUNDED_ALLY;
            };
        }
    }

    public record Impact(Source source, int amount) {
        public Impact {
            Objects.requireNonNull(source, "source");
            range("amount for " + token(source), amount, source.minimum, source.maximum);
            if (source == Source.DARKNESS && amount == 3) throw new IllegalArgumentException("Darkness stress must be 2 or 4");
        }

        public static Impact fixed(Source source) {
            Objects.requireNonNull(source, "source");
            if (source.minimum != source.maximum) throw new IllegalArgumentException("Stress source requires an amount: " + token(source));
            return new Impact(source, source.minimum);
        }
    }

    public record Event(String type, Map<String, Object> data) {
        public Event { data = Map.copyOf(data); }

        public Map<String, Object> payload() {
            var payload = new TreeMap<>(data);
            payload.put("type", type);
            return Map.copyOf(payload);
        }
    }

    public record Applied(State state, int hp, List<Event> events) {
        public Applied { events = List.copyOf(events); }
    }

    public record Tic(String memberId, TicKind kind) {
        public Event event() { return new Event("stress_tic", Map.of("member_id", memberId, "tic", token(kind))); }
    }

    /** Private authoritative intent used for the danger check before any information is projected. */
    public record Intent(String enemyId, IntentKind kind, String skillId, String targetId) {
        public Intent {
            identifier(enemyId);
            Objects.requireNonNull(kind, "intent kind");
            if (skillId != null) identifier(skillId);
            if (targetId != null) identifier(targetId);
        }
    }

    public record VisibleIntent(String enemyId, IntentKind kind, String skillId, String targetId) {
        public Map<String, String> payload() {
            var fields = new TreeMap<>(Map.of("enemy_id", enemyId, "intent_type", token(kind)));
            if (skillId != null) fields.put("skill_id", skillId);
            if (targetId != null) fields.put("target_id", targetId);
            return Map.copyOf(fields);
        }
    }

    public record Projection(Frame frame, List<VisibleIntent> intents) {
        public Projection { intents = List.copyOf(intents); }
    }

    public static State initial(int stress) { return new State(stress, null, null, null, false); }

    public static Tier tier(int stress) {
        range("stress", stress, 0, 100);
        if (stress < 25) return Tier.CALM;
        if (stress < 50) return Tier.UNEASY;
        if (stress < 75) return Tier.DISTRESSED;
        return stress < 100 ? Tier.FRAYING : Tier.BREAKING_POINT;
    }

    public static int clarityChance(Profile profile) {
        return Math.clamp(10 + (profile.wisdom() - 10) + profile.clarityBonus(), 5, 30);
    }

    public static Applied apply(State state, Profile profile, int hp, Impact impact, int seed, long acceptedSequence) {
        Objects.requireNonNull(state, "mind");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(impact, "stress impact");
        range("current HP", hp, 0, 10000);
        requireSequence(acceptedSequence);

        Source source = impact.source();
        int delta = impact.amount();
        // Ending stress is fixed in the extraction table. Resistance scales other gains only.
        if (delta > 0 && source != Source.DESPERATE_RETREAT) delta = delta * profile.stressPercent() / 100;
        int next = Math.clamp(state.stress() + delta, 0, 100);
        if (next == state.stress()) return new Applied(state, hp, List.of());
        var changed = change(profile.memberId(), state.stress(), next, source);
        if (next < 100) {
            return new Applied(new State(next, state.affliction(), state.clarity(), state.breakSource(), state.collapsed()),
                    hp, List.of(changed));
        }
        if (state.broken()) {
            var collapse = new Event("stress_collapse", Map.of("member_id", profile.memberId(), "source", token(source)));
            var events = new ArrayList<>(List.of(changed, collapse));
            if (hp > 0) events.add(new Event("last_breath", Map.of("unit_id", profile.memberId())));
            return new Applied(new State(100, state.affliction(), state.clarity(), state.breakSource(), true), 0, events);
        }

        var random = random(seed, acceptedSequence, profile.memberId(), BREAK_ROLL);
        boolean lucidBreak = random.below(100) < clarityChance(profile);
        Affliction affliction = lucidBreak ? null : affliction(profile.temperament());
        Clarity clarity = !lucidBreak ? null : source.trigger == Trigger.STRAIN ? Clarity.LUCID : Clarity.KINDLED;
        int recovered = lucidBreak ? 40 : 70;
        var decision = new Event("stress_break", Map.of("member_id", profile.memberId(), "source", token(source),
                lucidBreak ? "clarity" : "affliction", lucidBreak ? token(clarity) : token(affliction)));
        return new Applied(new State(recovered, affliction, clarity, source, false), hp,
                List.of(changed, decision, change(profile.memberId(), 100, recovered, source)));
    }

    public static Optional<Tic> tic(State state, Profile profile, int seed, long acceptedSequence) {
        Objects.requireNonNull(state, "mind");
        Objects.requireNonNull(profile, "profile");
        requireSequence(acceptedSequence);
        int chance = state.tier().ticChance();
        if (chance == 0 || random(seed, acceptedSequence, profile.memberId(), TIC_ROLL).below(100) >= chance) {
            return Optional.empty();
        }
        var kind = switch (profile.temperament()) {
            case FIGHT -> TicKind.CLENCHED_FIST;
            case FLIGHT -> TicKind.LOOKS_FOR_EXIT;
            case FREEZE -> TicKind.FREEZES;
            case FAWN -> TicKind.SEEKS_REASSURANCE;
        };
        return Optional.of(new Tic(profile.memberId(), kind));
    }

    public static Projection project(State state, Profile profile, List<Intent> truth, Set<String> lastBreathAllies,
                                     boolean truthRevealed, int seed, long acceptedSequence) {
        return project(state, profile, truth, lastBreathAllies, truthRevealed, true, seed, acceptedSequence);
    }

    /** Detail permissions such as darkness apply after protecting attacks on dying allies. */
    public static Projection project(State state, Profile profile, List<Intent> truth, Set<String> lastBreathAllies,
                                     boolean truthRevealed, boolean showDetails, int seed, long acceptedSequence) {
        Objects.requireNonNull(state, "mind");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(truth, "true intents");
        Objects.requireNonNull(lastBreathAllies, "Last Breath allies");
        requireSequence(acceptedSequence);
        var all = new HashSet<String>();
        var eligible = new ArrayList<Integer>();
        var dangerous = new HashSet<Integer>();
        for (int i = 0; i < truth.size(); i++) {
            var intent = Objects.requireNonNull(truth.get(i), "true intent");
            if (!all.add(intent.enemyId())) throw new IllegalArgumentException("Duplicate enemy intent");
            if (intent.targetId() != null && lastBreathAllies.contains(intent.targetId())) dangerous.add(i);
            else if (intent.kind() != IntentKind.ATTACK || intent.targetId() != null || lastBreathAllies.isEmpty()) eligible.add(i);
        }
        int forged = -1;
        boolean vulnerable = state.tier() == Tier.FRAYING || state.affliction() == Affliction.PARANOID
                || state.affliction() == Affliction.HAUNTED;
        if (vulnerable && !truthRevealed && state.clarity() != Clarity.LUCID && !eligible.isEmpty()) {
            int chosen = random(seed, acceptedSequence, profile.memberId(), PROJECTION_ROLL).below(eligible.size());
            forged = eligible.get(chosen);
        }
        var projected = new ArrayList<VisibleIntent>();
        for (int i = 0; i < truth.size(); i++) {
            var intent = truth.get(i);
            if (i == forged) {
                var fake = intent.kind() == IntentKind.ATTACK ? IntentKind.OTHER : IntentKind.ATTACK;
                projected.add(new VisibleIntent(intent.enemyId(), fake, null, null));
            } else {
                boolean detail = showDetails || truthRevealed || state.clarity() == Clarity.LUCID || dangerous.contains(i);
                projected.add(new VisibleIntent(intent.enemyId(), intent.kind(), detail ? intent.skillId() : null,
                        detail ? intent.targetId() : null));
            }
        }
        return new Projection(forged < 0 ? Frame.NORMAL : Frame.FRACTURED, projected);
    }

    private static Affliction affliction(CharacterRules.Temperament temperament) {
        return switch (temperament) {
            case FIGHT -> Affliction.WRATHFUL;
            case FLIGHT -> Affliction.PARANOID;
            case FREEZE -> Affliction.HAUNTED;
            case FAWN -> Affliction.DEVOTED;
        };
    }

    private static Event change(String memberId, int before, int after, Source source) {
        return new Event("stress_changed", Map.of("member_id", memberId, "stress", after, "delta", after - before,
                "source", token(source)));
    }

    private static CommandRandom random(int seed, long sequence, String memberId, int domain) {
        return new CommandRandom(seed ^ domain ^ memberId.hashCode(), sequence);
    }

    private static String token(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }

    private static void requireSequence(long sequence) {
        if (sequence < 1) throw new IllegalArgumentException("Accepted sequence must be positive");
    }

    private static void range(String name, int value, int minimum, int maximum) {
        if (value < minimum || value > maximum) throw new IllegalArgumentException(name + " outside " + minimum + "–" + maximum);
    }

    private static void identifier(String value) {
        if (value == null || !ID.matcher(value).matches()) throw new IllegalArgumentException("Invalid mind identifier");
    }
}
