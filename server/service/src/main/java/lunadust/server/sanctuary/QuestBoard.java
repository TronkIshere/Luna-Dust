package lunadust.server.sanctuary;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.rules.DungeonRisk;
import lunadust.server.audit.AuditLog;
import lunadust.server.coop.BountyHunts;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
final class QuestBoard {
    private static final Set<String> KINDS = Set.of("expedition", "recruitment", "event", "bounty", "notice");
    private static final Set<String> PUBLISH_FIELDS = Set.of("kind", "audience", "party_id", "subject_id", "content",
            "starts_at", "venue", "capacity", "published_at", "expires_at", "urgent");
    private static final int PAGE_SIZE = 6;
    private static final Duration SNAPSHOT_TTL = Duration.ofMinutes(10);
    private static final String VISIBLE = """
            SELECT p.* FROM quest_board_posts p
            WHERE p.published_at <= statement_timestamp() AND p.expires_at > statement_timestamp()
              AND p.status <> 'withdrawn'
              AND (p.audience = 'public' OR EXISTS (
                  SELECT 1 FROM party_members m
                  WHERE m.party_id = p.party_id AND m.account_id = ? AND m.left_at IS NULL))
            """;
    private record Paper(UUID id, long publisher, String kind, String audience, Long party, String subject,
                         Map<?, ?> content, Map<?, ?> terms, String status, Instant expires) {}
    private record Party(long leader) {}
    private record Snapshot(long viewer, String kind, String locale, String revision, Instant expires,
                            List<Map<String, Object>> rows) {}
    private record Cursor(UUID id, int page) {}

    private final JdbcClient jdbc;
    private final AuditLog audit;
    private final Expeditions expeditions;
    private final BountyHunts bounties;
    private final PartySeats partySeats;
    final QuestContracts contracts;
    // shortcut: snapshots live on this service instance; use shared storage before scaling out.
    private final LinkedHashMap<UUID, Snapshot> snapshots = new LinkedHashMap<>();

    QuestBoard(JdbcClient jdbc, AuditLog audit, Expeditions expeditions, BountyHunts bounties, PartySeats partySeats, QuestContracts contracts) {
        this.contracts=contracts;
        this.jdbc = jdbc;
        this.audit = audit;
        this.expeditions = expeditions;
        this.bounties = bounties;
        this.partySeats = partySeats;
    }

    Map<String, Object> page(long actor, String kind, String requestedLocale, String token) {
        if (!kind.equals("all") && !KINDS.contains(kind)) throw bad("Unknown paper type.");
        String locale = "vi".equals(requestedLocale) ? "vi" : "en";
        if (kind.equals("expedition") || kind.equals("all")) contracts.refresh();
        List<Paper> eligible = jdbc.sql(VISIBLE + """
                AND p.status = 'open' AND (? = 'all' OR p.kind = ?)
                ORDER BY pinned DESC, urgent DESC, published_at DESC, id
                """).params(actor, kind, kind).query(QuestBoard::paper).list();
        List<Map<String, Object>> details = eligible.stream().map(p -> view(p, locale))
                .filter(p -> List.of("open", "full").contains(p.get("status"))).toList();
        var revision = QuestBoardController.hash(ContentJson.write(details));
        List<Map<String, Object>> rows = details.stream().map(QuestBoard::summary).toList();
        var now = Instant.now();
        Cursor cursor;
        Snapshot snapshot;
        synchronized (snapshots) {
            snapshots.values().removeIf(s -> !s.expires().isAfter(now));
            if (token == null) {
                UUID id = snapshots.entrySet().stream().filter(entry -> matches(entry.getValue(), actor, kind, locale, revision))
                        .map(Map.Entry::getKey).findFirst().orElseGet(UUID::randomUUID);
                if (snapshots.size() >= 1024 && !snapshots.containsKey(id)) snapshots.pollFirstEntry();
                snapshot = snapshots.computeIfAbsent(id, ignored ->
                        new Snapshot(actor, kind, locale, revision, now.plus(SNAPSHOT_TTL), rows));
                cursor = new Cursor(id, 1);
            } else {
                cursor = cursor(token);
                snapshot = snapshots.get(cursor.id());
                if (snapshot == null || !matches(snapshot, actor, kind, locale, snapshot.revision())) throw stale();
            }
        }
        if (token != null) {
            var current = new HashMap<Object, Map<String, Object>>();
            for (var row : rows) current.put(row.get("id"), row);
            // A snapshot can ignore additions, but must never disclose a revoked, expired or changed paper.
            if (snapshot.rows().stream().anyMatch(row -> !row.equals(current.get(row.get("id"))))) throw stale();
        }
        int from = (cursor.page() - 1) * PAGE_SIZE;
        int total = snapshot.rows().size();
        if (from < 0 || from >= Math.max(1, total)) throw stale();
        var response = new LinkedHashMap<String, Object>();
        response.put("revision", snapshot.revision());
        response.put("page", cursor.page());
        response.put("total", total);
        response.put("previous_cursor", cursor.page() == 1 ? null : cursor.id() + "." + (cursor.page() - 1));
        response.put("next_cursor", from + PAGE_SIZE >= total ? null : cursor.id() + "." + (cursor.page() + 1));
        response.put("posts", snapshot.rows().subList(from, Math.min(total, from + PAGE_SIZE)));
        return response;
    }

