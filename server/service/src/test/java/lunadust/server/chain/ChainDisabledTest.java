package lunadust.server.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import lunadust.server.TestDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** #136 AC 1: with the default (chain disabled) nothing chain-related runs or is written. */
@SpringBootTest
@Import(TestDatabase.class)
class ChainDisabledTest {

    @Autowired ApplicationContext context;
    @Autowired ChainOutbox outbox;
    @Autowired JdbcClient jdbc;

    @Test
    void theChainIsOffByDefault() {
        assertEquals(0, context.getBeanNamesForType(ChainOutboxWorker.class).length, "no outbox consumer runs");
        assertEquals(0, context.getBeanNamesForType(BlockchainPort.class).length, "no adapter is needed");
        assertEquals(0, context.getBeanNamesForType(lunadust.server.wallet.Wallets.class).length, "wallet linking is off (#139)");
        assertFalse(outbox.enabled());
        assertFalse(outbox.enqueue("mint:off", BlockchainPort.Kind.MINT, Map.of("account", "1", "amount", 5)));
        assertEquals(0, jdbc.sql("SELECT count(*) FROM chain_outbox").query(Long.class).single(), "no intent is written");
    }
}
