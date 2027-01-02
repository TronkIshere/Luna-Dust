package lunadust.server.expeditions;

import java.util.*;
import lunadust.content.ContentJson;
import lunadust.runtime.CharacterJourney;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public final class CharacterLegacy {
    private final JdbcClient db;
    private final boolean trial;

    public CharacterLegacy(JdbcClient db, @Value("${luna.legacy.bond-relief:false}") boolean trial) {
        this.db = db;
        this.trial = trial;
    }

    void record(long account, String session, List<CharacterJourney> trips) {
        for (var t : trips) {
            if (!Set.of("knight","rogue","dustreader","barber_surgeon","priestess").contains(t.role())) continue;
            var peers = t.foughtTogether().stream().map(id -> id.contains(":") ? id : account + ":" + id).toList();
            db.sql("""
                    INSERT INTO character_journeys(account_id,expedition_id,member_id,role,level,route,tier,
                        company,fought_together,victories,boss,stilled,rescues,recoveries,relief)
                    VALUES (?,?,?,?,?,?,?,?::jsonb,?::jsonb,?,?,?,?,?,?) ON CONFLICT DO NOTHING
                    """).params(account, session, t.member(), t.role(), t.level(), t.route(), t.tier(),
                    ContentJson.write(t.company()), ContentJson.write(peers), t.victories(), t.boss(), t.stilled(),
                    t.rescues(), t.recoveries(), t.relief()).update();
        }
    }

    /** Two earlier expeditions with a shared victory. Repeated kills in one run count once. */
    public Map<String,List<String>> bonds(List<Long> crew) {
        if (!trial) return Map.of();
        var result = new TreeMap<String,List<String>>();
        db.sql("""
                SELECT account_id, member_id, peer
                FROM character_journeys CROSS JOIN LATERAL jsonb_array_elements_text(fought_together) AS peers(peer)
                WHERE account_id IN (:crew) AND split_part(peer,':',1) IN (:owners)
                GROUP BY account_id,member_id,peer HAVING count(*) >= 2 ORDER BY peer
                """).param("crew",crew).param("owners",crew.stream().map(String::valueOf).toList()).query((r,n) ->
                result.computeIfAbsent(r.getLong(1)+":"+r.getString(2), k -> new ArrayList<>()).add(r.getString(3))).list();
        return result;
    }

    private static final class Life {
        final String id, role;
        final List<Map<String,Object>> latest = new ArrayList<>();
        final Map<String,Integer> company = new TreeMap<>(), peers = new TreeMap<>();
        final Map<String,Object> milestones = new TreeMap<>();
        final Set<String> shared = new TreeSet<>();
        int trips, wins, returns, rescues, escapes, bossWins;
        Life(String id, String role) { this.id=id; this.role=role; }

        Map<String,Object> own(long account) {
            var companions = new ArrayList<Map<String,Object>>();
            String own = account + ":";
            company.forEach((key,count) -> companions.add(Map.of("member",key,"trips",count,
                    "together",peers.getOrDefault(own+key,0))));
            // Other owners' identities stay on the server. A private row represents one returning companion.
            peers.forEach((key,count) -> {
                if (!key.startsWith(own)) companions.add(Map.of("together",count));
            });
            return Map.of("member",id,"role",role,"recent",latest,"companions",companions,
                    "milestones",milestones,"shared",shared,"stats",Map.of("trips",trips,"victories",wins,
                    "extractions",returns,"rescues",rescues,"escapes",escapes,"bosses",bossWins));
        }
    }

    private Map<String,Life> lives(long owner) {
        var result = new TreeMap<String,Life>();
        db.sql("""
            SELECT j.*,s.ending,s.settled_at, c.entry->>'place' AS place,c.entry->>'cause' AS cause
            FROM character_journeys j JOIN settlements s USING(account_id,expedition_id)
            LEFT JOIN chronicle_entries c ON c.account_id=j.account_id AND c.expedition_id=j.expedition_id
                AND c.member_id=j.member_id AND c.kind='death'
            WHERE j.account_id=? ORDER BY s.settled_at DESC, j.expedition_id DESC
            """).param(owner).query((r,n)->{
                String id=r.getString("member_id"), role=r.getString("role");
                var life=result.computeIfAbsent(id,k->new Life(id,role));
                String route=r.getString("route"), boss=r.getString("boss"), ending=r.getString("ending");
                int saved=r.getInt("rescues"), escapes=r.getInt("recoveries"), victories=r.getInt("victories");
                String place=r.getString("place"), at=r.getTimestamp("settled_at").toInstant().toString();
                life.trips++;
                life.wins+=victories;
                life.rescues+=saved;
                life.escapes+=escapes;
                if (place==null && ending.endsWith("_extraction")) life.returns++;
                // Descending traversal overwrites the milestone with its earliest occurrence.
                if (!boss.isEmpty()) {
                    life.bossWins++;
                    life.milestones.put("boss",Map.of("route",route,"boss",boss,"stilled",r.getBoolean("stilled"),"at",at));
                }
                if (saved>0) life.milestones.put("rescue",Map.of("route",route,"at",at));
                if (escapes>0) life.milestones.put("escape",Map.of("route",route,"at",at));
                if (place!=null) life.milestones.put("memorial",Map.of("route",route,"at",at,"place",place,
                        "cause",Objects.toString(r.getString("cause"),"")));
                for(Object peer:(List<?>)ContentJson.read(r.getString("company"))) life.company.merge(peer.toString(),1,Integer::sum);
                for(Object peer:(List<?>)ContentJson.read(r.getString("fought_together"))) life.peers.merge(peer.toString(),1,Integer::sum);
                if (life.latest.size()<20) life.latest.add(Map.of("at",at,"level",r.getInt("level"),"route",route,
                        "tier",r.getString("tier"),"ending",ending,"fallen",place!=null,"victories",victories,"relief",r.getInt("relief")));
                return true;
            }).list();
        db.sql("SELECT member_id,kind FROM character_shares WHERE account_id=?").param(owner).query((r,n)->{
            var life=result.get(r.getString(1));
            return life!=null && life.shared.add(r.getString(2));
        }).list();
        return result;
    }

    public Map<String,Object> own(long owner) {
        return Map.of("characters",lives(owner).values().stream().map(life->life.own(owner)).toList(),"trial",trial);
    }

    public Map<String,Object> share(long owner,String id,String kind,boolean visible) {
        var life=lives(owner).get(id);
        if (life==null || !life.milestones.containsKey(kind))
            throw new ApiException(HttpStatus.NOT_FOUND,"unknown_milestone","No such milestone.");
        db.sql(visible ? "INSERT INTO character_shares(account_id,member_id,kind) VALUES (?,?,?) ON CONFLICT DO NOTHING"
                : "DELETE FROM character_shares WHERE account_id=? AND member_id=? AND kind=?").params(owner,id,kind).update();
        return own(owner);
    }

    public Map<String,Object> published(long owner) {
        var rows = new ArrayList<Map<String,Object>>();
        if (!db.sql("SELECT EXISTS (SELECT 1 FROM character_shares WHERE account_id=?)")
                .param(owner).query(Boolean.class).single()) return Map.of("published",rows);
        for (var life:lives(owner).values()) {
            for (String kind:life.shared) if (life.milestones.containsKey(kind))
                rows.add(Map.of("role",life.role,"kind",kind,"entry",life.milestones.get(kind)));
        }
        return Map.of("published",rows);
    }
}
