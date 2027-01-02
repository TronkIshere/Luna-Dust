package lunadust.server.coop;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lunadust.content.ContentJson;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Persists preselection and reserves both accounts in the same authoritative embark transaction. */
final class CoopEmbarkStore {
    record Party(long id, long leader, List<Long> members) {
        Party { members = List.copyOf(members); }
    }

    record Choice(long account, List<String> roster, List<?> supplies, List<String> preferred) {
        Choice { roster = List.copyOf(roster); preferred = List.copyOf(preferred); }
        Choice(long account, List<String> roster, List<?> supplies) { this(account, roster, supplies, roster); }
    }

    record Boundary(long sequence, long effect) {}

    private final JdbcClient jdbc;

    CoopEmbarkStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Reads identity without granting authority. Embark rechecks the same party and members under locks. */
    Optional<Long> formingParty(long account) {
        return jdbc.sql("""
                SELECT p.id FROM parties p JOIN party_members m ON m.party_id = p.id
                WHERE m.account_id = ? AND m.left_at IS NULL AND p.status = 'forming'""")
                .param(account).query(Long.class).optional();
    }

    Optional<Party> lockParty(long party) {
        requireTransaction();
        return party(party, " FOR UPDATE");
    }

    Optional<Party> party(long party) { return party(party, ""); }

    private Optional<Party> party(long party, String lock) {
        return jdbc.sql("SELECT leader_account_id FROM parties WHERE id = ? AND status = 'forming'" + lock)
                .param(party).query(Long.class).optional().map(leader -> new Party(party, leader,
                        jdbc.sql("SELECT account_id FROM party_members WHERE party_id = ? AND left_at IS NULL ORDER BY account_id" + lock)
                                .param(party).query(Long.class).list()));
    }

    void saveChoice(Party locked, Choice choice) {
        requireTransaction();
        if (!locked.members().contains(choice.account()) || !List.of(2, 4).contains(choice.roster().size())
                || choice.roster().stream().distinct().count() != choice.roster().size()
                || choice.preferred().size() != 2 || choice.preferred().stream().distinct().count() != 2
                || !choice.roster().containsAll(choice.preferred())) {
            throw new IllegalArgumentException("Select two distinct members for an account in the forming party");
        }
        jdbc.sql("""
                INSERT INTO coop_roster_choices (party_id, account_id, roster, packed_supplies, preferred) VALUES (?, ?, ?::jsonb, ?::jsonb, ?::jsonb)
                ON CONFLICT (party_id, account_id) DO UPDATE SET roster = EXCLUDED.roster, preferred = EXCLUDED.preferred, packed_supplies = EXCLUDED.packed_supplies""")
                .params(locked.id(), choice.account(), ContentJson.write(choice.roster()), ContentJson.write(choice.supplies()), ContentJson.write(choice.preferred())).update();
    }

    List<Choice> choices(Party locked) {
        return jdbc.sql("""
                SELECT c.account_id, c.roster::text, coalesce(c.packed_supplies::text, 'null'), coalesce(c.preferred,c.roster)::text FROM coop_roster_choices c JOIN party_members m
                ON m.party_id = c.party_id AND m.account_id = c.account_id
                WHERE c.party_id = ? AND m.left_at IS NULL ORDER BY c.account_id""")
                .param(locked.id()).query((row, index) -> new Choice(row.getLong(1), ((List<?>) ContentJson.read(row.getString(2)))
                        .stream().map(String.class::cast).toList(), (List<?>) ContentJson.read(row.getString(3)),
                        ((List<?>) ContentJson.read(row.getString(4))).stream().map(String.class::cast).toList())).list();
    }

    /** Called after both company stream locks are held and both prepared rosters pass the real rules capacity check. */
    long embark(Party locked, long requestingAccount, int packVersion, int seed, Map<String, Object> pinned,
                List<Choice> validated, Map<Long, Boundary> boundaries) {
        requireTransaction();
        if (requestingAccount != locked.leader() || locked.members().size() < 2
                || locked.members().size() > lunadust.runtime.HostedCoopExpedition.MAX_ACCOUNTS
                || !validated.stream().map(Choice::account).sorted().toList().equals(locked.members())
                || !boundaries.keySet().containsAll(locked.members())) {
            throw new IllegalArgumentException("Only a leader with validated rosters can embark");
        }
        long run = jdbc.sql("""
                INSERT INTO coop_expeditions (sanctuary_party_id, content_version, layout_seed, pinned_inputs)
                VALUES (?, ?, ?, ?::jsonb) RETURNING id""")
                .params(locked.id(), packVersion, seed, ContentJson.write(pinned)).query(Long.class).single();
        for (var choice : validated) {
            var before = boundaries.get(choice.account());
            jdbc.sql("""
                    INSERT INTO coop_expedition_members (expedition_id, account_id, roster, account_after_seq, account_effect_id)
                    VALUES (?, ?, ?::jsonb, ?, ?)""")
                    .params(run, choice.account(), ContentJson.write(choice.roster()), before.sequence(), before.effect()).update();
        }
        int embarked = jdbc.sql("UPDATE parties SET status = 'embarked', embarked_at = clock_timestamp() WHERE id = ? AND status = 'forming'")
                .param(locked.id()).update();
        if (embarked != 1) throw new IllegalStateException("Forming party changed under its row lock");
        return run;
    }

    Optional<Long> active(long account) {
        return jdbc.sql("SELECT expedition_id FROM coop_expedition_members WHERE account_id = ? AND released_at IS NULL")
                .param(account).query(Long.class).optional();
    }

    private static void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Co-op embark writes require an active transaction");
        }
    }
}
