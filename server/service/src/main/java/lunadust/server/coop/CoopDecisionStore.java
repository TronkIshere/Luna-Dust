package lunadust.server.coop;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedCoopExpedition;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Storage for the version-pinned event stream and the next decision's stable deadline. */
final class CoopDecisionStore {
    record Window(long id, long battleSequence, String actor, long controller, Instant deadline) {
        Window {
            if (id <= 0 || battleSequence < 0 || actor == null || actor.isBlank() || controller <= 0 || deadline == null) {
                throw new IllegalArgumentException("Invalid co-op decision window");
            }
        }
    }

    record Encounter(long expedition, long encounter, long expeditionRevision, Window window) {}
    record Recorded(long revision, String source, String event) {}

    private final JdbcClient jdbc;

    CoopDecisionStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The caller locks the participating account streams first. All co-op mutations then lock the group row. */
    Optional<Encounter> lock(long expedition, long encounter, long revision) {
        requireTransaction();
        return jdbc.sql("""
                SELECT decision_id, battle_sequence, deciding_actor, controller_account, deadline_at
                FROM coop_encounters WHERE expedition_id = ? AND id = ? FOR UPDATE""")
                .params(expedition, encounter).query((row, index) -> {
                    var deadline = row.getObject(5, OffsetDateTime.class);
                    Window window = deadline == null ? null
                            : new Window(row.getLong(1), row.getLong(2), row.getString(3), row.getLong(4), deadline.toInstant());
                    return new Encounter(expedition, encounter, revision, window);
                }).optional();
    }

    Optional<Long> lockExpedition(long expedition) {
        requireTransaction();
        return jdbc.sql("SELECT revision FROM coop_expeditions WHERE id = ? FOR UPDATE")
                .param(expedition).query(Long.class).optional();
    }

    Instant now() {
        requireTransaction();
        return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
    }

    void openEncounter(long expedition, HostedCoopExpedition.Encounter opened) {
        requireTransaction();
        if (opened != null) {
            var window = opened.window();
            jdbc.sql("""
                    INSERT INTO coop_encounters (id, expedition_id, room_id, triggering_account, frozen_actors,
                    decision_id, battle_sequence, deciding_actor, controller_account, deadline_at)
                    VALUES (?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?)""")
                    .params(opened.id(), expedition, opened.room(), opened.initiator(), ContentJson.write(opened.frozenActors()))
                    .param(window == null ? null : window.decision()).param(window == null ? null : window.battleSequence())
                    .param(window == null ? null : window.actor()).param(window == null ? null : window.owner())
                    .param(window == null ? null : window.deadline().atOffset(ZoneOffset.UTC)).update();
        }
    }

    void endLinkedEncounter(long expedition, long encounter) {
        requireTransaction();
        int changed = jdbc.sql("""
                UPDATE coop_encounters SET decision_id = NULL, battle_sequence = NULL, deciding_actor = NULL,
                  controller_account = NULL, deadline_at = NULL
                WHERE expedition_id = ? AND id = ? AND decision_id IS NOT NULL""")
                .params(expedition, encounter).update();
        if (changed != 1) throw new IllegalStateException("Linked boss encounter already closed");
    }

    void explore(long expedition, long previous, Map<String, Object> action, HostedCoopExpedition.Encounter opened) {
        requireTransaction();
        openEncounter(expedition, opened);
        long revision = Math.incrementExact(previous);
        jdbc.sql("""
                INSERT INTO coop_events (expedition_id, revision, encounter_id, source, event)
                VALUES (?, ?, ?, 'exploration', ?::jsonb)""")
                .params(expedition, revision).param(opened == null ? null : opened.id()).param(ContentJson.write(action)).update();
        advance(expedition, previous, revision);
    }

    boolean onlyDecisions(long expedition, long after, List<Long> encounters) {
        return jdbc.sql("""
                SELECT NOT EXISTS (SELECT 1 FROM coop_events WHERE expedition_id = :run AND revision > :after
                    AND (decision_id IS NULL OR encounter_id IS NULL OR encounter_id NOT IN (:encounters)))
                """).param("run", expedition).param("after", after).param("encounters", encounters)
                .query(Boolean.class).single();
    }

    /** The recorded events after {@code after} up to {@code upTo}, in order. */
    List<Recorded> replay(long expedition, long after, long upTo) {
        return jdbc.sql("SELECT revision, source, event::text FROM coop_events WHERE expedition_id = ? AND revision > ? AND revision <= ? ORDER BY revision")
                .params(expedition, after, upTo).query((row, index) -> new Recorded(row.getLong(1), row.getString(2), row.getString(3))).list();
    }

    /** The same transaction owns replay advancement, the next deadline, and any participant settlements. */
    void resolve(Encounter locked, String source, Map<String, Object> action, Window next) {
        requireTransaction();
        Window previous = locked.window();
        if (previous == null || next != null && (next.id() != Math.incrementExact(previous.id())
                || next.battleSequence() <= previous.battleSequence())) {
            throw new IllegalStateException("Co-op decision does not advance its locked window");
        }
        long revision = Math.incrementExact(locked.expeditionRevision());
        jdbc.sql("""
                INSERT INTO coop_events (expedition_id, revision, encounter_id, decision_id, source, event)
                VALUES (?, ?, ?, ?, ?, ?::jsonb)""")
                .params(locked.expedition(), revision, locked.encounter(), previous.id(), source, ContentJson.write(action)).update();
        int changed = jdbc.sql("""
                UPDATE coop_encounters SET decision_id = ?, battle_sequence = ?, deciding_actor = ?, controller_account = ?, deadline_at = ?
                WHERE expedition_id = ? AND id = ? AND decision_id = ?""")
                .param(next == null ? null : next.id()).param(next == null ? null : next.battleSequence())
                .param(next == null ? null : next.actor()).param(next == null ? null : next.controller())
                .param(next == null ? null : next.deadline().atOffset(ZoneOffset.UTC))
                .params(locked.expedition(), locked.encounter(), previous.id()).update();
        if (changed != 1) throw new IllegalStateException("Co-op encounter changed under lock");
        advance(locked.expedition(), locked.expeditionRevision(), revision);
    }

    private void advance(long expedition, long previous, long revision) {
        int advanced = jdbc.sql("UPDATE coop_expeditions SET revision = ? WHERE id = ? AND revision = ?")
                .params(revision, expedition, previous).update();
        if (advanced != 1) throw new IllegalStateException("Co-op exploration changed under lock");
    }

    private static void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Co-op decision writes require an active transaction");
        }
    }
}
