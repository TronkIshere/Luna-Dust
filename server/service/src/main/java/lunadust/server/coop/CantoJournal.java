package lunadust.server.coop;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import lunadust.server.web.ApiException;

/** Personal progress is derived from committed first clears, never from local saves or a leader's flags. */
@Component
final class CantoJournal {
    static final List<String> ROUTES = List.of("canto1:root_mother", "canto1:moonwatch_beast",
            "canto1:tide_eye_matriarch", "canto1:tidewarden");
    private static final Map<String,Integer> ANSWERS = Map.of(
            "prologue_dialogue_a.1",3, "prologue_dialogue_a.5",3, "prologue_dialogue_c.4",2,
            "prologue_merchant.2",2, "dlg_merchant_settle.1",2);
    private final JdbcClient db;

    CantoJournal(JdbcClient db) { this.db = db; }

    private Map<Long,Integer> steps(List<Long> accounts) {
        var clears = new TreeMap<Long,TreeSet<String>>();
        db.sql("""
                SELECT g.account_id,j.route FROM guild_profiles g
                LEFT JOIN canto_journal j ON j.account_id=g.account_id AND j.advanced
                WHERE g.account_id IN (:accounts)
                """).param("accounts",accounts).query((row,index) -> {
                    var routes = clears.computeIfAbsent(row.getLong(1), id -> new TreeSet<>());
                    if (row.getString(2)!=null) routes.add(row.getString(2));
                    return true;
                }).list();
        var result = new TreeMap<Long,Integer>();
        clears.forEach((id, routes) -> {
            int step = 0;
            while (step<ROUTES.size() && routes.contains(ROUTES.get(step))) step++;
            result.put(id,step);
        });
        return result;
    }

    /** Reveal only the earliest shared destination. Do not expose peers' later chapters or their choices. */
    Map<String,Object> common(List<Long> members) {
        var steps = steps(members);
        if (steps.size()!=members.size()) return Map.of("status","guild_required");
        int first = java.util.Collections.min(steps.values());
        if (first==ROUTES.size()) return Map.of("status","complete");
        var roles = new TreeMap<String,String>();
        steps.forEach((id,step)->roles.put(id.toString(),step==first?"story":"support"));
        return Map.of("status","ready","route",ROUTES.get(first),"roles",roles);
    }

    Map<String,Object> read(long actor) {
        Integer step = steps(List.of(actor)).get(actor);
        if (step==null) return Map.of("status","guild_required");
        var history = db.sql("""
                SELECT expedition_id::text AS expedition,route,story,boss_defeated,stilled,objective_done,ending,advanced,first_gold
                FROM canto_journal WHERE account_id=? ORDER BY recorded_at DESC,expedition_id DESC LIMIT 20
                """).param(actor).query().listOfRows();
        var choices = new TreeMap<String,Integer>();
        db.sql("SELECT scene,answer FROM canto_choices WHERE account_id=?").param(actor)
                .query((row,index)->choices.put(row.getString(1),row.getInt(2))).list();
        // The personal ending is the first clear. A later run does not change it.
        boolean stilled = db.sql("SELECT EXISTS (SELECT 1 FROM canto_journal WHERE account_id=? AND advanced AND stilled)")
                .param(actor).query(Boolean.class).single();
        return Map.of("status",step<ROUTES.size()?"ready":"complete","cleared",step,"stilled",stilled,
                "route",step<ROUTES.size()?ROUTES.get(step):"", "history",history,"choices",choices);
    }

    Map<String,Object> choose(long actor, String scene, int answer) {
        if (answer<0 || answer>=ANSWERS.getOrDefault(scene,0))
            throw new ApiException(HttpStatus.BAD_REQUEST,"invalid_choice","Unknown dialogue choice.");
        if (!steps(List.of(actor)).containsKey(actor))
            throw new ApiException(HttpStatus.CONFLICT,"guild_required","Name your guild first.");
        db.sql("INSERT INTO canto_choices(account_id,scene,answer) VALUES (?,?,?) ON CONFLICT DO NOTHING")
                .params(actor,scene,answer).update();
        return read(actor);
    }

    void settle(long id,long actor, Map<String,Object> receipt) {
        if (!(receipt.get("canto") instanceof Map<?,?> entry)) return;
        db.sql("""
                INSERT INTO canto_journal(account_id,expedition_id,route,story,boss_defeated,stilled,objective_done,ending,advanced,first_gold)
                VALUES (?,?,?,?,?,?,?,?,?,?) ON CONFLICT (account_id,expedition_id) DO NOTHING
                """).params(actor,id,entry.get("route"),entry.get("story"),entry.get("boss_defeated"),
                        Boolean.TRUE.equals(entry.get("stilled")),entry.get("objective_done"),receipt.get("ending"),entry.get("advanced"),entry.get("first_gold")).update();
    }
}
