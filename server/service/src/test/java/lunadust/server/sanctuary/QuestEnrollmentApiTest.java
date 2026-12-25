package lunadust.server.sanctuary;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class QuestEnrollmentApiTest {
    private static final String BOARD = "/sanctuary/quest-board/v1";
    private static final Map<String,Object> CONTENT = Map.of("en", Map.of("title","Expedition notice",
            "summary","Apply here","body","Meet at the Guild Hall"));
    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    private ApiClient api;

    @BeforeEach
    void client() { api = new ApiClient(port); }

    @Test
    void oneEventSeatAndFifoPromotionSurviveRetriesAndClosing() {
        var organizer = player(true);
        var first = player(false);
        var second = player(false);
        var third = player(false);
        String post = id(status(201, send(organizer,"POST",BOARD+"/posts",Map.of(
                "kind","event","audience","public","content",CONTENT,"venue","Guild Hall","capacity",1,
                "starts_at",Instant.now().plusSeconds(1200).toString(),"expires_at",Instant.now().plusSeconds(600).toString()))));
        String path = BOARD+"/posts/"+post+"/registration";
        String firstKey = key();
        var one = CompletableFuture.supplyAsync(() -> send(first,"POST",path+"/register",null,firstKey));
        var two = status(200,send(second,"POST",path+"/register",null));
        var answer = status(200,one.join());
        assertEquals(answer.body(),status(200,send(first,"POST",path+"/register",null,firstKey)).body());
        boolean firstConfirmed = "confirmed".equals(state(answer));
        var winner = firstConfirmed ? first : second;
        var waiter = firstConfirmed ? second : first;
        assertEquals("waitlisted",state(firstConfirmed ? two : answer));
        assertEquals("confirmed",state(status(200,send(winner,"GET",path,null))));
        assertEquals("waitlisted",state(status(200,send(third,"POST",path+"/register",null))));
        assertEquals(1, ApiClient.<Integer>read(status(200,send(waiter,"GET",path,null)),"$.waitlist_position"));
        assertEquals(2, ApiClient.<Integer>read(status(200,send(third,"GET",path,null)),"$.waitlist_position"));
        String withdraw = key();
        var cancelled = status(200,send(winner,"POST",path+"/withdraw",null,withdraw));
        assertEquals(cancelled.body(),status(200,send(winner,"POST",path+"/withdraw",null,withdraw)).body());
        assertEquals("confirmed",state(status(200,send(waiter,"GET",path,null))));
        assertEquals(1,ApiClient.<Integer>read(status(200,send(third,"GET",path,null)),"$.waitlist_position"));
        status(200,send(organizer,"POST",BOARD+"/posts/"+post+"/close",Map.of("reason","Signup deadline")));
        status(200,send(waiter,"POST",path+"/withdraw",null));
        var closed = status(200,send(third,"GET",path,null));
        assertEquals("waitlisted",state(closed));
        assertEquals("closed",read(closed,"$.registration"));
        status(409,send(winner,"POST",path+"/register",null));

        String alternate = id(status(201,send(organizer,"POST",BOARD+"/posts",Map.of(
                "kind","event","audience","public","content",CONTENT,"venue","Guild Hall","capacity",1,
                "starts_at",Instant.now().plusSeconds(1200).toString(),"expires_at",Instant.now().plusSeconds(600).toString()))));
        status(200,send(first,"POST",BOARD+"/posts/"+alternate+"/registration/register",null));
        status(200,send(organizer,"POST",BOARD+"/posts/"+alternate+"/cancel",Map.of("reason","Storm")));
        assertEquals("cancelled",state(status(200,send(first,"GET",BOARD+"/posts/"+alternate+"/registration",null))));
        status(409,send(second,"POST",BOARD+"/posts/"+alternate+"/registration/register",null));
    }

    @Test
    void oneHeldSeatAndExpiryUseTheSameCapacityAsInvitationsAndEmbark() {
        var leader = player(false);
        var first = player(false);
        var second = player(false);
        var guest = player(false);
        String party = id(status(201,send(leader,"POST",BOARD+"/parties",null)));
        String post = recruitment(leader,party);
        String paperwork = BOARD+"/posts/"+post+"/applications";
        for (int seat = 2; seat <= 7; seat++) {
            var candidate = player(false);
            String request = id(status(201,send(candidate,"POST",paperwork,null)));
            status(200,action(leader,request,"approve"));
            status(200,action(candidate,request,"confirm"));
        }
        assertEquals(7,countMembers(party));
        String a = id(status(201,send(first,"POST",paperwork,null)));
        String b = id(status(201,send(second,"POST",paperwork,null)));
        assertEquals(1, ((List<?>) read(status(200,send(first,"GET",paperwork,null)),"$.applications")).size());
        assertEquals(8, ((List<?>) read(status(200,send(leader,"GET",paperwork,null)),"$.applications")).size());
        status(404, action(guest,a,"approve"));
        String invite = invite(leader,guest);
        var approveFirst = CompletableFuture.supplyAsync(() -> action(leader,a,"approve"));
        var approveSecond = action(leader,b,"approve");
        var result = approveFirst.join();
        assertEquals(List.of(200,409),List.of(result.statusCode(),approveSecond.statusCode()).stream().sorted().toList());
        boolean aHeld = result.statusCode()==200;
        String held = aHeld ? a : b;
        String pending = aHeld ? b : a;
        var holder = aHeld ? first : second;
        var next = aHeld ? second : first;
        assertEquals("held",state(aHeld ? result : approveSecond));
        assertEquals("full",read(status(200,send(next,"GET",BOARD+"/applications",null)),"$.applications[0].status"));
        var reconnect = status(200, send(holder,"GET",BOARD+"/applications",null));
        assertEquals("held",read(reconnect,"$.applications[0].status"));
        Instant due = Instant.parse(read(reconnect,"$.applications[0].deadline_at"));
        Instant now = Instant.parse(read(reconnect,"$.applications[0].server_time"));
        assertTrue(due.isAfter(now) && !due.isAfter(now.plusSeconds(120)));
        status(404,action(next,held,"confirm"));
        status(409,send(guest,"POST","/sanctuary/invitations/"+invite+"/accept",null));
        status(409,send(leader,"POST","/parties/current/embark",null));
        jdbc.sql("UPDATE quest_party_applications SET deadline_at=clock_timestamp()-interval '1 second' WHERE id=?")
                .param(Long.parseLong(held)).update();
        assertEquals("hold_expired",read(status(409,action(holder,held,"confirm")),"$.code"));
        assertEquals("expired",read(status(200,send(holder,"GET",BOARD+"/applications",null)),"$.applications[0].status"));
        assertEquals("held",state(status(200,action(leader,pending,"approve"))));
        String confirmation = key();
        var accepted = status(200,send(next,"POST",BOARD+"/applications/"+pending+"/confirm",null,confirmation));
        assertEquals(accepted.body(),status(200,send(next,"POST",BOARD+"/applications/"+pending+"/confirm",null,confirmation)).body());
        assertEquals("confirmed",state(accepted));
        assertEquals(8,countMembers(party));
        status(409,send(guest,"POST","/sanctuary/invitations/"+invite+"/accept",null));
        status(200,send(leader,"POST","/parties/current/leave",null));
        assertEquals(0,countMembers(party));
        status(409,action(holder,held,"confirm"));
    }

    @Test
    void confirmationAndAnInvitationIntoAnotherPartyCannotBothJoin() {
        var leader = player(false);
        var applicant = player(false);
        var inviter = player(false);
        String one = id(status(201,send(leader,"POST",BOARD+"/parties",null)));
        String post = recruitment(leader,one);
        String app = id(status(201,send(applicant,"POST",BOARD+"/posts/"+post+"/applications",null)));
        status(200,action(leader,app,"approve"));
        String direct = invite(inviter,applicant);
        var confirm = CompletableFuture.supplyAsync(() -> action(applicant,app,"confirm"));
        var invitation = send(applicant,"POST","/sanctuary/invitations/"+direct+"/accept",null);
        var accepted = confirm.join();
        assertEquals(List.of(200,409),List.of(invitation.statusCode(),accepted.statusCode()).stream().sorted().toList(),
                invitation.body() + " and " + accepted.body());
        assertEquals(1,jdbc.sql("SELECT count(*) FROM party_members WHERE account_id=? AND left_at IS NULL")
                .param(applicant.id()).query(Integer.class).single());
        assertEquals(accepted.statusCode()==200 ? 2 : 1,countMembers(one));
    }

    private String invite(Player from,Player to) {
        status(200,send(from,"POST","/sanctuary/enter",null));
        status(200,send(to,"POST","/sanctuary/enter",null));
        return id(status(201,send(from,"POST","/sanctuary/invitations",Map.of("to",Long.toString(to.id())))));
    }
    private String recruitment(Player leader,String party) {
        return id(status(201,send(leader,"POST",BOARD+"/posts",Map.of("kind","recruitment","audience","public",
                "content",CONTENT,"party_id",party,"subject_id","expedition","expires_at",Instant.now().plusSeconds(1200).toString()))));
    }
    private int countMembers(String party) {
        return jdbc.sql("SELECT count(*) FROM party_members WHERE party_id=? AND left_at IS NULL")
                .param(Long.valueOf(party)).query(Integer.class).single();
    }
    private HttpResponse<String> action(Player player,String id,String operation) {
        return send(player,"POST",BOARD+"/applications/"+id+"/"+operation,null);
    }
    private record Player(long id,String token) {}
    private Player player(boolean staff) {
        String email="enrollment-"+key()+"@example.test";
        String token=read(status(200,api.signUp(email)),"$.accessToken");
        long account=jdbc.sql("SELECT id FROM accounts WHERE email=?").param(email).query(Long.class).single();
        if (staff) jdbc.sql("UPDATE accounts SET roles=array_append(roles,'ADMIN') WHERE id=?").param(account).update();
        return new Player(account,token);
    }
    private HttpResponse<String> send(Player player,String method,String route,Map<String,Object> body) {
        return send(player,method,route,body,key());
    }
    private HttpResponse<String> send(Player player,String method,String route,Map<String,Object> body,String key) {
        return api.call(method,route,body==null ? null : ContentJson.write(body),
                "Authorization","Bearer "+player.token(),"Idempotency-Key",key);
    }
    private static HttpResponse<String> status(int expected,HttpResponse<String> response) {
        assertEquals(expected,response.statusCode(),response.body());
        return response;
    }
    private static String state(HttpResponse<String> response) { return read(response,"$.status"); }
    private static String id(HttpResponse<String> response) { return read(response,"$.id"); }
    private static String key() { return UUID.randomUUID().toString(); }
}
