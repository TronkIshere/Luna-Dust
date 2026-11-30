package lunadust.server.sanctuary;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.web.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Mutations run in the controller's idempotency transaction. */
@Service
final class QuestEnrollment {
    private record Paper(UUID id, String kind, String audience, Long party, String status, boolean open, Long capacity, String title, String viTitle) {}
    private record Application(long id, UUID paper, long party, long account, String state, Instant deadline) {}

    private final JdbcClient jdbc;
    private final PartySeats seats;

    QuestEnrollment(JdbcClient jdbc, PartySeats seats) {
        this.jdbc = jdbc;
        this.seats = seats;
    }

    Map<String, Object> form(long actor) {
        long id = seats.create(actor);
        return Map.of("id", Long.toString(id), "status", "forming", "open_seats", PartySeats.CAPACITY - 1);
    }

    Map<String, Object> event(long actor, UUID id, String action) {
        Paper event = paper(id, "event", action != null);
        if (!audience(event, actor)) throw missing();
        String status = event.open() ? "open" : event.status();
        boolean cancelled = status.equals("withdrawn") || status.equals("cancelled");
        String own = jdbc.sql("SELECT state FROM quest_event_enrollment WHERE paper_id = ? AND account_id = ?")
                .params(id, actor).query(String.class).optional().orElse("not_registered");

        if ("register".equals(action)) {
            if (cancelled || !event.open()) throw conflict("event_closed", "Registration has closed.");
            reconcile(event);
            if (own.equals("not_registered") || own.equals("withdrawn")) {
                boolean available = event.capacity() == null || confirmed(id) < event.capacity();
                jdbc.sql("""
                        INSERT INTO quest_event_enrollment(paper_id, account_id, state) VALUES (?, ?, ?)
                        ON CONFLICT (paper_id, account_id) DO UPDATE SET state=excluded.state, entered_at=clock_timestamp()
                        """).params(id, actor, available ? "confirmed" : "waitlisted").update();
            }
            own = jdbc.sql("SELECT state FROM quest_event_enrollment WHERE paper_id = ? AND account_id = ?")
                    .params(id, actor).query(String.class).single();
        } else if ("withdraw".equals(action) && !own.equals("not_registered")) {
            jdbc.sql("UPDATE quest_event_enrollment SET state = 'withdrawn' WHERE paper_id = ? AND account_id = ?")
                    .params(id, actor).update();
            own = "withdrawn";
            if (event.open()) reconcile(event);
        } else if (action != null && !action.equals("withdraw")) {
            throw missing();
        }
        var view = new LinkedHashMap<String, Object>();
        view.put("status", cancelled ? "cancelled" : own);
        view.put("registration", cancelled ? "cancelled" : event.open() ?
                event.capacity() != null && confirmed(id) >= event.capacity() ? "full" : "open" : "closed");
        if (own.equals("waitlisted") && !cancelled && event.open()) {
            List<Long> queue = waiters(id);
            int position = 0;
            for (long candidate : queue) {
                if (audience(event, candidate)) position++;
                if (candidate == actor) break;
            }
            view.put("waitlist_position", position);
        }
        return view;
    }

    /** The event paper is locked throughout reconciliation and capacity allocation. */
    private void reconcile(Paper event) {
        if (event.audience().equals("party")) {
            jdbc.sql("""
                    UPDATE quest_event_enrollment e SET state = 'withdrawn'
                    WHERE e.paper_id = ? AND e.state <> 'withdrawn' AND NOT EXISTS (
                          SELECT 1 FROM party_members p WHERE p.account_id=e.account_id AND p.party_id=? AND p.left_at IS NULL)
                    """).params(event.id(), event.party()).update();
        }
        long places = event.capacity() == null ? Long.MAX_VALUE : event.capacity() - confirmed(event.id());
        for (long candidate : waiters(event.id())) {
            if (places <= 0) break;
            if (audience(event, candidate)) {
                jdbc.sql("UPDATE quest_event_enrollment SET state='confirmed' WHERE paper_id=? AND account_id=?")
                        .params(event.id(), candidate).update();
                places--;
            }
        }
    }

    Map<String, Object> myEvents(long actor) {
        var ids = jdbc.sql("SELECT paper_id FROM quest_event_enrollment WHERE account_id = ? ORDER BY entered_at DESC")
                .param(actor).query(UUID.class).list();
        var entries = ids.stream().filter(id -> audience(paper(id, "event", false), actor)).map(id -> {
            var view = event(actor, id, null);
            var paper = paper(id, "event", false);
            view.put("title", paper.title());
            view.put("title_vi", paper.viTitle());
            view.put("paper_id", id.toString());
            return view;
        }).toList();
        return Map.of("registrations", entries);
    }

