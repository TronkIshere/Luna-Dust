package lunadust.server.forge;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.chain.BlockchainPort.Status;
import lunadust.server.chain.ChainOutboxWorker;
import lunadust.server.chain.solana.SolanaChainAdapter;
import lunadust.server.persistence.SequencedCommands;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.utils.TweetNaclFast;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@EnabledIfEnvironmentVariable(named = "LUNA_MARKET_LIVE_DEVNET", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "luna.chain.enabled=true", "luna.chain.adapter=solana", "luna.chain.solana.devnet-approved=true",
        "luna.chain.solana.rpc=https://api.devnet.solana.com", "luna.chain.solana.decimals=6",
        "luna.chain.initial-delay-ms=600000", "luna.market.enabled=true",
        "luna.market.bridge-enabled=true", "luna.market.bridge-isolated=true", "luna.market.bridge-settle-ms=600000"})
@Import(TestDatabase.class)
class MarketDustDevnetTest {
    private static final String MARKET = "/sanctuary/market/v1";
    private static final String BRIDGE = MARKET + "/bridge";
    private static final String ORE = "canto1:mineral_quartz";

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    @Autowired SequencedCommands commands;
    @Autowired MaterialLots lots;
    @Autowired MarketDustBridge bridge;
    @Autowired ChainOutboxWorker worker;
    @Autowired SolanaChainAdapter chain;

    @DynamicPropertySource
    static void keyFiles(DynamicPropertyRegistry properties) {
        properties.add("luna.chain.solana.authority-keypair", () -> System.getenv("LUNA_MARKET_DEVNET_AUTHORITY"));
        properties.add("luna.chain.solana.mint", () -> System.getenv("LUNA_MARKET_DEVNET_MINT"));
    }

    @Test
    void devnetWalletFundsWalletFreeMineralSaleAndWithdrawsRemainingDust() throws Exception {
        Account wallet = Account.fromJson(Files.readString(Path.of(System.getenv("LUNA_MARKET_DEVNET_BUYER"))));
        String address = wallet.getPublicKeyBase58();
        assertNotEquals(chain.treasury(), address);
        long initialWallet = chain.balance(address);
        long initialReserve = chain.balance(chain.treasury());
        assertTrue(initialWallet >= 4_000_000, "Fund the test buyer with at least 4 LD on the six-decimal devnet mint.");
        assertEquals(true, bridge.reserveReport().get("balanced"));
        var buyer = player("devnet-buyer");
        var seller = player("wallet-free-seller");
        seedOre(buyer, "canto1:mineral_iron_ore", 1);
        seedOre(seller, ORE, 4);
        jdbc.sql("INSERT INTO market_dust_bridge_accounts (account_id) VALUES (?)").param(buyer.id()).update();

        var challenge = call(buyer, "POST", "/wallet/challenge", null, 201);
        String message = read(challenge, "$.message");
        String challengeId = read(challenge, "$.challengeId");
        byte[] publicKey = wallet.getPublicKey().toByteArray();
        var signer = new TweetNaclFast.Signature(publicKey, wallet.getSecretKey());
        var link = call(buyer, "POST", "/wallet/link", Map.of("challengeId", challengeId,
                "publicKey", encoded(publicKey), "signature", encoded(signer.detached(message.getBytes(StandardCharsets.UTF_8)))), 200);
        assertEquals(address, read(link, "$.address"));

        String depositId = read(call(buyer, "POST", BRIDGE + "/deposits", Map.of("amount_minor", 4_000_000), 201), "$.id");
        String deposit = BRIDGE + "/deposits/" + depositId;
        var draft = call(buyer, "GET", deposit + "/transaction", null, 200);
        byte[] wire = Base64.getDecoder().decode((String) read(draft, "$.transaction"));
        byte[] signature = signer.detached(Arrays.copyOfRange(wire, 65, wire.length));
        System.arraycopy(signature, 0, wire, 1, signature.length);
        var signed = Map.of("blockhash", read(draft, "$.blockhash"), "transaction", encoded(wire));
        String depositSignature = read(call(buyer, "POST", deposit + "/transaction", signed, 202), "$.signature");
        System.out.println("DEVNET deposit submitted " + depositSignature);
        awaitFinalized(depositSignature);
        var credit = call(buyer, "POST", deposit + "/confirm", Map.of("signature", depositSignature), 200);
        assertEquals("credited", read(credit, "$.state"));
        call(buyer, "POST", deposit + "/confirm", Map.of("signature", depositSignature), 200);
        assertEquals("4", balance(buyer));

        var listing = call(seller, "POST", MARKET + "/listings",
                Map.of("item", ORE, "quantity", 4, "price_minor", 2_000_000), 201);
        int listingId = read(listing, "$.id");
        var sale = call(buyer, "POST", MARKET + "/listings/" + listingId + "/buy", Map.of("price_minor", 2_000_000), 200);
        assertEquals("1.9", balance(seller));
        assertEquals("2", balance(buyer));
        assertEquals(4, (int) read(call(buyer, "GET", "/sanctuary/forge", null, 200), "$.stock['" + ORE + "']"));
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM wallet_links WHERE account_id = ?")
                .param(seller.id()).query(Long.class).single());

