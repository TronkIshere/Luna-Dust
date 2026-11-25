package lunadust.server;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Test environment: real PostgreSQL for integration tests (R-4 REC-7): pinned image, container as a bean so it follows the cached context. */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabase {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:18.7");
    }

    /** A random JWT key per test run: the service refuses to start without one. */
    @Bean
    DynamicPropertyRegistrar testSecrets() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return registry -> registry.add("luna.identity.jwt-secret", () -> Base64.getEncoder().encodeToString(key));
    }
}
