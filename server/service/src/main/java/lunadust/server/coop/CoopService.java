package lunadust.server.coop;

import lunadust.server.worldstate.WorldCycles;
import lunadust.server.expeditions.CharacterLegacy;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedCoopExpedition;
import lunadust.runtime.DungeonRotation;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.expeditions.FallenRecoveryStore;
import lunadust.server.expeditions.Settlements;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.sanctuary.Sanctuary;
import lunadust.server.sanctuary.QuestDeparture;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
final class CoopService {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(CoopService.class);
    private record Member(long account, List<String> roster, long sequence, long effect) {}
    private record Header(long party, int version, int seed, long revision, Map<?, ?> pinned) {}
    private record Run(long id, int version, long revision, List<Member> members, HostedCoopExpedition authority) {}

    // Short-lived coordinates for rendering only. Store no probes in the durable gameplay log.
    private record Walker(long run, long account) {}
    private record Pose(String room, Instant expires, Map<String, Object> payload) {}
    private final Map<Walker, Pose> poses = new ConcurrentHashMap<>();

    private static class Well {
        static final Map<?, ?> PLANS = plans();
        private static Map<?, ?> plans() {
            var all = new java.util.HashMap<Object,Object>();
            for (String name : List.of("ossuary_well","moonwatch_temple","riptide_caverns","tidewarden_grotto")) {
                try (var stream = CoopService.class.getResourceAsStream("/" + name + ".json")) {
                    if (stream == null) throw new IllegalStateException("Missing floor plans " + name);
                    all.putAll((Map<?, ?>) ContentJson.read(new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)));
                } catch (IOException failure) {
                    throw new IllegalStateException(failure);
                }
            }
            return Map.copyOf(all);
        }
    }

    @Scheduled(fixedDelay = 15000)
    void forgetPositions() {
        Instant now = Instant.now();
        poses.values().removeIf(pose -> pose.expires().isBefore(now));
    }

    Map<String, Object> position(long id, long actor, String room, String member, Map<String, Object> pose) {
        var members = participants(id, actor);
        if (members.stream().noneMatch(m -> m.account() == actor && m.roster().contains(member))) throw missing();
        var run = load(id, members);
        boolean visible = run.authority().walkingTogether(actor, room);
        long partner = run.authority().partner(actor);
        keep(id, run.revision(), run.authority());
        if (!visible) return Map.of();
        var now = Instant.now();
        poses.put(new Walker(id, actor), new Pose(room, now.plusSeconds(2), pose));
        var other = poses.get(new Walker(id, partner));
        return other != null && other.expires().isAfter(now) && room.equals(other.room()) ? other.payload() : Map.of();
    }

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final SequencedCommands commands;
    private final Expeditions expeditions;
    private final lunadust.server.forge.Forge forge;
    private final Sanctuary sanctuary;
    private final QuestDeparture departure;
    private final WorldCycles cycles;
    private final DeparturePlan plans;
    private final CantoJournal journal;
    private final CharacterLegacy legacy;
    private final Settlements settlements;
    private final FallenRecoveryStore recovery;
    private final BountyOpportunities bounties;
    private final CoopEmbarkStore embark;
    private final CoopDecisionStore decisions;
    private final SecureRandom seeds = new SecureRandom();
    private final Integer fixtureSeed;
    private final int layoutVersion;
    /**
     * #505: each expedition's replayed authority kept between reads at its revision, so a poll replays only the events
     * written since instead of the whole decision log. A read takes it out (never shared between concurrent requests)
     * and puts it back after use; a write never uses it, so the live step of a write is never kept.
     */
    private record Kept(long revision, HostedCoopExpedition authority) {}
    private final ConcurrentHashMap<Long, Kept> kept = new ConcurrentHashMap<>();
    /** shortcut: dropped all at once when full; an LRU only matters once many expeditions run on one instance. */
    static final int MAX_KEPT = 256;
    /** Test stacks rebuild on every reuse and require the same views, so a cache that drifted fails loudly. */
    private final boolean verifyKept;

    CoopService(JdbcClient jdbc, TransactionTemplate tx, SequencedCommands commands, Expeditions expeditions, Sanctuary sanctuary, CantoJournal journal, CharacterLegacy legacy,
                Settlements settlements, FallenRecoveryStore recovery, BountyOpportunities bounties, QuestDeparture departure, WorldCycles cycles, lunadust.server.forge.Forge forge,
                @Value("${luna.test-endpoints:false}") boolean fixtureMode,
                @Value("${luna.coop.fixture-seed:}") String fixedSeed,
                @Value("${luna.coop.fixture-layout-version:}") String fixtureLayout,
                @Value("${luna.coop.verify-kept:${luna.test-endpoints:false}}") boolean verifyKept) {
        this.forge = forge;
        this.verifyKept = verifyKept;
        this.jdbc = jdbc;
        this.tx = tx;
        this.commands = commands;
        this.expeditions = expeditions;
        this.sanctuary = sanctuary;
        this.departure = departure;
        this.cycles = cycles;
        this.journal = journal;
        this.legacy = legacy;
        plans = new DeparturePlan(jdbc, expeditions, departure, journal);
        this.settlements = settlements;
        this.recovery = recovery;
        this.bounties = bounties;
        if (!fixedSeed.isEmpty() && !fixtureMode) throw new IllegalStateException("Co-op fixture seed requires test endpoints");
        fixtureSeed = fixedSeed.isEmpty() ? null : Integer.valueOf(fixedSeed);
        if (!fixtureLayout.isEmpty() && (!fixtureMode || !fixtureLayout.equals("4"))) {
            throw new IllegalStateException("Only the archived co-op fixture can select layout 4");
        }
        layoutVersion = fixtureLayout.isEmpty() ? DungeonRotation.VERSION : 4;
        embark = new CoopEmbarkStore(jdbc);
        decisions = new CoopDecisionStore(jdbc);
    }

    Map<String, Object> current(long actor) {
        var active = embark.active(actor);
        if (active.isPresent()) return view(active.orElseThrow(), actor);
        return tx.execute(status -> embark.formingParty(actor).flatMap(embark::lockParty).filter(party -> party.members().contains(actor))
                .map(party -> readiness(party, actor)).orElseGet(() -> Map.of("status", "unavailable")));
    }

    Map<String,Object> plan(long actor, long id, DeparturePlan.Route route) {
        return tx.execute(status -> {
            var party = embark.lockParty(id).filter(group -> group.leader()==actor).orElseThrow(CoopService::missing);
            var snapshot = plans.refresh(party,route,false);
            return readiness(party,actor,snapshot);
        });
    }

    Map<String, Object> ready(long actor, long id, List<String> roster, List<?> supplies, List<String> preferred, String revision) {
        return commands.withLockedAccount("expedition", actor, sequence -> {
            var party = embark.lockParty(id).filter(candidate -> candidate.members().contains(actor)).orElseThrow(CoopService::missing);
            var snapshot = plans.refresh(party,null,false);
            if (roster.size()==4 || revision!=null || !snapshot.initial()) snapshot.check(revision);
            if (!expeditions.detachedCompany(actor, sequence).canDepart(roster)) throw conflict("member_unavailable");
            embark.saveChoice(party, new CoopEmbarkStore.Choice(actor, roster, supplies, preferred));
            return readiness(party,actor,snapshot);
        });
    }

    private Map<String, Object> readiness(CoopEmbarkStore.Party party, long actor) {
        return readiness(party,actor,plans.refresh(party,null,false));
    }

    private Map<String,Object> readiness(CoopEmbarkStore.Party party,long actor,DeparturePlan.Snapshot snapshot) {
        var choices = embark.choices(party);
        return Map.of("plan",snapshot.data(), "status", "forming", "party_id", Long.toString(party.id()), "leader", party.leader() == actor,
                "routes", expeditions.cooperativeRoutes(), "ready_accounts", choices.stream().map(choice -> Long.toString(choice.account())).toList(),
                "preferred", choices.stream().filter(choice -> choice.account() == actor).findFirst().map(CoopEmbarkStore.Choice::preferred).orElse(List.of()),
                "roster", choices.stream().filter(choice -> choice.account() == actor).findFirst().map(CoopEmbarkStore.Choice::roster).orElse(List.of()));
    }

    Map<String, Object> embark(long actor, long id, String scenario, String difficulty, UUID paper, String partyRevision) {
        var identity = embark.party(id).filter(party -> party.leader() == actor && party.members().size() >= 2
                && party.members().size() <= HostedCoopExpedition.MAX_ACCOUNTS)
                .orElseThrow(CoopService::missing);
        long first = identity.members().getFirst();
        long second = identity.members().getLast();
        return commands.withLockedAccounts("expedition", identity.members(), sequences -> {
            var party = embark.lockParty(id).filter(identity::equals).orElseThrow(CoopService::missing);
            var terms=paper==null?Map.of():departure.cooperative(actor,id,paper,partyRevision,scenario);
            var choices = embark.choices(party);
            boolean large = party.members().size() > 2;
            if (choices.size() != party.members().size() || choices.stream().map(c -> c.roster().size()).distinct().count() != 1
                    || large && (choices.getFirst().roster().size() != 4 || !HostedCoopExpedition.raidRoute(scenario))
                    || !sanctuary.readyForDeparture(id, party.members())) throw conflict("party_not_ready");
            if (terms.containsKey("version") && choices.getFirst().roster().size()!=4) throw conflict("party_not_ready");
            Object modifier;
            Map<?,?> story = null;
            if (choices.getFirst().roster().size()==4 || jdbc.sql(
                    "SELECT coalesce((departure_plan->>'initial')::boolean,false)=false FROM parties WHERE id=?")
                    .param(id).query(Boolean.class).single()) {
                var plan = plans.refresh(party,null,true);
                if (!plan.data().get("scenario").equals(scenario) || !plan.data().get("tier").equals(difficulty)
                        || !plan.data().get("paper").equals(paper == null ? "" : paper.toString())
                        || !Boolean.TRUE.equals(plan.data().get("available"))) throw DeparturePlan.changed();
                var common = (Map<?,?>)plan.data().get("canto");
                if (scenario.equals(common.get("route")) && !"rescue".equals(terms.get("objective"))) {
                    if (choices.getFirst().roster().size()!=4) throw conflict("party_not_ready");
                    story = (Map<?,?>)common.get("roles");
                }
                modifier = plan.modifier();
            } else modifier = expeditions.cooperativeModifier(); // legacy two-hero pairing
            var boundaries = new java.util.TreeMap<Long, CoopEmbarkStore.Boundary>();
            for (long account : party.members()) {
                if (embark.active(account).isPresent() || expeditions.huntActive(account)) throw conflict("party_not_ready");
                long seq = sequences.get(account);
                boundaries.put(account, new CoopEmbarkStore.Boundary(seq, expeditions.cooperativeEffect(account, seq)));
            }
            int version = expeditions.cooperativeVersion();
            int seed = fixtureSeed == null ? seeds.nextInt() : fixtureSeed;
            String owner = large ? "crew:" + String.join(":", party.members().stream().map(Object::toString).toList())
                    : "pair:" + first + ":" + second;
            int routeVersion = layoutVersion >= DungeonRotation.VERSION ? DungeonRotation.currentVersion(scenario) : layoutVersion;
            String layoutKey = DungeonRotation.historyKey(scenario, routeVersion);
            Integer variant = null;
            if (routeVersion >= DungeonRotation.VERSION) {
                long ordinal = DungeonRotation.tracksHistory(difficulty) ? jdbc.sql("""
                        SELECT count(*) FROM coop_expeditions WHERE pinned_inputs->>'layout_owner' = ?
                           AND pinned_inputs->>'layout_history_key' = ?
                        """).params(owner, layoutKey).query(Long.class).single() : 0;
                variant = DungeonRotation.pick(scenario, difficulty, owner, ordinal, seed, routeVersion);
            }
            long embarkedAt = decisions.now().toEpochMilli();
            var members = choices.stream().map(choice -> {
                var boundary = boundaries.get(choice.account());
                return new Member(choice.account(), choice.roster(), boundary.sequence(), boundary.effect());
            }).toList();
            String session = expeditions.newCooperativeSession(party.members());
            boolean dustDrop = false; // The persisted field still marks hosted economy during replay.
            var prepared = authority(session, version, seed, members, scenario, difficulty, modifier, true, dustDrop, routeVersion, embarkedAt, variant, true);
            var pinned = new java.util.HashMap<>(Map.<String, Object>of("scenario", scenario, "difficulty", difficulty, "modifier", prepared.pinnedModifier(),
                    "recovery_v1", true, "dust_drop_v1", dustDrop, "session_id", session, "layout_version", routeVersion, "embarked_at_ms", embarkedAt));
            if (variant != null) {
                Map<String, Long> mineralTurns = large ? Map.of() : mineralTurns(first, second);
                prepared.enableMining(mineralTurns);
                pinned.put("mineral_odd_v1", mineralTurns);
                pinned.put("layout_variant", variant);
                if (DungeonRotation.tracksHistory(difficulty)) {
                    pinned.put("layout_owner", owner);
                    pinned.put("layout_history_key", layoutKey);
                }
            }
            var supplies = new java.util.TreeMap<String, Object>();
            choices.stream().filter(choice -> choice.supplies() != null)
                    .forEach(choice -> supplies.put(Long.toString(choice.account()), choice.supplies()));
            if (routeVersion >= 13 && HostedCoopExpedition.raidRoute(scenario)
                    && (scenario.equals("canto1:root_mother") || choices.getFirst().roster().size() == 4)) {
                prepared.enableSplitWell(Well.PLANS);
                pinned.put("split_well", true);
                prepared.enableLivingFights();
                pinned.put("living_fights", true);
                if (choices.getFirst().roster().size() == 4) {
                    prepared.enableDeployment();
                    pinned.put("deployment", true);
                    prepared.enableRaids();
                    pinned.put("boss_raid", true);
                    var pool = List.of("V09","V10","V13","V14","V15");
                    var prize = forge.bossPrize(pool.get(seeds.nextInt(pool.size())), seeds.nextLong());
                    prepared.enableRaidRewards(prize);
                    pinned.put("raid_prize", prize);
                }
            }
            if (choices.getFirst().roster().size() == 4) {
                var pairs = new java.util.TreeMap<String, List<String>>();
                choices.forEach(choice -> pairs.put(Long.toString(choice.account()), choice.preferred()));
                prepared.setPreferred(pairs);
                pinned.put("preferred", pairs);
            }
            var bonds = legacy.bonds(party.members());
            if (!bonds.isEmpty()) {
                prepared.enableBonds(bonds);
                pinned.put("bond_relief",bonds);
            }
            if (story!=null) {
                prepared.enableCanto(story);
                pinned.put("canto_roles",story);
            }
            try { prepared.enableForge(supplies); }
            catch (HostedCoopExpedition.Refused failure) { throw conflict(failure.getMessage()); }
            pinned.put("forge_supplies_v1", supplies);
            departure.bind(paper,party.members(),session,difficulty);
            long run = embark.embark(party, actor, version, seed, pinned, choices, boundaries);
            party.members().forEach(account -> bounties.touch(run, account));
            cycles.pin(scenario, party.members(), session, run);
            return response(new Run(run, version, 0, members, prepared), actor, List.of());
        });
    }

    Map<String, Object> view(long id, long actor) {
        var members = participants(id, actor);
        bounties.touch(id, actor);
        var run = load(id, members);
        var shown = response(run, actor, List.of());
        keep(id, run.revision(), run.authority());
        return shown;
    }

    Map<String, Object> presentation(long id, long actor, long revision, String skill, String target) {
        var run = load(id, participants(id, actor));
        keep(id, run.revision(), run.authority());
        if (revision != run.revision()) throw conflict("stale_revision");
        return Map.of("version", 1, "expedition", Long.toString(id), "account", Long.toString(actor),
                "revision", revision, "metadata", run.authority().presentation(actor, skill, target));
    }

    Map<String, Object> assistance(long id, long actor, String kind, String confirmation) {
        return locked(id, actor, run -> {
            bounties.touch(id, actor);
            Long encounter = run.authority().dangerEncounter(actor);
            if (encounter == null) throw conflict("assistance_unavailable");
            if (!bounties.signal(id, run.revision(), actor, encounter, kind, confirmation)) throw conflict("stale_bounty_warning");
            return response(run, actor, List.of());
        });
    }

    Map<String, Object> explore(long id, long actor, long revision, Map<?, ?> action) {
        return locked(id, actor, run -> {
            // One immutable ballot per run. Concurrent votes do not invalidate each other.
            // The authority checks the participant, deadline and prior vote under the expedition lock.
            boolean parallelVote = "loot_vote".equals(action.get("type")) && revision < run.revision();
            if (revision != run.revision() && !parallelVote) {
                var independent = run.authority().independentFights(actor);
                if (revision > run.revision() || independent.isEmpty() || "extract".equals(action.get("type"))
                        || !decisions.onlyDecisions(id, revision, independent)) throw conflict("stale_revision");
            }
            bounties.touch(id, actor);
            Instant at = decisions.now();
            BountyOpportunities.Warning warning = null;
            if ("extract".equals(action.get("type")) && run.authority().earlyExtractionAvailable(actor)) {
                long peer = run.authority().partner(actor);
                Long danger = run.authority().dangerEncounter(peer);
                if (danger != null) warning = bounties.warning(id, run.revision(), actor, peer, danger, at).orElse(null);
            }
            if (warning != null && (warning.confirmation().isEmpty() || !warning.confirmation().equals(action.get("bounty_confirmation")))) {
                var hint = new HashMap<>(response(run, actor, List.of()));
                hint.put("bounty_warning", bounties.issue(id, warning).view());
                return Map.copyOf(hint);
            }
            boolean outbreak = cycles.stirs(actor, run.authority().sessionId());
            var applied = run.authority().explore(actor, action, at, outbreak);
            var event = new HashMap<String, Object>(Map.of("account", actor, "at", at.toString(), "action", action));
            if (outbreak) event.put("outbreak", true);
            if (!applied.nextMineralShare().isEmpty()) event.put("mineral_odd", applied.nextMineralShare());
            decisions.explore(id, run.revision(), event, applied.opened());
            if (applied.opened() != null)
                decisions.openEncounter(id, run.authority().linkedEncounter(applied.opened().id()));
            if (warning != null) bounties.open(id, run.revision() + 1, warning);
            if (applied.transfer() != null) recovery.loot(id, run.authority().sessionId(), run.version(), applied.transfer());
            settleCompleted(run, applied.opened() == null ? null : applied.opened().id());
            var reply = response(new Run(id, run.version(), run.revision() + 1, run.members(), run.authority()), actor, applied.events());
            if ("mine".equals(action.get("type"))) cycles.mined(actor, run.authority().sessionId(), action, reply);
            return reply;
        });
    }

    Map<String, Object> decide(long id, long actor, long encounter, long decision, Object action) {
        return locked(id, actor, run -> {
            bounties.touch(id, actor);
            var result = applyDecision(run, encounter, decision, actor, action);
            if (!List.of("applied", "already_resolved").contains(result.outcome())) throw conflict(result.outcome());
            return response(new Run(id, run.version(), run.revision() + (result.outcome().equals("applied") ? 1 : 0), run.members(), run.authority()),
                    actor, result.events());
        });
    }

    @Scheduled(fixedDelay = 500)
    void expireDue() {
        record Due(long expedition, long encounter, long decision) {}
        var due = jdbc.sql("""
                SELECT expedition_id, id, decision_id FROM coop_encounters
                WHERE deadline_at <= clock_timestamp() ORDER BY deadline_at, expedition_id, id LIMIT 24""")
                .query((row, index) -> new Due(row.getLong(1), row.getLong(2), row.getLong(3))).list();
        for (var window : due) {
            try {
                locked(window.expedition(), null, run -> applyDecision(run, window.encounter(), window.decision(), null, null));
            } catch (RuntimeException failure) {
                LOG.warn("Co-op timeout could not advance expedition {} encounter {} decision {}", window.expedition(), window.encounter(), window.decision(), failure);
            }
        }
    }

    private HostedCoopExpedition.Decision applyDecision(Run run, long encounter, long decision, Long actor, Object action) {
        var stored = decisions.lock(run.id(), encounter, run.revision()).orElseThrow(CoopService::missing);
        if (!Objects.equals(stored.window(), window(run.authority().encounter(encounter).window()))) {
            throw new IllegalStateException("Co-op replay and durable decision window differ");
        }
        // Any member has the same departure, so a timeout reads the region like a manual action.
        boolean outbreak = cycles.stirs(run.members().getFirst().account(), run.authority().sessionId());
        run.authority().outbreak(outbreak);
        var result = actor == null ? run.authority().expire(encounter, decision, decisions::now)
                : run.authority().decide(actor, encounter, decision, action, decisions::now);
        if (result.outcome().equals("applied")) {
            var next = window(result.encounter().window());
            var event = new HashMap<String, Object>(Map.of("encounter", encounter, "decision", decision,
                    "at", result.decidedAt().toString(), "action", result.action()));
            if (next != null) event.put("next_deadline", next.deadline().toString());
            if (outbreak) event.put("outbreak", true);
            decisions.resolve(stored, result.source(), event, next);
            if (next == null) {
                var linked = run.authority().linkedEncounter(encounter);
                if (linked != null) decisions.endLinkedEncounter(run.id(), linked.id());
            }
            for (var member : run.members()) {
                if (!Objects.equals(run.authority().dangerEncounter(member.account()), encounter)) {
                    bounties.signal(run.id(), run.revision() + 1, member.account(), encounter, "withdraw", null);
                }
            }
            settleCompleted(run, encounter);
        }
        return result;
    }

    private void settleCompleted(Run run, Long encounter) {
        for (var member : run.members()) {
            var completion = run.authority().completion(member.account());
            if (completion == null || !jdbc.sql("""
                    SELECT released_at IS NULL FROM coop_expedition_members WHERE expedition_id = ? AND account_id = ?""")
                    .params(run.id(), member.account()).query(Boolean.class).single()) continue;
            jdbc.sql("""
                    INSERT INTO coop_company_settlements (expedition_id, encounter_id, account_id, after_seq, effect)
                    VALUES (?, ?, ?, ?, ?::jsonb)""")
                    .param(run.id()).param(encounter).param(member.account()).param(member.sequence())
                    .param(ContentJson.write(completion.effect())).update();
            journal.settle(run.id(),member.account(),completion.receipt());
            settlements.project(member.account(), Map.of("session_id", completion.effect().get("session"),
                    "view", Map.of("settlement", completion.receipt())), run.id(),
                    run.authority().mineralSources(member.account(), completion.receipt()),
                    run.authority().journeys(member.account()), run.authority().bossAt());
            String session = (String) completion.effect().get("session");
            var origin = run.authority().recoveryOrigin(member.account());
            if (origin != null) recovery.open(member.account(), session, run.id(), run.version(), origin);
            for (var transfer : run.authority().claimedGear(member.account())) {
                recovery.settleLoot(run.id(), session, member.sequence(), transfer, run.authority().keepsClaim(member.account(), transfer));
            }
            jdbc.sql("UPDATE coop_expedition_members SET released_at = clock_timestamp() WHERE expedition_id = ? AND account_id = ?")
                    .params(run.id(), member.account()).update();
        }
        int settled = jdbc.sql("""
                UPDATE coop_expeditions SET phase = 'settled' WHERE id = ? AND phase = 'exploring' AND NOT EXISTS
                (SELECT 1 FROM coop_expedition_members WHERE expedition_id = ? AND released_at IS NULL)""")
                .params(run.id(), run.id()).update();
        if (settled == 1) recovery.startCoopWindows(run.id());
    }

    private static CoopDecisionStore.Window window(HostedCoopExpedition.Window window) {
        return window == null ? null : new CoopDecisionStore.Window(window.decision(), window.battleSequence(),
                window.actor(), window.owner(), window.deadline());
    }

    private <T> T locked(long id, Long actor, Function<Run, T> apply) {
        var members = participants(id, actor);
        return commands.withLockedAccounts("expedition", members.stream().map(Member::account).toList(), sequences -> {
            decisions.lockExpedition(id).orElseThrow(CoopService::missing);
            return apply.apply(load(id, members, true));
        });
    }

    private void keep(long id, long revision, HostedCoopExpedition authority) {
        if (kept.size() >= MAX_KEPT) kept.clear();
        // A slower read of an older revision never replaces a newer authority.
        kept.merge(id, new Kept(revision, authority), (old, fresh) -> fresh.revision() >= old.revision() ? fresh : old);
    }

    private List<Member> participants(long id, Long actor) {
        var members = jdbc.sql("""
                SELECT account_id, roster::text, account_after_seq, account_effect_id FROM coop_expedition_members
                WHERE expedition_id = ? ORDER BY account_id""")
                .param(id).query((row, index) -> new Member(row.getLong(1), ((List<?>) ContentJson.read(row.getString(2)))
                        .stream().map(String.class::cast).toList(), row.getLong(3), row.getLong(4))).list();
        if (members.size() < 2 || members.size() > HostedCoopExpedition.MAX_ACCOUNTS || actor != null && members.stream().noneMatch(member -> member.account() == actor)) throw missing();
        return members;
    }

    private Run load(long id, List<Member> members) {
        return load(id, members, false);
    }

    /**
     * A write replays the whole log, exactly as before #505: its live step then changes that object, which is never
     * kept. A read takes the kept replay (if any) and replays only the events written since, then the caller keeps it.
     */
    private Run load(long id, List<Member> members, boolean forWrite) {
        var header = jdbc.sql("SELECT sanctuary_party_id, content_version, layout_seed, revision, pinned_inputs::text FROM coop_expeditions WHERE id = ?")
                .param(id).query((row, index) -> new Header(row.getLong(1), row.getInt(2), row.getInt(3), row.getLong(4),
                        (Map<?, ?>) ContentJson.read(row.getString(5)))).optional().orElseThrow(CoopService::missing);
        long revision = header.revision();
        Kept reuse = forWrite ? null : kept.remove(id);
        HostedCoopExpedition authority;
        if (reuse != null && reuse.revision() <= revision) {
            authority = replay(reuse.authority(), id, reuse.revision(), revision);
            if (verifyKept) verify(id, authority, replay(rebuild(members, header), id, 0, revision), members);
        } else {
            authority = replay(rebuild(members, header), id, 0, revision);
        }
        return new Run(id, header.version(), revision, members, authority);
    }

    /** Test stacks: a kept authority must show both players exactly what a full replay shows. */
    private void verify(long id, HostedCoopExpedition reused, HostedCoopExpedition rebuilt, List<Member> members) {
        Instant at = Instant.now(); // one instant for both views; reads may run outside a transaction
        for (var member : members) {
            if (!reused.view(member.account(), at).equals(rebuilt.view(member.account(), at))) {
                throw new IllegalStateException("Kept co-op authority for expedition " + id + " differs from its replay");
            }
        }
    }

    /** Applies the recorded events after {@code after} up to {@code upTo}, in order. */
    private HostedCoopExpedition replay(HostedCoopExpedition authority, long id, long after, long upTo) {
        for (var row : decisions.replay(id, after, upTo)) {
            var body = (Map<?, ?>) ContentJson.read(row.event());
            Instant at = Instant.parse((String) body.get("at"));
            if (row.source().equals("exploration")) {
                authority.explore((long) body.get("account"), (Map<?, ?>) body.get("action"), at, Boolean.TRUE.equals(body.get("outbreak")));
            } else {
                Instant deadline = body.get("next_deadline") instanceof String next ? Instant.parse(next) : null;
                authority.outbreak(Boolean.TRUE.equals(body.get("outbreak")));
                authority.replay((long) body.get("encounter"), (long) body.get("decision"), row.source(), body.get("action"), at, deadline);
            }
        }
        return authority;
    }

    /** The authority as embarked, before any recorded event. */
    private HostedCoopExpedition rebuild(List<Member> members, Header header) {
        var pinned = header.pinned();
        boolean recoveryEnabled = Boolean.TRUE.equals(pinned.get("recovery_v1"));
        String session = recoveryEnabled ? (String) pinned.get("session_id") : "coop-party-" + header.party();
        var authority = authority(session, header.version(), header.seed(), members,
                (String) pinned.get("scenario"), (String) pinned.get("difficulty"), pinned.get("modifier"), recoveryEnabled,
                (Boolean) pinned.get("dust_drop_v1"), pinned.get("layout_version") instanceof Number layout ? layout.intValue() : 4,
                pinned.get("embarked_at_ms") instanceof Number clock ? clock.longValue() : 0,
                pinned.get("layout_variant") instanceof Number variant ? variant.intValue() : null,
                pinned.containsKey("forge_supplies_v1"));
        if (pinned.get("mineral_odd_v1") instanceof Map<?, ?> turns) authority.enableMining(turns);
        if (Boolean.TRUE.equals(pinned.get("split_well"))) authority.enableSplitWell(Well.PLANS);
        if (Boolean.TRUE.equals(pinned.get("living_fights"))) authority.enableLivingFights();
        if (Boolean.TRUE.equals(pinned.get("deployment"))) authority.enableDeployment();
        if (Boolean.TRUE.equals(pinned.get("boss_raid"))) authority.enableRaids();
        if (pinned.get("raid_prize") instanceof Map<?,?> prize) authority.enableRaidRewards(prize);
        if (pinned.get("bond_relief") instanceof Map<?,?> pairs) authority.enableBonds(pairs);
        if (pinned.get("canto_roles") instanceof Map<?,?> roles) authority.enableCanto(roles);
        if (pinned.get("preferred") instanceof Map<?, ?> pairs) authority.setPreferred(pairs);
        if (pinned.get("forge_supplies_v1") instanceof Map<?, ?> supplies) authority.enableForge(supplies);
        return authority;
    }

    private Map<String, Long> mineralTurns(long first, long second) {
        var turns = new HashMap<String, Long>();
        // Embark locks both accounts and neither can already be on an expedition.
        jdbc.sql("""
                SELECT DISTINCT ON (share.key) share.key, share.value::bigint
                  FROM coop_expedition_members a
                  JOIN coop_expedition_members b ON b.expedition_id = a.expedition_id
                  JOIN coop_events e ON e.expedition_id = a.expedition_id
                  CROSS JOIN LATERAL jsonb_each_text(e.event->'mineral_odd') share
                 WHERE a.account_id = ? AND b.account_id = ? AND e.event->'mineral_odd' IS NOT NULL
                 ORDER BY share.key, e.expedition_id DESC, e.revision DESC
                """).params(first, second).query((row, index) -> Map.entry(row.getString(1), row.getLong(2)))
                .list().forEach(entry -> turns.put(entry.getKey(), entry.getValue()));
        return Map.copyOf(turns);
    }

    private HostedCoopExpedition authority(String session, int version, int seed, List<Member> members,
                                           String scenario, String difficulty, Object modifier, boolean recoveryEnabled, Boolean dustDrop, int layoutVersion, long embarkedAt, Integer variant, boolean forgeEnabled) {
        var companies = members.stream().map(member -> new HostedCoopExpedition.Company(member.account(),
                expeditions.cooperativeCompany(member.account(), member.sequence(), member.effect(), version), member.roster())).toList();
        try {
            return new HostedCoopExpedition(session, companies, scenario, difficulty, seed, modifier, recoveryEnabled, dustDrop, layoutVersion, embarkedAt, variant, forgeEnabled);
        } catch (IOException unavailable) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "coop_unavailable", "Pinned expedition content is unavailable.");
        }
    }

    private Map<String, Object> response(Run run, long actor, List<Map<String, Object>> events) {
        Instant now = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
        var response = new HashMap<>(run.authority().view(actor, now));
        response.put("status", "expedition");
        response.put("account", Long.toString(actor));
        response.put("expedition_id", Long.toString(run.id()));
        response.put("revision", run.revision());
        response.put("events", events);
        Long danger = run.authority().dangerEncounter(actor);
        if (danger != null) {
            response.put("assistance_available", true);
            long partner = run.authority().partner(actor);
            if (run.authority().earlyExtractionAvailable(partner)) {
                bounties.offer(run.id(), run.revision(), partner, actor, danger, now)
                        .ifPresent(token -> response.put("extraction_offer", token));
            }
        }
        if (response.get("deadline_at") instanceof String at) {
            response.put("remaining_ms", Math.max(0, Instant.parse(at).toEpochMilli() - now.toEpochMilli()));
        }
        return Map.copyOf(response);
    }

    private static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND, "coop_not_found", "No co-op resource is available."); }
    private static ApiException conflict(String reason) { return new ApiException(HttpStatus.CONFLICT, "coop_" + reason, "The co-op request could not advance."); }
}