        var held = call(buyer, "POST", BRIDGE + "/withdrawals", Map.of("amount_minor", 1_000_000), 202);
        assertEquals("held", read(held, "$.state"));
        String withdrawal = "market-ld:" + read(held, "$.id");
        worker.tick();
        String withdrawalSignature = jdbc.sql("SELECT attempt_id FROM chain_outbox WHERE intent_key = ?")
                .param(withdrawal).query(String.class).single();
        System.out.println("DEVNET withdrawal submitted " + withdrawalSignature);
        awaitFinalized(withdrawalSignature);
        worker.tick();
        bridge.settleWithdrawals();
        var history = call(buyer, "GET", BRIDGE, null, 200);
        assertEquals("paid", read(history, "$.transfers[0].state"));
        assertEquals(withdrawalSignature, read(history, "$.transfers[0].signature"));
        assertEquals("1", balance(buyer));
        assertEquals(initialWallet - 3_000_000, chain.balance(address));
        var reserve = bridge.reserveReport();
        assertEquals(initialReserve + 3_000_000, reserve.get("reserve_minor"));
        assertEquals(2_950_000, new java.math.BigDecimal((String) reserve.get("liability_minor")).intValueExact());
        assertEquals(true, reserve.get("balanced"));

        var evidence = Map.of(
                "cluster", "devnet", "mint", System.getenv("LUNA_MARKET_DEVNET_MINT"), "seller_wallet_links", 0,
                "deposit", ContentJson.read(credit.body()), "purchase", ContentJson.read(sale.body()),
                "withdrawal", read(history, "$.transfers[0]"), "seller_ld", balance(seller), "buyer_ld", balance(buyer),
                "buyer_wallet_ld_minor", chain.balance(address), "reserve", reserve);
        String receipt = ContentJson.write(evidence);
        System.out.println("DEVNET_RECEIPT " + receipt);
        String output = System.getenv("LUNA_MARKET_DEVNET_RECEIPT");
        if (output != null) {
            Files.writeString(Path.of(output), receipt);
        }
    }

    private void seedOre(Player player, String item, int quantity) {
        commands.withLockedAccount("expedition", player.id(), seq -> {
            var ore = List.of(Map.of("kind", "mineral", "id", item, "quantity", quantity));
            var settledAt = jdbc.sql("""
                    INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, receipt, settled_at)
                    VALUES (?, 'devnet-pilot-ore', 'partial_extraction', 0, ?::jsonb, clock_timestamp() - interval '2 hours')
                    RETURNING settled_at""").params(player.id(), ContentJson.write(Map.of("returned_pack", ore)))
                    .query(OffsetDateTime.class).single();
            lots.extracted(player.id(), "devnet-pilot-ore", settledAt, ore, null, List.of());
            return null;
        });
    }

    private void awaitFinalized(String signature) throws InterruptedException {
        for (int attempt = 0; attempt < 30; attempt++) {
            Status status = chain.status(signature);
            if (status == Status.FINALIZED) return;
            assertNotEquals(Status.FAILED, status, signature);
            assertNotEquals(Status.EXPIRED, status, signature);
            Thread.sleep(1500);
        }
        fail("Devnet did not finalize " + signature);
    }

    private String balance(Player player) {
        return read(call(player, "GET", MARKET, null, 200), "$.balance");
    }

    private Player player(String label) {
        String email = label + "-" + UUID.randomUUID() + "@example.test";
        var response = new ApiClient(port).signUp(email);
        assertEquals(200, response.statusCode(), response.body());
        return new Player(Long.parseLong(read(response, "$.accountId")), read(response, "$.accessToken"));
    }

    private HttpResponse<String> call(Player player, String method, String path, Object body, int expected) {
        var response = new ApiClient(port).call(method, path, body == null ? null : ContentJson.write(body),
                "Authorization", "Bearer " + player.token(), "Idempotency-Key", UUID.randomUUID().toString());
        assertEquals(expected, response.statusCode(), response.body());
        return response;
    }

    private static String encoded(byte[] value) {
        return Base64.getEncoder().encodeToString(value);
    }

    private record Player(long id, String token) {}
}
