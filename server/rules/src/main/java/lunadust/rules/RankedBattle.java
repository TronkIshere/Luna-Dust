package lunadust.rules;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import static lunadust.rules.CombatMath.clamp;
import lunadust.content.ContentText;

/** Phase 3 battle. Each accepted command owns one RNG stream, including its automatic turns. */
public final class RankedBattle {
    public enum Side { PARTY, ENEMY }
    public enum Opening { NORMAL, ADVANTAGE, SURPRISED }
    public enum Outcome { ACTIVE, VICTORY, DEFEAT, RETREAT }
    public enum Kind { STRENGTH, DEXTERITY, MAGIC, HEAL, EFFECT }
    public enum Target { OPPONENT, ALLY, SELF, PARTY }
    /** EMPOWER adds its power to outgoing damage; WARD cuts incoming damage by its power in percent (#105). */
    public enum Status { BLEED, BLIGHT, STUN, MARK, WEAKEN, BLIND, GUARD, TAUNT, EMPOWER, WARD, REGEN, DULL, SHIM, HONED, FORGED_WEAPON, FORGED_ARMOR, FORGED_TRINKET, ANCHORED }
    /** ADVANCE moves the actor one rank forward after a landed hit (#105). */
    public enum Displacement { NONE, PUSH, PULL, SHUFFLE, ADVANCE }

    public record Stats(int classHp, int level, int vitality, int strength, int dexterity, int intelligence,
                        int wisdom, int luck, int speed, int weaponAccuracy, int weaponCrit, int dodge,
                        int protection, int deathblowBonus, Map<Status, Integer> resistance) {
        public Stats {
            range("class HP", classHp, 1, 1000);
            range("level", level, 1, 100);
            for (int value : new int[]{vitality, strength, dexterity, intelligence, wisdom, luck, speed}) {
                range("primary stat", value, 0, 1000);
            }
            for (int modifier : new int[]{weaponAccuracy, weaponCrit, dodge, protection, deathblowBonus}) {
                range("combat modifier", modifier, -1000, 1000);
            }
            var ordered = new EnumMap<Status, Integer>(Status.class);
            ordered.putAll(resistance);
            ordered.values().forEach(value -> range("status resistance", value, -1000, 1000));
            resistance = Collections.unmodifiableMap(ordered);
        }

        public int maxHp() { return classHp + vitality + 2 * (level - 1); }
        public int deathblowResistance() { return clamp(30 + 2 * (vitality - 10) + deathblowBonus, 10, 60); }
        public int stressPercent(int traitAdjustment) {
            return (int) Math.clamp(100L - 2L * (wisdom - 10) + traitAdjustment, 60, 150);
        }
    }

    public record Effect(Status status, int chance, int duration, int power) {
        public Effect {
            Objects.requireNonNull(status);
            range("effect chance", chance, 0, 100);
            range("status duration", duration, 1, 20);
            range("status power", power, 0, 100);
            if ((status == Status.BLEED || status == Status.BLIGHT) && power == 0) {
                throw new IllegalArgumentException("Damage over time needs positive power");
            }
            if ((status == Status.EMPOWER || status == Status.WARD) && power == 0) {
                throw new IllegalArgumentException("Empower and ward need positive power");
            }
        }
    }

    public record Skill(String id, Kind kind, Target target, Set<Integer> actorRanks, Set<Integer> targetRanks,
                        int accuracy, int crit, int percent, int rollMin, int rollMax, int markedBonus,
                        List<Effect> effects, Displacement displacement) {
        public Skill {
            identifier(id);
            Objects.requireNonNull(kind);
            Objects.requireNonNull(target);
            Objects.requireNonNull(displacement);
            actorRanks = rankSet(actorRanks);
            targetRanks = rankSet(targetRanks);
            range("skill accuracy", accuracy, -1000, 1000);
            range("skill crit", crit, -1000, 1000);
            range("skill percent", percent, 0, 1000);
            range("minimum roll", rollMin, 0, 1000);
            range("maximum roll", rollMax, rollMin, 1000);
            range("marked bonus", markedBonus, 0, 1000);
            effects = List.copyOf(effects);
        }
    }

    public record Item(String id, Target target, int healing, List<Status> clears) {
        public Item {
            identifier(id);
            Objects.requireNonNull(target);
            if (target == Target.OPPONENT) {
                throw new IllegalArgumentException("Prototype consumables target party members");
            }
            range("item healing", healing, 0, 1000);
            clears = List.copyOf(clears);
            if (healing == 0 && clears.isEmpty()) {
                throw new IllegalArgumentException("Consumable needs an effect");
            }
        }
    }

    public record Condition(Status status, String sourceId, int remaining, int power, int stacks) {
        public Condition {
            Objects.requireNonNull(status);
            identifier(sourceId);
            range("remaining", remaining, 1, 20);
            range("condition power", power, 0, 1000);
            range("condition stacks", stacks, 1, 10);
        }
    }

    public record Unit(String id, int size, Stats stats, int weaponMin, int weaponMax, List<String> skills,
                       int hp, List<Condition> conditions) {
        public Unit {
            identifier(id);
            range("rank size", size, 1, 2);
            Objects.requireNonNull(stats);
            range("weapon minimum roll", weaponMin, 1, 1000);
            range("weapon maximum roll", weaponMax, weaponMin, 1000);
            range("unit HP", hp, 0, stats.maxHp());
            skills = List.copyOf(skills);
            conditions = sortedConditions(conditions);
        }
    }

    public record Fighter(Unit unit, Side side, int rank, int hp, List<Condition> conditions) {
        public Fighter {
            Objects.requireNonNull(unit);
            Objects.requireNonNull(side);
            range("fighter rank", rank, 0, 5 - unit.size());
            range("fighter HP", hp, 0, unit.stats().maxHp());
            if (rank == 0 && hp != 0) throw new IllegalArgumentException("A fallen fighter must have zero HP");
            conditions = sortedConditions(conditions);
        }
        public String id() { return unit.id(); }
        public int size() { return unit.size(); }
        public int maxHp() { return unit.stats().maxHp(); }
        public Stats stats() { return unit.stats(); }
        public boolean dead() { return rank == 0; }
        public boolean lastBreath() { return !dead() && hp == 0; }
        public Condition condition(Status status) {
            return conditions.stream().filter(value -> value.status() == status).findFirst().orElse(null);
        }
        private Fighter at(int position) { return new Fighter(unit, side, position, hp, conditions); }
        private Fighter health(int next) { return new Fighter(unit, side, rank, next, conditions); }
        private Fighter withConditions(List<Condition> next) { return new Fighter(unit, side, rank, hp, next); }
    }

    public sealed interface Action permits UseSkill, Move, UseItem, Pass, Retreat {}
    public record UseSkill(String skillId, String targetId) implements Action {}
    public record Move(String targetId) implements Action {}
    public record UseItem(String itemId, String targetId) implements Action {}
    public record Pass() implements Action {}
    public record Retreat() implements Action {}
    public record Preview(String skillId, String targetId, int hitPercent) {}
    public record Intent(String enemyId, UseSkill action, List<String> crueltyTargets) {
        public Intent(String enemyId, UseSkill action) { this(enemyId, action, List.of()); }

        public Intent {
            crueltyTargets = crueltyTargets.stream().distinct().sorted().toList();
        }

        @Override
        public String toString() {
            // Keep the frozen baseline replay encoding for rounds without reservations.
            String reservations = crueltyTargets.isEmpty() ? "" : ", crueltyTargets=" + crueltyTargets;
            return "Intent[enemyId=" + enemyId + ", action=" + action + reservations + "]";
        }
    }
    public record Options(Map<String, List<String>> skillTargets, List<String> moveTargets,
                          Map<String, List<String>> itemTargets, Integer retreatPercent) {}
    public record State(String rulesHash, int seed, long sequence, String encounterId, int light, int retreatLightAdjustment,
                        boolean sealed,
                        Opening opening, int round, List<String> order, int turnIndex, List<Fighter> fighters,
                        List<Condition> aging, List<Intent> intents, Map<String, Integer> items, Outcome outcome,
                        int retreatStress, List<String> nextOrder, List<Intent> nextIntents,
                        Map<String, CantoBoss.Progress> bosses) {
        public State {
            bosses = Collections.unmodifiableMap(new TreeMap<>(bosses));
            nextOrder = List.copyOf(nextOrder);
            nextIntents = List.copyOf(nextIntents);
            order = List.copyOf(order);
            fighters = List.copyOf(fighters);
            aging = List.copyOf(aging);
            intents = List.copyOf(intents);
            items = Collections.unmodifiableMap(new TreeMap<>(items));
        }
        public String actorId() { return outcome == Outcome.ACTIVE ? order.get(turnIndex) : null; }
        public Fighter fighter(String id) {
            return fighters.stream().filter(value -> value.id().equals(id)).findFirst().orElse(null);
        }
        public List<Fighter> living(Side side) {
            return fighters.stream().filter(unit -> unit.side() == side && !unit.dead())
                    .sorted(Comparator.comparingInt(Fighter::rank)).toList();
        }
        public List<Intent> pendingIntents() {
            if (outcome != Outcome.ACTIVE) return List.of();
            var pending = new ArrayList<>(intents.stream().filter(intent -> order.indexOf(intent.enemyId()) >= turnIndex
                    && !fighter(intent.enemyId()).dead()).toList());
            // #240: the next round, planned at the last party turn. An enemy that acts last this round and first in the
            // next acts twice before the next party decision, so it lists both intents, the current one first.
            nextIntents.stream().filter(intent -> !fighter(intent.enemyId()).dead()).forEach(pending::add);
            return List.copyOf(pending);
        }
        public String hash() {
            String encoded = toString();
            // Non-boss fights keep their baseline digest.
            return digest(bosses.isEmpty() ? encoded.substring(0, encoded.length() - ", bosses={}]".length()) + "]" : encoded);
        }
    }

    /** Intents are authoritative. The legacy planner passes when its committed skill becomes illegal. */
    @FunctionalInterface
    public interface IntentPlanner {
        UseSkill choose(State state, Fighter enemy, List<UseSkill> choices, CommandRandom random);

        default UseSkill retarget(State state, Fighter enemy, List<UseSkill> choices, CommandRandom random) {
            return null;
        }

        default boolean sameActionFamily(String committedSkillId, String alternativeSkillId) { return false; }

        default List<String> crueltyTargets(State state, Fighter enemy, UseSkill choice) { return List.of(); }

        default void validateEnemy(Unit enemy) {}
    }

    public sealed interface Result permits Accepted, Rejected { State state(); }
    public record Accepted(State state, List<Map<String, Object>> events,
                           List<CharacterCombat.Signal> characterSignals, Map<String, Fighter> withdrawn) implements Result {
        public Accepted(State state, List<Map<String, Object>> events, List<CharacterCombat.Signal> signals) {
            this(state, events, signals, Map.of());
        }
        public Accepted(State state, List<Map<String, Object>> events) { this(state, events, List.of()); }

        public Accepted {
            events = List.copyOf(events);
            characterSignals = List.copyOf(characterSignals);
            withdrawn = Map.copyOf(withdrawn);
        }
    }
    public record Rejected(State state, String code, boolean retryable) implements Result {}

    private final Map<String, Skill> skills;
    private final Map<String, Item> items;
    private final IntentPlanner planner;
    private final String rulesHash;
    private final int retreatStress;
    private final CharacterCombat characters;
    /** Prologue rules (D-38, Lore XVIII §6 and §10): no party member dies; scripted falls by unit ID and round. */
    private final boolean prologue;
    private final boolean duel;
    private final boolean roomInteractions;
    private final boolean stilling;
    private final Map<String, Integer> scriptedFalls;
    private final EnemyCombat enemies;

    public RankedBattle(List<Skill> skills, List<Item> items, int retreatStress) {
        this(skills, items, retreatStress, "first_legal",
                (state, enemy, choices, random) -> choices.getFirst());
    }

    public RankedBattle(List<Skill> skills, List<Item> items, int retreatStress, EnemyAi ai) {
        this(skills, items, retreatStress, ai.revision(), ai.bind(skills));
    }

    public RankedBattle(List<Skill> skills, List<Item> items, int retreatStress, EnemyAi ai,
                        CharacterCombat characters) {
        this(skills, items, retreatStress, ai.revision(), ai.bind(skills), characters, EnemyCombat.EMPTY);
    }

    /** #288: Canto I enemy and boss mechanics on top of the character rules. */
    public RankedBattle(List<Skill> skills, List<Item> items, int retreatStress, EnemyAi ai,
                        CharacterCombat characters, EnemyCombat enemies) {
        this(skills, items, retreatStress, ai.revision(), ai.bind(skills), characters, enemies);
    }

    public RankedBattle(List<Skill> skills, List<Item> items, int retreatStress, CharacterCombat characters) {
        this(skills, items, retreatStress, "first_legal",
                (state, enemy, choices, random) -> choices.getFirst(), characters, EnemyCombat.EMPTY);
    }

    public RankedBattle(List<Skill> skills, List<Item> items, int retreatStress,
                        String plannerRevision, IntentPlanner planner) {
        this(skills, items, retreatStress, plannerRevision, planner, CharacterCombat.EMPTY, EnemyCombat.EMPTY);
    }

