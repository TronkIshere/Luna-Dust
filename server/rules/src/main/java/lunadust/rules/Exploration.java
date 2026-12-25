package lunadust.rules;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static lunadust.rules.CombatMath.clamp;
import lunadust.content.ContentText;

/** Java authority for the Phase 3 exploration loop. The Phase 2 Expedition remains frozen. */
public final class Exploration {
    public static final int MAX_PACK_SLOTS = 16;
    public static final int MINERAL_STACK_SIZE = 10;
    public static final int DEFAULT_LIGHT_DECAY = 6;
    public static final String RATION = "ration";
    public static final String OIL = "lantern_oil";
    private static final int MEAL_INTERVAL = 6;
    private static final int MISSED_MEAL_DAMAGE = 2;
    private static final int MISSED_MEAL_STRESS = 5;
    private static final int RETREAT_STRESS = 15;
    private static final int OIL_LIGHT = 25;
    private static final int CAMP_NIGHT_RISK = 20;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");

    public enum ItemKind { SUPPLY, FOUND_LOOT, RECOVERED_GEAR, MINERAL }
    public enum CampSkill { TEND, COMFORT }
    public enum BattleOutcome { VICTORY, RETREAT, WIPE, OVERRUN }
    public enum Reward { FULL, PARTIAL, NONE }

    public enum Ending {
        FULL_EXTRACTION(true, Reward.FULL), PARTIAL_EXTRACTION(true, Reward.PARTIAL),
        DESPERATE_RETREAT(false, Reward.NONE), PARTY_WIPE(false, Reward.NONE);

        private final boolean securesLoot;
        private final Reward reward;

        Ending(boolean securesLoot, Reward reward) {
            this.securesLoot = securesLoot;
            this.reward = reward;
        }

        public boolean securesLoot() { return securesLoot; }
        public Reward reward() { return reward; }
    }

    public enum LightBand {
        BRIGHT(0, 0, 0, -15, 5, 5), DIM(0, 0, 0, 0, 15, 15),
        DARK(-5, 3, 2, 15, 35, 30), PITCH(-10, 6, 4, 30, 55, 45);

        private final int accuracy, critical, stress, detection, hiddenChance, bonusLootChance;

        LightBand(int accuracy, int critical, int stress, int detection, int hiddenChance, int bonusLootChance) {
            this.accuracy = accuracy;
            this.critical = critical;
            this.stress = stress;
            this.detection = detection;
            this.hiddenChance = hiddenChance;
            this.bonusLootChance = bonusLootChance;
        }

        public int accuracy() { return accuracy; }
        public int critical() { return critical; }
        public int stressPerRoom() { return stress; }
        public boolean showsFullIntent() { return this == BRIGHT; }

        public static LightBand at(int light) {
            if (light < 0 || light > 100) throw new IllegalArgumentException("Light is outside 0–100");
            if (light > 75) return BRIGHT;
            if (light > 50) return DIM;
            if (light > 25) return DARK;
            return PITCH;
        }
    }

    public record Member(String id, int maxHp, int hp, int stress, int checkAttribute, int stealthModifier,
                         int deathblowResistance, boolean dead) {
        public Member(String id, int maxHp, int hp, int stress, int checkAttribute, int stealthModifier) {
            this(id, maxHp, hp, stress, checkAttribute, stealthModifier, 30, false);
        }

        public Member {
            requireId(id);
            if (maxHp < 1 || hp < 0 || hp > maxHp || stress < 0 || stress > 100
                    || checkAttribute < 1 || checkAttribute > 100 || stealthModifier < -100 || stealthModifier > 100
                    || deathblowResistance < 10 || deathblowResistance > 60 || dead && hp > 0) {
                throw new IllegalArgumentException("Invalid expedition member");
            }
        }

        public Member vitals(int hp, int stress, boolean dead) {
            return new Member(id, maxHp, hp, stress, checkAttribute, stealthModifier, deathblowResistance, dead);
        }

        public boolean lastBreath() { return !dead && hp == 0; }
    }

    public record PackItem(String id, ItemKind kind, int quantity) {
        public PackItem(String id, ItemKind kind) { this(id, kind, 1); }

        public PackItem {
            requireId(id);
            java.util.Objects.requireNonNull(kind);
            if (quantity < 1 || quantity > (kind == ItemKind.MINERAL ? MINERAL_STACK_SIZE : 1)) {
                throw new IllegalArgumentException("Invalid pack quantity");
            }
        }

        @Override
        public String toString() {
            // Frozen replay hashes use the original two-field representation for existing items.
            return "PackItem[id=" + id + ", kind=" + kind
                    + (kind == ItemKind.MINERAL ? ", quantity=" + quantity : "") + "]";
        }
    }

    public static int mineralCapacity(List<PackItem> pack, String mineral) {
        int empty = (MAX_PACK_SLOTS - pack.size()) * MINERAL_STACK_SIZE;
        return empty + pack.stream().filter(item -> item.kind() == ItemKind.MINERAL && item.id().equals(mineral))
                .mapToInt(item -> MINERAL_STACK_SIZE - item.quantity()).sum();
    }

