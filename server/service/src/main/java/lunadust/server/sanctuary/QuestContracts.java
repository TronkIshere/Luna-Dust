package lunadust.server.sanctuary;

import java.time.*;
import java.util.*;
import lunadust.server.worldstate.WorldCycles;
import lunadust.content.ContentJson;
import lunadust.runtime.CharacterJourney;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** World notices are offers, never the source of truth for an expedition already under way. */
@Service
public class QuestContracts {
    private final JdbcClient db;

    private final WorldCycles cycles;

    public QuestContracts(JdbcClient db, WorldCycles cycles) {
        this.db = db;
        this.cycles = cycles;
    }

    private record Place(String en,String vi,String clue,String trace) {}
    private static final Map<String,Place> PLACES = Map.of(
        "canto1:root_mother",new Place("Ossuary Well","Giếng Hài Cốt",
            "Three knocks each time the bucket drops. Last night it came up full of young roots.",
            "Ba tiếng gõ vọng lên mỗi lần thả gàu. Đêm qua, chiếc gàu trở về đầy rễ non."),
        "canto1:moonwatch_beast",new Place("Moonwatch Temple","Đền Vọng Nguyệt",
            "The monks swept the hall before dusk. A second trail of prints follows the broom.",
            "Các tu sĩ quét sân trước chiều tối. Sau từng vệt chổi lại có thêm một hàng dấu chân."),
        "canto1:tide_eye_matriarch",new Place("Riptide Caverns","Hang Triều Xoáy",
            "The divers counted thirteen eyes under the tide. This morning one of the shells lay open.",
            "Thợ lặn đếm được mười ba con mắt dưới làn nước. Sáng nay một vỏ trứng đã mở."),
        "canto1:tidewarden",new Place("Tidewarden’s Grotto","Hang sâu",
            "No ship has docked in years. An anchor still strikes the rocks at low tide.",
            "Đã nhiều năm không tàu nào cập bến. Nước rút, vẫn có tiếng neo đập vào đá."));
    private static final List<String> ORDER=List.of("canto1:root_mother","canto1:moonwatch_beast",
            "canto1:tide_eye_matriarch","canto1:tidewarden");

    private record Pulse(long window,long revision,int oil,boolean stirred) {
        String key(){ return "hunt:"+window+":"+revision+":"+stirred; }
        String route(){ return ORDER.get(Math.floorMod(window,ORDER.size())); }
    }

    // The current region has one rotating hunt. A Dust-bearing return can raise the watch once per window.
    private Pulse pulse() {
        return db.sql("""
            WITH watch AS (SELECT date_bin(interval '6 hours',statement_timestamp(),timestamptz 'epoch') AS start)
            SELECT extract(epoch from start)::bigint/21600,coalesce(w.id,0),
                coalesce((w.definition->>'light_decay_per_move')::int,0),
                EXISTS (SELECT 1 FROM settlements s WHERE s.settled_at>=start AND s.dust_awarded>0)
            FROM watch LEFT JOIN LATERAL (SELECT id,definition FROM world_modifier_activations
                WHERE region='ruins' ORDER BY id DESC LIMIT 1) w ON true
            """).query((r,n)->new Pulse(r.getLong(1),r.getLong(2),r.getInt(3),r.getBoolean(4))).single();
    }

    @Transactional
    public void refresh(){
        refreshOutbreak();
        var now=pulse();
        if (db.sql("SELECT EXISTS(SELECT 1 FROM quest_board_posts WHERE issue_key=?)")
                .param(now.key()).query(Boolean.class).single()) return;
        db.sql("SELECT pg_advisory_xact_lock(124518)").query((r,n)->true).single();
        now=pulse();
        db.sql("""
            UPDATE quest_board_posts SET status='closed' WHERE issue_key LIKE 'hunt:%'
              AND status='open' AND issue_key<>?
            """).param(now.key()).update();
        int gold=50+(now.stirred()?10:0)+(now.oil()>0?15:0);
        issue(now.route(),null,now.key(),gold,now.oil(),now.stirred(),
                Instant.ofEpochSecond((now.window()+1)*21600));
    }

    /** #519: the region in outbreak always has its own hunt beside the rotating one. Only a hunt there can end it. */
    private void refreshOutbreak(){
        var key=cycles.outbreak().map(WorldCycles.Outbreak::key).orElse("");
        if (db.sql("""
            SELECT (SELECT count(*) FROM quest_board_posts WHERE issue_key LIKE 'outbreak:%' AND status='open' AND issue_key<>?)=0
                AND (?='' OR EXISTS (SELECT 1 FROM quest_board_posts WHERE issue_key=?))
            """).params(key,key,key).query(Boolean.class).single()) return;
        db.sql("SELECT pg_advisory_xact_lock(124518)").query((r,n)->true).single();
        var now=cycles.outbreak();
        db.sql("""
            UPDATE quest_board_posts SET status='closed' WHERE issue_key LIKE 'outbreak:%'
              AND status='open' AND issue_key<>?
            """).param(now.map(WorldCycles.Outbreak::key).orElse("")).update();
        // The base hunt pay. The separate outbreak bonus (519.3) is not enabled.
        now.ifPresent(o->issue(o.route(),null,o.key(),50,0,false,o.deadline().toInstant()));
    }

