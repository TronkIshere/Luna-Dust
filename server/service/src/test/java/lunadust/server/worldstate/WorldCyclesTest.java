package lunadust.server.worldstate;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties="test.isolation=world-cycles")
@Import(TestDatabase.class)
class WorldCyclesTest {
    static final String WELL = "canto1:root_mother";
    static final String TEMPLE = "canto1:moonwatch_beast";
    @Autowired WorldCycles cycles;
    @Autowired JdbcClient db;
    @Autowired TransactionTemplate tx;
    long a, b;

    @Autowired WorldDirector director;

    // Exercise the persistence boundary with supplied pressures independently of the clock.
    private boolean checkpoint(String route,long id,long revision,double pressure) {
        return tx.execute(status -> {
            db.sql("SELECT pg_advisory_xact_lock(124519)").query((rs,n)->true).single();
            return cycles.apply(route,id,revision,pressure,
                    db.sql("SELECT clock_timestamp()").query(java.time.OffsetDateTime.class).single(),true,1,20);
        });
    }

    private long player() {
        return db.sql("INSERT INTO accounts(email,password_hash) VALUES (?,'test') RETURNING id")
                .param(UUID.randomUUID()+"@test.invalid").query(Long.class).single();
    }

    @BeforeEach
    void reset() {
        db.sql("TRUNCATE world_cycles,world_director_clock CASCADE").update();
        a = player();
        b = player();
    }

    private void hit(long who, String run, int vein, int strikes) {
        String id = "luna_dust_vein_"+vein;
        cycles.mined(who,run,Map.of("deposit_id",id), Map.of("view",Map.of("expedition",
                Map.of("dust_veins",List.of(Map.of("id",id,"strikes",strikes))))));
    }

    @Test
    void sharedMiningDuplicatesAndSeparateSoloSessions() throws Exception {
        cycles.pin(WELL,List.of(a,b),"coop",11L);
        cycles.pin(WELL,List.of(a,b),"coop",11L);
        hit(a,"coop",1,7);
        assertEquals(0,cycles.current(WELL).revision());
        try (var pool = Executors.newFixedThreadPool(6)) {
            var tasks = new java.util.ArrayList<Callable<Boolean>>();
            for (int i=0;i<24;i++) {
                long actor = i%2==0 ? a : b;
                int vein = i%3+1;
                tasks.add(() -> { hit(actor,"coop",vein,8); return true; });
            }
            for (var job : pool.invokeAll(tasks)) assertTrue(job.get());
        }
        assertEquals(3,cycles.current(WELL).revision());
        hit(a,"coop",4,8);
        hit(b,"coop",5,8);
        assertEquals(4,cycles.current(WELL).revision());
        for (long account : List.of(a,b)) {
            cycles.pin(WELL,List.of(account),"same-name",null);
            hit(account,"same-name",1,8);
        }
        assertEquals(6,cycles.current(WELL).revision());
        assertEquals(6,db.sql("SELECT count(*) FROM world_inputs").query(Integer.class).single());
    }

    @Test
    void staleCutAndRollbackNeverConsumeAnInput() {
        cycles.pin(WELL,List.of(a),"run",null);
        var before = cycles.current(WELL);
        tx.executeWithoutResult(status -> { hit(a,"run",1,8); status.setRollbackOnly(); });
        assertEquals(before,cycles.current(WELL));
        hit(a,"run",1,8);
        assertFalse(checkpoint(WELL,before.id(),before.revision(),80));
        assertEquals(0,cycles.current(WELL).processed());
        assertTrue(checkpoint(WELL,before.id(),1,23));
        assertEquals(2,cycles.current(WELL).processed());
        assertFalse(checkpoint(WELL,before.id(),1,23));
        assertEquals(1,db.sql("SELECT count(*) FROM world_checkpoints").query(Integer.class).single());
    }

    private void contract(long account,String session,String type) {
        db.sql("""
                WITH post AS (
                  INSERT INTO quest_board_posts(publisher_id,kind,audience,subject_id,content,published_at,expires_at)
                  VALUES (?,'expedition','public',?,'{}',now(),now()+interval '1 hour') RETURNING id)
                INSERT INTO quest_contracts(account_id,expedition_id,paper_id,route,objective,amount,tier,departed_at,paid)
                SELECT ?,?,id,?,?,50,'easy',now(),50 FROM post
                """).params(account,WELL,account,session,WELL,type).update();
    }