    /** Quantities are calculated by the expedition authority before any pack is changed. */
    public static State carryMinerals(State state, String mineral, int quantity) {
        if (quantity == 0) return state;
        if (quantity < 0 || quantity > mineralCapacity(state.pack(), mineral) || state.ending() != null) {
            throw new IllegalArgumentException("Mineral award does not fit");
        }
        var pack = new ArrayList<>(state.pack());
        for (int index = 0; index < pack.size() && quantity > 0; index++) {
            PackItem item = pack.get(index);
            if (item.kind() != ItemKind.MINERAL || !item.id().equals(mineral)) continue;
            int added = Math.min(quantity, MINERAL_STACK_SIZE - item.quantity());
            pack.set(index, new PackItem(mineral, ItemKind.MINERAL, item.quantity() + added));
            quantity -= added;
        }
        while (quantity > 0) {
            int added = Math.min(quantity, MINERAL_STACK_SIZE);
            pack.add(new PackItem(mineral, ItemKind.MINERAL, added));
            quantity -= added;
        }
        return new State(state.rulesHash(), state.seed(), state.sequence(), state.roomId(), state.previousRoom(), state.light(),
                state.lightDecay(), state.transitions(), state.party(), pack, state.visited(), state.resolved(),
                state.discoveredHidden(), state.objectiveDone(), state.pendingEncounter(), state.ending());
    }

    public sealed interface Feature permits Curio, Trap, Encounter, Treasure, Camp, AuthoredEvent {}
    public record Curio(String supply, int modifier, String loot) implements Feature {
        public Curio { requireId(supply); requireId(loot); requireModifier(modifier); }
    }
    public record Trap(int modifier, int damage, int stress) implements Feature {
        public Trap {
            requireModifier(modifier);
            if (damage < 1 || stress < 0 || stress > 100) throw new IllegalArgumentException("Invalid trap");
        }
    }
    public record Encounter(String id, boolean avoidable, int stealthModifier) implements Feature {
        public Encounter { requireId(id); requireModifier(stealthModifier); }
    }
    public record Treasure(String loot) implements Feature { public Treasure { requireId(loot); } }
    public record Camp() implements Feature {}
    public record AuthoredEvent(String id, int stress) implements Feature {
        public AuthoredEvent { requireId(id); requireModifier(stress); }
    }

    public sealed interface Command permits Move, RoutedMove, Interact, Approach, ResolveBattle, CampRest, UseOil, UseFieldItem, UseCampKit, Discard,
            Extract, DesperateRetreat, RecoverGear {}
    public record Move(String exitId) implements Command {}
    /** Used only after the expedition authority validates a moving passage. */
    public record RoutedMove(String destination) implements Command {}
    public record Interact(String memberId, String supplyId) implements Command {}
    /** Who struck first in the room, when the client resolved the approach in real time; null keeps the detection roll. */
    public enum Initiative { PARTY, ENEMY }
    public record Approach(String memberId, boolean avoid, Initiative initiative) implements Command {
        public Approach(String memberId, boolean avoid) { this(memberId, avoid, null); }

        @Override
        public String toString() {
            // Keep the frozen replay encoding for approaches without a real-time initiative.
            return "Approach[memberId=" + memberId + ", avoid=" + avoid + (initiative == null ? "" : ", initiative=" + initiative) + "]";
        }
    }
    /** Internal handoff from the ranked authority; this command is never accepted from a client. */
    public record ResolveBattle(BattleOutcome outcome, List<Member> party, int light, List<PackItem> pack,
                                long acceptedSequence) implements Command {
        public ResolveBattle { party = List.copyOf(party); pack = List.copyOf(pack); }
    }
    public record CampRest(String memberId, CampSkill skill) implements Command {}
    public record UseOil() implements Command {}
    public record UseFieldItem(String memberId, String itemId) implements Command {}
    public record UseCampKit(String itemId) implements Command {}
    public record Discard(int slot) implements Command {}
    public record Extract() implements Command {}
    public record DesperateRetreat() implements Command {}
    /** Issued internally after the consequences rules verify Fallen ownership and eligibility. */
    public record RecoverGear(String memberId, String gearId, int stressCost, boolean tongs) implements Command {
        public RecoverGear(String memberId, String gearId, int stressCost) { this(memberId, gearId, stressCost, false); }
        @Override public String toString() {
            return tongs ? "RecoverGear[" + memberId + ", " + gearId + ", " + stressCost + ", tongs]"
                    : "RecoverGear[memberId=" + memberId + ", gearId=" + gearId + ", stressCost=" + stressCost + "]";
        }
    }

    public record PendingEncounter(String id, RankedBattle.Opening opening, boolean sealed) {}

    public record State(String rulesHash, int seed, long sequence, String roomId, String previousRoom, int light,
                        int lightDecay, int transitions, List<Member> party, List<PackItem> pack, Set<String> visited,
                        Set<String> resolved, Set<String> discoveredHidden, boolean objectiveDone,
                        PendingEncounter pendingEncounter, Ending ending) {
        public State {
            party = List.copyOf(party);
            pack = List.copyOf(pack);
            visited = ordered(visited);
            resolved = ordered(resolved);
            discoveredHidden = ordered(discoveredHidden);
        }

        public String hash() { return digest(toString()); }
        public LightBand lightBand() { return LightBand.at(light); }
    }

    public record Event(String kind, Map<String, Object> data) {
        public Event { data = Collections.unmodifiableMap(new TreeMap<>(data)); }
    }

