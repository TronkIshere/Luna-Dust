package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.chain.ChainOutboxWorker;
import lunadust.server.chain.ChainReconciler;
import lunadust.server.chain.MarketDustChain;
import lunadust.server.chain.MockChainAdapter;
import lunadust.server.chain.WeaponChain;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.SequencedCommands;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "luna.chain.enabled=true", "luna.chain.initial-delay-ms=600000",
        "luna.market.enabled=true", "luna.market.bridge-enabled=true", "luna.market.bridge-isolated=true",
        "luna.market.bridge-settle-ms=600000"})
@Import({TestDatabase.class, MarketDustBridgeApiTest.Port.class})
class MarketDustBridgeApiTest {
    private static final String MARKET = "/sanctuary/market/v1";
    private static final String BRIDGE = MARKET + "/bridge";
    private static final String SIGNATURE = "7".repeat(88);
    private static final String BLOCKHASH = "3".repeat(44);
    private static final String SIGNED_WIRE = "B".repeat(88);
    private static final String WALLET = "wallet-cohort";

    @Value("${local.server.port}") int port;
    @Autowired CraftingOrders orders;
    @Autowired JdbcClient jdbc;
    @Autowired Ledger ledger;
    @Autowired SequencedCommands commands;
    @Autowired MaterialLots lots;
    @Autowired ChainOutboxWorker worker;
    @Autowired ChainReconciler reconciler;
    @Autowired MarketDustBridge bridge;
    @Autowired ChainStub chain;

