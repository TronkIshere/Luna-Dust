package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.CharacterCombat;
import lunadust.rules.CharacterRules;
import lunadust.rules.CommandRandom;
import lunadust.rules.EnemyAi;
import lunadust.rules.EnemyCombat;
import lunadust.rules.RankedBattle;
import lunadust.rules.StressMind;
import lunadust.rules.ExpeditionConsequences;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToIntFunction;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

import static lunadust.runtime.WireReplies.error;
import static lunadust.runtime.WireReplies.requestId;
import lunadust.content.ContentText;

/** Private loopback sessions for the Phase 3 ranked combat checkpoint. */
final class RankedSessions {
    static final Map<String, String> VERSIONS = Map.of("contract", "v2", "rules", "p3", "content", "p3");
    private final RankedEncounterContent content;
    private final WireContract wire;
    private final IntSupplier seeds;
    private final Consumer<Map<String, Object>> record;
    private final Map<String, RankedBattle.Skill> skills = new HashMap<>();
    private final Map<String, Fight> fights = new HashMap<>();
    /** Combat ID to enemy type (content ID), for the view's {@code type_id} (#288). The mapping is fixed by the ID. */
    private final Map<String, String> types = new java.util.concurrent.ConcurrentHashMap<>();

    RankedSessions(RankedEncounterContent content, WireContract wire, IntSupplier seeds,
                   Consumer<Map<String, Object>> record) {
        this.content = content;
        this.wire = wire;
        this.seeds = seeds;
        this.record = record;
        for (var skill : content.skills()) {
            if (skills.putIfAbsent(skill.id(), skill) != null) {
                throw new IllegalArgumentException("Duplicate ranked skill " + skill.id());
            }
        }
    }

    synchronized Map<String, Object> reply(Object payload) {
        String id = requestId(payload);
        if (!wire.validRequest(payload)) return error(id, "invalid_message", false);
        var request = (Map<?, ?>) payload;
        if (!VERSIONS.equals(request.get("versions"))) return error(id, "unsupported_version", false);
        String session = (String) request.get("session_id");
        Fight fight = fights.get(session);
        if ("query_request".equals(request.get("type"))) {
            return fight == null ? error(id, "unknown_session", false) : query(id, session, fight,
                    (Map<?, ?>) request.get("query"));
        }
        String key = (String) request.get("idempotency_key");
        long expected = ((Number) request.get("expected_revision")).longValue();
        var command = (Map<?, ?>) request.get("command");
        var receipt = fight == null ? null : fight.receipts.get(key);
        if (receipt != null) {
            if (expected != receipt.revision() || !receipt.command().equals(command)) {
                return error(id, "idempotency_conflict", false);
            }
            var result = new LinkedHashMap<>(receipt.response());
            result.put("request_id", id);
            return result;
        }
        if (expected != (fight == null ? 0 : fight.state.sequence())) return error(id, "stale_revision", true);

        String kind = (String) command.get("type");
        RankedBattle.Accepted accepted;
        if (kind.equals("start_run")) {
            if (fight != null) return error(id, "invalid_command", false);
            var encounter = content.encounters().get(command.get("scenario_id"));
            if (encounter == null || !(command.get("party_roles") instanceof List<?> party) || !fits(party)) {
                return error(id, "invalid_command", false);
            }
            var initial = start((String) command.get("scenario_id"), encounter, party, seeds.getAsInt());
            fight = initial.fight();
            accepted = initial.accepted();
        } else {
            if (fight == null) return error(id, "unknown_session", false);
            var action = action(kind, command);
            if (action == null || !(fight.battle.command(fight.state, action) instanceof RankedBattle.Accepted next)) {
                return error(id, "invalid_command", false);
            }
            accepted = next;
        }
        var response = envelope("command_result", id, session, accepted.state());
        response.put("view", view(fight.battle, accepted.state()));
        response.put("events", accepted.events());
        if (!wire.validResponse(response)) throw new IllegalStateException("Invalid ranked authority projection");

        fight.state = accepted.state();
        fight.commands.add(Map.copyOf(command));
        fight.events.addAll(accepted.events());
        for (var signal : accepted.characterSignals()) {
            fight.signals.add(Map.of("type", token(signal.kind()), "actor_id", signal.actorId(),
                    "target_id", signal.targetId(), "amount", signal.amount()));
        }
        fight.receipts.put(key, new Receipt(expected, Map.copyOf(command), Map.copyOf(response)));
        fights.putIfAbsent(session, fight);
        if (fight.state.outcome() != RankedBattle.Outcome.ACTIVE) record.accept(fight.trace());
        return response;
    }

