package lunadust.server.coop;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedBountyDuel;
import lunadust.runtime.HostedCoopExpedition;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.sanctuary.Sanctuary;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public final class BountyHunts {
    private static final int AWARD = 40;
    private static final int BUDGET = 240;
    private static final int DECISION_SECONDS = 30;

    private final JdbcClient jdbc;
    private final SequencedCommands commands;
    private final Expeditions expeditions;
    private final Sanctuary sanctuary;
    private final Ledger ledger;
    private final SecureRandom seeds = new SecureRandom();

    private record Hunt(long id, long contract, long hunter, long wanted, int version, int seed,
                        List<String> hunterRoster, List<String> wantedRoster, long hunterSeq, long wantedSeq,
                        long hunterEffect, long wantedEffect, long revision, Instant deadline, String state) {}
    private record Action(long account, Object command) {}

    BountyHunts(JdbcClient jdbc, SequencedCommands commands, Expeditions expeditions, Sanctuary sanctuary, Ledger ledger) {
        this.jdbc = jdbc;
        this.commands = commands;
        this.expeditions = expeditions;
        this.sanctuary = sanctuary;
        this.ledger = ledger;
    }

    Map<String, Object> board(long account) {
        var statuses = jdbc.sql("""
                SELECT c.id, c.wanted, c.recorded_at,
                    EXISTS (SELECT 1 FROM bounty_hunt_presence p JOIN sanctuary_presence s ON s.account_id = p.account_id
                        WHERE p.account_id = c.wanted AND p.until_at > clock_timestamp() AND p.sanctuary_visit = s.trade_visit
                        AND s.seen_at > clock_timestamp() - make_interval(secs => ?)),
                    EXISTS (SELECT 1 FROM bounty_hunts h WHERE h.contract_id = c.id AND h.state = 'active' AND h.deadline_at > clock_timestamp()),
                    EXISTS (SELECT 1 FROM bounty_payouts p
                        WHERE LEAST(p.account_id, p.victim_account_id) = LEAST(?, c.wanted)
                        AND GREATEST(p.account_id, p.victim_account_id) = GREATEST(?, c.wanted)
                        AND p.utc_day = (clock_timestamp() AT TIME ZONE 'UTC')::date)
                FROM bounty_contracts c WHERE NOT EXISTS (SELECT 1 FROM bounty_payouts x WHERE x.contract_id = c.id)
                ORDER BY c.id DESC LIMIT 40""").params(Sanctuary.TIMEOUT_SECONDS, account, account)
                .query((rs, row) -> Map.of("id", Long.toString(rs.getLong(1)),
                "wanted", Long.toString(rs.getLong(2)), "created_at", rs.getObject(3, OffsetDateTime.class).toInstant().toString(),
                "wanted_ready", rs.getBoolean(4), "claimed", rs.getBoolean(5), "pair_paid_today", rs.getBoolean(6))).list();
        var current = jdbc.sql("""
                SELECT id FROM bounty_hunts WHERE (hunter = ? OR wanted = ?) AND state = 'active'
                AND deadline_at > clock_timestamp() ORDER BY id DESC LIMIT 1""").params(account, account).query(Long.class).optional();
        int available = jdbc.sql("SELECT remaining_gold FROM bounty_budget WHERE version = 1").query(Integer.class).single();
        return Map.of("contracts", statuses, "in_hunt_area", sanctuary.currentVisit(account).map(visit -> !roster(account, visit).isEmpty()).orElse(false),
                "hunt_id", current.map(String::valueOf).orElse(""), "reward_ld", 0, "reward_gold", AWARD, "budget_available", available >= AWARD);
    }

    /** Resolve the exact unpaid contract cited by a Quest Board paper, independently of the recent bounty list. */
    public Optional<QuestBounty> questBounty(String subject) {
        long id;
        try {
            id = Long.parseLong(subject);
        } catch (NumberFormatException invalid) {
            return Optional.empty();
        }
        if (id <= 0 || !Long.toString(id).equals(subject)) return Optional.empty();
        return jdbc.sql("""
                SELECT wanted FROM bounty_contracts c WHERE c.id=?
                AND NOT EXISTS (SELECT 1 FROM bounty_payouts p WHERE p.contract_id=c.id)
                """).param(id).query(String.class).optional().map(target -> new QuestBounty(target, AWARD));
    }

    public record QuestBounty(String target, int rewardGold) {}

    Map<String, Object> optIn(long account, List<String> selected) {
        if (selected.size() != 2 || selected.getFirst().equals(selected.getLast())) throw invalid("invalid_party");
        return commands.withLockedAccount("expedition", account, sequence -> {
            requireAvailable(account, sequence);
            var presence = sanctuary.lockTradePresence(account, account).orElseThrow(() -> conflict("not_in_sanctuary"));
            jdbc.sql("""
                    INSERT INTO bounty_hunt_presence (account_id, sanctuary_visit, roster, until_at)
                    VALUES (?, ?, ?::jsonb, clock_timestamp() + interval '5 minutes')
                    ON CONFLICT (account_id) DO UPDATE SET sanctuary_visit = excluded.sanctuary_visit, roster = excluded.roster, until_at = excluded.until_at""")
                    .params(account, presence.senderVisit(), ContentJson.write(selected)).update();
            return board(account);
        });
    }

    Map<String, Object> optOut(long account) {
        return commands.withLockedAccount("expedition", account, sequence -> {
            if (expeditions.huntActive(account)) throw conflict("hunt_active");
            jdbc.sql("UPDATE bounty_hunt_presence SET until_at = clock_timestamp() WHERE account_id = ?").param(account).update();
            return board(account);
        });
    }

    Map<String, Object> claim(long account, long id) {
        long target = jdbc.sql("SELECT wanted FROM bounty_contracts WHERE id = ?").param(id).query(Long.class).optional()
                .orElseThrow(BountyHunts::missing);
        if (account == target) throw conflict("ineligible_hunt");
        return commands.withLockedAccounts("expedition", account, target, (first, second) -> {
            jdbc.sql("SELECT id FROM bounty_contracts WHERE id = ? FOR UPDATE").param(id).query(Long.class).single();
            requireAvailable(account, first);
            requireAvailable(target, second);
            var presence = sanctuary.lockTradePresence(account, target).orElseThrow(() -> conflict("ineligible_hunt"));
            if (pairPaid(account, target, now())) throw conflict("ineligible_hunt");
            var hunterRoster = roster(account, presence.senderVisit());
            var wantedRoster = roster(target, presence.recipientVisit());
            if (hunterRoster.isEmpty() || wantedRoster.isEmpty()) throw conflict("ineligible_hunt");
            if (jdbc.sql("SELECT EXISTS (SELECT 1 FROM bounty_payouts WHERE contract_id = ?)")
                    .param(id).query(Boolean.class).single()) throw conflict("contract_paid");
            if (jdbc.sql("SELECT remaining_gold FROM bounty_budget WHERE version = 1").query(Integer.class).single() < AWARD) {
                throw conflict("bounty_budget_exhausted");
            }
            jdbc.sql("UPDATE bounty_hunts SET state = 'expired', deadline_at = NULL WHERE contract_id = ? AND state = 'active' AND deadline_at <= clock_timestamp()")
                    .param(id).update();
            int version = expeditions.cooperativeVersion();
            int seed = seeds.nextInt();
            long hunterEffect = expeditions.cooperativeEffect(account, first);
            long wantedEffect = expeditions.cooperativeEffect(target, second);
            Instant deadline = now().plusSeconds(DECISION_SECONDS);
            long hunt = jdbc.sql("""
                    INSERT INTO bounty_hunts (contract_id, hunter, wanted, pack_version, seed, hunter_roster, wanted_roster,
                        hunter_after_seq, wanted_after_seq, hunter_effect, wanted_effect, deadline_at)
                    VALUES (?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?, ?, ?, ?) RETURNING id""")
                    .params(id, account, target, version, seed, ContentJson.write(hunterRoster), ContentJson.write(wantedRoster),
                            first, second, hunterEffect, wantedEffect, utc(deadline)).query(Long.class).single();
            var started = match(account, hunt, true);
            return view(started, account, duel(started), List.of());
        });
    }

    Map<String, Object> current(long account, long id) {
        var hunt = match(account, id, false);
        return view(hunt, account, duel(hunt), List.of());
    }

    Map<String, Object> decide(long account, long id, long revision, Object action) {
        var identity = match(account, id, false);
        return commands.withLockedAccounts("expedition", identity.hunter(), identity.wanted(), (first, second) -> {
            var hunt = match(account, id, true);
            if (hunt.revision() != revision) throw conflict("stale_revision");
            var duel = duel(hunt);
            Instant now = now();
            if (!hunt.state().equals("active")) return view(hunt, account, duel, List.of());
            if (!now.isBefore(hunt.deadline())) {
                expire(hunt.id());
                return view(match(account, id, false), account, duel, List.of());
            }
            var events = duel.decide(account, action);
            String outcome = duel.outcome();
            long next = revision + 1;
            jdbc.sql("INSERT INTO bounty_hunt_actions (hunt_id, revision, actor, command) VALUES (?, ?, ?, ?::jsonb)")
                    .params(id, next, account, ContentJson.write(action)).update();
            jdbc.sql("UPDATE bounty_hunts SET revision = ?, state = ?, deadline_at = ? WHERE id = ?")
                    .params(next, outcome, outcome.equals("active") ? utc(now().plusSeconds(DECISION_SECONDS)) : null, id).update();
            if (outcome.equals("hunter_won")) pay(hunt, first, now);
            return view(match(account, id, false), account, duel, events);
        });
    }

    @Scheduled(fixedDelay = 4000)
    void expireDue() {
        jdbc.sql("UPDATE bounty_hunts SET state = 'expired', deadline_at = NULL WHERE state = 'active' AND deadline_at <= clock_timestamp()").update();
    }

    private void expire(long id) {
        jdbc.sql("UPDATE bounty_hunts SET state = 'expired', deadline_at = NULL WHERE id = ? AND state = 'active'").param(id).update();
    }

    private void pay(Hunt hunt, long afterSequence, Instant now) {
        if (pairPaid(hunt.hunter(), hunt.wanted(), now)) return;
        if (jdbc.sql("UPDATE bounty_budget SET remaining_gold = remaining_gold - ? WHERE version = 1 AND remaining_gold >= ?")
                .params(AWARD, AWARD).update() == 0) return;
        long emission = ledger.open("system:gold-emission", "system", null, "gold");
        long reserve = ledger.open("system:gold-bounty-budget", "system", null, "gold");
        long player = ledger.open("player:gold:" + hunt.hunter(), "player", hunt.hunter(), "gold");
        ledger.post("gold:bounty:budget:1", "Reserve the gold bounty budget", List.of(new Ledger.Leg(emission, -BUDGET), new Ledger.Leg(reserve, BUDGET)));
        long tx = ledger.post("bounty:contract:" + hunt.contract(), "Verified bounty hunt " + hunt.id(),
                List.of(new Ledger.Leg(reserve, -AWARD), new Ledger.Leg(player, AWARD)));
        jdbc.sql("""
                INSERT INTO bounty_payouts (contract_id, hunt_id, account_id, after_seq, victim_account_id, utc_day, amount, ledger_tx,currency)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'gold')""").params(hunt.contract(), hunt.id(), hunt.hunter(), afterSequence,
                hunt.wanted(), utcDay(now), AWARD, tx).update();
    }

    private boolean pairPaid(long one, long two, Instant now) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM bounty_payouts WHERE LEAST(account_id, victim_account_id) = ?
                    AND GREATEST(account_id, victim_account_id) = ? AND utc_day = ?)""")
                .params(Math.min(one, two), Math.max(one, two), utcDay(now)).query(Boolean.class).single();
    }

    private void requireAvailable(long account, long sequence) {
        if (expeditions.huntActive(account) || expeditions.cooperativeActive(account)
                || expeditions.detachedCompany(account, sequence).hasActiveRun()) throw conflict("expedition_active");
    }

    private Hunt match(long account, long id, boolean lock) {
        return jdbc.sql("""
                SELECT id, contract_id, hunter, wanted, pack_version, seed, hunter_roster::text, wanted_roster::text,
                    hunter_after_seq, wanted_after_seq, hunter_effect, wanted_effect, revision, deadline_at, state
                FROM bounty_hunts WHERE id = ? AND (hunter = ? OR wanted = ?)""" + (lock ? " FOR UPDATE" : ""))
                .params(id, account, account).query((rs, row) -> {
                    var deadline = rs.getObject(14, OffsetDateTime.class);
                    return new Hunt(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getInt(5), rs.getInt(6),
                            strings(rs.getString(7)), strings(rs.getString(8)), rs.getLong(9), rs.getLong(10), rs.getLong(11),
                            rs.getLong(12), rs.getLong(13), deadline == null ? null : deadline.toInstant(), rs.getString(15));
                }).optional().orElseThrow(BountyHunts::missing);
    }

    private HostedBountyDuel duel(Hunt hunt) {
        var hunter = new HostedCoopExpedition.Company(hunt.hunter(), expeditions.cooperativeCompany(hunt.hunter(), hunt.hunterSeq(),
                hunt.hunterEffect(), hunt.version()), hunt.hunterRoster());
        var wanted = new HostedCoopExpedition.Company(hunt.wanted(), expeditions.cooperativeCompany(hunt.wanted(), hunt.wantedSeq(),
                hunt.wantedEffect(), hunt.version()), hunt.wantedRoster());
        try {
            var duel = new HostedBountyDuel("bounty-" + hunt.id(), hunt.seed(), hunter, wanted);
            var actions = jdbc.sql("SELECT actor, command::text FROM bounty_hunt_actions WHERE hunt_id = ? AND revision <= ? ORDER BY revision")
                    .params(hunt.id(), hunt.revision()).query((rs, row) -> new Action(rs.getLong(1), ContentJson.read(rs.getString(2)))).list();
            if (actions.size() != hunt.revision()) throw new IllegalStateException("Published hunt revision is incomplete");
            for (var action : actions) duel.decide(action.account(), action.command());
            return duel;
        } catch (IOException failure) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "hunt_unavailable", "The pinned hunt is unavailable.");
        }
    }

    private Map<String, Object> view(Hunt hunt, long account, HostedBountyDuel duel, List<Map<String, Object>> events) {
        long remaining = hunt.deadline() == null ? 0 : Math.max(0, hunt.deadline().toEpochMilli() - now().toEpochMilli());
        String state = hunt.state().equals("active") && remaining == 0 ? "expired" : hunt.state();
        var panel = state.equals("active") ? duel.view(account) : Map.of("type", "complete", "outcome", state);
        var payout = jdbc.sql("SELECT amount,currency FROM bounty_payouts WHERE hunt_id = ? AND account_id = ?")
                .params(hunt.id(), account).query().listOfRows().stream().findFirst().orElse(Map.of());
        return Map.of("id", Long.toString(hunt.id()), "account", Long.toString(account), "revision", hunt.revision(), "state", state,
                "turn_owner", state.equals("active") ? Long.toString(duel.owner()) : "", "remaining_ms", remaining,
                "payout_ld", "luna_dust".equals(payout.get("currency")) ? payout.get("amount") : 0,
                "payout_gold", "gold".equals(payout.get("currency")) ? payout.get("amount") : 0, "view", panel, "events", events);
    }

    private List<String> roster(long account, long visit) {
        return jdbc.sql("SELECT roster::text FROM bounty_hunt_presence WHERE account_id = ? AND sanctuary_visit = ? AND until_at > clock_timestamp()")
                .params(account, visit).query(String.class).optional().map(BountyHunts::strings).orElse(List.of());
    }

    private Instant now() { return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant(); }
    private static OffsetDateTime utc(Instant time) { return OffsetDateTime.ofInstant(time, ZoneOffset.UTC); }
    private static LocalDate utcDay(Instant now) { return utc(now).toLocalDate(); }
    private static List<String> strings(String list) { return ((List<?>) ContentJson.read(list)).stream().map(String.class::cast).toList(); }
    private static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND, "hunt_unavailable", "No hunt is available."); }
    private static ApiException conflict(String code) { return new ApiException(HttpStatus.CONFLICT, code, "This hunt action is unavailable."); }
    private static ApiException invalid(String code) { return new ApiException(HttpStatus.BAD_REQUEST, code, "Invalid hunt details."); }
}