    @Test
    void restartAndDelayedSettlementUseTheOriginalCycle() throws Exception {
        cycles.pin(WELL,List.of(a,b),"early",55L);
        contract(a,"early","rescue");
        contract(b,"early","rescue");
        cycles.paidContract(a,"early");
        cycles.paidContract(b,"early");
        var cursor = cycles.current(WELL);
        assertEquals(1,cursor.revision());
        assertEquals("rescue",db.sql("SELECT kind FROM world_inputs").query(String.class).single());
        var reloaded = new WorldCycles(db,java.util.Set.of());
        assertEquals(cursor,tx.execute(status -> reloaded.current(WELL)));
        assertTrue(checkpoint(WELL,cursor.id(),1,80));
        cycles.pin(WELL,List.of(a),"late",null);
        contract(a,"late","hunt");
        db.sql("UPDATE world_cycles SET outbreak_at=now()-interval '21 hours',deadline=now()-interval '1 hour'").update();
        cycles.paidContract(a,"late");
        assertEquals(2,cycles.current(WELL).revision());
        assertTrue(checkpoint(WELL,cursor.id(),2,50));
        cycles.paidContract(a,"late");
        assertEquals(0,cycles.current(WELL).revision());
        assertEquals(50,db.sql("SELECT paid FROM quest_contracts WHERE account_id=? AND expedition_id='late'")
                .param(a).query(Integer.class).single());
    }

    @Test
    void calmAndWakingHaveDeadBandsAndAPinnedPartyDoesNotFollowThem() {
        cycles.pin(WELL,List.of(a,b),"together",913L);
        long id = cycles.current(WELL).id();
        int[] values = {24,25,23,50,43,40,20};
        int[] levels = {0,1,1,2,2,1,0};
        for (int i=0;i<values.length;i++) {
            assertTrue(checkpoint(WELL,id,i,values[i]));
            assertEquals(levels[i],cycles.current(WELL).stage());
        }
        assertEquals(2,db.sql("""
                SELECT count(*) FROM world_departures WHERE stage=0 AND revision=0 AND cycle_id=?
                """).param(id).query(Integer.class).single());
        assertEquals(1,db.sql("SELECT count(DISTINCT departed_at) FROM world_departures").query(Integer.class).single());
        assertEquals(7,db.sql("SELECT count(*) FROM world_checkpoints").query(Integer.class).single());
    }

    @Test
    void concurrentPartiesOneWinAndNoSpillover() throws Exception {
        var first = cycles.current(WELL);
        assertTrue(checkpoint(WELL,first.id(),0,80));
        for (long account : List.of(a,b)) {
            cycles.pin(WELL,List.of(account),"hunt",null);
            contract(account,"hunt","hunt");
        }
        try (var pool = Executors.newFixedThreadPool(4)) {
            var tasks = List.<Callable<Boolean>>of(
                    () -> { cycles.paidContract(a,"hunt"); return true; },
                    () -> { cycles.paidContract(b,"hunt"); return true; });
            for (var job : pool.invokeAll(tasks)) assertTrue(job.get());
            cycles.paidContract(b,"hunt");
            assertEquals(3,cycles.current(WELL).revision());
            assertTrue(checkpoint(WELL,first.id(),3,54));
            assertTrue(cycles.current(WELL).outbreak()); // Minimum window.
            db.sql("UPDATE world_cycles SET outbreak_at=now()-interval '4 hours'").update();
            assertTrue(checkpoint(WELL,first.id(),4,56));
            Callable<Boolean> finish = () -> checkpoint(WELL,first.id(),5,55);
            var results = pool.invokeAll(List.of(finish,finish));
            assertNotEquals(results.getFirst().get(),results.getLast().get());
        }
        var next = cycles.current(WELL);
        assertNotEquals(first.id(),next.id());
        assertEquals(5,next.pressure());
        assertEquals("cleared",db.sql("SELECT result FROM world_cycles WHERE id=?").param(first.id()).query(String.class).single());
        assertEquals("grace",db.sql("SELECT recovery FROM world_cycles WHERE id=?").param(next.id()).query(String.class).single());
        hit(a,"hunt",2,8);
        assertEquals(next,cycles.current(WELL));
        assertTrue(checkpoint(WELL,next.id(),0,90));
        assertFalse(cycles.current(WELL).outbreak()); // Global rest.
    }