    public sealed interface Result permits Accepted, Rejected { State state(); }
    public record Accepted(State state, List<Event> events, List<PackItem> packBeforeEnding) implements Result {
        public Accepted {
            events = List.copyOf(events);
            packBeforeEnding = List.copyOf(packBeforeEnding);
        }
    }
    public record Rejected(State state, String code, boolean retryable) implements Result {}

    private final DungeonGenerator.Layout layout;
    private final Map<String, Feature> features;
    private final Map<String, Map<String, String>> exits;
    private final String rulesHash;
    private final Set<String> safeExits;
    private final boolean explorationObjective;

    public Exploration(DungeonGenerator.Layout layout, Map<String, Feature> features) {
        this(layout, features, Set.of());
    }

    public Exploration(DungeonGenerator.Layout layout, Map<String, Feature> features, Set<String> safeExits) {
        this(layout, features, safeExits, false);
    }

    public Exploration(DungeonGenerator.Layout layout, Map<String, Feature> features, Set<String> safeExits,
                       boolean explorationObjective) {
        this.explorationObjective = explorationObjective;
        this.safeExits = Set.copyOf(safeExits);
        this.layout = java.util.Objects.requireNonNull(layout);
        this.features = Map.copyOf(features);
        exits = layout.exitsByRoom();
        if (!layout.rooms().keySet().containsAll(features.keySet()) || !layout.rooms().keySet().containsAll(safeExits) || !validLayout(layout)) {
            throw new IllegalArgumentException("Invalid exploration layout or feature room");
        }
        var contents = new StringBuilder("exploration_v1\n");
        contents.append(layout.entry()).append('\n').append(layout.objective()).append('\n').append(layout.extraction());
        new TreeMap<>(layout.rooms()).forEach((id, room) -> contents.append('\n').append(id).append(' ')
                .append(room.kind()).append(' ').append(room.cell()).append(' ').append(room.template()).append(' ')
                .append(new TreeMap<>(exits.get(id))).append(' ').append(this.features.get(id)));
        if (!safeExits.isEmpty()) contents.append("\nsafe_exits ").append(new TreeSet<>(safeExits));
        if (explorationObjective) contents.append("\nexploration_objective");
        rulesHash = digest(contents.toString());
    }

    public State start(int seed, int initialLight, int lightDecay, List<Member> party, List<PackItem> pack) {
        LightBand.at(initialLight);
        if (lightDecay < 1 || lightDecay > 100 || party.isEmpty() || party.size() > 4 || pack.size() > MAX_PACK_SLOTS
                || party.stream().anyMatch(Member::dead) || party.stream().map(Member::id).distinct().count() != party.size()) {
            throw new IllegalArgumentException("Invalid expedition preparation");
        }
        return new State(rulesHash, seed, 0, layout.entry(), null, initialLight, lightDecay, 0, party, pack, Set.of(layout.entry()),
                Set.of(), Set.of(), false, null, null);
    }

    public Map<String, String> visibleExits(State state) {
        var visible = new TreeMap<String, String>();
        exits.get(state.roomId()).forEach((direction, destination) -> {
            if (layout.rooms().get(destination).kind() != DungeonGenerator.Kind.HIDDEN
                    || state.discoveredHidden().contains(destination)) visible.put(direction, destination);
        });
        return Collections.unmodifiableMap(visible);
    }

    /** Reopen an encounter without losing the rest of the room history. */
    public State reopenEncounter(State state) {
        if (state.pendingEncounter() != null || state.ending() != null
                || !(features.get(state.roomId()) instanceof Encounter) || !state.resolved().contains(state.roomId())) return state;
        var resolved = new TreeSet<>(state.resolved());
        resolved.remove(state.roomId());
        return new State(state.rulesHash(), state.seed(), state.sequence(), state.roomId(), state.previousRoom(),
                state.light(), state.lightDecay(), state.transitions(), state.party(), state.pack(), state.visited(),
                resolved, state.discoveredHidden(), state.objectiveDone(), state.pendingEncounter(), state.ending());
    }

    /** The unresolved encounter of the current room, or null (#288: the room shows its foe by type). */
    public String encounterId(State state) {
        return currentFeature(state) instanceof Encounter encounter ? encounter.id() : null;
    }

    public Accepted mineDust(State state, String ambush) {
        if (!rulesHash.equals(state.rulesHash()) || state.pendingEncounter() != null || state.ending() != null
                || currentFeature(state) instanceof Encounter) {
            throw new IllegalArgumentException("Mining needs an active room without an encounter");
        }
        var stroke = new Transition(state, null, null);
        stroke.setLight(Math.max(0, state.light() - 2));
        if (ambush != null) {
            requireId(ambush);
            stroke.pendingEncounter = new PendingEncounter(ambush, RankedBattle.Opening.SURPRISED, state.previousRoom() == null);
        }
        return stroke.accept();
    }

    /** #519: the light cost of the next moves, for a region whose state changes during a run. */
    public State withLightDecay(State state, int decay) {
        if (decay < 1 || decay > 100) throw new IllegalArgumentException("Invalid light decay");
        return decay == state.lightDecay() ? state : new State(state.rulesHash(), state.seed(), state.sequence(), state.roomId(),
                state.previousRoom(), state.light(), decay, state.transitions(), state.party(), state.pack(), state.visited(),
                state.resolved(), state.discoveredHidden(), state.objectiveDone(), state.pendingEncounter(), state.ending());
    }

