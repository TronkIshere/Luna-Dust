package lunadust.server.expeditions;

import static lunadust.server.ApiClient.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import lunadust.server.chain.ChainOutboxWorker;
import lunadust.server.chain.ChainReconciler;
import lunadust.server.chain.MockChainAdapter;
import lunadust.server.chain.MockChainAdapter.Outcome;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.StoredResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * P9-INT-01 (#141, IP-6): settlement → outbox → chain → reconciliation over HTTP and PostgreSQL with the mock chain,
 * under injected failures. A test-only command settles a GDD §9 receipt (expedition rules are covered by #90/#91).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"luna.chain.enabled=true",
        "luna.chain.adapter=mock", "luna.chain.poll-ms=3600000", "luna.chain.initial-delay-ms=3600000", "luna.chain.reconcile-ms=3600000"})
@Import({TestDatabase.class, Ip6FlowTest.SettleCommand.class})
class Ip6FlowTest {

    /** Settles one extraction worth {@code dust} once per Idempotency-Key, like an expedition ending would. */
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class SettleCommand {
        private final Idempotency idempotency;
        private final Settlements settlements;

        SettleCommand(Idempotency idempotency, Settlements settlements) {
            this.idempotency = idempotency;
            this.settlements = settlements;
        }

        @PostMapping("/test/settle")
        ResponseEntity<String> settle(@AuthenticationPrincipal Jwt token, @RequestHeader("Idempotency-Key") String key, @RequestBody String body) {
            long account = Long.parseLong(token.getSubject());
            int dust = Integer.parseInt(body.trim());
            StoredResponse response = idempotency.execute(account, "test.settle", key, Integer.toString(dust), () -> {
                Map<String, Object> receipt = Map.of("ending", "full_extraction", "dust_awarded", dust, "deaths", List.of(),
                        "burns", List.of(), "secured_loot", List.of(), "forfeited_loot", List.of(), "returned_pack", List.of(),
                        "recovered_gear", List.of(), "equipped_gear", List.of(), "survivors", List.of());
                settlements.project(account, Map.of("session_id", key, "view", Map.of("ending", "full_extraction", "settlement", receipt)));
                return new StoredResponse(200, "{\"settled\":\"" + key + "\"}");
            });
            return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
        }
    }

    @Value("${local.server.port}") int port;
    @Autowired Settlements settlements;
    @Autowired ChainOutboxWorker worker;
    @Autowired ChainReconciler reconciler;
    @Autowired MockChainAdapter chain;
    @Autowired Ledger ledger;
    @Autowired JdbcClient jdbc;

    @AfterEach
    void noFaults() {
        settlements.faults = step -> { };
    }

    @Test
    @SuppressWarnings("unchecked")
    void settlementRewardsReachTheChainOnceUnderInjectedFailures() throws Exception {
        ApiClient api = new ApiClient(port);
        HttpResponse<String> login = api.signUp(UUID.randomUUID() + "@example.test");
        String token = read(login, "$.accessToken");
        long account = Long.parseLong(read(login, "$.accountId"));
        String wallet = linkWallet(api, token);

        Outcome[] outcomes = {Outcome.FINALIZED, Outcome.LOST_ACK, Outcome.TIMEOUT_BEFORE_SEND, Outcome.FAILED, Outcome.DROPPED};
        Random random = new Random(141);
        long awarded = 0;
        long landed = 0;
        int runs = 40;
        for (int run = 0; run < runs; run++) {
            String key = "ip6-" + run + "-" + UUID.randomUUID();
            int dust = 1 + random.nextInt(20);
            awarded += dust;
            Outcome outcome = outcomes[random.nextInt(outcomes.length)];
            chain.script("mint:settlement:" + account + ":" + key, outcome);
            if (run % 3 == 0) {  // crash after the chain intent is written, before commit; the client retries
                settlements.faults = step -> {
                    if (step.equals("chain")) {
                        throw new IllegalStateException("injected crash");
                    }
                };
                assertEquals(500, api.post("/test/settle", Integer.toString(dust), "Authorization", "Bearer " + token, "Idempotency-Key", key).statusCode());
                settlements.faults = step -> { };
            }
            String first = api.post("/test/settle", Integer.toString(dust), "Authorization", "Bearer " + token, "Idempotency-Key", key).body();
            assertEquals(first, api.post("/test/settle", Integer.toString(dust), "Authorization", "Bearer " + token, "Idempotency-Key", key).body(),
                    "a duplicate delivery returns the stored reply");
            for (int tick = 0; tick < 4; tick++) {
                worker.tick();
            }
            if (outcome == Outcome.FINALIZED || outcome == Outcome.LOST_ACK) {
                landed += dust;
            }
        }
        Map<String, Object> report = reconciler.reconcile();
        List<Map<String, Object>> problems = (List<Map<String, Object>>) report.get("mismatches");
        System.out.println("IP6 runs=" + runs + " awarded=" + awarded + " on-chain=" + chain.balance(wallet) + " landed=" + landed
                + " resolved_unknown=" + ((List<?>) report.get("resolved_unknown")).size() + " problems=" + problems);

        assertEquals(runs, jdbc.sql("SELECT count(*) FROM chain_outbox WHERE intent_key LIKE ?").param("mint:settlement:" + account + ":%")
                .query(Long.class).single(), "exactly one intent per settlement despite crashes and duplicates");
        assertEquals(landed, chain.balance(wallet), "every reward that landed landed once");
        assertTrue(problems.stream().allMatch(p -> "not_landed".equals(p.get("kind"))), "only never-sent mints are reported: " + problems);
        assertEquals(problems.size(), jdbc.sql("SELECT count(*) FROM chain_outbox WHERE intent_key LIKE ? AND status = 'unknown'")
                .param("mint:settlement:" + account + ":%").query(Long.class).single());
        assertEquals(awarded, ledger.balance(ledger.open("player:" + account, "player", account)), "gameplay LD is unaffected by the chain");
        assertEquals(List.of(), ledger.reconcile());
    }

    private static String linkWallet(ApiClient api, String token) throws Exception {
        KeyPair keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        byte[] encoded = keys.getPublic().getEncoded();
        String publicKey = Base64.getEncoder().encodeToString(Arrays.copyOfRange(encoded, encoded.length - 32, encoded.length));
        HttpResponse<String> challenge = api.post("/wallet/challenge", "{}", "Authorization", "Bearer " + token);
        String id = read(challenge, "$.challengeId");
        String message = read(challenge, "$.message");
        Signature signer = Signature.getInstance("Ed25519");
        signer.initSign(keys.getPrivate());
        signer.update(message.getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> linked = api.post("/wallet/link", "{\"challengeId\":\"" + id + "\",\"publicKey\":\"" + publicKey
                + "\",\"signature\":\"" + Base64.getEncoder().encodeToString(signer.sign()) + "\"}");
        assertEquals(200, linked.statusCode(), linked.body());
        return read(linked, "$.address");
    }
}
