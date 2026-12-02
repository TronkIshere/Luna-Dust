package lunadust.server.trade;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.chain.*;
import lunadust.server.chain.solana.SolanaChainAdapter;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
        "luna.chain.enabled=true","luna.chain.adapter=solana","luna.chain.initial-delay-ms=3600000","luna.chain.reconcile-ms=3600000"})
@Import(TestDatabase.class)
class WeaponBridgeTest {
    @Value("${local.server.port}") int port;
    @Autowired WeaponBridge bridge;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcClient db;
    @Autowired ItemLocks items;
    @Autowired Expeditions expeditions;
    @Autowired ChainOutboxWorker worker;
    @Autowired ChainReconciler reconciler;
    @MockitoBean SolanaChainAdapter chain;

    @Test void withdrawalAndDepositSurviveCrashesAndTheNewHolderCanEmbark() {
        var api = new ApiClient(port);
        var ownerLogin = api.signUp(UUID.randomUUID()+"@example.test");
        var buyerLogin = api.signUp(UUID.randomUUID()+"@example.test");
        long owner = Long.parseLong(ApiClient.read(ownerLogin,"$.accountId"));
        long buyer = Long.parseLong(ApiClient.read(buyerLogin,"$.accountId"));
        String auth = "Bearer " + (String) ApiClient.read(buyerLogin,"$.accessToken");
        db.sql("INSERT INTO wallet_links(account_id,address) VALUES (?,?),(?,?)").params(owner,"seller",buyer,"buyer").update();
        var initial = expeditions.detachedCompany(owner,0).tradeCompany(owner).inventory();
        String sword = initial.gear().entrySet().stream().filter(e -> "knight_sword".equals(e.getValue().template())).findFirst().orElseThrow().getKey();
        String key = UUID.randomUUID().toString();
        resolved();
        when(chain.assetAddress(anyString())).thenReturn("test-asset");
        assertThrows(IllegalStateException.class,() -> tx.executeWithoutResult(status -> {
            bridge.withdraw(owner,key,sword);
            throw new IllegalStateException("rollback after mint queued");
        }));
        assertNull(expeditions.detachedCompany(owner,0).tradeCompany(owner).inventory().gear().get(sword).lockedBy());
        var w = bridge.withdraw(owner,key,sword);
        assertEquals(w,bridge.withdraw(owner,key,sword));
        UUID id=(UUID)w.get("withdrawal");
        assertThrows(ApiException.class,() -> items.equip(owner,sword,"knight_1"));
        var signed = new SolanaChainAdapter.Signed("test-mint","same-signed-transaction",77);
        when(chain.prepare(any())).thenThrow(new IllegalStateException("interrupted before signing")).thenReturn(signed);
        when(chain.broadcast(signed)).thenThrow(new BlockchainPort.AmbiguousSubmit("test-mint","lost acknowledgement",null))
                .thenReturn(new BlockchainPort.Attempt("test-mint",BlockchainPort.Status.SUBMITTED));
        when(chain.status(signed)).thenReturn(BlockchainPort.Status.SUBMITTED, BlockchainPort.Status.FINALIZED);
        when(chain.treasury()).thenReturn("treasury");
        when(chain.assetOwner("test-asset")).thenReturn(null);
        worker.tick();
        db.sql("UPDATE chain_outbox SET updated_at=now()-interval '2 minutes' WHERE intent_key=?").param("weapon:" + id).update();
        worker.tick();
        worker.tick();
        var report=reconciler.reconcile();
        assertTrue(report.get("mismatches").toString().contains("asset_owner_mismatch"));
        verify(chain,times(2)).broadcast(signed);
        assertEquals("bridge_reconciliation",assertThrows(ApiException.class,() -> bridge.list(owner,id,100)).code());
        assertEquals("bridge_reconciliation",assertThrows(ApiException.class,
                () -> bridge.withdraw(owner,UUID.randomUUID().toString(),sword)).code());

        // A wallet-to-wallet transfer while withdrawn is not a mismatch: the chain names the holder.
        when(chain.assetOwner("test-asset")).thenReturn("second-wallet");
        assertEquals(List.of(),reconciler.reconcile().get("mismatches"));
        assertEquals("second-wallet",bridge.weapon(id,false).owner());
        when(chain.assetOwner("test-asset")).thenReturn("seller");
        assertEquals(List.of(),reconciler.reconcile().get("mismatches"));
        var listing = bridge.list(owner,id,100);
        assertEquals(listing,bridge.list(owner,id,100));
        assertEquals(100L,bridge.listings().getFirst().get("price"));
        String sold = "4".repeat(87);
        var order = new WeaponChain.Sale(listing.id().toString(),"test-asset","seller","buyer","seller",100);
        var salePlan = List.of(new WeaponChain.Instruction("market",List.of(),"signed-by-both"));
        when(chain.saleInstructions(order)).thenReturn(salePlan);
        assertEquals(salePlan,bridge.prepareBuy(buyer,listing.id()));
        assertThrows(ApiException.class,() -> bridge.confirmBuy(buyer,listing.id(),sold));
        when(chain.finalized(sold,salePlan)).thenReturn(true);
        when(chain.assetOwner("test-asset")).thenReturn("buyer");
        assertEquals(bridge.confirmBuy(buyer,listing.id(),sold),bridge.confirmBuy(buyer,listing.id(),sold));
        assertTrue(bridge.listings().isEmpty());
        assertEquals("buyer",bridge.weapon(id,false).owner());

        String burn = "5".repeat(87);
        var burnPlan = List.of(new WeaponChain.Instruction("token",List.of(),"burn-one"));
        when(chain.conversionInstructions("buyer",1)).thenReturn(burnPlan);
        assertThrows(ApiException.class,() -> bridge.convert(buyer,1,burn));
        when(chain.finalized(burn,burnPlan)).thenReturn(true);
        assertEquals(100000L,bridge.convert(buyer,1,burn).get("lamports"));
        bridge.convert(buyer,1,burn);
        assertEquals(1L,db.sql("SELECT count(*) FROM chain_outbox WHERE intent_key=?").param("convert:" + burn).query(Long.class).single());

        String signature="3".repeat(88);
        when(chain.depositAddress("test-asset","buyer")).thenReturn("vault");
        var instructions=List.of(new WeaponChain.Instruction("core",List.of(),"transfer"));
        when(chain.depositInstructions("test-asset","buyer")).thenReturn(instructions);
        assertThrows(ApiException.class,() -> bridge.deposit(buyer,id,signature));
        when(chain.finalized(signature,instructions)).thenReturn(true);
        when(chain.assetOwner("test-asset")).thenReturn("vault");
        resolved();
        assertThrows(IllegalStateException.class,() -> tx.executeWithoutResult(status -> {
            bridge.deposit(buyer,id,signature);
            throw new IllegalStateException("rollback after deposit");
        }));
        assertFalse(expeditions.detachedCompany(buyer,0).tradeCompany(buyer).inventory().gear().containsKey(sword));
        assertEquals(bridge.deposit(buyer,id,signature),bridge.deposit(buyer,id,signature));
        assertFalse(expeditions.detachedCompany(owner,0).tradeCompany(owner).inventory().gear().containsKey(sword));
        var arrived = expeditions.detachedCompany(buyer,0).tradeCompany(buyer).inventory().gear().get(sword);
        assertEquals(initial.gear().get(sword).template(),arrived.template());
        assertEquals(initial.gear().get(sword).wear(),arrived.wear());
        assertNull(arrived.lockedBy());
        // Deposited: only the custody address may hold the asset, and drift freezes the bridge.
        when(chain.assetOwner("test-asset")).thenReturn("thief");
        assertTrue(reconciler.reconcile().get("mismatches").toString().contains("asset_owner_mismatch"));
        assertEquals("bridge_reconciliation",assertThrows(ApiException.class,
                () -> bridge.withdraw(buyer,UUID.randomUUID().toString(),sword)).code());
        when(chain.assetOwner("test-asset")).thenReturn("vault");
        resolved();
        items.equip(buyer,sword,"knight_1");
        expeditions.evict(buyer);
        var command=Map.of("type","command_request","request_id","start","session_id","bridge-run","versions",
                Map.of("contract","v2","rules","p3","content","p3"),"expected_revision",0,"idempotency_key","start",
                "command",Map.of("type","start_run","scenario_id","expedition","party_ids",List.of("knight_1"),"supplies",List.of()));
        var start=api.call("POST","/expeditions/bridge-run/commands",lunadust.content.ContentJson.write(Map.of("seq",1,"command",command)),
                "Authorization",auth,"Idempotency-Key",key);
        assertEquals("command_result",(String)ApiClient.read(start,"$.type"));
        var retreat=new java.util.HashMap<String,Object>(command);
        retreat.put("request_id","retreat"); retreat.put("expected_revision",1); retreat.put("idempotency_key","retreat");
        retreat.put("command",Map.of("type","desperate_retreat"));
        var end=api.call("POST","/expeditions/bridge-run/commands",lunadust.content.ContentJson.write(Map.of("seq",2,"command",retreat)),
                "Authorization",auth,"Idempotency-Key",UUID.randomUUID().toString());
        List<String> equipment=ApiClient.read(end,"$.view.settlement.equipped_gear[*].id");
        assertTrue(equipment.contains(sword),end.body());
    }

    private void resolved() {
        db.sql("INSERT INTO chain_reconciliations (mismatches, report) VALUES (0, '{}'::jsonb)").update();
    }
}