    /** #519: a patrol meets the party as it enters an open room. The foe is seen first, so the opening is normal. */
    public State meetPatrol(State state, String encounter) {
        if (state.pendingEncounter() != null || state.ending() != null || state.previousRoom() == null
                || currentFeature(state) instanceof Encounter) throw new IllegalArgumentException("No room for a patrol");
        requireId(encounter);
        return new State(state.rulesHash(), state.seed(), state.sequence(), state.roomId(), state.previousRoom(), state.light(),
                state.lightDecay(), state.transitions(), state.party(), state.pack(), state.visited(), state.resolved(),
                state.discoveredHidden(), state.objectiveDone(),
                new PendingEncounter(encounter, RankedBattle.Opening.NORMAL, false), null);
    }

    public String visibleFeature(State state) {
        Feature feature = currentFeature(state);
        if (feature instanceof Curio) return "curio";
        if (feature instanceof Trap) return "trap";
        if (feature instanceof Encounter) return "encounter";
        if (feature instanceof Treasure) return "treasure";
        if (feature instanceof Camp) return "camp";
        if (feature instanceof AuthoredEvent) return "authored_event";
        return !state.objectiveDone() && state.roomId().equals(layout.objective()) ? "objective" : "none";
    }

    public Set<String> availableActions(State state) {
        var actions = new TreeSet<String>();
        if (state.ending() != null || state.pendingEncounter() != null) return Set.of();
        Feature feature = currentFeature(state);
        if (!blocksExit(feature) && !visibleExits(state).isEmpty()) actions.add("move");
        if (feature instanceof Encounter encounter) {
            actions.add("approach");
            if (encounter.avoidable()) actions.add("avoid");
        } else if (feature instanceof Camp && supplyCount(state.pack(), RATION) > 0) {
            actions.add("camp");
        } else if (!(feature instanceof Camp) && !visibleFeature(state).equals("none")) {
            actions.add("interact");
        }
        if (!state.pack().isEmpty()) actions.add("discard");
        if (state.pack().stream().anyMatch(item -> ForgeSupplies.field(item.id()))) actions.add("use_field_item");
        if (state.light() < 100 && supplyCount(state.pack(), OIL) > 0) actions.add("use_oil");
        if ((state.roomId().equals(layout.extraction()) || safeExits.contains(state.roomId())) && !blocksExit(feature)) actions.add("extract");
        actions.add("desperate_retreat");
        return Collections.unmodifiableSet(actions);
    }

    public Result apply(State state, Command command) {
        return apply(state, command, null);
    }

    public Result apply(State state, Command command, ExpeditionStress mind) {
        return apply(state, command, mind, null);
    }

    /** The co-op authority has already reserved space in a companion's pack for an overflow item. */
    public Result interactWithOverflow(State state, Interact command, ExpeditionStress mind, Consumer<PackItem> overflow) {
        return apply(state, command, mind, java.util.Objects.requireNonNull(overflow));
    }

    private Result apply(State state, Command command, ExpeditionStress mind, Consumer<PackItem> overflow) {
        if (!rulesHash.equals(state.rulesHash())) return reject(state, "rules_mismatch");
        if (state.ending() != null) return reject(state, "expedition_ended");
        if (state.pendingEncounter() != null && !(command instanceof ResolveBattle)) {
            return reject(state, "combat_active");
        }
        if (command instanceof ResolveBattle battle && (!validBattle(state, battle))) {
            return reject(state, "invalid_battle_result");
        }
        var run = new Transition(state, mind, overflow);
        String error = run.execute(command);
        if (error != null) return new Rejected(state, error, error.equals("pack_full"));
        if (run.ending == null && run.party.stream().allMatch(Member::dead)) run.finish(Ending.PARTY_WIPE);
        return run.accept();
    }

    public static int checkChance(int attribute, int modifier) {
        return (int) Math.max(5, Math.min(95, 50L + 4L * (attribute - 10L) + modifier));
    }

    private Feature currentFeature(State state) {
        return state.resolved().contains(state.roomId()) ? null : features.get(state.roomId());
    }

    private static boolean blocksExit(Feature feature) {
        return feature instanceof Trap || feature instanceof Encounter;
    }

    private static boolean validLayout(DungeonGenerator.Layout layout) {
        var rooms = layout.rooms();
        return rooms.containsKey(layout.entry()) && rooms.containsKey(layout.objective()) && rooms.containsKey(layout.extraction())
                && rooms.entrySet().stream().allMatch(entry -> entry.getKey().equals(entry.getValue().id())
                && entry.getValue().exits().values().stream().allMatch(rooms::containsKey));
    }

    private static boolean validBattle(State state, ResolveBattle battle) {
        if (state.pendingEncounter() == null || battle.outcome() == null || battle.acceptedSequence() < state.sequence()
                || battle.acceptedSequence() == Long.MAX_VALUE
                || battle.outcome() == BattleOutcome.RETREAT && (state.previousRoom() == null || state.pendingEncounter().sealed())
                || battle.outcome() == BattleOutcome.OVERRUN && !state.pendingEncounter().sealed() && state.previousRoom() != null
                || battle.light() < 0 || battle.light() > 100 || battle.pack().size() > MAX_PACK_SLOTS
                || battle.party().size() != state.party().size()
                || (battle.outcome() == BattleOutcome.WIPE) != battle.party().stream().allMatch(Member::dead)
                || !validBattlePack(state.pack(), battle.pack())) return false;
        var expected = new TreeMap<String, Member>();
        state.party().forEach(member -> expected.put(member.id(), member));
        for (Member member : battle.party()) {
            Member before = expected.remove(member.id());
            if (before == null || before.dead() && !before.equals(member)
                    || !before.vitals(member.hp(), member.stress(), member.dead()).equals(member)) {
                return false;
            }
        }
        return true;
    }