    Map<String, Object> detail(long actor, UUID id, String locale) {
        Paper p = jdbc.sql(VISIBLE + " AND p.id = ?").params(actor, id).query(QuestBoard::paper).optional()
                .orElseThrow(QuestBoard::missing);
        String language="vi".equals(locale)?"vi":"en";
        if ("hunt".equals(p.terms().get("objective"))) {
            contracts.refresh();
            var replacement=jdbc.sql(VISIBLE+" AND p.issue_key LIKE split_part(?::text,':',1)||':%' AND p.status='open' AND p.subject_id=?")
                    .params(actor,p.terms().get("version"),p.subject()).query(QuestBoard::paper).optional();
            if(replacement.isPresent() && !replacement.get().id().equals(id)){
                var current=view(replacement.get(),language);
                current.put("previous",QuestContracts.detail(p.subject(),p.terms(),p.expires(),language.equals("vi")));
                return current;
            }
        }
        var result = view(p, language);
        if ("rescue".equals(p.terms().get("objective")) && contracts.requestedBy(actor, id)) {
            result.put("own_request", true);
        }
        return result;
    }

    // The controller runs writes and audit entries inside the Idempotency transaction.
    Map<String, Object> publish(long actor, Map<?, ?> fields) {
        allowed(fields, PUBLISH_FIELDS);
        String kind = text(fields.get("kind"), 16);
        String audience = text(fields.get("audience"), 8);
        if (!KINDS.contains(kind) || !Set.of("public", "party").contains(audience)) throw bad("Invalid type or audience.");
        boolean recruitment = kind.equals("recruitment");
        Long party = fields.containsKey("party_id") ? positive(fields.get("party_id")) : null;
        if ((recruitment || audience.equals("party")) != (party != null)) throw bad("An owning party is required.");
        if (recruitment && !audience.equals("public") || !audience.equals("public") && Set.of("expedition", "bounty").contains(kind))
            throw bad("This type is published to the public board.");
        writeAccess(actor, kind, audience, party);
        if (!kind.equals("event") && (fields.containsKey("starts_at") || fields.containsKey("capacity") || fields.containsKey("venue")))
            throw bad("Only an event has a time, capacity and venue.");
        if (!Set.of("expedition","bounty","recruitment").contains(kind) && fields.containsKey("subject_id"))
            throw bad("This paper does not accept an external subject.");
        Instant now = Instant.now();
        Instant published = fields.containsKey("published_at") ? instant(fields.get("published_at")) : now;
        Instant expiry = instant(fields.get("expires_at"));
        if (!expiry.isAfter(published) || !expiry.isAfter(now)) throw bad("The expiry must follow publication.");
        if (fields.containsKey("urgent") && !(fields.get("urgent") instanceof Boolean)) throw bad("Urgency must be true or false.");
        var subject = kind.equals("expedition") || kind.equals("bounty") ? text(fields.get("subject_id"), 128) : null;
        var terms = new LinkedHashMap<String, Object>();
        if (kind.equals("expedition")) {
            if (!expeditions.cooperativeRoutes().contains(subject)) throw bad("Unknown expedition route.");
        } else if (kind.equals("bounty")) {
            if (bounties.questBounty(subject).isEmpty()) throw bad("Unknown or closed bounty contract.");
        } else if (recruitment) {
            var route = text(fields.get("subject_id"), 128);
            if (!expeditions.cooperativeRoutes().contains(route)) throw bad("Unknown expedition route.");
            terms.put("contract", route);
            subject = Long.toString(party);
            jdbc.sql("""
                    UPDATE quest_board_posts SET status = 'closed' WHERE party_id = ? AND kind = 'recruitment'
                    AND status = 'open' AND expires_at <= statement_timestamp()
                    """).param(party).update();
        } else if (kind.equals("event")) {
            var starts = instant(fields.get("starts_at"));
            if (!starts.isAfter(now) || starts.isBefore(published) || expiry.isAfter(starts))
                throw bad("The event must start after publication and its signup deadline.");
            terms.put("starts_at", starts.toString());
            terms.put("venue", text(fields.get("venue"), 100));
            if (fields.containsKey("capacity")) terms.put("capacity", positive(fields.get("capacity")));
        }
        var id = jdbc.sql("""
                INSERT INTO quest_board_posts (publisher_id, kind, audience, party_id, subject_id, content, terms, urgent, published_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?, ?) ON CONFLICT DO NOTHING RETURNING id
                """).param(actor).param(kind).param(audience).param(party).param(subject)
                .param(ContentJson.write(content(fields.get("content")))).param(ContentJson.write(terms))
                .param(Boolean.TRUE.equals(fields.get("urgent"))).param(utc(published)).param(utc(expiry))
                .query(UUID.class).optional().orElseThrow(() -> error(HttpStatus.CONFLICT, "board_recruitment_exists",
                        "This party already has a recruitment paper."));
        audit.record(actor, "quest_board.publish", id.toString(), ContentJson.write(Map.of("kind",kind,"audience",audience)));
        return Map.of("id",id.toString());
    }

