package lunadust.server.sanctuary;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class QuestBoardApiTest {
    private static final String BOARD = "/sanctuary/quest-board/v1";
    private static final String POSTS = BOARD + "/posts";
    private static final Map<String,Object> REASON = Map.of("reason","Event completed");
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;

    @Autowired QuestContracts contracts;
    @Autowired lunadust.server.worldstate.WorldCycles cycles;
    @Autowired lunadust.server.expeditions.Settlements settlements;
    @Autowired org.springframework.transaction.support.TransactionTemplate tx;

    private void settle(long account,String session,String route,String ending,int wins,int dust){
        var lost = ending.equals("party_wipe");
        var deaths=lost?List.of(Map.of("member_id","knight_1","place","a1","cause","combat")):List.of();
        var receipt=Map.of("ending",ending,"gold_awarded",0,"dust_awarded",dust,"deaths",deaths,"burns",List.of());
        var hero=new lunadust.runtime.CharacterJourney("knight_1","knight",1,route,"easy",List.of(),List.of(),
                wins,wins>0&&"full_extraction".equals(ending)?route:"",false,0,0,0);
        tx.executeWithoutResult(s->settlements.project(account,Map.of("session_id",session,
                "view",Map.of("settlement",receipt)),null,List.of(),List.of(hero)));
    }

    @Test
    void worldHuntLocksTermsBeforeExpiryAndPaysOnlyOnce(){
        var api=new ApiClient(port);
        var a=player(api,false);
        var b=player(api,false);
        check(200,get(api,a,BOARD+"?kind=expedition"));
        var id=jdbc.sql("SELECT id FROM quest_board_posts WHERE issue_key LIKE 'hunt:%' AND status='open'")
                .query(UUID.class).single();
        var offer=check(200,get(api,a,POSTS+"/"+id+"?locale=vi"));
        String route=read(offer,"$.subject_id");
        int gold=read(offer,"$.writ.reward");
        tx.executeWithoutResult(s->contracts.bind(id,List.of(a.id(),b.id()),"accepted","easy"));
        assertEquals("active",read(get(api,a,BOARD+"/contracts"),"$.contracts[0].status"));
        jdbc.sql("UPDATE quest_board_posts SET published_at=now()-interval '1 hour',expires_at=clock_timestamp(),terms=terms || '{\"reward\":999}' WHERE id=?")
                .param(id).update();
        check(409,get(api,a,POSTS+"/"+id+"/preparation"));
        org.junit.jupiter.api.Assertions.assertThrows(lunadust.server.web.ApiException.class,()->
                tx.executeWithoutResult(s->contracts.bind(id,List.of(999L),"late","easy")));
        for(int i=0;i<2;i++)settle(a.id(),"accepted",route,"full_extraction",1,0);
        settle(b.id(),"accepted",route,"partial_extraction",1,2);
        assertEquals(gold,jdbc.sql("SELECT amount FROM gold_expedition_awards WHERE account_id=?").param(a.id()).query(Integer.class).single());
        assertEquals(0,jdbc.sql("SELECT count(*) FROM gold_expedition_awards WHERE account_id=?").param(b.id()).query(Integer.class).single());
        assertEquals(2,jdbc.sql("SELECT dust_awarded FROM settlements WHERE account_id=?").param(b.id()).query(Integer.class).single());
        assertEquals("paid",read(get(api,a,BOARD+"/contracts"),"$.contracts[0].status"));
        assertEquals("failed",read(get(api,b,BOARD+"/contracts"),"$.contracts[0].status"));
        jdbc.sql("UPDATE quest_board_posts SET expires_at=now()+interval '1 hour',terms=jsonb_set(terms,'{reward}',to_jsonb(?::integer)) WHERE id=?").params(gold,id).update();
    }

    @Test
    void newWorldLightDemandChangesTheOfferButLeavesTheOriginalLocked(){
        var api=new ApiClient(port);
        var a=player(api,false);
        check(200,get(api,a,BOARD));
        var id=jdbc.sql("SELECT id FROM quest_board_posts WHERE issue_key LIKE 'hunt:%' AND status='open'")
                .query(UUID.class).single();
        var original=check(200,get(api,a,POSTS+"/"+id));
        tx.executeWithoutResult(s->contracts.bind(id,List.of(a.id()),"original","easy"));
        jdbc.sql("INSERT INTO world_modifier_activations(region,definition) VALUES ('ruins','{\"light_decay_per_move\":7}')").update();
        try{
            var revised=check(200,get(api,a,POSTS+"/"+id));
            assertNotEquals(id.toString(),id(revised));
            assertEquals(ApiClient.<Integer>read(original,"$.writ.reward"),ApiClient.<Integer>read(revised,"$.previous.reward"));
            assertEquals(ApiClient.<Integer>read(original,"$.writ.reward"),ApiClient.<Integer>read(get(api,a,BOARD+"/contracts"),"$.contracts[0].reward"));
            check(409,get(api,a,POSTS+"/"+id+"/preparation"));
        }finally{
            jdbc.sql("INSERT INTO world_modifier_activations(region,definition) VALUES ('ruins',NULL)").update();
            contracts.refresh();
        }
    }

    private UUID openHunt(ApiClient api,Player who){
        check(200,get(api,who,BOARD+"?kind=expedition"));
        return jdbc.sql("SELECT id FROM quest_board_posts WHERE issue_key LIKE 'hunt:%' AND status='open'")
                .query(UUID.class).single();
    }

    @Test
    void aReissuedHuntPaysAnAccountOncePerWatchButAllowsARetryAfterFailure(){
        var api=new ApiClient(port);
        var winner=player(api,false);
        var loser=player(api,false);
        var running=player(api,false);
        var first=openHunt(api,winner);
        String route=read(get(api,winner,POSTS+"/"+first),"$.subject_id");
        for(var p:List.of(winner,loser,running))
            tx.executeWithoutResult(s->contracts.bind(first,List.of(p.id()),"first","easy"));
        settle(winner.id(),"first",route,"full_extraction",1,0);
        settle(loser.id(),"first",route,"desperate_retreat",0,0);
        jdbc.sql("INSERT INTO world_modifier_activations(region,definition) VALUES ('ruins','{\"light_decay_per_move\":8}')").update();
        try{
            var again=openHunt(api,winner);
            assertNotEquals(first,again);
            for(var p:List.of(winner,running)){
                check(409,get(api,p,POSTS+"/"+again+"/preparation"));
                org.junit.jupiter.api.Assertions.assertThrows(lunadust.server.web.ApiException.class,()->
                        tx.executeWithoutResult(s->contracts.bind(again,List.of(p.id()),"again","easy")));
            }
            check(200,get(api,loser,POSTS+"/"+again+"/preparation"));
            tx.executeWithoutResult(s->contracts.bind(again,List.of(loser.id()),"again","easy"));
            settle(loser.id(),"again",route,"full_extraction",1,0);
            for(var p:List.of(winner,loser))
                assertEquals(1,jdbc.sql("SELECT count(*) FROM quest_contracts WHERE account_id=? AND paid>0")
                        .param(p.id()).query(Integer.class).single());
        }finally{
            jdbc.sql("INSERT INTO world_modifier_activations(region,definition) VALUES ('ruins',NULL)").update();
            contracts.refresh();
        }
    }

    @Test
    void onlyVerifiedLossCanIssueAnIndependentRescue(){
        var api=new ApiClient(port);
        var a=player(api,false);
        var b=player(api,false);
        String route="canto1:root_mother";
        String endpoint=BOARD+"/rescue";
        String auth="Bearer "+a.token();
        check(400,api.post(endpoint,"{\"gold\":999}","Authorization",auth,"Idempotency-Key",key()));
        check(409,api.post(endpoint,"{}","Authorization",auth,"Idempotency-Key",key()));
        settle(a.id(),"lost",route,"party_wipe",0,0);
        String post=id(check(201,api.post(endpoint,"{}","Authorization",auth,"Idempotency-Key",key())));
        check(409,api.post(endpoint,"{}","Authorization",auth,"Idempotency-Key",key()));
        var id=UUID.fromString(post);
        var detail=check(200,get(api,b,POSTS+"/"+id));
        assertEquals("rescue",read(detail,"$.writ.type"));
        assertFalse(detail.body().contains("knight_1"));
        assertFalse(detail.body().contains("own_request"));
        assertEquals(Boolean.TRUE, read(get(api,a,POSTS+"/"+id),"$.own_request"));
        check(409,get(api,a,POSTS+"/"+id+"/preparation"));
        org.junit.jupiter.api.Assertions.assertThrows(lunadust.server.web.ApiException.class,()->
                tx.executeWithoutResult(s->contracts.bind(id,List.of(a.id()),"self","easy")));
        tx.executeWithoutResult(s->contracts.bind(id,List.of(b.id()),"search","easy"));
        check(409,get(api,b,POSTS+"/"+id+"/preparation"));
        cycles.pin(route,List.of(b.id()),"search",null);
        settle(b.id(),"search",route,"partial_extraction",1,0);
        assertEquals(1,jdbc.sql("SELECT count(*) FROM world_inputs WHERE kind='rescue' AND run_key=?")
                .param("solo:"+b.id()+":search").query(Integer.class).single());
        assertEquals(30,jdbc.sql("SELECT paid FROM quest_contracts WHERE account_id=?").param(b.id()).query(Integer.class).single());
        assertEquals("party_wipe",jdbc.sql("SELECT ending FROM settlements WHERE account_id=?").param(a.id()).query(String.class).single());
        assertEquals(1,jdbc.sql("SELECT count(*) FROM chronicle_entries WHERE account_id=?").param(a.id()).query(Integer.class).single());
    }

    @Test
    void enforceCurrentAudienceAndKeepOrderedSnapshotsAcrossNewPosts() {
        var api = new ApiClient(port);
        var staff = player(api, true);
        var leader = player(api, false);
        var member = player(api, false);
        var stranger = player(api, false);
        long party = jdbc.sql("INSERT INTO parties(leader_account_id) VALUES (?) RETURNING id")
                .param(leader.id()).query(Long.class).single();
        jdbc.sql("INSERT INTO party_members (party_id,account_id) VALUES (?, ?),(?,?)")
                .params(party,leader.id(),party,member.id()).update();

        check(401, api.call("GET", BOARD, null));
        check(403, publish(api, stranger, paper("notice","public","Forged announcement")));
        check(403, publish(api, stranger, expedition("expedition")));
        check(403, publish(api, stranger, event("public", null)));
        check(403, publish(api, member, event("party", party)));
        check(403, publish(api, stranger, with(paper("bounty","public","Forged bounty"), "subject_id", "99")));
        check(400, publish(api, staff, with(paper("bounty","public","Unknown bounty"), "subject_id", "99")));
        check(400, publish(api, staff, expedition("forged_route")));
        var route = id(check(201, publish(api, staff, expedition("expedition"))));
        assertEquals("expedition",read(check(200,get(api,stranger,POSTS+"/"+route)),"$.subject_id"));
        assertTrue(get(api,stranger,POSTS+"/"+route).body().contains("minimum_ready_characters"));
        var paperBody = get(api,stranger,POSTS+"/"+route).body();
        assertTrue(paperBody.contains("death_risk_target"));
        assertTrue(paperBody.contains("Easy 10% / Medium 20% / Hard 45% / Hell 65%"));
        assertTrue(paperBody.contains("full_extraction"));
        check(403, manage(api, stranger, route, "withdraw", REASON));

        var privateNotice = with(paper("notice","party","Party notice"),"party_id",party);
        check(403, publish(api, stranger, privateNotice));
        var secret = id(check(201, publish(api, leader, privateNotice)));
        check(200, get(api, member, POSTS+"/"+secret));
        check(404, get(api, staff, POSTS+"/"+secret));
        check(403, manage(api, member, secret, "edit", Map.of("content",privateNotice.get("content"))));
        var partyEvent = id(check(201, publish(api, leader,event("party",party))));
        check(200,get(api,member,POSTS+"/"+partyEvent));
        check(404,get(api,stranger,POSTS+"/"+partyEvent));

        var recruiting = with(with(paper("recruitment","public","Build a group"),"party_id",party),"subject_id","expedition");
        check(403,publish(api,member,recruiting));
        var first = CompletableFuture.supplyAsync(() -> publish(api,leader,recruiting));
        var second = publish(api,leader,recruiting);
        var result = first.join();
        assertEquals(List.of(201,409),List.of(result.statusCode(),second.statusCode()).stream().sorted().toList());
        var recruit = id(result.statusCode() == 201 ? result : second);
        var detail = get(api,stranger,POSTS+"/"+recruit);
        assertEquals(Long.toString(party),read(check(200,detail),"$.subject_id"));
        assertEquals("open",read(detail,"$.status")); // Two members leave six open seats.
        check(403,manage(api,leader,recruit,"pin",Map.of("pinned",true,"reason","Pinned")));
        check(200,manage(api,staff,recruit,"pin",Map.of("pinned",true,"reason","Pinned")));

        Instant now = Instant.now();
        for (int i = 0; i < 7; i++) {
            var note = with(paper("notice","public","Public note "+i),"published_at",now.minusSeconds(300-i).toString());
            if (i == 0) note.put("urgent",true);
            String id = id(check(201,publish(api,staff,note)));
            if (i == 1) check(200,manage(api,staff,id,"pin",Map.of("pinned",true,"reason","Priority")));
        }
        var page1 = check(200,get(api,stranger,BOARD+"?kind=notice"));
        assertEquals(7,ApiClient.<Integer>read(page1,"$.total"));
        assertEquals("Public note 1",read(page1,"$.posts[0].title"));
        assertEquals("Public note 0",read(page1,"$.posts[1].title"));
        assertFalse(page1.body().contains(secret));
        var memberPage = check(200,get(api,member,BOARD+"?kind=notice"));
        String memberCursor = read(memberPage,"$.next_cursor");
        assertEquals(8,ApiClient.<Integer>read(memberPage,"$.total"));
        assertTrue(memberPage.body().contains(secret));
        String old = read(page1,"$.next_cursor");
        check(409,get(api,leader,BOARD+"?kind=notice&cursor="+old));
        check(409,get(api,stranger,BOARD+"?kind=event&cursor="+old));
        check(201,publish(api,staff,paper("notice","public","New eligible notice")));
        var page2 = check(200,get(api,stranger,BOARD+"?kind=notice&cursor="+old));
        assertEquals(2,ApiClient.<Integer>read(page2,"$.page"));
        assertEquals(7,ApiClient.<Integer>read(page2,"$.total"));
        assertEquals(ApiClient.<String>read(page1,"$.revision"),ApiClient.<String>read(page2,"$.revision"));
        assertNotEquals(ApiClient.<String>read(page1,"$.revision"),ApiClient.<String>read(get(api,stranger,BOARD+"?kind=notice"),"$.revision"));
        var scheduled = with(paper("notice","public","Future note"),"published_at",now.plusSeconds(90).toString());
        var future = id(check(201,publish(api,staff,scheduled)));
        check(404,get(api,stranger,POSTS+"/"+future));

        jdbc.sql("UPDATE party_members SET left_at=now() WHERE account_id=?").param(member.id()).update();
        check(404,get(api,member,POSTS+"/"+secret));
        assertEquals("board_snapshot_expired",read(check(409,get(api,member,BOARD+"?kind=notice&cursor="+memberCursor)),"$.code"));
        var publicEvent = id(check(201,publish(api,staff,event("public",null))));
        check(200,manage(api,staff,publicEvent,"edit",Map.of("content",paper("event","public","Updated event").get("content"))));
        assertEquals("Updated event", read(check(200,get(api,stranger,POSTS+"/"+publicEvent)),"$.title"));
        check(400,manage(api,staff,publicEvent,"edit",Map.of("capacity",12)));
        check(200,manage(api,staff,publicEvent,"withdraw",REASON));
        check(404,get(api,stranger,POSTS+"/"+publicEvent));
        assertEquals(1,jdbc.sql("SELECT count(*) FROM audit_log WHERE subject=? AND action='quest_board.withdraw'")
                .param(publicEvent).query(Integer.class).single());
        jdbc.sql("UPDATE quest_board_posts SET expires_at=? WHERE id=?")
                .params(java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).minusSeconds(1),UUID.fromString(read(page1,"$.posts[5].id"))).update();
        assertEquals("board_snapshot_expired",read(check(409,get(api,stranger,BOARD+"?kind=notice&cursor="+old)),"$.code"));
    }

    private record Player(long id, String token) {}
    private Player player(ApiClient api, boolean staff) {
        String account = "board-" + key() + "@example.test";
        String token=read(check(200,api.signUp(account)),"$.accessToken");
        long id=jdbc.sql("SELECT id FROM accounts WHERE email=?").param(account).query(Long.class).single();
        if (staff) jdbc.sql("UPDATE accounts SET roles=array_append(roles,'ADMIN') WHERE id=?").param(id).update();
        return new Player(id,token);
    }

    private Map<String,Object> paper(String kind, String audience, String title) {
        return with(Map.of("kind",kind,"audience",audience,"content",Map.of("en",Map.of("title",title,"summary","Summary",
                "body","Detail")), "expires_at",Instant.now().plusSeconds(3600).toString()),"urgent",false);
    }

    private Map<String,Object> expedition(String subject) {
        return with(paper("expedition","public","Expedition"),"subject_id",subject);
    }

    private Map<String,Object> event(String audience, Long party) {
        var fields = paper("event",audience,"Event");
        fields.putAll(Map.of("starts_at",Instant.now().plusSeconds(7200).toString(),"venue","Guild Hall","capacity",2));
        if (party != null) fields.put("party_id",party);
        return fields;
    }

    private static Map<String,Object> with(Map<String,Object> base, String key, Object value) {
        var fields=new HashMap<>(base);
        fields.put(key,value);
        return fields;
    }

    private static HttpResponse<String> publish(ApiClient api, Player player, Map<String,Object> fields) {
        return api.post(POSTS, ContentJson.write(fields), "Authorization", "Bearer " + player.token(), "Idempotency-Key", key());
    }
    private static HttpResponse<String> manage(ApiClient api, Player player, String id, String action, Map<String,Object> fields) {
        return api.post(POSTS+"/"+id+"/"+action, ContentJson.write(fields), "Authorization", "Bearer " + player.token(), "Idempotency-Key", key());
    }
    private static HttpResponse<String> get(ApiClient api, Player player, String path) {
        return api.call("GET",path,null,"Authorization","Bearer " + player.token());
    }
    private static HttpResponse<String> check(int status, HttpResponse<String> response) {
        assertEquals(status,response.statusCode(),response.body());
        return response;
    }
    private static String id(HttpResponse<String> message) { return read(message,"$.id"); }
    private static String key() { return UUID.randomUUID().toString(); }
}
