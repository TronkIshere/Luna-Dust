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

/** P14 ADAPTER-01: receipts apply once, from a durable cursor, only when they match the operation exactly. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "luna.chain.enabled=true", "luna.chain.adapter=solana", "luna.chain.initial-delay-ms=3600000", "luna.chain.reconcile-ms=3600000"})
@Import(TestDatabase.class)
class AssetCustodyTest {
    @Value("${local.server.port}") int port;
    @Autowired AssetCustody custody;
    @Autowired JdbcClient db;
    @Autowired ItemLocks items;
    @Autowired Expeditions expeditions;
    @MockitoBean SolanaChainAdapter chain;

    private long signUp(String wallet) {
        long id = Long.parseLong(ApiClient.read(new ApiClient(port).signUp(UUID.randomUUID() + "@example.test"), "$.accountId"));
        db.sql("INSERT INTO wallet_links(account_id,address) VALUES (?,?)").params(id, wallet).update();
        return id;
    }

    private Event event(String signature, String name, Map<String, String> fields) {
        return new Event(signature, 0, 10, name, fields);
    }

    private String state(UUID op) { return (String) custody.status(op).get("state"); }

    private lunadust.runtime.TradeInventory.Item item(long account, String id) {
        return expeditions.detachedCompany(account, 0).tradeCompany(account).inventory().gear().get(id);
    }

    @Test
    void exportGiftAndReturnApplyOnceFromFinalizedMatchingReceipts() {
        String ownerWallet = new org.p2p.solanaj.core.Account().getPublicKeyBase58(), friendWallet = new org.p2p.solanaj.core.Account().getPublicKeyBase58();
        long owner = signUp(ownerWallet), friend = signUp(friendWallet);
        String sword = expeditions.detachedCompany(owner, 0).tradeCompany(owner).inventory().gear().entrySet().stream()
                .filter(e -> "knight_sword".equals(e.getValue().template())).findFirst().orElseThrow().getKey();
        String key = AssetCustody.itemKey(sword), asset = "asset-" + key.substring(0, 12);
        db.sql("DELETE FROM chain_cursors").update();
        when(chain.assetsEnabled()).thenReturn(true);
        when(chain.canonicalAsset(key)).thenReturn(asset);
        when(chain.custody()).thenReturn("custody");

        // Export: persisted and queued before any receipt; the item is locked in game, the request is idempotent.
        var exported = custody.export(owner, "export-1", sword);
        UUID exportOp = (UUID) exported.get("operation");
        assertEquals(exported, custody.export(owner, "export-1", sword));
        assertEquals("submitted", exported.get("state"));
        assertEquals("asset_export", db.sql("SELECT kind FROM chain_outbox WHERE intent_key=?").param("asset:" + exportOp).query(String.class).single());
        assertNotNull(item(owner, sword).lockedBy());
        assertThrows(ApiException.class, () -> items.equip(owner, sword, "knight_1"));

        // An expired transaction is reported as incomplete; retrying the same request resends the same operation.
        db.sql("UPDATE chain_outbox SET status='expired' WHERE intent_key=?").param("asset:" + exportOp).update();
        assertEquals("incomplete", state(exportOp));
        assertEquals(exportOp, custody.export(owner, "export-1", sword).get("operation"));
        assertEquals("submitted", state(exportOp));
        when(chain.network()).thenReturn(Map.of("state", "degraded"));
        assertEquals("degraded", custody.status(exportOp).get("network"));

        // Not yet finalized: the cursor does not move and nothing changes.
        when(chain.programSignatures(null)).thenReturn(List.of("s1"));
        when(chain.programEvents("s1")).thenReturn(null);
        custody.index();
        assertEquals(0L, db.sql("SELECT count(*) FROM chain_cursors").query(Long.class).single());
        assertEquals("submitted", state(exportOp));

        // Finalized receipt matching program, asset, owner and operation: applied.
        var minted = Map.of("op_id", AssetCustody.opHex(exportOp), "item_key", key, "asset", asset, "owner", ownerWallet);
        when(chain.programEvents("s1")).thenReturn(List.of(event("s1", "ItemExported", minted)));
        custody.index();
        assertEquals("applied", state(exportOp));
        assertEquals("s1", custody.status(exportOp).get("signature"));

        // Duplicate notification (the same signature again) and a duplicate event in a later transaction: no second effect.
        when(chain.programSignatures("s1")).thenReturn(List.of("s1", "s2"));
        when(chain.programEvents("s2")).thenReturn(List.of(event("s2", "ItemExported", minted)));
        custody.index();
        assertEquals(1L, db.sql("SELECT count(*) FROM chain_receipts WHERE signature='s1'").query(Long.class).single());
        assertEquals("recorded", db.sql("SELECT outcome FROM chain_receipts WHERE signature='s2'").query(String.class).single());
        assertEquals("applied", state(exportOp));

        // Restart: a new index pass resumes after the durable cursor and replays nothing.
        when(chain.programSignatures("s2")).thenReturn(List.of());
        custody.index();
        verify(chain, atLeastOnce()).programSignatures("s2");
        verify(chain, times(1)).programEvents("s2");

        // Gift: the friend now holds the asset and returns it to their own account.
        when(chain.assetOwner(asset)).thenReturn(friendWallet);
        assertEquals("wallet_not_holder", assertThrows(ApiException.class, () -> custody.prepareReturn(owner, "return-x", sword)).code());
        var plan = List.of(new WeaponChain.Instruction("luna_assets", List.of(), "return"));
        when(chain.returnInstructions(anyString(), eq(key), eq(asset), eq(friendWallet), anyString())).thenReturn(plan);
        when(chain.unsignedTransaction(anyString(), anyList())).thenReturn("dW5zaWduZWQ=");
        // UX-01: the holder's item list, the wallet gift quote and the unsigned transactions the wallet signs.
        assertTrue(custody.items(friend).isEmpty(), "a gift has no event: unseen until the holder refresh");
        custody.refreshHolders();
        var listed = custody.items(friend);
        assertEquals(1, listed.size());
        assertEquals(true, listed.getFirst().get("held_by_you"));
        assertEquals(1, ((List<?>) listed.getFirst().get("history")).size(), "the export by the first owner is visible as A evidence");
        when(chain.giftInstructions(eq(asset), eq(false), eq(friendWallet), eq(ownerWallet))).thenReturn(plan);
        var gift = custody.gift(friend, sword, ownerWallet);
        assertEquals(true, gift.get("recipient_linked"));
        assertEquals("dW5zaWduZWQ=", gift.get("transaction"));
        assertEquals(Map.of("payer", "wallet", "lamports", 5_000L), gift.get("fee"));
        assertEquals("gift_to_self", assertThrows(ApiException.class, () -> custody.gift(friend, sword, friendWallet)).code());
        assertEquals("invalid_recipient", assertThrows(ApiException.class, () -> custody.gift(friend, sword, "not an address")).code());
        assertEquals("wallet_not_holder", assertThrows(ApiException.class, () -> custody.gift(owner, sword, friendWallet)).code());
        var returning = custody.prepareReturn(friend, "return-1", sword);
        assertEquals("dW5zaWduZWQ=", returning.get("transaction"));
        UUID returnOp = (UUID) returning.get("operation");
        assertEquals(plan, returning.get("instructions"));
        assertEquals(returning, custody.prepareReturn(friend, "return-1", sword));
        assertEquals("unknown_operation", assertThrows(ApiException.class, () -> custody.status(owner, returnOp)).code());

        // A return receipt for another destination is quarantined, never applied to this item.
        when(chain.programSignatures("s2")).thenReturn(List.of("s3", "s4"));
        when(chain.programEvents("s3")).thenReturn(List.of(event("s3", "ItemReturned", Map.of("op_id", AssetCustody.opHex(UUID.randomUUID()),
                "item_key", "ff".repeat(32), "asset", "elsewhere", "holder", friendWallet, "dest_commitment", "00".repeat(32)))));
        var returned = Map.of("op_id", AssetCustody.opHex(returnOp), "item_key", key, "asset", asset, "holder", friendWallet,
                "dest_commitment", AssetCustody.destCommitment(friend, returnOp));
        when(chain.programEvents("s4")).thenReturn(List.of(event("s4", "ItemReturned", returned)));
        custody.index();
        assertEquals("quarantine", db.sql("SELECT outcome FROM chain_receipts WHERE signature='s3'").query(String.class).single());
        assertEquals("applied", state(returnOp));
        assertNull(item(owner, sword), "the item left the original account");
        assertNotNull(item(friend, sword), "restored once to the returning account");
        assertNull(item(friend, sword).lockedBy(), "usable after an unambiguous return");

        // Re-export from custody releases the existing asset; a receipt naming another owner quarantines it.
        UUID release = (UUID) custody.export(friend, "export-2", sword).get("operation");
        assertEquals("asset_release", db.sql("SELECT kind FROM chain_outbox WHERE intent_key=?").param("asset:" + release).query(String.class).single());
        when(chain.programSignatures("s4")).thenReturn(List.of("s5"));
        when(chain.programEvents("s5")).thenReturn(List.of(event("s5", "ItemReleased", Map.of("op_id", AssetCustody.opHex(release),
                "item_key", key, "asset", asset, "owner", "someone-else", "exports", "2"))));
        custody.index();
        assertEquals("quarantine", state(release));
        assertNotNull(item(friend, sword).lockedBy(), "a quarantined item stays unusable");
        assertEquals("quarantine", db.sql("SELECT state FROM chain_assets WHERE item_id=?").param(sword).query(String.class).single());

        // The item page and its scripts are public; the data behind them needs a session.
        var api = new ApiClient(port);
        assertEquals(200, api.call("GET", "/custody/v1/items.html", null).statusCode());
        assertEquals(200, api.call("GET", "/custody/v1/custody-core.mjs", null).statusCode());
        assertEquals(200, api.call("GET", "/custody/v1/items.js", null).statusCode());
        assertEquals(401, api.call("GET", "/custody/v1/items", null).statusCode());

        // RPC failure stays inside the indexer.
        when(chain.programSignatures("s5")).thenThrow(new IllegalStateException("rpc down"));
        assertDoesNotThrow(custody::index);
    }

    @Test
    void anExportThatFailedOnChainCanBeCancelledBackIntoTheGame() {
        long owner = signUp(new org.p2p.solanaj.core.Account().getPublicKeyBase58()), other = signUp(new org.p2p.solanaj.core.Account().getPublicKeyBase58());
        String sword = expeditions.detachedCompany(owner, 0).tradeCompany(owner).inventory().gear().entrySet().stream()
                .filter(e -> "knight_sword".equals(e.getValue().template())).findFirst().orElseThrow().getKey();
        String asset = "asset-" + AssetCustody.itemKey(sword).substring(0, 12);
        when(chain.assetsEnabled()).thenReturn(true);
        when(chain.canonicalAsset(AssetCustody.itemKey(sword))).thenReturn(asset);
        when(chain.custody()).thenReturn("custody");
        UUID op = (UUID) custody.export(owner, "stuck", sword).get("operation");
        java.util.function.Function<Runnable, String> code = r -> assertThrows(ApiException.class, r::run).code();

        assertEquals("not_cancellable", code.apply(() -> custody.cancel(owner, op)), "still in flight");
        // #472: the program rejects the payload every time (a stale name), so the intent ends failed.
        db.sql("UPDATE chain_outbox SET status='failed' WHERE intent_key=?").param("asset:" + op).update();
        assertEquals("unknown_operation", code.apply(() -> custody.cancel(other, op)), "another account cannot see it");
        when(chain.assetOwner(asset)).thenReturn("someone");
        assertEquals("chain_state_unexpected", code.apply(() -> custody.cancel(owner, op)), "an asset exists: never cancel");
        assertNotNull(item(owner, sword).lockedBy());

        when(chain.assetOwner(asset)).thenReturn(null);
        assertEquals("cancelled", custody.cancel(owner, op).get("state"));
        assertNull(item(owner, sword).lockedBy(), "playable again");
        assertEquals(1L, db.sql("SELECT count(*) FROM chain_assets WHERE item_id=? AND holder IS NULL AND state='in_game'").param(sword).query(Long.class).single(), "never minted");
        assertEquals("cancelled", custody.export(owner, "stuck", sword).get("state"), "a retry does not revive it");
        assertEquals("failed", db.sql("SELECT status FROM chain_outbox WHERE intent_key=?").param("asset:" + op).query(String.class).single());
        assertEquals("not_cancellable", code.apply(() -> custody.cancel(null, op)));
        UUID fresh = (UUID) custody.export(owner, "fresh", sword).get("operation");
        assertEquals("asset_export", db.sql("SELECT kind FROM chain_outbox WHERE intent_key=?").param("asset:" + fresh).query(String.class).single(),
                "a new export mints, it does not release an asset that never existed");
    }
}