    /** A real, owned death is required. Neither the casualty nor the lost equipment changes hands. */
    Map<String,Object> request(long actor) {
        var source=db.sql("""
            SELECT c.id,j.route FROM chronicle_entries c JOIN character_journeys j
              USING(account_id,expedition_id,member_id)
            WHERE c.kind='death' AND c.account_id=:owner AND j.route IN (:routes)
              AND NOT EXISTS (SELECT 1 FROM quest_board_posts p WHERE p.rescue_origin=c.id)
            ORDER BY c.id DESC LIMIT 1 FOR UPDATE OF c
            """).param("owner",actor).param("routes",ORDER)
                .query((r,n)->Map.entry(r.getLong(1),r.getString(2))).optional().orElseThrow(QuestContracts::unavailable);
        var id=issue(source.getValue(),source.getKey(),"rescue:"+source.getKey(),30,0,false,
                Instant.now().plus(Duration.ofHours(24)));
        return Map.of("id",id.toString());
    }

    boolean requestedBy(long actor, UUID paper) {
        return db.sql("""
            SELECT EXISTS (SELECT 1 FROM quest_board_posts p JOIN chronicle_entries c ON c.id=p.rescue_origin
                WHERE p.id=? AND c.account_id=?)
            """).params(paper, actor).query(Boolean.class).single();
    }

    /**
     * The rotating hunt is reissued when its terms change. One account is paid once per watch, and may retry a failed
     * hunt only on the reissued paper. An outbreak has one paper, which can be retried until it pays.
     */
    boolean huntTaken(long actor, UUID paper) {
        return db.sql("""
            SELECT EXISTS (SELECT 1 FROM quest_board_posts p
                JOIN quest_board_posts q ON q.id=p.id OR (q.issue_key LIKE 'hunt:%'
                    AND split_part(q.issue_key,':',2)=split_part(p.issue_key,':',2))
                JOIN quest_contracts c ON c.paper_id=q.id AND c.account_id=?
                WHERE p.id=? AND (c.paid IS DISTINCT FROM 0 AND p.issue_key LIKE 'outbreak:%'
                    OR (c.paid IS DISTINCT FROM 0 OR q.id=p.id) AND p.issue_key LIKE 'hunt:%'))
            """).params(actor, paper).query(Boolean.class).single();
    }

    private UUID issue(String route,Long origin,String key,int gold,int oil,boolean stirred,Instant end){
        var place=PLACES.get(route);
        boolean rescue=origin!=null;
        String type=rescue?"rescue":"hunt";
        boolean outbreak=key.startsWith("outbreak:");
        var terms=Map.of("objective",type,"reward",gold,"risk",outbreak?"outbreak":oil+":"+stirred,"oil",oil,"stirred",stirred,
                "outbreak",outbreak,"version",key);
        var copy=Map.of("en",Map.of("title",(rescue?"The missing tag — ":outbreak?"Outbreak hunt — ":"Hunt — ")+place.en(),
                "summary",rescue?"Return a trace of the lost.":"Bring back proof of the kill.",
                "body",rescue?"Someone tied a red thread to the last lamp. Its other end is torn.":place.clue()),
            "vi",Map.of("title",(rescue?"Thẻ đồng thất lạc — ":outbreak?"Lệnh săn Bùng phát — ":"Lệnh săn — ")+place.vi(),
                "summary",rescue?"Mang về dấu vết người mất tích.":"Mang về vật chứng sau khi hạ thủ lĩnh.",
                "body",rescue?"Có người buộc một sợi chỉ đỏ vào chiếc đèn cuối cùng. Đầu kia đứt ngang.":place.trace()));
        return db.sql("""
            INSERT INTO quest_board_posts(kind,audience,subject_id,content,terms,published_at,expires_at,issue_key,rescue_origin,urgent)
            VALUES ('expedition','public',?,?::jsonb,?::jsonb,clock_timestamp(),?,?,?,?)
            ON CONFLICT DO NOTHING RETURNING id
            """).param(route).param(ContentJson.write(copy)).param(ContentJson.write(terms))
                .param(end.atOffset(ZoneOffset.UTC)).param(key).param(origin).param(outbreak).query(UUID.class).optional()
                .orElseGet(()->db.sql("SELECT id FROM quest_board_posts WHERE issue_key=?").param(key).query(UUID.class).single());
    }