    private static boolean validBattlePack(List<PackItem> before, List<PackItem> after) {
        var net = new java.util.HashMap<String, Integer>();
        before.stream().filter(item -> item.id().equals(ForgeSupplies.RAW)).forEach(item -> net.merge(item.id(), item.quantity(), Integer::sum));
        after.stream().filter(item -> item.id().equals(ForgeSupplies.RAW)).forEach(item -> net.merge(item.id(), -item.quantity(), Integer::sum));
        if (net.getOrDefault(ForgeSupplies.RAW, 0) < 0) return false;
        if (net.getOrDefault(ForgeSupplies.RAW, 0) > 0) before = ForgeSupplies.spend(before, net);
        int next = 0;
        for (PackItem item : before) {
            if (next < after.size() && item.equals(after.get(next))) next++;
            else if (item.kind() != ItemKind.SUPPLY) return false;
        }
        return next == after.size();
    }

    private final class Transition {
        private final State start;
        private final List<Event> events = new ArrayList<>();
        private final ExpeditionStress mind;
        private final Consumer<PackItem> overflow;
        private final List<Member> party;
        private final List<PackItem> pack;
        private final Set<String> visited, resolved, discoveredHidden;
        private final CommandRandom random;
        private String roomId, previousRoom;
        private int light, transitions;
        private boolean objectiveDone;
        private PendingEncounter pendingEncounter;
        private Ending ending;
        private List<PackItem> packBeforeEnding = List.of();
        private long sequence;

        Transition(State state, ExpeditionStress mind, Consumer<PackItem> overflow) {
            start = state;
            this.mind = mind;
            this.overflow = overflow;
            sequence = Math.incrementExact(state.sequence());
            random = new CommandRandom(state.seed(), sequence);
            roomId = state.roomId();
            previousRoom = state.previousRoom();
            light = state.light();
            transitions = state.transitions();
            objectiveDone = state.objectiveDone();
            pendingEncounter = state.pendingEncounter();
            party = new ArrayList<>(state.party());
            pack = new ArrayList<>(state.pack());
            visited = new TreeSet<>(state.visited());
            resolved = new TreeSet<>(state.resolved());
            discoveredHidden = new TreeSet<>(state.discoveredHidden());
        }

        String execute(Command command) {
            Feature feature = currentFeature(start);
            if (command instanceof Move move)
                return move(move.exitId() == null ? null : visibleExits(start).get(move.exitId()), feature);
            if (command instanceof RoutedMove routed) return move(routed.destination(), feature);
            if (command instanceof Interact action) return interact(action, feature);
            if (command instanceof Approach approach) return approach(approach, feature);
            if (command instanceof CampRest rest) return camp(rest, feature);
            if (command instanceof UseFieldItem use) return fieldItem(use);
            if (command instanceof UseCampKit kit) return consume(kit.itemId(), 1) == 1 ? null : "missing_supply";
            if (command instanceof ResolveBattle battle) {
                battle(battle);
                return null;
            }
            if (command instanceof UseOil) {
                if (light == 100) return "light_full";
                if (consume(OIL, 1) == 0) return "missing_supply";
                setLight(Math.min(100, light + OIL_LIGHT));
                return null;
            }
            if (command instanceof Discard discard) {
                if (discard.slot() < 0 || discard.slot() >= pack.size()) return "invalid_slot";
                pack.remove(discard.slot());
                packChanged();
                return null;
            }
            if (command instanceof Extract) {
                boolean primary = roomId.equals(layout.extraction());
                if ((!primary && !safeExits.contains(roomId)) || blocksExit(feature)) return "extraction_unavailable";
                finish(primary && objectiveDone ? Ending.FULL_EXTRACTION : Ending.PARTIAL_EXTRACTION);
                return null;
            }
            if (command instanceof RecoverGear recovery) {
                int member = livingIndex(recovery.memberId());
                if (member < 0) return "invalid_member";
                if (recovery.tongs() && consume(ForgeSupplies.TONGS, 1) == 0) return "missing_supply";
                if (pack.size() >= MAX_PACK_SLOTS) return "pack_full";
                pack.add(new PackItem(recovery.gearId(), ItemKind.RECOVERED_GEAR));
                packChanged();
                stress(member, recovery.stressCost(), "recovered_gear");
                return null;
            }
            if (command instanceof DesperateRetreat) {
                finish(Ending.DESPERATE_RETREAT);
                return null;
            }
            return "invalid_command";
        }