    private RankedBattle(List<Skill> skills, List<Item> items, int retreatStress, String plannerRevision,
                         IntentPlanner planner, CharacterCombat characters, EnemyCombat enemies) {
        var skillIndex = new TreeMap<String, Skill>();
        for (Skill skill : skills) {
            if (skillIndex.putIfAbsent(skill.id(), skill) != null) throw duplicate(skill.id());
        }
        var itemIndex = new TreeMap<String, Item>();
        for (Item item : items) {
            if (itemIndex.putIfAbsent(item.id(), item) != null) throw duplicate(item.id());
        }
        range("retreat stress", retreatStress, 0, 100);
        identifier(plannerRevision);
        this.skills = Collections.unmodifiableMap(skillIndex);
        this.items = Collections.unmodifiableMap(itemIndex);
        this.retreatStress = retreatStress;
        this.planner = Objects.requireNonNull(planner);
        this.characters = Objects.requireNonNull(characters);
        if (!skillIndex.keySet().containsAll(characters.skillRules().keySet())) {
            throw new IllegalArgumentException("Character rules reference an unknown combat skill");
        }
        this.enemies = Objects.requireNonNull(enemies);
        if (!skillIndex.keySet().containsAll(enemies.referencedSkills())) {
            throw new IllegalArgumentException("Enemy rules reference an unknown combat skill");
        }
        String characterRevision = characters.isEmpty() ? "" : "\n" + characters;
        // Appended only when present, so battles without Canto I enemies keep their frozen hashes.
        String enemyRevision = enemies.isEmpty() ? "" : "\nenemy_combat_v1\n" + enemies;
        this.rulesHash = digest("ranked_battle_v1\n" + skillIndex + "\n" + itemIndex + "\n" + retreatStress
                + "\n" + plannerRevision + characterRevision + enemyRevision);
        this.prologue = false;
        this.duel = false;
        this.roomInteractions = true;
        this.stilling = false;
        this.scriptedFalls = Map.of();
    }

    private RankedBattle(RankedBattle base, Map<String, Integer> falls, boolean duel) {
        this(base, falls, duel, base.roomInteractions, false);
    }

    private RankedBattle(RankedBattle base, Map<String, Integer> falls, boolean duel, boolean roomInteractions, boolean stilling) {
        this.roomInteractions = roomInteractions;
        this.stilling = stilling;
        var ordered = new TreeMap<String, Integer>();
        falls.forEach((id, round) -> {
            identifier(id);
            range("scripted fall round", round, 1, 100);
            ordered.put(id, round);
        });
        skills = base.skills;
        items = base.items;
        retreatStress = base.retreatStress;
        planner = base.planner;
        characters = base.characters;
        enemies = base.enemies;
        prologue = roomInteractions && !stilling ? !duel : base.prologue;
        this.duel = duel;
        scriptedFalls = Collections.unmodifiableMap(ordered);
        rulesHash = digest(base.rulesHash + (stilling ? "\nstilling_v1" : !roomInteractions ? "\ncombat_only_rooms"
                : duel ? "\nhunt_duel_v1" : "\nprologue " + ordered));
    }

    /**
     * The same battle under prologue rules: a party member at 0 HP never takes the deathblow (it has fallen), the party
     * loses when every member has fallen, and each scripted unit falls at the start of its round if it still stands.
     */
    public RankedBattle prologue(Map<String, Integer> falls) { return new RankedBattle(this, falls, false); }

    /** Both sides wait for their own account in a temporary bounty hunt. */
    public RankedBattle duel() { return new RankedBattle(this, Map.of(), true); }

    public Accepted begin(int seed, long priorSequence, String encounterId, List<Unit> party, List<Unit> enemies,
                          int light, int retreatLightAdjustment, boolean sealed, Opening opening,
                          Map<String, Integer> stock) {
        return begin(seed, priorSequence, encounterId, party, enemies, light, retreatLightAdjustment, sealed, opening, stock, null);
    }

    public Accepted begin(int seed, long priorSequence, String encounterId, List<Unit> party, List<Unit> enemies,
                          int light, int retreatLightAdjustment, boolean sealed, Opening opening,
                          Map<String, Integer> stock, ExpeditionStress mind) {
        identifier(encounterId);
        Objects.requireNonNull(opening);
        range("lantern light", light, 0, 100);
        range("retreat light adjustment", retreatLightAdjustment, -100, 100);
        var fighters = new ArrayList<Fighter>();
        var chosen = new HashSet<String>();
        deploy(party, Side.PARTY, fighters, chosen);
        deploy(enemies.stream().map(unit -> lit(unit, light)).toList(), Side.ENEMY, fighters, chosen);
        for (var entry : stock.entrySet()) {
            if (item(entry.getKey()) == null && !CantoBoss.OIL.equals(entry.getKey()))
                throw new IllegalArgumentException("Unknown item: " + entry.getKey());
            range("item quantity", entry.getValue(), 0, 1000);
        }
        var state = new State(rulesHash, seed, priorSequence, encounterId, light, retreatLightAdjustment, sealed, opening,
                0, List.of(), 0, fighters, List.of(), List.of(), stock, Outcome.ACTIVE, 0, List.of(), List.of(), Map.of());
        var run = new Run(state, mind);
        run.emit("battle_started", "encounter_id", encounterId, "opening", wire(opening));
        run.bindOaths(party);
        run.advance();
        return run.accepted();
    }

    private static final String MOONDEW_USED = "forge_raw_used";
    private static final Map<String, Item> FORGE_ITEMS = Map.of(
            ForgeSupplies.RAW, new Item(ForgeSupplies.RAW, Target.SELF, 3, List.of()),
            ForgeSupplies.MOON_TONIC, new Item(ForgeSupplies.MOON_TONIC, Target.PARTY, 4, List.of()),
            ForgeSupplies.CLOT_TONIC, new Item(ForgeSupplies.CLOT_TONIC, Target.PARTY, 0, List.of(Status.BLEED)));

    private Item item(String id) {
        return FORGE_ITEMS.containsKey(id) ? FORGE_ITEMS.get(id) : items.get(id);
    }

    private boolean itemAvailable(State state, String id) {
        return item(id) != null && state.items().getOrDefault(id, 0) > 0
                && (!id.equals(ForgeSupplies.RAW) || !state.items().containsKey(MOONDEW_USED));
    }

    public Result command(State state, Action action) {
        return command(state, action, null);
    }

    public Result command(State state, Action action, ExpeditionStress mind) {
        return command(state, action, mind, null);
    }

    /** Only the hosted expedition can reserve allies. They enter before the next round begins. */
    public record Reinforcements(List<Unit> units, Map<String, Integer> supplies, java.util.Set<String> withdraw, List<String> ranks) {
        public Reinforcements(List<Unit> units, Map<String, Integer> supplies) {
            this(units, supplies, java.util.Set.of(), List.of());
        }
        public Reinforcements(List<Unit> units, Map<String, Integer> supplies, java.util.Set<String> withdraw) {
            this(units, supplies, withdraw, List.of());
        }
        public Reinforcements {
            units = List.copyOf(units);
            supplies = Map.copyOf(supplies);
            withdraw = java.util.Set.copyOf(withdraw);
            ranks = List.copyOf(ranks);
            if (ranks.size() > 4 || ranks.stream().distinct().count() != ranks.size())
                throw new IllegalArgumentException("Invalid deployment");
        }
    }

    public Result command(State state, Action action, ExpeditionStress mind, Reinforcements allies) {
        return command(state, action, mind, allies, null);
    }

    /** The expedition authority supplies the auxiliary target, never a client. */
    public record RaidTurn(String target, int remaining, String bound, boolean peerCalm) {
        boolean broken() { return remaining == 0; }
        public boolean cuts(Action action) {
            return !target.isEmpty() && !broken() && action instanceof UseSkill use
                    && "raid:break".equals(use.skillId()) && target.equals(use.targetId());
        }
    }

    /** Import only the linked boss body. Both clocks, turn cursors, party effects and inventories stay local. */
    public State syncRaid(State state, Fighter source, Outcome outcome) {
        var local = state.fighter(source.id());
        if (local == null || !modernBoss(local) || local.maxHp() != source.maxHp())
            throw new IllegalArgumentException("Mismatched raid boss");
        var run = new Run(state, null);
        if (bossPhase(local) < bossPhase(source)) {
            run.changePhase(local);
            local = run.fighters.get(source.id());
        }
        if (bossPhase(local) != bossPhase(source)) throw new IllegalStateException("Raid phase drift");
        run.fighters.put(local.id(), source.dead()
                ? new Fighter(local.unit(), Side.ENEMY, 0, 0, List.of()) : local.health(source.hp()));
        var updated = run.snapshot();
        var intents = updated.intents();
        var ahead = updated.nextIntents();
        if (bossPhase(state.fighter(source.id())) != bossPhase(source)) {
            intents = intents.stream().filter(i -> !i.enemyId().equals(source.id())).toList();
            ahead = ahead.stream().filter(i -> !i.enemyId().equals(source.id())).toList();
        }
        return new State(state.rulesHash(), state.seed(), state.sequence(), state.encounterId(), state.light(),
                state.retreatLightAdjustment(), state.sealed(), state.opening(), state.round(), state.order(),
                state.turnIndex(), updated.fighters(), state.aging(), intents, state.items(), outcome,
                outcome == Outcome.RETREAT ? retreatStress : 0, state.nextOrder(), ahead, updated.bosses());
    }

    public Result command(State state, Action action, ExpeditionStress mind, Reinforcements allies, RaidTurn raid) {
        if (!rulesHash.equals(state.rulesHash())) return new Rejected(state, "rules_mismatch", false);
        Fighter actor = state.fighter(state.actorId());
        if (actor == null || !duel && actor.side() != Side.PARTY) return new Rejected(state, "battle_inactive", false);
        boolean cut = raid != null && raid.cuts(action);
        if (!cut && !valid(state, actor, action)) return new Rejected(state, "invalid_command", false);
        if (raid != null && action instanceof Move move
                && (actor.id().equals(raid.bound()) || move.targetId().equals(raid.bound())))
            return new Rejected(state, "root_bound", false);
        var run = new Run(state, mind);
        run.allies = allies;
        // The last hit must take effect before an enemy response in this very turn.
        run.raid = cut ? new RaidTurn(raid.target(), raid.remaining() - 1, raid.bound(), raid.peerCalm()) : raid;
        if (cut) run.emit("raid_objective_hit", "actor_id", actor.id(), "target_id", raid.target());
        else run.execute(actor, action);
        if (action instanceof UseItem use && use.itemId().equals(ForgeSupplies.RAW)) {
            run.stock.put(MOONDEW_USED, 1);
            return run.accepted();
        }
        run.stock.remove(MOONDEW_USED);
        run.flushStress();
        run.finishTurn();
        run.advance();
        return run.accepted();
    }

    /** An accepted equipment wear event can change stats before the next player decision. */
    /** #519: raises every living enemy's speed. The planned order and shown intents stay, so it counts from the next plan. */
    public State hasten(State state, int bonus) {
        range("speed bonus", bonus, 1, 10);
        var fighters = state.fighters().stream().map(fighter -> {
            if (fighter.dead() || fighter.side() != Side.ENEMY) return fighter;
            Unit u = fighter.unit();
            Stats s = u.stats();
            var faster = new Stats(s.classHp(), s.level(), s.vitality(), s.strength(), s.dexterity(), s.intelligence(), s.wisdom(),
                    s.luck(), Math.min(1000, s.speed() + bonus), s.weaponAccuracy(), s.weaponCrit(), s.dodge(), s.protection(),
                    s.deathblowBonus(), s.resistance());
            return new Fighter(new Unit(u.id(), u.size(), faster, u.weaponMin(), u.weaponMax(), u.skills(), u.hp(), u.conditions()),
                    fighter.side(), fighter.rank(), fighter.hp(), fighter.conditions());
        }).toList();
        return new State(state.rulesHash(), state.seed(), state.sequence(), state.encounterId(), state.light(),
                state.retreatLightAdjustment(), state.sealed(), state.opening(), state.round(), state.order(),
                state.turnIndex(), fighters, state.aging(), state.intents(), state.items(), state.outcome(), state.retreatStress(),
                state.nextOrder(), state.nextIntents(), state.bosses());
    }

    public State refreshGear(State state, Map<String, Unit> updated) {
        if (updated.isEmpty()) return state;
        var fighters = state.fighters().stream().map(fighter -> {
            Unit unit = updated.get(fighter.id());
            if (fighter.dead() || unit == null) return fighter;
            var conditions = new ArrayList<>(fighter.conditions());
            conditions.removeIf(condition -> equipmentMarker(condition.status()));
            unit.conditions().stream().filter(condition -> equipmentMarker(condition.status())).forEach(conditions::add);
            return new Fighter(unit, fighter.side(), fighter.rank(), fighter.hp(), conditions);
        }).toList();
        return new State(state.rulesHash(), state.seed(), state.sequence(), state.encounterId(), state.light(),
                state.retreatLightAdjustment(), state.sealed(), state.opening(), state.round(), state.order(),
                state.turnIndex(), fighters, state.aging(), state.intents(), state.items(), state.outcome(), state.retreatStress(),
                state.nextOrder(), state.nextIntents(), state.bosses());
    }