    Map<String, Object> manage(long actor, UUID id, String action, Map<?, ?> fields) {
        Paper paper = jdbc.sql("SELECT * FROM quest_board_posts WHERE id = ?").param(id)
                .query(QuestBoard::paper).optional().orElseThrow(QuestBoard::missing);
        if(paper.terms().containsKey("version") && action.equals("edit")) throw locked();
        boolean publicPaper = paper.audience().equals("public");
        if (publicPaper && action.equals("pin")) staffAccess(actor);
        else if (!(publicPaper && Set.of("close", "cancel", "withdraw").contains(action) && isStaff(actor)))
            writeAccess(actor, paper.kind(), paper.audience(), paper.party());
        Paper locked = jdbc.sql("SELECT * FROM quest_board_posts WHERE id = ? AND expires_at > statement_timestamp() FOR UPDATE")
                .param(id).query(QuestBoard::paper).optional().orElseThrow(QuestBoard::missing);
        if (locked.status().equals("withdrawn")) throw missing();
        var details = new LinkedHashMap<String,Object>();
        switch (action) {
            case "edit" -> {
                allowed(fields, Set.of("content"));
                if (!locked.status().equals("open")) throw locked();
                jdbc.sql("UPDATE quest_board_posts SET content = ?::jsonb WHERE id = ?")
                        .params(ContentJson.write(content(fields.get("content"))), id).update();
            }
            case "pin" -> {
                allowed(fields, Set.of("pinned", "reason"));
                if (!locked.status().equals("open")) throw locked();
                if (!(fields.get("pinned") instanceof Boolean pinned)) throw bad("Specify whether to pin the paper.");
                details.put("reason", text(fields.get("reason"), 240));
                details.put("pinned", pinned);
                jdbc.sql("UPDATE quest_board_posts SET pinned = ? WHERE id = ?").params(pinned, id).update();
            }
            case "close", "cancel", "withdraw" -> {
                allowed(fields, Set.of("reason"));
                if (!action.equals("withdraw") && !locked.status().equals("open")) throw locked();
                details.put("reason", text(fields.get("reason"), 240));
                String status = action.equals("close") ? "closed" : action.equals("cancel") ? "cancelled" : "withdrawn";
                jdbc.sql("UPDATE quest_board_posts SET status = ? WHERE id = ?").params(status, id).update();
            }
            default -> throw missing();
        }
        audit.record(actor, "quest_board." + action, id.toString(), ContentJson.write(details));
        return Map.of("id", id.toString());
    }

