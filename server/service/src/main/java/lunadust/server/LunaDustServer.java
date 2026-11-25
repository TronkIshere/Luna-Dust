package lunadust.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Root of the modular monolith (ADR-08); feature modules live in sub-packages of lunadust.server. */
@SpringBootApplication
@EnableScheduling  // idempotency retention cleanup (#85)
public class LunaDustServer {

    public static void main(String[] args) {
        SpringApplication.run(LunaDustServer.class, args);
    }
}
