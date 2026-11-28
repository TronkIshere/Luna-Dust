# Canto I release operations

The release owner approves promotion and rollback. The on-call operator owns incident triage and recovery. The database operator owns PostgreSQL backup policy and restore execution.

## Prepare staging and production

1. Configure branch-restricted GitHub environments named `staging` and `production` with dedicated Linux Docker Compose runners carrying the matching label. Restrict runner access to the trusted release workflow and require a production environment reviewer. Keep staging and production runners, credentials and databases separate.
2. Set the environment secrets `LUNA_DB_URL`, `LUNA_DB_USER`, `LUNA_DB_PASSWORD` and `LUNA_JWT_SECRET`. Use a managed PostgreSQL connection with certificate verification (`sslmode=verify-full`) and a stable JWT secret. Give the private registry package access to this repository.
3. Configure the TLS reverse proxy to route public API traffic to localhost port 8080 and deny public `/actuator/**`. The scraper and readiness probe use port 8081 on the deployment host. Keep both bound to loopback. The TLS proxy must replace incoming forwarding headers with the verified client IP and HTTPS scheme. Set the deployment environment variable `LUNA_TRUSTED_PROXY_PEERS` to the exact proxy peer addresses seen by the application (a comma-separated list of CIDRs such as a single /32 or /128). With no configured peer, the service keys login lockout by the socket address. On production-like staging, verify that the public TLS route attributes the client correctly and denies actuator traffic before promoting. Configure the Prometheus job `luna` to scrape `127.0.0.1:8081` at `/actuator/prometheus`, load [the rules](../server/ops/alerts.yml) and route critical notifications to the on-call receiver via Alertmanager.
4. Enable managed PostgreSQL continuous WAL archiving and automated backups with a proposed minimum retention of seven days. Confirm the earliest and latest restorable time with the provider and record the agreed retention, recovery point objective and recovery time objective in the release evidence.

## Deploy and roll back

- Record the current known-good image digest and database recovery window before dispatching **Release operations** from `master`. Verify staging readiness, a test-account expedition and settlement, and the metrics/alert route. To promote, select `production` and enter the full digest from that staging run in `staging_digest`. The reviewer checks it against the successful staging run before approving. Record the digest and workflow run for each deployment. Staging gates on Maven verification and alert rule tests. Both targets check database-backed readiness.
- If readiness or smoke fails, stop promotion and inspect the container logs and database health. If the previous image supports any applied Flyway migrations, set `LUNA_RELEASE_IMAGE` to the known-good digest in a protected shell with the environment's service secrets and registry access. Run `docker compose -p luna-release -f server/compose.release.yml up -d --pull always`, then recheck readiness and the test-account flow.
- If schema compatibility is uncertain, keep traffic paused and assess a forward fix. A production database cutover to a recovered point requires the release owner's approval and explicit accounting for writes after that recovery point.

## Point-in-time recovery drill

1. Use a staging database with synthetic accounts. Record the source, starting service digest, last successful backup and recovery window in UTC. Complete a test expedition and record its settlement, ledger balance and Chronicle entry or item burn if the run produced one.
2. Record a UTC target inside the managed recovery window after the first settlement. Complete a distinct second test expedition after that target and wait for WAL coverage to advance past it.
3. Use the provider's point-in-time restore operation to create a **new, isolated** database at the target. Start the same release image in an isolated environment using new database credentials and verify database-backed readiness.
4. Verify that the first settlement and its ledger entries are present exactly once and that the later settlement is absent. Reconnect the first account and retry the final command with its original request ID. Check the original receipt and unchanged ledger balance.
5. Record target time, actual recovery duration, readiness result, reconciliation results and sanitized evidence links in #121. Remove the isolated drill environment after collecting evidence.

## Alert drill and incident response

- **Critical:** settlement pending for more than 30 seconds for a minute, API 5xx ratio above 5% for five minutes, loss of metrics, or suspected ledger corruption. Page on-call, notify the release owner, pause rollout, and record UTC timestamps, symptoms, digest, impact and mitigation. Settlement is transactional in this release. The backlog signal counts time spent in active settlement transactions through commit or rollback. Clients can retry failed commands with their original request IDs.
- **Degraded:** contained symptoms below critical thresholds. Open an incident record and monitor for escalation. Escalate if impact grows or authoritative data is at risk.
- In isolated staging, verify active notification and subsequent resolution at the receiver using the two alert conditions. [Promtool fixtures](../server/ops/alerts.test.yml) cover thresholds and firing delays with synthetic samples. Record separate evidence for the receiver drill.
- Check readiness, logs, PostgreSQL connectivity and locks, then reconcile settlement and ledger before restoring traffic. Use audited application operations for changes. Limit incident updates to impact, mitigation and timing. Keep credentials and player data out of shared incident records.
