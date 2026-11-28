package lunadust.server.sanctuary;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Stable guild profile storage for the hosted naming command. A stored profile is the durable completion marker. */
@Service
final class GuildNameStore {
    record Profile(String name, String emblem, Instant lastRename) {}

    static final class NameTaken extends RuntimeException {}
    static final class UnknownEmblem extends RuntimeException {}

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;
    private static final Set<String> EMBLEMS = Set.of("royal", "aeloria", "church", "adventurers", "earthfolk",
            "ancients", "fishfolk", "blood_basin", "mine_brothers");
    private final GuildNamePolicy policy = new GuildNamePolicy(Set.of("fuck", "fucking", "shit", "bitch",
            "motherfucker", "địt", "đụ má", "địt mẹ", "đéo", "cặc", "lồn", "chó đẻ"));

    GuildNameStore(JdbcClient jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    Optional<Profile> find(long account) {
        return jdbc.sql("SELECT display_name, emblem, last_rename FROM guild_profiles WHERE account_id = ?")
                .param(account).query((rs, i) -> {
                    OffsetDateTime lastRename = rs.getObject("last_rename", OffsetDateTime.class);
                    return new Profile(rs.getString("display_name"), rs.getString("emblem"),
                            lastRename == null ? null : lastRename.toInstant());
                }).optional();
    }

    Profile claim(long account, String proposed, String emblem) {
        GuildNamePolicy.Name name = policy.parse(proposed);
        if (emblem == null || !EMBLEMS.contains(emblem)) throw new UnknownEmblem();
        try {
            return transaction.execute(status -> {
                jdbc.sql("SELECT id FROM accounts WHERE id = ? FOR NO KEY UPDATE").param(account).query(Long.class).single();
                Profile previous = find(account).orElse(null);
                if (previous != null && previous.name().equals(name.display()) && previous.emblem().equals(emblem)) {
                    return previous;
                }
                boolean renaming = previous != null && !previous.name().equals(name.display());
                Instant renameAt = previous == null ? null : previous.lastRename();
                if (renaming) {
                    renameAt = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
                    policy.checkRename(previous.lastRename(), renameAt);
                }
                jdbc.sql("""
                        INSERT INTO guild_profiles (account_id, display_name, name_key, emblem, last_rename)
                        VALUES (?, ?, ?, ?, ?)
                        ON CONFLICT (account_id) DO UPDATE SET display_name = excluded.display_name,
                            name_key = excluded.name_key, emblem = excluded.emblem, last_rename = excluded.last_rename
                        """).param(account).param(name.display()).param(name.comparisonKey()).param(emblem)
                        .param(renameAt == null ? null : OffsetDateTime.ofInstant(renameAt, ZoneOffset.UTC)).update();
                return new Profile(name.display(), emblem, renameAt);
            });
        } catch (DuplicateKeyException failure) {
            throw new NameTaken();
        }
    }
}
