package lunadust.rules;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentCatalog.Skill;
import lunadust.content.ContentCatalog.Unit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/** Immutable 1v1 state transitions. Enemy turns are automatic server events within the input command. */
public final class Battle {
    // Both P2 placeholder roles use neutral attributes. P3 supplies class-specific values.
    private static final int BASE_STAT = 10;
    private static final int LAST_BREATH_ACCURACY_PENALTY = 10;
    private final ContentCatalog content;
    private final int light;

    public Battle(ContentCatalog content, int light) {
        this.content = content;
        this.light = light;
    }

    public Accepted begin(int seed, long priorSequence, String encounterId, String enemyId) {
        var scout = new Fighter(content.partyMember, unit(content.characters, content.partyMember).maxHp(), false);
        var foe = new Fighter(enemyId, unit(content.enemies, enemyId).maxHp(), false);
        long sequence = Math.incrementExact(priorSequence);
        var start = new State(seed, sequence, encounterId, scout, foe, 0, List.of(), 0, light, content.hash);
        var events = new ArrayList<Map<String, Object>>();
        events.add(Map.of("type", "battle_started", "encounter_id", encounterId));
        var random = new CommandRandom(seed, sequence);
        State state = nextRound(start, random, events);
        return new Accepted(stopAtPlayer(state, random, events), events);
    }

    public Preview preview(State state, String skillId, String targetId) {
        if (!validAttack(state, skillId, targetId)) {
            return null;
        }
        Unit actor = definition(state, state.party());
        Unit target = definition(state, state.enemy());
        Skill skill = content.skills.get(skillId);
        return new Preview(skillId, targetId, hitPercent(state, state.party(), actor, skill, target));
    }

    public Result useSkill(State state, String skillId, String targetId) {
        if (!validAttack(state, skillId, targetId)) {
            return new Rejected(state, "invalid_command", false);
        }
        return accept(state, skillId);
    }

    public Result pass(State state) {
        if (!awaitingPlayer(state)) {
            return new Rejected(state, "invalid_command", false);
        }
        return accept(state, null);
    }

    private Result accept(State previous, String skillId) {
        State state = previous.withSequence(Math.incrementExact(previous.sequence()));
        var random = new CommandRandom(state.seed(), state.sequence());
        var events = new ArrayList<Map<String, Object>>();
        if (skillId != null) {
            state = attack(state, state.party(), state.enemy(), skillId, random, events);
        } else {
            events.add(Map.of("type", "turn_skipped", "actor_id", state.party().id()));
        }
        return new Accepted(advance(state, random, events), events);
    }

    private State nextRound(State state, CommandRandom random, List<Map<String, Object>> events) {
        int partyInitiative = BASE_STAT + random.below(8) + 1;
        int enemyInitiative = BASE_STAT + random.below(8) + 1;
        var order = partyInitiative >= enemyInitiative
                ? List.of(state.party().id(), state.enemy().id())
                : List.of(state.enemy().id(), state.party().id());
        int round = state.round() + 1;
        events.add(Map.of("type", "round_started", "round", round));
        events.add(Map.of("type", "turn_started", "actor_id", order.getFirst()));
        return state.withTurn(round, order, 0);
    }

    private State stopAtPlayer(State state, CommandRandom random, List<Map<String, Object>> events) {
        if (state.actor().equals(state.enemy().id())) {
            String skillId = enemySkill(state);
            if (skillId == null) {
                events.add(Map.of("type", "turn_skipped", "actor_id", state.enemy().id()));
            } else {
                state = attack(state, state.enemy(), state.party(), skillId, random, events);
            }
            return advance(state, random, events);
        }
        return state;
    }

    private State advance(State state, CommandRandom random, List<Map<String, Object>> events) {
        if (state.finished()) {
            events.add(Map.of("type", "battle_ended", "outcome", state.outcome()));
            return state;
        }
        int next = state.turnIndex() + 1;
        if (next == state.order().size()) {
            events.add(Map.of("type", "round_ended", "round", state.round()));
            return stopAtPlayer(nextRound(state, random, events), random, events);
        }
        events.add(Map.of("type", "turn_started", "actor_id", state.order().get(next)));
        return stopAtPlayer(state.withTurn(state.round(), state.order(), next), random, events);
    }

    private State attack(State state, Fighter attacker, Fighter target, String skillId, CommandRandom random,
                         List<Map<String, Object>> events) {
        Unit definition = definition(state, attacker);
        Unit defender = definition(state, target);
        Skill skill = content.skills.get(skillId);
        if (random.below(100) + 1 > hitPercent(state, attacker, definition, skill, defender)) {
            events.add(action(attacker, target, skillId, "miss", 0));
            return state;
        }
        boolean critical = random.below(100) + 1 <= CombatMath.critPercent(definition, skill, 0, state.light());
        int roll = definition.damageMin() + random.below(definition.damageMax() - definition.damageMin() + 1);
        int damage = CombatMath.damage(roll, skill.damagePercent(), BASE_STAT, critical, defender.prot());
        int hp = Math.max(0, target.hp() - damage);
        events.add(action(attacker, target, skillId, critical ? "critical" : "hit", hp - target.hp()));
        if (hp != target.hp()) {
            events.add(Map.of("type", "hp_changed", "unit_id", target.id(), "hp", hp));
        }
        boolean dead = false;
        if (hp == 0 && target.hp() > 0) {
            events.add(Map.of("type", "last_breath", "unit_id", target.id()));
        } else if (target.lastBreath() && !CombatMath.survivesDeathblow(random.below(100) + 1, defender)) {
            dead = true;
            events.add(Map.of("type", "unit_died", "unit_id", target.id()));
        }
        return state.withFighter(new Fighter(target.id(), hp, dead));
    }

