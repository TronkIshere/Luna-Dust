package lunadust.server.social;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import lunadust.server.audit.AuditLog;
import lunadust.server.identity.PlayerProfiles;
import lunadust.server.sanctuary.Sanctuary;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Friends and where players are (#505). A friendship is one row per pair, pending until the other side accepts. Where a
 * player is comes from the Sanctuary presence and the story-map presence ({@code world_presence}), both live for
 * {@link Sanctuary#TIMEOUT_SECONDS} after the last contact. Names are the player profile's in-game name (#503).
 */
@Service
public class Social {

    /** shortcut: a flat cap on friends and requests per account; raise it with a paged list when players need more. */
    static final int MAX_FRIENDS = 200;
    /** Players on one map zone sent back to a client: the nearest by contact time, friends first. */
    static final int ZONE_LIMIT = 50;
    static final int MAX_COORDINATE = 100_000;
    private static final Pattern ZONE = Pattern.compile("[a-z0-9_:-]{1,64}");
    private static final String LIVE = "seen_at > clock_timestamp() - make_interval(secs => " + Sanctuary.TIMEOUT_SECONDS + ")";

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final PlayerProfiles profiles;
    private final AuditLog audit;

    Social(JdbcClient jdbc, TransactionTemplate tx, PlayerProfiles profiles, AuditLog audit) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.profiles = profiles;
        this.audit = audit;
    }

    // ---- friends ------------------------------------------------------------------------------------------------

    /** Players whose in-game name starts with {@code query} (case-insensitive), not the caller. */
    public List<Map<String, Object>> search(long account, String query) {
        profiles.require(account);
        String q = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        if (q.length() < 2 || q.length() > 24) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Search needs 2 to 24 characters.");
        }
        String like = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return jdbc.sql("""
                SELECT p.account_id, p.display_name, f.status, f.requested_by FROM player_profiles p
                LEFT JOIN friendships f ON (f.low_account_id, f.high_account_id) = (LEAST(p.account_id, ?), GREATEST(p.account_id, ?))
                WHERE p.name_key LIKE ? AND p.account_id <> ? ORDER BY p.name_key LIMIT 10""")
                .params(account, account, like, account)
                .query((rs, n) -> Map.<String, Object>of("account", Long.toString(rs.getLong(1)), "name", rs.getString(2),
                        "relation", relation(account, rs.getString(3), rs.getObject(4, Long.class)))).list();
    }

    /** Friends and requests, each with the name and where the player is now. */
    public Map<String, Object> friends(long account) {
        profiles.require(account);
        record Row(long other, String name, String status, long requestedBy, String sanctuary, String zone) {}
        var rows = jdbc.sql("""
                SELECT o.other, p.display_name, f.status, f.requested_by,
                       CASE WHEN s.account_id IS NOT NULL THEN 'sanctuary' END, w.zone
                FROM friendships f
                CROSS JOIN LATERAL (SELECT CASE WHEN f.low_account_id = ? THEN f.high_account_id ELSE f.low_account_id END AS other) o
                JOIN player_profiles p ON p.account_id = o.other
                LEFT JOIN sanctuary_presence s ON s.account_id = o.other AND s.""" + LIVE + """

                LEFT JOIN world_presence w ON w.account_id = o.other AND w.""" + LIVE + """

                WHERE ? IN (f.low_account_id, f.high_account_id)
                ORDER BY f.status, p.name_key""")
                .params(account, account)
                .query((rs, n) -> new Row(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getString(5),
                        rs.getString(6))).list();
        List<Map<String, Object>> friends = new ArrayList<>();
        List<Map<String, Object>> incoming = new ArrayList<>();
        List<Map<String, Object>> outgoing = new ArrayList<>();
        for (Row row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("account", Long.toString(row.other()));
            entry.put("name", row.name());
            if (row.status().equals("accepted")) {
                // The Sanctuary wins over a story map: a player who left a map for the Sanctuary may still show on both.
                entry.put("where", row.sanctuary() != null ? "sanctuary" : row.zone() != null ? "map" : "offline");
                if (row.sanctuary() == null && row.zone() != null) entry.put("zone", row.zone());
                friends.add(entry);
            } else if (row.requestedBy() == account) outgoing.add(entry);
            else incoming.add(entry);
        }
        List<Map<String, Object>> invitations = jdbc.sql("""
                SELECT i.id, i.from_account_id, p.display_name FROM party_invitations i
                JOIN player_profiles p ON p.account_id = i.from_account_id
                WHERE i.status = 'pending' AND i.to_account_id = ? ORDER BY i.id""").param(account)
                .query((rs, n) -> Map.<String, Object>of("id", Long.toString(rs.getLong(1)), "from", Long.toString(rs.getLong(2)),
                        "name", rs.getString(3))).list();
        return Map.of("friends", friends, "incoming", incoming, "outgoing", outgoing, "invitations", invitations);
    }

    /** Asks {@code other} to be friends; a request the other side already sent is accepted instead. */
    public Map<String, Object> request(long account, long other) {
        profiles.require(account);
        if (other == account) throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "You cannot befriend yourself.");
        if (profiles.find(other).isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "player_not_found", "No such player.");
        long low = Math.min(account, other);
        long high = Math.max(account, other);
        return tx.execute(s -> {
            // Both accounts' rows are counted under one lock order, so two requests at once cannot pass the cap together.
            jdbc.sql("SELECT id FROM accounts WHERE id IN (?, ?) ORDER BY id FOR UPDATE").params(low, high).query(Long.class).list();
            record Pair(String status, long requestedBy) {}
            Optional<Pair> pair = jdbc.sql("SELECT status, requested_by FROM friendships WHERE low_account_id = ? AND high_account_id = ?")
                    .params(low, high).query((rs, n) -> new Pair(rs.getString(1), rs.getLong(2))).optional();
            if (pair.isPresent()) {
                if (pair.get().status().equals("pending") && pair.get().requestedBy() == other) return accept(account, low, high, other);
                return Map.of("account", Long.toString(other), "relation", relation(account, pair.get().status(), pair.get().requestedBy()));
            }
            for (long side : new long[] {account, other}) {
                long count = jdbc.sql("SELECT count(*) FROM friendships WHERE ? IN (low_account_id, high_account_id)")
                        .param(side).query(Long.class).single();
                if (count >= MAX_FRIENDS) {
                    throw new ApiException(HttpStatus.CONFLICT, side == account ? "friends_full" : "their_friends_full",
                            "The friends list is full.");
                }
            }
            jdbc.sql("INSERT INTO friendships (low_account_id, high_account_id, requested_by, status) VALUES (?, ?, ?, 'pending')")
                    .params(low, high, account).update();
            audit.record(account, "friend.requested", "account:" + other);
            return Map.of("account", Long.toString(other), "relation", "outgoing");
        });
    }

    /** {@code accept} and {@code decline} answer a request from {@code other}; {@code cancel} withdraws one; {@code remove} ends a friendship. */
    public Map<String, Object> respond(long account, long other, String action) {
        profiles.require(account);
        long low = Math.min(account, other);
        long high = Math.max(account, other);
        return tx.execute(s -> {
            record Pair(String status, long requestedBy) {}
            Pair pair = jdbc.sql("SELECT status, requested_by FROM friendships WHERE low_account_id = ? AND high_account_id = ? FOR UPDATE")
                    .params(low, high).query((rs, n) -> new Pair(rs.getString(1), rs.getLong(2))).optional()
                    .filter(p -> switch (action) {
                        case "accept", "decline" -> p.status().equals("pending") && p.requestedBy() == other;
                        case "cancel" -> p.status().equals("pending") && p.requestedBy() == account;
                        case "remove" -> p.status().equals("accepted");
                        default -> false;
                    })
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "friend_request_not_found", "No such request or friend."));
            if (action.equals("accept")) return accept(account, low, high, other);
            jdbc.sql("DELETE FROM friendships WHERE low_account_id = ? AND high_account_id = ?").params(low, high).update();
            audit.record(account, "friend." + action, "account:" + other);
            return Map.of("account", Long.toString(other), "relation", "none", "was", pair.status());
        });
    }

    private Map<String, Object> accept(long account, long low, long high, long other) {
        jdbc.sql("UPDATE friendships SET status = 'accepted', accepted_at = now() WHERE low_account_id = ? AND high_account_id = ?")
                .params(low, high).update();
        audit.record(account, "friend.accepted", "account:" + other);
        return Map.of("account", Long.toString(other), "relation", "friend");
    }

    public boolean areFriends(long a, long b) {
        return jdbc.sql("SELECT count(*) FROM friendships WHERE low_account_id = ? AND high_account_id = ? AND status = 'accepted'")
                .params(Math.min(a, b), Math.max(a, b)).query(Long.class).single() == 1;
    }

    private static String relation(long account, String status, Long requestedBy) {
        if (status == null) return "none";
        if (status.equals("accepted")) return "friend";
        return requestedBy != null && requestedBy == account ? "outgoing" : "incoming";
    }

    // ---- story-map presence -------------------------------------------------------------------------------------

    /**
     * Records the caller on a story-map zone at {@code seq} (a seq at or below the last one only refreshes contact) and
     * returns the other players present on that zone. Positions only draw other players: nothing in the game depends
     * on them, so the service keeps them in bounds and does not limit speed.
     */
    public Map<String, Object> here(long account, String zone, long seq, int x, int y) {
        profiles.require(account);
        if (zone == null || !ZONE.matcher(zone).matches() || x < 0 || y < 0 || x > MAX_COORDINATE || y > MAX_COORDINATE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "A zone id and a position inside the map are required.");
        }
        jdbc.sql("""
                INSERT INTO world_presence (account_id, zone, x, y, seq) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (account_id) DO UPDATE SET
                    zone = CASE WHEN EXCLUDED.seq > world_presence.seq OR world_presence.zone <> EXCLUDED.zone THEN EXCLUDED.zone ELSE world_presence.zone END,
                    x = CASE WHEN EXCLUDED.seq > world_presence.seq OR world_presence.zone <> EXCLUDED.zone THEN EXCLUDED.x ELSE world_presence.x END,
                    y = CASE WHEN EXCLUDED.seq > world_presence.seq OR world_presence.zone <> EXCLUDED.zone THEN EXCLUDED.y ELSE world_presence.y END,
                    seq = GREATEST(world_presence.seq, EXCLUDED.seq),
                    seen_at = clock_timestamp()""")
                .params(account, zone, x, y, seq).update();
        List<Map<String, Object>> players = jdbc.sql("""
                SELECT w.account_id, p.display_name, w.x, w.y,
                       EXISTS (SELECT 1 FROM friendships f WHERE f.status = 'accepted'
                               AND (f.low_account_id, f.high_account_id) = (LEAST(w.account_id, ?), GREATEST(w.account_id, ?))) AS friend
                FROM world_presence w JOIN player_profiles p ON p.account_id = w.account_id
                WHERE w.zone = ? AND w.account_id <> ? AND w.""" + LIVE + """

                ORDER BY friend DESC, w.seen_at DESC""" + " LIMIT " + ZONE_LIMIT)
                .params(account, account, zone, account)
                .query((rs, n) -> Map.<String, Object>of("account", Long.toString(rs.getLong(1)), "name", rs.getString(2),
                        "x", rs.getInt(3), "y", rs.getInt(4), "friend", rs.getBoolean(5))).list();
        return Map.of("zone", zone, "players", players);
    }

    /** Leaves the story maps at once (the screen closed), instead of fading out after the timeout. */
    public void away(long account) {
        jdbc.sql("UPDATE world_presence SET seen_at = '-infinity' WHERE account_id = ?").param(account).update();
    }
}
