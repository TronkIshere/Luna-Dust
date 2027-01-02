package lunadust.runtime;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;
import lunadust.rules.ExpeditionConsequences;
import lunadust.rules.Exploration;
import lunadust.rules.ForgeSupplies;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;

/** A detached multi-company expedition. The host reconstructs it from pinned inputs and recorded actions before mutation. */
public final class HostedCoopExpedition {
    public static final int MAX_ACCOUNTS = 8;
    private final Map<Long, Integer> groups = new TreeMap<>();
    private final java.util.Set<Long> withdrawVotes = new java.util.TreeSet<>();

    public record Company(long account, HostedAuthority authority, List<String> roster) {
        public Company { roster = List.copyOf(roster); }

        boolean hasPriestess() {
            return roster.stream().map(authority::rosterRole).anyMatch(LocalSettlement.PRIESTESS::equals);
        }
    }

    public record Window(long decision, long battleSequence, String actor, long owner, Instant deadline) {}
    public record Encounter(long id, String room, long initiator, List<String> frozenActors, Window window) {}
    public record Movement(List<Map<String, Object>> events, Encounter opened, FallenGear.Transfer transfer,
                           Map<String, Long> nextMineralShare) {
        Movement(List<Map<String, Object>> events, Encounter opened) { this(events, opened, null); }
        Movement(List<Map<String, Object>> events, Encounter opened, FallenGear.Transfer transfer) {
            this(events, opened, transfer, Map.of());
        }
    }
    public record Decision(String outcome, String source, Map<String, Object> action, Instant decidedAt, Encounter encounter,
                           List<Map<String, Object>> events) {}
    public record Completion(Map<String, Object> receipt, Map<String, Object> effect) {}
    public record MineralSource(String item, String deposit, int quantity) {}

    public static final class Refused extends RuntimeException {
        public Refused(String reason) { super(reason); }
    }

    private record Player(CoopPartyRules.Company roster, ExpeditionSessions sessions, ExpeditionSessions.Run run) {
        long account() { return roster.account(); }
        Exploration.State state() { return run.snapshot.exploration(); }
        boolean ended() { return state().ending() != null; }
    }

    private static final class Fight {
        final long id;
        final int startingLight;
        final Player initiator;
        final String room;
        List<CoopPartyRules.Actor> actors;
        List<Long> participants;
        final RankedBattle battle;
        CoopCombatDecision engine;
        Map<Long, Integer> startingStock;
        final Map<Long, Integer> startingOil;
        Map<Long, Map<String, Integer>> startingField;
        Map<String, RankedBattle.Unit> baseline;
        final List<RankedBattle.Skill> skills;
        final Map<Long, CoopDecisionPolicy.Receipt> receipts = new HashMap<>();
        boolean hastened;
        CoopCombatDecision.Snapshot snapshot;
        CoopDecisionPolicy.Window window;
        Support pending;
        long caller;
        CoopBossRaid raid;
        Player requester;
        Map<String, RankedBattle.Fighter> withdrawn = Map.of();
        final java.util.Set<Long> retreatApprovals = new java.util.HashSet<>();
        boolean retreatAllowed() {
            return participants.stream().allMatch(owner -> owner == window.ownerAccount() || retreatApprovals.contains(owner));
        }
        final int seconds;

        CoopCombatDecision nextEngine() { return pending == null ? engine : pending.engine(); }

        Optional<CoopCombatDecision.Accepted> apply(RankedBattle.Action action) {
            return nextEngine().apply(snapshot, action, pending == null ? null : pending.stock(),
                    raid == null ? null : raid.turn(id));
        }

        Fight(long id, Player initiator, List<CoopPartyRules.Actor> actors, RankedBattle battle, CoopCombatDecision engine,
              CoopCombatDecision.Snapshot snapshot, Instant openedAt, List<RankedBattle.Unit> baseline, int seconds) {
            this.seconds = seconds;
            this.id = id;
            this.initiator = initiator;
            room = initiator.state().roomId();
            this.actors = List.copyOf(actors);
            participants = this.actors.stream().map(CoopPartyRules.Actor::account).distinct().toList();
            this.battle = battle;
            this.engine = engine;
            startingStock = snapshot.bandages();
            startingOil = snapshot.oil();
            startingLight = snapshot.battle().light();
            startingField = snapshot.fieldStock();
            this.baseline = baseline.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(RankedBattle.Unit::id, unit -> unit));
            skills = initiator.run().rules.skills();
            this.snapshot = snapshot;
            if (snapshot.battle().actorId() != null) window = CoopDecisionPolicy.open(1, snapshot.battle(), engine.ownership(), openedAt, seconds);
        }

