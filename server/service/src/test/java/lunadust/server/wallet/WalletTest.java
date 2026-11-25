package lunadust.server.wallet;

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
import java.util.UUID;
import lunadust.server.ApiClient;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** #139: a valid signature links the wallet; replayed, altered and otherwise invalid requests are rejected. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"luna.chain.enabled=true",
        "luna.chain.adapter=mock", "luna.chain.poll-ms=3600000", "luna.chain.initial-delay-ms=3600000"})
@Import(TestDatabase.class)
class WalletTest {

    /** A stand-in for a browser wallet: an Ed25519 key that signs messages. */
    record Wallet(KeyPair keys) {
        static Wallet create() throws Exception {
            return new Wallet(KeyPairGenerator.getInstance("Ed25519").generateKeyPair());
        }

        String publicKey() {
            byte[] encoded = keys.getPublic().getEncoded();  // X.509: the raw key is the last 32 bytes
            return Base64.getEncoder().encodeToString(Arrays.copyOfRange(encoded, encoded.length - 32, encoded.length));
        }

        String sign(String message) throws Exception {
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(keys.getPrivate());
            signer.update(message.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signer.sign());
        }

        String address() {
            return Wallets.base58(Base64.getDecoder().decode(publicKey()));
        }
    }

    @Value("${local.server.port}") int port;
    @Autowired JdbcClient jdbc;
    ApiClient api;
    String token;
    long account;

    @BeforeEach
    void signIn() {
        api = new ApiClient(port);
        HttpResponse<String> login = api.signUp(UUID.randomUUID() + "@example.test");
        token = read(login, "$.accessToken");
        account = Long.parseLong(read(login, "$.accountId"));
    }

    private String[] challenge(String bearer) {
        HttpResponse<String> created = api.post("/wallet/challenge", "{}", "Authorization", "Bearer " + bearer);
        assertEquals(201, created.statusCode(), created.body());
        String id = read(created, "$.challengeId");
        HttpResponse<String> page = api.call("GET", "/wallet/challenges/" + id, null);  // what the web page reads
        return new String[] {id, read(page, "$.message")};
    }

    private HttpResponse<String> link(String id, String publicKey, String signature) {
        return api.post("/wallet/link", "{\"challengeId\":\"" + id + "\",\"publicKey\":\"" + publicKey + "\",\"signature\":\"" + signature + "\"}");
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertEquals(code, (String) read(response, "$.code"));
    }

    @Test
    void aValidSignatureLinksTheWalletAndAReplayIsRejected() throws Exception {
        Wallet wallet = Wallet.create();
        String[] c = challenge(token);
        assertTrue(c[1].contains("account: " + account), c[1]);
        HttpResponse<String> linked = link(c[0], wallet.publicKey(), wallet.sign(c[1]));
        assertEquals(200, linked.statusCode(), linked.body());
        assertEquals(wallet.address(), (String) read(linked, "$.address"));
        assertEquals(wallet.address(), (String) read(api.call("GET", "/wallet", null, "Authorization", "Bearer " + token), "$.address"));
        assertError(link(c[0], wallet.publicKey(), wallet.sign(c[1])), 409, "challenge_used");
        assertEquals(1, jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'wallet.linked' AND subject = ?")
                .param("account:" + account).query(Long.class).single());
    }

    @Test
    void alteredWrongKeyMalformedAndExpiredRequestsAreRejected() throws Exception {
        Wallet wallet = Wallet.create();
        String[] c = challenge(token);
        assertError(link(c[0], wallet.publicKey(), wallet.sign(c[1] + " ")), 400, "invalid_signature");
        assertError(link(c[0], Wallet.create().publicKey(), wallet.sign(c[1])), 400, "invalid_signature");
        assertError(link(c[0], wallet.publicKey(), Base64.getEncoder().encodeToString(new byte[63])), 400, "invalid_request");
        assertError(link(c[0], "not-base64!", wallet.sign(c[1])), 400, "invalid_request");
        assertError(link("no-such-challenge", wallet.publicKey(), wallet.sign(c[1])), 404, "unknown_challenge");
        jdbc.sql("UPDATE wallet_challenges SET expires_at = now() - interval '1 second' WHERE id = ?").param(c[0]).update();
        assertError(link(c[0], wallet.publicKey(), wallet.sign(c[1])), 410, "challenge_expired");
        assertError(api.call("GET", "/wallet/challenges/" + c[0], null), 404, "unknown_challenge");
        assertError(api.post("/wallet/link", "{nope"), 400, "invalid_request");
    }

    @Test
    void oneWalletPerAccountAndPerAddressWithAuditedRelinkAndUnlink() throws Exception {
        Wallet first = Wallet.create();
        Wallet second = Wallet.create();
        String[] c1 = challenge(token);
        link(c1[0], first.publicKey(), first.sign(c1[1]));

        String other = read(api.signUp(UUID.randomUUID() + "@example.test"), "$.accessToken");
        String[] taken = challenge(other);
        assertError(link(taken[0], first.publicKey(), first.sign(taken[1])), 409, "wallet_in_use");

        String[] c2 = challenge(token);
        assertEquals(200, link(c2[0], second.publicKey(), second.sign(c2[1])).statusCode(), "relink replaces the wallet");
        assertEquals(second.address(), (String) read(api.call("GET", "/wallet", null, "Authorization", "Bearer " + token), "$.address"));
        assertEquals(2, jdbc.sql("SELECT count(*) FROM wallet_links WHERE account_id = ?").param(account).query(Long.class).single(),
                "the old link is kept, marked unlinked");

        assertEquals(200, api.call("DELETE", "/wallet", null, "Authorization", "Bearer " + token).statusCode());
        assertError(api.call("GET", "/wallet", null, "Authorization", "Bearer " + token), 404, "no_wallet");
        assertError(api.call("DELETE", "/wallet", null, "Authorization", "Bearer " + token), 404, "no_wallet");
        assertEquals(1, jdbc.sql("SELECT count(*) FROM audit_log WHERE action = 'wallet.unlinked' AND subject = ?")
                .param("account:" + account).query(Long.class).single());
        assertError(api.post("/wallet/challenge", "{}"), 401, "unauthenticated");
    }

    @Test
    void theSigningPageIsServedWithoutALogin() {
        HttpResponse<String> page = api.call("GET", "/wallet/link.html", null);
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("solana:signMessage"));
    }
}