    @Test
    void depositsBuysFromWalletFreePlayerAndWithdrawsWithReconciliation() {
        var buyer = player("buyer");
        var seller = player("seller");
        seedOre(buyer, "canto1:mineral_iron_ore", 1);
        seedOre(seller, "canto1:mineral_quartz", 4);
        jdbc.sql("INSERT INTO market_dust_bridge_accounts (account_id) VALUES (?)").param(buyer.id()).update();
        assertEquals(409, call(buyer, "GET", BRIDGE, null, key()).statusCode());
        assertEquals(404, call(seller, "GET", BRIDGE, null, key()).statusCode());
        jdbc.sql("INSERT INTO wallet_links (account_id,address) VALUES (?,?)").params(buyer.id(), WALLET).update();

        var quote = check(call(buyer, "POST", BRIDGE + "/deposits", amount(4_000_000), key()), 201);
        String deposit = read(quote, "$.id");
        String signing = BRIDGE + "/deposits/" + deposit + "/transaction";
        check(new ApiClient(port).call("GET", "/wallet/market.html", null), 200);
        check(new ApiClient(port).call("GET", "/wallet/market.js", null), 200);
        check(new ApiClient(port).call("GET", signing, null), 401);
        check(call(seller, "GET", signing, null, key()), 404);
        assertEquals(BLOCKHASH, read(check(call(buyer, "GET", signing, null, key()), 200), "$.blockhash"));
        var payload = Map.of("blockhash", BLOCKHASH, "transaction", SIGNED_WIRE);
        check(call(buyer, "POST", signing, Map.of("blockhash", BLOCKHASH, "transaction", "C".repeat(88)), key()), 400);
        assertEquals(SIGNATURE, read(check(call(buyer, "POST", signing, payload, key()), 202), "$.signature"));
        assertEquals(SIGNATURE, read(check(call(buyer, "POST", signing, payload, key()), 202), "$.signature"));
        check(call(buyer, "GET", signing, null, key()), 409);
        check(call(buyer, "POST", signing, Map.of("blockhash", "4".repeat(44), "transaction", SIGNED_WIRE), key()), 409);
        String confirm = BRIDGE + "/deposits/" + deposit + "/confirm";
        var proof = Map.of("signature", SIGNATURE);
        assertEquals(409, call(buyer, "POST", confirm, proof, key()).statusCode());
        chain.proof = chain.marketDeposit(WALLET, 4_000_000, "LunaDust/market/deposit/" + deposit);
        chain.inject(chain.treasury(), 4_000_000);
        assertEquals(404, call(seller, "POST", confirm, proof, key()).statusCode());
        String depositKey = key();
        var credited = check(call(buyer, "POST", confirm, proof, depositKey), 200);
        assertEquals("credited", read(credited, "$.state"));
        assertEquals(credited.body(), call(buyer, "POST", confirm, proof, depositKey).body());
        assertEquals(credited.body(), call(buyer, "POST", confirm, proof, key()).body());
        var otherQuote = check(call(buyer, "POST", BRIDGE + "/deposits", amount(4_000_000), key()), 201);
        assertEquals(409, call(buyer, "POST", BRIDGE + "/deposits/" + read(otherQuote, "$.id") + "/confirm", proof, key()).statusCode());
        assertEquals("4", marketBalance(buyer));

        var order = check(call(seller, "POST", MARKET + "/listings",
                Map.of("item", "canto1:mineral_quartz", "quantity", 4, "price_minor", 2_000_000), key()), 201);
        int listing = read(order, "$.id");
        check(call(buyer, "POST", MARKET + "/listings/" + listing + "/buy", Map.of("price_minor", 2_000_000), key()), 200);
        assertEquals("1.9", marketBalance(seller));
        assertEquals("2", marketBalance(buyer));
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM wallet_links WHERE account_id=?").param(seller.id()).query(Long.class).single());
        assertEquals(4, (int) read(check(call(buyer, "GET", "/sanctuary/forge", null, key()), 200),
                "$.stock['canto1:mineral_quartz']"));
        assertEquals(403, call(buyer, "GET", "/admin/market/v1/bridge/reserve", null, key()).statusCode());

        long initial = chain.balance(chain.treasury());
        chain.inject(chain.treasury(), -initial);
        assertEquals("market_bridge_reconciliation",
                read(check(call(buyer, "POST", BRIDGE + "/withdrawals", amount(1_000_000), key()), 409), "$.code"));
        chain.inject(chain.treasury(), initial);
        String request = key();
        var held = check(call(buyer, "POST", BRIDGE + "/withdrawals", amount(1_000_000), request), 202);
        assertEquals(held.body(), call(buyer, "POST", BRIDGE + "/withdrawals", amount(1_000_000), request).body());
        assertEquals("1", marketBalance(buyer));
        assertEquals(409, call(buyer, "POST", BRIDGE + "/withdrawals", amount(1_000_000), key()).statusCode());
        String firstWithdrawal = "market-ld:" + read(held, "$.id");
        chain.script(firstWithdrawal, MockChainAdapter.Outcome.LOST_ACK);
        worker.tick();
        assertEquals("unknown", outboxStatus(firstWithdrawal));
        bridge.settleWithdrawals();
        assertEquals("1", marketBalance(buyer));
        reconciler.reconcile();
        assertEquals("finalized", outboxStatus(firstWithdrawal));
        bridge.settleWithdrawals();
        bridge.settleWithdrawals();
        assertEquals(1_000_000L, chain.balance(WALLET));

        var second = check(call(buyer, "POST", BRIDGE + "/withdrawals", amount(1_000_000), key()), 202);
        String secondWithdrawal = "market-ld:" + read(second, "$.id");
        chain.script(secondWithdrawal, MockChainAdapter.Outcome.FAILED);
        worker.tick();
        worker.tick();
        assertEquals("failed", outboxStatus(secondWithdrawal));
        bridge.settleWithdrawals();
        bridge.settleWithdrawals();
        assertEquals("1", marketBalance(buyer));
        assertEquals(true, bridge.reserveReport().get("balanced"));
        assertEquals(3_000_000L, bridge.reserveReport().get("reserve_minor"));
        assertEquals(0, new java.math.BigDecimal((String) bridge.reserveReport().get("liability_minor"))
                .compareTo(java.math.BigDecimal.valueOf(2_950_000)));
        // Order escrow stays an obligation of the reserve (P13 §6.2).
        assertEquals(201, orders.fund(buyer.id(), "canto1:mineral_quartz", 1, 500_000L, key()).status());
        assertEquals("0.5", marketBalance(buyer));
        assertEquals(0, new java.math.BigDecimal((String) bridge.reserveReport().get("liability_minor"))
                .compareTo(java.math.BigDecimal.valueOf(2_950_000)));
        assertTrue(ledger.reconcile().isEmpty());
    }