    synchronized Map<String, Object> presentation(String session, long revision, String skill, String target) {
        var fight = fights.get(session);
        if (fight == null || fight.state.sequence() != revision || fight.state.outcome() != RankedBattle.Outcome.ACTIVE) {
            return Map.of();
        }
        var metadata = ExpeditionPresentation.combat(this, fight.battle, fight.state, fight.company, Map.of(),
                true, true, skill, target);
        return Map.of("version", 1, "expedition", session, "revision", revision, "metadata", metadata);
    }

    /** One to four ranks of roles this catalog has: the Priestess needs the Canto I classes (#105). */
    boolean fits(List<?> roles) {
        var classes = content.recruits().classIds();
        return !roles.isEmpty() && roles.stream().mapToInt(role -> "knight_heavy".equals(role) ? 2 : 1).sum() <= 4
                && roles.stream().allMatch(role -> "knight_heavy".equals(role) || classes.stream()
                .anyMatch(id -> id.name().toLowerCase(Locale.ROOT).equals(role)));
    }

    private Initial start(String name, RankedEncounterContent.Encounter encounter, List<?> roles, int seed) {
        var party = prepare(roles, seed);
        var setup = prepareBattle(encounter.enemies(), party);
        var opened = setup.battle().begin(seed, 0, name, party.units(), setup.enemies(), encounter.light(), 0,
                encounter.sealed(), RankedBattle.Opening.NORMAL, Map.of(content.bandage().id(), content.bandages()));
        return new Initial(new Fight(setup.battle(), opened.state(), party.roster()), opened);
    }

    PreparedParty prepare(List<?> roles, int seed) {
        var random = new CommandRandom(seed, 1);
        var ids = new ArrayList<String>(roles.size());
        var seeds = new ArrayList<Integer>(roles.size());
        for (int i = 0; i < roles.size(); i++) ids.add(roles.get(i) + "_" + (i + 1));
        for (int i = 0; i < roles.size(); i++) seeds.add(random.below(Integer.MAX_VALUE));
        return prepare(roles, ids, seeds);
    }

    PreparedParty prepare(List<?> roles, List<String> ids, List<Integer> seeds) {
        return prepare(roles, ids, seeds, java.util.Collections.nCopies(roles.size(), 1));
    }

    /**
     * Builds a party from stable character identities, such as the persistent Sanctuary roster, at their levels.
     * Odd levels raise the recruit's highest attribute below the cap, so a level is reproducible from its seed.
     */
    PreparedParty prepare(List<?> roles, List<String> ids, List<Integer> seeds, List<Integer> levels) {
        return prepare(roles, ids, seeds, levels, null);
    }

    PreparedParty prepare(List<?> roles, List<String> ids, List<Integer> seeds, List<Integer> levels, TradeInventory inventory) {
        var units = new ArrayList<RankedBattle.Unit>();
        var prepared = new ArrayList<CharacterRules.Prepared>();
        var minds = new TreeMap<String, StressMind.Profile>();
        var roster = new ArrayList<ExpeditionConsequences.Member>();
        var catalog = content.recruits();
        for (int i = 0; i < roles.size(); i++) {
            String raw = (String) roles.get(i);
            boolean heavy = raw.equals("knight_heavy");
            var role = CharacterRules.ClassId.valueOf(heavy ? "KNIGHT" : raw.toUpperCase(Locale.ROOT));
            var recruit = catalog.recruit(role, ids.get(i), seeds.get(i));
            while (recruit.level() < levels.get(i)) {
                var raise = (recruit.level() + 1) % 2 == 1 ? highest(recruit.attributes()) : null;
                recruit = catalog.levelUp(recruit, raise);
            }
            String ward = role == CharacterRules.ClassId.KNIGHT && roles.size() > 1
                    ? ids.get((i + 1) % roles.size()) : "";
            var starter = catalog.starterLoadout(role);
            var owned = inventory == null || !inventory.issuedRoster().contains(recruit.id()) ? null : equippedGear(inventory, recruit.id());
            var member = owned == null ? catalog.prepare(recruit, starter, ward) : catalog.prepareWithEmptySlots(recruit,
                    new CharacterRules.Loadout(starter.skills(), usableTemplate(catalog, owned, ExpeditionConsequences.GearKind.WEAPON, starter.weapon()),
                            usableTemplate(catalog, owned, ExpeditionConsequences.GearKind.ARMOR, null),
                            owned.stream().filter(item -> item.kind() == ExpeditionConsequences.GearKind.TRINKET)
                                    .map(ExpeditionConsequences.Gear::templateId).filter(id -> !id.startsWith("canto1:forge_")).toList()), ward);
            prepared.add(member);
            var unit = member.unit();
            var gear = owned == null ? starterGear(unit.id(), starter) : owned;
            roster.add(new ExpeditionConsequences.Member(unit.id(), unit.id().replace('_', ' '),
                    role.name().toLowerCase(Locale.ROOT), recruit.history(), gear));
            minds.put(unit.id(), new StressMind.Profile(unit.id(), recruit.temperament(), unit.stats().wisdom(),
                    member.stressPercent(), 0));
            units.add(heavy ? new RankedBattle.Unit(unit.id(), 2, unit.stats(), unit.weaponMin(),
                    unit.weaponMax(), unit.skills(), unit.hp(), unit.conditions()) : unit);
        }
        return new PreparedParty(List.copyOf(units), catalog.combatFeatures(prepared), Map.copyOf(minds), List.copyOf(roster));
    }