        private String move(String destination, Feature feature) {
            if (blocksExit(feature)) return "room_blocked";
            if (destination == null || !layout.rooms().containsKey(destination)) return "invalid_exit";
            previousRoom = roomId;
            roomId = destination;
            boolean first = visited.add(roomId);
            transitions = Math.incrementExact(transitions);
            emit("room_entered", Map.of("room_id", roomId, "first_visit", first));
            if (explorationObjective && !objectiveDone && roomId.equals(layout.objective())) {
                objectiveDone = true;
                emit("objective_completed", Map.of("room_id", roomId));
            }
            setLight(Math.max(0, light - start.lightDecay()));
            LightBand band = LightBand.at(light);
            stressParty(band.stress, "darkness");
            if (transitions % MEAL_INTERVAL == 0) meal();
            if (party.stream().anyMatch(member -> !member.dead())) revealHidden(band);
            return null;
        }

        private void meal() {
            int required = (int) ((party.stream().filter(member -> !member.dead()).count() + 1) / 2);
            int eaten = consume(RATION, required);
            emit("meal", Map.of("required", required, "eaten", eaten));
            if (eaten == required) return;
            // A partial meal feeds the first living members in the current formation.
            int fed = eaten * 2;
            for (int i = 0; i < party.size(); i++) {
                if (party.get(i).dead()) continue;
                if (fed > 0) fed--;
                else {
                    stress(i, MISSED_MEAL_STRESS, "hunger");
                    damage(i, MISSED_MEAL_DAMAGE, "hunger");
                }
            }
        }

        private void revealHidden(LightBand band) {
            for (String destination : new TreeSet<>(exits.get(roomId).values())) {
                if (layout.rooms().get(destination).kind() == DungeonGenerator.Kind.HIDDEN
                        && !discoveredHidden.contains(destination) && roll(band.hiddenChance)) {
                    discoveredHidden.add(destination);
                    emit("hidden_exit_found", Map.of("room_id", roomId, "destination", destination));
                }
            }
        }

        private String interact(Interact command, Feature feature) {
            int member = livingIndex(command.memberId());
            if (member < 0) return "invalid_member";
            String supply = command.supplyId();
            if (feature instanceof Curio curio) {
                boolean guaranteed = supply != null && curio.supply().equals(ForgeSupplies.equivalent(supply));
                if (supply != null && !guaranteed) return "wrong_supply";
                if (guaranteed && supplyCount(pack, supply) == 0) return "missing_supply";
                if (!guaranteed && pack.size() == MAX_PACK_SLOTS && overflow == null) return "pack_full";
                boolean success = guaranteed || roll(memberCheck(member, curio.modifier()));
                if (guaranteed) consume(supply, 1);
                if (success) interactionLoot(curio.loot());
                emit("curio_resolved", Map.of("room_id", roomId, "member_id", command.memberId(), "success", success,
                        "used_supply", guaranteed));
                if (!success && mind != null) stress(member, 3, "failed_check");
            } else if (supply != null) return "wrong_supply";
            else if (feature instanceof Trap trap) {
                boolean success = roll(memberCheck(member, trap.modifier()));
                emit("trap_resolved", Map.of("room_id", roomId, "member_id", command.memberId(), "success", success));
                if (!success) {
                    stress(member, trap.stress(), "trap");
                    damage(member, trap.damage(), "trap");
                }
            } else if (feature instanceof Treasure treasure) {
                if (pack.size() == MAX_PACK_SLOTS && overflow == null) return "pack_full";
                interactionLoot(treasure.loot());
            } else if (feature instanceof AuthoredEvent authored) {
                emit("authored_event", Map.of("event_id", authored.id(), "room_id", roomId));
                stressParty(authored.stress(), authored.id());
            } else if (feature == null && !objectiveDone && roomId.equals(layout.objective())) {
                objectiveDone = true;
                emit("objective_completed", Map.of("room_id", roomId));
                return null;
            } else return "interaction_unavailable";
            resolved.add(roomId);
            return null;
        }

        private String approach(Approach command, Feature feature) {
            if (!(feature instanceof Encounter encounter)) return "interaction_unavailable";
            int member = livingIndex(command.memberId());
            if (member < 0) return "invalid_member";
            if (command.avoid() && !encounter.avoidable()) return "encounter_unavoidable";
            if (command.avoid() && command.initiative() != null) return "invalid_command";
            RankedBattle.Opening opening;
            if (command.initiative() != null) {
                // #257 owner direction: striking the foe first takes the first turn; being caught gives it to the foe.
                opening = command.initiative() == Initiative.PARTY ? RankedBattle.Opening.ADVANTAGE : RankedBattle.Opening.SURPRISED;
            } else {
                LightBand band = LightBand.at(light);
                int stealth = party.get(member).stealthModifier() + encounter.stealthModifier();
                int roll = random.below(100) + 1;
                int surprised = clamp(25 + band.detection - stealth, 5, 90);
                boolean undetected = roll > surprised;
                if (command.avoid() && undetected) {
                    resolved.add(roomId);
                    emit("encounter_avoided", Map.of("encounter_id", encounter.id(), "member_id", command.memberId()));
                    return null;
                }
                opening = RankedBattle.Opening.NORMAL;
                if (!undetected) opening = RankedBattle.Opening.SURPRISED;
                else if (roll > clamp(70 + (band.detection - stealth) / 2, surprised, 95)) opening = RankedBattle.Opening.ADVANTAGE;
            }
            pendingEncounter = new PendingEncounter(encounter.id(), opening,
                    previousRoom == null || layout.rooms().get(roomId).kind() == DungeonGenerator.Kind.SEALED);
            emit("encounter_started", Map.of("encounter_id", encounter.id(), "opening", opening.name(),
                    "sealed", pendingEncounter.sealed()));
            return null;
        }