        Encounter describe() {
            Window live = window == null ? null : new Window(window.id(), window.battleSequence(), window.actorId(), window.ownerAccount(), window.deadline());
            return new Encounter(id, room, initiator.account(), actors.stream().map(CoopPartyRules.Actor::id).toList(), live);
        }
    }

    private final Map<Long, Player> players;
    private final String session;
    private final String scenario;
    private final boolean recovery;
    private final Map<String, FallenGear.Transfer> transfers = new TreeMap<>();
    private final Map<Long, Fight> fights = new TreeMap<>();
    private final Map<String, MineralDeposits.Claim> mineralClaims = new HashMap<>();
    private final Map<String, Long> mineralOddRecipients = new HashMap<>();
    private final Map<Long, List<MineralSource>> mined = new HashMap<>();
    private long nextFight = 1;
    // Opt-in is pinned on embark. Old command logs retain their original movement, oil and battle rules.
    private Map<?, ?> wellPlans;
    private boolean living;
    private boolean deployments;
    private final Map<String, CoopDeployment> plans = new TreeMap<>();

    public void enableDeployment() {
        if (!living || players.values().stream().anyMatch(p -> p.roster().members().size() != 4))
            throw new Refused("invalid_party");
        deployments = true;
    }
    private final CharacterJourney.Log journey = new CharacterJourney.Log();
    private Map<String,List<String>> bonds = Map.of();

    public List<CharacterJourney> journeys(long account) {
        return journey.report(player(account).run(), scenario, account + ":");
    }

    /** Only the host supplies these at departure. Replays use the same snapshot. */
    public void enableBonds(Map<?,?> snapshot) {
        var pairs = new TreeMap<String,List<String>>();
        snapshot.forEach((id, peers) -> pairs.put((String) id, ((List<?>)peers).stream().map(String.class::cast).toList()));
        bonds = Map.copyOf(pairs);
    }

    private boolean raids;
    private Map<?,?> raidPrize;
    private CoopBossLoot loot;
    private Map<?,?> cantoRoles = Map.of();
    private final java.util.Set<Long> bossVictors = new java.util.HashSet<>();

    /** The party plan is frozen at departure, including when this run is replayed after settlement. */
    public void enableCanto(Map<?,?> roles) {
        if (!raidRoute(scenario) || !cantoRoles.isEmpty() || roles.size()!=players.size()
                || players.keySet().stream().anyMatch(id -> !("story".equals(roles.get(id.toString()))
                || "support".equals(roles.get(id.toString()))))) throw new Refused("invalid_expedition");
        cantoRoles = Map.copyOf(roles);
    }

    private void storyReceipt(Player player, Map<String,Object> receipt) {
        if (cantoRoles.isEmpty()) return;
        boolean story = "story".equals(cantoRoles.get(Long.toString(player.account())));
        boolean victory = bossVictors.contains(player.account());
        boolean goal = player.state().objectiveDone();
        boolean full = player.state().ending()==Exploration.Ending.FULL_EXTRACTION;
        boolean advanced = story && victory && goal && full;
        int firstGold = advanced ? ExpeditionReward.QUEST_GOLD : 0;
        int gold = ((Number)receipt.get("gold_awarded")).intValue();
        if (full && !(victory && goal)) gold = Math.max(0,gold-100);
        receipt.put("gold_awarded",gold+firstGold);
        receipt.put("canto",Map.of("route",scenario,"story",story,"boss_defeated",victory,"stilled",victory && journey.stilled,
                "objective_done",goal,"advanced",advanced,"first_gold",firstGold));
    }


    /** Absent on pre-balance runs: their recorded HP and settlement must replay unchanged. */
    public void enableRaidRewards(Map<?,?> prize) {
        if (!raids || raidPrize != null) throw new Refused("invalid_expedition");
        raidPrize = Map.copyOf(prize);
    }

    private void distribute(Fight fight, Instant at) {
        if (loot != null && loot.open(at))
            for (var p : players.values()) if (p.ended()) loot.leave(p.account(), at);
        if (raidPrize == null || !scenario.equals(fight.snapshot.battle().encounterId())) return;
        if (loot != null || fight.snapshot.battle().outcome() != RankedBattle.Outcome.VICTORY) return;
        var eligible = new TreeMap<Long,Boolean>();
        for (var p : remaining()) {
            var livingHeroes = p.state().party().stream().filter(hero -> !hero.dead())
                    .map(hero -> hero.id()).collect(java.util.stream.Collectors.toSet());
            if (!livingHeroes.isEmpty()) eligible.put(p.account(),p.run().embarked.stream()
                    .anyMatch(hero -> livingHeroes.contains(hero.id()) && hero.role().equals(raidPrize.get("role"))));
        }
        loot = new CoopBossLoot(raidPrize,eligible,at);
    }
    private List<CoopDeployment> muster = List.of();

    public static boolean raidRoute(String scenario) {
        return java.util.Set.of(OssuaryDungeon.BOSS, MoonwatchDungeon.BOSS,
                RiptideDungeon.BOSS, TidewardenDungeon.BOSS).contains(scenario);
    }

    public void enableRaids() {
        if (!deployments || !raidRoute(scenario)) throw new Refused("invalid_expedition");
        raids = true;
    }

    public Encounter linkedEncounter(long encounter) {
        var fight = findFight(encounter);
        return fight.raid == null ? null : findFight(fight.raid.other(encounter)).describe();
    }

    private long bossReady;
    private long retreatOffer;

    public void enableLivingFights() {
        if (wellPlans == null) throw new Refused("invalid_expedition");
        living = true;
    }

    /** Only turns of live fights outside this room can be ignored when checking a stale command. */
    public List<Long> independentFights(long account) {
        if (!living) return List.of();
        String here = player(account).state().roomId();
        return fights.values().stream().filter(f -> f.window != null && !f.room.equals(here))
                .map(f -> f.id).toList();
    }

    private boolean acceptsSupport(Fight fight) {
        return fight.window != null && fight.participants.size() < 4
                && !raidRoute(fight.snapshot.battle().encounterId());
    }

    // The call is scoped to one encounter in this run. It is not a public bounty.
    private List<Map<String,String>> callsFor(Player viewer) {
        var calls = new ArrayList<Map<String,String>>();
        for (var battle : fights.values()) {
            if (battle.caller == 0 || !acceptsSupport(battle)) continue;
            var call = new TreeMap<String,String>();
            call.put("account", Long.toString(battle.caller));
            if (!viewer.run().shifting() && (viewer.run().tier.id().equals("easy")
                    || viewer.state().roomId().equals(battle.room))) call.put("room", battle.room);
            calls.add(Map.copyOf(call));
        }
        return List.copyOf(calls);
    }

    private final Map<Long, List<String>> preferred = new HashMap<>();

    public void setPreferred(Map<?, ?> pairs) {
        for (var p : players.values()) {
            if (!(pairs.get(Long.toString(p.account())) instanceof List<?> ids) || ids.size() != 2)
                throw new Refused("invalid_pair");
            preferred.put(p.account(), validatePair(p, ids.getFirst(), ids.getLast(), null));
        }
    }

    private List<String> validatePair(Player p, Object first, Object second, Fight fight) {
        if (!(first instanceof String a) || !(second instanceof String b) || a.equals(b)
                || !available(p, fight).containsAll(List.of(a, b))) throw new Refused("invalid_pair");
        return List.of(a, b);
    }

    private List<String> available(Player p, Fight fight) {
        return p.state().party().stream().filter(m -> !m.dead() && (fight == null
                || fight.snapshot.battle().fighter(p.account() + ":" + m.id()) != null
                && !fight.snapshot.battle().fighter(p.account() + ":" + m.id()).dead()))
                .map(Exploration.Member::id).toList();
    }

    private List<String> pair(Player p, Fight fight) {
        var alive = available(p, fight);
        return java.util.stream.Stream.concat(preferred.getOrDefault(p.account(), List.of()).stream(), alive.stream())
                .filter(alive::contains).distinct().limit(CoopPartyRules.JOINT_MEMBERS).toList();
    }

    private List<CoopPartyRules.Actor> jointFormation(Player lead, Player helper, Fight fight) {
        var result = new ArrayList<CoopPartyRules.Actor>();
        for (var p : List.of(lead, helper)) {
            for (String id : pair(p, p == lead ? fight : null)) {
                result.add(new CoopPartyRules.Actor(p.account() + ":" + id, p.account(), id, result.size() + 1, 1));
            }
        }
        return List.copyOf(result);
    }

    private record Support(Player player, List<CoopPartyRules.Actor> actors,
                           CoopCombatDecision engine, CoopCombatDecision.Support stock,
                           List<RankedBattle.Unit> baseline) {}

    private Support support(Fight fight, Player helper) {
        return support(fight, helper, jointFormation(fight.initiator, helper, fight));
    }

    private Support support(Fight fight, Player helper, List<CoopPartyRules.Actor> actors) {
        var parties = new TreeMap<Long, RankedSessions.PreparedParty>();
        for (var actor : actors) parties.put(actor.account(), player(actor.account()).run().party);
        var combined = CoopCombatFormation.combine(actors, parties);
        var units = new ArrayList<RankedBattle.Unit>();
        var minds = new TreeMap<String, StressMind.State>();
        for (int i = 0; i < actors.size(); i++) {
            var actor = actors.get(i);
            if (actor.account() != helper.account()) continue;
            var unit = helper.run().tune(combined.units().get(i), actor.localId(), fight.snapshot.battle().light());
            units.add(new RankedBattle.Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(),
                    unit.skills(), member(helper, actor.localId()).hp(), unit.conditions()));
            minds.put(actor.id(), helper.run().snapshot.minds().get(actor.localId()));
        }
        if (units.isEmpty()) throw new Refused("support_unavailable");
        var fields = new TreeMap<String, Integer>();
        for (String item : ForgeSupplies.COMBAT) {
            int count = ForgeSupplies.count(helper.state().pack(), item);
            if (count > 0) fields.put(item, count);
        }
        var supplies = new TreeMap<>(fields);
        supplies.put("bandage", (int) helper.state().pack().stream().filter(item ->
                item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals("bandage")).count());
        var withdraw = new java.util.TreeSet<>(fight.engine.ownership().keySet());
        actors.forEach(actor -> withdraw.remove(actor.id()));
        var order = deployments ? actors.stream().map(CoopPartyRules.Actor::id).toList() : List.<String>of();
        var stock = new CoopCombatDecision.Support(helper.account(),
                new RankedBattle.Reinforcements(units, supplies, withdraw, order), minds, fields);
        return new Support(helper, actors, fight.engine.include(fight.actors, actors, combined.minds()), stock, combined.units());
    }

    private void admit(Fight fight, CoopCombatDecision.Snapshot snapshot) {
        var join = fight.pending;
        var helper = join.player();
        var entry = CoopExplorationBridge.joinAtTrigger(fight.initiator.state(), helper.state());
        replaceExploration(helper, entry.peer());
        helper.run().battleWorn.clear();
        fight.caller = 0;
        fight.actors = join.actors();
        fight.participants = fight.actors.stream().map(CoopPartyRules.Actor::account).distinct().toList();
        fight.engine = join.engine().deployed(fight.actors);
        fight.baseline = join.baseline().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(RankedBattle.Unit::id, u -> u));
        var stock = new TreeMap<>(fight.startingStock);
        stock.put(helper.account(), snapshot.bandages().get(helper.account()));
        fight.startingStock = Map.copyOf(stock);
        var fields = new TreeMap<>(fight.startingField);
        fields.put(helper.account(), join.stock().fieldStock());
        fight.startingField = Map.copyOf(fields);
        fight.pending = null;
    }
    private final Map<Long, Integer> coveredLamps = new HashMap<>();

    public void enableSplitWell(Map<?, ?> plans) {
        if (!raidRoute(scenario) || wellPlans != null) throw new Refused("invalid_expedition");
        wellPlans = plans;
        // One starting allotment of oil for the expedition, divided once in account order.
        int index = 0;
        for (Player p : players.values()) {
            var pack = new ArrayList<>(p.state().pack());
            int bottles = (int) pack.stream().filter(HostedCoopExpedition::oil).count();
            int remove = bottles - bottles / players.size() - (index++ < bottles % players.size() ? 1 : 0);
            for (var it = pack.iterator(); it.hasNext() && remove > 0;) {
                if (oil(it.next())) { it.remove(); remove--; }
            }
            replaceExploration(p, CoopExplorationBridge.replacePack(p.state(), pack));
        }
    }

    private static boolean oil(Exploration.PackItem item) {
        return item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals(Exploration.OIL);
    }

    private WellFloor floor(Player p, Instant at) {
        var run = p.run();
        var room = run.layout.rooms().get(p.state().roomId());
        var plan = run.procedural() && ProceduralDungeon.generated(room)
                ? run.roomPlan(room, run.visibleExits(p.state(), at.toEpochMilli()).keySet())
                : (Map<?, ?>) wellPlans.get(room.template());
        return new WellFloor(plan, run.dustVeins.view(room.id(), null));
    }

    /** Cosmetic position updates never advance or invalidate the command log. */
    public boolean walkingTogether(long account, String room) {
        if (wellPlans == null || !players.containsKey(account)) return false;
        var p = player(account);
        return !p.ended() && room.equals(p.state().roomId()) && activeFight(account) == null
                && companions(p).stream().anyMatch(o -> activeFight(o.account()) == null);
    }

    private List<Player> companions(Player p) {
        return players.values().stream().filter(other -> other != p && !other.ended()
                && p.state().roomId().equals(other.state().roomId())).toList();
    }

    private List<Player> remaining() {
        return players.values().stream().filter(p -> !p.ended()).toList();
    }

    private boolean grouped(Player a, Player b) {
        return groups.get(a.account()).equals(groups.get(b.account()));
    }

    private List<Map<String, Object>> crew(Player viewer) {
        var rows = new ArrayList<Map<String, Object>>();
        for (var p : players.values()) {
            var row = new TreeMap<String, Object>();
            row.put("account", Long.toString(p.account()));
            row.put("group", groups.get(p.account()));
            row.put("self", p == viewer);
            row.put("left", p.ended());
            var battle = activeFight(p.account());
            row.put("danger", dangerEncounter(p.account()) != null);
            if (battle != null && battle.caller == p.account()) row.put("calling", true);
            row.put("voted", withdrawVotes.contains(p.account()));
            if (p == viewer || !viewer.run().shifting()) {
                row.put("alive", p.state().party().stream().filter(m -> !m.dead()).count());
                if (!p.ended() && !viewer.run().shifting() && (p == viewer || viewer.run().tier.id().equals("easy")
                        || viewer.state().roomId().equals(p.state().roomId()))) row.put("room", p.state().roomId());
            }
            rows.add(Map.copyOf(row));
        }
        return List.copyOf(rows);
    }

    private Movement lampAction(Player p, Player other, String kind) {
        if (kind.equals("toggle_lamp")) {
            Integer stored = coveredLamps.remove(p.account());
            if (stored == null) coveredLamps.put(p.account(), p.state().light());
            replaceExploration(p, CoopExplorationBridge.light(p.state(), stored == null ? 0 : stored));
        } else {
            if (other.ended() || activeFight(other.account()) != null || !other.state().roomId().equals(p.state().roomId()))
                throw new Refused("partner_not_in_room");
            var from = new ArrayList<>(p.state().pack());
            var to = new ArrayList<>(other.state().pack());
            if (to.size() >= Exploration.MAX_PACK_SLOTS) throw new Refused("pack_full");
            var bottle = from.stream().filter(HostedCoopExpedition::oil).findFirst()
                    .orElseThrow(() -> new Refused("missing_supply"));
            from.remove(bottle);
            to.add(bottle);
            replaceExploration(p, CoopExplorationBridge.replacePack(p.state(), from));
            replaceExploration(other, CoopExplorationBridge.replacePack(other.state(), to));
        }
        return new Movement(List.of(ExpeditionSessions.packChanged(p.state())), null);
    }

    private void addWellView(Player p, Map<String, Object> shown, Instant at) {
        if (!(shown.get("expedition") instanceof Map<?, ?> original)) return;
        var data = new HashMap<String, Object>();
        original.forEach((k,v) -> data.put((String) k, v));
        Player other = peer(p.account());
        boolean together = !other.ended() && activeFight(other.account()) == null && other.state().roomId().equals(p.state().roomId());
        var info = new HashMap<String, Object>();
        if (loot != null) info.put("loot", loot.view(p.account(),at));
        if (players.size() > 2) info.put("crew", crew(p));
        info.put("lit", !coveredLamps.containsKey(p.account()));
        info.put("fuel", coveredLamps.getOrDefault(p.account(), p.state().light()));
        info.put("bottles", p.state().pack().stream().filter(HostedCoopExpedition::oil).count());
        info.put("together", together);
        info.put("peer_status", other.ended() ? "away" : activeFight(other.account()) != null ? "battle" : together ? "here" : "apart");
        if (!p.run().shifting() && !other.ended() && (together || p.run().tier.id().equals("easy"))) info.put("peer_room", other.state().roomId());
        if (together) info.put("peer_light", other.state().light());
        info.put("peer_dust", other.run().carriedDust);
        info.put("party_dust", remaining().stream().mapToInt(member -> member.run().carriedDust).sum());
        info.put("can_give", together && other.state().pack().size() < Exploration.MAX_PACK_SLOTS && p.state().pack().stream().anyMatch(HostedCoopExpedition::oil));
        if (living) {
            var options = new ArrayList<String>();
            Fight fight = activeFight(other.account());
            showFormation(p, info);
            if (deployments) info.put("calls", callsFor(p));
            if (p.roster().members().size() == 4) {
                info.put("preferred", pair(p, null));
                info.put("available", available(p, null));
            }
            if (fight != null && fight.room.equals(p.state().roomId())) {
                boolean waiting = reserved(fight, p);
                if (waiting) options.add("cancel_support");
                else if (fight.pending == null && fight.requester == null && !plans.containsKey(fight.room)
                        && (deployments ? acceptsSupport(fight) : fight.participants.size() == 1) && !bossRoom(p))
                    options.add("support");
                data.put("actions", ((List<?>) data.get("actions")).stream().filter(action -> !waiting
                        && ("move".equals(action) || "desperate_retreat".equals(action))).toList());
            } else if (raids && bossRoom(p)) {
                boolean gathered = gathered(p);
                info.put("boss", gathered ? "prepare" : "gather");
                if (gathered && muster.isEmpty()) options.add("boss_ready");
                data.put("actions", ((List<?>) data.get("actions")).stream()
                        .filter(action -> !action.equals("approach") && !action.equals("avoid")).toList());
            } else if (bossRoom(p)) {
                int count = remaining().size();
                boolean gathered = count == 1 || count == 2 && together && grouped(p, other);
                boolean confirm = gathered && bossReady == (count == 1 ? p.account() : other.account());
                info.put("boss", count > 2 ? "raid" : !gathered ? "gather" : confirm ? "confirm" : bossReady == 0 ? "ready" : "waiting");
                if (gathered) options.add(bossReady == 0 ? "boss_ready" : "cancel_boss");
                data.put("actions", ((List<?>) data.get("actions")).stream().filter(action -> !"avoid".equals(action)
                        && (!"approach".equals(action) || confirm)).toList());
            }
            if (canVote()) {
                if (retreatOffer == 0) options.add("withdraw_offer");
                else {
                    if (!withdrawVotes.contains(p.account())) options.add("withdraw_accept");
                    options.add("withdraw_decline");
                }
            }
            info.put("options", options);
        }
        data.put("well", Map.copyOf(info));
        if (coveredLamps.containsKey(p.account()) && data.get("actions") instanceof List<?> actions)
            data.put("actions", actions.stream().filter(action -> !"use_oil".equals(action)).toList());
        if (data.containsKey("dust_veins")) data.put("dust_veins", floor(p, at).locate(p.run().dustVeins.view(p.state().roomId(), null)));
        shown.put("expedition", Map.copyOf(data));
    }


    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed, Object modifier)
            throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, false, null);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, 4);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, layoutVersion, 0);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, layoutVersion, embarkedAt, null);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt,
                                Integer variant) throws IOException {
        this(id, first, second, scenario, difficulty, seed, modifier, recovery, dustDrop, layoutVersion, embarkedAt,
                variant, false);
    }

    public HostedCoopExpedition(String id, Company first, Company second, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt,
                                Integer variant, boolean forgeEnabled) throws IOException {
        this(id, List.of(first, second), scenario, difficulty, seed, modifier, recovery, dustDrop,
                layoutVersion, embarkedAt, variant, forgeEnabled);
    }

    public HostedCoopExpedition(String id, List<Company> companies, String scenario, String difficulty, int seed,
                                Object modifier, boolean recovery, Boolean dustDrop, int layoutVersion, long embarkedAt,
                                Integer variant, boolean forgeEnabled) throws IOException {
        if (companies.size() < 2 || companies.size() > MAX_ACCOUNTS
                || companies.stream().map(Company::account).distinct().count() != companies.size()
                || companies.size() > 2 && companies.stream().anyMatch(c -> c.roster().size() != 4))
            throw new Refused("invalid_party");
        try {
            session = id;
            this.scenario = scenario;
            this.recovery = recovery;
            WorldModifier pinned = modifier == null ? companies.getFirst().authority().cooperativeSessions().cooperativeModifier() : WorldModifier.parse(modifier);
            boolean sharedPriestessRules = companies.stream().anyMatch(Company::hasPriestess);
            var members = new TreeMap<Long, Player>();
            for (var company : companies) {
                var p = prepare(id, company, scenario, difficulty, seed, pinned, layoutVersion, variant, forgeEnabled, sharedPriestessRules);
                p.run().embarkedAt = embarkedAt;
                p.run().hostedEconomy = dustDrop != null;
                p.run().rewardScenario = scenario;
                if (!members.isEmpty()) {
                    var first = members.firstEntry().getValue();
                    CoopPartyRules.validateBoth(first.roster(), p.roster());
                    if (!first.state().rulesHash().equals(p.state().rulesHash())) throw new Refused("mismatched_content");
                    p.run().dustVeins = first.run().dustVeins;
                }
                members.put(p.account(), p);
            }
            players = java.util.Collections.unmodifiableMap(members);
            int cut = CoopDeployment.firstGroupSize(players.size());
            int index = 0;
            for (long account : players.keySet()) groups.put(account, index++ < cut ? 1 : 2);
        } catch (LocalSettlement.Refused invalid) {
            throw new Refused(invalid.reason);
        }
    }

    private static Player prepare(String id, Company company, String scenario, String difficulty, int seed,
                                  WorldModifier modifier, int layoutVersion, Integer variant, boolean forgeEnabled,
                                  boolean sharedPriestessRules)
            throws IOException, LocalSettlement.Refused {
        var sessions = company.authority().cooperativeSessions();
        var canto = company.authority().cooperativeCanto();
        if (canto != null && (layoutVersion >= DungeonRotation.VERSION || layoutVersion >= 7 && OssuaryDungeon.BOSS.equals(scenario))) {
            canto = new CantoExpeditions(canto.ranked(), null, layoutVersion);
        }
        var run = sessions.prepareCoop(id, company.roster(), scenario, difficulty, seed, modifier, canto, variant, forgeEnabled, sharedPriestessRules);
        var roster = new CoopPartyRules.Company(company.account(), run.party.units().stream()
                .map(unit -> new CoopPartyRules.Member(unit.id(), unit.size())).toList());
        return new Player(roster, sessions, run);
    }

    /** Pin the account pair's starting turns before applying any exploration events. */
    public void enableForge(Map<?, ?> reservedSupplies) {
        for (Player player : players.values()) {
            player.sessions().enableForge(player.run());
            if (reservedSupplies.get(Long.toString(player.account())) instanceof List<?> supplies) {
                var packed = player.sessions().coopSupplies(player.run(), supplies);
                replaceExploration(player, CoopExplorationBridge.replacePack(player.state(), packed));
            }
        }
    }

    public void enableMining(Map<?, ?> oddRecipients) {
        for (var entry : oddRecipients.entrySet()) {
            if (!(entry.getKey() instanceof String mineral) || !(entry.getValue() instanceof Number recipient)
                    || !players.containsKey(recipient.longValue())) {
                throw new IllegalArgumentException("Invalid pinned mineral split");
            }
            mineralOddRecipients.put(mineral, recipient.longValue());
        }
        for (Player player : players.values()) {
            player.run().minerals = player.sessions().mineralCatalogue();
            player.run().mineralOwner = player.account();
            player.run().mineralClaims = mineralClaims;
        }
    }

    public Map<String, Object> pinnedModifier() {
        return players.values().iterator().next().run().modifier.snapshot();
    }

    public String sessionId() { return session; }

    public long partner(long account) { return peer(account).account(); }

    public Long dangerEncounter(long account) {
        Fight fight = activeFight(account);
        return fight != null && fight.actors.stream().anyMatch(actor -> actor.account() == account
                && fight.snapshot.battle().fighter(actor.id()).lastBreath()) ? fight.id : null;
    }

    public boolean earlyExtractionAvailable(long account) {
        Player actor = player(account);
        return !actor.ended() && activeFight(account) == null && !actor.state().objectiveDone()
                && actor.run().engine.availableActions(actor.state()).contains("extract");
    }

    public Completion completion(long account) {
        Player player = player(account);
        if (!player.ended()) return null;
        var receipt = new HashMap<>(player.run().snapshot.settlement());
        storyReceipt(player,receipt);
        if (loot != null && player.state().ending().securesLoot()) loot.award(session,account,receipt);
        var cargo = claimedGear(account);
        FallenGear.removeCargoFromOrdinaryLoot(receipt, cargo.stream().map(FallenGear.Transfer::packId)
                .collect(java.util.stream.Collectors.toSet()));
        var recorded = Map.copyOf(receipt);
        var deferred = recovery ? FallenGear.deferredIds(player.run().snapshot) : java.util.Set.<String>of();
        var visibleReceipt = FallenGear.deferredReceipt(recorded, deferred);
        if (!cargo.isEmpty()) {
            var additions = cargo.stream().filter(transfer -> keepsClaim(account, transfer))
                    .map(transfer -> Map.of("id", transfer.packId(), "template_id", transfer.item().template())).toList();
            var published = new HashMap<>(visibleReceipt);
            var recovered = new ArrayList<Object>((List<?>) visibleReceipt.get("recovered_gear"));
            recovered.addAll(additions);
            published.put("recovered_gear", List.copyOf(recovered));
            visibleReceipt = Map.copyOf(published);
        }
        return new Completion(visibleReceipt, ExpeditionSessions.cooperativeEffect(session, player.run(), recorded, deferred));
    }

    /** Derives the banked claims from recorded mine actions and this account's actual returned pack. */
    public List<MineralSource> mineralSources(long account, Map<?, ?> receipt) {
        var remaining = new HashMap<String, Integer>();
        for (var entry : (List<?>) receipt.get("returned_pack")) {
            if (entry instanceof Map<?, ?> item && "mineral".equals(item.get("kind"))) {
                remaining.merge((String) item.get("id"), ((Number) item.get("quantity")).intValue(), Math::addExact);
            }
        }
        var returned = new ArrayList<MineralSource>();
        // Field use consumes the oldest indistinguishable units first.
        for (var part : mined.getOrDefault(account, List.of()).reversed()) {
            int left = remaining.getOrDefault(part.item(), 0);
            if (left == 0) continue;
            int count = Math.min(left, part.quantity());
            returned.add(new MineralSource(part.item(), part.deposit(), count));
            remaining.put(part.item(), left - count);
        }
        return List.copyOf(returned.reversed());
    }

    public FallenGear.Origin recoveryOrigin(long account) {
        Player owner = player(account);
        if (!recovery || !owner.ended()) return null;
        var items = FallenGear.unclaimed(owner.run().snapshot);
        return items.isEmpty() ? null : FallenGear.origin(owner.run(), scenario, items);
    }

    public List<FallenGear.Transfer> claimedGear(long account) {
        return transfers.values().stream().filter(row -> row.recipient() == account).toList();
    }

    public boolean keepsClaim(long account, FallenGear.Transfer transfer) {
        Player owner = player(account);
        if (!owner.ended() || owner.state().ending() == Exploration.Ending.PARTY_WIPE) return false;
        var receipt = owner.run().snapshot.settlement();
        return ((List<?>) receipt.get("secured_loot")).contains(transfer.packId())
                || ((List<?>) receipt.get("forfeited_loot")).contains(transfer.packId());
    }

    private static Movement acknowledged() { return new Movement(List.of(), null); }

    private boolean bossRoom(Player p) {
        return (raids ? scenario : OssuaryDungeon.BOSS).equals(p.run().engine.encounterId(p.state()));
    }

    private boolean mayWithdraw(Player p) {
        return !p.ended() && activeFight(p.account()) == null
                && p.run().engine.availableActions(p.state()).contains("desperate_retreat");
    }

    private boolean canVote() {
        var active = remaining();
        return active.size() > 1 && active.stream().allMatch(this::mayWithdraw);
    }

    private void resetVotes() {
        retreatOffer = 0;
        withdrawVotes.clear();
        bossReady = 0;
    }

    private static boolean reserved(Fight f, Player p) {
        return f.requester == p || f.pending != null && f.pending.player() == p;
    }

    private Movement coordinate(Player p, Player other, String kind, Instant at, Map<?, ?> command) {
        Fight fight = activeFight(other.account());
        if (kind.equals("change_group") && players.size() > 2) {
            if (fight != null && reserved(fight, p)) throw new Refused("support_pending");
            if (!(command.get("group") instanceof String value) || !value.matches("[1-8]")) throw new Refused("invalid_group");
            int group = Integer.parseInt(value);
            if (remaining().stream().filter(member -> member != p && groups.get(member.account()) == group).count() >= 4)
                throw new Refused("group_full");
            groups.put(p.account(), group);
            resetVotes();
            return acknowledged();
        }
        if (kind.equals("select_pair") && p.roster().members().size() == 4
                && (fight == null || fight.pending == null && fight.requester == null)) {
            preferred.put(p.account(), validatePair(p, command.get("first"), command.get("second"), null));
            return acknowledged();
        }
        if (fight != null && fight.room.equals(p.state().roomId())) {
            if (kind.equals("cancel_support") && reserved(fight, p)) {
                fight.requester = null;
                fight.pending = null;
                return acknowledged();
            }
            if (reserved(fight, p) || kind.equals("support") && (fight.pending != null || fight.requester != null)) throw new Refused("support_pending");
            if (kind.equals("support") && !bossRoom(p) && fight.participants.size() == 1) {
                if (available(other, fight).size() > 2) fight.requester = p;
                else fight.pending = support(fight, p);
                return acknowledged();
            }
            if (!kind.equals("move") && !kind.equals("desperate_retreat") && !kind.equals("toggle_lamp"))
                throw new Refused("encounter_already_started");
        }
        boolean together = fight == null && !other.ended() && p.state().roomId().equals(other.state().roomId());
        if (bossRoom(p)) {
            int count = remaining().size();
            together = count == 1 || count == 2 && together && grouped(p, other);
            if (kind.equals("boss_ready") && together && bossReady == 0) {
                bossReady = p.account();
                return acknowledged();
            }
            if (kind.equals("cancel_boss") && bossReady != 0) {
                bossReady = 0;
                return acknowledged();
            }
            if (kind.equals("approach") && (!together || bossReady != (count == 1 ? p.account() : other.account())))
                throw new Refused("boss_confirmation_required");
            if (kind.equals("avoid")) throw new Refused("boss_confirmation_required");
        }
        if (kind.equals("withdraw_offer") && retreatOffer == 0 && canVote()) {
            withdrawVotes.add(p.account());
            retreatOffer = p.account();
            return acknowledged();
        }
        if (kind.equals("withdraw_decline") && retreatOffer != 0) {
            resetVotes();
            return acknowledged();
        }
        if (kind.equals("withdraw_accept") && retreatOffer != 0 && canVote() && withdrawVotes.add(p.account())) {
            var voters = remaining();
            if (withdrawVotes.size() < voters.size()) return acknowledged();
            var action = Map.of("type", "desperate_retreat");
            var results = new TreeMap<Long, ExpeditionSessions.Transition>();
            for (var voter : voters)
                results.put(voter.account(), advance(voter, "desperate_retreat", action, null, at));
            for (var voter : voters) voter.run().snapshot = results.get(voter.account()).snapshot();
            resetVotes();
            return new Movement(results.get(p.account()).events(), null);
        }
        if (java.util.Set.of("withdraw_offer", "withdraw_accept", "withdraw_decline", "boss_ready", "cancel_boss",
                "support", "cancel_support").contains(kind)) throw new Refused("coordination_unavailable");
        return null;
    }

    private void offerChoices(CoopDeployment plan) {
        for (long owner : plan.participants) {
            var alive = available(player(owner), activeFight(owner));
            var ordered = java.util.stream.Stream.concat(preferred.getOrDefault(owner, List.of()).stream(),
                    alive.stream()).filter(alive::contains).distinct().toList();
            plan.offer(owner, plan.participants.size() == 1 ? alive : ordered);
        }
    }

    private void showFormation(Player p, Map<String,Object> panel) {
        var plan = muster.isEmpty() ? plans.get(p.state().roomId()) : front(p.account());
        if (plan == null || !plan.participants.contains(p.account())) return;
        var rosters = new TreeMap<Long,List<String>>();
        for (long owner : plan.participants) {
            var fight = activeFight(owner);
            rosters.put(owner, available(player(owner), null).stream().filter(local -> {
                if (fight == null) return true;
                String id = owner + ":" + local;
                var deployed = fight.snapshot.battle().fighter(id);
                var fighter = deployed == null ? fight.withdrawn.get(id) : deployed;
                return fighter == null || !fighter.dead();
            }).toList());
        }
        var preview = new HashMap<>(plan.view(p.account(), rosters));
        if (!muster.isEmpty()) {
            preview.put("front", muster.getFirst() == plan ? "A" : "B");
            preview.put("sides", muster.size());
            preview.put("other_ready", muster.stream().allMatch(other -> other == plan || other.confirmed()));
        }
        panel.put("formation", Map.copyOf(preview));
    }

    private boolean gathered(Player lead) {
        return remaining().stream().allMatch(p -> p.state().roomId().equals(lead.state().roomId())
                && activeFight(p.account()) == null && bossRoom(p));
    }

    private CoopDeployment front(long owner) {
        return muster.stream().filter(line -> line.participants.contains(owner)).findFirst().orElse(null);
    }

    private Movement prepareRaid(Player p, String kind, Map<?,?> command, Instant at) {
        long owner = p.account();
        if (muster.isEmpty()) {
            if (!kind.equals("boss_ready") || !gathered(p)) throw new Refused("boss_confirmation_required");
            var ids = remaining().stream().map(Player::account)
                    .sorted(java.util.Comparator.comparingInt(groups::get)).toList();
            int cut = CoopDeployment.firstGroupSize(ids.size());
            var first = new CoopDeployment(ids.subList(0, cut), Map.of(), 0);
            muster = cut == ids.size() ? List.of(first)
                    : List.of(first, new CoopDeployment(ids.subList(cut, ids.size()), Map.of(), 0));
            muster.forEach(this::offerChoices);
            resetVotes();
            return acknowledged();
        }
        var plan = front(owner);
        if (plan == null) throw new Refused("invalid_formation");
        switch (kind) {
            case "formation_cancel" -> muster = List.of();
            case "formation_extra", "formation_pick" -> {
                if (kind.equals("formation_extra")) plan.propose(String.valueOf(command.get("account")));
                else plan.pick(owner, String.valueOf(command.get("first")), String.valueOf(command.get("second")));
                muster.forEach(CoopDeployment::resetConsent);
            }
            case "formation_ready" -> {
                plan.confirm(owner);
                if (muster.stream().allMatch(CoopDeployment::confirmed)) return openRaid(p, at);
            }
            default -> throw new Refused("formation_pending");
        }
        return acknowledged();
    }

    private Movement openRaid(Player viewer, Instant at) {
        if (!gathered(viewer)) throw new Refused("boss_confirmation_required");
        var opened = new ArrayList<Fight>();
        var events = new ArrayList<Map<String,Object>>();
        for (var line : muster) {
            var lead = player(line.initiator);
            var actors = line.actors();
            var approach = Map.of("type", "approach", "initiative", "party", "member_id", actors.getFirst().localId());
            var accepted = advance(lead, "approach", approach, null, at);
            lead.run().snapshot = accepted.snapshot();
            for (long owner : line.participants) {
                if (owner == lead.account()) continue;
                var ally = player(owner);
                var entry = CoopExplorationBridge.joinAtTrigger(lead.state(), ally.state());
                replaceExploration(lead, entry.initiator());
                replaceExploration(ally, entry.peer());
            }
            var localEvents = new ArrayList<>(accepted.events());
            opened.add(openFight(lead, actors, at, localEvents));
            if (line.participants.contains(viewer.account())) events.addAll(localEvents);
        }
        muster = List.of();
        var first = opened.getFirst();
        if (opened.size() == 2) {
            var second = opened.getLast();
            first.raid = second.raid = new CoopBossRaid(first.id, second.id, first.battle, first.snapshot.battle());
        }
        return new Movement(List.copyOf(events), first.describe());
    }

    public Instant bossAt() { return journey.bossAt; }

    String simulationStep(long account, String target) { return ExpeditionSessions.simulationStep(player(account).run(), target); }

    List<String> simulationTargets() {
        var layout = players.values().iterator().next().run().layout;
        return List.of(layout.objective(), layout.extraction());
    }

    /** For tests: players never see a foe's speed. */
    List<Integer> foeSpeeds(long encounter) {
        return findFight(encounter).snapshot.battle().living(RankedBattle.Side.ENEMY).stream().map(foe -> foe.stats().speed()).toList();
    }

    /** The region's state for the next decision, which the caller records with it. Explore commands carry their own. */
    public void outbreak(boolean active) {
        for (var p : players.values()) p.run().outbreak = active;
    }

    /** {@code outbreak}: the region's state when the command was accepted. It is part of the recorded event. */
    public Movement explore(long account, Map<?, ?> command, Instant at, boolean outbreak) {
        var visited = new java.util.TreeSet<String>();
        for (var p : players.values()) visited.addAll(p.state().visited());
        outbreak(outbreak);
        for (var p : players.values()) p.run().partyVisited = visited;
        return explore(account, command, at);
    }

    public Movement explore(long account, Map<?, ?> command, Instant at) {
        var movement = dispatch(account, command, at);
        if (loot != null && loot.open(at)) {
            for (var p : players.values()) if (p.ended()) loot.leave(p.account(), at);
        }
        return movement;
    }

    private Movement dispatch(long account, Map<?, ?> command, Instant at) {
        if (!deployments) return perform(account, command, at, null);
        var p = player(account);
        if (p.ended() || !(command.get("type") instanceof String kind)) throw new Refused("exploration_unavailable");
        String room = p.state().roomId();
        var plan = plans.get(room);
        var active = activeFight(account);
        if (kind.equals("loot_vote")) {
            if (loot == null || active != null) throw new Refused("loot_unavailable");
            loot.vote(account,command.get("choice"),at);
            return acknowledged();
        }
        if (loot != null && loot.open(at) && kind.equals("extract")) throw new Refused("loot_pending");
        if (raids && active == null && (!muster.isEmpty() || bossRoom(p)
                && (kind.equals("boss_ready") || kind.equals("approach") || kind.equals("avoid"))))
            return prepareRaid(p, kind, command, at);
        if (kind.equals("call_support") || kind.equals("recall_support")) {
            if (active == null || !acceptsSupport(active)) throw new Refused("support_unavailable");
            boolean request = kind.equals("call_support");
            if (request ? active.caller != 0 || active.pending != null : active.caller != account)
                throw new Refused("invalid_support_call");
            active.caller = request ? account : 0;
            return acknowledged();
        }
        if (kind.equals("formation_cancel") && active != null && active.pending != null) {
            active.pending = null;
            return acknowledged();
        }
        if (kind.startsWith("formation_")) {
            if (plan == null || !plan.participants.contains(account)) throw new Refused("invalid_formation");
            switch (kind) {
                case "formation_cancel" -> plans.remove(room);
                case "formation_leave" -> {
                    plan.standDown(account);
                    offerChoices(plan);
                }
                case "formation_extra" -> plan.propose(String.valueOf(command.get("account")));
                case "formation_pick" -> plan.pick(account, String.valueOf(command.get("first")), String.valueOf(command.get("second")));
                case "formation_ready" -> {
                    if (plan.confirm(account)) {
                        plans.remove(room);
                        if (plan.battle == 0) return perform(plan.initiator, plan.approach, at, plan.actors());
                        var fight = findFight(plan.battle);
                        fight.pending = support(fight, player(plan.helper), plan.actors());
                    }
                }
                default -> throw new Refused("invalid_command");
            }
            return acknowledged();
        }
        if (plan != null && (plan.participants.contains(account) && active == null
                || kind.equals("support") || kind.equals("approach"))) throw new Refused("formation_pending");
        if (active == null && !bossRoom(p) && (kind.equals("approach") || kind.equals("support"))) {
            var owners = new ArrayList<Long>();
            var battle = activeFight(partner(account));
            if (kind.equals("support")) {
                if (battle == null || !room.equals(battle.room) || !acceptsSupport(battle)
                        || battle.pending != null) throw new Refused("support_unavailable");
                owners.addAll(battle.participants);
                owners.add(account);
                plan = new CoopDeployment(owners, command, battle.id);
            } else {
                if (battle != null && room.equals(battle.room)) throw new Refused("encounter_already_started");
                owners.add(account);
                companions(p).stream().filter(o -> grouped(p, o)).map(Player::account).sorted().forEach(owners::add);
                if (owners.size() == 1) return perform(account, command, at, null);
                var state = p.run().withReinforcements(p.state(), at.toEpochMilli());
                if (!p.run().engine.availableActions(state).contains("approach")
                        || command.containsKey("initiative") && !List.of("party", "enemy").contains(command.get("initiative"))
                        || !available(p, null).contains(command.get("member_id"))) throw new Refused("invalid_command");
                plan = new CoopDeployment(owners, command, 0);
            }
            offerChoices(plan);
            plans.put(room, plan);
            resetVotes();
            return acknowledged();
        }
        return perform(account, command, at, null);
    }

    private Movement perform(long account, Map<?, ?> command, Instant at, List<CoopPartyRules.Actor> confirmed) {
        Player acting = player(account);
        if (!(command.get("type") instanceof String kind)) throw new Refused("invalid_command");
        Fight active = activeFight(account);
        if (living && active != null && active.requester != null && kind.equals("accept_support")) {
            var alive = available(acting, active);
            if (alive.size() == 1) {
                if (!alive.getFirst().equals(command.get("first")) || !alive.getFirst().equals(command.get("second")))
                    throw new Refused("invalid_pair");
            } else preferred.put(account, validatePair(acting, command.get("first"), command.get("second"), active));
            active.pending = support(active, active.requester);
            active.requester = null;
            return acknowledged();
        }
        if (living && active != null && active.participants.size() > 1
                && active.window.ownerAccount() != account && kind.equals("allow_retreat")) {
            if (!active.retreatApprovals.add(account)) active.retreatApprovals.remove(account);
            return acknowledged();
        }
        if (acting.ended() || active != null) throw new Refused("exploration_unavailable");
        Player other = peer(account);
        if (living) {
            Movement coordinated = coordinate(acting, other, kind, at, command);
            if (coordinated != null) return coordinated;
        }
        var before = acting.state();
        boolean dust = kind.equals("mine") && DustVeins.isVein(command.get("deposit_id"));
        if (wellPlans != null) {
            if (kind.equals("toggle_lamp") || kind.equals("give_oil")) return lampAction(acting, other, kind);
            if (dust && !floor(acting, at).inReach(command)) throw new Refused("out_of_reach");
            if (kind.equals("use_oil") && coveredLamps.containsKey(account)) throw new Refused("lamp_covered");
        }
        if (kind.equals("mine") && !DustVeins.isVein(command.get("deposit_id"))) {
            return mine(acting, other, command.get("deposit_id"), at);
        }
        if (kind.equals("loot_corpse")) return lootCorpse(acting, other, command);
        if (kind.equals("recover_gear") && command.get("item_id") instanceof String item
                && transfers.containsKey(FallenGear.inventoryId(account, item))) throw new Refused("fallen_gear_unavailable");
        String feature = acting.run().engine.visibleFeature(before);
        boolean sharedLoot = kind.equals("interact") && (feature.equals("curio") || feature.equals("treasure"));
        boolean canReceive = sharedLoot && !other.ended() && other.state().pendingEncounter() == null
                && other.state().roomId().equals(before.roomId()) && other.state().pack().size() < Exploration.MAX_PACK_SLOTS;
        var overflow = new ArrayList<Exploration.PackItem>(1);
        var accepted = advance(acting, kind, command, canReceive ? overflow::add : null, at);
        var shared = sharedOssuaryStep(acting, other, kind, command, accepted.snapshot(), at);
        var destination = accepted.snapshot().exploration();
        if (destination.pendingEncounter() != null && fights.values().stream().anyMatch(fight ->
                fight.window != null && fight.room.equals(destination.roomId()))) {
            throw new Refused("encounter_already_started");
        }
        if (living && (destination.pendingEncounter() != null || destination.ending() != null || kind.equals("move")))
            resetVotes();
        if (kind.equals("move")) {
            acting.run().entered(destination, at.toEpochMilli());
            if (wellPlans != null) players.values().stream()
                    .filter(o -> o != acting && !o.ended() && destination.roomId().equals(o.state().roomId()))
                    .findFirst().ifPresent(o -> acting.run().matchRoomGeometry(o.run()));
            if (shared != null) other.run().entered(shared.exploration(), at.toEpochMilli());
        }
        acting.run().snapshot = accepted.snapshot();
        acting.run().acceptDust(accepted.dustHit());
        if (dust) coveredLamps.computeIfPresent(account, (owner, fuel) -> Math.max(0, fuel - 2));
        if (shared != null) other.run().snapshot = shared;
        if (sharedLoot && destination.resolved().contains(destination.roomId())) {
            for (var observer : players.values()) {
                if (observer != acting && !observer.ended()) replaceExploration(observer,
                        CoopExplorationBridge.observeResolution(observer.state(), destination, observer == other ? overflow : List.of()));
            }
        }
        if (acting.state().pendingEncounter() == null) return new Movement(accepted.events(), null);

        var frozen = CoopPartyRules.engage(acting.roster(), position(before), other.roster(), position(other.state()));
        plans.remove(acting.state().roomId());
        boolean joint = (!deployments || bossRoom(acting)) && frozen.stream().anyMatch(actor -> actor.account() == other.account())
                && grouped(acting, other) && companions(acting).stream().filter(o -> grouped(acting, o)).count() == 1;
        if (!joint && (deployments || players.size() > 2))
            frozen = CoopPartyRules.engage(acting.roster(), position(before), other.roster(), new CoopPartyRules.Position(null, true));
        frozen = joint ? jointFormation(acting, other, null) : currentActors(frozen);
        if (confirmed != null) frozen = confirmed;
        for (long owner : frozen.stream().map(CoopPartyRules.Actor::account).distinct().toList()) {
            if (owner == account) continue;
            var ally = player(owner);
            var entry = CoopExplorationBridge.joinAtTrigger(acting.state(),
                    ally.run().withReinforcements(ally.state(), at.toEpochMilli()));
            replaceExploration(acting, entry.initiator());
            replaceExploration(ally, entry.peer());
        }
        var events = new ArrayList<>(accepted.events());
        Fight fight = openFight(acting, frozen, at, events);
        return new Movement(List.copyOf(events), fight.describe());
    }

    private Movement mine(Player actor, Player other, Object id, Instant at) {
        var state = actor.run().withReinforcements(actor.state(), at.toEpochMilli());
        if (state.pendingEncounter() != null || actor.run().engine.encounterId(state) != null) throw new Refused("invalid_command");
        var deposit = actor.run().deposits(state).stream().filter(node -> node.id().equals(id)).findFirst().orElse(null);
        if (deposit == null) throw new Refused("invalid_command");

        var capacity = new HashMap<Long, Integer>();
        capacity.put(actor.account(), Exploration.mineralCapacity(actor.state().pack(), deposit.mineral()));
        if (!other.ended() && other.state().roomId().equals(state.roomId())) {
            capacity.put(other.account(), Exploration.mineralCapacity(other.state().pack(), deposit.mineral()));
        }
        var harvest = MineralDeposits.collect(deposit, mineralClaims.get(deposit.id()), actor.account(), capacity,
                mineralOddRecipients.get(deposit.mineral()));
        if (harvest == null) throw new Refused(capacity.get(actor.account()) == 0 ? "pack_full" : "invalid_command");
        harvest.collected().forEach((account, units) -> {
            Player owner = player(account);
            replaceExploration(owner, Exploration.carryMinerals(owner.state(), deposit.mineral(), units));
            if (units > 0) mined.computeIfAbsent(account, ignored -> new ArrayList<>())
                    .add(new MineralSource(deposit.mineral(), deposit.id(), units));
        });
        mineralClaims.put(deposit.id(), harvest.claim());
        Map<String, Long> next = Map.of();
        if (harvest.nextOddRecipient() != null) {
            mineralOddRecipients.put(deposit.mineral(), harvest.nextOddRecipient());
            next = Map.of(deposit.mineral(), harvest.nextOddRecipient());
        }
        return new Movement(List.of(ExpeditionSessions.packChanged(actor.state())), null, null, next);
    }

    private static ExpeditionSessions.Transition advance(Player player, String kind, Map<?, ?> command,
            java.util.function.Consumer<Exploration.PackItem> overflow, Instant at) {
        var step = player.sessions().advanceCoopExploration(player.run(), kind, command, overflow, at.toEpochMilli());
        if (step instanceof ExpeditionSessions.Rejected rejected) {
            throw new Refused(Objects.requireNonNullElse(rejected.reason(), "invalid_command"));
        }
        return (ExpeditionSessions.Transition) step;
    }

    private static ExpeditionSessions.Snapshot sharedOssuaryStep(Player acting, Player other, String kind, Map<?, ?> command,
                                                                  ExpeditionSessions.Snapshot accepted, Instant at) {
        var before = acting.run().snapshot;
        if (before.ossuary() == null || other.ended()) return null;
        var peer = other.run().snapshot;
        if (!before.ossuary().equals(accepted.ossuary())) {
            return new ExpeditionSessions.Snapshot(peer.exploration(), peer.fight(), peer.minds(), peer.revealedThrough(),
                    peer.consequences(), peer.settlement(), accepted.ossuary());
        }
        boolean pickedUp = !before.exploration().objectiveDone() && accepted.exploration().objectiveDone();
        String room = before.exploration().roomId();
        boolean extractsTogether = kind.equals("extract") && (room.equals(acting.run().layout.extraction())
                || acting.run().sharedCamp(room));
        if (!kind.equals("move") && !pickedUp && !extractsTogether) return null;
        if (!acting.state().roomId().equals(other.state().roomId())) throw new Refused("partner_not_in_room");
        var peerCommand = command;
        if (pickedUp) {
            var member = other.state().party().stream().filter(value -> !value.dead()).findFirst().orElseThrow();
            peerCommand = Map.of("type", "interact", "member_id", member.id());
        }
        return advance(other, kind, peerCommand, null, at).snapshot();
    }

    private Movement lootCorpse(Player acting, Player owner, Map<?, ?> command) {
        if (!recovery || !(command.get("item_id") instanceof String id) || !roomOpen(acting.state().roomId())) {
            throw new Refused("fallen_gear_unavailable");
        }
        var item = peerCorpse(acting, owner).stream().filter(candidate -> candidate.id().equals(id)).findFirst()
                .orElseThrow(() -> new Refused("fallen_gear_unavailable"));
        var transfer = new FallenGear.Transfer(owner.account(), acting.account(), item,
                FallenGear.origin(owner.run(), scenario, List.of(item)));
        replaceExploration(acting, CoopExplorationBridge.carry(acting.state(), transfer.packId()));
        transfers.put(transfer.packId(), transfer);
        return new Movement(List.of(Map.of("type", "pack_changed", "used_slots", acting.state().pack().size(),
                "capacity", Exploration.MAX_PACK_SLOTS)), null, transfer);
    }

    private boolean roomOpen(String room) {
        return fights.values().stream().noneMatch(fight -> fight.room.equals(room) && fight.window != null);
    }

    private List<FallenGear.Item> peerCorpse(Player acting, Player owner) {
        if (!recovery || !roomOpen(acting.state().roomId()) || acting.ended()) return List.of();
        return ExpeditionConsequences.fallenInRoom(owner.run().snapshot.consequences(), acting.state().roomId()).stream()
                .filter(row -> !row.gear().id().contains(":forge:")
                        && !transfers.containsKey(FallenGear.inventoryId(owner.account(), row.gear().id())))
                .map(row -> {
                    var wear = owner.run().wear.get(FallenGear.inventoryId(owner.account(), row.gear().id()));
                    if (wear != null && row.gear().kind() == ExpeditionConsequences.GearKind.TRINKET) wear = wear.lose(1);
                    return new FallenGear.Item(row.gear().id(), row.gear().templateId(), row.gear().kind(), row.memberId(), row.roomId(), wear);
                }).toList();
    }

    public Decision decide(long account, long encounter, long decision, Object action, Supplier<Instant> clock) {
        player(account);
        Fight fight = findFight(encounter);
        if (!fight.participants.contains(account)) throw new Refused("encounter_unavailable");
        var parsed = CoopDecisionAction.read(action);
        if (living && parsed instanceof RankedBattle.Retreat && fight.participants.size() > 1 && fight.window != null
                && fight.window.id() == decision && !fight.retreatAllowed())
            throw new Refused("retreat_confirmation_required");
        return resolve(fight, new CoopDecisionPolicy.Manual(decision, account, parsed), clock);
    }

    public Decision expire(long encounter, long decision, Supplier<Instant> clock) {
        return resolve(findFight(encounter), new CoopDecisionPolicy.Expiry(decision), clock);
    }

    public Encounter encounter(long id) { return findFight(id).describe(); }

    /** Replay applies the recorded action and deadline without consulting the server clock or selecting fallback again. */
    public Decision replay(long encounter, long decision, String source, Object action, Instant decidedAt, Instant nextDeadline) {
        Fight fight = findFight(encounter);
        var previous = fight.window;
        if (previous == null || previous.id() != decision) throw new IllegalStateException("Co-op action does not match replay window");
        var chosen = CoopDecisionAction.read(action);
        var accepted = fight.apply(chosen).orElseThrow(() -> new IllegalStateException("Recorded co-op action rejected"));
        var state = accepted.snapshot().battle();
        if ((state.actorId() == null) != (nextDeadline == null)) throw new IllegalStateException("Recorded deadline does not match next battle state");
        var next = nextDeadline == null ? null : CoopDecisionPolicy.restore(Math.incrementExact(decision), state, fight.nextEngine().ownership(), nextDeadline);
        var receipt = new CoopDecisionPolicy.Receipt(decision, previous.actorId(), previous.ownerAccount(),
                CoopDecisionPolicy.Source.valueOf(source.toUpperCase(Locale.ROOT)), chosen, decidedAt);
        accept(fight, receipt, accepted, next);
        return new Decision("applied", source, CoopDecisionAction.write(chosen), decidedAt, fight.describe(), accepted.events());
    }

    private Decision resolve(Fight fight, CoopDecisionPolicy.Trigger trigger, Supplier<Instant> clock) {
        var events = new ArrayList<Map<String, Object>>();
        CoopDecisionPolicy.Store<CoopCombatDecision.Accepted> store = (ignored, transact) -> transact.apply(new CoopDecisionPolicy.Locked<>() {
            public CoopDecisionPolicy.Live live() {
                return fight.window == null ? null : fight.nextEngine().live(fight.window, fight.snapshot, null);
            }
            public CoopDecisionPolicy.Receipt receipt(long decision) { return fight.receipts.get(decision); }
            public Instant now() { return clock.get(); }
            public Optional<CoopDecisionPolicy.Applied<CoopCombatDecision.Accepted>> apply(RankedBattle.Action action) {
                return fight.apply(action)
                        .map(accepted -> new CoopDecisionPolicy.Applied<>(accepted, accepted.snapshot().battle()));
            }
            public void save(CoopDecisionPolicy.Receipt receipt, CoopDecisionPolicy.Applied<CoopCombatDecision.Accepted> applied,
                             CoopDecisionPolicy.Window next) {
                var accepted = applied.snapshot();
                events.addAll(accepted.events());
                accept(fight, receipt, accepted, next);
            }
        });
        var outcome = new CoopDecisionPolicy<>(store, fight.skills, fight.seconds).resolve(Long.toString(fight.id), trigger);
        var receipt = outcome.receipt();
        return new Decision(RankedSessions.token(outcome.outcome()), receipt == null ? null : RankedSessions.token(receipt.source()),
                receipt == null ? Map.of() : CoopDecisionAction.write(receipt.action()), receipt == null ? null : receipt.decidedAt(),
                fight.describe(), List.copyOf(events));
    }

    private void accept(Fight fight, CoopDecisionPolicy.Receipt receipt, CoopCombatDecision.Accepted accepted,
                        CoopDecisionPolicy.Window next) {
        var priorActors = fight.actors;
        if (fight.pending != null && accepted.snapshot().battle().round() > fight.snapshot.battle().round()) {
            var incoming = fight.pending.stock().allies().units().getFirst();
            if (accepted.snapshot().battle().fighter(incoming.id()) != null) {
                var withdrawn = new TreeMap<>(fight.withdrawn);
                withdrawn.putAll(accepted.withdrawn());
                fight.withdrawn = Map.copyOf(withdrawn);
                admit(fight, accepted.snapshot());
            } else fight.pending = null;
        }
        if (next == null) {
            fight.caller = 0;
            fight.pending = null;
            fight.requester = null;
        }
        fight.retreatApprovals.clear();
        fight.snapshot = accepted.snapshot();
        applyWear(fight, accepted.events());
        if (!fight.hastened && fight.raid == null && fight.initiator.run().hastens(fight.snapshot.battle())) {
            fight.hastened = true;
            fight.snapshot = fight.snapshot.withBattle(fight.battle.hasten(fight.snapshot.battle(), ExpeditionSessions.OUTBREAK_SPEED));
        }
        fight.window = next;
        fight.receipts.put(receipt.decisionId(), receipt);
        journey.observe(accepted.events());
        recordDeaths(fight, accepted.events(), priorActors);
        if (fight.raid != null) {
            var raid = fight.raid;
            var other = findFight(raid.other(fight.id));
            var body = raid.accept(fight.id, fight.battle, fight.snapshot.battle(),
                    findFight(raid.a).snapshot.battle(), receipt.action());
            other.snapshot = other.snapshot.withBattle(other.battle.syncRaid(other.snapshot.battle(),
                    body, fight.snapshot.battle().outcome()));
            if (next == null) {
                other.window = null;
                finish(other, receipt.decidedAt());
            }
        }
        if (next == null) {
            plans.remove(fight.room);
            finish(fight, receipt.decidedAt());
            distribute(fight, receipt.decidedAt());
        } else if (plans.containsKey(fight.room)) offerChoices(plans.get(fight.room));
    }

    private void applyWear(Fight fight, List<Map<String, Object>> events) {
        var changed = new java.util.TreeSet<String>();
        String encounter = fight.snapshot.battle().encounterId();
        for (long account : fight.participants) {
            var run = player(account).run();
            for (var event : events) run.recordWear(event, account + ":", encounter, changed);
        }
        var saved = fight.snapshot;
        if (changed.isEmpty() || saved.battle().actorId() == null) return;
        var units = new TreeMap<String, RankedBattle.Unit>();
        for (var actor : fight.actors) {
            if (changed.contains(actor.id())) units.put(actor.id(), player(actor.account()).run()
                    .tune(fight.baseline.get(actor.id()), actor.localId(), saved.battle().light()));
        }
        fight.snapshot = new CoopCombatDecision.Snapshot(fight.battle.refreshGear(saved.battle(), units), saved.minds(),
                saved.revealedThrough(), saved.bandages(), saved.oil(), saved.fieldStock());
    }

    private Fight openFight(Player initiator, List<CoopPartyRules.Actor> actors, Instant at, List<Map<String, Object>> events) {
        var prepared = new TreeMap<Long, RankedSessions.PreparedParty>();
        var bandages = new TreeMap<Long, Integer>();
        var oil = new TreeMap<Long, Integer>();
        var minds = new TreeMap<String, StressMind.State>();
        for (var actor : actors) {
            Player owner = player(actor.account());
            prepared.putIfAbsent(owner.account(), owner.run().party);
            bandages.putIfAbsent(owner.account(), (int) owner.state().pack().stream()
                    .filter(item -> item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals("bandage")).count());
            oil.putIfAbsent(owner.account(), (int) owner.state().pack().stream()
                    .filter(item -> item.kind() == Exploration.ItemKind.SUPPLY && item.id().equals(Exploration.OIL)).count());
            minds.put(actor.id(), owner.run().snapshot.minds().get(actor.localId()));
        }
        var combined = CoopCombatFormation.combine(actors, prepared);
        var expedition = initiator.state();
        var pending = expedition.pendingEncounter();
        // Pin both companies' perk definitions at the opening, even if the second
        // company never arrives. The live combat rules stay identical across a join.
        var features = combined.features();
        var partner = peer(initiator.account());
        if (deployments || living && prepared.size() == 1 && !partner.ended()) {
            var here = new CoopPartyRules.Position(expedition.roomId(), false);
            var solo = new CoopPartyRules.Position(null, true);
            var perks = new TreeMap<String, lunadust.rules.CharacterCombat.Perks>();
            for (var p : deployments ? players.values() : List.of(initiator, partner)) {
                var other = p == initiator ? partner : initiator;
                var company = CoopPartyRules.engage(p.roster(), here, other.roster(), solo);
                perks.putAll(CoopCombatFormation.combine(company, Map.of(p.account(), p.run().party)).features().fighterPerks());
            }
            // Active oaths can only bind to a hero actually present on this line.
            if (deployments) perks.putAll(features.fighterPerks());
            features = new lunadust.rules.CharacterCombat(perks, features.skillRules());
        }
        var setup = initiator.sessions().prepareBattle(initiator.run(), expedition, features);
        var lights = bandages.keySet().stream().mapToInt(owner -> player(owner).state().light());
        int light = (wellPlans == null ? lights.min() : lights.max()).orElseThrow();
        bandages.keySet().forEach(owner -> player(owner).run().battleWorn.clear());
        var deployed = new ArrayList<RankedBattle.Unit>();
        for (int i = 0; i < actors.size(); i++) {
            var actor = actors.get(i);
            var unit = player(actor.account()).run().tune(combined.units().get(i), actor.localId(), light);
            var local = member(player(actor.account()), actor.localId());
            deployed.add(new RankedBattle.Unit(unit.id(), unit.size(), unit.stats(), unit.weaponMin(), unit.weaponMax(), unit.skills(), local.hp(), unit.conditions()));
        }
        long priorSequence = bandages.keySet().stream().mapToLong(owner -> player(owner).state().sequence()).max().orElseThrow();
        int retreat = switch (Exploration.LightBand.at(light)) { case BRIGHT -> 5; case DIM -> 0; case DARK -> -5; case PITCH -> -10; };
        var mind = new ExpeditionMind(combined.minds(), minds, 0);
        var battle = setup.battle();
        var stock = new TreeMap<>(Map.of("bandage", bandages.values().stream().mapToInt(Integer::intValue).sum()));
        var fields = new TreeMap<Long, Map<String, Integer>>();
        for (long account : bandages.keySet()) {
            var owned = new TreeMap<String, Integer>();
            for (String item : ForgeSupplies.COMBAT) {
                int quantity = ForgeSupplies.count(player(account).state().pack(), item);
                if (quantity > 0) {
                    owned.put(item, quantity);
                    stock.merge(item, quantity, Math::addExact);
                }
            }
            fields.put(account, Map.copyOf(owned));
        }
        if (setup.enemies().stream().anyMatch(unit -> unit.id().equals("foe_canto1:root_mother")))
            stock.put(Exploration.OIL, oil.values().stream().mapToInt(Integer::intValue).sum());
        else oil.clear();
        var enemies = setup.enemies();
        if (raidPrize != null && pending.id().equals(scenario)) {
            int count = remaining().size();
            enemies = enemies.stream().map(unit -> CoopBossRaid.scale(unit,scenario,count)).toList();
        }
        var begun = battle.begin(expedition.seed(), priorSequence, pending.id(), deployed, enemies, light, retreat, pending.sealed(),
                pending.opening(), stock, mind);
        var engine = new CoopCombatDecision(battle, combined.minds(), actors);
        var snapshot = new CoopCombatDecision.Snapshot(begun.state(), mind.snapshot(), mind.revealedThrough(), bandages, oil, fields);
        long id = nextFight++;
        var fight = new Fight(id, initiator, actors, battle, engine, snapshot, at, combined.units(), living ? 60 : 30);
        fights.put(id, fight);
        events.addAll(begun.events());
        applyWear(fight, begun.events());
        recordDeaths(fight, begun.events(), fight.actors);
        if (fight.window == null) finish(fight, at);
        return fight;
    }

    private void recordDeaths(Fight fight, List<Map<String, Object>> events, List<CoopPartyRules.Actor> previous) {
        for (var event : events) {
            if (!"unit_died".equals(event.get("type"))) continue;
            for (var actor : java.util.stream.Stream.concat(previous.stream(), fight.actors.stream()).distinct().toList()) {
                if (!actor.id().equals(event.get("unit_id"))) continue;
                Player owner = player(actor.account());
                var start = owner.run().snapshot;
                var consequences = ExpeditionConsequences.recordDeath(start.consequences(), actor.localId(), "combat", fight.room, "battle-" + fight.id);
                owner.run().snapshot = new ExpeditionSessions.Snapshot(start.exploration(), null, start.minds(), start.revealedThrough(), consequences,
                        start.settlement(), start.ossuary());
                break;
            }
        }
    }

    private void finish(Fight fight, Instant at) {
        var result = fight.snapshot;
        if (journey.bossAt == null && scenario.equals(result.battle().encounterId())
                && result.battle().outcome() == RankedBattle.Outcome.VICTORY) journey.bossAt = at;
        var after = journey.victory(result.battle(), fight.actors.stream().map(CoopPartyRules.Actor::id).toList(),
                raidRoute(scenario) ? scenario : "", result.minds(), bonds);
        for (long account : fight.participants) {
            Player player = player(account);
            if (!cantoRoles.isEmpty() && scenario.equals(result.battle().encounterId())
                    && result.battle().outcome()==RankedBattle.Outcome.VICTORY) bossVictors.add(account);
            var previous = player.run().snapshot;
            int spent = fight.startingStock.get(account) - result.bandages().get(account);
            int oilSpent = fight.startingOil.getOrDefault(account, 0) - result.oil().getOrDefault(account, 0);
            var fieldSpent = new TreeMap<String, Integer>();
            fight.startingField.getOrDefault(account, Map.of()).forEach((id, before) ->
                    fieldSpent.put(id, before - result.fieldStock().getOrDefault(account, Map.of()).getOrDefault(id, 0)));
            var resolved = CoopExplorationBridge.resolve(player.run().engine, player.state(), account, result.battle(),
                    fight.actors, after, spent, oilSpent, fieldSpent, fight.withdrawn);
            var minds = new TreeMap<>(previous.minds());
            for (var member : player.state().party()) {
                var updated = after.get(account + ":" + member.id());
                if (updated != null) minds.put(member.id(), updated);
            }
            if (wellPlans != null) {
                int delta = result.battle().light() - fight.startingLight;
                int fuel = coveredLamps.containsKey(account) ? 0 : Math.clamp(player.state().light() + delta, 0, 100);
                resolved = new Exploration.Accepted(CoopExplorationBridge.light(resolved.state(), fuel),
                        resolved.events(), resolved.packBeforeEnding());
            }
            var consequences = previous.consequences();
            if (result.battle().outcome() == RankedBattle.Outcome.VICTORY && resolved.state().ending() == null) {
                if (player.run().recordPatrolVictory(result.battle().encounterId(), fight.room, at.toEpochMilli())) {
                    consequences = ExpeditionConsequences.recordVictory(consequences, "battle-" + fight.id);
                }
            }
            if (!player.state().roomId().equals(resolved.state().roomId())) player.run().entered(resolved.state(), at.toEpochMilli());
            var mind = new ExpeditionMind(player.run().party.minds(), minds, result.revealedThrough());
            player.run().snapshot = ExpeditionSessions.snapshot(player.run(), resolved.state(), null, mind, consequences, resolved.packBeforeEnding());
        }
        // Both linked lines settle their own deployed heroes. Neither is a passive observer.
        if (fight.raid == null && result.battle().outcome() == RankedBattle.Outcome.VICTORY
                && fight.initiator.state().resolved().contains(fight.room)) {
            for (var other : players.values()) {
                if (other.ended() || fight.participants.contains(other.account())) continue;
                other.run().recordPatrolVictory(result.battle().encounterId(), fight.room, at.toEpochMilli());
                replaceExploration(other, CoopExplorationBridge.observeResolution(other.state(), fight.initiator.state(), List.of()));
            }
        }
    }

    public Map<String, Object> view(long account) { return view(account, Instant.now()); }

    public Map<String, Object> view(long account, Instant at) {
        Player player = player(account);
        Fight fight = activeFight(account);
        var view = new HashMap<String, Object>();
        if (wellPlans == null || player.run().tier.id().equals("easy") || !player.run().shifting()
                && player.state().roomId().equals(peer(account).state().roomId())) view.put("peer_room_id", peer(account).state().roomId());
        if (fight == null) {
            var shown = new HashMap<>(player.sessions().view(player.run(), player.run().snapshot, at.toEpochMilli()));
            if (player.ended()) shown.put("settlement", completion(account).receipt());
            if (recovery && shown.get("expedition") instanceof Map<?, ?> original) {
                @SuppressWarnings("unchecked")
                var data = new HashMap<>((Map<String, Object>) original);
                var gear = ((List<?>) data.get("fallen_gear")).stream().map(Map.class::cast)
                        .filter(row -> !transfers.containsKey(FallenGear.inventoryId(account, (String) row.get("id")))).toList();
                data.put("fallen_gear", gear);
                if (gear.isEmpty()) data.put("actions", ((List<?>) data.get("actions")).stream()
                        .filter(action -> !action.equals("recover_gear")).toList());
                data.put("peer_corpse_gear", peerCorpse(player, peer(account)).stream().map(item -> Map.of(
                        "id", item.id(), "template_id", item.template(), "member_id", item.member(), "room_id", item.room())).toList());
                data.put("pack", ((List<?>) data.get("pack")).stream().map(Map.class::cast).map(row -> {
                    var transfer = transfers.get(row.get("id"));
                    if (transfer == null) return row;
                    return Map.of("id", transfer.packId(), "kind", "recovered_gear", "template_id", transfer.item().template());
                }).toList());
                shown.put("expedition", Map.copyOf(data));
            }
            if (wellPlans != null && !player.ended()) addWellView(player, shown, at);
            view.put("view", Map.copyOf(shown));
            return Map.copyOf(view);
        }
        var state = fight.snapshot.battle();
        var rules = fight.initiator.run().rules;
        var panel = new HashMap<>(rules.combatView(fight.battle, state,
                id -> fight.snapshot.minds().getOrDefault(id, StressMind.initial(0)).stress(), false));
        var projection = fight.engine.projection(rules, fight.snapshot);
        if (living) {
            showFormation(player, panel);
            if (deployments && acceptsSupport(fight) && fight.pending == null)
                panel.put("support_call", fight.caller == 0 ? "available" : fight.caller == account ? "sent" : "active");
            if (deployments && fight.pending != null) panel.put("can_cancel_support", true);
            if (fight.raid != null) {
                var raid = new HashMap<>(fight.raid.view(fight.id));
                raid.put("releases", fight.raid.releases());
                raid.put("my_turn", fight.window.ownerAccount() == account);
                panel.put("raid", Map.copyOf(raid));
                String held = fight.raid.turn(fight.id).bound();
                if (!held.isEmpty()) {
                    var targets = (List<?>) panel.get("move_target_ids");
                    panel.put("move_target_ids", held.equals(state.actorId()) || targets == null ? List.of()
                            : targets.stream().filter(id -> !held.equals(id)).toList());
                }
            }
            panel.put("fight_id", fight.id);
            panel.put("turn_id", fight.window.id());
            panel.put("peer_fighting", activeFight(partner(account)) != null && fight.participants.size() == 1);
            panel.put("support_pending", fight.pending != null);
            if (fight.requester != null) {
                panel.put("support_request", available(player, fight));
                panel.put("preferred", pair(player, fight));
            }
            if (fight.participants.size() > 1) {
                panel.put("retreat_consent", fight.window.ownerAccount() == account ? fight.retreatAllowed() : fight.retreatApprovals.contains(account));
                if (!fight.retreatAllowed()) panel.put("retreat", Map.of("available", false));
            }
        }
        panel.put("frame", RankedSessions.token(projection.frame()));
        panel.put("intents", projection.intents().stream().map(StressMind.VisibleIntent::payload).toList());
        if (fight.window.ownerAccount() != account) {
            panel.put("actions", List.of());
            panel.put("items", List.of());
            panel.put("move_target_ids", List.of());
            panel.put("retreat", Map.of("available", false));
        } else {
            if (fight.snapshot.oil().getOrDefault(account, 0) == 0) {
                panel.put("actions", ((List<?>) panel.get("actions")).stream()
                        .map(Map.class::cast).filter(row -> !"canto1:burn_root_bed".equals(row.get("skill_id"))).toList());
            }
            var owned = new TreeMap<>(fight.snapshot.fieldStock().getOrDefault(account, Map.of()));
            owned.put("bandage", fight.snapshot.bandages().getOrDefault(account, 0));
            panel.put("items", fight.battle.options(state).itemTargets().entrySet().stream()
                    .filter(row -> owned.getOrDefault(row.getKey(), 0) > 0 && !row.getValue().isEmpty())
                    .map(row -> Map.of("item_id", row.getKey(), "target_ids", row.getValue(), "remaining", owned.get(row.getKey())))
                    .toList());
        }
        view.put("view", Map.copyOf(panel));
        view.put("encounter_id", fight.id);
        view.put("decision_id", fight.window.id());
        view.put("deadline_at", fight.window.deadline().toString());
        view.put("turn_owner", Long.toString(fight.window.ownerAccount()));
        view.put("controlled_ids", fight.actors.stream().filter(actor -> actor.account() == account && !state.fighter(actor.id()).dead())
                .map(CoopPartyRules.Actor::id).toList());
        return Map.copyOf(view);
    }

    public Map<String, Object> presentation(long account, String skill, String target) {
        Player player = player(account);
        Fight fight = activeFight(account);
        if (fight == null) {
            var moonwatch = player.sessions().defeatedMoonwatch() || fights.values().stream().anyMatch(previous ->
                    previous.participants.contains(account)
                            && ExpeditionPresentation.MOONWATCH.equals(previous.snapshot.battle().encounterId())
                            && previous.snapshot.battle().outcome() == RankedBattle.Outcome.VICTORY);
            return ExpeditionPresentation.exploration(player.run(), moonwatch);
        }
        var rules = fight.initiator.run().rules;
        var company = new TreeMap<String, ExpeditionConsequences.Member>();
        for (var actor : fight.actors) {
            var member = ExpeditionPresentation.company(player(actor.account()).run().snapshot).get(actor.localId());
            if (member != null) company.put(actor.id(), member);
        }
        return ExpeditionPresentation.combat(rules, fight.battle, fight.snapshot.battle(), company, fight.snapshot.minds(),
                fight.window.ownerAccount() == account, fight.engine.projection(rules, fight.snapshot).frame() == StressMind.Frame.NORMAL,
                skill, target);
    }

    private List<CoopPartyRules.Actor> currentActors(List<CoopPartyRules.Actor> starting) {
        var actors = new ArrayList<CoopPartyRules.Actor>();
        int rank = 1;
        for (var actor : starting) {
            Player player = player(actor.account());
            if (player.ended() || member(player, actor.localId()).dead()) continue;
            actors.add(new CoopPartyRules.Actor(actor.id(), actor.account(), actor.localId(), rank, actor.size()));
            rank += actor.size();
        }
        return List.copyOf(actors);
    }

    private static Exploration.Member member(Player player, String id) {
        return player.state().party().stream().filter(member -> member.id().equals(id)).findFirst().orElseThrow();
    }

    private static CoopPartyRules.Position position(Exploration.State state) {
        return new CoopPartyRules.Position(state.roomId(), state.pendingEncounter() != null || state.ending() != null);
    }

    private static void replaceExploration(Player player, Exploration.State state) {
        var previous = player.run().snapshot;
        player.run().snapshot = new ExpeditionSessions.Snapshot(state, null, previous.minds(), previous.revealedThrough(),
                previous.consequences(), previous.settlement(), previous.ossuary());
    }

    private Player player(long account) { return Optional.ofNullable(players.get(account)).orElseThrow(() -> new Refused("expedition_unavailable")); }
    private Player peer(long account) {
        var p = player(account);
        // Prefer the actual combat partner, then the local squad. Never pair by map iteration order.
        var active = activeFight(account);
        if (active != null && active.participants.size() == 2)
            return player(active.participants.stream().filter(id -> id != account).findFirst().orElseThrow());
        var local = companions(p);
        for (var o : local) {
            var battle = activeFight(o.account());
            if (battle != null) return battle.initiator;
        }
        for (var o : local) if (grouped(o, p)) return o;
        if (!local.isEmpty()) return local.getFirst();
        return players.values().stream().filter(o -> o != p).min(java.util.Comparator.comparing(Player::ended)).orElseThrow();
    }
    private Fight findFight(long id) { return Optional.ofNullable(fights.get(id)).orElseThrow(() -> new Refused("encounter_unavailable")); }
    private Fight activeFight(long account) {
        return fights.values().stream().filter(fight -> fight.window != null && fight.participants.contains(account)).findFirst().orElse(null);
    }
}
