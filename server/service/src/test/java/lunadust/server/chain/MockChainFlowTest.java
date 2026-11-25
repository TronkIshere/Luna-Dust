package lunadust.server.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.UUID;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** #137 wired into #136: an outbox intent reaches the mock chain once, including after a lost acknowledgement. */
@SpringBootTest(properties = {"luna.chain.enabled=true", "luna.chain.adapter=mock",
        "luna.chain.poll-ms=3600000", "luna.chain.initial-delay-ms=3600000"})
@Import(TestDatabase.class)
class MockChainFlowTest {

    @Autowired ChainOutbox outbox;
    @Autowired ChainOutboxWorker worker;
    @Autowired MockChainAdapter chain;
    @Autowired JdbcClient jdbc;

    private String status(String key) {
        return jdbc.sql("SELECT status FROM chain_outbox WHERE intent_key = ?").param(key).query(String.class).single();
    }

    @Test
    void anIntentLandsOnTheMockChainExactlyOnce() {
        String account = UUID.randomUUID().toString();
        String key = "mint:flow:" + account;
        outbox.enqueue(key, BlockchainPort.Kind.MINT, Map.of("account", account, "amount", 12));
        worker.tick();
        worker.tick();
        assertEquals("finalized", status(key));
        assertEquals(12, chain.balance(account));

        String lostAccount = UUID.randomUUID().toString();
        String lost = "mint:flow:" + lostAccount;
        chain.script(lost, MockChainAdapter.Outcome.LOST_ACK);
        outbox.enqueue(lost, BlockchainPort.Kind.MINT, Map.of("account", lostAccount, "amount", 3));
        worker.tick();
        worker.tick();
        assertEquals("unknown", status(lost), "the worker cannot tell, so it parks the intent for reconciliation");
        assertEquals(3, chain.balance(lostAccount), "the chain holds it exactly once; reconciliation (#140) will find it");
    }
}