    private Map<String,Object> view(Paper p, String locale) {
        boolean vi = locale.equals("vi");
        var copy = (Map<?, ?>) p.content().get(locale);
        if (copy == null) copy = (Map<?, ?>) p.content().get("en");
        var facts = new ArrayList<Map<String,String>>();
        var status = p.status();
        switch (p.kind()) {
            case "notice" -> {
                fact(facts, "publisher", vi ? "Người đăng" : "Publisher", p.publisher());
                fact(facts, "scope", vi ? "Phạm vi" : "Audience",
                        p.audience().equals("public") ? (vi ? "Hội Quán" : "Sanctuary") : (vi ? "Tổ đội" : "Party"));
            }
            case "event" -> {
                fact(facts, "starts_at", vi ? "Bắt đầu" : "Starts", p.terms().get("starts_at"));
                fact(facts, "venue", vi ? "Địa điểm" : "Venue", p.terms().get("venue"));
                if (p.terms().containsKey("capacity")) fact(facts, "capacity", vi ? "Sức chứa" : "Capacity", p.terms().get("capacity"));
            }
            case "recruitment" -> {
                Party party = party(p.party(), false);
                int seats = party == null ? 0 : partySeats.openSeats(p.party());
                if (status.equals("open")) status = party == null ? "closed" : seats == 0 ? "full" : "open";
                fact(facts,"contract",vi ? "Hợp đồng" : "Contract",p.terms().get("contract"));
                fact(facts,"open_seats",vi ? "Chỗ trống" : "Open seats",seats);
                fact(facts,"departure",vi ? "Khởi hành" : "Departure",vi ? "Sau khi tổ đội sẵn sàng" : "When the party is ready");
            }
            case "expedition" -> {
                if (status.equals("open") && !expeditions.cooperativeRoutes().contains(p.subject())) status = "closed";
                fact(facts,"difficulty",vi ? "Độ khó" : "Difficulty",vi ? "Chọn khi chuẩn bị" : "Selected in preparation");
                fact(facts,"duration",vi ? "Thời lượng" : "Duration",vi ? "Chưa đo" : "Unmeasured");
                fact(facts,"reward",vi ? "Phần thưởng" : "Rewards",vi ? "Theo kết quả viễn chinh" : "Determined by expedition result");
                fact(facts,"minimum_players",vi ? "Người chơi tối thiểu" : "Minimum players",1);
                fact(facts,"minimum_ready_characters",vi ? "Nhân vật sẵn sàng tối thiểu" : "Minimum ready characters",
                        vi ? "Theo chế độ chuẩn bị" : "Depends on preparation mode");
                fact(facts,"hazards",vi ? "Hiểm họa" : "Hazards",vi ? "Xem trước khi khởi hành" : "See the preparation preview");
                fact(facts,"death_risk_target",vi ? "Chuyến có tử trận (mục tiêu tối đa)" : "Runs with casualties (target maximum)",
                        "%s %d%% / %s %d%% / %s %d%% / %s %d%%".formatted(
                                vi ? "Dễ" : "Easy", DungeonRisk.target("easy"), vi ? "Trung bình" : "Medium",
                                DungeonRisk.target("medium"), vi ? "Khó" : "Hard", DungeonRisk.target("hard"),
                                vi ? "Địa ngục" : "Hell", DungeonRisk.target("hell")));
                fact(facts,"full_extraction",vi ? "Hoàn thành trọn vẹn" : "Full extraction",
                        vi ? "Hạ boss, lấy vật chứng và rút thành công. Càng lên độ khó cao, càng khó hoàn tất."
                                : "Defeat the boss, recover the evidence and extract. Completion is harder at higher tiers.");
            }
            case "bounty" -> {
                var target = bounties.questBounty(p.subject());
                if (target.isEmpty() && status.equals("open")) status = "closed";
                target.ifPresent(contract -> {
                    fact(facts,"target",vi ? "Mục tiêu" : "Target",contract.target());
                    fact(facts,"area",vi ? "Khu vực" : "Area",vi ? "Khu săn truy nã" : "Bounty area");
                    fact(facts,"reward",vi ? "Phần thưởng" : "Reward",contract.rewardGold() + (vi ? " Vàng" : " Gold"));
                });
                fact(facts,"deadline",vi ? "Hạn chót" : "Deadline",p.expires());
            }
            default -> throw new IllegalStateException("Unknown board kind");
        }
        var response = new LinkedHashMap<String,Object>();
        response.put("id",p.id().toString());
        response.put("kind",p.kind());
        response.put("title",copy.get("title"));
        response.put("summary",copy.get("summary"));
        response.put("status",status);
        response.put("body",copy.get("body"));
        response.put("facts",facts);
        response.put("deadline",p.expires().toString());
        response.put("publisher",p.publisher()==0 ? (vi?"Hội Quán":"Guild Hall") : "#"+p.publisher());
        if (p.terms().containsKey("version")) {
            response.put("writ",QuestContracts.detail(p.subject(),p.terms(),p.expires(),vi));
            response.put("facts",List.of());
        }
        response.put("subject_id",p.kind().equals("event") ? p.id().toString() : p.subject());
        return response;
    }