    public Preview preview(State state, String skillId, String targetId) {
        if (skillId == null || !rulesHash.equals(state.rulesHash())) return null;
        Fighter actor = state.fighter(state.actorId());
        if (actor == null || !duel && actor.side() != Side.PARTY) return null;
        Skill skill = skills.get(skillId);
        var selection = new UseSkill(skillId, targetId);
        if (!valid(state, actor, selection)) return null;
        Fighter target = defended(state, actor, skill, state.fighter(targetId));
        return new Preview(skillId, targetId, hit(state, actor, target, skill));
    }

    /** Read-only normal-frame estimate using the same target redirection and chance as the actual roll. */
    public Integer publicCritPercent(State state, String skillId, String targetId) {
        if (preview(state, skillId, targetId) == null) return null;
        Skill skill = skills.get(skillId);
        if (skill.kind() == Kind.EFFECT || characters.rules(skill.id()).healPercent() != 0) return null;
        Fighter actor = state.fighter(state.actorId());
        Fighter target = defended(state, actor, skill, state.fighter(targetId));
        return critChance(state, actor, target, skill);
    }

    /** Non-critical healing after a successful roll, including the current target's modifiers. */
    public List<Integer> publicHealRange(State state, String skillId, String targetId) {
        if (preview(state, skillId, targetId) == null) return List.of();
        Skill skill = skills.get(skillId);
        if (skill.kind() != Kind.HEAL) return List.of();
        Fighter actor = state.fighter(state.actorId());
        Fighter target = defended(state, actor, skill, state.fighter(targetId));
        return List.of(healAmount(state, actor, target, skill, skill.rollMin(), false),
                healAmount(state, actor, target, skill, skill.rollMax(), false));
    }

    private int healAmount(State state, Fighter actor, Fighter target, Skill skill, int rolled, boolean critical) {
        int percent = characters.rules(skill.id()).healPercent();
        if (percent > 0) return Math.max(1, target.maxHp() * percent / 100);
        int perHero = enemies.rules(skill.id()).healPerBlighted();
        long blighted = perHero == 0 ? 0 : state.living(Side.PARTY).stream()
                .filter(hero -> hero.condition(Status.BLIGHT) != null).count();
        if (modernBoss(actor) && perHero > 0) return perHero * (int) Math.min(3, blighted);
        long healing = CombatMath.healing(rolled, actor.stats().wisdom()) + perHero * blighted;
        if (target.lastBreath() && characters.perks(actor.id()).fieldSurgery()) healing = healing * 3 / 2;
        return Math.toIntExact(CombatMath.critical(healing, critical));
    }

    private int critChance(State state, Fighter actor, Fighter target, Skill skill) {
        int chance = rawCrit(state, actor, skill);
        if (characters.perks(actor.id()).opportunist() && actor.side() != target.side()
                && (target.condition(Status.MARK) != null || target.condition(Status.STUN) != null
                || state.round() == 1 && state.opening() == Opening.ADVANTAGE)) chance += 15;
        return clamp(chance, 0, 40);
    }

    public Options options(State state) {
        Fighter actor = state.fighter(state.actorId());
        if (actor == null || !duel && actor.side() != Side.PARTY || !rulesHash.equals(state.rulesHash())) {
            return new Options(Map.of(), List.of(), Map.of(), null);
        }
        var choices = new LinkedHashMap<String, List<String>>();
        for (String id : actor.unit().skills()) {
            choices.put(id, targets(state, actor, skills.get(id)).stream().map(Fighter::id).toList());
        }
        for (var boss : state.living(Side.ENEMY)) {
            String interaction = bossInteraction(state, actor, boss);
            if (!interaction.isEmpty()) choices.put(interaction, List.of(actor.id()));
        }
        var stock = new TreeMap<String, List<String>>();
        state.items().forEach((id, remaining) -> {
            if (itemAvailable(state, id)) stock.put(id, itemTargets(state, actor, item(id)).stream().map(Fighter::id).toList());
        });
        return new Options(Collections.unmodifiableMap(choices), adjacent(state, actor),
                Collections.unmodifiableMap(stock), state.sealed() ? null : retreatChance(state));
    }

    /** The Moonwatch Beast hunts by light: sharper in Bright light, blunter in Dark (#288). */
    private Unit lit(Unit unit, int light) {
        var rules = this.enemies.unit(unit.id());
        if (rules == null || !rules.lightHunter() || light > 25 && light <= 75) return unit;
        int sign = light > 75 ? 1 : -1;
        var s = unit.stats();
        var stats = new Stats(s.classHp(), s.level(), s.vitality(), s.strength(), s.dexterity(), s.intelligence(), s.wisdom(),
                s.luck(), s.speed(), s.weaponAccuracy() + 10 * sign, s.weaponCrit() + 5 * sign, s.dodge(), s.protection(),
                s.deathblowBonus(), s.resistance());
        return new Unit(unit.id(), unit.size(), stats, unit.weaponMin(), unit.weaponMax(), unit.skills(), unit.hp(),
                unit.conditions());
    }

    private void deploy(List<Unit> units, Side side, List<Fighter> fighters, Set<String> seen) {
        if (units.isEmpty()) throw new IllegalArgumentException("Both sides need a living fighter");
        int rank = 1;
        for (Unit unit : units) {
            if (!seen.add(unit.id())) throw duplicate(unit.id());
            if (rank + unit.size() > 5) throw new IllegalArgumentException("Formation exceeds four ranks");
            if (unit.skills().size() != new HashSet<>(unit.skills()).size()
                    || !skills.keySet().containsAll(unit.skills())) {
                throw new IllegalArgumentException("Unknown or duplicate skill for " + unit.id());
            }
            if (side == Side.ENEMY && !duel) planner.validateEnemy(unit);
            fighters.add(new Fighter(unit, side, rank, unit.hp(), unit.conditions()));
            rank += unit.size();
        }
    }

    private boolean valid(State state, Fighter actor, Action action) {
        return switch (action) {
            case null -> false;
            case UseSkill use -> use.skillId() != null && (bossInteractionValid(state, actor, use) || actor.unit().skills().contains(use.skillId())
                    && targets(state, actor, skills.get(use.skillId())).stream()
                    .anyMatch(target -> target.id().equals(use.targetId())));
            case Move move -> adjacent(state, actor).contains(move.targetId());
            case UseItem use -> actor.side() == Side.PARTY && use.itemId() != null
                    && itemAvailable(state, use.itemId()) && itemTargets(state, actor, item(use.itemId()))
                    .stream().anyMatch(target -> target.id().equals(use.targetId()));
            case Pass ignored -> true;
            case Retreat ignored -> actor.side() == Side.PARTY && !state.sealed();
        };
    }

    public RankedBattle withoutRoomInteractions() {
        return new RankedBattle(this, scriptedFalls, duel, false, false);
    }

    /** #519: in its last phase a Tidewarden that sees a Calm party for two rounds in a row is stilled (CANTO_I_PLAN §6). */
    public RankedBattle withStilling() {
        return new RankedBattle(this, scriptedFalls, duel, roomInteractions, true);
    }

    /** Whether this front has been Calm for two of the boss's turns in a row. */
    public boolean calm(State state, String boss) { return new CantoBoss.Turn(state.bosses().get(boss)).quiet >= 2; }

    private String bossInteraction(State state, Fighter actor, Fighter boss) {
        if (!roomInteractions) return "";
        if (actor.side() != Side.PARTY || !modernBoss(boss)) return "";
        var kind = CantoBoss.kind(boss.id());
        var turn = new CantoBoss.Turn(state.bosses().get(boss.id()));
        if (kind == CantoBoss.Kind.ROOT && phaseOf(boss) == 0 && turn.burned == 0
                && state.items().getOrDefault(CantoBoss.OIL, 0) > 0) return CantoBoss.BURN;
        if (actor.rank() + actor.size() - 1 < 3 || turn.interactionRound == state.round()) return "";
        if (kind == CantoBoss.Kind.MOON && turn.shutter == 0) return CantoBoss.SHUTTER;
        if (kind == CantoBoss.Kind.MATRIARCH && turn.tide > 0) return CantoBoss.SLUICE;
        return "";
    }

    private boolean bossInteractionValid(State state, Fighter actor, UseSkill use) {
        return actor.id().equals(use.targetId()) && List.of(CantoBoss.SLUICE, CantoBoss.SHUTTER, CantoBoss.BURN).contains(use.skillId())
                && state.living(Side.ENEMY).stream().anyMatch(boss -> use.skillId().equals(bossInteraction(state, actor, boss)));
    }

    private boolean modernBoss(Fighter unit) {
        var rule = enemies.unit(unit.id());
        return rule != null && rule.phases().size() == 3 && CantoBoss.kind(unit.id()) != null;
    }

    private int phaseOf(Fighter unit) { return enemies.unit(unit.id()).phaseOf(unit.unit()); }

    public int bossPhase(Fighter fighter) { return modernBoss(fighter) ? phaseOf(fighter) + 1 : 0; }

    public Map<String, Map<String, Object>> bossView(State state) {
        var view = new TreeMap<String, Map<String, Object>>();
        for (var unit : state.living(Side.ENEMY)) {
            if (!modernBoss(unit)) continue;
            var t = new CantoBoss.Turn(state.bosses().get(unit.id()));
            var row = new TreeMap<String, Object>();
            row.put("tide", t.tide);
            row.put("shutter", t.shutter > 0);
            row.put("burned", t.burned > 0);
            row.put("vulnerable", t.vulnerability);
            row.put("calm", Math.min(2, t.quiet));
            if (t.pending != null) {
                row.put("skill_id", t.pending.skill());
                row.put("ranks", t.pending.ranks());
                row.put("targets", t.pending.targets());
                row.put("damage", t.pending.damage());
                row.put("threshold", t.pending.threshold());
            }
            if (t.mark != null && !state.fighter(t.mark.target()).dead()) {
                row.put("mark_skill", t.mark.skill());
                row.put("mark_target", t.mark.target());
            }
            view.put(unit.id(), row);
        }
        return view;
    }

    private static List<Fighter> rankedTargets(State state, Fighter actor, Target target) {
        return switch (target) {
            case SELF -> List.of(actor);
            case ALLY, PARTY -> state.living(actor.side());
            case OPPONENT -> state.living(actor.side() == Side.PARTY ? Side.ENEMY : Side.PARTY);
        };
    }

    private List<Fighter> targets(State state, Fighter actor, Skill skill) {
        int weapon = power(actor, Status.FORGED_WEAPON);
        boolean thrust = skill.id().endsWith("knight_strike") && weapon == 9;
        boolean shortSword = skill.id().endsWith("rogue_shiv") && weapon == 7;
        if (!occupiesAny(actor, skill.actorRanks()) && !(shortSword && actor.rank() == 3)) return List.of();
        var requirement = characters.rules(skill.id()).requirement();
        var available = rankedTargets(state, actor, skill.target()).stream()
                .filter(value -> occupiesAny(value, skill.targetRanks()) || thrust
                        && skill.targetRanks().contains(value.rank() - 1))
                // Prologue: a fallen party member is down; enemies attack those still standing.
                .filter(value -> !(prologue && skill.target() == Target.OPPONENT && value.side() == Side.PARTY
                        && value.lastBreath()))
                .filter(value -> requirement == CharacterCombat.Requirement.ANY
                        || value.lastBreath() && (value.rank() == actor.rank() + actor.size()
                        || actor.rank() == value.rank() + value.size())).toList();
        if (skill.target() == Target.OPPONENT) {
            var taunters = available.stream().filter(value -> value.condition(Status.TAUNT) != null).toList();
            if (!taunters.isEmpty()) return taunters;
        }
        return available;
    }

    private static List<Fighter> itemTargets(State state, Fighter actor, Item item) {
        var targets = rankedTargets(state, actor, item.target());
        if (item.id().equals(ForgeSupplies.RAW)) return targets.stream().filter(target -> target.hp() < target.maxHp()).toList();
        if (FORGE_ITEMS.containsKey(item.id())) return targets.stream().filter(target -> target.condition(Status.REGEN) == null
                && (target.hp() < target.maxHp() || target.condition(Status.BLEED) != null)).toList();
        return targets;
    }

    static Fighter defended(State state, Fighter actor, Skill skill, Fighter target) {
        if (skill.target() != Target.OPPONENT) return target;
        Condition guard = target.condition(Status.GUARD);
        Fighter protector = guard == null ? null : state.fighter(guard.sourceId());
        if (protector != null && !protector.dead() && protector.side() == target.side()
                && !protector.id().equals(actor.id())) return protector;
        return target;
    }

    /** A protected party target can redirect an intended attack to a dying guard. */
    public String actualIntentTarget(State state, Intent intent) {
        Fighter actor = state.fighter(intent.enemyId());
        Fighter target = state.fighter(intent.action().targetId());
        if (actor == null || target == null || target.dead()) return intent.action().targetId();
        return defended(state, actor, skills.get(intent.action().skillId()), target).id();
    }