    List<ExpeditionConsequences.Gear> starterGear(LocalSettlement.Character recruit) {
        var role = CharacterRules.ClassId.valueOf(recruit.role().toUpperCase(Locale.ROOT));
        return starterGear(recruit.id(), content.recruits().starterLoadout(role));
    }

    ExpeditionConsequences.GearKind equipmentKind(String template) {
        if (template.startsWith("canto1:forge_v") || ForgeWear.starter(template) != null) {
            return ExpeditionConsequences.GearKind.WEAPON;
        }
        if (template.startsWith("canto1:forge_t")) {
            return Set.of("canto1:forge_t01", "canto1:forge_t03", "canto1:forge_t05", "canto1:forge_t06").contains(template)
                    ? ExpeditionConsequences.GearKind.ARMOR : ExpeditionConsequences.GearKind.TRINKET;
        }
        var slot = content.recruits().equipmentSlot(template);
        return slot == null ? null : ExpeditionConsequences.GearKind.valueOf(slot.name());
    }

    private static List<ExpeditionConsequences.Gear> starterGear(String member, CharacterRules.Loadout loadout) {
        var gear = new ArrayList<ExpeditionConsequences.Gear>();
        gear.add(new ExpeditionConsequences.Gear(member + ".weapon", loadout.weapon(), ExpeditionConsequences.GearKind.WEAPON));
        gear.add(new ExpeditionConsequences.Gear(member + ".armor", loadout.armor(), ExpeditionConsequences.GearKind.ARMOR));
        for (int index = 0; index < loadout.trinkets().size(); index++) {
            gear.add(new ExpeditionConsequences.Gear(member + ".trinket" + (index + 1), loadout.trinkets().get(index), ExpeditionConsequences.GearKind.TRINKET));
        }
        return List.copyOf(gear);
    }

    private static List<ExpeditionConsequences.Gear> equippedGear(TradeInventory inventory, String member) {
        return inventory.gear().entrySet().stream().filter(entry -> member.equals(entry.getValue().equippedMember())
                        && entry.getValue().lockedBy() == null && (entry.getValue().wear() == null || !entry.getValue().wear().broken()))
                .sorted(Map.Entry.comparingByKey()).map(entry -> new ExpeditionConsequences.Gear(entry.getKey(),
                        entry.getValue().template(), entry.getValue().kind())).toList();
    }

    private static String usableTemplate(CharacterRules catalog, List<ExpeditionConsequences.Gear> gear,
                                         ExpeditionConsequences.GearKind kind, String fallback) {
        String template = equippedTemplate(gear, kind);
        if (template != null && (template.startsWith("canto1:forge_")
                || ForgeWear.starter(template) != null && catalog.equipmentSlot(template) == null)) {
            return fallback;
        }
        return template;
    }

    private static String equippedTemplate(List<ExpeditionConsequences.Gear> gear, ExpeditionConsequences.GearKind kind) {
        return gear.stream().filter(item -> item.kind() == kind).map(ExpeditionConsequences.Gear::templateId).findFirst().orElse(null);
    }

    BattleSetup prepareBattle(List<String> enemyIds, PreparedParty party) {
        return prepareBattle(enemyIds, party.features());
    }

    BattleSetup prepareBattle(List<String> enemyIds, CharacterCombat features) {
        return prepareBattle(enemyIds, features, 1, 0, 0);
    }

