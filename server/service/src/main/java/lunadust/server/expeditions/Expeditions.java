package lunadust.server.expeditions;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedAuthority;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.web.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Server-side expedition authority (#90, ADR-01 A, ADR-05). Each account gets the same authority the local runtime
 * runs. Every command request and its response are appended to the command log under the account's {@code seq}
 * ({@link SequencedCommands}); the in-memory authority is a cache rebuilt by replaying that log. RNG seeds are derived
 * from a per-account secret, the seq and the draw index, so replay reproduces them and they are never stored or sent.
 */
@Service
public class Expeditions {

    private static final Logger LOG = LoggerFactory.getLogger(Expeditions.class);
    private static final String LOG_TYPE = "expedition";

    private final SequencedCommands commands;
    private final Settlements settlements;
    private final JdbcClient jdbc;
    private final HostedAuthority.Content content;
    // shortcut: one in-process cache per node; a second node would need the seq check below to force a rebuild (P7).
    private final Map<Long, Host> hosts = new ConcurrentHashMap<>();
    private final Map<Long, Object> locks = new ConcurrentHashMap<>();

    private static final class Host {
        final HostedAuthority authority;
        final Seeds seeds;
        long lastSeq;

        Host(HostedAuthority.Content content, byte[] secret) {
            seeds = new Seeds(secret);
            authority = new HostedAuthority(content, seeds::next);
        }
    }

    /** seed(i) = first 4 bytes of HMAC-SHA256(secret, seq || i). */
    private static final class Seeds {
        private final Mac mac;
        private long seq;
        private int draw;

        Seeds(byte[] secret) {
            try {
                mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }

        void at(long seq) {
            this.seq = seq;
            this.draw = 0;
        }

        int next() {
            return ByteBuffer.wrap(mac.doFinal(ByteBuffer.allocate(12).putLong(seq).putInt(draw++).array())).getInt();
        }
    }

    public Expeditions(SequencedCommands commands, Settlements settlements, JdbcClient jdbc,
                       @Value("${luna.content-root}") String contentRoot) throws IOException {
        this.commands = commands;
        this.settlements = settlements;
        this.jdbc = jdbc;
        this.content = HostedAuthority.Content.load(Path.of(contentRoot));
    }

    /** Applies one v2 command envelope at {@code seq}. A replayed seq returns the stored response. */
    public StoredResponse command(long account, long seq, String sessionId, String body) {
        Map<?, ?> request = parse(body);
        if (!"command_request".equals(request.get("type")) || !Objects.equals(sessionId, request.get("session_id"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request",
                    "The body must be a command_request whose session_id matches the path.");
        }
        try {
            synchronized (lock(account)) {
                return commands.apply(LOG_TYPE, Long.toString(account), seq, body, () -> {
                    Host host = host(account, seq - 1);
                    host.seeds.at(seq);
                    Map<String, Object> reply = host.authority.reply(request);
                    host.lastSeq = seq;
                    settlements.project(account, reply);  // same transaction: settles exactly once with the command
                    settlements.mirrorDust(account, seq, reply);
                    return new StoredResponse(200, ContentJson.write(reply));
                });
            }
        } catch (RuntimeException e) {
            hosts.remove(account);  // the transaction did not commit, so the cache may be ahead of the log
            throw e;
        }
    }

    /** A read-only v2 query envelope (for example get_view or get_sanctuary) against the current state. */
    public String query(long account, String body) {
        Map<?, ?> request = parse(body);
        if (!"query_request".equals(request.get("type"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The body must be a query_request.");
        }
        synchronized (lock(account)) {
            return ContentJson.write(host(account, lastSeq(account)).authority.reply(request));
        }
    }

    public long lastSeq(long account) {
        return jdbc.sql("SELECT coalesce(max(last_seq), 0) FROM sequenced_resources WHERE resource_type = ? AND resource_id = ?")
                .params(LOG_TYPE, Long.toString(account)).query(Long.class).single();
    }

    /** Drops the cached authority; the next call rebuilds it from the log (used for restarts and tests). */
    public void evict(long account) {
        hosts.remove(account);
    }

    private Object lock(long account) {
        return locks.computeIfAbsent(account, k -> new Object());
    }

    private Host host(long account, long expectedSeq) {
        Host cached = hosts.get(account);
        if (cached != null && cached.lastSeq == expectedSeq) {
            return cached;
        }
        Host rebuilt = new Host(content, secret(account));
        record Entry(long seq, String request, String response) {}
        List<Entry> log = jdbc.sql("""
                SELECT seq, command::text, (response->'body')::text FROM command_log
                WHERE resource_type = ? AND resource_id = ? AND seq <= ? ORDER BY seq""")
                .params(LOG_TYPE, Long.toString(account), expectedSeq)
                .query((rs, n) -> new Entry(rs.getLong(1), rs.getString(2), rs.getString(3))).list();
        for (Entry entry : log) {
            rebuilt.seeds.at(entry.seq());
            Map<String, Object> reply = rebuilt.authority.reply(ContentJson.read(entry.request()));
            if (!ContentJson.read(ContentJson.write(reply)).equals(ContentJson.read(entry.response()))) {
                LOG.error("Expedition replay diverged for account {} at seq {}", account, entry.seq());
                throw new IllegalStateException("expedition replay diverged at seq " + entry.seq());
            }
            rebuilt.lastSeq = entry.seq();
        }
        hosts.put(account, rebuilt);
        return rebuilt;
    }

    private byte[] secret(long account) {
        byte[] fresh = new byte[32];
        new SecureRandom().nextBytes(fresh);
        jdbc.sql("INSERT INTO expedition_authority (account_id, secret) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(account, fresh).update();
        return jdbc.sql("SELECT secret FROM expedition_authority WHERE account_id = ?").param(account)
                .query(byte[].class).single();
    }

    private static Map<?, ?> parse(String body) {
        try {
            if (ContentJson.read(body) instanceof Map<?, ?> map) {
                return map;
            }
        } catch (RuntimeException ignored) {
            // fall through to the documented error
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Malformed request body.");
    }
}