    private static boolean occupiesAny(Fighter fighter, Set<Integer> ranks) {
        return ranks.contains(fighter.rank()) || fighter.size() == 2 && ranks.contains(fighter.rank() + 1);
    }

    private static List<String> adjacent(State state, Fighter actor) {
        return state.living(actor.side()).stream().filter(fighter ->
                fighter.rank() == actor.rank() + actor.size() || actor.rank() == fighter.rank() + fighter.size())
                .map(Fighter::id).toList();
    }

    static int hit(State state, Fighter actor, Fighter target, Skill skill) {
        // Support skills succeed at their accuracy: 100 is certain, a prayer may fail (GDD §7.4 Priestess).
        if (skill.target() != Target.OPPONENT && (skill.kind() == Kind.HEAL || skill.kind() == Kind.EFFECT)) {
            return clamp(skill.accuracy(), 0, 100);
        }
        int lastBreath = actor.lastBreath() ? 10 : 0;
        return clamp(skill.accuracy() + actor.stats().weaponAccuracy() + actor.stats().dexterity() - 10
                + lightAccuracy(state.light(), actor.side()) - target.stats().dodge()
                - lastBreath - power(actor, Status.BLIND), 5, 95);
    }

    private static int lightAccuracy(int light, Side side) {
        if (side == Side.ENEMY || light > 50) return 0;
        return light <= 25 ? -10 : -5;
    }

    static int crit(State state, Fighter actor, Skill skill) {
        return clamp(rawCrit(state, actor, skill), 0, 40);
    }

    private static int rawCrit(State state, Fighter actor, Skill skill) {
        int lightBonus = actor.side() == Side.PARTY && state.light() <= 50 ? (state.light() <= 25 ? 6 : 3) : 0;
        return skill.crit() + actor.stats().weaponCrit() + (actor.stats().luck() - 10) / 2 + lightBonus;
    }

    public static int retreatChance(State state) {
        return clamp(60 + 3 * (averageSpeed(state.living(Side.PARTY)) - averageSpeed(state.living(Side.ENEMY)))
                + state.retreatLightAdjustment(), 10, 90);
    }

    private static int averageSpeed(List<Fighter> team) {
        return team.stream().mapToInt(fighter -> fighter.stats().speed()).sum() / Math.max(1, team.size());
    }

    public static boolean equipmentMarker(Status status) {
        return status == Status.DULL || status == Status.FORGED_WEAPON || status == Status.FORGED_ARMOR
                || status == Status.FORGED_TRINKET;
    }

    private static int power(Fighter fighter, Status status) {
        Condition active = fighter.condition(status);
        return active == null ? 0 : active.power();
    }

    private final class Run {
        private final State start;
        private final long sequence;
        private final CommandRandom random;
        private final List<Map<String, Object>> events = new ArrayList<>();
        private final ExpeditionStress mind;
        private final ArrayList<ExpeditionStress.Source> stressSources = new ArrayList<>();
        private final List<CharacterCombat.Signal> characterSignals = new ArrayList<>();
        private final Map<String, Fighter> fighters = new LinkedHashMap<>();
        private final Map<String, Integer> stock;
        private final Map<String, CantoBoss.Turn> bossTurns = new TreeMap<>();
        private int round;
        private List<String> order;
        private int turn;
        private List<Condition> aging;
        private final Set<Status> refreshed = new HashSet<>();
        private List<Intent> intents;
        private List<String> nextOrder;
        private List<Intent> nextIntents;
        private Outcome outcome;

        Run(State state, ExpeditionStress mind) {
            start = state;
            this.mind = mind;
            sequence = Math.incrementExact(state.sequence());
            random = new CommandRandom(state.seed(), sequence);
            state.fighters().forEach(unit -> fighters.put(unit.id(), unit));
            stock = new TreeMap<>(state.items());
            round = state.round();
            order = state.order();
            turn = state.turnIndex();
            aging = state.aging();
            state.bosses().forEach((id, saved) -> bossTurns.put(id, new CantoBoss.Turn(saved)));
            intents = state.intents();
            nextOrder = state.nextOrder();
            nextIntents = state.nextIntents();
            outcome = state.outcome();
        }

        State snapshot() {
            return new State(rulesHash, start.seed(), sequence, start.encounterId(), start.light(),
                    start.retreatLightAdjustment(), start.sealed(),
                    start.opening(), round, order, turn, List.copyOf(fighters.values()), aging, intents, stock, outcome,
                    outcome == Outcome.RETREAT ? retreatStress : 0, nextOrder, nextIntents, bossSnapshot());
        }

        private Map<String, CantoBoss.Progress> bossSnapshot() {
            var result = new TreeMap<String, CantoBoss.Progress>();
            bossTurns.forEach((id, turn) -> result.put(id, turn.snapshot()));
            return result;
        }

        Accepted accepted() { return new Accepted(snapshot(), events, characterSignals, withdrawn); }

        void bindOaths(List<Unit> party) {
            var partyIds = party.stream().map(Unit::id).toList();
            for (var unit : party) {
                String ward = characters.perks(unit.id()).oathWardId();
                if (ward.isEmpty()) continue;
                if (ward.equals(unit.id()) || !partyIds.contains(ward)) {
                    throw new IllegalArgumentException("Oath ward must be another deployed party member: " + ward);
                }
                signal(CharacterCombat.Hook.OATH_BOUND, unit.id(), ward, 0);
            }
        }

        private void signal(CharacterCombat.Hook type, String actor, String target, int amount) {
            characterSignals.add(new CharacterCombat.Signal(type, actor, target, amount));
            if (mind == null) return;
            switch (type) {
                case ACTOR_STRESS -> stress(ExpeditionStress.Source.direct(actor, actor, amount, "actor_stress"));
                case TARGET_STRESS -> stress(ExpeditionStress.Source.direct(actor, target, amount, "target_stress"));
                case OATH_WARD_DIED, OATH_WARD_PROTECTED -> stress(ExpeditionStress.Source.direct(actor, actor, amount,
                        type.name().toLowerCase(java.util.Locale.ROOT)));
                case REVEAL_INTENT -> stress(new ExpeditionStress.Source(ExpeditionStress.Cause.REVEAL, actor, target, amount, ""));
                default -> { }
            }
        }

        private void stress(ExpeditionStress.Source source) {
            if (mind != null) stressSources.add(source);
        }