    private void seedOre(Player player, String item, int quantity) {
        commands.withLockedAccount("expedition", player.id(), seq -> {
            var pack = List.of(Map.of("kind", "mineral", "id", item, "quantity", quantity));
            var at = jdbc.sql("""
                    INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt, settled_at)
                    VALUES (?, 'seeded-ore', 'partial_extraction', 0, ?::jsonb, clock_timestamp() - interval '2 hours')
                    RETURNING settled_at""")
                    .params(player.id(), ContentJson.write(Map.of("returned_pack", pack))).query(OffsetDateTime.class).single();
            lots.extracted(player.id(), "seeded-ore", at, pack, null, List.of());
            return null;
        });
    }

    private String outboxStatus(String key) {
        return jdbc.sql("SELECT status FROM chain_outbox WHERE intent_key=?").param(key).query(String.class).single();
    }
    private String marketBalance(Player player) { return read(check(call(player, "GET", MARKET, null, key()), 200), "$.balance"); }
    private Player player(String prefix) {
        var login = check(new ApiClient(port).signUp(prefix + "-" + UUID.randomUUID() + "@example.test"), 200);
        return new Player(Long.parseLong(read(login, "$.accountId")), read(login, "$.accessToken"));
    }
    private HttpResponse<String> call(Player player, String method, String path, Object data, String key) {
        return new ApiClient(port).call(method, path, data == null ? null : ContentJson.write(data),
                "Authorization", "Bearer " + player.token(), "Idempotency-Key", key);
    }
    private static HttpResponse<String> check(HttpResponse<String> reply, int status) {
        assertEquals(status, reply.statusCode(), reply.body());
        return reply;
    }
    private static Map<String, Long> amount(long quantity) { return Map.of("amount_minor", quantity); }
    private static String key() { return UUID.randomUUID().toString(); }
    private record Player(long id, String token) {}

    @TestConfiguration(proxyBeanMethods = false)
    static class Port {
        @Bean ChainStub chainStub() { return new ChainStub(); }
    }

    static final class ChainStub extends MockChainAdapter implements MarketDustChain {
        List<WeaponChain.Instruction> proof = List.of();
        ChainStub() { super("finalized", 0); }
        @Override public void verifyMarketMint() {}
        @Override public List<WeaponChain.Instruction> marketDeposit(String wallet, long amount, String intent) {
            return List.of(new WeaponChain.Instruction("fixture",
                    List.of(new WeaponChain.Address(wallet, true, true)), amount + ":" + intent));
        }
        @Override public DepositTransaction prepareMarketDeposit(String wallet, long amount, String intent) {
            return new DepositTransaction(BLOCKHASH, "A".repeat(88));
        }
        @Override public String marketDepositSignature(String wallet, long amount, String intent, String blockhash, String transaction) {
            if (!SIGNED_WIRE.equals(transaction)) throw new IllegalArgumentException();
            return BLOCKHASH.equals(blockhash) ? SIGNATURE : "9".repeat(88);
        }
        @Override public void broadcastMarketDeposit(String transaction, String signature) {}
        @Override public boolean marketDepositFinalized(String signature, String wallet, long amount, String intent) {
            return signature.equals(SIGNATURE) && proof.equals(marketDeposit(wallet, amount, intent));
        }
    }
}