    private int confirmed(UUID paper) {
        return jdbc.sql("SELECT count(*) FROM quest_event_enrollment WHERE paper_id=? AND state='confirmed'")
                .param(paper).query(Integer.class).single();
    }

    private List<Long> waiters(UUID paper) {
        return jdbc.sql("""
                SELECT account_id FROM quest_event_enrollment WHERE paper_id=? AND state='waitlisted'
                ORDER BY entered_at, account_id
                """).param(paper).query(Long.class).list();
    }

    Map<String, Object> apply(long actor, UUID id) {
        Paper candidate = paper(id, "recruitment", false);
        var party = seats.lock(candidate.party());
        requireOpen(paper(id, "recruitment", true));
        seats.requireFree(actor);
        if (seats.members(party.id()) >= PartySeats.CAPACITY) throw conflict("party_full", "The party is full.");
        expire(party.id(), actor);
        var app = jdbc.sql("""
                INSERT INTO quest_party_applications(paper_id, party_id, account_id, state)
                VALUES (?, ?, ?, 'pending')
                ON CONFLICT (paper_id, account_id) WHERE state IN ('pending', 'held')
                DO NOTHING RETURNING *
                """).params(id, party.id(), actor).query(QuestEnrollment::application).optional()
                .orElseGet(() -> jdbc.sql("""
                        SELECT * FROM quest_party_applications WHERE paper_id=? AND account_id=? AND state IN ('pending','held')
                        """).params(id, actor).query(QuestEnrollment::application).single());
        return applicationView(app);
    }

    Map<String, Object> applicants(long actor, UUID id) {
        var paper = paper(id, "recruitment", false);
        boolean leader = jdbc.sql("SELECT leader_account_id=? FROM parties WHERE id=?").params(actor,paper.party())
                .query(Boolean.class).single();
        var list = jdbc.sql("""
                SELECT * FROM quest_party_applications WHERE paper_id=? AND (? OR account_id=?) ORDER BY id
                """).params(id,leader,actor).query(QuestEnrollment::application).list();
        return Map.of("applications",list.stream().map(this::applicationView).toList(),"leader",leader);
    }

    Map<String, Object> own(long actor) {
        var list = jdbc.sql("SELECT * FROM quest_party_applications WHERE account_id=? ORDER BY id DESC")
                .param(actor).query(QuestEnrollment::application).list();
        return Map.of("applications",list.stream().map(this::applicationView).toList());
    }

    Map<String, Object> decide(long actor, long id, String action) {
        var original = jdbc.sql("SELECT * FROM quest_party_applications WHERE id=?").param(id)
                .query(QuestEnrollment::application).optional().orElseThrow(QuestEnrollment::missing);
        boolean self = action.equals("confirm") || action.equals("withdraw");
        boolean leader = action.equals("approve") || action.equals("reject");
        if (!(self || leader) || self && original.account() != actor) throw missing();
        var party = seats.lock(original.party());
        if (leader && party.leader() != actor) throw missing();
        Paper paper = paper(original.paper(), "recruitment", true);
        if (!action.equals("withdraw") && !action.equals("reject")) requireOpen(paper);
        var app = jdbc.sql("SELECT * FROM quest_party_applications WHERE id=? FOR UPDATE").param(id)
                .query(QuestEnrollment::application).single();
        if (app.state().equals("confirmed") && action.equals("confirm")) return applicationView(app);
        if (app.state().equals("held") && !app.deadline().isAfter(now())) {
            if (action.equals("confirm")) throw conflict("hold_expired", "The reservation expired.");
            throw conflict("application_closed", "The application is no longer active.");
        }
        if (!app.state().equals("held") && !app.state().equals("pending")) {
            if (action.equals(app.state().equals("withdrawn") ? "withdraw" : app.state().equals("rejected") ? "reject" : ""))
                return applicationView(app);
            if (app.state().equals("expired") && action.equals("confirm")) throw conflict("hold_expired", "The reservation expired.");
            throw conflict("application_closed", "The application is no longer active.");
        }
        switch (action) {
            case "approve" -> {
                seats.requireFree(app.account());
                if (app.state().equals("held")) return applicationView(app);
                expire(party.id(), app.account());
                if (seats.openSeats(party.id()) == 0) throw conflict("party_full", "The last seat is already taken or reserved.");
                try {
                    jdbc.sql("""
                            UPDATE quest_party_applications SET state='held', deadline_at=clock_timestamp()+interval '2 minutes'
                            WHERE id=?
                            """).param(id).update();
                } catch (DuplicateKeyException e) {
                    throw conflict("player_already_has_hold", "The player already has a held seat.");
                }
            }
            case "confirm" -> {
                if (!app.state().equals("held")) throw conflict("hold_required", "The leader must reserve a seat first.");
                int accepted = jdbc.sql("""
                        UPDATE quest_party_applications SET state='confirmed', deadline_at=NULL
                        WHERE id=? AND deadline_at > clock_timestamp()
                        """).param(id).update();
                if (accepted != 1) throw conflict("hold_expired", "The reservation expired.");
                seats.join(party, actor, id);
            }
            case "reject", "withdraw" -> jdbc.sql("UPDATE quest_party_applications SET state=?, deadline_at=NULL WHERE id=?")
                    .params(action.equals("reject") ? "rejected" : "withdrawn",id).update();
            default -> throw missing();
        }
        return applicationView(jdbc.sql("SELECT * FROM quest_party_applications WHERE id=?").param(id)
                .query(QuestEnrollment::application).single());
    }

