# R-4 — Java game backend and Godot ↔ Java communication: research note

> Issue: [#13](https://github.com/TronkIshere/Luna-Dust/issues/13) `P1-BE-R4` · Studied 2026-11-22 · Area: [RESEARCH_AND_REFERENCE_PLAN.md §4 R-4](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-4-java-game-backend-and-godot--java-communication) · Template: [§3](../planning/RESEARCH_AND_REFERENCE_PLAN.md#3-research-record-template).
> **Status of this note:** research input only. Every "recommendation" below is an input to an ADR or to the architecture baseline ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`). **Nothing here is a decision.** ADR-01, ADR-05, ADR-06, ADR-07, ADR-08, ADR-09 and ADR-11 stay OPEN. ADR-01 and ADR-05 get **no recommendation** before E-07 results ([P1 plan §2](../planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#2-scope)); §6 lists considerations only.

## 0. Method and conventions

- **Sources:** the seven R-4 references marked **VERIFIED** in [§4](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-4-java-game-backend-and-godot--java-communication), at the commit listed there. R-4 has no Godot reference, so the Godot HTTP client side uses **godot-docs**, a VERIFIED R-1 reference ([§4 R-1](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-1-godot-architecture)), at its listed commit `0f8142bf7252`. All files were read read-only on 2026-11-22 through `gh api repos/OWNER/REPO/contents/PATH?ref=SHA`. No forks, issues or PRs on external projects.
- **Citation format:** `owner/repo@commit:path`, with the 12-character SHA from §4. No newer commit was used. Long Spring paths are shortened: `boot:` = `spring-projects/spring-boot@ebb5e11c70c5:documentation/spring-boot-docs/src/docs/antora/modules/`, `sec:` = `spring-projects/spring-security@e6c3aab332a7:docs/modules/ROOT/pages/`.
- **Licences:** six references are permissive (Apache-2.0, MIT). Flyway is used only in its Apache-2.0 open-source edition. **Lichess lila is AGPL-3.0 and study-only:** its design is described in prose and nothing from it is reproduced or paraphrased as code. For every reference, **no code is reproduced in this repository**. The note names APIs and describes structure. Adapting any permissive code later needs team approval and attribution (§1).
- **Files beyond the §4 starting set** (§2 allows this), all in the same verified repositories and commits: Fineract `fineract-core/src/main/java/org/apache/fineract/commands/service/SynchronousCommandProcessingService.java`, `…/commands/service/CommandSourceService.java`, `…/commands/domain/CommandSource.java`, `fineract-provider/build.gradle`. Testcontainers `modules/postgresql/src/main/java/org/testcontainers/postgresql/PostgreSQLContainer.java` (the replacement named by the deprecated class). Flyway `documentation/Reference/Environment Variables/Redgate Disable Telemetry Environment Variable.md`. godot-docs `classes/class_httprequest.rst`, `classes/class_json.rst`, `tutorials/networking/http_request_class.rst`, `tutorials/networking/ssl_certificates.rst`.
- **Nothing was run.** Every claim comes from reading source or docs at the listed commits. Measured behaviour is for E-10 and E-11.

## 1. Answers to the R-4 questions

Each answer cites at least one verified file. Details, "learn" and "do not copy" notes are in the per-reference records (§4).

| # | R-4 question | Answer (short) | Evidence |
|---|---|---|---|
| Q1 | Server architecture (modular monolith layout) | **Package by feature, not by layer.** Each domain package holds its own entity, controller, service and repository (`customer/`, `order/`). The application class sits in a root package above them so that component and entity scanning stay inside the project. Spring Boot points to Spring Modulith for enforcing domain module boundaries. XMage shows the opposite risk: one `MageServerImpl` facade with every remote action, and shared manager singletons reached through a `ManagerFactory`. For Luna Dust: one deployable, feature modules (`accounts`, `expeditions`, `ledger`, `content`, …), and a framework-free rules module (ADR-08 proposal). | `boot:reference/pages/using/structuring-your-code.adoc`; `magefree/mage@7fecba4e6f6c:Mage.Server/src/main/java/mage/server/MageServerImpl.java` |
| Q2 | Authentication and authorization | **Spring Security** is a servlet filter chain (`DelegatingFilterProxy` → `FilterChainProxy` → one or more `SecurityFilterChain`s). As an OAuth 2.0 **resource server** it reads `Authorization: Bearer`, checks the JWT signature, `exp`, `nbf` and `iss` (60 s default clock skew), and maps scopes to authorities. A single symmetric or asymmetric key can be trusted directly, so no external authorization server is needed for P1/P5 tests. Authorization: **every request must be authenticated by default**; rules apply in order and only the **first match** counts; end with `denyAll` for unknown paths. **Refresh-token rotation with reuse detection is not a resource-server feature**: it needs our own token store or an authorization server (ADR-11). XMage does session-id authentication with a custom password check and lockout, and silently ignores calls on an invalid session. | `sec:servlet/architecture.adoc`; `sec:servlet/oauth2/resource-server/jwt.adoc` ("Runtime Expectations", "Trusting a Single Symmetric Key", "Customizing Timestamp Validation"); `sec:servlet/authorization/authorize-http-requests.adoc`; `magefree/mage@7fecba4e6f6c:Mage.Server/src/main/java/mage/server/Session.java` |
| Q3 | Persistence and transaction management | Spring Boot auto-configures a **HikariCP** pool and offers four data-access styles side by side: `JdbcTemplate`/`JdbcClient` (plain SQL), Spring Data JDBC, **jOOQ** (`DSLContext`, code generation) and JPA/Hibernate. JPA's "Open EntityManager in View" is **on by default** in web apps and should be turned off. When Flyway is present, Hibernate waits for it, and `ddl-auto` defaults to `create-drop` only for embedded databases without a schema manager. **Flyway** takes a lock on its schema-history table, runs each migration in its own transaction when the database supports transactional DDL (PostgreSQL does), validates applied checksums before migrating, and refuses to mix transactional and non-transactional migrations in one group unless told to. A failed non-transactional migration is recorded and needs a manual restore. | `boot:reference/pages/data/sql.adoc` ("Supported Connection Pools", "Using JdbcClient", "Using jOOQ", "Open EntityManager in View"); `boot:how-to/pages/data-access.adoc`; `flyway/flyway@106acda188f7:flyway-core/src/main/java/org/flywaydb/core/internal/command/DbMigrate.java`, `…/core/Flyway.java`, `…/core/api/migration/JavaMigration.java` |
| Q4 | Idempotency keys, request deduplication, recovery after crashes | Fineract stores every command in a `m_portfolio_command_source` row: idempotency key (≤ 63 characters), status (`UNDER_PROCESSING`, `PROCESSED`, `ERROR`), result status code and serialised result. A repeated key returns the stored outcome (`PROCESSED`), reports "still processing", or reports the earlier failure. A **database uniqueness conflict** on insert detects concurrent duplicates. Two lessons: (1) Fineract writes the `UNDER_PROCESSING` row **before** the business transaction, in a separate write. A crash between the two leaves the key stuck in "processing" until someone intervenes. Luna Dust should write the key, the effect and the stored response **in one transaction**, so a crash rolls back all three. (2) When the client sends no key, Fineract **generates a random one on the server**, which deduplicates nothing across retries. Luna Dust keys must come from the client, or be the expedition `seq`. | `apache/fineract@f8f1da6042cf:fineract-core/src/main/java/org/apache/fineract/commands/service/IdempotencyKeyResolver.java`, `…/IdempotencyKeyGenerator.java`, `…/SynchronousCommandProcessingService.java`, `…/CommandSourceService.java`, `…/commands/domain/CommandSource.java` |
| Q5 | Effectively-once outcomes (not exactly-once delivery) | No reference claims exactly-once delivery. Each builds the outcome from three parts: **atomic commit** (database), **deduplication** by key or sequence (application), and **re-delivery of the stored result** (application). Fineract defers webhooks until **after commit** inside batch transactions, so a rolled-back command never announces itself. Lichess numbers every outbound event with a per-game **socket version** and asks the client to resync after an error. XMage rebuilds a per-player view on demand. The boundaries are in the guarantee table (§2). | `apache/fineract@f8f1da6042cf:…/SynchronousCommandProcessingService.java` (`afterCommit` hook); `lichess-org/lila@1f25f6ae9108:modules/round/src/main/RoundAsyncActor.scala`, `…/RoundSocket.scala` (described only); `magefree/mage@7fecba4e6f6c:Mage.Server/src/main/java/mage/server/game/GameSessionPlayer.java` |
| Q6 | Double-entry ledger design; inventory consistency | Fineract's `JournalEntry` is **one row per leg**: GL account, currency, a debit/credit type, a positive `amount` (precision 19, scale 6), and a shared `transaction_id` that groups the legs. Mistakes are corrected with a **reversal entry** linked by `reversal_id` plus a `reversed` flag, never by editing or deleting rows. The entity does not enforce that the legs sum to zero. That is application logic, so Luna Dust needs an explicit check in the transaction plus an invariant query in tests. **Inventory:** no verified reference models items. Apply the same rules: items are rows with a status and a version, changed only inside the settlement transaction, never deleted (TECHNICAL_ARCHITECTURE §5.3). This part is answered only by analogy and goes to E-10. | `apache/fineract@f8f1da6042cf:fineract-accounting/src/main/java/org/apache/fineract/accounting/journalentry/domain/JournalEntry.java`, `…/journalentry/service/JournalEntryWritePlatformService.java` |
| Q7 | Security and anti-cheat boundaries | Both game servers are **authoritative**. Clients send intents (a move, a target, a yes/no) and the server applies its own rules. XMage builds a separate `GameView` **per player**, so hidden information is filtered on the server. Lichess validates moves on the server, records client lag and "hold" statistics as cheat signals, and a cheat message ends the game with a server-decided "cheat" status. The client never reports a result. Spring Security supplies the outer boundary (authentication on every request, ordered authorization rules). The godot-docs warning applies to every client: anything embedded in the game, such as tokens or credentials, can be extracted. XMage shows what to avoid: a generated password returned in a message, and a code comment that game-changing commands may run off the game thread. | `magefree/mage@7fecba4e6f6c:Mage.Server/src/main/java/mage/server/game/GameSessionPlayer.java`, `…/game/GameController.java`, `…/Session.java`; `lichess-org/lila@1f25f6ae9108:modules/round/src/main/RoundAsyncActor.scala` (described only); `godotengine/godot-docs@0f8142bf7252:tutorials/networking/http_request_class.rst` (danger box) |
| Q8 | Integration testing with a real database | **Testcontainers** starts a real PostgreSQL in Docker. The container waits until the server logs "ready to accept connections" twice, with a 60 s timeout, and the JDBC base class then retries a test query until it connects (`startupTimeoutSeconds`/`connectTimeoutSeconds` default 120 s). Spring Boot wires the container in with **`@ServiceConnection`**, or with `@DynamicPropertySource` when needed, and warns that JUnit-managed container lifecycles can outlive a cached Spring context. Declaring containers as Spring beans avoids that. Caveats: the `org.testcontainers.containers.PostgreSQLContainer` listed in §4 is **deprecated** in favour of `org.testcontainers.postgresql.PostgreSQLContainer`; its default tag is the old `9.6.12`, so pin an image; and both classes start PostgreSQL with **`fsync=off`**, which makes crash-durability tests meaningless unless it is overridden (E-10). | `testcontainers/testcontainers-java@9f7ada889f53:modules/postgresql/src/main/java/org/testcontainers/containers/PostgreSQLContainer.java`, `…/org/testcontainers/postgresql/PostgreSQLContainer.java`, `modules/jdbc/src/main/java/org/testcontainers/containers/JdbcDatabaseContainer.java`, `core/src/main/java/org/testcontainers/containers/GenericContainer.java`; `boot:reference/pages/testing/testcontainers.adoc` |
| Q9 | Godot ↔ Java over HTTP: tokens, error models, timeouts, retries, reconnect and resume | Godot `HTTPRequest` is a **node**. It handles **one request at a time** (`ERR_BUSY` otherwise), its `timeout` **defaults to 0.0, meaning never**, and it reports transport failures as `RESULT_*` codes (`CANT_CONNECT`, `NO_RESPONSE`, `TIMEOUT`, `TLS_HANDSHAKE_ERROR`, …) separately from the HTTP status. Headers are a string array (`"Authorization: Bearer …"`). TLS uses the OS or bundled Mozilla CA list, and can be overridden in Project Settings for a self-signed dev certificate. **`JSON.parse_string` turns every number into a float**, so 64-bit IDs and amounts above 2^53 lose precision. Send them as strings, or keep them in range. **Retries:** the same command with the same `seq` or `Idempotency-Key`, after `RESULT_TIMEOUT`/`NO_RESPONSE`/5xx, never after 4xx except 401 (refresh and repeat once) and 409 (resync). **Errors:** one problem+json body with a stable code. 401/403 come from the security filter chain (`ExceptionTranslationFilter` → `AuthenticationEntryPoint`/`AccessDeniedHandler`) before any controller runs, so the error schema must be applied there too. **Resume:** the Lichess socket version and resync and the XMage `restoreSessionId` both point to "fetch the authoritative state and the last sequence, then continue", which is `GET /expeditions/active` in TECHNICAL_ARCHITECTURE §6. | `godotengine/godot-docs@0f8142bf7252:classes/class_httprequest.rst`, `…/classes/class_json.rst`, `…/tutorials/networking/http_request_class.rst`, `…/tutorials/networking/ssl_certificates.rst`; `sec:servlet/architecture.adoc` ("Handling Security Exceptions"); `lichess-org/lila@1f25f6ae9108:modules/round/src/main/RoundSocket.scala` (described only); `magefree/mage@7fecba4e6f6c:Mage.Server/src/main/java/mage/server/Session.java` |

## 2. Guarantee-boundary table (database vs. application vs. client)

What each layer guarantees for one mutating request, such as `POST /expeditions/{id}/commands {seq, command}` or a settlement. "Must not rely on" marks a common false assumption. Evidence is the reference that shows the mechanism. E-10/E-11 measure it.

| Concern | Database (PostgreSQL) guarantees | Application (Java service) must guarantee | Client (Godot) must guarantee | Must not rely on | Evidence | Tested by |
|---|---|---|---|---|---|---|
| Atomicity of an outcome | All writes in one transaction commit or none do. | Put the effect, the ledger legs, the dedup record and the stored response in **one** transaction. Fire side effects (notifications, hooks) only after commit. | Nothing. Treat "no response" as "unknown", never as "failed". | A separate pre-insert of the key outside the business transaction (stuck "processing" after a crash). | Fineract `SynchronousCommandProcessingService.java` (`afterCommit`), `CommandSourceService.java` (`saveInitial`) | E-10 (a) crash mid-transaction |
| Durability | A committed transaction survives a crash, **if** `fsync` is on. | Report success only after commit. | Nothing. | Testcontainers defaults (`fsync=off`) for crash tests. | Testcontainers `PostgreSQLContainer.java` (`FSYNC_OFF_OPTION`) | E-10 (a) crash between commit and response |
| Deduplication of retries | A **unique constraint** on (scope, key) or (expedition, seq) rejects the second insert, even under concurrency. | Look up the key first. On a hit, return the **stored response**. On a unique violation, re-read and return the stored response. Keys come from the client or the `seq`, never generated per request on the server. | Reuse the **same** key or `seq` for every retry of one intent. Generate a new key only for a new intent. | Server-generated keys. Exactly-once delivery. | Fineract `IdempotencyKeyResolver.java`, `IdempotencyKeyGenerator.java`, `CommandSourceService.java` (`isIdempotencyKeyConflict`) | E-10 (a) duplicate and concurrent duplicate; E-11 (a) |
| Ordering of commands | Row lock (`SELECT … FOR UPDATE`) on the expedition row serialises writers. | Hold the lock, check `seq = last_seq + 1`, apply the rules, append to the log, commit. A duplicate `seq` returns the stored result; a gap returns 409 with `last_seq`. | Send commands one at a time per expedition, in order (Godot `HTTPRequest` is single-flight anyway). | Thread-confinement alone (XMage TODO: game commands may run off the game thread). | XMage `GameController.java` (`sendPlayerAction` comment); Lichess `RoundAsyncActor.scala` (one actor per game, described only) | E-10 (a) concurrent duplicates |
| Ledger correctness | `CHECK` constraints on one row (amount > 0, valid type). Unique transaction IDs. | Legs of a transaction **sum to zero**. Balances never go negative. Corrections are reversal entries, never edits or deletes. | Display only. Never computes balances that are then sent to the server. | The database alone: a per-row `CHECK` cannot see the other legs. | Fineract `JournalEntry.java` (one row per leg, `reversal_id`, `reversed`) | E-10 (a) invariant query after every run |
| No hard deletes | Revoke `DELETE` on protected tables (a grant or a trigger). | Status changes only. | Nothing. | ORM cascades, or "clean" tooling against a real database. | Lichess `GameRepo.scala` deletes games (described only, a counter-example) | E-10 invariant query; review rule |
| Migrations | Transactional DDL rolls a failed migration back. | One Flyway run before the app serves traffic, validate on migrate, no out-of-order migrations, no mixed transactional and non-transactional groups. | Nothing. | Hibernate `ddl-auto` outside tests. | Flyway `DbMigrate.java`, `Flyway.java`; Boot `data-access.adoc` | Migrations run in every Testcontainers test |
| Authentication | Stores password hashes, refresh-token families and revocations. | Validate the access-token signature, `exp`/`nbf`/`iss`. Rotate refresh tokens; on reuse of a rotated token, revoke the family. Deny by default. | Keep tokens out of the export and logs. Refresh on 401 once, then repeat the request with the same idempotency key. | The resource server for refresh rotation (not provided). | Spring Security `jwt.adoc`, `authorize-http-requests.adoc` | E-11 (b) |
| Error contract | Nothing. | One problem+json schema with stable codes, including the 401/403 paths written by the security filter chain. | Branch on the code, not the message. Separate transport `RESULT_*` failures from HTTP errors. | Default framework error bodies. | Spring Security `architecture.adoc` ("Handling Security Exceptions"); godot-docs `class_httprequest.rst` (`RESULT_*`) | E-11 (d) |
| Timeouts and retries | Statement and lock timeouts bound how long a request can wait. | Idempotent handling makes retries safe. Rate limits per account/IP. | **Always** set `HTTPRequest.timeout` (the default 0.0 never times out). Retry with backoff on transport errors and 5xx only. | Godot defaults. | godot-docs `class_httprequest.rst` (`timeout`) | E-11 (a) |
| Resume after disconnect | Holds the authoritative state and `last_seq`. | `GET /expeditions/active` returns the state and `last_seq`. Outcomes never depend on the connection. | On reconnect, discard local predictions, load the state, continue from `last_seq + 1`. | Client-side caches as truth. | Lichess `RoundSocket.scala` (version + resync, described only); XMage `Session.java` (`restoreSessionId`) | E-11 (c) |
| Number precision | Exact integers (`bigint`, `numeric`). | Serialise IDs and large amounts as strings, or document a range below 2^53. | Never parse money or 64-bit IDs as JSON numbers. | `JSON.parse_string` numbers (floats). | godot-docs `class_json.rst` | E-11 (d) schema check |

## 3. Framework comparison (input to the ADR-08 tentative recommendation)

Only Spring Boot has VERIFIED references in §4. Quarkus, Micronaut and Javalin have none, so their cells say **not studied** instead of repeating marketing claims. That gap is itself an input: the comparison cannot be decided on evidence until those options get references or a spike.

| Criterion (from ADR-08 and R-4 questions) | Spring Boot | Quarkus / Micronaut | Lightweight HTTP library (e.g., Javalin) | Evidence |
|---|---|---|---|---|
| Authentication and authorization | Spring Security filter chain, JWT resource server, ordered request rules, deny-by-default | Not studied (no VERIFIED reference) | Not studied; would be hand-written (filters + a JWT library) | `sec:servlet/architecture.adoc`, `…/oauth2/resource-server/jwt.adoc`, `…/authorization/authorize-http-requests.adoc` |
| Data access fit for ledger and settlement (explicit SQL) | `JdbcClient`/`JdbcTemplate`, jOOQ (`DSLContext`) and JPA, side by side, HikariCP by default | Not studied | Any JDBC library, wired by hand | `boot:reference/pages/data/sql.adoc` |
| Migrations | Flyway auto-configured; Hibernate waits for it | Not studied | Flyway is framework-free (plain Java API) | `boot:how-to/pages/data-access.adoc`; `flyway/flyway@106acda188f7:flyway-core/src/main/java/org/flywaydb/core/Flyway.java` |
| Integration tests with real PostgreSQL | `@ServiceConnection`, `@DynamicPropertySource`, containers as beans | Not studied | Testcontainers is framework-free (plain JUnit) | `boot:reference/pages/testing/testcontainers.adoc`; `testcontainers/testcontainers-java@9f7ada889f53:…/GenericContainer.java` |
| Module structure | Package-by-feature guidance; Spring Modulith for enforced module boundaries | Not studied | No convention; structure is ours | `boot:reference/pages/using/structuring-your-code.adoc` |
| Idempotency and ledger precedent in a real Java system | Apache Fineract (financial ledger, command store with idempotency keys) runs on Spring Boot + Spring Data JPA (+ Liquibase) | None found | XMage uses no web framework (JBoss Remoting RPC, hand-written session layer) | `apache/fineract@f8f1da6042cf:fineract-provider/build.gradle`; `magefree/mage@7fecba4e6f6c:Mage.Server/src/main/java/mage/server/Session.java` (imports) |
| Startup time and memory (matters only if ADR-01 = A or C runs Java locally) | Not measured here. E-07 measures packaging and startup. | Not measured (the usual reason to consider them) | Not measured | E-07 (Packaging, Startup time) |
| Framework-free rules module (ADR-08 proposal) | Possible: rules as a plain Java module that the Spring app depends on | Not studied | Possible | ADR-08 structure proposal; XMage's game engine is separate from `Mage.Server` |

**Reading the table:** on the evidence available, Spring Boot is the only option that covers every R-4 need with verified documentation and a real ledger/idempotency precedent (Fineract). The alternatives are not shown to be worse; they are **unstudied**. This feeds REC-1.

## 4. Research records (RESEARCH_AND_REFERENCE_PLAN §3 template)

### 4.1 Spring Boot reference docs and guides

```
Reference: Spring Boot reference docs — https://github.com/spring-projects/spring-boot (site https://spring.io/guides)
Verified on 2026-11-22: Apache-2.0 / 2026-11-21 / main docs / ebb5e11c70c5
```

**Modules and files studied (actual paths):** `boot:reference/pages/using/structuring-your-code.adoc`, `boot:reference/pages/data/sql.adoc`, `boot:reference/pages/testing/testcontainers.adoc`, `boot:how-to/pages/data-access.adoc`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Package-by-feature layout under one root package | Feature modules (`expeditions/`, `ledger/`) map to the modular monolith; scanning stays inside the project | The sample puts controller, service and repository of a feature in one flat package. Ledger and settlement need an internal API boundary (Spring Modulith or package-private classes). |
| Four data-access styles (`JdbcClient`, Spring Data JDBC, jOOQ, JPA) | Explicit SQL (`JdbcClient` or jOOQ) keeps ledger and settlement statements visible and reviewable | The JPA defaults: Open EntityManager in View is on for web apps, and `ddl-auto` can create or drop schemas. Both must be off outside tests. |
| HikariCP chosen automatically | One pool, configured by properties | Unbounded defaults for a game server: pool size and timeouts must be set and measured (E-10). |
| Flyway ordering before Hibernate | Schema is always migrated before the app uses it | — |
| `@ServiceConnection` and containers as beans | Tests use the real PostgreSQL with no hand-written connection properties | JUnit-managed static containers with a cached Spring context (lifecycle mismatch the docs warn about). |

**Applicability to Luna Dust:** high, if ADR-08 picks Spring Boot. The data-access and testing patterns also apply without it (JDBC, Flyway and Testcontainers are framework-free).
**Recommended decision(s) → ADR-xx:** REC-1 (ADR-08), REC-2 (ADR-06), REC-7 (testing).
**Open doubts → experiment E-xx:** `JdbcClient` vs. jOOQ for the settlement transaction → **E-10**; pool and statement-timeout settings under concurrent duplicates → **E-10** (a).

### 4.2 Spring Security reference

```
Reference: Spring Security reference — https://github.com/spring-projects/spring-security (site https://docs.spring.io/spring-security/reference/)
Verified on 2026-11-22: Apache-2.0 / 2026-11-20 / main docs / e6c3aab332a7
```

**Modules and files studied (actual paths):** `sec:servlet/architecture.adoc`, `sec:servlet/oauth2/resource-server/jwt.adoc`, `sec:servlet/authorization/authorize-http-requests.adoc`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Filter chain (`DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain`) | Authentication and authorization run before any controller; custom filters (rate limit, request ID) have a defined slot | Adding filters as plain `@Bean`s also registers them with the servlet container, so they run twice (the docs' "Declaring Your Filter as a Bean" warning). |
| JWT resource server: signature, `exp`/`nbf`/`iss`, 60 s clock skew, scope → authority | Short-lived access tokens validated without a database lookup | Depending on a remote issuer at startup (the docs show how to decouple with a JWK Set URI or a local key). |
| Single symmetric or asymmetric key | Our own login service can sign tokens with a local key for P1/P5 | A shared symmetric secret embedded anywhere a client can read it. |
| `ExceptionTranslationFilter` → `AuthenticationEntryPoint` / `AccessDeniedHandler` | 401/403 are written here, so the problem+json format must be set here too | The default request cache (`HttpSessionRequestCache`: save the request in the HTTP session, replay it after login) is a browser pattern. A stateless API client should simply get 401. |
| Ordered request rules, first match wins, `anyRequest().authenticated()` by default | Deny by default; end with `denyAll` for unknown paths; prefer `permitAll` over `ignoring` | — |

**Applicability to Luna Dust:** high for access-token validation and authorization. Refresh-token rotation with reuse detection (TECHNICAL_ARCHITECTURE §6) is **not** covered by these pages: it is our own code or an authorization server.
**Recommended decision(s) → ADR-xx:** REC-5 (ADR-11), REC-6 (error contract, ADR-09/ADR-03 input).
**Open doubts → experiment E-xx:** refresh rotation and reuse detection end-to-end → **E-11** (b); 401/403 bodies match the problem+json schema → **E-11** (d).

### 4.3 Testcontainers for Java

```
Reference: Testcontainers for Java — https://github.com/testcontainers/testcontainers-java
Verified on 2026-11-22: MIT / 2026-11-19 / Java 17 toolchain / 9f7ada889f53
```

**Modules and files studied (actual paths):** `modules/postgresql/src/main/java/org/testcontainers/containers/PostgreSQLContainer.java`, `modules/postgresql/src/main/java/org/testcontainers/postgresql/PostgreSQLContainer.java`, `modules/jdbc/src/main/java/org/testcontainers/containers/JdbcDatabaseContainer.java`, `core/src/main/java/org/testcontainers/containers/GenericContainer.java`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Log-message wait strategy (ready message seen twice, 60 s) plus a JDBC test-query loop | Tests start only when PostgreSQL really accepts connections | — |
| `fsync=off` passed to every PostgreSQL container | Faster tests | **Not for crash tests.** With `fsync` off, a killed container can lose committed data, so an E-10 "crash between commit and response" result would be meaningless. Override the command or crash the JVM, not the database. |
| Default image tag `9.6.12`, deprecated no-arg constructor, deprecated package | Always pass an explicit image (`postgres:<major>`), use `org.testcontainers.postgresql.PostgreSQLContainer` | The deprecated class listed in §4. |
| `withInitScript`, `withReuse`, `withStartupAttempts`, `withLogConsumer` | Seed data, keep one container across a local run, capture DB logs on failure | `withReuse` for runs that inject failures: state leaks between runs. |

**Applicability to Luna Dust:** high for E-10 and the P5 server tests. Docker must be available on AM-1 (not checked here).
**Recommended decision(s) → ADR-xx:** REC-7 (testing approach; informs ADR-06).
**Open doubts → experiment E-xx:** how E-10 injects "crash mid-transaction" and "crash between commit and response" with durable storage → **E-10** (a).

### 4.4 Flyway (open-source edition)

```
Reference: Flyway — https://github.com/flyway/flyway
Verified on 2026-11-22: Apache-2.0 (open-source edition) / 2026-11-19 / Java 17 / 106acda188f7
```

**Modules and files studied (actual paths):** `flyway-core/src/main/java/org/flywaydb/core/Flyway.java`, `flyway-core/src/main/java/org/flywaydb/core/internal/command/DbMigrate.java`, `flyway-core/src/main/java/org/flywaydb/core/api/migration/JavaMigration.java`, `documentation/Reference/Environment Variables/Redgate Disable Telemetry Environment Variable.md`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Schema-history lock around each migration, or around the group | Two app instances starting together cannot migrate twice | — |
| One transaction per migration on databases with transactional DDL; failure → rollback | PostgreSQL migrations are all-or-nothing | `mixed` mode (transactional and non-transactional in one group). Non-transactional statements, such as `CREATE INDEX CONCURRENTLY`, go in their own migration. |
| Validate on migrate (checksums of applied migrations) | An edited, already-applied migration stops deployment | `outOfOrder` (the log itself says it "may not be reproducible"). |
| `JavaMigration` with checksum and `canExecuteInTransaction` | Data backfills in Java when SQL is not enough | — |
| Telemetry model around `migrate`/`clean`/`info` | Usage telemetry exists in the open-source core; `REDGATE_DISABLE_TELEMETRY` turns it off | Leaving telemetry on in CI or production without a team decision. `clean` near any real database. |

**Applicability to Luna Dust:** high. The real schema arrives with the first server milestone (TECHNICAL_ARCHITECTURE §5.3); migrations are numbered by the migration owner.
**Recommended decision(s) → ADR-xx:** REC-2 (ADR-06 migration tooling).
**Open doubts → experiment E-xx:** none for P1 beyond running the E-10 schema through Flyway → **E-10**.

### 4.5 XMage server

```
Reference: XMage server — https://github.com/magefree/mage
Verified on 2026-11-22: MIT / 2026-11-22 / Java 8 / 7fecba4e6f6c
```

**Modules and files studied (actual paths):** `Mage.Server/src/main/java/mage/server/MageServerImpl.java`, `…/Session.java`, `…/SessionManagerImpl.java`, `…/game/GameController.java`, `…/game/GameSessionPlayer.java`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Authoritative game controller; clients answer prompts (`sendPlayerBoolean`, `sendPlayerInteger`, target lists) | The server owns the rules; the client only supplies choices it was asked for | Answers are written straight into player objects with no sequence number, so a late or repeated answer cannot be told apart from a new one. |
| Per-player `GameView` built on the server | Hidden information never leaves the server | View caching across threads (the code comments describe `ConcurrentModificationException` workarounds). |
| Session restore (`restoreSessionId`) replaces the old connection | Resume = re-attach to the same authoritative game | Game state lives only in memory. A server restart loses games; Luna Dust state is in PostgreSQL. |
| `execute(actionName, sessionId, action)` wrapper checks the session and runs on an executor | One choke point for session checks | Invalid sessions are **silently ignored** (no error returned); game-changing actions may run off the game thread (a TODO in `sendPlayerAction`). |
| Account handling: password rules, lockout until a date, admin disconnect | Lockout and admin actions belong in the auth module | A generated password returned in a user message and e-mail; test mode skipping the password check. |
| Response idle timeout (auto-concede after 600 s) and per-player timers | Idle handling is a server-side rule | Auto-concede conflicts with Luna Dust's "no offline death" rule (TECHNICAL_ARCHITECTURE §7). |

**Applicability to Luna Dust:** medium. Good for turn-based authority and per-player views. Old Java target, RPC transport (JBoss Remoting), no persistence of game state.
**Recommended decision(s) → ADR-xx:** considerations for ADR-01 (§6); REC-6 (explicit errors).
**Open doubts → experiment E-xx:** resume semantics after disconnect → **E-11** (c).

### 4.6 Lichess server (lila) — study-only, AGPL-3.0

```
Reference: Lichess lila — https://github.com/lichess-org/lila
Verified on 2026-11-22: AGPL-3.0 (study-only) / 2026-11-22 / Scala 3, --release 21 / 1f25f6ae9108
```

**Modules and files studied (actual paths):** `modules/round/src/main/RoundAsyncActor.scala`, `modules/round/src/main/Finisher.scala`, `modules/round/src/main/RoundSocket.scala`, `modules/game/src/main/GameRepo.scala`. **Described in prose only; nothing reproduced.**

| Pattern (described) | Learn | Do not copy (and why) |
|---|---|---|
| One asynchronous actor per live game processes every message for that game in order | Per-game serialisation removes races between two moves of the same game; for Luna Dust the expedition row lock plays this role | The code itself (AGPL). An in-memory actor is not a durability boundary. |
| Every outbound event gets an incrementing per-game socket version; after an error the server tells the client to resync | Versioned events let a client detect a gap and resync instead of guessing; same role as `last_seq` | — |
| On shutdown, live games are saved and flushed and clocks get extra time | Plan graceful shutdown so players are not penalised by a deploy | — |
| Game end: the final state is saved, then the finish fields, then ratings and counters, as **separate** writes in sequence | Shows what Luna Dust must avoid: an end-of-game outcome spread over several writes can be partially applied after a crash | Multi-step settlement. Luna Dust settles in **one** transaction (TECHNICAL_ARCHITECTURE §7). |
| Diff-based document updates (`$set`/`$unset`), some unacknowledged writes, hard deletes of games | Write only what changed | Unacknowledged writes and hard deletes (both break Luna Dust invariants). MongoDB-specific. |
| Client lag and "hold" statistics recorded as cheat signals; a cheat message ends the game with a "cheat" status | Anti-cheat signals are collected and acted on server-side; the client never reports a result | — |

**Applicability to Luna Dust:** medium (ideas only). Strong on ordering and resync; a negative example for settlement atomicity.
**Recommended decision(s) → ADR-xx:** REC-3 (one-transaction settlement, ADR-07 part 2); considerations for ADR-01 (§6).
**Open doubts → experiment E-xx:** a gap or duplicate in `seq` after a disconnect → **E-11** (c).

### 4.7 Apache Fineract

```
Reference: Apache Fineract — https://github.com/apache/fineract
Verified on 2026-11-22: Apache-2.0 / 2026-11-22 (branch develop) / Java 25 toolchain / f8f1da6042cf
```

**Modules and files studied (actual paths):** `fineract-accounting/src/main/java/org/apache/fineract/accounting/journalentry/domain/JournalEntry.java`, `…/journalentry/service/JournalEntryWritePlatformService.java`, `fineract-core/src/main/java/org/apache/fineract/commands/service/IdempotencyKeyResolver.java`, `…/IdempotencyKeyGenerator.java`, `…/SynchronousCommandProcessingService.java`, `…/CommandSourceService.java`, `fineract-core/src/main/java/org/apache/fineract/commands/domain/CommandSource.java`, `fineract-provider/build.gradle`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Command store: key, status (`UNDER_PROCESSING`/`PROCESSED`/`ERROR`), result code, serialised result | Stored responses let a duplicate get the original answer | Key column scoped by action + entity name, not by account; Luna Dust scopes keys per account. |
| Uniqueness conflict on insert → "still processing" | The database settles concurrent duplicates | The `UNDER_PROCESSING` row is written **before** and **outside** the business transaction, so a crash in between leaves a stuck key. |
| Server-generated UUID when the client sends no key | — | Deduplicates nothing across client retries. Luna Dust requires a client key or `seq`. |
| Recoverable errors re-keyed (`<key>_RE<id>`) so a retry can run again | Some failures (lock timeouts, serialisation failures) should free the key | The re-keying scheme itself; simpler with one transaction (rollback frees the key). |
| Hooks deferred to `afterCommit` inside batch transactions | No notification for a rolled-back outcome | — |
| Journal entry: one row per leg, debit/credit type, positive `numeric(19,6)` amount, `transaction_id`, `reversal_id`/`reversed` | Double-entry with reversals instead of edits; exact decimal amounts | Decimal scale 6 and multi-currency: Luna Dust has one integer currency (C-2), so `bigint` minor units are simpler. The sum-to-zero rule is not in the entity. |

**Applicability to Luna Dust:** high for ideas (ledger shape, command store, after-commit hooks). Enterprise-scale: take patterns only.
**Recommended decision(s) → ADR-xx:** REC-3 (ADR-07 part 2), REC-4 (ADR-06 ledger).
**Open doubts → experiment E-xx:** one-transaction key + effect vs. pre-inserted key under all four failure types → **E-10** (a), (b); sum-to-zero enforcement → **E-10** (a).

### 4.8 Godot documentation — networking (VERIFIED R-1 reference, used for the client side)

```
Reference: Godot documentation — https://github.com/godotengine/godot-docs (site https://docs.godotengine.org)
Verified on 2026-11-22: CC BY 3.0 / 2026-11-22 / Godot 4.x master docs / 0f8142bf7252
```

**Modules and files studied (actual paths):** `classes/class_httprequest.rst`, `classes/class_json.rst`, `tutorials/networking/http_request_class.rst`, `tutorials/networking/ssl_certificates.rst`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| `HTTPRequest` node, `request_completed(result, response_code, headers, body)` | Transport result and HTTP status are separate; both must be handled | The tutorial's direct `json["name"]` access with no error check. |
| One request per node at a time (`ERR_BUSY`) | A client API wrapper owns a queue (or one node per call) | Firing a new request while one is in flight. |
| `timeout` default `0.0` (never) | Every call sets a timeout | The default. |
| JSON numbers parsed as floats | IDs and amounts as strings, or range-limited integers | Parsing money or 64-bit IDs as JSON numbers. |
| TLS via OS / bundled Mozilla CA; override bundle in Project Settings | A self-signed dev certificate is possible without disabling verification | Shipping an "unsafe" TLS client. |
| "Anything embedded can be extracted" warning | No secrets in the export; tokens only from login | Embedding API keys or DB credentials. |

**Applicability to Luna Dust:** high for E-11 and any online play (ADR-09).
**Recommended decision(s) → ADR-xx:** REC-6 (ADR-09).
**Open doubts → experiment E-xx:** single-flight queue + timeout + retry with the same key → **E-11** (a); number encoding in the error and command schemas → **E-11** (d).

## 5. Recommendations (input, not decisions)

| # | Recommendation (proposal) | Maps to | Evidence |
|---|---|---|---|
| REC-1 | **Tentative ADR-08 input: Spring Boot**, as a modular monolith with package-by-feature modules and a framework-free rules module. It is the only option with verified coverage of security, data access, migrations and real-database tests, plus a real ledger/idempotency precedent. Before the final ADR-08 (P5), give Quarkus/Micronaut/Javalin VERIFIED references or a small spike; they are unstudied, not rejected. | ADR-08 (tentative at #37, final at #79) | §3; 4.1, 4.2, 4.7 |
| REC-2 | **Explicit SQL for ledger, settlement and command paths** (`JdbcClient` or jOOQ); JPA optional elsewhere with Open-in-View off and `ddl-auto` off. **Flyway open-source edition** with validate-on-migrate, no out-of-order, no mixed groups, telemetry disabled by environment variable. | ADR-06 | 4.1, 4.4 |
| REC-3 | **One transaction per outcome:** dedup record (unique key or `(expedition_id, seq)`), effect, ledger legs and stored response commit together; side effects after commit. Keys come from the client (or are the `seq`), scoped per account; never server-generated. | ADR-07 part 2, ADR-06 | §2; 4.6, 4.7 |
| REC-4 | **Ledger shape:** one row per leg, signed or debit/credit, integer minor units (`bigint`), grouped by a transaction ID; corrections only by reversal entries; sum-to-zero and non-negative balances checked inside the transaction **and** by an invariant query in every test run; `DELETE` revoked on protected tables. | ADR-06 | §2; 4.7 |
| REC-5 | **Auth split:** short-lived JWT access tokens validated by the resource server (signature, `exp`/`nbf`/`iss`, deny by default); refresh tokens as **opaque rows** in PostgreSQL with family IDs, rotation and reuse detection (our code, or an authorization server if ADR-11 picks OIDC). | ADR-11 | 4.2 |
| REC-6 | **Client/server error and retry contract:** one problem+json schema with stable codes, also on 401/403 paths; the Godot client wraps `HTTPRequest` in a single-flight queue, always sets a timeout, retries only transport errors and 5xx with the same key, refreshes once on 401, resyncs on 409; IDs and amounts as strings. Resume = `GET /expeditions/active` → continue from `last_seq + 1`. | ADR-09, input to ADR-03 (#32) | §2; 4.2, 4.5, 4.6, 4.8 |
| REC-7 | **Integration tests on real PostgreSQL via Testcontainers** with a pinned image and the non-deprecated class; crash tests keep `fsync` on, or crash the JVM rather than the database. | Architecture baseline (#37); ADR-06 evidence | 4.3 |

## 6. ADR-01 and ADR-05: considerations only (no recommendation before E-07)

Per [P1 plan §2](../planning/phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#2-scope), these are facts for E-07 and the decision owners, not a preference.

- **Both studied game servers execute the rules on the server** (XMage, Lichess). Clients send intents and receive per-player views or versioned events. That matches the shape of option A/C. No studied reference runs rules on the client with server re-validation (option B), so R-4 gives **no evidence for or against B**. E-07 must supply it.
- **Every option needs the same backend guarantees** (§2): sequence numbers, idempotent handling, one-transaction settlement. Under B, the server must still re-execute or validate before persisting, so the backend rules code exists under every option. Only its role differs.
- **Hidden information** (XMage per-player views) is simplest when the server owns the state. Under B, the client holds more state, and E-05 and the E-07 security note must cover what it can reveal.
- **Local transport for the prototype (ADR-05/ADR-09 local):** the HTTP patterns in §2 apply to a local Java process too (timeouts, single-flight, error schema). Their cost on latency, packaging and startup is measured by E-07, not estimated here.
- **Framework weight matters only if a JVM runs on the player's machine** (A/C prototype). The startup and size differences between frameworks were not studied (§3) and are measured in E-07.

## 7. Open doubts → experiments

| Doubt | Experiment | Criterion |
|---|---|---|
| Does one-transaction key + effect + stored response give 0 duplicates and 0 partial writes under all four failure types, and how does it compare with Fineract's pre-inserted `UNDER_PROCESSING` row? | [E-10](../planning/RESEARCH_AND_REFERENCE_PLAN.md#53-java-backend-experiments-p1-generic-not-game-economy) | (a), (b) |
| How to inject "crash mid-transaction" and "crash between commit and response" with durable storage, given Testcontainers' `fsync=off` | E-10 | (a) (method; LIMITATION if not achievable) |
| Concurrent duplicates: unique-violation handling vs. row lock on the expedition; isolation level (READ COMMITTED vs. SERIALIZABLE) for non-negative balances | E-10 | (a) |
| Enforcing "legs sum to zero": application check vs. a deferred constraint trigger | E-10 | (a) invariant query |
| Inventory consistency (no verified reference): item status + version changed only in the settlement transaction | E-10 | (a) invariant query |
| Writing the guarantee-boundary note from measured behaviour (this §2 is the hypothesis) | E-10 | (b) |
| Retry after the response is dropped post-commit, with a single-flight Godot queue and the same key | [E-11](../planning/RESEARCH_AND_REFERENCE_PLAN.md#53-java-backend-experiments-p1-generic-not-game-economy) | (a) |
| Refresh rotation and reuse detection with transparent refresh on 401 (no resource-server support) | E-11 | (b) |
| Resume after random disconnects: client state hash equals server state from `GET /expeditions/active` | E-11 | (c) |
| Every error, including 401/403 from the security filter chain and transport-level failures, matches one schema; IDs and amounts survive Godot JSON parsing | E-11 | (d) |
| Framework startup and size if Java runs locally | E-07 (via ADR-01/05) | Packaging, Startup time |

## 8. Limitations

- Quarkus, Micronaut and Javalin have no VERIFIED reference; the framework comparison (§3) is one-sided by necessity.
- No reference models game inventory; Q6's inventory part is by analogy only.
- Fineract's database migrations (Liquibase) were not read, so the uniqueness constraint behind `isIdempotencyKeyConflict` is inferred from the exception handling, not seen in DDL.
- XMage's password hashing (`AuthorizedUser`) and Lichess's move validation (`chess` library) were outside the read set.
- Spring Boot's problem-details support and Spring Security's refresh-token or authorization-server pages were not in the §4 paths and were not read; REC-5/REC-6 do not depend on them.
- Docker availability on AM-1 for Testcontainers was not checked.
- Nothing was run: all behaviour claims are from source and docs at the listed commits, and are hypotheses for E-10/E-11.