        private void battle(ResolveBattle battle) {
            sequence = Math.incrementExact(battle.acceptedSequence());
            party.clear();
            party.addAll(battle.party());
            if (!pack.equals(battle.pack())) {
                pack.clear();
                pack.addAll(battle.pack());
                packChanged();
            }
            setLight(battle.light());
            emit("encounter_resolved", Map.of("encounter_id", pendingEncounter.id(), "outcome", battle.outcome().name()));
            pendingEncounter = null;
            if (battle.outcome() == BattleOutcome.VICTORY) {
                if (features.get(roomId) instanceof Encounter) resolved.add(roomId);
            } else if (battle.outcome() == BattleOutcome.WIPE) finish(Ending.PARTY_WIPE);
            else if (battle.outcome() == BattleOutcome.OVERRUN) finish(Ending.DESPERATE_RETREAT);
            else {
                String encounterRoom = roomId;
                roomId = previousRoom;
                previousRoom = encounterRoom;
                emit("room_entered", Map.of("room_id", roomId, "first_visit", false));
            }
        }

        private String camp(CampRest command, Feature feature) {
            if (!(feature instanceof Camp)) return "camp_unavailable";
            int member = livingIndex(command.memberId());
            if (member < 0) return "invalid_member";
            if (command.skill() == null) return "invalid_camp_skill";
            if (consume(RATION, 1) == 0) return "missing_supply";
            resolved.add(roomId);
            emit("camped", Map.of("room_id", roomId, "member_id", command.memberId(), "skill", command.skill().name()));
            for (int i = 0; i < party.size(); i++) {
                heal(i, (i == member && command.skill() == CampSkill.TEND) ? 5 : 2, "camp");
                stress(i, (i == member && command.skill() == CampSkill.COMFORT) ? -10 : -4, "camp");
            }
            if (roll(CAMP_NIGHT_RISK)) {
                emit("night_event", Map.of("room_id", roomId, "event_id", "restless_night"));
                stressParty(2, "restless_night");
            }
            return null;
        }

        private void finish(Ending outcome) {
            ending = outcome;
            if (outcome == Ending.DESPERATE_RETREAT) stressParty(RETREAT_STRESS, "desperate_retreat");
            packBeforeEnding = List.copyOf(pack);
            if (pack.removeIf(item -> outcome == Ending.PARTY_WIPE
                    || (outcome == Ending.DESPERATE_RETREAT && item.kind() == ItemKind.FOUND_LOOT))) packChanged();
            emit("expedition_ended", Map.of("ending", ending.name(), "reward", ending.reward().name(),
                    "secures_loot", ending.securesLoot()));
        }

        private void damage(int index, int amount, String source) {
            Member member = party.get(index);
            if (member.dead() || amount == 0) return;
            if (member.lastBreath()) {
                boolean survives = roll(member.deathblowResistance());
                emit("deathblow", Map.of("member_id", member.id(), "survived", survives, "source", source));
                if (!survives) {
                    party.set(index, member.vitals(0, member.stress(), true));
                    emit("member_died", Map.of("member_id", member.id(), "source", source, "room_id", roomId));
                    applyMind(ExpeditionStress.Source.event(ExpeditionStress.Cause.DEATH, member.id(), member.id()));
                }
                return;
            }
            int hp = Math.max(0, member.hp() - amount);
            updateHp(index, hp, source);
            if (hp == 0) {
                emit("last_breath_started", Map.of("member_id", member.id(), "source", source));
                applyMind(ExpeditionStress.Source.event(ExpeditionStress.Cause.LAST_BREATH, member.id(), member.id()));
            }
        }

        private String fieldItem(UseFieldItem use) {
            String id = use.itemId();
            if (id == null || !ForgeSupplies.field(id)) return "invalid_command";
            if (ForgeSupplies.count(pack, id) == 0) return "missing_supply";
            if (id.equals(ForgeSupplies.TINDER) || id.equals(ForgeSupplies.WICK)) {
                if (light >= 100) return "invalid_command";
                setLight(Math.min(100, light + (id.equals(ForgeSupplies.TINDER) ? 12 : 20)));
            } else {
                int index = livingIndex(use.memberId());
                if (index < 0 || party.get(index).dead() || party.get(index).hp() == party.get(index).maxHp()
                        && !id.equals(ForgeSupplies.SHIM) && !id.equals(ForgeSupplies.WHETSTONE)) return "invalid_command";
                if (!id.equals(ForgeSupplies.SHIM) && !id.equals(ForgeSupplies.WHETSTONE)) heal(index, id.equals(ForgeSupplies.MOON_TONIC) ? 10 : id.equals(ForgeSupplies.CLOT_TONIC) ? 4 : 3, id);
            }
            var rest = ForgeSupplies.spend(pack, Map.of(id, 1));
            pack.clear();
            pack.addAll(rest);
            packChanged();
            return null;
        }

        private void heal(int index, int amount, String source) {
            Member member = party.get(index);
            if (member.dead() || member.hp() == member.maxHp()) return;
            updateHp(index, member.hp() + Math.min(amount, member.maxHp() - member.hp()), source);
            if (member.lastBreath()) emit("last_breath_ended", Map.of("member_id", member.id(), "source", source));
        }

