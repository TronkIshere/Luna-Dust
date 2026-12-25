package lunadust.server.sanctuary;

import java.util.Optional;
import lunadust.server.web.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** A forming party's row is the seat lock for direct invitations and board applications. */
@Component
final class PartySeats {
    static final int CAPACITY = lunadust.runtime.HostedCoopExpedition.MAX_ACCOUNTS;

    record Party(long id, long leader) {}
    private final JdbcClient jdbc;

    PartySeats(JdbcClient jdbc) { this.jdbc = jdbc; }

    Optional<Long> membership(long actor) {
        return jdbc.sql("SELECT party_id FROM party_members WHERE account_id = ? AND left_at IS NULL")
                .param(actor).query(Long.class).optional();
    }

    Party lock(long id) {
        return jdbc.sql("SELECT leader_account_id FROM parties WHERE id = ? AND status = 'forming' FOR UPDATE")
                .param(id).query(Long.class).optional().map(leader -> new Party(id, leader))
                .orElseThrow(() -> conflict("party_closed", "This party is no longer forming."));
    }

    long create(long actor) {
        requireFree(actor);
        long id = jdbc.sql("INSERT INTO parties (leader_account_id) VALUES (?) RETURNING id")
                .param(actor).query(Long.class).single();
        member(id, actor);
        return id;
    }

    void requireFree(long actor) {
        if (membership(actor).isPresent()) throw conflict("already_in_party", "You are already in a party.");
    }

    int members(long party) {
        return jdbc.sql("SELECT count(*) FROM party_members WHERE party_id = ? AND left_at IS NULL")
                .param(party).query(Integer.class).single();
    }

    int openSeats(long party) {
        return Math.max(0, CAPACITY - members(party) - holds(party));
    }

    int holds(long party) {
        return jdbc.sql("""
                SELECT count(*) FROM quest_party_applications a JOIN quest_board_posts p ON p.id = a.paper_id
                WHERE a.party_id = ? AND a.state = 'held' AND a.deadline_at > statement_timestamp()
                AND p.status = 'open' AND p.expires_at > statement_timestamp()
                """).param(party).query(Integer.class).single();
    }

    void join(Party party, long actor, Long ownHold) {
        requireFree(actor);
        if (ownHold == null && openSeats(party.id()) == 0 || members(party.id()) >= CAPACITY) {
            throw conflict("party_full", "The party has no available seat.");
        }
        member(party.id(), actor);
        jdbc.sql("""
                UPDATE quest_party_applications SET state = 'withdrawn', deadline_at = NULL
                WHERE account_id = ? AND state IN ('pending', 'held') AND (?::bigint IS NULL OR id <> ?)
                """).param(actor).param(ownHold).param(ownHold).update();
    }

    private void member(long party, long actor) {
        try {
            jdbc.sql("""
                    INSERT INTO party_members (party_id, account_id) VALUES (?, ?)
                    ON CONFLICT (party_id, account_id) DO UPDATE SET left_at = NULL, joined_at = clock_timestamp()
                    """).params(party, actor).update();
        } catch (DuplicateKeyException ex) {
            throw conflict("already_in_party", "You already joined another party.");
        }
    }

    static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
