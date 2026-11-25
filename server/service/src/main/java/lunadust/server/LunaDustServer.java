package lunadust.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Root of the modular monolith (ADR-08); feature modules live in sub-packages of lunadust.server. */
@SpringBootApplication
public class LunaDustServer {

    public static void main(String[] args) {
        SpringApplication.run(LunaDustServer.class, args);
    }
}
