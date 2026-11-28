# P7 security delta review

[#118](https://github.com/TronkIshere/Luna-Dust/issues/118) · 2026-11-28 ICT · Base `a4435d7c6cc15c520a24788c015ebdfa6a122285`

## Scope and test plan

Compare the existing security acceptance evidence against the base. Reuse applicable evidence for unchanged boundaries. Check the new routes and release configuration by inspection, verify the packaged Maven dependencies by exact version and retain the advisory results. Run focused local PostgreSQL checks for the changed trust boundaries. Document release-environment requirements separately from local checks.

### Threat model delta

- **Players → backend.** Preserve bearer authentication and per-account or per-party authority for trade, co-op, bounty, recovery and pack-aware play. Treat operations that write to the inventory or ledger as server-authoritative and verify retry behavior against the accepted evidence.
- **Administrators → World Director.** Restrict modifier writes to the admin role and audit their effects transactionally. Serialize writes so a revision identifies one definition across requests.
- **Client → ingress → backend.** Terminate TLS at the reverse proxy, trust forwarding from explicitly authorized peers, and restrict the management listener to the deployment host.

## Evidence reused

| Surface | Accepted evidence | Coverage used |
|---|---|---|
| Authentication and sessions | [#84 / PR #250](https://github.com/TronkIshere/Luna-Dust/pull/250) | Argon2id, JWT validation, rotating refresh, lockout and identity tests |
| Persistence | [#85 / PR #251](https://github.com/TronkIshere/Luna-Dust/pull/251), [#94 / PR #273](https://github.com/TronkIshere/Luna-Dust/pull/273), [P5 QA](P5_ONLINE_QA.md) | Idempotency, transaction retries, recovery, authorization and limited views |
| Admin and World Director | [#87 / PR #253](https://github.com/TronkIshere/Luna-Dust/pull/253), [#111 / PR #345](https://github.com/TronkIshere/Luna-Dust/pull/345) | Admin authorization, audit rows, modifier validation and snapshot pinning. The #111 handoff records a remaining revision-write race. |
| Trade, co-op and recovery | [#308 / PR #361](https://github.com/TronkIshere/Luna-Dust/pull/361), [#309 / PR #366](https://github.com/TronkIshere/Luna-Dust/pull/366), [#290 / PR #373](https://github.com/TronkIshere/Luna-Dust/pull/373), [#310 / PR #374](https://github.com/TronkIshere/Luna-Dust/pull/374) | Participant authority, private trade views, atomic ownership changes and eligibility |
| Pack and deployment | [#114 / PR #377](https://github.com/TronkIshere/Luna-Dust/pull/377), [#121 / PR #368](https://github.com/TronkIshere/Luna-Dust/pull/368) | Activation and old client behavior, release Compose isolation, alert rules and recovery drill |

## Delta results

| Check | Observation | Status |
|---|---|---|
| Runtime dependency advisories | Extracted `BOOT-INF/lib` from the existing backend package and resolved 81 third-party Maven coordinates. A version-exact [OSV batch query](https://google.github.io/osv.dev/post-v1-querybatch/) reported four advisories on the packaged `bcprov-jdk15to18:1.83`. The same build has `bcprov-jdk18on:1.87` as a direct dependency. | Removed the duplicate transitive provider. The rebuilt artifact resolved 80 published Maven coordinates and returned zero OSV matches. `bcprov-jdk18on:1.87` is the sole packaged provider. |
| Admin World Director revision writes | The accepted #111 handoff identified a race in the revision check. Source inspection confirmed the check and insert are separate operations within a transaction and concurrent writers are not serialized. | Serialized administrative modifier writes with a PostgreSQL transaction lock that permits reads. The existing WorldState and audit cases passed against PostgreSQL 18.7. |
| New authorization | The bearer filter requires authentication for new player endpoints. Admin routes remain role-gated. Existing trade, co-op, fallen-gear, bounty and content acceptance cover their authority checks. The test transport endpoints are conditional and their environment flag is absent from the release Compose. | Base source inspected. Reused the historical authorization and ownership evidence and ran the targeted auth, wallet, disabled-chain and admin checks with the changed package. |
| Release exposure | Compose binds application port 8080 and management port 8081 to host loopback. The runbook requires TLS termination and denies public actuator traffic. Authentication currently keys per-account lockout on the socket peer address. | Configured Tomcat to use forwarding only from explicit trusted peers, with a default that trusts none. The local TLS proxy fixture returned 404 on its management path and verified both socket and trusted-proxy audit attribution. Actual external ingress and TLS configuration are deployment checks for the environment owner. |

### Baseline dependency scan

The baseline executable jar SHA-256 was `8f766d9c5be641dc9ef020bf5110d0ebd16bb92ebda6642068cf7ebc80692a3b`. Runtime jar coordinates came from matching nested jar hashes against the Maven cache. The Spring Boot repackage tool identity came from its manifest. Project modules `runtime` and `rules` were excluded from the third-party scan. JDK/container packages and test-only dependencies are outside this application package inventory.

- [CVE-2025-14813](https://github.com/advisories/GHSA-574f-3g2m-x479) and [CVE-2026-8763](https://github.com/advisories/GHSA-9pwp-9qqc-pr26) are Critical in GitHub Advisory Database.
- [CVE-2026-0636](https://github.com/advisories/GHSA-c3fc-8qff-9hwx) and [CVE-2026-13506](https://github.com/advisories/GHSA-qp49-qgx5-5m26) were also flagged.
- Measured package presence and removal. No application reachability assumption was required for the removal.

## Executed delta evidence

- `server/mvnw.cmd -B -ntp -f server/pom.xml verify -Dtest=IdentityTest,AuditTest,WorldStateTest,WalletTest,SolanaFailureTest,SolanaEndpointTest,ChainDisabledTest -Dsurefire.failIfNoSpecifiedTests=false` passed 25 tests with zero failures, errors or skips in the isolated build. This covered both packaged-provider consumers without on-chain activity.
- Docker Compose configuration resolved the release defaults and the local TLS fixture completed two bounded runs against the rebuilt jar and PostgreSQL 18.7. Both verified login and management-path denial. The login audit kept the socket address with an empty allowlist and used the fixture's verified client address with the sole proxy peer allowlisted.
- The current release workflow reports zero runs. The local evidence covers repository-owned settings and behavior. The external TLS deployment, actual proxy peer list and scraper restrictiveness remain deployment checks.

## Acceptance evidence

| Criterion | Evidence |
|---|---|
| No open critical/high findings in scope | Removed the only package with Critical advisories and rescanned the rebuilt application. Reviewed the source delta and its existing tested boundaries. No externally deployed TLS path was evaluated. |
| Dependency scan clean or exceptions documented | 80 shipped Maven coordinates, 0 OSV matches in the rebuilt package. The application package inventory excludes the JDK, base image and test-only dependencies. |
| Test plan, results and evidence | Scope and executed results above, plus the [GitHub checkpoint](https://github.com/TronkIshere/Luna-Dust/issues/118#issuecomment-7235661163). |