    /** Enemies at a difficulty tier's level, damage and HP bonus (#235). Level 1 and no bonus are the authored units. */
    BattleSetup prepareBattle(List<String> enemyIds, CharacterCombat features, int level, int damageBonus, int hpBonus) {
        var foes = new ArrayList<RankedBattle.Unit>();
        var profiles = new HashMap<String, EnemyAi.Profile>();
        var seen = new HashMap<String, Integer>();
        var rules = content.enemyRules();
        var unitRules = new TreeMap<String, EnemyCombat.UnitRules>();
        var spawns = new TreeMap<String, List<RankedBattle.Unit>>();
        var used = new java.util.TreeSet<String>();
        for (var enemyId : enemyIds) {
            var enemy = content.enemies().get(enemyId);
            int copy = seen.merge(enemyId, 1, Integer::sum);
            // A repeated type gets its own combat ID: foe_watchman_2.
            var unit = scaled(enemy.unit(), copy > 1 ? "_" + copy : "", level, damageBonus, hpBonus);
            foes.add(unit);
            profiles.put(unit.id(), enemy.profile());
            types.put(unit.id(), enemyId);
            var boss = rules.unitRules().get(enemyId);
            if (boss != null) unitRules.put(unit.id(), boss);
            used.addAll(unit.skills());
            if (boss != null) boss.phases().forEach(phase -> used.addAll(phase.skills()));
        }
        // #288: summons get fixed combat IDs (foe_canto1:dust_root_s1, _s2) and a phase's fleeing types become IDs.
        for (String skill : List.copyOf(used)) {
            String summon = rules.skillRules().getOrDefault(skill, EnemyCombat.NO_RULES).summon();
            if (summon.isEmpty()) continue;
            var called = new ArrayList<RankedBattle.Unit>();
            for (int n = 1; n <= 2; n++) {
                var unit = scaled(content.enemies().get(summon).unit(), "_s" + n, level, damageBonus, hpBonus);
                called.add(unit);
                profiles.put(unit.id(), content.enemies().get(summon).profile());
                types.put(unit.id(), summon);
                used.addAll(unit.skills());
            }
            spawns.put(skill, called);
        }
        unitRules.replaceAll((id, boss) -> new EnemyCombat.UnitRules(boss.phases().stream().map(phase ->
                new EnemyCombat.Phase(phase.hpPercent(), phase.tell(), phase.skills(), phase.protection(),
                        foes.stream().map(RankedBattle.Unit::id).filter(foe -> phase.flee().contains(types.get(foe))).toList(),
                        phase.heart())).toList(), boss.lightHunter()));
        var skillRules = new TreeMap<>(rules.skillRules());
        skillRules.keySet().retainAll(used);
        var families = new TreeMap<>(content.families());
        families.keySet().retainAll(used);
        var hooks = new TreeMap<>(features.skillRules());
        content.skillHooks().forEach((id, hook) -> { if (used.contains(id)) hooks.put(id, hook); });
        var battle = new RankedBattle(content.skills(), List.of(content.bandage()), content.retreatStress(),
                new EnemyAi(profiles, families), new CharacterCombat(features.fighterPerks(), hooks),
                new EnemyCombat(skillRules, unitRules, spawns));
        return new BattleSetup(battle, List.copyOf(foes));
    }

    private static RankedBattle.Unit scaled(RankedBattle.Unit unit, String suffix, int level, int damageBonus, int hpBonus) {
        var s = unit.stats();
        var stats = level == 1 && hpBonus == 0 ? s : new RankedBattle.Stats(s.classHp() + hpBonus, level, s.vitality(),
                s.strength(), s.dexterity(), s.intelligence(), s.wisdom(), s.luck(), s.speed(), s.weaponAccuracy(),
                s.weaponCrit(), s.dodge(), s.protection(), s.deathblowBonus(), s.resistance());
        return new RankedBattle.Unit(unit.id() + suffix, unit.size(), stats, unit.weaponMin() + damageBonus,
                unit.weaponMax() + damageBonus, unit.skills(), stats.maxHp(), unit.conditions());
    }

    private static CharacterRules.Attribute highest(CharacterRules.Attributes attributes) {
        CharacterRules.Attribute best = null;
        for (var attribute : CharacterRules.Attribute.values()) {
            int value = attributes.get(attribute);
            if (value < 20 && (best == null || value > attributes.get(best))) best = attribute;
        }
        return best;
    }