        private void updateHp(int index, int hp, String source) {
            Member member = party.get(index);
            party.set(index, member.vitals(hp, member.stress(), false));
            emit("hp_changed", Map.of("member_id", member.id(), "hp", hp, "delta", hp - member.hp(), "source", source));
        }

        private void stressParty(int delta, String source) {
            for (int i = 0; i < party.size(); i++) stress(i, delta, source);
        }

        private void stress(int index, int delta, String source) {
            Member member = party.get(index);
            if (member.dead()) return;
            if (mind != null) {
                if (delta != 0) applyMind(ExpeditionStress.Source.direct("", member.id(), delta, source));
                return;
            }
            int value = clamp(member.stress() + delta, 0, 100);
            if (value == member.stress()) return;
            party.set(index, member.vitals(member.hp(), value, false));
            emit("stress_changed", Map.of("member_id", member.id(), "stress", value, "delta", value - member.stress(),
                    "source", source));
        }

        private int memberCheck(int index, int modifier) {
            var member = party.get(index);
            int stressModifier = mind == null ? 0 : mind.checkModifier(member.id());
            return checkChance(member.checkAttribute(), modifier + stressModifier);
        }

        private void applyMind(ExpeditionStress.Source source) {
            if (mind == null) return;
            var context = party.stream().map(member -> new ExpeditionStress.Member(member.id(), member.hp(),
                    member.maxHp(), member.dead())).toList();
            var effect = mind.apply(new ExpeditionStress.Frame(start.seed(), sequence, 0, context), source);
            for (var event : effect.events()) {
                if (!"last_breath".equals(event.type())) emit(event.type(), event.data());
            }
            var collapsed = new ArrayList<String>();
            for (var change : effect.vitals()) {
                int index = livingIndex(change.id());
                if (index < 0) continue;
                Member member = party.get(index);
                party.set(index, member.vitals(change.hp(), change.stress(), false));
                if (change.hp() == member.hp()) continue;
                emit("hp_changed", Map.of("member_id", member.id(), "hp", change.hp(), "delta", change.hp() - member.hp(),
                        "source", "collapse"));
                if (change.hp() == 0) {
                    emit("last_breath_started", Map.of("member_id", member.id(), "source", "collapse"));
                    collapsed.add(member.id());
                }
            }
            for (String id : collapsed) applyMind(ExpeditionStress.Source.event(ExpeditionStress.Cause.LAST_BREATH, id, id));
        }

        private int livingIndex(String id) {
            for (int i = 0; i < party.size(); i++) {
                Member member = party.get(i);
                if (member.id().equals(id) && !member.dead()) return i;
            }
            return -1;
        }

        private int consume(String id, int count) {
            int consumed = 0;
            for (int i = 0; i < pack.size() && consumed < count;) {
                if (isSupply(pack.get(i), id)) {
                    pack.remove(i);
                    consumed++;
                } else i++;
            }
            if (consumed > 0) packChanged();
            return consumed;
        }

        private void loot(String id) {
            pack.add(new PackItem(id, ItemKind.FOUND_LOOT));
            if (pack.size() < MAX_PACK_SLOTS && roll(LightBand.at(light).bonusLootChance)) {
                pack.add(new PackItem(id, ItemKind.FOUND_LOOT));
            }
            packChanged();
        }

        private void interactionLoot(String id) {
            if (pack.size() == MAX_PACK_SLOTS) overflow.accept(new PackItem(id, ItemKind.FOUND_LOOT));
            else loot(id);
        }

        private void packChanged() { emit("pack_changed", Map.of("used_slots", pack.size(), "capacity", MAX_PACK_SLOTS)); }

        private void setLight(int value) {
            int delta = value - light;
            light = value;
            if (delta != 0) emit("light_changed", Map.of("light", light, "delta", delta, "band", LightBand.at(light).name()));
        }

        private boolean roll(int chance) { return random.below(100) < chance; }

        private void emit(String kind, Map<String, Object> data) { events.add(new Event(kind, data)); }

        private Accepted accept() {
            return new Accepted(new State(rulesHash, start.seed(), sequence, roomId, previousRoom, light, start.lightDecay(),
                    transitions, party, pack, visited, resolved, discoveredHidden, objectiveDone, pendingEncounter, ending),
                    events, packBeforeEnding);
        }
    }

    private static boolean isSupply(PackItem item, String id) { return item.kind() == ItemKind.SUPPLY && item.id().equals(id); }

    private static long supplyCount(List<PackItem> pack, String id) {
        return pack.stream().filter(item -> isSupply(item, id)).count();
    }

    private static Rejected reject(State state, String code) { return new Rejected(state, code, false); }

    private static Set<String> ordered(Set<String> values) { return Collections.unmodifiableSet(new TreeSet<>(values)); }

    private static void requireId(String id) {
        if (id == null || !ID.matcher(id).matches()) throw new IllegalArgumentException("Invalid exploration ID");
    }

    private static void requireModifier(int modifier) {
        if (modifier < -100 || modifier > 100) throw new IllegalArgumentException("Invalid exploration modifier");
    }

    private static String digest(String value) {
        try {
            return ContentText.hex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Required SHA-256 implementation missing", exception);
        }
    }
}