        private void flushStress() {
            for (int index = 0; index < stressSources.size(); index++) {
                var party = fighters.values().stream().filter(unit -> unit.side() == Side.PARTY)
                        .sorted(Comparator.comparingInt(Fighter::rank))
                        .map(unit -> new ExpeditionStress.Member(unit.id(), unit.hp(), unit.maxHp(), unit.dead())).toList();
                var effect = mind.apply(new ExpeditionStress.Frame(start.seed(), sequence, round, party), stressSources.get(index));
                effect.events().stream().filter(event -> !"last_breath".equals(event.type()))
                        .map(StressMind.Event::payload).forEach(events::add);
                for (var change : effect.vitals()) {
                    Fighter unit = fighters.get(change.id());
                    if (!unit.dead() && unit.hp() > 0 && change.hp() == 0) {
                        applyHealth(unit, 0 - unit.hp());
                        emit("last_breath", "unit_id", unit.id());
                        stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.LAST_BREATH, unit.id(), unit.id()));
                    }
                }
            }
            stressSources.clear();
        }

        void emit(String type, Object... fields) {
            var event = new TreeMap<String, Object>();
            event.put("type", type);
            for (int i = 0; i < fields.length; i += 2) event.put((String) fields[i], fields[i + 1]);
            events.add(Collections.unmodifiableMap(event));
        }

        void advance() {
            if (round > 0) turn++;
            while (outcome == Outcome.ACTIVE && !resolved()) {
                if (turn >= order.size()) {
                    startRound();
                    continue;
                }
                Fighter actor = fighters.get(order.get(turn));
                if (actor.dead()) {
                    turn++;
                    continue;
                }
                emit("turn_started", "actor_id", actor.id());
                aging = actor.conditions();
                refreshed.clear();
                var regen = actor.condition(Status.REGEN);
                if (regen != null) applyHealth(actor, regen.power());
                tickDamage(actor.id());
                flushStress();
                actor = fighters.get(actor.id());
                if (!actor.dead() && !resolved()) {
                    if (actor.condition(Status.STUN) != null) {
                        emit("status_tick", "unit_id", actor.id(), "status_id", wire(Status.STUN));
                        execute(actor, new Pass());
                    } else if (duel || actor.side() == Side.PARTY) {
                        if (!duel) planAheadIfLastPartyTurn();
                        stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.ACTIVE_TURN, actor.id(), actor.id()));
                        flushStress();
                        return;
                    } else if (modernBoss(actor)) {
                        bossTurn(actor);
                    } else {
                        UseSkill choice = enemyAction(actor);
                        execute(actor, choice == null ? new Pass() : choice);
                    }
                }
                flushStress();
                finishTurn();
                turn++;
            }
            if (outcome == Outcome.VICTORY) {
                stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.VICTORY, "", ""));
                flushStress();
            }
            emit("battle_ended", "outcome", wire(outcome));
        }

        private boolean resolved() {
            if (outcome != Outcome.ACTIVE) return true;
            boolean party = false;
            boolean enemy = false;
            for (Fighter fighter : fighters.values()) {
                if (!fighter.dead()) {
                    if (fighter.side() == Side.PARTY) party |= !(prologue && fighter.lastBreath());
                    else enemy = true;
                }
            }
            if (!party) outcome = Outcome.DEFEAT;
            else if (!enemy || raid != null && fighters.values().stream().anyMatch(f -> modernBoss(f) && f.dead()))
                outcome = Outcome.VICTORY;
            return outcome != Outcome.ACTIVE;
        }

        private Reinforcements allies;
        private RaidTurn raid;
        private final Map<String, Fighter> withdrawn = new TreeMap<>();

        private void rotateOut() {
            for (String id : allies.withdraw()) {
                var fighter = fighters.remove(id);
                if (fighter == null || fighter.side() != Side.PARTY) throw new IllegalStateException("Invalid reserve");
                withdrawn.put(id, fighter);
            }
            int rank = 1;
            for (var fighter : snapshot().living(Side.PARTY)) {
                fighters.put(fighter.id(), new Fighter(fighter.unit(), Side.PARTY, rank, fighter.hp(), fighter.conditions()));
                rank += fighter.size();
            }
            // The old plan can target a withdrawn hero. Replan once using the actual deployed ranks.
            nextOrder = List.of();
            nextIntents = List.of();
        }

        private void startRound() {
            if (round > 0) emit("round_ended", "round", round);
            round++;
            // A death on the last action may invalidate the approved line. Do not swap or spend stock.
            if (allies != null && allies.ranks().stream().anyMatch(id -> fighters.containsKey(id) && fighters.get(id).dead()))
                allies = null;
            if (allies != null) {
                if (!allies.withdraw().isEmpty()) rotateOut();
                int rank = 1 + fighters.values().stream().filter(f -> f.side() == Side.PARTY && !f.dead())
                        .mapToInt(Fighter::size).sum();
                var scheduled = new ArrayList<>(nextOrder);
                for (var unit : allies.units()) {
                    if (fighters.containsKey(unit.id())) throw new IllegalStateException("Duplicate reinforcement");
                    fighters.put(unit.id(), new Fighter(unit, Side.PARTY, rank, unit.hp(), unit.conditions()));
                    rank += unit.size();
                    // Preserve the telegraphed order. New arrivals act last in their joining round.
                    if (!nextOrder.isEmpty()) scheduled.add(unit.id());
                }
                nextOrder = List.copyOf(scheduled);
                if (!allies.ranks().isEmpty()) {
                    int position = 1;
                    for (String id : allies.ranks()) {
                        var f = fighters.get(id);
                        fighters.put(id, new Fighter(f.unit(), f.side(), position, f.hp(), f.conditions()));
                        position += f.size();
                    }
                }
                allies.supplies().forEach((item, amount) -> stock.merge(item, amount, Math::addExact));
                allies = null;
            }
            turn = 0;
            aging = List.of();
            if (nextOrder.isEmpty()) planRound(round);
            order = nextOrder.stream().filter(id -> !fighters.get(id).dead()).toList();
            intents = nextIntents.stream().filter(intent -> !fighters.get(intent.enemyId()).dead()).toList();
            nextOrder = List.of();
            nextIntents = List.of();
            emit("round_started", "round", round);
            scriptedFalls.forEach((id, at) -> {
                Fighter unit = fighters.get(id);
                if (at == round && unit != null && !unit.dead() && unit.hp() > 0) {
                    applyHealth(unit, -unit.hp());
                    emit("last_breath", "unit_id", id);
                    if (unit.side() == Side.PARTY) {
                        stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.LAST_BREATH, id, id));
                    }
                }
            });
        }

        /** #240: at the last party decision of a round, plan the next one so its opening enemy actions are telegraphed. */
        private void planAheadIfLastPartyTurn() {
            if (!nextOrder.isEmpty()) return;
            for (int index = turn + 1; index < order.size(); index++) {
                Fighter later = fighters.get(order.get(index));
                if (later.side() == Side.PARTY && !later.dead() && later.condition(Status.STUN) == null) return;
            }
            planRound(round + 1);
        }

        private void planRound(int planned) {
            State prior = snapshot();
            var active = new ArrayList<Fighter>();
            active.addAll(prior.living(Side.PARTY));
            active.addAll(prior.living(Side.ENEMY));
            var roll = new LinkedHashMap<String, Integer>();
            active.forEach(fighter -> roll.put(fighter.id(), fighter.stats().speed() + random.below(8) + 1));
            active.sort(Comparator.comparingInt((Fighter fighter) -> openingPriority(fighter, planned))
                    .thenComparing(fighter -> roll.get(fighter.id()), Comparator.reverseOrder()));
            var plannedOrder = active.stream().map(Fighter::id).toList();
            var committed = new ArrayList<Intent>();
            for (Fighter enemy : duel ? List.<Fighter>of() : prior.living(Side.ENEMY)) {
                State context = planningContext(planned, plannedOrder, committed);
                if (modernBoss(enemy)) {
                    var choice = bossForecast(enemy);
                    if (choice != null) committed.add(new Intent(enemy.id(), choice));
                    continue;
                }
                var forced = forcedChoices(context, enemy);
                var choices = !forced.isEmpty() ? forced : enemy.unit().skills().stream()
                        .flatMap(id -> enemyOptions(context, enemy, id).stream()).toList();
                if (choices.isEmpty()) continue;
                UseSkill choice = planner.choose(context, enemy, choices, random);
                // A forced action (tell, scheduled skill, repeated strike) is committed even if the profile scores it 0.
                if (choice == null && !forced.isEmpty()) choice = forced.getFirst();
                verifyChoice(enemy, choices, choice);
                if (choice != null) committed.add(new Intent(enemy.id(), choice,
                        planner.crueltyTargets(context, enemy, choice)));
            }
            nextOrder = plannedOrder;
            nextIntents = List.copyOf(committed);
        }

        private int phaseThreshold(Fighter actor) {
            return actor.maxHp() * enemies.unit(actor.id()).phases().get(phaseOf(actor) + 1).hpPercent() / 100;
        }

        private int stressOf(Fighter hero) {
            return mind == null ? 0 : mind.stress(hero.id());
        }

        private int effectiveLight(Fighter actor) {
            var turn = bossTurns.get(actor.id());
            return CantoBoss.kind(actor.id()) == CantoBoss.Kind.MOON && turn != null && turn.shutter > 0
                    ? Math.min(start.light(), 25) : start.light();
        }

        private UseSkill bossForecast(Fighter actor) {
            var kind = CantoBoss.kind(actor.id());
            var t = bossTurns.getOrDefault(actor.id(), new CantoBoss.Turn(null));
            int phase = phaseOf(actor);
            if (phase < 2 && actor.hp() <= phaseThreshold(actor)) {
                return new UseSkill(enemies.unit(actor.id()).phases().get(phase + 1).tell(), actor.id());
            }
            var party = snapshot().living(Side.PARTY);
            if (party.isEmpty()) return null;
            int stress = party.stream().mapToInt(this::stressOf).max().orElse(0);
            String key = CantoBoss.rotation(kind, phase, t.step, stress, t, stilling);
            if (t.pending != null) {
                var targets = bossTargets(t.pending, party);
                return new UseSkill(key, targets.isEmpty() ? actor.id() : targets.getFirst().id());
            }
            if (key.isEmpty() || key.equals("rest")) return null;
            String skill = kind.skill(key);
            if (skills.get(skill).target() != Target.OPPONENT) return new UseSkill(skill, actor.id());
            return new UseSkill(skill, preferredTarget(key, party, t).id());
        }

        private Fighter preferredTarget(String key, List<Fighter> party, CantoBoss.Turn turn) {
            Fighter near = party.getFirst();
            Fighter far = party.getLast();
            return switch (key) {
                case "corpse_pull", "pounce", "deep_root", "current", "lost_howl", "howl", "murmur", "anchor" -> far;
                case "moon_mark", "trace" -> party.reversed().stream().filter(p -> p.condition(Status.BLEED) != null)
                        .findFirst().orElse(far);
                case "call_name" -> party.stream().filter(p -> p.condition(Status.BLIGHT) != null).findFirst().orElse(near);
                case "gaze", "mute" -> party.stream().max(Comparator.comparingInt(this::stressOf)
                        .thenComparingInt(Fighter::rank)).orElseThrow();
                case "bite" -> party.stream().min(Comparator.comparingInt(p -> p.hp() * 10000 / p.maxHp())).orElseThrow();
                case "fin" -> party.stream().filter(p -> CantoBoss.covers(p, 2)).findFirst().orElse(near);
                default -> near;
            };
        }

        private List<Fighter> bossTargets(CantoBoss.Pending pending, List<Fighter> party) {
            if (!pending.ranks().isEmpty()) {
                return party.stream().filter(hero -> pending.ranks().stream().anyMatch(rank -> CantoBoss.covers(hero, rank))).toList();
            }
            return party.stream().filter(hero -> pending.targets().contains(hero.id())).toList();
        }

        private void bossCue(Fighter boss, String skill, String cue, List<Integer> ranks, List<String> targets) {
            emit("boss_cue", "actor_id", boss.id(), "skill_id", skill, "cue", cue, "ranks", ranks, "targets", targets);
        }

        private void prepareBoss(Fighter actor, CantoBoss.Turn turn, String skill, List<Integer> ranks,
                                 List<String> targets, int threshold) {
            var party = snapshot().living(Side.PARTY);
            turn.pending = new CantoBoss.Pending(skill, ranks, targets,
                    targets.stream().map(id -> fighters.get(id).rank()).toList(),
                    party.stream().map(Fighter::id).toList(), 0, threshold);
            bossCue(actor, skill, "prepare", ranks, targets);
        }

        private void bossTurn(Fighter actor) {
            var kind = CantoBoss.kind(actor.id());
            var t = bossTurns.computeIfAbsent(actor.id(), ignored -> new CantoBoss.Turn(null));
            int phase = phaseOf(actor);
            if (phase < 2 && actor.hp() <= phaseThreshold(actor)) {
                String tell = enemies.unit(actor.id()).phases().get(phase + 1).tell();
                bossAnnounce(actor, tell, actor.id());
                attack(actor, skills.get(tell), actor);
                if (t.burned > 0) t.burned--;
                return;
            }
            t.vulnerability = 0;
            var party = snapshot().living(Side.PARTY);
            int highest = party.stream().mapToInt(this::stressOf).max().orElse(0);
            if (kind == CantoBoss.Kind.WARDEN && phase == 2) t.quiet = highest < 25 ? t.quiet + 1 : 0;
            if (stilling && t.quiet >= 2 && (raid == null || raid.peerCalm())) {
                still(actor);
                return;
            }
            if (t.mark != null && t.mark.skill().endsWith("_trace") && t.mark.expires() <= t.ordinary) t.mark = null;
            if (t.recovering) {
                if (t.burned > 0) t.burned--;
                t.recovering = false;
                emit("turn_skipped", "actor_id", actor.id());
                return;
            }
            if (t.pending != null) {
                if (t.pending.awaiting().stream().anyMatch(id -> !fighters.get(id).dead())) {
                    if (t.burned > 0) t.burned--;
                    emit("turn_skipped", "actor_id", actor.id());
                    return;
                }
                var pending = t.pending;
                t.pending = null;
                resolveBoss(actor, kind, phase, t, pending, party);
                if (kind == CantoBoss.Kind.ROOT && t.burned > 0) t.burned--;
                return;
            }

            String key = CantoBoss.rotation(kind, phase, t.step, highest, t, stilling);
            String fallback = switch (kind) {
                case ROOT -> phase == 0 ? "entangle" : "lash";
                case MOON -> "maul_chained";
                case MATRIARCH -> "bite";
                case WARDEN -> phase == 0 ? "undertow" : "current";
            };
            // While the brood is loose it covers the heart's rest with an extra telegraphed sweep.
            if (raid != null && !raid.broken() && kind == CantoBoss.Kind.ROOT && phase == 2
                    && key.equals("rest")) key = "canopy";
            if (key.equals("rest")) {
                if (t.burned > 0) t.burned--;
                t.step++;
                emit("turn_skipped", "actor_id", actor.id());
                return;
            }
            if (!key.equals("quiet_heart")) t.step++;
            Fighter near = party.getFirst();
            Fighter far = party.getLast();
            if (List.of("feed","feed_remnants").contains(key)
                    && (t.burned > 0 || party.stream().noneMatch(p -> p.condition(Status.BLIGHT) != null))) key = fallback;
            if (List.of("sprout","brood_call").contains(key)
                    && (t.burned > 0 || spawnFor(kind.skill(key)) == null)) key = fallback;
            if (raid != null && raid.broken()) {
                if (kind == CantoBoss.Kind.ROOT && (key.equals("feed") || key.equals("sprout"))) key = fallback;
                if (kind == CantoBoss.Kind.MOON && (key.equals("howl") || key.equals("lost_howl"))) key = fallback;
                if (kind == CantoBoss.Kind.MATRIARCH && (key.equals("gaze") || key.equals("trace"))) key = fallback;
                if (kind == CantoBoss.Kind.WARDEN && (key.equals("anchor") || key.equals("shell_wave"))) key = fallback;
            }
            if (key.equals("corpse_pull") && far.rank() == 1) key = "lash";
            if (key.equals("anchor") && party.size() < 2) key = "undertow";

            String id = kind.skill(key);
            Fighter target = preferredTarget(key, party, t);
            var pairs = List.of(List.of(3, 4), List.of(1, 2));
            var adjacent = List.of(List.of(3, 4), List.of(2, 3), List.of(1, 2));
            List<Integer> ranks = switch (key) {
                case "corpse_pull", "pounce", "crush" -> List.of(target.rank());
                case "chain_sweep" -> List.of(1, 2);
                case "canopy" -> t.alternation++ % 2 == 0 ? List.of(1, 3) : List.of(2, 4);
                case "crescent", "judgment" -> CantoBoss.paired(party, pairs, t.alternation++);
                case "shell_wave" -> CantoBoss.paired(party, adjacent, t.alternation++);
                default -> List.of();
            };
            if (!ranks.isEmpty() || List.of("feed","feed_remnants","moon_mark","mute","anchor").contains(key)) {
                List<String> locked = switch (key) {
                    case "anchor" -> List.of(near.id(), far.id());
                    case "moon_mark", "mute" -> List.of(target.id());
                    case "feed", "feed_remnants" -> party.stream().filter(p -> p.condition(Status.BLIGHT) != null)
                            .map(Fighter::id).toList();
                    default -> List.of();
                };
                int threshold = key.equals("canopy") ? (actor.maxHp() + 9) / 10
                        : key.equals("judgment") ? (actor.maxHp() * 8 + 99) / 100 : 0;
                prepareBoss(actor, t, id, ranks, locked, threshold);
                if (t.burned > 0) t.burned--;
                return;
            }

            if (key.equals("howl") || key.equals("murmur") || key.equals("lost_howl")) {
                boolean lost = key.equals("lost_howl") && effectiveLight(actor) <= 25;
                if (lost) {
                    bossCue(actor, id, "dark", List.of(), List.of(target.id()));
                    t.vulnerability = 20;
                }
                var victims = key.equals("lost_howl") ? List.of(target) : party.reversed().stream().limit(2).toList();
                bossAnnounce(actor, id, target.id());
                for (var hero : victims) {
                    actionEvent(actor, skills.get(id), hero, lost ? "miss" : "hit", 0);
                    if (!lost) signal(CharacterCombat.Hook.TARGET_STRESS, actor.id(), hero.id(), key.equals("howl") ? 5 : 6);
                }
            } else if (List.of("gaze","trace","call_name").contains(key)) {
                bossAnnounce(actor, id, target.id());
                actionEvent(actor, skills.get(id), target, "hit", 0);
                t.mark = new CantoBoss.Mark(id, target.id(), t.ordinary + (key.equals("trace") ? 3 : 1));
            } else if (List.of("still","quiet_heart").contains(key)) {
                bossAnnounce(actor, id, actor.id());
                actionEvent(actor, skills.get(id), actor, "hit", 0);
                t.vulnerability = key.equals("still") ? 20 : 30;
                t.lastQuiet = t.ordinary;
                if (key.equals("quiet_heart") && !stilling) t.quiet = 0;
            } else {
                Skill skill = skills.get(id);
                if (skill.target() == Target.SELF) target = actor;
                if (!targets(snapshot(), actor, skill).isEmpty()) {
                    bossAnnounce(actor, id, target.id());
                    bossStrike(actor, skill, List.of(target));
                } else emit("turn_skipped", "actor_id", actor.id());
            }
            if (key.equals("murmur")) t.lastQuiet = t.ordinary;
            t.ordinary++;
            if (t.shutter > 0) t.shutter--;
            if (t.burned > 0) t.burned--;
            if (kind == CantoBoss.Kind.MATRIARCH) {
                t.tide = Math.min(3, t.tide + (phase == 1 ? 2 : 1));
                if (t.tide == 3) {
                    String tide = kind.skill(List.of("high_tide","spring_tide","double_tide").get(phase));
                    List<Integer> slots = switch (phase) {
                        case 0 -> List.of(4);
                        case 1 -> CantoBoss.paired(party, adjacent, 0);
                        default -> List.of(1, 2);
                    };
                    prepareBoss(actor, t, tide, slots, List.of(), 0);
                }
            }
        }

        private void resolveBoss(Fighter actor, CantoBoss.Kind kind, int phase, CantoBoss.Turn t,
                                 CantoBoss.Pending pending, List<Fighter> party) {
            String id = pending.skill();
            String key = id.substring(kind.skill("").length());
            List<Fighter> targets = bossTargets(pending, party);
            Skill skill = skills.get(id);
            if (raid != null && raid.broken() && (key.equals("feed") || key.equals("anchor")
                    || key.equals("shell_wave") || key.equals("trace"))) {
                bossCue(actor, id, "interrupt", pending.ranks(), pending.targets());
            } else if (List.of("feed","feed_remnants").contains(key)) {
                if (t.burned > 0 || party.stream().noneMatch(h -> h.condition(Status.BLIGHT) != null)) {
                    bossCue(actor, id, "cleanse", List.of(), pending.targets());
                } else {
                    bossAnnounce(actor, id, actor.id());
                    bossStrike(actor, skill, List.of(actor));
                }
            } else if (key.equals("anchor")) {
                if (targets.size() == 2 && pending.targets().stream().map(unit -> fighters.get(unit).rank()).toList()
                        .equals(pending.originalRanks())) {
                    bossAnnounce(actor, id, targets.getFirst().id());
                    for (var hero : targets) actionEvent(actor, skill, hero, "hit", 0);
                    var team = new ArrayList<>(party);
                    Collections.swap(team, team.indexOf(targets.getFirst()), team.indexOf(targets.getLast()));
                    arrange(team);
                } else bossCue(actor, id, "cut", List.of(), pending.targets());
            } else if (key.equals("mute")) {
                if (!targets.isEmpty() && stressOf(targets.getFirst()) >= 75) {
                    var hero = targets.getFirst();
                    bossAnnounce(actor, id, hero.id());
                    actionEvent(actor, skill, hero, "hit", 0);
                    applyEffect(hero, actor.id(), new Effect(Status.STUN, 100, 1, 0));
                } else bossCue(actor, id, "calm", List.of(), pending.targets());
            } else if (key.equals("moon_mark") && effectiveLight(actor) <= 25) {
                bossCue(actor, id, "dark", List.of(), pending.targets());
            } else {
                if (key.equals("crescent") && effectiveLight(actor) <= 25)
                    bossCue(actor, id, "dark", pending.ranks(), targets.stream().map(Fighter::id).toList());
                if (!targets.isEmpty()) {
                    bossAnnounce(actor, id, targets.getFirst().id());
                    bossStrike(actor, skill, targets);
                } else bossCue(actor, id, "empty", pending.ranks(), List.of());
                if (key.equals("high_tide")) {
                    for (var hero : party) signal(CharacterCombat.Hook.TARGET_STRESS, actor.id(), hero.id(), 3);
                }
                if (key.equals("double_tide")) {
                    prepareBoss(actor, t, kind.skill("double_tide_back"), List.of(3, 4), List.of(), 0);
                } else if (t.tide > 0 && List.of("high_tide","spring_tide","double_tide_back").contains(key)) {
                    t.tide = 0;
                    t.recovering = key.equals("double_tide_back");
                }
            }
            if (key.equals("judgment")) t.recovering = true;
            if (kind != CantoBoss.Kind.MATRIARCH && !key.equals("anchor")) t.ordinary++;
            if (t.shutter > 0 && !key.equals("moon_mark")) t.shutter--;
            else if (t.shutter > 0) t.shutter--;
        }

        private void bossStrike(Fighter actor, Skill skill, List<Fighter> victims) {
            if (skill.target() != Target.OPPONENT) {
                attack(actor, skill, victims.getFirst());
                return;
            }
            State initial = snapshot();
            var mapped = new LinkedHashMap<String, Fighter>();
            for (var victim : victims) {
                var receiver = defended(initial, actor, skill, victim);
                mapped.putIfAbsent(receiver.id(), victim);
            }
            var order = new ArrayList<>(mapped.entrySet());
            if (skill.displacement() == Displacement.PUSH) Collections.reverse(order);
            for (var result : order) {
                Fighter target = fighters.get(result.getKey());
                if (target.dead()) continue;
                int hit = hit(initial, actor, target, skill);
                if (CantoBoss.kind(actor.id()) == CantoBoss.Kind.MOON && effectiveLight(actor) != start.light()) {
                    hit = clamp(hit - (start.light() > 75 ? 20 : 10), 5, 95);
                }
                if (hit < 100 && die(100) > hit) actionEvent(actor, skill, target, "miss", 0);
                else land(initial, actor, skill, result.getValue(), target);
            }
        }

        private void bossAnnounce(Fighter actor, String skill, String target) {
            boolean shown = java.util.stream.Stream.concat(intents.stream(), nextIntents.stream()).anyMatch(intent ->
                    intent.enemyId().equals(actor.id()) && intent.action().skillId().equals(skill));
            if (!shown) emit("intent_changed", "enemy_id", actor.id(), "skill_id", skill, "target_id", target);
        }

        private void bossMarkAfterTurn(Fighter actor, CantoBoss.Turn state, String unit) {
            if (state.mark == null || actor.dead() || !state.mark.target().equals(unit) || state.mark.skill().endsWith("_trace")) return;
            var mark = state.mark;
            state.mark = null;
            if (fighters.get(unit).dead()) return;
            Fighter target = fighters.get(unit);
            if (mark.skill().endsWith("_gaze")) {
                bossCue(actor, mark.skill(), state.tide >= 2 ? "stun" : "low-water", List.of(), List.of(unit));
                if (state.tide >= 2) applyEffect(target, actor.id(), new Effect(Status.STUN, 100, 1, 0));
            } else if (target.condition(Status.BLIGHT) != null) {
                signal(CharacterCombat.Hook.TARGET_STRESS, actor.id(), unit, 5);
            }
        }

        private void bossHit(Fighter boss, CantoBoss.Turn state, int damage) {
            if (state.pending == null || state.pending.threshold() == 0) return;
            state.pending = state.pending.hit(damage);
            if (state.pending.damage() < state.pending.threshold()) return;
            var pending = state.pending;
            state.pending = null;
            bossCue(boss, pending.skill(), "interrupt", pending.ranks(), pending.targets());
            if (pending.skill().endsWith("_canopy")) {
                bossReward(boss, state, CantoBoss.Kind.ROOT.skill("exposed"), 25);
                // The scripted next slot is already the recovery turn.
            } else state.recovering = true;
        }

        private void bossReward(Fighter boss, CantoBoss.Turn t, String id, int bonus) {
            t.vulnerability = bonus;
            bossAnnounce(boss, id, boss.id());
            actionEvent(boss, skills.get(id), boss, "hit", 0);
        }

        private void useBossInteraction(Fighter actor, String action) {
            Fighter boss = snapshot().living(Side.ENEMY).stream().filter(unit -> action.equals(bossInteraction(snapshot(), actor, unit)))
                    .findFirst().orElseThrow();
            var t = bossTurns.computeIfAbsent(boss.id(), ignored -> new CantoBoss.Turn(null));
            actionEvent(actor, skills.get(action), actor, "hit", 0);
            t.interactionRound = round;
            if (action.equals(CantoBoss.SHUTTER)) {
                t.shutter = 2;
                bossCue(boss, action, "closed", List.of(), List.of());
            } else if (action.equals(CantoBoss.SLUICE)) {
                t.tide = 0;
                bossCue(boss, action, "drain", List.of(), List.of());
                if (t.pending != null) {
                    var pending = t.pending;
                    bossCue(boss, pending.skill(), "drain", pending.ranks(), pending.targets());
                    t.pending = null;
                    if (phaseOf(boss) == 2) bossReward(boss, t, CantoBoss.Kind.MATRIARCH.skill("exposed"), 25);
                    t.recovering = true;
                }
            } else {
                stock.compute(CantoBoss.OIL, (id, count) -> count - 1);
                t.burned = 2;
                bossCue(boss, action, "burn", List.of(), List.of());
                if (t.pending != null && t.pending.skill().endsWith("_feed")) {
                    bossCue(boss, t.pending.skill(), "cleanse", t.pending.ranks(), t.pending.targets());
                    t.pending = null;
                    t.recovering = true;
                }
            }
        }


        private UseSkill enemyAction(Fighter enemy) {
            State state = snapshot();
            for (int index = 0; index < intents.size(); index++) {
                Intent intent = intents.get(index);
                if (!intent.enemyId().equals(enemy.id())) continue;
                UseSkill choice = intent.action();
                if (!valid(state, enemy, choice) || !withinCruelty(state, enemy, choice)) {
                    String skillId = choice.skillId();
                    var choices = enemyOptions(state, enemy, skillId);
                    if (choices.isEmpty()) {
                        choices = enemy.unit().skills().stream()
                                .filter(alternative -> !skillId.equals(alternative) && planner.sameActionFamily(skillId, alternative))
                                .flatMap(alternative -> enemyOptions(state, enemy, alternative).stream()).toList();
                    }
                    choice = choices.isEmpty() ? null : planner.retarget(state, enemy, choices, random);
                    verifyChoice(enemy, choices, choice);
                }
                if (choice != null) {
                    if (!choice.equals(intent.action())) {
                        emit("intent_changed", "enemy_id", enemy.id(), "skill_id", choice.skillId(),
                                "target_id", choice.targetId());
                    }
                    var claimed = new ArrayList<>(intent.crueltyTargets());
                    claimed.addAll(planner.crueltyTargets(state, enemy, choice));
                    var updated = new Intent(enemy.id(), choice, claimed);
                    if (!updated.equals(intent)) {
                        var current = new ArrayList<>(intents);
                        current.set(index, updated);
                        intents = List.copyOf(current);
                    }
                }
                return choice;
            }
            return null;
        }

        private List<UseSkill> enemyOptions(State state, Fighter enemy, String skillId) {
            if (!available(state, enemy, skillId)) return List.of();
            var legal = targets(state, enemy, skills.get(skillId));
            if (enemies.rules(skillId).lowestHp() && !legal.isEmpty()) {
                int lowest = legal.stream().mapToInt(Fighter::hp).min().orElseThrow();
                legal = legal.stream().filter(target -> target.hp() == lowest).toList();
            }
            return legal.stream().map(target -> new UseSkill(skillId, target.id()))
                    .filter(choice -> withinCruelty(state, enemy, choice)).toList();
        }

        /** #288: whether a Canto I enemy skill may be chosen now. Tells and scheduled skills only come forced. */
        private boolean available(State state, Fighter enemy, String skillId) {
            var rules = enemies.rules(skillId);
            if (enemies.isTell(skillId) || rules.every() > 0 && state.round() % rules.every() != 0) return false;
            if (!rules.summon().isEmpty() && spawnFor(skillId) == null) return false;
            if (rules.healPerBlighted() > 0 && skills.get(skillId).rollMax() == 0 && (enemy.hp() == enemy.maxHp() || state.living(Side.PARTY).stream()
                    .noneMatch(hero -> hero.condition(Status.BLIGHT) != null))) return false;
            var unitRules = enemies.unit(enemy.id());
            if (rules.heart() >= 0 && unitRules != null) {
                var mode = unitRules.phases().get(unitRules.phaseOf(enemy.unit())).heart();
                return mode == null || heart(state, mode) == rules.heart();
            }
            return true;
        }

        /** The Tidewarden heart (M-01): the party's highest stress tier, or one tier per round once exposed. */
        private int heart(State state, EnemyCombat.Heart mode) {
            if (mode == EnemyCombat.Heart.CYCLE) return (state.round() + 3) % 4;
            int highest = state.living(Side.PARTY).stream().mapToInt(hero -> mind == null ? 0 : mind.stress(hero.id()))
                    .max().orElse(0);
            return Math.min(3, highest / 25);
        }

        /** The tell before a boss phase, else a scheduled skill, else a Repeater's repeated strike; else none. */
        private List<UseSkill> forcedChoices(State state, Fighter enemy) {
            var unitRules = enemies.unit(enemy.id());
            if (unitRules != null) {
                int next = unitRules.phaseOf(enemy.unit()) + 1;
                if (next < unitRules.phases().size()
                        && enemy.hp() * 100 <= enemy.maxHp() * unitRules.phases().get(next).hpPercent()) {
                    return List.of(new UseSkill(unitRules.phases().get(next).tell(), enemy.id()));
                }
            }
            var scheduled = enemy.unit().skills().stream().filter(id -> enemies.rules(id).every() > 0)
                    .flatMap(id -> enemyOptions(state, enemy, id).stream()).toList();
            if (!scheduled.isEmpty()) return scheduled;
            for (Intent last : intents) {
                if (last.enemyId().equals(enemy.id()) && enemies.rules(last.action().skillId()).repeat()
                        && valid(state, enemy, last.action()) && withinCruelty(state, enemy, last.action())) {
                    return List.of(last.action());
                }
            }
            return List.of();
        }

        private Unit spawnFor(String skillId) {
            var living = snapshot().living(Side.ENEMY);
            int used = living.stream().mapToInt(Fighter::size).sum();
            boolean root = skillId.equals(CantoBoss.Kind.ROOT.skill("sprout")) && living.stream().anyMatch(RankedBattle.this::modernBoss);
            if (root && living.stream().anyMatch(unit -> unit.id().startsWith("foe_canto1:dust_root"))) return null;
            return enemies.spawns().getOrDefault(skillId, List.of()).stream()
                    .filter(unit -> {
                        Fighter previous = fighters.get(unit.id());
                        return used + unit.size() <= 4 && (previous == null || previous.dead()
                                && !order.contains(unit.id()) && !nextOrder.contains(unit.id()));
                    }).findFirst().orElse(null);
        }

        private boolean withinCruelty(State state, Fighter enemy, UseSkill choice) {
            var proposed = planner.crueltyTargets(state, enemy, choice);
            return proposed.isEmpty() || state.intents().stream().filter(intent -> !intent.enemyId().equals(enemy.id()))
                    .noneMatch(intent -> intent.crueltyTargets().stream().anyMatch(proposed::contains));
        }

        private void verifyChoice(Fighter enemy, List<UseSkill> choices, UseSkill choice) {
            if (choice != null && !choices.contains(choice)) {
                throw new IllegalStateException("Enemy plan selected an illegal action for " + enemy.id());
            }
        }

        private State planningContext(int planned, List<String> plannedOrder, List<Intent> committed) {
            return new State(rulesHash, start.seed(), sequence, start.encounterId(), start.light(),
                    start.retreatLightAdjustment(), start.sealed(),
                    start.opening(), planned, plannedOrder, 0, List.copyOf(fighters.values()), List.of(), committed, stock,
                    outcome, 0, List.of(), List.of(), bossSnapshot());
        }

        private int openingPriority(Fighter fighter, int planned) {
            if (planned != 1 || start.opening() == Opening.NORMAL) return 0;
            Side first = start.opening() == Opening.ADVANTAGE ? Side.PARTY : Side.ENEMY;
            return fighter.side() == first ? 0 : 1;
        }

        private void tickDamage(String id) {
            for (Status status : List.of(Status.BLEED, Status.BLIGHT)) {
                Fighter actor = fighters.get(id);
                Condition effect = actor.condition(status);
                if (effect != null && !actor.dead()) {
                    emit("status_tick", "unit_id", id, "status_id", wire(status));
                    applyHealth(actor, -effect.power());
                    if (!modernBoss(actor) || phaseOf(actor) == 2) deathCheck(id, actor.lastBreath());
                }
            }
        }

        private void finishTurn() {
            Fighter actor = fighters.get(order.get(turn));
            for (Condition old : aging) {
                if (equipmentMarker(old.status()) || old.status() == Status.SHIM || old.status() == Status.HONED) continue;
                actor = fighters.get(actor.id());
                if (refreshed.contains(old.status()) || !old.equals(actor.condition(old.status()))) continue;
                if (old.remaining() == 1) expire(actor, old.status());
                else updateCondition(actor, new Condition(old.status(), old.sourceId(), old.remaining() - 1,
                        old.power(), old.stacks()));
            }
            aging = List.of();
            if (actor.side() == Side.PARTY) {
                for (var entry : bossTurns.entrySet()) {
                    var state = entry.getValue();
                    if (state.pending != null) state.pending = state.pending.afterTurn(actor.id());
                    bossMarkAfterTurn(fighters.get(entry.getKey()), state, actor.id());
                }
            }
        }

        private void execute(Fighter actor, Action action) {
            switch (action) {
                case UseSkill use -> {
                    if (bossInteractionValid(snapshot(), actor, use)) useBossInteraction(actor, use.skillId());
                    else attack(actor, skills.get(use.skillId()), fighters.get(use.targetId()));
                }
                case Move move -> {
                    Fighter ally = fighters.get(move.targetId());
                    rearrange(actor, ally.rank() < actor.rank() ? -1 : 1);
                }
                case UseItem use -> useItem(actor, item(use.itemId()), fighters.get(use.targetId()));
                case Pass ignored -> emit("turn_skipped", "actor_id", actor.id());
                case Retreat ignored -> {
                    boolean escaped = die(100) <= retreatChance(snapshot());
                    emit("retreat_resolved", "actor_id", actor.id(), "result", escaped ? "escaped" : "failed");
                    if (escaped) {
                        outcome = Outcome.RETREAT;
                        stress(ExpeditionStress.Source.direct(actor.id(), "", retreatStress, "combat_retreat"));
                    }
                }
            }
        }

        private void attack(Fighter actor, Skill skill, Fighter chosen) {
            State before = snapshot();
            var enemyRules = enemies.rules(skill.id());
            if (enemyRules.guardedStun() > 0 && chosen.condition(Status.GUARD) != null) {
                // The Repeater's strike meets a Guard: it freezes (Lore XVIII §6).
                applyEffect(actor, actor.id(), new Effect(Status.STUN, 100, enemyRules.guardedStun(), 0));
            }
            Fighter target = defended(before, actor, skill, chosen);
            int hitChance = hit(before, actor, target, skill);
            if (hitChance < 100 && die(100) > hitChance) {
                actionEvent(actor, skill, target, "miss", 0);
                applyCharacterSkill(actor, target, skill, false);
                return;
            }
            if (skill.target() != Target.PARTY) {
                land(before, actor, skill, chosen, target);
            } else {
                for (Fighter ally : targets(before, actor, skill)) {  // one roll for the whole party, like a prayer
                    land(before, fighters.get(actor.id()), skill, ally, fighters.get(ally.id()));
                }
            }
            if (!enemyRules.summon().isEmpty()) spawn(skill.id());  // once per skill, after every hit has landed
            if (enemies.isTell(skill.id())) changePhase(fighters.get(actor.id()));
        }

        private void land(State before, Fighter actor, Skill skill, Fighter chosen, Fighter target) {
            int crit = critChance(before, actor, target, skill);
            if (modernBoss(actor) && CantoBoss.kind(actor.id()) == CantoBoss.Kind.MOON
                    && effectiveLight(actor) != start.light()) crit = Math.max(0, crit - (start.light() > 75 ? 10 : 5));
            boolean critical = skill.kind() != Kind.EFFECT && characters.rules(skill.id()).healPercent() == 0
                    && (!modernBoss(actor) || enemies.rules(skill.id()).healPerBlighted() == 0)
                    && die(100) <= crit;
            int delta = damageOrHealing(actor, target, skill, critical);
            int weapon = power(actor, Status.FORGED_WEAPON);
            if (delta > 0 && (weapon == 10 || weapon == 14 || weapon == 16)) delta = Math.max(1, delta * 90 / 100);
            if (delta > 0 && power(target, Status.FORGED_TRINKET) == 8) delta = Math.max(1, delta * 90 / 100);
            if (delta < 0 && (weapon == 8 || weapon == 12 || weapon == 13)) delta = Math.min(-1, delta * 90 / 100);
            if (skill.kind() == Kind.STRENGTH || skill.kind() == Kind.DEXTERITY) {
                if (actor.condition(Status.HONED) != null) {
                    delta--;
                    expire(fighters.get(actor.id()), Status.HONED);
                }
                if (target.condition(Status.SHIM) != null) {
                    delta = Math.min(0, delta + 2);
                    expire(fighters.get(target.id()), Status.SHIM);
                }
            }
            var targetBoss = modernBoss(target) ? bossTurns.computeIfAbsent(target.id(), ignored -> new CantoBoss.Turn(null)) : null;
            var actorBoss = bossTurns.get(actor.id());
            if (delta < 0 && targetBoss != null && targetBoss.vulnerability > 0) {
                delta = delta * (100 + targetBoss.vulnerability) / 100;
                targetBoss.vulnerability = 0;
            }
            if (delta < 0 && actorBoss != null && actorBoss.mark != null
                    && actorBoss.mark.skill().endsWith("_trace") && target.id().equals(actorBoss.mark.target())) {
                delta = delta * 120 / 100;
                actorBoss.mark = null;
            }
            if (raid != null && delta < 0) {
                if (actor.id().equals(raid.bound())) delta = Math.min(-1, delta / 2);
                if (targetBoss != null && raid.broken() && CantoBoss.kind(target.id()) == CantoBoss.Kind.MATRIARCH)
                    delta = delta * 125 / 100;
                if (actorBoss != null && raid.broken() && (CantoBoss.kind(actor.id()) == CantoBoss.Kind.WARDEN
                        || CantoBoss.kind(actor.id()) == CantoBoss.Kind.MOON
                        || CantoBoss.kind(actor.id()) == CantoBoss.Kind.ROOT && phaseOf(actor) == 2))
                    delta = Math.min(-1, delta * 3 / 4);
            }
            int next = healthAfter(target, delta);
            actionEvent(actor, skill, target, critical ? "critical" : "hit", next - target.hp());
            if (critical && delta < 0) {
                stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.CRITICAL, actor.id(), target.id()));
            } else if (critical && delta > 0) {
                stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.CRITICAL, actor.id(), ""));
            }
            applyHealth(target, delta);
            if (targetBoss != null && next < target.hp()) bossHit(fighters.get(target.id()), targetBoss, target.hp() - next);
            for (Effect effect : skill.effects()) {
                int resistance = target.stats().resistance().getOrDefault(effect.status(), 0);
                int chance = effect.chance(), duration = effect.duration(), strength = effect.power();
                if (effect.status() == Status.BLEED) {
                    if (weapon == 8) chance = Math.min(100, chance + 15);
                    if (weapon == 11) chance = Math.max(0, chance - 10);
                    if (weapon == 14) duration = Math.min(20, duration + 1);
                }
                if (weapon == 12 && (effect.status() == Status.STUN || effect.status() == Status.MARK))
                    chance = Math.min(100, chance + 10);
                if (weapon == 10 && round <= 2 && effect.status() == Status.WARD) strength = Math.min(100, strength + 3);
                if (round == 1 && power(target, Status.FORGED_TRINKET) == 4 && EnemyAi.isHarmful(effect.status()))
                    resistance += 8;
                if (die(100) <= CombatMath.effectChance(chance, resistance)) {
                    applyEffect(fighters.get(target.id()), actor.id(), new Effect(effect.status(), chance, duration, strength));
                }
            }
            if (delta < 0) {
                if (!chosen.id().equals(target.id()) && chosen.hp() * 2 > chosen.maxHp()
                        && characters.perks(target.id()).oathWardId().equals(chosen.id())) {
                    signal(CharacterCombat.Hook.OATH_WARD_PROTECTED, target.id(), chosen.id(), -15);
                }
                if (!modernBoss(target) || phaseOf(target) == 2) deathCheck(target.id(), target.lastBreath());
            }
            applyCharacterSkill(actor, target, skill, true);
            Fighter ally = fighters.get(target.id());
            if (ally.side() == actor.side() && !ally.dead()) {
                if (weapon == 16 && (skill.kind() == Kind.HEAL || skill.effects().stream().anyMatch(effect -> effect.status() == Status.WARD)))
                    updateCondition(ally, new Condition(Status.ANCHORED, actor.id(), 2, 1, 1));
                if (weapon == 17 && ally.rank() > actor.rank() && skill.effects().stream().anyMatch(effect -> effect.status() == Status.GUARD))
                    applyEffect(ally, actor.id(), new Effect(Status.WARD, 100, 1, 5));
                if (weapon == 20 && skill.kind() == Kind.HEAL) signal(CharacterCombat.Hook.TARGET_STRESS, actor.id(), ally.id(), -2);
            }
            Fighter moved = fighters.get(target.id());
            if (skill.displacement() == Displacement.ADVANCE) {
                Fighter self = fighters.get(actor.id());
                if (!self.dead()) rearrange(self, -1);
            } else if (!moved.dead() && enemies.rules(skill.id()).toFront()) arrange(front(moved));
            else if (!moved.dead() && (!skill.id().endsWith("_deep_root") || target.condition(Status.BLIGHT) != null)) {
                displace(moved, skill.displacement());
                moved = fighters.get(target.id());
                if (!modernBoss(moved) && moved.side() != actor.side()) {
                    if (weapon == 6 && skill.displacement() != Displacement.PUSH && skill.id().endsWith("knight_bash") && die(100) <= 25)
                        displace(moved, Displacement.PUSH);
                    if ((weapon == 11 && (skill.id().endsWith("barber_bonesaw") || skill.id().endsWith("barber_amputate"))
                            || weapon == 19 && actor.rank() >= 2 && actor.rank() <= 3 && skill.id().endsWith("rogue_throw"))
                            && skill.displacement() == Displacement.NONE && die(100) <= 25) displace(moved, Displacement.PULL);
                }
            }
        }

        private List<Fighter> front(Fighter target) {
            var team = new ArrayList<>(snapshot().living(target.side()));
            team.remove(target);
            team.addFirst(target);
            return team;
        }

        /** A summoned enemy takes the next free rank. It acts from the next planned round, after its intent shows. */
        private void spawn(String skillId) {
            Unit unit = spawnFor(skillId);
            if (unit == null) return;
            int rank = 1 + snapshot().living(Side.ENEMY).stream().mapToInt(Fighter::size).sum();
            fighters.put(unit.id(), new Fighter(unit, Side.ENEMY, rank, unit.hp(), unit.conditions()));
        }

        /** After the tell resolves, the boss takes its next phase's skills and armour; listed allies flee. */
        private void changePhase(Fighter boss) {
            var rules = enemies.unit(boss.id());
            int next = rules == null ? 0 : rules.phaseOf(boss.unit()) + 1;
            if (rules == null || boss.dead() || next >= rules.phases().size()) return;
            var phase = rules.phases().get(next);
            var s = boss.stats();
            var stats = phase.protection() == null ? s : new Stats(s.classHp(), s.level(), s.vitality(), s.strength(),
                    s.dexterity(), s.intelligence(), s.wisdom(), s.luck(), s.speed(), s.weaponAccuracy(), s.weaponCrit(),
                    s.dodge(), phase.protection(), s.deathblowBonus(), s.resistance());
            var unit = new Unit(boss.id(), boss.size(), stats, boss.unit().weaponMin(), boss.unit().weaponMax(),
                    rules.skillsAt(next), boss.unit().hp(), boss.unit().conditions());
            fighters.put(boss.id(), new Fighter(unit, boss.side(), boss.rank(), boss.hp(), boss.conditions()));
            var state = bossTurns.get(boss.id());
            if (state != null) state.changePhase();
            boolean fled = false;
            for (String id : phase.flee()) {
                Fighter ally = fighters.get(id);
                if (ally == null || ally.dead()) continue;
                fighters.put(id, new Fighter(ally.unit(), ally.side(), 0, 0, List.of()));
                emit("unit_died", "unit_id", id, "source", "fled");  // M-06: the shard let go of them
                fled = true;
            }
            if (fled) arrange(snapshot().living(boss.side()));
        }

        /** The heart stops. Nobody is killed: whoever still fights beside it leaves, as the merfolk do. */
        private void still(Fighter boss) {
            for (Fighter foe : snapshot().living(boss.side())) {
                fighters.put(foe.id(), new Fighter(foe.unit(), foe.side(), 0, 0, List.of()));
                emit("unit_died", "unit_id", foe.id(), "source", foe.id().equals(boss.id()) ? "stilled" : "fled");
            }
        }

        private void applyCharacterSkill(Fighter actor, Fighter target, Skill skill, boolean landed) {
            var features = characters.rules(skill.id());
            if (landed) {
                for (Status status : features.clears()) {
                    Fighter current = fighters.get(target.id());
                    if (current.condition(status) != null) expire(current, status);
                }
            }
            for (var effect : features.effects()) {
                switch (effect.kind()) {
                    case ACTOR_HP -> {
                        Fighter current = fighters.get(actor.id());
                        if (effect.amount() < 0 && !current.dead()) {
                            applyHealth(current, effect.amount());
                            deathCheck(current.id(), current.lastBreath());
                        }
                    }
                    case ACTOR_STRESS -> signal(effect.kind(), actor.id(), actor.id(), effect.amount());
                    default -> {
                        if (landed) signal(effect.kind(), actor.id(), target.id(), effect.amount());
                    }
                }
            }
        }

        private int damageOrHealing(Fighter actor, Fighter target, Skill skill, boolean critical) {
            if (skill.kind() == Kind.EFFECT) return 0;
            if (skill.kind() == Kind.HEAL) {
                boolean fixed = characters.rules(skill.id()).healPercent() > 0
                        || modernBoss(actor) && enemies.rules(skill.id()).healPerBlighted() > 0;
                int rolled = fixed ? 0 : roll(skill.rollMin(), skill.rollMax());
                return healAmount(snapshot(), actor, target, skill, rolled, critical);
            }
            long base = switch (skill.kind()) {
                case STRENGTH -> CombatMath.physical(roll(actor.unit().weaponMin(), actor.unit().weaponMax()),
                        skill.id().endsWith("_beast_crescent") && effectiveLight(actor) <= 25 ? 70 : skill.percent(),
                        actor.stats().strength());
                case DEXTERITY -> CombatMath.physical(roll(actor.unit().weaponMin(), actor.unit().weaponMax()),
                        skill.percent(), actor.stats().dexterity());
                case MAGIC -> CombatMath.magic(roll(skill.rollMin(), skill.rollMax()), actor.stats().intelligence());
                default -> throw new IllegalStateException("Expected damage skill");
            };
            base += power(actor, Status.EMPOWER);
            base = base * (100 - power(actor, Status.DULL)) / 100;
            if (target.condition(Status.MARK) != null) base = base * (100 + skill.markedBonus()) / 100;
            long reduced = CombatMath.critical(base, critical) * (100 - clamp(power(actor, Status.WEAKEN), 0, 100)) / 100
                    * (100 - power(target, Status.WARD)) / 100;
            return -CombatMath.protect(Math.max(1, reduced), target.stats().protection());
        }

        private void actionEvent(Fighter actor, Skill skill, Fighter target, String result, int delta) {
            emit("action_resolved", "actor_id", actor.id(), "target_id", target.id(), "skill_id", skill.id(),
                    "result", result, "hp_delta", delta);
        }

        private int healthAfter(Fighter fighter, int delta) {
            int hp = clamp(fighter.hp() + delta, 0, fighter.maxHp());
            if (delta < 0 && modernBoss(fighter) && phaseOf(fighter) < 2) {
                hp = Math.max(hp, Math.min(fighter.hp(), phaseThreshold(fighter)));
            }
            return hp;
        }

        private void applyHealth(Fighter fighter, int delta) {
            int hp = healthAfter(fighter, delta);
            if (hp != fighter.hp()) {
                fighters.put(fighter.id(), fighter.health(hp));
                emit("hp_changed", "unit_id", fighter.id(), "hp", hp);
                if (fighter.lastBreath()) emit("last_breath_ended", "unit_id", fighter.id());
                if (delta < 0 && modernBoss(fighter) && phaseOf(fighter) < 2 && hp <= phaseThreshold(fighter)) {
                    var turn = bossTurns.get(fighter.id());
                    if (turn != null && turn.pending != null) {
                        bossCue(fighter, turn.pending.skill(), "phase_cancel", turn.pending.ranks(), turn.pending.targets());
                        turn.pending = null;
                    }
                }
            }
        }

        private void deathCheck(String id, boolean wasLastBreath) {
            Fighter fighter = fighters.get(id);
            if (fighter.hp() != 0) return;
            if (wasLastBreath && prologue && fighter.side() == Side.PARTY) return;  // fallen, beaten again, never dies
            if (!wasLastBreath) {
                emit("last_breath", "unit_id", id);
                if (fighter.side() == Side.PARTY) {
                    stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.LAST_BREATH, id, id));
                }
            } else if (die(100) > fighter.stats().deathblowResistance()) {
                fighters.put(id, new Fighter(fighter.unit(), fighter.side(), 0, 0, List.of()));
                emit("unit_died", "unit_id", id);
                if (fighter.side() == Side.PARTY) {
                    stress(ExpeditionStress.Source.event(ExpeditionStress.Cause.DEATH, id, id));
                }
                for (Fighter ally : fighters.values()) {
                    if (!ally.dead() && characters.perks(ally.id()).oathWardId().equals(id)) {
                        signal(CharacterCombat.Hook.OATH_WARD_DIED, ally.id(), id, 25);
                    }
                }
                arrange(snapshot().living(fighter.side()));
            }
        }

        private void applyEffect(Fighter fighter, String source, Effect effect) {
            Condition prior = fighter.condition(effect.status());
            boolean dot = effect.status() == Status.BLEED || effect.status() == Status.BLIGHT;
            int stacks = prior != null && dot ? Math.min(prior.stacks() + 1, 10) : 1;
            Condition next = new Condition(effect.status(), source, effect.duration(), effect.power() * stacks, stacks);
            updateCondition(fighter, next);
            if (fighter.id().equals(order.get(turn))) refreshed.add(next.status());
            emit("status_applied", "unit_id", fighter.id(), "status", Map.of(
                    "status_id", wire(next.status()), "remaining", next.remaining(), "stacks", next.stacks()));
        }

        private void updateCondition(Fighter fighter, Condition value) {
            var statuses = new ArrayList<>(fighter.conditions());
            statuses.removeIf(item -> item.status() == value.status());
            statuses.add(value);
            fighters.put(fighter.id(), fighter.withConditions(statuses));
        }

        private void expire(Fighter fighter, Status status) {
            var active = new ArrayList<>(fighter.conditions());
            active.removeIf(item -> item.status() == status);
            fighters.put(fighter.id(), fighter.withConditions(active));
            emit("status_expired", "unit_id", fighter.id(), "status_id", wire(status));
        }

        private void useItem(Fighter actor, Item item, Fighter target) {
            int remaining = stock.compute(item.id(), (id, count) -> count - 1);
            emit("item_used", "actor_id", actor.id(), "target_id", target.id(), "item_id", item.id(),
                    "remaining", remaining);
            if (item.healing() > 0) applyHealth(target, item.healing());
            int regen = item.id().equals(ForgeSupplies.MOON_TONIC) ? 3 : item.id().equals(ForgeSupplies.CLOT_TONIC) ? 2 : 0;
            if (regen > 0) {
                updateCondition(fighters.get(target.id()), new Condition(Status.REGEN, actor.id(), 2, regen, 1));
                if (actor.id().equals(target.id())) refreshed.add(Status.REGEN);
            }
            for (Status status : item.clears()) {
                Fighter current = fighters.get(target.id());
                if (current.condition(status) != null) expire(current, status);
            }
        }

        private void displace(Fighter target, Displacement displacement) {
            if (displacement != Displacement.NONE && target.side() == Side.PARTY
                    && (target.condition(Status.ANCHORED) != null
                    || (power(target, Status.FORGED_ARMOR) == 3 || power(target, Status.FORGED_TRINKET) == 2) && die(100) <= 20)) return;
            var team = snapshot().living(target.side());
            switch (displacement) {
                case NONE -> {}
                case PUSH -> rearrange(target, 1);
                case PULL -> rearrange(target, -1);
                case ADVANCE -> { }
                case SHUFFLE -> {
                    var ordered = new ArrayList<>(team);
                    for (int i = ordered.size() - 1; i > 0; i--) Collections.swap(ordered, i, random.below(i + 1));
                    arrange(ordered);
                }
            }
        }

        private void rearrange(Fighter actor, int offset) {
            var team = new ArrayList<>(snapshot().living(actor.side()));
            int index = team.indexOf(actor);
            int other = index + offset;
            if (other >= 0 && other < team.size()) {
                Collections.swap(team, index, other);
                arrange(team);
            }
        }

        private void arrange(List<Fighter> team) {
            int next = 1;
            for (Fighter unit : team) {
                if (unit.rank() != next) {
                    emit("rank_changed", "unit_id", unit.id(), "from_rank", unit.rank(), "to_rank", next);
                    fighters.put(unit.id(), unit.at(next));
                    for (var boss : bossTurns.entrySet()) {
                        var pending = boss.getValue().pending;
                        if (pending != null && pending.skill().endsWith("_anchor") && pending.targets().contains(unit.id())) {
                            bossCue(fighters.get(boss.getKey()), pending.skill(), "cut", pending.ranks(), pending.targets());
                            boss.getValue().pending = null;
                        }
                    }
                }
                next += unit.size();
            }
        }

        private int die(int sides) { return random.below(sides) + 1; }
        private int roll(int low, int high) { return low + random.below(high - low + 1); }
    }

    private static Set<Integer> rankSet(Set<Integer> positions) {
        var sorted = positions.stream().sorted().toList();
        if (sorted.isEmpty()) throw new IllegalArgumentException("Skill must specify possible ranks");
        var ordered = new java.util.LinkedHashSet<Integer>();
        for (int rank : sorted) {
            range("skill rank", rank, 1, 4);
            ordered.add(rank);
        }
        return Collections.unmodifiableSet(ordered);
    }

    private static List<Condition> sortedConditions(List<Condition> conditions) {
        var seen = new HashSet<Status>();
        var sorted = conditions.stream().sorted(Comparator.comparing(Condition::status)).toList();
        for (Condition condition : sorted) {
            if (!seen.add(condition.status())) throw duplicate(wire(condition.status()));
        }
        return sorted;
    }

    private static void range(String name, int value, int min, int max) {
        if (value < min || value > max) throw new IllegalArgumentException(name + " out of range: " + value);
    }

    private static void identifier(String id) {
        if (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}")) {
            throw new IllegalArgumentException("Invalid combat identifier: " + id);
        }
    }

    private static IllegalArgumentException duplicate(String id) {
        return new IllegalArgumentException("Duplicate combat ID: " + id);
    }

    private static String wire(Enum<?> value) { return value.name().toLowerCase(java.util.Locale.ROOT); }

    static String digest(String value) {
        try {
            return ContentText.hex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
        }
    }
}