    private static Map<String,Object> summary(Map<String,Object> detail) {
        return Map.of("id",detail.get("id"),"kind",detail.get("kind"),"title",detail.get("title"),
                "summary",detail.get("summary"),"status",detail.get("status"));
    }

    private void writeAccess(long actor, String kind, String audience, Long id) {
        if (kind.equals("recruitment") || audience.equals("party")) {
            Party party = party(id, true);
            if (party == null || party.leader() != actor) throw error(HttpStatus.FORBIDDEN,"board_forbidden","Only the current party leader can manage this paper.");
        } else staffAccess(actor);
    }

    private boolean isStaff(long actor) {
        return jdbc.sql("SELECT 'ADMIN' = ANY(roles) FROM accounts WHERE id = ?").param(actor).query(Boolean.class).single();
    }

    private void staffAccess(long actor) {
        if (!isStaff(actor)) throw error(HttpStatus.FORBIDDEN,"board_forbidden","This public board action requires Sanctuary staff.");
    }

    private Party party(long id, boolean lock) {
        String sql = """
                SELECT p.leader_account_id,
                    EXISTS (SELECT 1 FROM party_members WHERE party_id = p.id AND account_id = p.leader_account_id AND left_at IS NULL)
                FROM parties p WHERE p.id = ? AND p.status = 'forming'
                """;
        return jdbc.sql(lock ? sql + " FOR UPDATE" : sql).param(id)
                .query((rs,n) -> rs.getBoolean(2) ? new Party(rs.getLong(1)) : null).optional().orElse(null);
    }