    private Map<String, Object> query(String id, String session, Fight fight, Map<?, ?> query) {
        if ("get_view".equals(query.get("type"))) {
            var response = envelope("view_result", id, session, fight.state);
            response.put("view", view(fight.battle, fight.state));
            return response;
        }
        var preview = fight.battle.preview(fight.state, (String) query.get("skill_id"), (String) query.get("target_id"));
        if (preview == null) return error(id, "invalid_command", false);
        var response = envelope("preview_result", id, session, fight.state);
        response.put("preview", Map.of("frame", "normal", "skill_id", preview.skillId(),
                "target_id", preview.targetId(), "hit_percent", preview.hitPercent()));
        return response;
    }

    private Map<String, Object> view(RankedBattle battle, RankedBattle.State state) {
        return combatView(battle, state, unused -> 0, true);
    }

    Map<String, Object> combatView(RankedBattle battle, RankedBattle.State state, ToIntFunction<String> stress,
                                   boolean fullIntents) {
        if (state.outcome() != RankedBattle.Outcome.ACTIVE) {
            return Map.of("type", "complete", "outcome", token(state.outcome()));
        }
        var options = battle.options(state);
        var fighters = new ArrayList<Map<String, Object>>();
        for (var side : RankedBattle.Side.values()) {
            state.living(side).forEach(unit -> {
                var row = fighter(unit, stress.applyAsInt(unit.id()), types.get(unit.id()));
                int phase = battle.bossPhase(unit);
                if (phase > 0) row.put("boss_phase", phase);
                fighters.add(row);
            });
        }
        var intents = state.pendingIntents().stream().map(intent -> intentView(intent, fullIntents)).toList();
        var actions = options.skillTargets().entrySet().stream().map(entry -> Map.of(
                "skill_id", entry.getKey(), "target_ids", entry.getValue())).toList();
        var items = options.itemTargets().entrySet().stream().map(entry -> Map.of("item_id", entry.getKey(),
                "target_ids", entry.getValue(), "remaining", state.items().get(entry.getKey()))).toList();
        Map<String, Object> retreat = options.retreatPercent() == null ? Map.of("available", false)
                : Map.of("available", true, "chance_percent", options.retreatPercent());
        var result = new HashMap<String, Object>(Map.ofEntries(Map.entry("type", "combat"), Map.entry("round", state.round()), Map.entry("frame", "normal"),
                Map.entry("active_actor_id", state.actorId()), Map.entry("light", state.light()),
                Map.entry("turn_order", state.order().stream().filter(id -> !state.fighter(id).dead()).toList()),
                Map.entry("combatants", fighters), Map.entry("intents", intents), Map.entry("actions", actions),
                Map.entry("items", items), Map.entry("move_target_ids", options.moveTargets()), Map.entry("retreat", retreat)));
        var bosses = battle.bossView(state);
        if (!bosses.isEmpty()) result.put("bosses", bosses.entrySet().stream().map(entry -> {
            var row = new TreeMap<>(entry.getValue());
            row.put("boss_id", entry.getKey());
            return row;
        }).toList());
        return result;
    }

    private Map<String, String> intentView(RankedBattle.Intent intent, boolean full) {
        String kind = intentType(skills.get(intent.action().skillId()));
        if (!full) return Map.of("enemy_id", intent.enemyId(), "intent_type", kind);
        return Map.of("enemy_id", intent.enemyId(), "intent_type", kind, "skill_id", intent.action().skillId(),
                "target_id", intent.action().targetId());
    }

    List<StressMind.Intent> mindIntents(RankedBattle engine, RankedBattle.State state, Set<String> lastBreath) {
        return state.pendingIntents().stream().map(intent -> {
            String actual = engine.actualIntentTarget(state, intent);
            return new StressMind.Intent(intent.enemyId(),
                    StressMind.IntentKind.valueOf(intentType(skills.get(intent.action().skillId())).toUpperCase(Locale.ROOT)),
                    intent.action().skillId(), lastBreath.contains(actual) ? actual : intent.action().targetId());
        }).toList();
    }

    private static Map<String, Object> fighter(RankedBattle.Fighter unit, int stress, String type) {
        var conditions = unit.conditions().stream().filter(status -> !RankedBattle.equipmentMarker(status.status()) || status.status() == RankedBattle.Status.DULL)
                .map(status -> Map.of("status_id", token(status.status()),
                "remaining", status.remaining(), "stacks", status.stacks())).toList();
        var view = new HashMap<String, Object>(Map.of("id", unit.id(), "side", token(unit.side()), "rank", unit.rank(),
                "rank_size", unit.size(), "hp", unit.hp(), "max_hp", unit.maxHp(), "dead", false,
                "last_breath", unit.lastBreath(), "stress", stress, "statuses", conditions));
        if (type != null && unit.side() == RankedBattle.Side.ENEMY) view.put("type_id", type);  // #288: art by type
        return view;
    }

