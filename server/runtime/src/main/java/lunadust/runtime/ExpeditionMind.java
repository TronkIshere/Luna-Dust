package lunadust.runtime;

import lunadust.rules.ExpeditionStress;
import lunadust.rules.StressMind;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** Transaction-local application of ordered stress effects. */
final class ExpeditionMind implements ExpeditionStress {
    private final Map<String, StressMind.Profile> profiles;
    private final Map<String, StressMind.State> minds;
    private int revealedThrough;

    ExpeditionMind(Map<String, StressMind.Profile> profiles, Map<String, StressMind.State> initial, int revealedThrough) {
        this.profiles = profiles;
        this.minds = new TreeMap<>(initial);
        this.revealedThrough = revealedThrough;
    }

    Map<String, StressMind.State> snapshot() { return Map.copyOf(minds); }
    int revealedThrough() { return revealedThrough; }
    void startBattle() { revealedThrough = 0; }

    @Override
    public int checkModifier(String memberId) {
        return minds.get(memberId).stress() >= 25 ? -5 : 0;
    }

    @Override
    public int stress(String memberId) {
        var mind = minds.get(memberId);
        return mind == null ? 0 : mind.stress();
    }

    @Override
    public Effect apply(Frame frame, Source source) {
        var events = new ArrayList<StressMind.Event>();
        var vitals = new TreeMap<String, Vitals>();
        var kindled = new TreeSet<String>();
        if (source.cause() == Cause.REVEAL) {
            revealedThrough = Math.max(revealedThrough, frame.round() + Math.max(0, source.amount() - 1));
        }
        for (var member : frame.party()) {
            if (member.dead()) continue;
            var profile = profiles.get(member.id());
            var state = minds.get(member.id());
            if (profile == null || state == null) throw new IllegalStateException("Missing expedition mind for " + member.id());
            if (source.cause() == Cause.ACTIVE_TURN && member.id().equals(source.actor())) {
                StressMind.tic(state, profile, frame.seed(), frame.sequence()).ifPresent(tic -> events.add(tic.event()));
            }
            for (var impact : impacts(member.id(), source)) {
                var result = StressMind.apply(state, profile, member.hp(), impact, frame.seed(), frame.sequence());
                if (!result.events().isEmpty()) {
                    events.addAll(result.events());
                    vitals.put(member.id(), new Vitals(member.id(), result.state().stress(), result.hp()));
                    minds.put(member.id(), result.state());
                    if (result.events().stream().anyMatch(event -> "kindled".equals(event.data().get("clarity")))) {
                        kindled.add(member.id());
                    }
                }
            }
        }
        for (String caster : kindled) {
            for (var member : frame.party()) {
                if (member.dead() || member.id().equals(caster)) continue;
                var current = vitals.get(member.id());
                int hp = current == null ? member.hp() : current.hp();
                var result = StressMind.apply(minds.get(member.id()), profiles.get(member.id()), hp,
                        StressMind.Impact.fixed(StressMind.Source.KINDLED), frame.seed(), frame.sequence());
                if (!result.events().isEmpty()) {
                    events.addAll(result.events());
                    vitals.put(member.id(), new Vitals(member.id(), result.state().stress(), result.hp()));
                    minds.put(member.id(), result.state());
                }
            }
        }
        return new Effect(List.copyOf(vitals.values()), events);
    }

    private static List<StressMind.Impact> impacts(String id, Source source) {
        return switch (source.cause()) {
            case CRITICAL -> id.equals(source.actor()) ? fixed(StressMind.Source.LANDING_CRIT)
                    : id.equals(source.target()) ? fixed(StressMind.Source.TAKING_CRIT) : List.of();
            case LAST_BREATH -> fixed(id.equals(source.target()) ? StressMind.Source.SELF_LAST_BREATH
                    : StressMind.Source.ALLY_LAST_BREATH);
            case DEATH -> id.equals(source.target()) ? List.of() : fixed(StressMind.Source.ALLY_DIED);
            case VICTORY -> "boss".equals(source.tag()) ? fixed(StressMind.Source.BOSS_KILL) : List.of();
            case DIRECT -> source.target().isEmpty() || id.equals(source.target())
                    ? List.of(direct(source.tag(), source.amount())) : List.of();
            case ACTIVE_TURN, REVEAL -> List.of();
        };
    }

    private static List<StressMind.Impact> fixed(StressMind.Source source) {
        return List.of(StressMind.Impact.fixed(source));
    }

    private static StressMind.Impact direct(String tag, int amount) {
        var source = switch (tag) {
            case "darkness" -> StressMind.Source.DARKNESS;
            case "hunger" -> StressMind.Source.HUNGER;
            case "trap" -> amount >= 3 && amount <= 12 ? StressMind.Source.TRAP : StressMind.Source.AUTHORED_EVENT;
            case "failed_check" -> StressMind.Source.FAILED_CHECK;
            case "camp" -> StressMind.Source.CAMP;
            case "desperate_retreat" -> StressMind.Source.DESPERATE_RETREAT;
            case "combat_retreat" -> StressMind.Source.COMBAT_RETREAT;
            case "restless_night" -> StressMind.Source.RESTLESS_NIGHT;
            case "oath_ward_died" -> StressMind.Source.OATH_WARD_DIED;
            case "oath_ward_protected" -> StressMind.Source.OATH_WARD_PROTECTED;
            case "recovered_gear" -> StressMind.Source.RECOVERED_GEAR;
            case "target_stress", "actor_stress" -> amount < 0 ? StressMind.Source.SUPPORT_SKILL
                    : amount >= 4 && amount <= 15 && tag.equals("target_stress")
                            ? StressMind.Source.ENEMY_STRESS : StressMind.Source.CHARACTER_TRAIT;
            default -> StressMind.Source.AUTHORED_EVENT;
        };
        return new StressMind.Impact(source, amount);
    }
}