    private static Paper paper(ResultSet rs, int index) throws SQLException {
        return new Paper(rs.getObject("id",UUID.class),rs.getLong("publisher_id"),rs.getString("kind"),rs.getString("audience"),
                rs.getObject("party_id",Long.class),rs.getString("subject_id"),QuestBoardController.payload(rs.getString("content")),
                QuestBoardController.payload(rs.getString("terms")),rs.getString("status"), rs.getObject("expires_at", OffsetDateTime.class).toInstant());
    }

    private static Map<String, Object> content(Object fields) {
        if (!(fields instanceof Map<?, ?> languages) || !languages.containsKey("en")) throw bad("English paper text is required.");
        allowed(languages, Set.of("en", "vi"));
        var normalized = new LinkedHashMap<String,Object>();
        for (var row : languages.entrySet()) {
            if (!(row.getValue() instanceof Map<?, ?> values)) throw bad("Invalid paper text.");
            allowed(values, Set.of("title","summary","body"));
            normalized.put((String)row.getKey(), Map.of("title",text(values.get("title"),100),
                    "summary",text(values.get("summary"),180),"body",text(values.get("body"),1600)));
        }
        return normalized;
    }

    private static String text(Object value, int max) {
        if (!(value instanceof String s) || s.isBlank() || s.strip().length()>max || s.indexOf('\0')>=0)
            throw bad("Missing or invalid text.");
        return s.strip();
    }
    private static long positive(Object value) {
        if (value instanceof Long n && n > 0) return n;
        if (value instanceof String s && s.matches("[1-9][0-9]{0,18}")) {
            try { return Long.parseLong(s); } catch (NumberFormatException ignored) { }
        }
        throw bad("Expected a positive integer.");
    }
    private static Instant instant(Object field) {
        try { return Instant.parse(text(field, 40)); }
        catch (java.time.format.DateTimeParseException invalid) { throw bad("Specify a UTC timestamp."); }
    }
    private static OffsetDateTime utc(Instant time) { return OffsetDateTime.ofInstant(time, ZoneOffset.UTC); }
    private static void allowed(Map<?, ?> fields, Set<String> keys) {
        if (!keys.containsAll(fields.keySet())) throw bad("Unexpected Quest Board field.");
    }
    private static void fact(List<Map<String,String>> facts, String key, String label, Object value) {
        facts.add(Map.of("key",key,"label",label,"value",String.valueOf(value)));
    }
    private static boolean matches(Snapshot snapshot, long actor, String kind, String locale, String revision) {
        return snapshot.viewer() == actor && snapshot.kind().equals(kind) && snapshot.locale().equals(locale) && snapshot.revision().equals(revision);
    }
    private static Cursor cursor(String token) {
        if (token.length() > 45) throw stale();
        try {
            String[] parts = token.split("\\.",-1);
            if (parts.length != 2 || !parts[1].matches("[1-9][0-9]{0,6}")) throw stale();
            return new Cursor(UUID.fromString(parts[0]),Integer.parseInt(parts[1]));
        } catch (IllegalArgumentException invalid) { throw stale(); }
    }
    private static ApiException error(HttpStatus status, String code, String message) { return new ApiException(status,code,message); }
    static ApiException bad(String message) { return error(HttpStatus.BAD_REQUEST,"invalid_request",message); }
    private static ApiException missing() { return error(HttpStatus.NOT_FOUND,"board_post_not_found","Paper unavailable."); }
    private static ApiException stale() { return error(HttpStatus.CONFLICT,"board_snapshot_expired","Refresh the Quest Board."); }
    private static ApiException locked() { return error(HttpStatus.CONFLICT,"board_post_closed","The paper is closed."); }
}
