package lunadust.server.sanctuary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lunadust.server.audit.AuditLog;
import lunadust.server.social.Social;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Shared Sanctuary (#307, ADR-01 A, ADR-09): the server owns every position. A client only proposes its own next
 * position with a rising {@code seq}; the server ignores stale or duplicate seqs, keeps the result inside the area and
 * limits it to {@link #MAX_SPEED}. Presence is one row per account, so a reconnect replaces it and never duplicates it;
 * it expires {@link #TIMEOUT_SECONDS} after the last contact. The Sanctuary has no combat: nothing here starts one.
 * Invitations form a party of two (leader = inviter) that embarks on a campaign expedition together.
 */
@Service
public class Sanctuary {

    public static final int WIDTH = 384;
    public static final int HEIGHT = 224;
    /** Pixels per second: above the client's run speed (123) so honest clients are never clamped. */
    static final int MAX_SPEED = 140;
    /** Extra pixels for request jitter, earned over one poll interval so a burst of moves cannot add it up. */
    static final int SLACK = 24;
    static final double POLL_SECONDS = 0.2;
    public static final int TIMEOUT_SECONDS = 15;
    private static final String PRESENT = "seen_at > now() - make_interval(secs => " + TIMEOUT_SECONDS + ")";
    private static final String LIVE = "seen_at > clock_timestamp() - make_interval(secs => " + TIMEOUT_SECONDS + ")";

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final AuditLog audit;
    private final PartySeats seats;
    private final Social social;

    Sanctuary(JdbcClient jdbc, TransactionTemplate tx, AuditLog audit, PartySeats seats, Social social) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.audit = audit;
        this.seats = seats;
        this.social = social;
    }

    /** Enters or re-enters: a present account keeps its position, an absent one starts at its spawn point. */
    public Map<String, Object> enter(long account) {
        int x = WIDTH / 2 + (int) (account % 7 - 3) * 24;
        jdbc.sql("INSERT INTO sanctuary_presence (account_id, x, y) VALUES (?, ?, ?) ON CONFLICT (account_id) DO UPDATE SET "
                        + "x = CASE WHEN sanctuary_presence." + LIVE + " THEN sanctuary_presence.x ELSE EXCLUDED.x END, "
                        + "y = CASE WHEN sanctuary_presence." + LIVE + " THEN sanctuary_presence.y ELSE EXCLUDED.y END, "
                        + "trade_visit = sanctuary_presence.trade_visit + CASE WHEN sanctuary_presence." + LIVE + " THEN 0 ELSE 1 END, "
                        + "moved_at = clock_timestamp(), seen_at = clock_timestamp()")
                .params(account, x, HEIGHT / 2).update();
        return snapshot(account);
    }

    public Map<String, Object> leave(long account) {
        jdbc.sql("UPDATE sanctuary_presence SET seen_at = '-infinity' WHERE account_id = ?").param(account).update();
        return snapshot(account);
    }

    public record TradePresence(long senderVisit, long recipientVisit) {}

    public boolean readyForDeparture(long party, List<Long> accounts) {
        return seats.holds(party) == 0 && jdbc.sql("SELECT account_id FROM sanctuary_presence "
                + "WHERE account_id IN (:members) AND " + LIVE + " ORDER BY account_id FOR UPDATE")
                .param("members", accounts).query(Long.class).list().equals(accounts);
    }

    public Optional<Long> currentVisit(long account) {
        return jdbc.sql("SELECT trade_visit FROM sanctuary_presence WHERE account_id = ? AND " + LIVE)
                .param(account).query(Long.class).optional();
    }

    /** Trade callers hold a transaction. A visit stays valid only while its presence is continuous. */
    public Optional<TradePresence> lockTradePresence(long sender, long recipient) {
        jdbc.sql("SELECT account_id FROM sanctuary_presence WHERE account_id IN (?, ?) ORDER BY account_id FOR UPDATE")
                .params(sender, recipient).query(Long.class).list();
        return jdbc.sql("SELECT sender.trade_visit, recipient.trade_visit FROM sanctuary_presence sender"
                        + " CROSS JOIN sanctuary_presence recipient WHERE sender.account_id = ? AND recipient.account_id = ?"
                        + " AND sender." + LIVE + " AND recipient." + LIVE)
                .params(sender, recipient).query((row, index) -> new TradePresence(row.getLong(1), row.getLong(2))).optional();
    }

    /** Applies the caller's own proposed position at {@code seq}; a seq at or below the last one changes nothing. */
    public Map<String, Object> move(long account, long seq, int toX, int toY) {
        return tx.execute(s -> {
            record Row(int x, int y, long seq, double elapsed) {}
            Row row = jdbc.sql("SELECT x, y, seq, extract(epoch FROM now() - moved_at) FROM sanctuary_presence "
                            + "WHERE account_id = ? AND " + PRESENT + " FOR UPDATE").param(account)
                    .query((rs, n) -> new Row(rs.getInt(1), rs.getInt(2), rs.getLong(3), rs.getDouble(4))).optional()
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "not_in_sanctuary", "Enter the Sanctuary first."));
            if (seq > row.seq()) {
                int[] next = clamp(row.x(), row.y(), toX, toY, row.elapsed());
                jdbc.sql("UPDATE sanctuary_presence SET x = ?, y = ?, seq = ?, moved_at = now(), seen_at = now() WHERE account_id = ?")
                        .params(next[0], next[1], seq, account).update();
            }
            return snapshot(account);
        });
    }

    /** Inside the area, and no farther than the speed limit allows since the last accepted move. */
    static int[] clamp(int x, int y, int toX, int toY, double elapsed) {
        double tx = Math.clamp(toX, 0, WIDTH);
        double ty = Math.clamp(toY, 0, HEIGHT);
        double distance = Math.hypot(tx - x, ty - y);
        double allowed = MAX_SPEED * Math.clamp(elapsed, 0.0, 1.0) + SLACK * Math.clamp(elapsed / POLL_SECONDS, 0.0, 1.0);
        if (distance > allowed) {
            tx = x + (tx - x) * allowed / distance;
            ty = y + (ty - y) * allowed / distance;
        }
        return new int[] {(int) Math.round(tx), (int) Math.round(ty)};
    }

    /**
     * What the caller may see: every present player's position and seq, the caller's pending invitations and party.
     * Reading counts as contact for a present caller (an idle player stays present while polling).
     */
    // shortcut: one shared instance lists every present player; shard into instances when the population needs it (P7).
    public Map<String, Object> snapshot(long account) {
        jdbc.sql("UPDATE sanctuary_presence SET seen_at = clock_timestamp() WHERE account_id = ? AND " + LIVE).param(account).update();
        // #505: each player's in-game name (empty for an account without a profile) and whether they are a friend.
        List<Map<String, Object>> players = jdbc.sql("SELECT s.account_id, s.x, s.y, s.seq, coalesce(p.display_name, ''), "
                        + "EXISTS (SELECT 1 FROM friendships f WHERE f.status = 'accepted' AND (f.low_account_id, f.high_account_id) "
                        + "= (LEAST(s.account_id, ?), GREATEST(s.account_id, ?))) "
                        + "FROM sanctuary_presence s LEFT JOIN player_profiles p ON p.account_id = s.account_id WHERE s." + PRESENT
                        + " ORDER BY s.account_id").params(account, account)
                .query((rs, n) -> Map.<String, Object>of("account", Long.toString(rs.getLong(1)), "x", rs.getInt(2),
                        "y", rs.getInt(3), "seq", Long.toString(rs.getLong(4)), "name", rs.getString(5), "friend", rs.getBoolean(6))).list();
        List<Map<String, Object>> invitations = jdbc.sql("SELECT i.id, i.from_account_id, i.to_account_id, coalesce(f.display_name, ''), "
                        + "coalesce(t.display_name, '') FROM party_invitations i LEFT JOIN player_profiles f ON f.account_id = i.from_account_id "
                        + "LEFT JOIN player_profiles t ON t.account_id = i.to_account_id "
                        + "WHERE i.status = 'pending' AND (i.from_account_id = ? OR i.to_account_id = ?) ORDER BY i.id").params(account, account)
                .query((rs, n) -> Map.<String, Object>of("id", Long.toString(rs.getLong(1)), "from", Long.toString(rs.getLong(2)),
                        "to", Long.toString(rs.getLong(3)), "from_name", rs.getString(4), "to_name", rs.getString(5))).list();
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("you", Long.toString(account));
        view.put("area", Map.of("width", WIDTH, "height", HEIGHT, "max_speed", MAX_SPEED));
        view.put("players", players);
        view.put("invitations", invitations);
        view.put("party", party(account));
        return view;
    }

    public Map<String, Object> invite(long account, long to) {
        if (to == account) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "You cannot invite yourself.");
        }
        return tx.execute(s -> {
            requirePresent(account, "not_in_sanctuary");
            // #505: a friend can be invited from anywhere; the invitation waits in their friends list. Accepting still
            // needs both players in the Sanctuary.
            if (!social.areFriends(account, to)) requirePresent(to, "player_not_present");
            seats.requireFree(to);
            Long existing = seats.membership(account).orElse(null);
            if (existing != null) {
                var party = seats.lock(existing);
                if (party.leader() != account) throw PartySeats.conflict("not_party_leader", "Only the party leader can invite.");
                if (seats.openSeats(existing) == 0) throw PartySeats.conflict("party_full", "The party has no available seat.");
            }
            jdbc.sql("INSERT INTO party_invitations (from_account_id, to_account_id, party_id) VALUES (?, ?, ?) "
                    + "ON CONFLICT (from_account_id, to_account_id) WHERE status = 'pending' DO NOTHING")
                    .param(account).param(to).param(existing).update();
            long id = jdbc.sql("SELECT id FROM party_invitations WHERE from_account_id = ? AND to_account_id = ? AND status = 'pending'")
                    .params(account, to).query(Long.class).single();
            return Map.of("id", Long.toString(id), "from", Long.toString(account), "to", Long.toString(to), "status", "pending");
        });
    }

    /** {@code accept} and {@code decline} are the invitee's, {@code cancel} the inviter's; anyone else gets 404. */
    public Map<String, Object> respond(long account, long invitation, String action) {
        return tx.execute(s -> {
            record Row(long from, long to, String status, Long party) {}
            Row row = jdbc.sql("SELECT from_account_id, to_account_id, status, party_id FROM party_invitations WHERE id = ? FOR UPDATE")
                    .param(invitation).query((rs, n) -> new Row(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getObject(4, Long.class))).optional()
                    .filter(r -> account == (action.equals("cancel") ? r.from() : r.to()))
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "invitation_not_found", "No such invitation for this account."));
            if (!row.status().equals("pending")) {
                throw new ApiException(HttpStatus.CONFLICT, "invitation_closed", "This invitation was already " + row.status() + ".");
            }
            if (!action.equals("accept")) {
                jdbc.sql("UPDATE party_invitations SET status = ?, resolved_at = now() WHERE id = ?")
                        .params(action.equals("cancel") ? "cancelled" : "declined", invitation).update();
                return Map.of("id", Long.toString(invitation), "status", action.equals("cancel") ? "cancelled" : "declined");
            }
            requirePresent(row.to(), "not_in_sanctuary");
            requirePresent(row.from(), "player_not_present");
            seats.requireFree(row.to());
            long party;
            if (row.party() == null) {
                party = seats.create(row.from());
            } else {
                party = row.party();
                var target = seats.lock(party);
                if (target.leader() != row.from() || !seats.membership(row.from()).filter(row.party()::equals).isPresent())
                    throw PartySeats.conflict("party_changed", "The invitation's party changed.");
            }
            seats.join(seats.lock(party), row.to(), null);
            jdbc.sql("UPDATE party_invitations SET status = 'accepted', party_id = ?, resolved_at = now() WHERE id = ?")
                    .params(party, invitation).update();
            jdbc.sql("""
                    UPDATE party_invitations SET status = 'cancelled', resolved_at = now() WHERE id IN (
                        SELECT id FROM party_invitations WHERE status='pending'
                        AND (from_account_id = ? OR to_account_id IN (?, ?)) FOR UPDATE SKIP LOCKED)
                    """).params(row.to(), row.from(), row.to()).update();
            // A leader can have several outstanding invitations when the first guest accepts.
            jdbc.sql("""
                    UPDATE party_invitations SET party_id = ? WHERE id IN (
                        SELECT id FROM party_invitations WHERE status='pending' AND party_id IS NULL
                        AND from_account_id = ? FOR UPDATE SKIP LOCKED)
                    """).params(party, row.from()).update();
            audit.record(account, "party.formed", "party:" + party, "{\"invitation\":" + invitation + "}");
            return party(account);
        });
    }

    /** The leader embarks the whole party; its members leave the Sanctuary for the campaign expedition. */
    public Map<String, Object> embark(long account) {
        return tx.execute(s -> {
            Map<String, Object> party = requireParty(account);
            if (!party.get("leader").equals(Long.toString(account))) {
                throw new ApiException(HttpStatus.FORBIDDEN, "not_party_leader", "Only the party leader can embark the party.");
            }
            if (party.get("status").equals("forming")) {
                if (((List<?>) party.get("members")).size() < 2
                        || seats.holds(Long.parseLong((String) party.get("id"))) > 0)
                    throw PartySeats.conflict("party_not_ready", "Confirm the party before departure.");
                for (Object member : (List<?>) party.get("members")) {
                    requirePresent(Long.parseLong((String) member), "player_not_present");
                }
                long id = Long.parseLong((String) party.get("id"));
                if (jdbc.sql("SELECT departure_plan IS NOT NULL FROM parties WHERE id=? FOR UPDATE")
                        .param(id).query(Boolean.class).single())
                    throw PartySeats.conflict("party_not_ready","Launch through the prepared expedition.");
                jdbc.sql("UPDATE parties SET status = 'embarked' , embarked_at = now() WHERE id = ?").param(id).update();
                jdbc.sql("UPDATE sanctuary_presence SET seen_at = '-infinity' WHERE account_id IN "
                        + "(SELECT account_id FROM party_members WHERE party_id = ? AND left_at IS NULL)").param(id).update();
                audit.record(account, "party.embarked", "party:" + id);
            }
            return party(account);
        });
    }

    /** A member leaving a larger party releases only their own seat. */
    public Map<String, Object> leaveParty(long account) {
        return tx.execute(s -> {
            var current = requireParty(account);
            long id = Long.parseLong((String) current.get("id"));
            if (((List<?>) current.get("members")).size() > 2
                    && (!current.get("leader").equals(Long.toString(account)) || "embarked".equals(current.get("status")))) {
                jdbc.sql("UPDATE party_members SET left_at = now() WHERE party_id = ? AND account_id = ? AND left_at IS NULL")
                        .params(id, account).update();
                jdbc.sql("DELETE FROM coop_roster_choices WHERE party_id = ? AND account_id = ?").params(id, account).update();
                if (current.get("leader").equals(Long.toString(account))) {
                    jdbc.sql("UPDATE parties SET leader_account_id=(SELECT min(account_id) FROM party_members WHERE party_id=? AND left_at IS NULL) WHERE id=?")
                            .params(id, id).update();
                }
                audit.record(account, "party.left", "party:" + id);
                return Map.of("id", Long.toString(id), "status", "left");
            }
            jdbc.sql("UPDATE party_members SET left_at = now() WHERE party_id = ? AND left_at IS NULL").param(id).update();
            jdbc.sql("UPDATE parties SET status = 'disbanded', disbanded_at = now() WHERE id = ?").param(id).update();
            audit.record(account, "party.disbanded", "party:" + id);
            return Map.of("id", Long.toString(id), "status", "disbanded");
        });
    }

    /** The caller's active party as {id, leader, status, members}, or null. */
    private Map<String, Object> party(long account) {
        record Row(long id, long leader, String status) {}
        return jdbc.sql("SELECT p.id, p.leader_account_id, p.status FROM parties p JOIN party_members m ON m.party_id = p.id "
                        + "WHERE m.account_id = ? AND m.left_at IS NULL").param(account)
                .query((rs, n) -> new Row(rs.getLong(1), rs.getLong(2), rs.getString(3))).optional()
                .<Map<String, Object>>map(row -> {
                    List<String> members = new ArrayList<>(jdbc.sql("SELECT account_id::text FROM party_members WHERE party_id = ? "
                            + "AND left_at IS NULL ORDER BY joined_at, account_id").param(row.id()).query(String.class).list());
                    return Map.of("id", Long.toString(row.id()), "leader", Long.toString(row.leader()), "status", row.status(),
                            "members", members);
                }).orElse(null);
    }

    private Map<String, Object> requireParty(long account) {
        // Lock the party row so a leader's embark and a member's leave are serialised.
        jdbc.sql("SELECT p.id FROM parties p JOIN party_members m ON m.party_id = p.id WHERE m.account_id = ? "
                + "AND m.left_at IS NULL FOR UPDATE OF p").param(account).query(Long.class).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "no_party", "You are not in a party."));
        Map<String, Object> party = party(account);  // re-read after the lock
        if (party == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "no_party", "You are not in a party.");
        }
        return party;
    }

    private void requirePresent(long account, String code) {
        if (jdbc.sql("SELECT count(*) FROM sanctuary_presence WHERE account_id = ? AND " + PRESENT).param(account)
                .query(Long.class).single() == 0) {
            throw new ApiException(HttpStatus.CONFLICT, code, code.equals("not_in_sanctuary")
                    ? "Enter the Sanctuary first." : "That player is not in the Sanctuary.");
        }
    }
}