    /** The enemy type (content ID) of a prepared combat ID, or null. */
    String typeOf(String unitId) { return types.get(unitId); }

    private static String intentType(RankedBattle.Skill skill) {
        if (skill.target() != RankedBattle.Target.OPPONENT) return "other";
        return skill.kind() == RankedBattle.Kind.EFFECT ? "debuff" : "attack";
    }

    static RankedBattle.Action action(String kind, Map<?, ?> action) {
        String target = (String) action.get("target_id");
        return switch (kind) {
            case "use_skill" -> new RankedBattle.UseSkill((String) action.get("skill_id"), target);
            case "move_rank" -> new RankedBattle.Move(target);
            case "use_item" -> new RankedBattle.UseItem((String) action.get("item_id"), target);
            case "pass_turn" -> new RankedBattle.Pass();
            case "retreat" -> new RankedBattle.Retreat();
            default -> null;
        };
    }

    private static Map<String, Object> envelope(String type, String id, String session, RankedBattle.State state) {
        return new HashMap<>(Map.of("type", type, "request_id", id, "session_id", session,
                "versions", VERSIONS, "revision", state.sequence()));
    }

    static String token(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }

    record PreparedParty(List<RankedBattle.Unit> units, CharacterCombat features, Map<String, StressMind.Profile> minds,
                         List<ExpeditionConsequences.Member> roster) {}

    List<RankedBattle.Skill> skills() { return content.skills(); }
    record BattleSetup(RankedBattle battle, List<RankedBattle.Unit> enemies) {}
    private record Initial(Fight fight, RankedBattle.Accepted accepted) {}
    private record Receipt(long revision, Map<?, ?> command, Map<String, Object> response) {}

    private static final class Fight {
        final RankedBattle battle;
        RankedBattle.State state;
        final Map<String, Receipt> receipts = new HashMap<>();
        final List<Map<?, ?>> commands = new ArrayList<>();
        final List<Map<String, Object>> events = new ArrayList<>();
        final List<Map<String, Object>> signals = new ArrayList<>();

        final Map<String, ExpeditionConsequences.Member> company = new TreeMap<>();

        Fight(RankedBattle battle, RankedBattle.State state, List<ExpeditionConsequences.Member> members) {
            this.battle = battle;
            this.state = state;
            members.forEach(member -> company.put(member.id(), member));
        }
        Map<String, Object> trace() {
            return Map.of("versions", VERSIONS, "seed", state.seed(), "commands", List.copyOf(commands),
                    "events", List.copyOf(events), "signals", List.copyOf(signals),
                    "outcome", token(state.outcome()), "state_hash", state.hash());
        }
    }

    static void replay(Path root, Path log) throws IOException {
        if (!(ContentJson.read(ContentText.read(log)) instanceof Map<?, ?> expected)
                || !(expected.get("commands") instanceof List<?> commands) || commands.isEmpty()
                || !(expected.get("seed") instanceof Long seed)) {
            throw new IllegalArgumentException("Invalid ranked replay input");
        }
        var results = new ArrayList<Map<String, Object>>();
        var wire = new WireContract(root.resolve("contracts/wire/schema.json"));
        var session = new RankedSessions(RankedEncounterContent.load(root), wire, seed::intValue, results::add);
        int revision = 0;
        for (Object command : commands) {
            var result = session.reply(Map.of("type", "command_request", "session_id", "replay", "versions", VERSIONS,
                    "request_id", "r-" + revision, "idempotency_key", "c-" + revision,
                    "expected_revision", revision, "command", command));
            if (!"command_result".equals(result.get("type")) || !wire.validResponse(result)) {
                throw new IllegalArgumentException("Ranked replay command rejected at " + revision);
            }
            revision++;
        }
        if (results.size() != 1 || !ContentJson.write(expected).equals(ContentJson.write(results.getFirst()))) {
            throw new IllegalArgumentException("Ranked replay trace or state hash mismatch");
        }
        System.out.println("RANKED REPLAY MATCH " + expected.get("outcome") + " " + expected.get("state_hash"));
    }
}
