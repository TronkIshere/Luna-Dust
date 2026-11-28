package lunadust.server.coop;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Qualifying assistance is bound to the actual hosted encounter and accepted extraction revision. */
@Component
final class BountyOpportunities {
    private static final Duration RECONNECT_WINDOW = Duration.ofSeconds(30);
    private static final Duration ACTIVITY_TOLERANCE = Duration.ofSeconds(2);
    private final JdbcClient jdbc;

    record Warning(long revision, long wanted, long abandoned, long encounter, long assistance, String confirmation) {
        Map<String, Object> view() {
            return Map.of("confirmation", confirmation(), "abandoned", Long.toString(abandoned), "encounter_id", encounter);
        }
    }
    private record Assistance(long id, String kind) {}

    BountyOpportunities(JdbcClient jdbc) { this.jdbc = jdbc; }

    void touch(long expedition, long account) {
        jdbc.sql("""
                INSERT INTO bounty_coop_presence (expedition_id, account_id) VALUES (?, ?)
                ON CONFLICT (expedition_id, account_id) DO UPDATE SET seen_at = clock_timestamp()
                WHERE bounty_coop_presence.seen_at + interval '1 second' <= clock_timestamp()""")
                .params(expedition, account).update();
    }

    boolean signal(long expedition, long revision, long account, long encounter, String kind, String confirmation) {
        var previous = assistance(expedition, account, encounter);
        boolean requested = previous.filter(event -> event.kind().equals("request")).isPresent();
        if (kind.equals("withdraw") && !requested || kind.equals("request") && requested) return true;
        if (kind.equals("agree") && (!requested || !consentToken(expedition, revision, previous.orElseThrow().id())
                .filter(token -> token.equals(confirmation)).isPresent())) return false;
        var linked = kind.equals("agree") ? previous.orElseThrow().id() : null;
        jdbc.sql("""
                INSERT INTO bounty_assistance_events (expedition_id, encounter_id, account_id, kind, observed_revision, related_event_id)
                VALUES (?, ?, ?, ?, ?, ?)""").param(expedition).param(encounter).param(account).param(kind).param(revision).param(linked).update();
        return true;
    }

    Optional<Warning> warning(long expedition, long revision, long wanted, long abandoned, long encounter, Instant now) {
        var request = assistance(expedition, abandoned, encounter).filter(event -> event.kind().equals("request"));
        if (wanted == abandoned || request.isEmpty() || reconnecting(expedition, abandoned, now)) return Optional.empty();
        boolean agreed = jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM bounty_assistance_events WHERE related_event_id = ? AND kind = 'agree'
                    AND account_id = ? AND observed_revision = ?)""").params(request.get().id(), abandoned, revision).query(Boolean.class).single();
        return agreed ? Optional.empty() : Optional.of(new Warning(revision, wanted, abandoned, encounter, request.get().id(),
                consentToken(expedition, revision, request.get().id()).orElse("")));
    }

    Warning issue(long expedition, Warning warning) {
        if (!warning.confirmation().isEmpty()) return warning;
        var token = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO bounty_extraction_warnings (token, expedition_id, observed_revision, went_to_extract, assistance_event_id)
                VALUES (?, ?, ?, ?, ?)""").params(token, expedition, warning.revision(), warning.wanted(), warning.assistance()).update();
        return new Warning(warning.revision(), warning.wanted(), warning.abandoned(), warning.encounter(), warning.assistance(),
                token.toString());
    }

    Optional<String> offer(long expedition, long revision, long wanted, long abandoned, long encounter, Instant now) {
        return warning(expedition, revision, wanted, abandoned, encounter, now)
                .map(Warning::confirmation).filter(token -> !token.isEmpty());
    }

    private Optional<String> consentToken(long expedition, long revision, long request) {
        return jdbc.sql("""
                SELECT token::text FROM bounty_extraction_warnings WHERE expedition_id = ? AND observed_revision = ?
                AND assistance_event_id = ?""").params(expedition, revision, request).query(String.class).optional();
    }

    void open(long expedition, long acceptedRevision, Warning warning) {
        if (acceptedRevision != warning.revision() + 1 || warning.confirmation().isEmpty()) {
            throw new IllegalStateException("A bounty must cite the accepted, warned extraction revision");
        }
        jdbc.sql("""
                INSERT INTO bounty_contracts (expedition_id, extraction_revision, assistance_event_id, wanted, abandoned)
                VALUES (?, ?, ?, ?, ?)""").params(expedition, acceptedRevision, warning.assistance(), warning.wanted(), warning.abandoned()).update();
    }

    private Optional<Assistance> assistance(long expedition, long account, long encounter) {
        return jdbc.sql("""
                SELECT id, kind FROM bounty_assistance_events WHERE expedition_id = ? AND account_id = ? AND encounter_id = ?
                    AND kind IN ('request', 'withdraw') ORDER BY id DESC LIMIT 1""")
                .params(expedition, account, encounter).query((row, index) -> new Assistance(row.getLong(1), row.getString(2))).optional();
    }

    private boolean reconnecting(long expedition, long account, Instant now) {
        return jdbc.sql("SELECT seen_at FROM bounty_coop_presence WHERE expedition_id = ? AND account_id = ?")
                .params(expedition, account).query(OffsetDateTime.class).optional().map(OffsetDateTime::toInstant)
                .filter(at -> now.isAfter(at.plus(ACTIVITY_TOLERANCE)) && now.isBefore(at.plus(RECONNECT_WINDOW)))
                .isPresent();
    }
}