    private static Map<String, Object> action(Fighter attacker, Fighter target, String skillId,
                                               String outcome, int delta) {
        return Map.of("type", "action_resolved", "actor_id", attacker.id(), "target_id", target.id(),
                "skill_id", skillId, "result", outcome, "hp_delta", delta);
    }

    private static int hitPercent(State state, Fighter attacker, Unit definition, Skill skill, Unit target) {
        int penalty = attacker.lastBreath() ? LAST_BREATH_ACCURACY_PENALTY : 0;
        return CombatMath.hitPercent(definition, skill, target, 0, state.light() - penalty);
    }

    private String enemySkill(State state) {
        return attacks(definition(state, state.enemy())).stream().findFirst().orElse(null);
    }

    public Intent enemyIntent(State state) {
        int enemyIndex = state.order().indexOf(state.enemy().id());
        if (state.finished() || enemyIndex < state.turnIndex()) {
            return null;
        }
        String skillId = enemySkill(state);
        return skillId == null ? null : new Intent(state.enemy().id(), skillId, state.party().id());
    }

    public List<String> playerSkills(State state) {
        return awaitingPlayer(state) ? attacks(definition(state, state.party())) : List.of();
    }

    private List<String> attacks(Unit unit) {
        return unit.skillIds().stream().filter(id -> content.skills.get(id).targetSide().equals("enemy")).toList();
    }

    private boolean validAttack(State state, String skillId, String targetId) {
        return skillId != null && state.enemy().id().equals(targetId) && playerSkills(state).contains(skillId);
    }

    private static boolean awaitingPlayer(State state) {
        return !state.finished() && state.actor().equals(state.party().id());
    }

    private Unit definition(State state, Fighter fighter) {
        return fighter.id().equals(state.party().id())
                ? unit(content.characters, fighter.id()) : unit(content.enemies, fighter.id());
    }

    private static Unit unit(Map<String, Unit> entries, String id) {
        Unit result = entries.get(id);
        if (result == null) {
            throw new IllegalArgumentException("No unit " + id);
        }
        return result;
    }

    public record Preview(String skillId, String targetId, int hitPercent) {}
    public record Intent(String enemyId, String skillId, String targetId) {}

    public record Fighter(String id, int hp, boolean dead) {
        public int rank() { return 1; }
        public boolean lastBreath() { return hp == 0 && !dead; }
    }

    public record State(int seed, long sequence, String encounterId, Fighter party, Fighter enemy, int round,
                        List<String> order, int turnIndex, int light, String contentHash) {
        public State {
            order = List.copyOf(order);
            if (party.id().equals(enemy.id())) {
                throw new IllegalArgumentException("One battle needs distinct party and enemy IDs");
            }
        }

        public boolean finished() { return party.dead() || enemy.dead(); }
        public String outcome() { return party.dead() ? "defeat" : enemy.dead() ? "victory" : ""; }
        public String actor() { return order.get(turnIndex); }

        private State withFighter(Fighter changed) {
            return changed.id().equals(party.id())
                    ? new State(seed, sequence, encounterId, changed, enemy, round, order, turnIndex, light, contentHash)
                    : new State(seed, sequence, encounterId, party, changed, round, order, turnIndex, light, contentHash);
        }

        private State withTurn(int round, List<String> order, int index) {
            return new State(seed, sequence, encounterId, party, enemy, round, order, index, light, contentHash);
        }

        private State withSequence(long acceptedSequence) {
            return new State(seed, acceptedSequence, encounterId, party, enemy, round, order, turnIndex, light,
                    contentHash);
        }

        public String hash() {
            String data = seed + "\n" + sequence + "\n" + encounterId + "\n" + party.id() + "\n" + party.hp()
                    + "\n" + party.dead() + "\n" + enemy.id() + "\n" + enemy.hp() + "\n" + enemy.dead()
                    + "\n" + round + "\n" + String.join("\n", order) + "\n" + turnIndex + "\n" + light
                    + "\n" + contentHash + "\n";
            try {
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(data.getBytes(StandardCharsets.UTF_8)));
            } catch (NoSuchAlgorithmException impossible) {
                throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
            }
        }
    }

    public sealed interface Result permits Accepted, Rejected {
        State state();
    }

    public record Accepted(State state, List<Map<String, Object>> events) implements Result {
        public Accepted {
            events = List.copyOf(events);
        }
    }

    public record Rejected(State state, String code, boolean retryable) implements Result {}
}
