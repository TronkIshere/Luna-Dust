package lunadust.server.social;

import java.util.Map;
import java.util.Set;
import lunadust.server.sanctuary.Sanctuary;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/social/v1/chat")
final class SanctuaryChat {
    private final JdbcClient db;
    private final Sanctuary sanctuary;
    private final TransactionTemplate tx;

    SanctuaryChat(JdbcClient db, Sanctuary sanctuary, TransactionTemplate tx) {
        this.db = db;
        this.sanctuary = sanctuary;
        this.tx = tx;
    }

    record Message(String channel, String body, Boolean danger, String party) {}
    record Action(long message, String action) {}

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_chat", "Choose a channel and enter up to 240 characters.");
    }

    // A party is never addressed by the client. A new member cannot replay earlier messages.
    private Long scope(long actor, String channel) {
        if (channel == null || !Set.of("area","world","party").contains(channel)) throw invalid();
        if (channel.equals("world")) return null;
        if (channel.equals("area") && sanctuary.currentVisit(actor).isPresent()) return null;
        if (channel.equals("party")) {
            var id = db.sql("""
                    SELECT m.party_id FROM party_members m JOIN parties p ON p.id=m.party_id
                    WHERE m.account_id=? AND m.left_at IS NULL AND p.status IN ('forming','embarked')
                    """).param(actor).query(Long.class).optional();
            if (id.isPresent()) return id.get();
        }
        throw new ApiException(HttpStatus.FORBIDDEN,"chat_unavailable","You are outside this channel.");
    }

    @GetMapping
    Map<String,Object> read(@AuthenticationPrincipal Jwt jwt, @RequestParam String channel) {
        long actor = Long.parseLong(jwt.getSubject());
        Long party = scope(actor,channel);
        var messages = db.sql("""
                SELECT m.id::text AS id, m.sender::text AS sender, coalesce(p.display_name,'') AS name,
                       m.body, m.danger FROM sanctuary_messages m
                LEFT JOIN player_profiles p ON p.account_id=m.sender
                WHERE m.channel=? AND m.party_id IS NOT DISTINCT FROM ?::bigint
                  AND (m.party_id IS NULL OR EXISTS (SELECT FROM party_members s WHERE s.party_id=m.party_id
                     AND s.account_id=? AND s.left_at IS NULL AND s.joined_at <= m.sent_at))
                  AND NOT EXISTS (SELECT FROM sanctuary_chat_blocks b WHERE b.viewer=? AND b.sender=m.sender)
                ORDER BY m.id DESC LIMIT 40
                """).param(channel).param(party).param(actor).param(actor).query().listOfRows().reversed();
        return Map.of("messages",messages,"scope",party == null ? channel : party.toString(),
                "blocked",db.sql("SELECT sender::text FROM sanctuary_chat_blocks WHERE viewer=? ORDER BY sender")
                        .param(actor).query(String.class).list());
    }

    @PostMapping
    Map<String,Object> send(@AuthenticationPrincipal Jwt jwt, @RequestBody Message request) {
        long actor = Long.parseLong(jwt.getSubject());
        boolean ping = Boolean.TRUE.equals(request.danger());
        String text = ping ? "!" : request.body() == null ? "" : request.body().strip();
        if (text.isBlank() || text.codePointCount(0,text.length()) > 240
                || text.codePoints().anyMatch(Character::isISOControl)
                || (ping && !"party".equals(request.channel()))) throw invalid();
        return tx.execute(status -> {
            db.sql("SELECT id FROM accounts WHERE id=? FOR UPDATE").param(actor).query(Long.class).single();
            Long party = scope(actor,request.channel());
            if (party != null && !party.toString().equals(request.party())) throw invalid();
            if (db.sql("""
                    SELECT count(*) >= 5 OR (? AND coalesce(bool_or(danger),false)) FROM sanctuary_messages
                    WHERE sender=? AND sent_at > clock_timestamp()-interval '10 seconds'
                    """).params(ping,actor).query(Boolean.class).optional().orElse(false))
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"chat_slow_down","Wait before sending again.");
            long id = db.sql("""
                    INSERT INTO sanctuary_messages(sender,channel,party_id,danger,body)
                    VALUES (?,?,?,?,?) RETURNING id
                    """).param(actor).param(request.channel()).param(party).param(ping).param(text)
                    .query(Long.class).single();
            return Map.of("id",Long.toString(id));
        });
    }

    /** Chat is kept 7 days, like idempotency keys (#85). A reported message stays as moderation evidence. */
    @Scheduled(cron = "0 27 3 * * *")
    int removeExpired() {
        return db.sql("""
                DELETE FROM sanctuary_messages m WHERE m.sent_at < now() - interval '7 days'
                AND NOT EXISTS (SELECT FROM sanctuary_chat_reports r WHERE r.message_id=m.id)
                """).update();
    }

    @PostMapping("/moderation")
    Map<String,Object> moderate(@AuthenticationPrincipal Jwt jwt, @RequestBody Action request) {
        long actor = Long.parseLong(jwt.getSubject());
        if ("unblock".equals(request.action())) {
            db.sql("DELETE FROM sanctuary_chat_blocks WHERE viewer=? AND sender=?").params(actor,request.message()).update();
        } else {
            var message = db.sql("""
                    SELECT m.channel,m.sender FROM sanctuary_messages m WHERE m.id=? AND m.sender<>?
                    AND (m.party_id IS NULL OR EXISTS (SELECT FROM party_members s WHERE s.party_id=m.party_id
                         AND s.account_id=? AND s.left_at IS NULL AND s.joined_at<=m.sent_at))
                    """).params(request.message(),actor,actor).query().listOfRows().stream().findFirst().orElseThrow(SanctuaryChat::invalid);
            scope(actor,(String)message.get("channel"));
            if ("report".equals(request.action()))
                db.sql("INSERT INTO sanctuary_chat_reports(viewer,message_id) VALUES (?,?) ON CONFLICT DO NOTHING")
                        .params(actor,request.message()).update();
            else if ("block".equals(request.action()))
                db.sql("INSERT INTO sanctuary_chat_blocks(viewer,sender) VALUES (?,?) ON CONFLICT DO NOTHING")
                        .params(actor,message.get("sender")).update();
            else throw invalid();
        }
        return Map.of("status","ok");
    }
}
