package lunadust.server.coop;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.runtime.HostedCoopExpedition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"luna.test-endpoints=true", "luna.coop.fixture-seed=417", "luna.market.enabled=true",
                "luna.market.mineral-lock-seconds=0", "luna.director.effects=canto1:root_mother"})
@Import(TestDatabase.class)
class CoopApiTest {
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired TransactionTemplate tx;
    @Autowired Expeditions expeditions;
    @Autowired BountyOpportunities bounties;
    @Autowired CantoJournal journal;

    record Player(String id, String token) {}
    private static final Map<String, Object> ROSTER = Map.of("roster", List.of("knight_1", "rogue_2"));
    private static final Map<String, Object> EXPEDITION = Map.of("scenario_id", "expedition", "tier", "easy");

    @ParameterizedTest
    @ValueSource(strings = {"canto1:root_mother", "expedition"})
    void recruitedPriestessCarriesTheSameForgedHolyRodIntoSoloAndCoop(String route) {
        var api = new ApiClient(port);
        var owner = present(api);
        long account = Long.parseLong(owner.id());
        var sanctuary = ok(call(api, owner, "POST", "/expeditions/queries", Map.of(
                "type", "query_request", "request_id", "priestess-recruits", "session_id", "sanctuary",
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                "query", Map.of("type", "get_sanctuary")), key()));
        List<String> offers = read(sanctuary, "$.view.recruits[?(@.role == 'priestess')].id");
        assertEquals(List.of("priestess-wayfarer-1"), offers);
        assertEquals(5, ((List<?>) read(sanctuary, "$.view.recruits")).size());
        var recruit = Map.<String, Object>of("type", "recruit", "recruit_id", offers.getFirst());
        var recruited = soloCommand(api, owner, "sanctuary", 1, 0, recruit);
        List<String> priestesses = read(recruited, "$.view.roster[?(@.role == 'priestess')].id");
        assertEquals(1, priestesses.size());
        String priestess = priestesses.getFirst();
        assertEquals(recruited.body(), soloCommand(api, owner, "sanctuary", 1, 0, recruit).body());
        assertEquals(4, ((List<?>) read(recruited, "$.view.recruits")).size());

        var minerals = List.of(Map.of("id", "canto1:mineral_copper_ore", "kind", "mineral", "quantity", 3),
                Map.of("id", "canto1:mineral_coal", "kind", "mineral", "quantity", 1));
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt)
                VALUES (?, 'holy-rod-fixture', 'partial_extraction', 0, ?::jsonb)
                """).params(account, ContentJson.write(Map.of("returned_pack", minerals))).update();
        long bank = ledger.open("system:forge-priestess-fixture", "system", null, "gold");
        long user = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-priestess-fixture:" + account, "forge fixture",
                List.of(new Ledger.Leg(bank, -19), new Ledger.Leg(user, 19)));
        HttpResponse<String> forged = null;
        for (String recipe : List.of("L02", "K02", "V05")) {
            forged = ok(call(api, owner, "POST", "/sanctuary/forge", Map.of("recipe", recipe, "batches", 1), key()));
        }
        List<String> gear = read(forged, "$.gear_ids");
        String rod = gear.getFirst();
        assertEquals(0, ledger.balance(user));
        assertEquals(409, call(api, owner, "POST", "/sanctuary/forge/maintenance",
                Map.of("operation", "equip", "item", rod, "member", "knight_1"), key()).statusCode());
        ok(call(api, owner, "POST", "/sanctuary/forge/maintenance",
                Map.of("operation", "equip", "item", rod, "member", priestess), key()));

        String session = "priestess-solo";
        var solo = soloCommand(api, owner, session, 2, 0, Map.of("type", "start_run", "scenario_id", route, "tier", "easy",
                "party_ids", List.of("knight_1", priestess), "supplies", List.of()));
        List<String> soloParty = read(solo, "$.view.expedition.party[*].id");
        assertTrue(soloParty.contains(priestess));
        assertRod(solo, priestess, rod);
        var soloMetadata = ok(call(api, owner, "GET", "/expeditions/" + session + "/presentation/v1?revision=1", null, key()));
        assertEquals(rod, read(soloMetadata, "$.metadata.equipment." + priestess + ".weapon.id"));
        soloCommand(api, owner, session, 3, 1, Map.of("type", "desperate_retreat"));

        var leader = present(api);
        String lobby = lobby(api, leader, owner);
        ok(call(api, leader, "POST", lobby + "/ready", ROSTER, key()));
        ok(call(api, owner, "POST", lobby + "/ready", Map.of("roster", List.of("knight_1", priestess)), key()));
        var started = ok(call(api, leader, "POST", lobby + "/embark", Map.of("scenario_id", route, "tier", "easy"), key()));
        String base = "/coop/v1/expeditions/" + read(started, "$.expedition_id");
        var joined = ok(call(api, owner, "GET", base, null, key()));
        List<String> coopParty = read(joined, "$.view.expedition.party[*].id");
        assertTrue(coopParty.contains(priestess));
        assertRod(joined, priestess, rod);
        if ("canto1:root_mother".equals(route)) {
            assertEquals(3, jdbc.sql("""
                    SELECT count(*) FROM world_departures d
                    JOIN world_departures solo ON solo.cycle_id=d.cycle_id
                    WHERE solo.account_id=? AND solo.expedition_id=? AND solo.route=?
                      AND (d.run_key=solo.run_key OR d.run_key=?)
                    """).params(account,session,route,"party:"+read(started,"$.expedition_id")).query(Integer.class).single());
        }
        var ownMetadata = ok(call(api, owner, "GET", base + "/presentation/v1?revision=0", null, key()));
        assertEquals(rod, read(ownMetadata, "$.metadata.equipment." + priestess + ".weapon.id"));
        assertEquals("canto1:priestess_holy_rod", read(ownMetadata, "$.metadata.equipment." + priestess + ".weapon.template_id"));

        if (route.equals("expedition")) {
            for (var member : List.of(leader, owner)) {
                walk(api, member, base, "south");
                walk(api, member, base, "west");
            }
            command(api, leader, base, Map.of("type", "approach", "member_id", "knight_1", "initiative", "party"));
            String actor = owner.id() + ":" + priestess;
            for (int decision = 0; decision < 8; decision++) {
                var state = ok(call(api, owner, "GET", base, null, key()));
                String turn = read(state, "$.turn_owner");
                if (actor.equals(read(state, "$.view.active_actor_id"))) {
                    assertEquals(owner.id(), turn);
                    String strike = "canto1:priestess_rod_strike";
                    List<String> targets = read(state, "$.view.actions[?(@.skill_id == '" + strike + "')].target_ids[*]");
                    assertFalse(targets.isEmpty());
                    Number encounter = read(state, "$.encounter_id"), turnId = read(state, "$.decision_id");
                    var played = ok(call(api, owner, "POST", base + "/decide", Map.of(
                            "encounter_id", encounter, "decision_id", turnId,
                            "action", Map.of("type", "use_skill", "skill_id", strike, "target_id", targets.getFirst())), key()));
                    List<String> acted = read(played, "$.events[?(@.type == 'action_resolved' && @.actor_id == '" + actor + "')].skill_id");
                    assertTrue(acted.contains(strike));
                    return;
                }
                battle(api, turn.equals(owner.id()) ? owner : leader, base, true);
            }
            throw new AssertionError("The Priestess did not receive a turn in the shared encounter");
        }
    }

    private static void assertRod(HttpResponse<String> view, String priestess, String serial) {
        List<Map<String, Object>> gear = read(view, "$.view.expedition.forge_gear");
        var rod = gear.stream().filter(row -> serial.equals(row.get("id"))).findFirst().orElseThrow();
        assertEquals(priestess, rod.get("member_id"));
        assertEquals("V05", ((Map<?, ?>) rod.get("wear")).get("recipe"));
        assertEquals(30, ((Map<?, ?>) rod.get("wear")).get("durability"));
    }

    private static HttpResponse<String> soloCommand(ApiClient api, Player player, String session, int seq, int revision,
                                                      Map<String, Object> action) {
        String key = session + "-" + seq;
        var envelope = Map.of("type", "command_request", "request_id", key, "session_id", session,
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                "expected_revision", revision, "idempotency_key", key, "command", action);
        return ok(call(api, player, "POST", "/expeditions/" + session + "/commands",
                Map.of("seq", seq, "command", envelope), key));
    }

    @Test
    void forgedSuppliesStayWithTheirCoopOwnerAndSettleExactlyOnce() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        long account = Long.parseLong(host.id());
        var resources = List.of(Map.of("id", "canto1:mineral_flint", "kind", "mineral", "quantity", 1),
                Map.of("id", "canto1:mineral_coal", "kind", "mineral", "quantity", 1));
        jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt)
                VALUES (?, 'supplies-fixture', 'partial_extraction', 0, ?::jsonb)
                """).params(account, ContentJson.write(Map.of("returned_pack", resources))).update();
        long bank = ledger.open("system:forge-coop-fixture", "system", null, "gold");
        long user = ledger.open("player:gold:" + account, "player", account, "gold");
        ledger.post("forge-coop-fixture:" + account, "forge fixture",
                List.of(new Ledger.Leg(bank, -3), new Ledger.Leg(user, 3)));
        ok(call(api, host, "POST", "/sanctuary/forge", Map.of("recipe", "D01", "batches", 1), key()));
        String lobby = lobby(api, host, guest);
        ok(call(api, guest, "POST", lobby + "/ready", ROSTER, key()));
        String item = "canto1:forge_d01";
        ok(call(api, host, "POST", lobby + "/ready",
                Map.of("roster", ROSTER.get("roster"), "supplies", List.of(Map.of("id", item, "quantity", 2))), key()));
        var start = ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key()));
        String base = "/coop/v1/expeditions/" + read(start, "$.expedition_id");
        List<String> guestPack = read(ok(call(api, guest, "GET", base, null, key())), "$.view.expedition.pack[*].id");
        assertFalse(guestPack.contains(item));
        var action = Map.of("revision", 0, "action", Map.of("type", "use_field_item", "member_id", "knight_1", "item_id", item));
        assertEquals(409, call(api, guest, "POST", base + "/explore", action, key()).statusCode());
        String request = key();
        var accepted = ok(call(api, host, "POST", base + "/explore", action, request));
        assertEquals(100, (int) read(accepted, "$.view.light"));
        assertEquals(accepted.body(), ok(call(api, host, "POST", base + "/explore", action, request)).body());
        var ended = ok(call(api, host, "POST", base + "/explore",
                Map.of("revision", 1, "action", Map.of("type", "desperate_retreat")), key()));
        assertEquals(1, (int) read(ended, "$.view.settlement.consumed_coop_supplies['" + item + "']"));
        var provisions = ok(call(api, host, "GET", "/sanctuary/provisions/v1", null, key()));
        Map<?, ?> stock = read(provisions, "$.stock");
        assertEquals(1, stock.get(item));
    }

    @Test
    void acceptingOneInvitationDoesNotCancelOtherSeatsOrReuseOldReadiness() {
        var api = new ApiClient(port);
        var host = present(api);
        var one = present(api);
        var two = present(api);
        var invite = ok(call(api,host,"POST","/sanctuary/invitations",Map.of("to",two.id()),key()));
        var path = lobby(api,host,one);
        String id = read(invite,"$.id");
        var accepted = ok(call(api,two,"POST","/sanctuary/invitations/"+id+"/accept",null,key()));
        assertEquals(3,((List<?>)read(accepted,"$.members")).size());
        ok(call(api,two,"POST",path+"/ready",ROSTER,key()));
        ok(call(api,two,"POST","/parties/current/leave",null,key()));
        assertEquals(path,lobby(api,host,two));
        var view = ok(call(api,two,"GET","/coop/v1/current",null,key()));
        assertEquals(List.of(),read(view,"$.roster"));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4, 5, 6, 7, 8})
    void largeWellRosterReconnectAndUnanimousWithdrawal(int count) {
        var api = new ApiClient(port);
        var host = present(api);
        var crew = new java.util.ArrayList<Player>();
        crew.add(host);
        String path = null;
        for (int i = 1; i < count; i++) {
            var guest = present(api);
            crew.add(guest);
            var joined = lobby(api, host, guest);
            if (path == null) path = joined;
            assertEquals(path, joined);
        }
        var ids = List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4");
        var choice = Map.of("roster", ids, "preferred", ids.subList(0, 2));
        for (var p : crew) ok(call(api, p, "POST", path + "/ready", choice, key()));
        var launch = ok(call(api, host, "POST", path + "/embark",
                Map.of("scenario_id", "canto1:root_mother", "tier", "easy"), key()));
        String run = read(launch, "$.expedition_id");
        String explore = "/coop/v1/expeditions/" + run + "/explore";
        assertEquals(count * 4, jdbc.sql("SELECT sum(jsonb_array_length(roster)) FROM coop_expedition_members WHERE expedition_id=?")
                .param(Long.parseLong(run)).query(Integer.class).single());
        int rev = 0;
        var last = crew.getLast();
        for (var cmd : List.of(Map.of("type","toggle_lamp"), Map.of("type","change_group","group","8"))) {
            ok(call(api,last,"POST",explore,Map.of("revision",rev++,"action",cmd),key()));
        }
        var resume = ok(call(api,last,"GET","/coop/v1/current",null,key()));
        assertEquals(run,read(resume,"$.expedition_id"));
        assertEquals(4,((List<?>)read(resume,"$.view.expedition.party")).size());
        assertEquals(false,(boolean) read(resume,"$.view.expedition.well.lit"));
        assertEquals(count,((List<?>)read(resume,"$.view.expedition.well.crew")).size());
        assertEquals(8,(int) read(resume,"$.view.expedition.well.crew["+(count-1)+"].group"));
        ok(call(api,last,"POST",explore,Map.of("revision",rev++,"action",Map.of("type","desperate_retreat")),key()));
        assertEquals(0L,active(last));
        ok(call(api, last, "POST", "/parties/current/leave", null, key()));
        assertEquals(1L,active(host));
        for (int i = 0; i < count - 1; i++) {
            assertEquals(1L,active(host));
            ok(call(api,crew.get(i),"POST",explore,Map.of("revision",rev++,
                    "action",Map.of("type",i==0 ? "withdraw_offer" : "withdraw_accept")),key()));
        }
        for (var p : crew) assertEquals(0L,active(p));
    }

    private void nameGuild(ApiClient api, Player p) {
        ok(call(api,p,"PUT","/sanctuary/guild",Map.of("name","Voyage "+key().substring(0,8),"emblem","royal"),key()));
    }

    // Earlier clears on independent settled runs, never data from the player or a local save.
    private void previousStory(Player p, int count) {
        long account = Long.parseLong(p.id());
        for (var route : CantoJournal.ROUTES.subList(0,count)) {
            long party = jdbc.sql("INSERT INTO parties(leader_account_id,status) VALUES (?,'embarked') RETURNING id")
                    .param(account).query(Long.class).single();
            long run = jdbc.sql("""
                    INSERT INTO coop_expeditions(sanctuary_party_id,content_version,layout_seed,pinned_inputs,phase)
                    VALUES (?,1,1,'{}','settled') RETURNING id
                    """).param(party).query(Long.class).single();
            jdbc.sql("""
                    INSERT INTO coop_expedition_members VALUES (?,?,'["knight_1","rogue_2"]',0,0,now())
                    """).params(run,account).update();
            jdbc.sql("""
                    INSERT INTO canto_journal(account_id,expedition_id,route,story,boss_defeated,objective_done,ending,advanced,first_gold)
                    VALUES (?,?,?,true,true,true,'full_extraction',true,50)
                    """).params(account,run,route).update();
        }
    }

    /** #519: the first clear is the player's own ending. A later kill does not rewrite it. */
    @Test
    void theJournalRemembersThatTheTidewardenWasStilled() {
        var api = new ApiClient(port);
        var player = present(api);
        nameGuild(api,player);
        previousStory(player,3);
        assertEquals(false,read(ok(call(api,player,"GET","/coop/v1/canto",null,key())),"$.stilled"));
        long account = Long.parseLong(player.id());
        for (boolean stilled : List.of(true,false)) {
            long party = jdbc.sql("INSERT INTO parties(leader_account_id,status) VALUES (?,'embarked') RETURNING id")
                    .param(account).query(Long.class).single();
            long run = jdbc.sql("""
                    INSERT INTO coop_expeditions(sanctuary_party_id,content_version,layout_seed,pinned_inputs,phase)
                    VALUES (?,1,1,'{}','settled') RETURNING id
                    """).param(party).query(Long.class).single();
            jdbc.sql("INSERT INTO coop_expedition_members VALUES (?,?,'[\"knight_1\",\"rogue_2\"]',0,0,now())").params(run,account).update();
            journal.settle(run,account,Map.of("ending","full_extraction","canto",Map.of("route","canto1:tidewarden","story",stilled,
                    "boss_defeated",true,"stilled",stilled,"objective_done",true,"advanced",stilled,"first_gold",stilled?50:0)));
        }
        var view = ok(call(api,player,"GET","/coop/v1/canto",null,key()));
        assertEquals(4,(int)read(view,"$.cleared"));
        assertEquals(true,read(view,"$.stilled"));
        assertEquals(List.of(false,true),read(view,"$.history[?(@.route=='canto1:tidewarden')].stilled"));
    }

    @Test
    void legacySeparatesTwoKnightsAndOnlyPublishesOneChosenMemory() {
        var api = new ApiClient(port);
        var a = present(api);
        var b = present(api);
        long account=Long.parseLong(a.id());
        String peer=b.id()+":rogue_2";
        var trial=new lunadust.server.expeditions.CharacterLegacy(jdbc,true);
        var owners=List.of(account,Long.parseLong(b.id()));
        for (int i=0;i<2;i++) {
            String trip="knights-"+i;
            jdbc.sql("INSERT INTO settlements(account_id,expedition_id,ending,dust_awarded,receipt) VALUES (?,?,'full_extraction',0,'{}')")
                    .params(account,trip).update();
            jdbc.sql("""
                    INSERT INTO character_journeys(account_id,expedition_id,member_id,role,route,tier,boss,rescues,fought_together)
                    VALUES (?,?,'knight_1','knight','canto1:root_mother','easy','canto1:root_mother',1,jsonb_build_array(?::text)),
                           (?,?,'knight_5','knight','canto1:root_mother','easy','',0,'[]')
                    """).params(account,trip,peer,account,trip).update();
            assertEquals(i==1,trial.bonds(owners).containsKey(account+":knight_1"));
        }
        assertTrue(new lunadust.server.expeditions.CharacterLegacy(jdbc,false).bonds(owners).isEmpty());
        assertTrue(trial.bonds(List.of(account)).isEmpty());
        String path="/coop/v1/legacy";
        var mine=ok(call(api,a,"GET",path,null,key()));
        assertEquals(2,(int)read(mine,"$.characters[0].stats.bosses"));
        assertEquals(0,(int)read(mine,"$.characters[1].stats.bosses"));
        assertFalse(mine.body().contains(peer));
        String publicPath=path+"/"+account;
        assertTrue(((List<?>)read(ok(call(api,b,"GET",publicPath,null,key())),"$.published")).isEmpty());
        var publish=Map.of("member","knight_1","kind","boss","visible",true);
        assertEquals(404,call(api,b,"POST",path+"/share",publish,key()).statusCode());
        for(int i=0;i<2;i++) ok(call(api,a,"POST",path+"/share",publish,key()));
        var page=ok(call(api,b,"GET",publicPath,null,key()));
        assertEquals(1,((List<?>)read(page,"$.published")).size());
        assertEquals("boss",read(page,"$.published[0].kind"));
        for(String hidden:List.of("knight_1","rogue_2","companions","rescue","recent")) assertFalse(page.body().contains(hidden));
        ok(call(api,a,"POST",path+"/share",Map.of("member","knight_1","kind","boss","visible",false),key()));
        assertTrue(((List<?>)read(ok(call(api,b,"GET",publicPath,null,key())),"$.published")).isEmpty());
    }

    @Test
    void cantoRequiresGuildAndKeepsDialoguePrivate() {
        var api = new ApiClient(port);
        var a=present(api);
        var b=present(api);
        nameGuild(api,a);
        previousStory(a,3);
        lobby(api,a,b);
        assertEquals("guild_required",read(ok(call(api,b,"GET","/coop/v1/current",null,key())),"$.plan.canto.status"));
        var locked=ok(call(api,b,"GET","/coop/v1/canto",null,key()));
        assertEquals("guild_required",read(locked,"$.status"));
        assertFalse(locked.body().contains("tidewarden"));
        String path="/coop/v1/canto/choice";
        var choice=Map.of("scene","dlg_merchant_settle.1","answer",0);
        assertEquals(409,call(api,b,"POST",path,choice,key()).statusCode());
        nameGuild(api,b);
        ok(call(api,a,"POST",path,choice,key()));
        ok(call(api,b,"POST",path,Map.of("scene","dlg_merchant_settle.1","answer",1),key()));
        ok(call(api,b,"POST",path,choice,key()));
        assertEquals(400,call(api,b,"POST",path,Map.of("scene","dlg_merchant_settle.1","answer",1,"gold",900),key()).statusCode());
        assertEquals(0,(int)read(ok(call(api,a,"GET","/coop/v1/canto",null,key())),"$.choices['dlg_merchant_settle.1']"));
        assertEquals(1,(int)read(ok(call(api,b,"GET","/coop/v1/canto",null,key())),"$.choices['dlg_merchant_settle.1']"));
        var common=ok(call(api,b,"GET","/coop/v1/current",null,key()));
        assertEquals("canto1:root_mother",read(common,"$.plan.canto.route"));
        assertEquals("support",read(common,"$.plan.canto.roles['"+a.id()+"']"));
        assertEquals("story",read(common,"$.plan.canto.roles['"+b.id()+"']"));
        previousStory(b,1);
        assertEquals("canto1:moonwatch_beast",read(ok(call(api,a,"GET","/coop/v1/current",null,key())),"$.plan.scenario"));
    }

    @Test
    void twoRaidFrontsRaceThroughBothThresholdsAndOneFinish() {
        var api = new ApiClient(port);
        var crew = new java.util.ArrayList<Player>();
        var host = present(api);
        crew.add(host);
        String lobby = null;
        for (int i = 1; i < 8; i++) {
            var guest = present(api);
            crew.add(guest);
            lobby = lobby(api, host, guest);
        }
        var ids = List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4");
        for (var p : crew) nameGuild(api,p);
        previousStory(host,1);
        previousStory(crew.getLast(),4);
        var lobbyView=ok(call(api,host,"GET","/coop/v1/current",null,key()));
        String plan=read(lobbyView,"$.plan.revision");
        for (var p : crew) ok(call(api,p,"POST",lobby+"/ready",
                Map.of("roster",ids,"preferred",ids.subList(0,2),"plan_revision",plan),key()));
        var launch = ok(call(api, host, "POST", lobby+"/embark",
                Map.of("scenario_id","canto1:root_mother","tier","easy"),key()));
        String run = read(launch,"$.expedition_id");
        String path = "/coop/v1/expeditions/" + run;
        for (var p : crew) {
            for (var direction : List.of("east","east","south","east","east","east")) {
                var step = command(api,p,path,Map.of("type","move","exit_id",direction));
                if (p == host && !"b1".equals(read(step,"$.view.room_id"))
                        && "encounter".equals(read(step,"$.view.expedition.feature"))) {
                    var state = command(api,p,path,Map.of("type","approach","member_id","knight_1","initiative","party"));
                    for (int i=0;i<60 && "combat".equals(read(state,"$.view.type"));i++) state=battle(api,p,path,false);
                    assertEquals("exploration",read(state,"$.view.type"));
                }
            }
        }
        command(api,host,path,Map.of("type","boss_ready"));
        for (int i=0;i<crew.size();i++) command(api,crew.get(i),path,
                Map.of("type","formation_pick","first",ids.get(i%4),"second","none"));
        for (var p : crew) command(api,p,path,Map.of("type","formation_ready"));
        int phase = 0;
        long expectedRevision = -1;
        java.util.function.Supplier<HttpResponse<String>> late = null;
        for (int turn=0;turn<90;turn++) {
            var a = ok(call(api,host,"GET",path,null,key()));
            var b = ok(call(api,crew.getLast(),"GET",path,null,key()));
            long revision = ((Number)read(a,"$.revision")).longValue();
            if (expectedRevision >= 0) assertEquals(expectedRevision, revision);
            if (!"combat".equals(read(a,"$.view.type"))) {
                assertEquals("exploration",read(b,"$.view.type"));
                break;
            }
            assertEquals("A",read(a,"$.view.raid.front"));
            assertEquals("B",read(b,"$.view.raid.front"));
            int next = read(a,"$.view.raid.phase");
            if (next != phase) assertEquals(++phase,next);
            assertEquals(phase-1,(int)read(b,"$.view.raid.transitions"));
            assertEquals((int)read(a,"$.view.raid.hp"),(int)read(b,"$.view.raid.hp"));
            var requests = new java.util.ArrayList<java.util.function.Supplier<HttpResponse<String>>>();
            for (var side : List.of(a,b)) {
                String owner = read(side,"$.turn_owner");
                var player = crew.stream().filter(p -> p.id().equals(owner)).findFirst().orElseThrow();
                var own = ok(call(api,player,"GET",path,null,key()));
                var request = battleCommand(own,false);
                requests.add(() -> call(api,player,"POST",path+"/decide",request,key()));
            }
            var first = CompletableFuture.supplyAsync(requests.getFirst());
            var second = requests.getLast().get();
            var replies = List.of(first.join(),second);
            expectedRevision = revision;
            late = requests.getFirst();
            for (var reply : replies) {
                if (reply.statusCode()==409) {
                    assertTrue(reply.body().contains("coop_stale"),reply.body());
                    late = requests.get(replies.indexOf(reply));
                } else {
                    ok(reply);
                    expectedRevision++;
                }
            }
            // Both decisions can land when the second hit is the lethal one.
            assertTrue(expectedRevision > revision);
        }
        assertEquals(3,phase);
        var retry = java.util.Objects.requireNonNull(late).get();
        assertTrue(retry.statusCode()==200 || retry.statusCode()==409);
        assertEquals(expectedRevision, ((Number)read(ok(call(api,host,"GET",path,null,key())),"$.revision")).longValue());
        assertEquals(2,jdbc.sql("SELECT count(*) FROM coop_encounters WHERE expedition_id=? AND decision_id IS NULL AND room_id='b1'")
                .param(Long.parseLong(run)).query(Integer.class).single());
        for (var p : crew) {
            var resumed = ok(call(api,p,"GET","/coop/v1/current",null,key()));
            assertEquals("exploration",read(resumed,"$.view.type"));
            assertFalse("encounter".equals(read(resumed,"$.view.expedition.feature")));
            assertEquals(8, (int)read(resumed,"$.view.expedition.well.loot.total"));
        }
        var vote = Map.of("revision",expectedRevision,"action",Map.of("type","loot_vote","choice","greed"));
        var voteKey = key();
        var voted = ok(call(api,host,"POST",path+"/explore",vote,voteKey));
        assertEquals(voted.body(),ok(call(api,host,"POST",path+"/explore",vote,voteKey)).body());
        long revision = expectedRevision+1;
        for (var p : crew.subList(1,crew.size())) {
            var reply=ok(call(api,p,"POST",path+"/explore",Map.of("revision",expectedRevision,
                    "action",Map.of("type","loot_vote","choice","pass")),key()));
            assertEquals(++revision,((Number)read(reply,"$.revision")).longValue());
            if (p==crew.getLast()) assertEquals(host.id(),read(reply,"$.view.expedition.well.loot.winner"));
        }
        for (var p : crew) {
            for (int step=0;step<4;step++) ok(call(api,p,"POST",path+"/explore",
                    Map.of("revision",revision++,"action",Map.of("type","move","exit_id","east")),key()));
            var extractKey = key();
            var extract = Map.of("revision",revision++,"action",Map.of("type","extract"));
            var receipt = ok(call(api,p,"POST",path+"/explore",extract,extractKey));
            assertEquals(receipt.body(),ok(call(api,p,"POST",path+"/explore",extract,extractKey)).body());
            assertEquals("full_extraction", read(receipt,"$.view.settlement.ending"));
            assertEquals(0,(int)read(receipt,"$.view.settlement.dust_awarded"));
            assertTrue((int)read(receipt,"$.view.settlement.gold_awarded")>0);
            boolean first=p!=host && p!=crew.getLast();
            var journal=ok(call(api,p,"GET","/coop/v1/canto",null,key()));
            assertEquals(first,read(journal,"$.history[0].advanced"));
            assertEquals(first?50:0,(int)read(journal,"$.history[0].first_gold"));
            assertEquals(p==crew.getLast()?"":"canto1:moonwatch_beast",read(journal,"$.route"));
            assertEquals(1,jdbc.sql("SELECT count(*) FROM canto_journal WHERE account_id=? AND route='canto1:root_mother' AND advanced")
                    .param(Long.parseLong(p.id())).query(Integer.class).single());
            assertEquals((int)read(receipt,"$.view.settlement.gold_awarded"),jdbc.sql("SELECT amount FROM gold_expedition_awards WHERE account_id=?")
                    .param(Long.parseLong(p.id())).query(Integer.class).single());
            assertEquals(1L,count("coop_company_settlements",p));
            assertEquals(4L,count("character_journeys",p));
            var profiles=ok(call(api,p,"GET","/coop/v1/legacy",null,key()));
            assertEquals(List.of(1,1,1,1),read(profiles,"$.characters[*].stats.trips"));
            tx.executeWithoutResult(status -> {
                long account=Long.parseLong(p.id());
                var gear=expeditions.detachedCompany(account,0).tradeCompany(account).inventory().gear();
                var prizes=gear.entrySet().stream().filter(entry->entry.getKey().contains(":forge:boss:")).toList();
                assertEquals(p==host?1:0,prizes.size());
                if(p==host) {
                    assertEquals(read(receipt,"$.view.settlement.boss_loot.id"),prizes.getFirst().getKey());
                    assertTrue(prizes.getFirst().getValue().condition().durability()>0);
                }
            });
        }
    }

    @Test
    void twoIndependentTurnsPermitRemoteMovementButNotDuplicateCommands() {
        var api = new ApiClient(port);
        var host = present(api);
        var east = present(api);
        var scout = present(api);
        String lobby = lobby(api, host, east);
        assertEquals(lobby, lobby(api, host, scout));
        var ids = List.of("knight_1","rogue_2","barber_surgeon_3","dustreader_4");
        for (var p : List.of(host, east, scout))
            ok(call(api,p,"POST",lobby+"/ready", Map.of("roster",ids,"preferred",ids.subList(0,2)),key()));
        var launched = ok(call(api,host,"POST",lobby+"/embark",
                Map.of("scenario_id","canto1:root_mother","tier","easy"),key()));
        String path = "/coop/v1/expeditions/" + read(launched,"$.expedition_id");
        var approach = Map.<String,Object>of("type","approach","member_id","knight_1","initiative","party");
        walk(api,host,path,"east");
        var current = command(api,host,path,approach);
        for(int i=0;i<60 && "combat".equals(read(current,"$.view.type"));i++) current=battle(api,host,path,false);
        assertEquals("exploration",read(current,"$.view.type"));
        for (var direction : List.of("east","west","east","east")) walk(api,host,path,direction);
        command(api,host,path,approach);
        for(int i=0;i<4;i++) walk(api,east,path,"east");
        command(api,east,path,approach);
        var before = command(api,host,path,Map.of("type","call_support"));
        Number revision = read(before,"$.revision");
        var move = Map.of("revision",revision,"action",Map.of("type","move","exit_id","east"));
        var first = java.util.concurrent.CompletableFuture.supplyAsync(() -> battle(api,host,path,true));
        battle(api,east,path,true);
        first.join();
        var arrived = ok(call(api,scout,"POST",path+"/explore",move,key()));
        assertEquals("a2",read(arrived,"$.view.room_id"));
        assertEquals("w3",read(arrived,"$.view.expedition.well.calls[0].room"));
        assertEquals(409,call(api,scout,"POST",path+"/explore",move,key()).statusCode());
    }

    @Test
    void fourHeroesAndTheirPreferredPairAreValidatedBeforeReady() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        String path = lobby(api, host, guest) + "/ready";
        var roster = List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4");
        var pair = roster.subList(2, 4);
        for (var invalid : List.of(List.of("rogue_2", "rogue_2"), List.of("other:rogue_2", "knight_1"))) {
            assertEquals(400, call(api, host, "POST", path, Map.of("roster", roster, "preferred", invalid), key()).statusCode());
        }
        assertEquals(409, call(api, host, "POST", path, Map.of("roster",
                List.of("missing", "rogue_2", "barber_surgeon_3", "dustreader_4"), "preferred", pair), key()).statusCode());
        var response = ok(call(api, host, "POST", path, Map.of("roster", roster, "preferred", pair), key()));
        assertEquals(roster, (List<?>) read(response, "$.roster"));
        assertEquals(pair, (List<?>) read(response, "$.preferred"));
    }

    @Test
    void partyChecksTwoRostersThenBothClientsReconstructOneRunAndEachCompanySettlesOnce() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        var outsider = present(api);
        String lobby = lobby(api, host, guest);
        assertEquals(400, call(api, host, "POST", lobby + "/ready", Map.of("roster", List.of("knight_1", "rogue_2", "dustreader_4")), key()).statusCode());
        assertEquals(404, call(api, outsider, "POST", lobby + "/ready", ROSTER, key()).statusCode());
        ok(call(api, host, "POST", lobby + "/ready", ROSTER, key()));
        assertEquals(409, call(api, host, "POST", lobby + "/embark", EXPEDITION, key()).statusCode());
        assertEquals(0L, active(host));
        ok(call(api, guest, "POST", lobby + "/ready", ROSTER, key()));
        assertEquals(404, call(api, guest, "POST", lobby + "/embark", EXPEDITION, key()).statusCode());
        String embarkKey = key();
        var start = ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, embarkKey));
        assertEquals(start.body(), ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, embarkKey)).body());
        String run = read(start, "$.expedition_id");
        String base = "/coop/v1/expeditions/" + run;
        assertEquals(run, read(ok(call(api, guest, "GET", "/coop/v1/current", null, key())), "$.expedition_id"));
        assertEquals(404, call(api, outsider, "GET", base, null, key()).statusCode());
        String projection = base + "/presentation/v1?revision=0";
        var hostData = ok(call(api, host, "GET", projection, null, key()));
        var guestData = ok(call(api, guest, "GET", projection, null, key()));
        assertEquals(host.id(), read(hostData, "$.account"));
        assertEquals(guest.id(), read(guestData, "$.account"));
        assertEquals(run, read(hostData, "$.expedition"));
        assertTrue(read(hostData, "$.metadata.equipment.knight_1.weapon.id") instanceof String);
        assertTrue(read(guestData, "$.metadata.equipment.rogue_2.armour.template_id") instanceof String);
        assertEquals(404, call(api, outsider, "GET", projection, null, key()).statusCode());
        assertEquals(409, call(api, host, "GET", base + "/presentation/v1?revision=1", null, key()).statusCode());
        assertEquals(0, ((Number) read(ok(call(api, host, "GET", base, null, key())), "$.revision")).intValue());
        assertEquals(1L, active(host));
        assertEquals(1L, active(guest));

        var leave = Map.of("revision", 0, "action", Map.of("type", "desperate_retreat"));
        String leaveKey = key();
        var settled = ok(call(api, host, "POST", base + "/explore", leave, leaveKey));
        assertEquals("complete", read(settled, "$.view.type"));
        assertEquals(settled.body(), ok(call(api, host, "POST", base + "/explore", leave, leaveKey)).body());
        assertEquals(0L, active(host));
        assertEquals(1L, active(guest));
        assertEquals(1, ((Number) read(ok(call(api, guest, "GET", base, null, key())), "$.revision")).intValue());
        var guestLeave = Map.of("revision", 1, "action", Map.of("type", "desperate_retreat"));
        ok(call(api, guest, "POST", base + "/explore", guestLeave, key()));
        assertEquals(0L, active(guest));
        for (Player account : List.of(host, guest)) {
            long id = Long.parseLong(account.id());
            assertEquals(1L, jdbc.sql("SELECT count(*) FROM settlements WHERE account_id = ?").param(id).query(Long.class).single());
            assertEquals(1L, jdbc.sql("SELECT count(*) FROM coop_company_settlements WHERE account_id = ?").param(id).query(Long.class).single());
            var get = Map.of("type", "query_request", "request_id", "home", "session_id", "home",
                    "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"), "query", Map.of("type", "get_sanctuary"));
            var home = ok(call(api, account, "POST", "/expeditions/queries", get, key()));
            List<?> history = read(home, "$.view.settlements");
            assertEquals(1, history.size());
        }
        assertTrue(ledger.reconcile().isEmpty());
    }

    @Test
    void aPairKeepsLayoutHistoryAndMineralTurnsAcrossNewParties() {
        verifyPairLayoutHistory("canto1:tide_eye_matriarch", "15");
        verifyPairLayoutHistory("canto1:tidewarden", "15");
    }

    private void verifyPairLayoutHistory(String scenario, String version) {
        var api = new ApiClient(port);
        var first = present(api);
        var second = present(api);
        var layoutVariants = new java.util.HashSet<Integer>();
        var roomPlans = new java.util.HashSet<>();
        var start = Map.of("scenario_id", scenario, "tier", "medium");
        for (int draw = 0; draw < 3; draw++) {
            Player host = draw % 2 == 0 ? first : second;
            Player guest = host.equals(first) ? second : first;
            String lobby = lobby(api, host, guest);
            ok(call(api, host, "POST", lobby + "/ready", ROSTER, key()));
            ok(call(api, guest, "POST", lobby + "/ready", ROSTER, key()));
            var opened = ok(call(api, host, "POST", lobby + "/embark", start, key()));
            String run = read(opened, "$.expedition_id");
            String base = "/coop/v1/expeditions/" + run;
            var resumed = ok(call(api, guest, "GET", base, null, key()));
            assertEquals("a1", read(resumed, "$.view.room_id"));
            var rows = ApiClient.<List<String>>read(opened, "$.view.expedition.room_plan.rows");
            assertEquals(rows, ApiClient.<List<String>>read(resumed, "$.view.expedition.room_plan.rows"));
            assertTrue(roomPlans.add(rows));
            int variant = jdbc.sql("SELECT (pinned_inputs->>'layout_variant')::int FROM coop_expeditions WHERE id = ?")
                    .param(Long.parseLong(run)).query(Integer.class).single();
            assertTrue(layoutVariants.add(variant));
            assertEquals(version, jdbc.sql("SELECT pinned_inputs->>'layout_version' FROM coop_expeditions WHERE id = ?")
                    .param(Long.parseLong(run)).query(String.class).single());
            String mineralTurns = jdbc.sql("SELECT (pinned_inputs->'mineral_odd_v1')::text FROM coop_expeditions WHERE id = ?")
                    .param(Long.parseLong(run)).query(String.class).single();
            assertEquals(draw == 0 ? Map.of() : Map.of("canto1:mineral_iron_ore", Long.parseLong(second.id())),
                    ContentJson.read(mineralTurns));
            int revision = 0;
            if (draw == 0) {
                // The runtime test covers the split. Seed an append-only exploration event to test its carry-over.
                var store = new CoopDecisionStore(jdbc);
                long expedition = Long.parseLong(run);
                tx.executeWithoutResult(status -> {
                    long current = store.lockExpedition(expedition).orElseThrow();
                    store.explore(expedition, current, Map.of("account", Long.parseLong(host.id()), "at", store.now().toString(),
                            "action", Map.of("type", "discard", "slot", 15),
                            "mineral_odd", Map.of("canto1:mineral_iron_ore", Long.parseLong(second.id()))), null);
                });
                revision = 1;
            }
            ok(call(api, host, "POST", base + "/explore", Map.of("revision", revision, "action", Map.of("type", "desperate_retreat")), key()));
            ok(call(api, guest, "POST", base + "/explore", Map.of("revision", revision + 1, "action", Map.of("type", "desperate_retreat")), key()));
            ok(call(api, host, "POST", "/sanctuary/enter", null, key()));
            ok(call(api, guest, "POST", "/sanctuary/enter", null, key()));
            ok(call(api, host, "POST", "/parties/current/leave", null, key()));
        }
    }

    @Test
    void boardDepartureRejectsStalePapersAndCrewsAndIsolatesTwoExpeditions() {
        var api = new ApiClient(port);
        var staff = present(api);
        var host = present(api);
        var guest = present(api);
        var otherHost = present(api);
        var otherGuest = present(api);
        var solo = present(api);
        String board = "/sanctuary/quest-board/v1";
        String route = "canto1:root_mother";
        jdbc.sql("UPDATE accounts SET roles = array_append(roles, 'ADMIN') WHERE id = ?")
                .param(Long.parseLong(staff.id())).update();
        var terms = Map.<String, Object>of("audience", "public", "subject_id", route,
                "expires_at", Instant.now().plusSeconds(3600).toString(),
                "content", Map.of("en", Map.of("title", "Ossuary Well", "summary", "Ossuary Well", "body", "Prepare to depart.")));
        var publicPost = new java.util.HashMap<>(terms);
        publicPost.put("kind", "expedition");
        String paperId = read(ok(call(api, staff, "POST", board + "/posts", publicPost, key())), "$.id");
        String paper = board + "/posts/" + paperId;
        assertEquals(route, read(ok(call(api, solo, "GET", paper + "/preparation", null, key())), "$.route"));
        String session = "board-solo-" + key();
        var request = Map.of("type", "command_request", "request_id", "start", "session_id", session,
                "expected_revision", 0, "idempotency_key", "start", "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"),
                "command", Map.of("type", "start_run", "scenario_id", route, "tier", "easy",
                        "party_ids", List.of("knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"), "supplies", List.of()));
        var command = Map.of("seq", 1, "command", request, "quest_paper_id", paperId);
        var soloRun = ok(call(api, solo, "POST", "/expeditions/" + session + "/commands", command, key()));
        assertEquals("exploration", read(soloRun, "$.view.type"));

        String party = read(ok(call(api, host, "POST", board + "/parties", null, key())), "$.id");
        var recruiting = new java.util.HashMap<>(terms);
        recruiting.put("kind", "recruitment");
        recruiting.put("party_id", party);
        String recruitment = board + "/posts/" + ApiClient.<String>read(
                ok(call(api, host, "POST", board + "/posts", recruiting, key())), "$.id");
        assertEquals("board_party_required", read(call(api, guest, "GET", recruitment + "/preparation", null, key()), "$.code"));
        String priorCrew = read(ok(call(api, host, "GET", paper + "/preparation", null, key())), "$.party_revision");
        String app = board + "/applications/" + ApiClient.<String>read(
                ok(call(api, guest, "POST", recruitment + "/applications", null, key())), "$.id");
        ok(call(api, host, "POST", app + "/approve", null, key()));
        ok(call(api, guest, "POST", app + "/confirm", null, key()));
        var firstLobby = "/coop/v1/parties/" + party;
        var secondLobby = lobby(api, otherHost, otherGuest);
        String firstCrew = read(ok(call(api, host, "GET", paper + "/preparation", null, key())), "$.party_revision");
        String secondCrew = read(ok(call(api, otherHost, "GET", paper + "/preparation", null, key())), "$.party_revision");
        assertNotEquals(priorCrew, firstCrew);
        assertEquals(firstCrew, read(ok(call(api, guest, "GET", recruitment + "/preparation", null, key())), "$.party_revision"));

        var firstBody = Map.of("scenario_id", route, "tier", "easy", "quest_paper_id", paperId, "party_revision", firstCrew);
        var secondBody = Map.of("scenario_id", route, "tier", "easy", "quest_paper_id", paperId, "party_revision", secondCrew);
        assertEquals(400, call(api, host, "POST", firstLobby + "/ready", Map.of("roster", List.of("knight_1", "knight_1")), key()).statusCode());
        for (var player : List.of(host, guest)) ok(call(api, player, "POST", firstLobby + "/ready", ROSTER, key()));
        for (var player : List.of(otherHost, otherGuest)) ok(call(api, player, "POST", secondLobby + "/ready", ROSTER, key()));
        assertEquals(404, boardEmbark(api, guest, firstLobby, firstBody, key()).statusCode());
        assertEquals("board_party_changed", read(boardEmbark(api, host, firstLobby,
                Map.of("scenario_id", route, "tier", "easy", "quest_paper_id", paperId, "party_revision", priorCrew), key()), "$.code"));
        var wrongRoute = new java.util.HashMap<>(firstBody);
        wrongRoute.put("scenario_id", "expedition");
        assertEquals("board_paper_unavailable", read(boardEmbark(api, host, firstLobby, wrongRoute, key()), "$.code"));
        String intent = key();
        var first = ok(boardEmbark(api, host, firstLobby, firstBody, intent));
        String firstRun = read(first, "$.expedition_id");
        String secondRun = read(ok(boardEmbark(api, otherHost, secondLobby, secondBody, key())), "$.expedition_id");
        assertNotEquals(firstRun, secondRun);
        assertEquals(firstRun, read(ok(call(api, guest, "GET", "/coop/v1/current", null, key())), "$.expedition_id"));
        assertEquals(secondRun, read(ok(call(api, otherGuest, "GET", "/coop/v1/current", null, key())), "$.expedition_id"));
        ok(call(api, staff, "POST", paper + "/close", Map.of("reason", "End of fixture"), key()));
        assertEquals("board_paper_unavailable", read(call(api, staff, "GET", paper + "/preparation", null, key()), "$.code"));
        assertEquals(first.body(), ok(boardEmbark(api, host, firstLobby, firstBody, intent)).body());
        assertEquals("board_paper_unavailable", read(call(api, staff, "POST", "/expeditions/" + session + "/commands", command, key()), "$.code"));
        for (Map.Entry<String, List<Player>> group : Map.of(firstRun, List.of(host, guest), secondRun, List.of(otherHost, otherGuest)).entrySet()) {
            String path = "/coop/v1/expeditions/" + group.getKey();
            assertEquals(0, ((Number) read(ok(call(api, group.getValue().getFirst(), "GET", path, null, key())), "$.revision")).intValue());
            for (int i = 0; i < group.getValue().size(); i++) {
                Player player = group.getValue().get(i);
                ok(call(api, player, "POST", path + "/explore", Map.of("revision", i, "action", Map.of("type", "desperate_retreat")), key()));
                assertEquals(1L, count("coop_company_settlements", player));
                assertEquals(1L, count("settlements", player));
            }
        }
    }

    private HttpResponse<String> boardEmbark(ApiClient api, Player player, String lobby, Map<String, String> body, String key) {
        String packs = expeditions.activePacks().entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(java.util.stream.Collectors.joining(","));
        return api.call("POST", lobby + "/embark", ContentJson.write(body), "Authorization", "Bearer " + player.token(),
                "Idempotency-Key", key, "X-Content-Packs", packs);
    }

    @Test
    void activeEncounterRejectsLateArrivalAndWipeRecordsOnlyItsOwnersLosses() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        String lobby = lobby(api, host, guest);
        for (var player : List.of(host, guest)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        String id = read(ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
        String path = "/coop/v1/expeditions/" + id;
        move(api, host, path, 0, "south");
        move(api, host, path, 1, "west");
        var approach = Map.of("type", "approach", "member_id", "knight_1", "initiative", "party");
        var combat = ok(call(api, host, "POST", path + "/explore", Map.of("revision", 2, "action", approach), key()));
        assertEquals("combat", read(combat, "$.view.type"));
        move(api, guest, path, 3, "south");
        move(api, guest, path, 4, "west");
        var late = call(api, guest, "POST", path + "/explore", Map.of("revision", 5, "action", approach), key());
        assertEquals(409, late.statusCode());
        assertEquals("coop_encounter_already_started", read(late, "$.code"));
        for (int turn = 0; turn < 70 && "combat".equals(read(combat, "$.view.type")); turn++) {
            long encounter = ((Number) read(combat, "$.encounter_id")).longValue();
            long decision = ((Number) read(combat, "$.decision_id")).longValue();
            combat = ok(call(api, host, "POST", path + "/decide", Map.of("encounter_id", encounter, "decision_id", decision,
                    "action", Map.of("type", "pass_turn")), key()));
        }
        assertEquals("party_wipe", read(combat, "$.view.settlement.ending"));
        assertEquals(0L, active(host));
        assertEquals(1L, active(guest));
        assertEquals(2L, count("chronicle_entries", host));
        assertEquals(0L, count("chronicle_entries", guest));
        for(int retry=0;retry<2;retry++) {
            var memorial=ok(call(api,host,"GET","/coop/v1/legacy",null,key()));
            assertEquals(2,((List<?>)read(memorial,"$.characters[*].milestones.memorial.place")).size());
            assertEquals(List.of(1,1),read(memorial,"$.characters[*].stats.trips"));
        }
        assertEquals(0L,count("character_journeys",guest));
        ok(call(api,host,"POST","/coop/v1/legacy/share",
                Map.of("member","knight_1","kind","memorial","visible",true),key()));
        var grave=ok(call(api,guest,"GET","/coop/v1/legacy/"+host.id(),null,key()));
        assertEquals(1,((List<?>)read(grave,"$.published")).size());
        assertEquals("memorial",read(grave,"$.published[0].kind"));
        assertFalse(grave.body().contains("rogue"));
        assertEquals(0L,active(host));
        assertEquals(1L, count("coop_company_settlements", host));
        assertEquals(0L, count("coop_company_settlements", guest));
        assertEquals(0, ((List<?>) read(ok(call(api, host, "GET", "/recovery/v1/contracts", null, key())), "$.contracts")).size());
        var guestRoom = ok(call(api, guest, "GET", path, null, key()));
        long revision = ((Number) read(guestRoom, "$.revision")).longValue();
        List<String> corpse = read(guestRoom, "$.view.expedition.peer_corpse_gear[*].id");
        assertFalse(corpse.isEmpty());
        String gear = corpse.getFirst();
        ok(call(api, guest, "POST", path + "/explore", Map.of("revision", revision++, "action", Map.of("type", "discard", "slot", 0)), key()));
        var loot = Map.of("type", "loot_corpse", "item_id", gear);
        String lootKey = key();
        var claim = Map.of("revision", revision++, "action", loot);
        var claimed = ok(call(api, guest, "POST", path + "/explore", claim, lootKey));
        assertEquals(claimed.body(), ok(call(api, guest, "POST", path + "/explore", claim, lootKey)).body());
        String inventoryId = lunadust.runtime.FallenGear.inventoryId(Long.parseLong(host.id()), gear);
        List<String> carried = read(ok(call(api, guest, "GET", path, null, key())), "$.view.expedition.pack[*].id");
        assertEquals(1L, carried.stream().filter(inventoryId::equals).count());
        assertEquals(409, call(api, guest, "POST", path + "/explore", Map.of("revision", revision, "action", loot), key()).statusCode());
        ok(call(api, guest, "POST", path + "/explore", Map.of("revision", revision, "action", Map.of("type", "desperate_retreat")), key()));
        assertEquals(1L, count("fallen_recovery_effects", guest));
        assertEquals(0L, count("fallen_recovery_effects", host));
        tx.executeWithoutResult(status -> {
            var account = Long.parseLong(guest.id());
            var inventory = expeditions.detachedCompany(account, 0).tradeCompany(account).inventory();
            assertTrue(inventory.gear().containsKey(inventoryId));
            assertFalse(inventory.supplies().containsKey(inventoryId));
        });
        var recoveryPath = "/recovery/v1/contracts";
        var listing = ok(call(api, host, "GET", recoveryPath, null, key()));
        assertEquals(1, ((List<?>) read(listing, "$.contracts")).size());
        String contract = read(listing, "$.contracts[0].id");
        assertEquals(409, call(api, host, "POST", recoveryPath + "/" + contract + "/claim", Map.of("item_id", gear), key()).statusCode());
        var home = Map.of("type", "query_request", "request_id", "home", "session_id", "home",
                "versions", Map.of("contract", "v2", "rules", "p3", "content", "p3"), "query", Map.of("type", "get_sanctuary"));
        List<String> burns = read(ok(call(api, host, "POST", "/expeditions/queries", home, key())), "$.view.settlements[*].burns[*].source");
        assertFalse(burns.contains("fallen"));
        assertTrue(ledger.reconcile().isEmpty());
    }

    private static void move(ApiClient api, Player player, String path, long revision, String direction) {
        ok(call(api, player, "POST", path + "/explore", Map.of("revision", revision, "action", Map.of("type", "move", "exit_id", direction)), key()));
    }

    @Test
    void storesSeparateAndJointEncountersWithReducedSurvivorRosters() {
        var api = new ApiClient(port);
        var host = present(api);
        var guest = present(api);
        String lobby = lobby(api, host, guest);
        for (var player : List.of(host, guest)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        String key = read(ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
        long expedition = Long.parseLong(key);
        long initiator = Long.parseLong(host.id());
        var store = new CoopDecisionStore(jdbc);
        tx.executeWithoutResult(status -> {
            long revision = store.lockExpedition(expedition).orElseThrow();
            var survivor = host.id() + ":knight_1";
            store.explore(expedition, revision, Map.of("fixture", "separate after loss"),
                    new HostedCoopExpedition.Encounter(1, "room-1", initiator, List.of(survivor), null));
            store.explore(expedition, revision + 1, Map.of("fixture", "joint after loss"),
                    new HostedCoopExpedition.Encounter(2, "room-2", initiator,
                            List.of(survivor, guest.id() + ":knight_1", guest.id() + ":rogue_2"), null));
        });
        assertEquals(List.of(1, 3), jdbc.sql("""
                SELECT jsonb_array_length(frozen_actors) FROM coop_encounters WHERE expedition_id = ? ORDER BY id""")
                .param(expedition).query(Integer.class).list());
    }

    @Test
    void sharedCurioCanBeClaimedOnlyOnceAndOverflowGoesToTheEligibleCompanion() {
        var api = new ApiClient(port);
        for (boolean overflow : List.of(false, true)) {
            var host = present(api);
            var guest = present(api);
            String lobby = lobby(api, host, guest);
            for (var player : List.of(host, guest)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
            String id = read(ok(call(api, host, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
            String path = "/coop/v1/expeditions/" + id;
            move(api, host, path, 0, "south");
            move(api, guest, path, 1, "south");
            long revision = 2;
            if (overflow) {
                ok(call(api, guest, "POST", path + "/explore", Map.of("revision", revision++, "action", Map.of("type", "discard", "slot", 0)), key()));
                // At seed 417 this return visit makes the unaided Curio check succeed while the host's pack stays full.
                move(api, host, path, revision++, "north");
                move(api, host, path, revision++, "south");
            }
            var interact = overflow ? Map.of("type", "interact", "member_id", "rogue_2")
                    : Map.of("type", "interact", "member_id", "rogue_2", "supply_id", "key");
            var claimed = ok(call(api, host, "POST", path + "/explore", Map.of("revision", revision++, "action", interact), key()));
            var duplicate = call(api, guest, "POST", path + "/explore", Map.of("revision", revision,
                    "action", Map.of("type", "interact", "member_id", "rogue_2")), key());
            assertEquals(409, duplicate.statusCode());
            assertEquals("coop_interaction_unavailable", read(duplicate, "$.code"));
            List<String> hostPack = read(claimed, "$.view.expedition.pack[*].id");
            List<String> guestPack = read(ok(call(api, guest, "GET", path, null, key())), "$.view.expedition.pack[*].id");
            assertEquals(1L, (overflow ? guestPack : hostPack).stream().filter("watch_relic"::equals).count());
            assertFalse((overflow ? hostPack : guestPack).contains("watch_relic"));
        }
    }

    @Test
    void hostedAbandonmentRequiresAnIssuedWarningAndHonorsAgreedExtraction() {
        verifyHostedExtraction(Extraction.CONFIRMED);
        verifyHostedExtraction(Extraction.AGREED);
        verifyHostedExtraction(Extraction.RECONNECTING);
    }

    private enum Extraction { CONFIRMED, AGREED, RECONNECTING }

    private void verifyHostedExtraction(Extraction outcome) {
        var api = new ApiClient(port);
        var leaving = present(api);
        var partner = present(api);
        String lobby = lobby(api, leaving, partner);
        for (var player : List.of(leaving, partner)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        String id = read(ok(call(api, leaving, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id");
        String path = "/coop/v1/expeditions/" + id;
        for (var player : List.of(leaving, partner)) {
            for (String direction : List.of("south", "west")) walk(api, player, path, direction);
        }
        var approach = Map.<String, Object>of("type", "approach", "member_id", "knight_1", "initiative", "party");
        var combat = command(api, leaving, path, approach);
        for (int turn = 0; turn < 70 && "combat".equals(read(combat, "$.view.type")); turn++) {
            Player actor = leaving.id().equals(read(combat, "$.turn_owner")) ? leaving : partner;
            combat = battle(api, actor, path, false);
        }
        assertEquals("exploration", read(combat, "$.view.type"));
        for (var player : List.of(leaving, partner)) {
            for (String direction : List.of("west", "south")) walk(api, player, path, direction);
        }
        command(api, leaving, path, Map.of("type", "interact", "member_id", "rogue_2"));
        command(api, partner, path, Map.of("type", "interact", "member_id", "rogue_2"));
        walk(api, partner, path, "east");
        walk(api, leaving, path, "west");
        combat = command(api, leaving, path, approach);
        for (int turn = 0; turn < 70 && "combat".equals(read(combat, "$.view.type")); turn++) {
            combat = battle(api, leaving, path, false);
        }
        assertEquals("exploration", read(combat, "$.view.type"));
        for (String direction : List.of("south", "west", "south")) walk(api, leaving, path, direction);
        assertEquals("room-8", read(ok(call(api, leaving, "GET", path, null, key())), "$.view.room_id"));
        assertEquals(0L, bountyCount(id));

        combat = command(api, partner, path, approach);
        for (int turn = 0; turn < 65 && !combat.body().contains("\"assistance_available\":true")
                && "combat".equals(read(combat, "$.view.type")); turn++) combat = battle(api, partner, path, true);
        assertEquals(true, read(combat, "$.assistance_available"));
        String assistance = "/bounties/v1/expeditions/" + id + "/assistance";
        ok(call(api, partner, "POST", assistance, Map.of("kind", "request"), key()));
        if (outcome == Extraction.RECONNECTING) {
            jdbc.sql("""
                    UPDATE bounty_coop_presence SET seen_at = clock_timestamp() - interval '5 seconds'
                    WHERE expedition_id = ? AND account_id = ?""")
                    .params(Long.parseLong(id), Long.parseLong(partner.id())).update();
            assertEquals("complete", read(command(api, leaving, path, Map.of("type", "extract")), "$.view.type"));
            assertEquals(0L, bountyCount(id));
            return;
        }
        assertEquals(409, call(api, partner, "POST", assistance, Map.of("kind", "agree", "confirmation", "unissued"), key()).statusCode());
        var warning = command(api, leaving, path, Map.of("type", "extract", "bounty_confirmation", "unissued"));
        String token = read(warning, "$.bounty_warning.confirmation");
        assertEquals("exploration", read(warning, "$.view.type"));
        assertEquals(0L, bountyCount(id));
        var offered = ok(call(api, partner, "GET", path, null, key()));
        assertEquals(token, read(offered, "$.extraction_offer"));
        if (outcome == Extraction.AGREED) ok(call(api, partner, "POST", assistance, Map.of("kind", "agree", "confirmation", token), key()));
        var accepted = command(api, leaving, path, Map.of("type", "extract", "bounty_confirmation", token));
        assertEquals("complete", read(accepted, "$.view.type"));
        assertEquals(outcome == Extraction.CONFIRMED ? 1L : 0L, bountyCount(id));
        if (outcome == Extraction.CONFIRMED) {
            assertEquals(1L, jdbc.sql("""
                    SELECT count(*) FROM bounty_contracts c JOIN coop_events e
                        ON (c.expedition_id, c.extraction_revision) = (e.expedition_id, e.revision)
                    WHERE c.expedition_id = ? AND e.event->'action'->>'bounty_confirmation' = ?""")
                    .params(Long.parseLong(id), token).query(Long.class).single());
        }
    }

    private long bountyCount(String id) {
        return jdbc.sql("SELECT count(*) FROM bounty_contracts WHERE expedition_id = ?")
                .param(Long.parseLong(id)).query(Long.class).single();
    }

    private HttpResponse<String> command(ApiClient api, Player player, String path, Map<String, Object> action) {
        Number revision = read(ok(call(api, player, "GET", path, null, key())), "$.revision");
        return ok(call(api, player, "POST", path + "/explore", Map.of("revision", revision, "action", action), key()));
    }

    private void walk(ApiClient api, Player player, String path, String direction) {
        command(api, player, path, Map.of("type", "move", "exit_id", direction));
    }

    private HttpResponse<String> battle(ApiClient api, Player player, String path, boolean pass) {
        var state = ok(call(api, player, "GET", path, null, key()));
        return ok(call(api, player, "POST", path + "/decide", battleCommand(state, pass), key()));
    }

    private static Map<String,Object> battleCommand(HttpResponse<String> state, boolean pass) {
        Number encounter = read(state, "$.encounter_id");
        Number decision = read(state, "$.decision_id");
        List<Map<String, Object>> actions = read(state, "$.view.actions");
        List<String> enemies = read(state, "$.view.combatants[?(@.side == 'enemy')].id");
        var action = Map.<String, Object>of("type", "pass_turn");
        if (!pass) for (var skill : actions) {
            var target = ((List<?>) skill.get("target_ids")).stream().filter(enemies::contains).findFirst();
            if (target.isPresent()) {
                action = Map.of("type", "use_skill", "skill_id", skill.get("skill_id"), "target_id", target.get());
                break;
            }
        }
        return Map.of("encounter_id", encounter, "decision_id", decision, "action", action);
    }

    @Test
    void bountyNeedsScopedAssistanceAndPaysAValidTwoAccountHuntOnlyOnce() {
        var api = new ApiClient(port);
        var wanted = present(api);
        var partner = present(api);
        var hunter = present(api);
        String contract = qualifyFixture(api, wanted, partner, true);
        String papers = "/sanctuary/quest-board/v1/posts";
        jdbc.sql("UPDATE accounts SET roles = array_append(roles, 'ADMIN') WHERE id = ?")
                .param(Long.parseLong(partner.id())).update();
        var posting = call(api, partner, "POST", papers, Map.of("kind","bounty","audience","public","subject_id",contract,
                "expires_at",Instant.now().plusSeconds(3600).toString(),
                "content",Map.of("en",Map.of("title","Bounty","summary","Sanctuary warrant","body","Visit the bounty area."))),key());
        assertEquals(201, posting.statusCode(), posting.body());
        String paper = papers + "/" + ApiClient.<String>read(posting, "$.id");
        var published = ok(call(api,hunter,"GET",paper,null,key()));
        assertEquals(contract,read(published,"$.subject_id"));
        assertEquals(wanted.id(), read(published,"$.facts[0].value"));
        assertEquals("40 Gold", read(published,"$.facts[2].value"));
        String board = "/bounties/v1";
        assertEquals(409, call(api, hunter, "POST", board + "/contracts/" + contract + "/claim", null, key()).statusCode());
        assertEquals(409, call(api, wanted, "POST", board + "/contracts/" + contract + "/claim", null, key()).statusCode());
        for (var player : List.of(hunter, wanted)) ok(call(api, player, "POST", board + "/area", ROSTER, key()));
        String startKey = key();
        String claimPath = board + "/contracts/" + contract + "/claim";
        ok(call(api, wanted, "POST", "/sanctuary/leave", null, key()));
        ok(call(api, wanted, "POST", "/sanctuary/enter", null, key()));
        assertEquals(false, read(ok(call(api, hunter, "GET", board + "/board", null, key())), "$.contracts[0].wanted_ready"));
        assertEquals(409, call(api, hunter, "POST", claimPath, null, key()).statusCode());
        ok(call(api, wanted, "POST", board + "/area", ROSTER, key()));
        var concurrent = CompletableFuture.supplyAsync(() -> call(api, hunter, "POST", claimPath, null, startKey));
        var game = ok(call(api, hunter, "POST", claimPath, null, startKey));
        assertEquals(game.body(), ok(concurrent.join()).body());
        assertEquals(409, call(api, hunter, "POST", claimPath, null, key()).statusCode());
        String id = read(game, "$.id");
        String path = board + "/hunts/" + id;
        assertEquals(404, call(api, partner, "GET", path, null, key()).statusCode());
        long winner = Long.parseLong(hunter.id());
        var initial = game;
        String firstActor = read(initial, "$.turn_owner");
        Player spectator = firstActor.equals(hunter.id()) ? wanted : hunter;
        assertEquals(409, call(api, spectator, "POST", path + "/decide", Map.of("revision", 0, "action", Map.of("type", "pass_turn")), key()).statusCode());
        assertEquals(0, ((Number) read(ok(call(api, wanted, "GET", path, null, key())), "$.revision")).intValue());
        Map<String, Object> last = null;
        String finalKey = "";
        Player actor = hunter;
        for (int turn = 0; turn < 80 && "active".equals(read(game, "$.state")); turn++) {
            String owner = read(game, "$.turn_owner");
            actor = hunter.id().equals(owner) ? hunter : wanted;
            game = ok(call(api, actor, "GET", path, null, key()));
            List<Map<String, Object>> options = read(game, "$.view.actions");
            var action = actor == hunter ? attack(options, wanted.id()) : Map.<String, Object>of("type", "pass_turn");
            last = Map.of("revision", ((Number) read(game, "$.revision")).longValue(), "action", action);
            finalKey = key();
            var decidedBy = actor;
            var payload = last;
            var decisionKey = finalKey;
            var retry = CompletableFuture.supplyAsync(() -> call(api, decidedBy, "POST", path + "/decide", payload, decisionKey));
            game = ok(call(api, actor, "POST", path + "/decide", last, finalKey));
            assertEquals(game.body(), ok(retry.join()).body());
        }
        assertEquals("hunter_won", read(game, "$.state"));
        assertEquals("closed", read(ok(call(api,hunter,"GET",paper,null,key())),"$.status"));
        assertEquals(game.body(), ok(call(api, actor, "POST", path + "/decide", last, finalKey)).body());
        assertEquals(409, call(api, actor, "POST", path + "/decide", last, key()).statusCode());
        assertEquals(40, ((Number) read(ok(call(api, hunter, "GET", path, null, key())), "$.payout_gold")).intValue());
        assertEquals(1L, count("bounty_payouts", hunter));
        assertEquals(200, jdbc.sql("SELECT remaining_gold FROM bounty_budget WHERE version=1").query(Integer.class).single());
        assertEquals(0L, count("chronicle_entries", hunter));
        assertEquals(0L, count("chronicle_entries", wanted));
        tx.executeWithoutResult(status -> assertEquals(0, expeditions.detachedCompany(winner, 0).tradeCompany(winner).dust()));
        String second = qualifyFixture(api, wanted, partner, false);
        ok(call(api, wanted, "POST", board + "/area", ROSTER, key()));
        assertEquals(409, call(api, hunter, "POST", board + "/contracts/" + second + "/claim", null, key()).statusCode());
        assertTrue(ledger.reconcile().isEmpty());
    }

    private String qualifyFixture(ApiClient api, Player wanted, Player partner, boolean checkExclusions) {
        ok(call(api, wanted, "POST", "/sanctuary/enter", null, key()));
        ok(call(api, partner, "POST", "/sanctuary/enter", null, key()));
        var state = ok(call(api, wanted, "GET", "/coop/v1/current", null, key()));
        String lobby = "forming".equals(read(state, "$.status")) ? "/coop/v1/parties/" + read(state, "$.party_id") : lobby(api, wanted, partner);
        for (var player : List.of(wanted, partner)) ok(call(api, player, "POST", lobby + "/ready", ROSTER, key()));
        long expedition = Long.parseLong(read(ok(call(api, wanted, "POST", lobby + "/embark", EXPEDITION, key())), "$.expedition_id"));
        long leaving = Long.parseLong(wanted.id());
        long abandoned = Long.parseLong(partner.id());
        Instant now = Instant.parse("2026-11-28T00:00:00Z");
        String result = tx.execute(status -> {
            var coops = new CoopDecisionStore(jdbc);
            long revision = coops.lockExpedition(expedition).orElseThrow();
            coops.explore(expedition, revision, Map.of("fixture", "active encounter"),
                    new HostedCoopExpedition.Encounter(1, "room-2", abandoned, List.of(abandoned + ":knight_1", abandoned + ":rogue_2"), null));
            if (checkExclusions) assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now).isEmpty());
            bounties.signal(expedition, 1, abandoned, 1, "request", null);
            if (checkExclusions) {
                jdbc.sql("UPDATE bounty_coop_presence SET seen_at = ? WHERE expedition_id = ? AND account_id = ?")
                        .params(OffsetDateTime.parse("2026-11-27T23:59:45Z"), expedition, abandoned).update();
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now).isEmpty());
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15).minusNanos(1000)).isEmpty());
                assertFalse(bounties.signal(expedition, 1, abandoned, 1, "agree", "unissued"));
                var issued = bounties.issue(expedition, bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15)).orElseThrow());
                assertFalse(bounties.signal(expedition, 2, abandoned, 1, "agree", issued.confirmation()));
                assertTrue(bounties.signal(expedition, 1, abandoned, 1, "agree", issued.confirmation()));
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15)).isEmpty());
                assertTrue(bounties.warning(expedition, 2, leaving, abandoned, 1, now.plusSeconds(15)).isPresent());
                bounties.signal(expedition, 1, abandoned, 1, "withdraw", null);
                assertTrue(bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(15)).isEmpty());
                bounties.signal(expedition, 1, abandoned, 1, "request", null);
            }
            var warning = bounties.issue(expedition, bounties.warning(expedition, 1, leaving, abandoned, 1, now.plusSeconds(45)).orElseThrow());
            coops.explore(expedition, 1, Map.of("fixture", "confirmed early extraction", "confirmation", warning.confirmation()), null);
            bounties.open(expedition, 2, warning);
            jdbc.sql("UPDATE coop_expedition_members SET released_at=clock_timestamp() WHERE expedition_id = ?").param(expedition).update();
            jdbc.sql("UPDATE coop_expeditions SET phase='settled' WHERE id = ?").param(expedition).update();
            return jdbc.sql("SELECT id::text FROM bounty_contracts WHERE expedition_id = ?").param(expedition).query(String.class).single();
        });
        ok(call(api, wanted, "POST", "/sanctuary/enter", null, key()));
        ok(call(api, wanted, "POST", "/parties/current/leave", null, key()));
        return result;
    }

    private static Map<String, Object> attack(List<Map<String, Object>> options, String enemyPrefix) {
        for (var skill : options) {
            for (Object target : (List<?>) skill.get("target_ids")) {
                if (target.toString().startsWith(enemyPrefix + ":")) {
                    return Map.of("type", "use_skill", "skill_id", skill.get("skill_id"), "target_id", target);
                }
            }
        }
        return Map.of("type", "pass_turn");
    }

    private long count(String table, Player player) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE account_id = ?").param(Long.parseLong(player.id())).query(Long.class).single();
    }

    @Test
    void sanctuaryChatScopesModerationAndFloodControl() {
        var api = new ApiClient(port);
        var a = present(api);
        var b = present(api);
        var c = present(api);
        var d = present(api);
        String path = lobby(api,a,b);
        String party = path.substring(path.lastIndexOf("/")+1);
        lobby(api,c,d);
        String chat = "/social/v1/chat";
        String secret = key();
        var sent = ok(call(api,a,"POST",chat,Map.of("channel","party","party",party,"body",secret),key()));
        String id = read(sent,"$.id");
        assertTrue(ok(call(api,b,"GET",chat+"?channel=party",null,key())).body().contains(secret));
        for (String channel : List.of("world","area","party"))
            assertFalse(ok(call(api,c,"GET",chat+"?channel="+channel,null,key())).body().contains(secret));
        assertEquals(400,call(api,c,"POST",chat+"/moderation",Map.of("action","report","message",id),key()).statusCode());
        for (String action : List.of("report","block"))
            ok(call(api,b,"POST",chat+"/moderation",Map.of("action",action,"message",id),key()));
        assertFalse(ok(call(api,b,"GET",chat+"?channel=party",null,key())).body().contains(secret));
        assertEquals(1,jdbc.sql("SELECT count(*) FROM sanctuary_chat_reports WHERE message_id=?")
                .param(Long.parseLong(id)).query(Integer.class).single());
        ok(call(api,b,"POST",chat+"/moderation",Map.of("action","unblock","message",a.id()),key()));
        for (String channel : List.of("world","area")) {
            String word = key();
            ok(call(api,a,"POST",chat,Map.of("channel",channel,"body",word),key()));
            assertTrue(ok(call(api,c,"GET",chat+"?channel="+channel,null,key())).body().contains(word));
        }
        ok(call(api,a,"POST",chat,Map.of("channel","party","party",party,"danger",true),key()));
        assertEquals(429,call(api,a,"POST",chat,Map.of("channel","party","party",party,"danger",true),key()).statusCode());
        ok(call(api,a,"POST",chat,Map.of("channel","party","party",party,"body","fifth"),key()));
        assertEquals(429,call(api,a,"POST",chat,Map.of("channel","area","body","sixth"),key()).statusCode());
        ok(call(api,b,"POST","/parties/current/leave",null,key()));
        assertEquals(403,call(api,b,"GET",chat+"?channel=party",null,key()).statusCode());
        lobby(api,a,b);
        assertFalse(ok(call(api,b,"GET",chat+"?channel=party",null,key())).body().contains(secret));
    }

    private void outbreak(boolean on) {
        jdbc.sql("""
                UPDATE world_cycles SET outbreak_at=CASE WHEN :on THEN now() END, outbreak_scale=CASE WHEN :on THEN 1 END,
                    deadline=CASE WHEN :on THEN now()+interval '1 hour' END
                WHERE route='canto1:root_mother' AND closed_at IS NULL
                """).param("on",on).update();
    }

    @Test
    void anOutbreakCostsLightOnlyWhileItLastsAndSurvivesAReplay() {
        var api = new ApiClient(port);
        String route = "canto1:root_mother";
        var solo = present(api);
        var a = present(api);
        var b = present(api);
        try {
            var began = soloCommand(api,solo,"stirred",1,0,Map.of("type","start_run","scenario_id",route,"tier","easy",
                    "party_ids",List.of("knight_1","rogue_2","barber_surgeon_3","dustreader_4"),"supplies",List.of()));
            int light = read(began,"$.view.light");
            outbreak(true);
            var moved = soloCommand(api,solo,"stirred",2,1,Map.of("type","move","exit_id","east"));
            assertEquals(light-5,(int)read(moved,"$.view.light"));
            outbreak(false);
            // The log is replayed after the outbreak ended. A different result would stop the run.
            expeditions.evict(Long.parseLong(solo.id()));
            soloCommand(api,solo,"stirred",3,2,Map.of("type","desperate_retreat"));

            String lobby = lobby(api,a,b);
            for (var player : List.of(a,b)) ok(call(api,player,"POST",lobby+"/ready",ROSTER,key()));
            var started = ok(call(api,a,"POST",lobby+"/embark",Map.of("scenario_id",route,"tier","easy"),key()));
            String run = "/coop/v1/expeditions/"+read(started,"$.expedition_id");
            int before = read(started,"$.view.light");
            outbreak(true);
            walk(api,a,run,"east");
            outbreak(false);
            walk(api,b,run,"east");
            assertEquals(before-5,(int)read(ok(call(api,a,"GET",run,null,key())),"$.view.light"));
            assertEquals(before-4,(int)read(ok(call(api,b,"GET",run,null,key())),"$.view.light"));
        } finally {
            outbreak(false);
        }
    }

    @Test
    void sanctuaryRechecksTermsBeforeAnyPacking() {
        var api = new ApiClient(port);
        var a = present(api);
        var b = present(api);
        String path = lobby(api,a,b);
        long account = Long.parseLong(a.id());
        long bank = ledger.open("system:ready-fixture", "system", null, "gold");
        long gold = ledger.open("player:gold:" + account,"player",account,"gold");
        ledger.post("ready-fixture:" + account,"ready fixture",List.of(new Ledger.Leg(bank,-20),new Ledger.Leg(gold,20)));
        String provisions = "/sanctuary/provisions/v1";
        ok(call(api,a,"POST",provisions,Map.of("item","lantern_oil","quantity",1),key()));
        String route = "canto1:root_mother";
        UUID paper = jdbc.sql("""
                INSERT INTO quest_board_posts(publisher_id,kind,audience,subject_id,content,terms,published_at,expires_at)
                VALUES (?,'expedition','public',?,'{}','{"reward":20}',now(),now()+interval '1 hour') RETURNING id
                """).params(Long.parseLong(a.id()),route).query(UUID.class).single();
        String revision = read(ok(call(api,a,"GET","/sanctuary/quest-board/v1/posts/"+paper+"/preparation",null,key())),"$.party_revision");
        var body = Map.of("scenario_id",route,"tier","easy","quest_paper_id",paper.toString(),"party_revision",revision);
        assertEquals(404,call(api,b,"POST",path+"/plan",body,key()).statusCode());
        String plan = read(ok(call(api,a,"POST",path+"/plan",body,key())),"$.plan.revision");
        var ids = List.of("knight_1","rogue_2","barber_surgeon_3","dustreader_4");
        var vote = Map.of("roster",ids,"preferred",ids.subList(0,2),"plan_revision",plan);
        var packed = new java.util.HashMap<String,Object>(vote);
        packed.put("supplies",List.of(Map.of("id","lantern_oil","quantity",1)));
        ok(call(api,a,"POST",path+"/ready",packed,key()));
        ok(call(api,b,"POST",path+"/ready",vote,key()));
        jdbc.sql("UPDATE quest_board_posts SET content=jsonb_build_object('title','New art') WHERE id=?").param(paper).update();
        var unchanged = ok(call(api,b,"GET","/coop/v1/current",null,key()));
        assertEquals(2,((List<?>)read(unchanged,"$.ready_accounts")).size());
        jdbc.sql("UPDATE quest_board_posts SET terms=jsonb_build_object('reward',35) WHERE id=?").param(paper).update();
        assertEquals("coop_conditions_changed",read(boardEmbark(api,a,path,body,key()),"$.code"));
        assertEquals(0,active(a)+active(b));
        assertEquals(1,(int)read(ok(call(api,a,"GET",provisions,null,key())),"$.stock.lantern_oil"));
        var changed = ok(call(api,b,"GET","/coop/v1/current",null,key()));
        assertEquals("20",read(changed,"$.plan.previous.reward"));
        assertEquals("35",read(changed,"$.plan.facts.reward"));
        assertEquals(0,((List<?>)read(changed,"$.ready_accounts")).size());
        assertEquals(409,call(api,a,"POST",path+"/ready",vote,key()).statusCode());
        var revised = new java.util.HashMap<String,Object>(vote);
        revised.put("plan_revision",ApiClient.<String>read(changed,"$.plan.revision"));
        packed.put("plan_revision",revised.get("plan_revision"));
        ok(call(api,a,"POST",path+"/ready",packed,key()));
        assertEquals(409,boardEmbark(api,a,path,body,key()).statusCode());
        ok(call(api,b,"POST",path+"/ready",revised,key()));
        ok(boardEmbark(api,a,path,body,key()));
    }

    private static String lobby(ApiClient api, Player host, Player guest) {
        var invitation = ok(call(api, host, "POST", "/sanctuary/invitations", Map.of("to", guest.id()), key()));
        String invite = read(invitation, "$.id");
        var accepted = ok(call(api, guest, "POST", "/sanctuary/invitations/" + invite + "/accept", null, key()));
        String party = read(accepted, "$.id");
        return "/coop/v1/parties/" + party;
    }

    private long active(Player player) {
        return jdbc.sql("SELECT count(*) FROM coop_expedition_members WHERE account_id = ? AND released_at IS NULL")
                .param(Long.parseLong(player.id())).query(Long.class).single();
    }

    private static Player present(ApiClient api) {
        var login = ok(api.signUp(key() + "@example.test"));
        var player = new Player(read(login, "$.accountId"), read(login, "$.accessToken"));
        ok(call(api, player, "POST", "/sanctuary/enter", null, key()));
        return player;
    }

    private static HttpResponse<String> call(ApiClient api, Player player, String method, String path, Object body, String key) {
        return api.call(method, path, body == null ? null : ContentJson.write(body), "Authorization", "Bearer " + player.token(), "Idempotency-Key", key);
    }

    private static HttpResponse<String> ok(HttpResponse<String> response) {
        assertTrue(response.statusCode() / 100 == 2, response.statusCode() + " " + response.body());
        return response;
    }

    private static String key() { return UUID.randomUUID().toString(); }
}