    private void expire(long party, long account) {
        jdbc.sql("""
                UPDATE quest_party_applications a SET state='expired', deadline_at=NULL
                WHERE a.state='held' AND (a.party_id=? OR a.account_id=?) AND (
                    a.deadline_at <= clock_timestamp() OR NOT EXISTS (
                        SELECT 1 FROM quest_board_posts p JOIN parties t ON t.id=p.party_id
                        WHERE p.id=a.paper_id AND p.status='open' AND p.expires_at > clock_timestamp() AND t.status='forming'))
                """).params(party,account).update();
    }

    private Paper paper(UUID id, String kind, boolean lock) {
        return jdbc.sql("""
                SELECT id,kind,audience,party_id,status,terms::text,
                    status='open' AND published_at <= clock_timestamp() AND expires_at > clock_timestamp(),
                    content->'en'->>'title', coalesce(content->'vi'->>'title', content->'en'->>'title')
                FROM quest_board_posts WHERE id=? AND kind=? AND published_at <= clock_timestamp()
                """ + (lock ? " FOR UPDATE" : "")).params(id,kind).query((rs,n) -> {
                    var terms = QuestBoardController.payload(rs.getString(6));
                    var cap = terms.get("capacity");
                    return new Paper(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getObject(4,Long.class),
                            rs.getString(5),rs.getBoolean(7),cap instanceof Number value ? value.longValue() : null, rs.getString(8), rs.getString(9));
                }).optional().orElseThrow(QuestEnrollment::missing);
    }

    private boolean audience(Paper p, long account) {
        return p.audience().equals("public") || seats.membership(account).filter(p.party()::equals).isPresent();
    }

    private static void requireOpen(Paper paper) {
        if (!paper.open()) throw conflict("board_post_closed", "This board paper is closed.");
    }

    private Map<String, Object> applicationView(Application a) {
        Instant now = now();
        var result = new LinkedHashMap<String,Object>();
        String state = a.state();
        Paper p = paper(a.paper(), "recruitment", false);
        result.put("title", p.title());
        result.put("title_vi", p.viTitle());
        if (state.equals("pending") || state.equals("held")) {
            if (!p.open() || !jdbc.sql("SELECT status='forming' FROM parties WHERE id=?").param(a.party()).query(Boolean.class).single()) {
                state = "closed";
            } else if (state.equals("held") && !a.deadline().isAfter(now)) {
                state = "expired";
            } else if (state.equals("pending") && seats.members(a.party()) >= PartySeats.CAPACITY) {
                state = "full";
            }
        }
        result.put("id",Long.toString(a.id()));
        result.put("paper_id",a.paper().toString());
        result.put("party_id",Long.toString(a.party()));
        result.put("account",Long.toString(a.account()));
        result.put("status",state);
        result.put("server_time",now.toString());
        if (state.equals("held")) result.put("deadline_at",a.deadline().toString());
        return result;
    }

    private Instant now() {
        return jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single().toInstant();
    }

    private static Application application(ResultSet row,int index) throws SQLException {
        var deadline = row.getObject("deadline_at",OffsetDateTime.class);
        return new Application(row.getLong("id"),row.getObject("paper_id",UUID.class),row.getLong("party_id"),
                row.getLong("account_id"),row.getString("state"),deadline == null ? null : deadline.toInstant());
    }

    private static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND,"board_post_not_found","This paper or action is unavailable."); }
    private static ApiException conflict(String code, String message) { return PartySeats.conflict(code,message); }
}
