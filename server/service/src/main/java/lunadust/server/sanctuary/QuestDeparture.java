package lunadust.server.sanctuary;

import java.util.Map;
import java.util.UUID;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Rechecks the selected paper inside the existing embark transaction. */
@Component
public final class QuestDeparture {
    private record Paper(String route, Long party, Map<?,?> terms) {}
    private record Crew(Long party, String revision) {}

    private final JdbcClient jdbc;

    private final QuestContracts contracts;
    QuestDeparture(JdbcClient jdbc,QuestContracts contracts) { this.jdbc = jdbc; this.contracts=contracts; }

    public void bind(UUID paper,java.util.List<Long> players,String session,String tier) {
        contracts.bind(paper,players,session,tier);
    }

    Map<String, Object> prepare(long actor, UUID id) {
        var paper = paper(id, false);
        if ("rescue".equals(paper.terms().get("objective")) && contracts.requestedBy(actor, id)) throw unavailable();
        if (contracts.huntTaken(actor, id)) throw unavailable();
        var crew = crew(actor);
        if (paper.party() != null && !paper.party().equals(crew.party())) throw partyRequired();
        return Map.of("paper_id", id.toString(), "route", paper.route(),
                "party_id", crew.party() == null ? "" : crew.party().toString(), "party_revision", crew.revision());
    }

    public boolean solo(long actor, UUID id, Object route) {
        var paper = paper(id, true);
        if (!paper.route().equals(route)) throw unavailable();
        if (paper.party() != null) throw partyRequired();
        if (crew(actor).party() != null) throw partyChanged();
        return paper.terms().containsKey("version");
    }

    public Map<?,?> cooperative(long actor, long party, UUID id, String revision, String route) {
        var paper = paper(id, true);
        if (!paper.route().equals(route)) throw unavailable();
        if (paper.party() != null && paper.party() != party) throw partyRequired();
        var crew = crew(actor);
        if (!Long.valueOf(party).equals(crew.party()) || !crew.revision().equals(revision)) throw partyChanged();
        return paper.terms();
    }

    public static UUID paperId(Object value) {
        if (value instanceof String text) {
            try {
                var id = UUID.fromString(text);
                if (id.toString().equals(text)) return id;
            } catch (IllegalArgumentException ignored) {
                // Treat malformed and unavailable board references alike.
            }
        }
        throw unavailable();
    }

    private Paper paper(UUID id, boolean lock) {
        return jdbc.sql("""
                SELECT CASE kind WHEN 'expedition' THEN subject_id ELSE terms->>'contract' END, party_id, terms::text
                FROM quest_board_posts
                WHERE id = ? AND audience = 'public' AND kind IN ('expedition', 'recruitment') AND status = 'open'
                AND published_at <= clock_timestamp() AND expires_at > clock_timestamp()
                """ + (lock ? " FOR UPDATE" : "")).param(id)
                .query((row, index) -> new Paper(row.getString(1), row.getObject(2, Long.class), QuestBoardController.payload(row.getString(3))))
                .optional().orElseThrow(QuestDeparture::unavailable);
    }

    private Crew crew(long actor) {
        return jdbc.sql("""
                SELECT own.party_id, md5(string_agg(member.account_id::text || ':' || extract(epoch from member.joined_at),
                    ',' ORDER BY member.account_id))
                FROM party_members own JOIN parties p ON p.id = own.party_id
                JOIN party_members member ON member.party_id = own.party_id AND member.left_at IS NULL
                WHERE own.account_id = ? AND own.left_at IS NULL AND p.status = 'forming'
                GROUP BY own.party_id
                """).param(actor).query((row, index) -> new Crew(row.getLong(1), row.getString(2)))
                .optional().orElseGet(() -> new Crew(null, ""));
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.CONFLICT, "board_paper_unavailable", "This paper or expedition route is no longer available.");
    }

    private static ApiException partyRequired() {
        return new ApiException(HttpStatus.CONFLICT, "board_party_required", "Join the party listed on this paper first.");
    }

    private static ApiException partyChanged() {
        return new ApiException(HttpStatus.CONFLICT, "board_party_changed", "The party changed. Reopen the paper and prepare again.");
    }
}