    @Test
    void onlyOneGlobalSlotAndFailureLeavesAScar() throws Exception {
        var well = cycles.current(WELL);
        var temple = cycles.current(TEMPLE);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var tasks = List.<Callable<Boolean>>of(() -> checkpoint(WELL,well.id(),0,81),
                    () -> checkpoint(TEMPLE,temple.id(),0,81));
            for (var job : pool.invokeAll(tasks)) assertTrue(job.get());
        }
        String route = db.sql("SELECT route FROM world_cycles WHERE outbreak_at IS NOT NULL").query(String.class).single();
        long id = cycles.current(route).id();
        db.sql("UPDATE world_cycles SET outbreak_at=now()-interval '21 hours',deadline=now()-interval '1 hour' WHERE id=?")
                .param(id).update();
        assertTrue(checkpoint(route,id,1,49)); // Decay alone cannot clear.
        assertEquals("expired",db.sql("SELECT result FROM world_cycles WHERE id=?").param(id).query(String.class).single());
        assertEquals(40,cycles.current(route).pressure());
        assertEquals("scar",db.sql("SELECT recovery FROM world_cycles WHERE recovery IS NOT NULL").query(String.class).single());
    }

    @Autowired lunadust.server.sanctuary.QuestContracts contracts;
    @Autowired WorldStatusController status;

    private List<UUID> outbreakPapers(String state) {
        contracts.refresh();
        return db.sql("SELECT id FROM quest_board_posts WHERE issue_key LIKE 'outbreak:%' AND status=? ORDER BY published_at")
                .param(state).query(UUID.class).list();
    }

    private void bind(UUID paper, long account, String session) {
        tx.executeWithoutResult(s -> contracts.bind(paper,List.of(account),session,"easy"));
    }

    private void refused(UUID paper, long account) {
        assertThrows(lunadust.server.web.ApiException.class,() -> bind(paper,account,"refused"));
    }

    @Test
    void outbreakAddsAHuntThatAllowsRetriesUntilItPays() {
        db.sql("UPDATE quest_board_posts SET status='closed' WHERE issue_key LIKE 'outbreak:%'").update();
        var cycle = cycles.current(TEMPLE);
        assertTrue(outbreakPapers("open").isEmpty());
        assertTrue(checkpoint(TEMPLE,cycle.id(),0,80));

        var paper = outbreakPapers("open").getFirst();
        assertEquals(1,outbreakPapers("open").size()); // A second read issues nothing.
        assertEquals(TEMPLE,db.sql("SELECT subject_id FROM quest_board_posts WHERE id=?").param(paper).query(String.class).single());
        assertEquals(1,db.sql("SELECT count(*) FROM quest_board_posts WHERE issue_key LIKE 'hunt:%' AND status='open'")
                .query(Integer.class).single()); // The rotating hunt stays.

        bind(paper,a,"lost");
        refused(paper,a); // Still under way.
        contracts.resolve(a,"lost","desperate_retreat",List.of());
        bind(paper,a,"won");
        var hero = new lunadust.runtime.CharacterJourney("knight_1","knight",1,TEMPLE,"easy",List.of(),List.of(),1,TEMPLE,false,0,0,0);
        cycles.pin(TEMPLE,List.of(a),"won",null);
        assertEquals(50,contracts.resolve(a,"won","full_extraction",List.of(hero)));
        refused(paper,a);
        assertEquals(1,db.sql("SELECT count(*) FROM world_inputs WHERE cycle_id=? AND kind='hunt'").param(cycle.id())
                .query(Integer.class).single());

        db.sql("UPDATE world_cycles SET deadline=clock_timestamp() WHERE id=?").param(cycle.id()).update();
        refused(paper,b);
        assertTrue(outbreakPapers("open").isEmpty());
    }

    @Test
    void playersSeeStageDeadlineAndCauseOnlyWhileTheClockRuns() {
        cycles.current(WELL);
        var cycle = cycles.current(TEMPLE);
        cycles.pin(TEMPLE,List.of(a),"ore",null);
        hit(a,"ore",1,8);
        assertTrue(checkpoint(TEMPLE,cycle.id(),cycles.current(TEMPLE).revision(),80));
        assertEquals(Map.of("active",false,"regions",List.of()),status.status()); // The clock is off by default.
        var regions = status.regions();
        assertEquals(List.of(TEMPLE,WELL),regions.stream().map(r -> r.get("route")).toList());
        assertEquals(3,regions.getFirst().get("stage"));
        assertEquals(1,regions.getFirst().get("veins"));
        assertNotNull(regions.getFirst().get("deadline"));
        assertNull(regions.getLast().get("deadline"));
        assertFalse(regions.toString().contains("pressure"));
    }

    @Test
    void aBossWinWithoutAPaperCountsOncePerPartyDuringAnOutbreak() {
        var hero = new lunadust.runtime.CharacterJourney("knight_1","knight",1,WELL,"easy",List.of(),List.of(),1,WELL,false,0,0,0);
        cycles.pin(WELL,List.of(a,b),"early",91L); // Left before the outbreak, so without its paper.
        long id = cycles.current(WELL).id();
        assertEquals(0,contracts.resolve(a,"early","full_extraction",List.of(hero)));
        assertEquals(0,cycles.current(WELL).revision()); // A quiet region needs the paper.
        assertTrue(checkpoint(WELL,id,0,80));
        assertEquals(0,contracts.resolve(a,"early","partial_extraction",List.of(hero)));
        assertEquals(1,cycles.current(WELL).revision());
        for (long account : List.of(a,b)) assertEquals(0,contracts.resolve(account,"early","full_extraction",List.of(hero)));
        assertEquals(1,db.sql("SELECT count(*) FROM world_inputs WHERE cycle_id=? AND kind='hunt'").param(id)
                .query(Integer.class).single());
    }

    @Test
    void bonusFollowsTheKillTimeAndPaysOncePerOutbreak() {
        cycles.pin(WELL,List.of(a,b),"first",92L);
        cycles.pin(WELL,List.of(a),"second",null);
        long id = cycles.current(WELL).id();
        var now = java.time.Instant.now();
        assertEquals(0,cycles.bonus(a,"first",now)); // No outbreak.
        db.sql("UPDATE world_cycles SET stage=3,outbreak_at=?,deadline=?,outbreak_scale=1 WHERE id=?")
                .params(now.minusSeconds(3600).atOffset(java.time.ZoneOffset.UTC),
                        now.plusSeconds(3600).atOffset(java.time.ZoneOffset.UTC),id).update();
        assertEquals(0,cycles.bonus(a,"first",null));
        assertEquals(0,cycles.bonus(a,"first",now.minusSeconds(3601))); // Killed before it, turned in during it.
        assertEquals(0,cycles.bonus(a,"first",now.plusSeconds(3600)));
        assertEquals(25,cycles.bonus(a,"first",now));
        assertEquals(0,cycles.bonus(a,"second",now));
        db.sql("UPDATE world_cycles SET result='cleared',closed_at=? WHERE id=?")
                .params(now.plusSeconds(60).atOffset(java.time.ZoneOffset.UTC),id).update();
        assertEquals(0,cycles.bonus(b,"first",now.plusSeconds(61))); // Already over.
        assertEquals(25,cycles.bonus(b,"first",now)); // A slow walk out keeps it.
    }

    @Test
    void effectsAreSwitchedPerRoute() throws Exception {
        var onlyTemple = new WorldCycles(db,java.util.Set.of(TEMPLE,"canto1:tidewarden"));
        cycles.pin(WELL,List.of(a),"well",null);
        cycles.pin(TEMPLE,List.of(b),"temple",null);
        assertTrue(checkpoint(TEMPLE,cycles.current(TEMPLE).id(),0,80));
        assertTrue(onlyTemple.stirs(b,"temple"));
        assertFalse(onlyTemple.stirs(a,"well"));
        assertFalse(new WorldCycles(db,java.util.Set.of(WELL)).stirs(b,"temple"));
    }

    @Test
    void stoppedEventsReturnOneRegionToItsBaseRulesAndKeepWhatItOwes() throws Exception {
        var both = new WorldCycles(db,java.util.Set.of(WELL,TEMPLE));
        cycles.pin(WELL,List.of(a),"well",null);
        cycles.pin(TEMPLE,List.of(b),"temple",null);
        assertTrue(checkpoint(WELL,cycles.current(WELL).id(),0,80));
        assertTrue(both.stirs(a,"well"));
        try {
            db.sql("INSERT INTO world_event_stops(route) VALUES (?)").param(WELL).update();
            assertFalse(both.stirs(a,"well"));
            assertFalse(both.reacts(WELL));
            assertTrue(both.reacts(TEMPLE));
            assertEquals(WELL,cycles.outbreak().orElseThrow().route()); // The hunt paper stays open.
            var now = db.sql("SELECT clock_timestamp()").query(java.time.OffsetDateTime.class).single().toInstant();
            assertEquals(25,cycles.bonus(a,"well",now));
        } finally {
            db.sql("DELETE FROM world_event_stops").update();
        }
        assertTrue(both.stirs(a,"well"));
    }

    @Autowired com.zaxxer.hikari.HikariDataSource pool;

    @Test
    void regionsDuringAnOutbreakNeedOneConnection() throws Exception {
        assertTrue(checkpoint(TEMPLE,cycles.current(TEMPLE).id(),0,80));
        try (var one = new com.zaxxer.hikari.HikariDataSource()) {
            one.setJdbcUrl(pool.getJdbcUrl());
            one.setUsername(pool.getUsername());
            one.setPassword(pool.getPassword());
            one.setMaximumPoolSize(1);
            one.setConnectionTimeout(1000);
            var single = JdbcClient.create(one);
            var regions = new WorldStatusController(single,"-",new WorldCycles(single,java.util.Set.of(TEMPLE))).regions();
            assertEquals(true,regions.getFirst().get("effects"));
        }
    }

    @Test
    void partyMembersInARunReadTheSameRegionStateInOrder() {
        cycles.pin(WELL,List.of(a,b),"together",77L);
        cycles.current(TEMPLE);
        long id = cycles.current(WELL).id();
        assertEquals(status.during(a),status.during(b));
        assertTrue(checkpoint(WELL,id,0,60));
        var seen = status.during(a);
        assertEquals(seen,status.during(b));
        assertEquals(2,seen.getFirst().get("stage"));
        assertEquals(1L,seen.getFirst().get("revision"));
        assertEquals(id,seen.getFirst().get("cycle"));
        long c = player();
        assertTrue(status.during(c).isEmpty()); // Not on a run.
        cycles.pin(TEMPLE,List.of(c),"elsewhere",null);
        assertEquals(TEMPLE,status.during(c).getFirst().get("route"));
        assertEquals(false,status.during(c).getFirst().get("effects"));
        assertFalse(cycles.stirs(c,"elsewhere")); // No route is listed.
        assertThrows(IllegalArgumentException.class,() -> new WorldCycles(db,java.util.Set.of("canto1:unknown")));
    }

    private static final java.time.OffsetDateTime NOON = java.time.OffsetDateTime.parse("2026-12-19T12:00:00+07:00");

    private void history(int players, int trips) {
        var well = cycles.current(WELL);
        for (int i=0;i<players;i++) {
            long account = player();
            db.sql("""
                    INSERT INTO world_departures(account_id,expedition_id,run_key,route,cycle_id,urgent,stage,revision,departed_at)
                    SELECT ?, ('run-'||d||'-'||n), ('solo-'||?::text||'-'||d||'-'||n), ?, ?, false,0,0,
                           ?::timestamptz - d*interval '1 day' + n*interval '1 hour'
                    FROM generate_series(1,7) d CROSS JOIN generate_series(1,?) n
                    """).params(account,account,WELL,well.id(),NOON,trips).update();
        }
    }

    @Test
    void loadCountsEveryDepartureButOpeningUsesDailyDistinctAccounts() {
        history(10,3);
        var a = director.activity(WELL,NOON,java.time.ZoneId.of("Asia/Ho_Chi_Minh"),1.5);
        assertEquals(10,a.population());
        assertEquals(10,a.visitors());
        assertEquals(30,a.departures());
        assertFalse(a.present());
        db.sql("UPDATE world_cycles SET pressure=81").update();
        assertEquals(1,director.advance(NOON));
        assertFalse(cycles.current(WELL).outbreak());
        cycles.pin(WELL,List.of(this.a),"arrival",null);
        db.sql("UPDATE world_departures SET departed_at=? WHERE expedition_id='arrival'").param(NOON.plusMinutes(4)).update();
        assertEquals(1,director.advance(NOON.plusMinutes(30)));
        assertTrue(cycles.current(WELL).outbreak());
        assertEquals(7.5,db.sql("SELECT outbreak_scale FROM world_cycles WHERE route=?").param(WELL).query(Double.class).single());
        assertEquals(0,director.advance(NOON.plusMinutes(30)));
    }

    @Test
    void emptyWorldStaysAwakeWithoutStartingEmergency() {
        cycles.current(WELL);
        db.sql("UPDATE world_cycles SET pressure=95").update();
        director.advance(NOON);
        assertEquals(2,cycles.current(WELL).stage());
        assertFalse(cycles.current(WELL).outbreak());
    }

    @Test
    void oldestReadyWinsEvenIfCalledLastAndNightWaits() {
        history(30,1);
        for (String route : WorldCycles.ROUTES) cycles.current(route);
        db.sql("UPDATE world_cycles SET pressure=85,ready_since=?").param(NOON.minusHours(4)).update();
        String last = WorldCycles.ROUTES.stream().sorted().toList().getLast();
        db.sql("UPDATE world_cycles SET ready_since=? WHERE route=?").params(NOON.minusHours(6),last).update();
        director.advance(NOON.minusHours(3));
        assertEquals(0,db.sql("SELECT count(*) FROM world_cycles WHERE outbreak_at IS NOT NULL").query(Integer.class).single());
        assertEquals(2,director.advance(NOON.minusHours(2)));
        assertTrue(cycles.current(last).outbreak());
        assertEquals(1,db.sql("SELECT count(*) FROM world_cycles WHERE outbreak_at IS NOT NULL").query(Integer.class).single());
    }

    @Test
    void aStoppedRegionIsPassedOverForTheNextOneInLine() {
        history(30,1);
        for (String route : WorldCycles.ROUTES) cycles.current(route);
        db.sql("UPDATE world_cycles SET pressure=85,ready_since=?").param(NOON.minusHours(4)).update();
        db.sql("UPDATE world_cycles SET ready_since=? WHERE route=?").params(NOON.minusHours(6),WELL).update();
        db.sql("INSERT INTO world_event_stops(route) VALUES (?)").param(WELL).update();
        try {
            director.advance(NOON.minusHours(2));
            assertFalse(cycles.current(WELL).outbreak());
            assertEquals(1,db.sql("SELECT count(*) FROM world_cycles WHERE outbreak_at IS NOT NULL").query(Integer.class).single());
        } finally {
            db.sql("DELETE FROM world_event_stops").update();
        }
    }

    @Test
    void lateTickStopsAtDeadlineDespitePriorHunt() {
        long id = cycles.current(WELL).id();
        var deadline=NOON.minusMinutes(25);
        db.sql("""
                UPDATE world_cycles SET pressure=55.3, stage=3, outbreak_at=?,deadline=?,outbreak_scale=1 WHERE id=?
                """).params(deadline.minusHours(12),deadline,id).update();
        db.sql("""
                INSERT INTO world_inputs(cycle_id,revision,run_key,kind,source,urgent,recorded_at)
                VALUES (?,1,'prior','hunt','contract',true,?)
                """).params(id,deadline.minusHours(3)).update();
        db.sql("UPDATE world_cycles SET revision=1,processed=1 WHERE id=?").param(id).update();
        director.advance(NOON);
        // Only five minutes remain. A whole half-hour of decay would incorrectly drop below 55.
        assertEquals("expired",db.sql("SELECT result FROM world_cycles WHERE id=?").param(id).query(String.class).single());
        assertEquals(55.175,db.sql("SELECT pressure FROM world_cycles WHERE id=?").param(id).query(Double.class).single(),0.0001);
        assertEquals(deadline.toInstant(),db.sql("SELECT closed_at FROM world_cycles WHERE id=?")
                .param(id).query(java.time.OffsetDateTime.class).single().toInstant());
    }

    @Test
    void paidHuntInsideWindowCountsEvenIfAlreadyUnderway() {
        cycles.pin(WELL,List.of(a),"early-hunt",null);
        long id=cycles.current(WELL).id();
        var cut=db.sql("SELECT clock_timestamp()").query(java.time.OffsetDateTime.class).single();
        db.sql("UPDATE world_departures SET departed_at=? WHERE cycle_id=?").params(cut.minusHours(5),id).update();
        db.sql("UPDATE world_cycles SET pressure=64, stage=3, outbreak_at=?,deadline=?,outbreak_scale=1 WHERE id=?")
                .params(cut.minusHours(4),cut.plusHours(8),id).update();
        contract(a,"early-hunt","hunt");
        cycles.paidContract(a,"early-hunt");
        var at=db.sql("SELECT recorded_at FROM world_inputs WHERE cycle_id=?").param(id).query(java.time.OffsetDateTime.class).single();
        db.sql("INSERT INTO world_director_clock(through_at) VALUES (?)").param(at.minusMinutes(10)).update();
        director.advance(at.plusMinutes(20));
        assertEquals("cleared",db.sql("SELECT result FROM world_cycles WHERE id=?").param(id).query(String.class).single());
        assertEquals(false,db.sql("SELECT urgent FROM world_departures WHERE cycle_id=?").param(id).query(Boolean.class).single());
    }
}
