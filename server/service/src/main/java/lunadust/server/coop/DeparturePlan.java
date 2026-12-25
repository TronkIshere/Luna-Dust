package lunadust.server.coop;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedCoopExpedition;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.sanctuary.QuestDeparture;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Called with the forming party locked. The revision covers gameplay terms, never translated copy or art. */
final class DeparturePlan {
    private final JdbcClient db;
    private final Expeditions expeditions;
    private final QuestDeparture departure;
    private final CantoJournal journal;

    DeparturePlan(JdbcClient db, Expeditions expeditions, QuestDeparture departure, CantoJournal journal) {
        this.journal = journal;
        this.db = db;
        this.expeditions = expeditions;
        this.departure = departure;
    }

    record Route(String scenario, String tier, UUID paper, String crew) {}
    record Snapshot(Map<?,?> data, Object modifier) {
        boolean initial() { return Boolean.TRUE.equals(data.get("initial")); }
        void check(String revision) {
            if (!Boolean.TRUE.equals(data.get("available")) ||
                    !(initial() && revision == null) && !data.get("revision").equals(revision)) throw changed();
        }
    }

    static ApiException changed() {
        return new ApiException(HttpStatus.CONFLICT,"coop_conditions_changed","Review the new terms and ready again.");
    }

    Snapshot refresh(CoopEmbarkStore.Party party, Route selected, boolean launching) {
        var prior = db.sql("SELECT departure_plan::text FROM parties WHERE id=?")
                .param(party.id()).query(String.class).optional().map(s -> (Map<?,?>)ContentJson.read(s)).orElse(null);
        if (selected != null && (!expeditions.cooperativeRoutes().contains(selected.scenario())
                || !Set.of("easy","medium","hard","hell").contains(selected.tier())
                || (party.members().size()>2 && !HostedCoopExpedition.raidRoute(selected.scenario())))) throw changed();
        var common = journal.common(party.members());
        boolean follow = selected == null && (prior == null || Boolean.TRUE.equals(prior.get("follow")));
        String shared = (String)common.get("route");
        String scenario = selected != null ? selected.scenario()
                : follow ? shared == null ? "canto1:root_mother" : shared : (String)prior.get("scenario");
        String tier = selected != null ? selected.tier() : prior == null ? "easy" : (String)prior.get("tier");
        String paper = selected == null ? prior == null ? "" : (String)prior.get("paper")
                : selected.paper() == null ? "" : selected.paper().toString();
        String crew = selected == null ? prior == null ? "" : (String)prior.get("crew")
                : selected.paper() == null ? "" : selected.crew();
        boolean available = expeditions.cooperativeRoutes().contains(scenario)
                && (party.members().size()<=2 || HostedCoopExpedition.raidRoute(scenario));
        Map<?,?> terms = Map.of();
        if (!paper.isEmpty()) {
            try {
                terms = departure.cooperative(party.leader(),party.id(),UUID.fromString(paper),crew,scenario);
            } catch (ApiException e) {
                if (selected != null || launching) throw e;
                available = false;
            }
        }
        if (terms.get("difficulty") instanceof String difficulty) {
            tier = difficulty;
            available &= Set.of("easy","medium","hard","hell").contains(tier);
        }
        Object modifier = expeditions.cooperativeModifier();
        var facts = new TreeMap<String,String>();
        facts.put("route",scenario);
        facts.put("tier",tier);
        facts.put("objective",value(terms,"objective",scenario));
        facts.put("risk",value(terms,"risk",tier));
        facts.put("light",modifier instanceof Map<?,?> m ? value(m,"light_decay_per_move","default") : "default");
        facts.put("fee",value(terms,"fee","0"));
        facts.put("reward",value(terms,"reward","gold"));
        facts.put("eligibility",value(terms,"eligibility","2–8"));
        facts.put("available",String.valueOf(available));
        var state = new TreeMap<String,Object>();
        state.put("follow",follow);
        state.put("canto", common);
        state.put("scenario",scenario);
        state.put("tier",tier);
        state.put("paper",paper);
        state.put("crew",crew);
        state.put("available",available);
        state.put("facts",facts);
        if (prior != null && state.entrySet().stream().allMatch(e -> e.getValue().equals(prior.get(e.getKey()))))
            return new Snapshot(prior,modifier);
        if (launching) throw changed();
        state.put("initial",prior == null && selected == null && shared == null);
        state.put("previous",prior == null ? Map.of() : prior.get("facts"));
        state.put("revision",UUID.randomUUID().toString());
        db.sql("UPDATE parties SET departure_plan=?::jsonb WHERE id=?")
                .params(ContentJson.write(state),party.id()).update();
        if (prior != null || selected != null)
            db.sql("DELETE FROM coop_roster_choices WHERE party_id=?").param(party.id()).update();
        return new Snapshot(state,modifier);
    }

    private static String value(Map<?,?> data,String key,String fallback) {
        Object item = data.get(key);
        return item == null ? fallback : item instanceof String s ? s : ContentJson.write(item);
    }
}