    static Map<String,Object> detail(String route,Map<?,?> terms,Instant expiry,boolean vi){
        var place=PLACES.get(route);
        boolean rescue="rescue".equals(terms.get("objective"));
        int oil=((Number)terms.get("oil")).intValue();
        boolean stirred=Boolean.TRUE.equals(terms.get("stirred"));
        return Map.ofEntries(Map.entry("type",terms.get("objective")),Map.entry("reward",terms.get("reward")),
                Map.entry("location",vi?place.vi():place.en()),Map.entry("publisher",vi?"Hội Quán":"Guild Hall"),
                Map.entry("difficulty",vi?"Chọn khi chuẩn bị":"Choose in preparation"),
                Map.entry("deadline",expiry.toString()),
                Map.entry("hazard",Boolean.TRUE.equals(terms.get("outbreak"))?(vi?"Vùng đang Bùng phát":"Region in outbreak"):oil>0?(vi?"Hao đèn mỗi bước  ":"Light per move  ")+oil:
                    stirred?(vi?"Bụi vừa được đưa về":"Dust recovered"):(vi?"Quái tuần tra":"Roaming enemies")),
                Map.entry("required",rescue?(vi?"Thắng một trận để tìm thẻ đồng rồi rút an toàn.":"Win a battle to find the tag and extract safely."):
                    (vi?"Hạ thủ lĩnh, lấy vật chứng và rời qua cửa chính.":"Slay the boss, recover evidence and take the main exit.")),
                Map.entry("optional",vi?"Ghi lại đường về trại nghỉ.":"Chart the path back to camp."));
    }

    public static ApiException unavailable(){
        return new ApiException(HttpStatus.CONFLICT,"board_paper_unavailable","No eligible contract. Reopen the board.");
    }

    public void bind(UUID paper,List<Long> players,String session,String tier) {
        if(paper==null)return;
        var spec=db.sql("""
            SELECT p.issue_key,c.account_id FROM quest_board_posts p
            LEFT JOIN chronicle_entries c ON c.id=p.rescue_origin WHERE p.id=? AND p.issue_key IS NOT NULL
            FOR UPDATE OF p
            """).param(paper).query((r,n)->Map.entry(r.getString(1),r.getLong(2))).optional();
        if(spec.isEmpty())return;
        var key=spec.get().getKey();
        boolean rescue=key.startsWith("rescue:");
        if(rescue && players.contains(spec.get().getValue()) || !rescue && !key.equals(key.startsWith("outbreak:")
                ?cycles.outbreak().map(WorldCycles.Outbreak::key).orElse(""):pulse().key()))throw unavailable();
        // Check the deadline after acquiring the lock. All participants share the same instant.
        var instant=db.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single();
        for(long account:players){
            if(huntTaken(account,paper))throw unavailable();
            int count=db.sql("""
                INSERT INTO quest_contracts(account_id,expedition_id,paper_id,route,objective,amount,tier,departed_at)
                SELECT ?,?,id,subject_id,terms->>'objective',(terms->>'reward')::int,?,?
                FROM quest_board_posts WHERE id=? AND status='open' AND published_at<=? AND expires_at>?
                ON CONFLICT DO NOTHING
                """).params(account,session,tier,instant,paper,instant,instant).update();
            if(count!=1)throw unavailable();
        }
        if(rescue)db.sql("UPDATE quest_board_posts SET status='closed' WHERE id=?").param(paper).update();
    }

    public int resolve(long account,String session,String ending,List<CharacterJourney> heroes){
        boolean full="full_extraction".equals(ending);
        boolean safe=full||"partial_extraction".equals(ending);
        String boss=heroes.stream().map(CharacterJourney::boss).filter(b->!b.isBlank()).findFirst().orElse("");
        boolean trace=heroes.stream().anyMatch(h->h.victories()>0);
        int paid = db.sql("""
            UPDATE quest_contracts SET paid=CASE
              WHEN objective='hunt' AND route=? AND ? THEN amount
              WHEN objective='rescue' AND ? THEN amount ELSE 0 END
            WHERE account_id=? AND expedition_id=? AND paid IS NULL RETURNING paid
            """).params(boss,full,safe&&trace,account,session).query(Integer.class).optional().orElse(0);
        if (paid > 0) cycles.paidContract(account,session);
        else if (full && !boss.isBlank()) cycles.bossWin(account,session,boss);
        return paid;
    }

    public int outbreakBonus(long account,String session,Instant bossAt){
        return cycles.bonus(account,session,bossAt);
    }

    public Map<String,Object> history(long account){
        return Map.of("contracts",db.sql("""
            SELECT paper_id,route,objective,amount,tier,paid,expedition_id FROM quest_contracts WHERE account_id=?
            ORDER BY paid IS NULL DESC,departed_at DESC LIMIT 20
            """).param(account).query((r,n)->Map.of("id",r.getString(1),"route",r.getString(2),
                "objective",r.getString(3),"reward",r.getInt(4),"tier",r.getString(5),
                "session",r.getString(7),"status",r.getObject(6)==null?"active":r.getInt(6)>0?"paid":"failed")).list());
    }
}
