package lunadust.server.chain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.chain.AssetChain.Event;
import lunadust.server.chain.solana.SolanaChainAdapter;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.trade.ItemLocks;
import lunadust.server.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

/** P14 MIG-01: dry-run ledger, ordered cutover with abort conditions, receipts for legacy imports, reconciliation. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "luna.chain.enabled=true", "luna.chain.adapter=solana", "luna.chain.legacy-writes=false",
        "luna.chain.initial-delay-ms=3600000", "luna.chain.reconcile-ms=3600000"})
@Import(TestDatabase.class)
class LegacyMigrationTest {
    @Value("${local.server.port}") int port;
    @Autowired LegacyMigration migration;
    @Autowired AssetCustody custody;
    @Autowired JdbcClient db;
    @Autowired TransactionTemplate tx;
    @Autowired ItemLocks items;
    @Autowired Expeditions expeditions;
    @Autowired ChainOutbox outbox;
    @MockitoBean SolanaChainAdapter chain;

    private long account(String wallet) {
        var login = new ApiClient(port).signUp(UUID.randomUUID() + "@example.test");
        long id = Long.parseLong(ApiClient.read(login, "$.accountId"));
        if (wallet != null) db.sql("INSERT INTO wallet_links(account_id,address) VALUES (?,?)").params(id, wallet).update();
        return id;
    }

    private String sword(long account) {
        return expeditions.detachedCompany(account, 0).tradeCompany(account).inventory().gear().entrySet().stream()
                .filter(e -> "knight_sword".equals(e.getValue().template())).findFirst().orElseThrow().getKey();
    }

    /** A P9 withdrawal as the legacy bridge left it: row, finalized mint, game lock held by the withdrawal. */
    private UUID withdrawal(long account, String item, String asset, String holder, Long depositedTo, boolean lock) {
        var id = UUID.randomUUID();
        db.sql("INSERT INTO weapon_withdrawals (id,account_id,request_key,item_id,asset,issuer,expected_owner,deposited_to) VALUES (?,?,?,?,?,?,?,?)")
                .params(id, account, id.toString(), item, asset, "issuer", holder, depositedTo).update();
        db.sql("INSERT INTO chain_outbox (intent_key,kind,payload,status) VALUES (?, 'weapon_mint', '{}'::jsonb, 'finalized')").param("weapon:" + id).update();
        if (lock) items.lock(account, item, id.toString());
        return id;
    }

    private Map<?, ?> row(Map<String, Object> report, String asset) {
        return ((List<?>) report.get("rows")).stream().map(r -> (Map<?, ?>) r).filter(r -> asset.equals(r.get("asset"))).findFirst().orElseThrow();
    }

    @Test
    void dryRunCutoverReceiptsAndReconciliation() {
        when(chain.assetsEnabled()).thenReturn(true);
        when(chain.treasury()).thenReturn("treasury");
        when(chain.balance("treasury")).thenReturn(5_000L);
        when(chain.custody()).thenReturn("custody");

        // A: re-withdrawn like the RC2 Knight Sword: one parked legacy-custody address and one at a linked wallet.
        long a = account("wallet-a");
        String swordA = sword(a);
        db.sql("INSERT INTO weapon_withdrawals (id,account_id,request_key,item_id,asset,issuer,expected_owner,deposited_to) VALUES (?,?,?,?,?,?,?,?)")
                .params(UUID.randomUUID(), a, "old", swordA, "legacy-a1", "issuer", "memo-pda-a1", a).update();
        when(chain.assetOwner("legacy-a1")).thenReturn("memo-pda-a1");
        withdrawal(a, swordA, "legacy-a2", "wallet-a", null, true);
        when(chain.assetOwner("legacy-a2")).thenReturn("wallet-a");
        // B: gifted to a wallet no account has linked. C: listed in the legacy market. D: missing on chain.
        long b = account("wallet-b");
        String swordB = sword(b);
        withdrawal(b, swordB, "legacy-b", "outsider", null, true);
        when(chain.assetOwner("legacy-b")).thenReturn("outsider");
        long c = account("wallet-c");
        String swordC = sword(c);
        UUID wc = withdrawal(c, swordC, "legacy-c", "wallet-c", null, true);
        db.sql("INSERT INTO weapon_listings (id,withdrawal,seller,price) VALUES (?,?,?,?)").params(UUID.randomUUID(), wc, "wallet-c", 700).update();
        when(chain.assetOwner("legacy-c")).thenReturn("wallet-c");
        long d = account("wallet-d");
        String swordD = sword(d);
        withdrawal(d, swordD, "legacy-d", "wallet-d", null, true);
        when(chain.assetOwner("legacy-d")).thenReturn(null);
        // E: a withdrawal whose game item is still playable would be a second copy.
        long e = account("wallet-e");
        String swordE = sword(e);
        UUID we = withdrawal(e, swordE, "legacy-e", "wallet-e", null, false);
        when(chain.assetOwner("legacy-e")).thenReturn("wallet-e");

        var dry = migration.ledger();
        assertEquals(6, dry.get("addresses"));
        assertEquals(5L, dry.get("items"));
        assertEquals("historical", row(dry, "legacy-a1").get("disposition"));
        assertEquals("import canonical", row(dry, "legacy-a2").get("disposition"));
        assertEquals("holder action required", row(dry, "legacy-b").get("disposition"));
        assertEquals("close/settle in legacy", row(dry, "legacy-c").get("disposition"));
        assertEquals(700L, row(dry, "legacy-c").get("ld_obligation"));
        assertEquals("quarantine", row(dry, "legacy-d").get("disposition"));
        assertTrue(((String) row(dry, "legacy-e").get("reason")).startsWith("additional playable copy"));
        assertEquals(2, dry.get("blocking"));
        assertEquals(dry.get("rows"), migration.ledger().get("rows"), "the dry run is reproducible");

        // Cutover refuses while legacy writes are open, and aborts on an unmatched holder or an extra copy.
        var open = new LegacyMigration(db, tx, expeditions, outbox, chain, chain, chain, true);
        assertEquals("legacy_writes_open", assertThrows(ApiException.class, open::cutover).code());
        assertEquals("migration_aborted", assertThrows(ApiException.class, migration::cutover).code());
        assertEquals(0L, db.sql("SELECT count(*) FROM chain_assets").query(Long.class).single(), "an aborted cutover changes nothing");

        // Resolved: D's asset reappears at the holder; E's item is locked again by its withdrawal.
        when(chain.assetOwner("legacy-d")).thenReturn("wallet-d");
        items.lock(e, swordE, we.toString());
        var cut = migration.cutover();
        assertEquals(5, cut.get("imports_queued"));
        assertTrue(db.sql("SELECT cancelled FROM weapon_listings WHERE withdrawal=?").param(wc).query(Boolean.class).single());
        assertEquals(5L, db.sql("SELECT count(*) FROM chain_outbox WHERE kind='asset_register_legacy'").query(Long.class).single());
        assertNull(db.sql("SELECT item_id FROM chain_assets WHERE asset='legacy-a1'").query(String.class).optional().orElse(null),
                "a parked legacy address is never imported as playable");

        // Before receipts the reconciliation is not complete; LegacyRegistered receipts apply the imports.
        assertEquals("aborted", migration.reconcile().get("outcome"));
        var ops = db.sql("SELECT o.id,o.item_id,c.asset,c.item_key FROM asset_operations o JOIN chain_assets c USING (item_id) WHERE o.kind='import'")
                .query().listOfRows();
        var events = ops.stream().map(r -> new Event("mig", 0, 5, "LegacyRegistered", Map.of("op_id", AssetCustody.opHex((UUID) r.get("id")),
                "item_key", (String) r.get("item_key"), "asset", (String) r.get("asset"), "owner", "holder"))).toList();
        db.sql("DELETE FROM chain_cursors").update();
        when(chain.programSignatures(null)).thenReturn(List.of("mig"));
        when(chain.programEvents("mig")).thenReturn(events.stream().map(ev -> new Event(ev.signature(), events.indexOf(ev), 5, ev.name(), ev.fields())).toList());
        custody.index();
        var after = migration.reconcile();
        assertEquals("ok", after.get("outcome"), after.toString());
        assertEquals(after.get("addresses_before"), after.get("addresses_after"));

        // An imported legacy asset returns through the new flow with its own address, not a new canonical PDA.
        when(chain.assetOwner("legacy-a2")).thenReturn("wallet-a");
        var plan = List.of(new WeaponChain.Instruction("luna_assets", List.of(), "return"));
        when(chain.returnInstructions(anyString(), eq(AssetCustody.itemKey(swordA)), eq("legacy-a2"), eq("wallet-a"), anyString())).thenReturn(plan);
        var back = custody.prepareReturn(a, "return-a", swordA);
        assertEquals(plan, back.get("instructions"));
        verify(chain, never()).canonicalAsset(AssetCustody.itemKey(swordA));

        // GATE-01 finding: once that return applies, the item is unlocked in the game. The legacy ledger must keep it
        // as imported (governed by the new program), not flag an additional playable copy that blocks the migration.
        UUID returnOp = (UUID) back.get("operation");
        db.sql("DELETE FROM chain_cursors").update();
        when(chain.programSignatures(null)).thenReturn(List.of("back"));
        when(chain.programEvents("back")).thenReturn(List.of(new Event("back", 0, 6, "ItemReturned", Map.of("op_id", AssetCustody.opHex(returnOp),
                "item_key", AssetCustody.itemKey(swordA), "asset", "legacy-a2", "dest_commitment", AssetCustody.destCommitment(a, returnOp)))));
        custody.index();
        assertEquals("applied", custody.status(returnOp).get("state"));
        var later = migration.ledger();
        assertEquals("already imported", row(later, "legacy-a2").get("reason"), row(later, "legacy-a2").toString());
        assertEquals(0L, ((Number) later.get("blocking")).longValue());

        // Legacy writes are frozen for players.
        String auth = "Bearer " + ApiClient.read(new ApiClient(port).signUp(UUID.randomUUID() + "@example.test"), "$.accessToken");
        var refused = new ApiClient(port).post("/bridge/v1/weapons", "{\"item\":\"x\"}", "Authorization", auth, "Idempotency-Key", "k");
        assertTrue(refused.body().contains("bridge_migrating"), refused.body());
    }
}
