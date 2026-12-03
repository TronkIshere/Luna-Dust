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

## Devnet pilot (P14)

Controlled devnet operation of the service, its outbox worker and PostgreSQL ([evidence](planning/phases/evidence/P14_OPS_PILOT.md)). Devnet test assets only.

**Start and restart.** Build the jar, set `LUNA_DB_PASSWORD`, `LUNA_JWT_SECRET` and `LUNA_KEYS_DIR` in a protected env file, then `docker compose --env-file <file> -f server/compose.devnet.yml up -d --build`. Both containers use `restart: unless-stopped`. The database lives in the `devnet-db` volume; outbox rows keep the signed transaction bytes and signature before sending, so a restarted worker resends the same transaction instead of signing a new one. Never run `down -v` on a pilot that holds real test history.

**Health.** `/actuator/health/readiness` includes `db` and `chain`. `chain` is `UP` when every reachable endpoint reports the devnet genesis and the program and mint exist; `DEGRADED` (HTTP 200, still ready) when no RPC endpoint answers, so wallet-free play continues and intents wait; `OUT_OF_SERVICE` (HTTP 503) when an endpoint serves another cluster or the program or mint is missing. A database failure is `DOWN` (unavailable). A non-devnet or unapproved endpoint, or a remote endpoint without `LUNA_CHAIN_SOLANA_EXPECTED_GENESIS`, stops startup.

**Keys and roles.**
- Three separate keys, all outside the repository: the upgrade authority (deploys and upgrades `luna_assets`), the admin (`set_config`, `set_paused`, `retire_item`) and the service signer (export, release, settle, character records, test mints).
- Only the service signer is mounted into the container (`/keys`, read-only). Keep the upgrade and admin files offline and back them up encrypted.
- Rotate the service signer: create a new key, fund it, run `set_config` with the admin key naming the new service, change `LUNA_SERVICE_KEYPAIR`, restart, then drain the old key. Outbox rows already signed by the old key still finalize or expire normally.
- If a key may be exposed: pause with the admin key (`set_paused true`), rotate, reconcile, then unpause.

**Treasury and faucet limits.** Keep the service signer between 0.5 and 2 devnet SOL (rent for records and fees); top up from the faucet or from the upgrade key, never from player wallets. Test mints in the pilot are at most 10 tLD per operation and are written to the outbox like any other intent. The P9 conversion stays at 100,000 lamports per tLD.

**RPC fallback.** `LUNA_SOLANA_FALLBACK_RPC` takes a comma-separated list of HTTPS devnet providers. A fallback is used only when the earlier endpoint is unreachable, and each one must return the devnet genesis before its first call; a provider serving another cluster is refused and turns `chain` to `OUT_OF_SERVICE`.

**Alerts** (`server/ops/alerts.yml`): `LunaChainOutboxStale` (warning) when an unfinished chain intent is older than 10 minutes for 5 minutes: check RPC health, then the intent's signature on the explorer before any manual action. `LunaChainReconciliationDrift` (critical) when the latest reconciliation report has mismatches: custody writes are already frozen (`bridge_reconciliation`); investigate the report, resolve with audited admin actions, and run reconciliation again.

**Backup and restore.** Back up the `devnet-db` volume with `pg_dump` before every upgrade and daily during a pilot. Restoring a database does not undo devnet transactions: after a restore, run reconciliation, then resolve each committed operation with its recovery action from the [program design](planning/phases/P14_PROGRAM_DESIGN.md#2-operation-ledger-before--after) (resend the stored signature, release, refund by expiry, or quarantine).

**Program upgrade and rollback.** Pause with the admin key, `solana program deploy` with the upgrade key, verify the IDL hash, unpause. To stop the pilot, pause and stop the service; reads stay available and listings and orders can still be cancelled or expired on chain.

## Legacy migration (P14 MIG-01)

Moves legacy P9 weapon assets onto `luna_assets` records ([evidence](planning/phases/evidence/P14_MIGRATION.md), [design §5 and §8](planning/phases/P14_PROGRAM_DESIGN.md#8-migration-ledger-and-deploy--rollback)). Endpoints are `ROLE_ADMIN` and audited.

**Cutover order.**
1. Dry run: `GET /admin/chain/migration/ledger`. One row per legacy address (item, withdrawal, asset, observed owner, legacy custody address, open listing, LD obligation, disposition, reason); every run is stored in `migration_runs`. Repeat until `blocking` is 0: resolve each `quarantine` row (unmatched holder, moved legacy custody, additional playable copy) and wait for any legacy mint that is not final.
2. Freeze legacy writes: set `LUNA_CHAIN_LEGACYWRITES=false` (`luna.chain.legacy-writes`) and restart. Withdraw, list, prepare-deposit and prepare-buy on `/bridge/v1` answer `bridge_migrating`. Reads stay available, and so do recoveries for obligations that already finalized: a finalized legacy deposit, a finalized legacy sale, a finalized tLD conversion and cancelling a listing.
3. `POST /admin/chain/migration/cutover`. It refuses while legacy writes are open, and aborts with no change when the dry run has a blocking row (`migration_aborted`; the report is stored). Otherwise, in one database transaction, it closes open legacy listings and queues one `register_legacy` per withdrawn address. A parked (deposited) address is never imported.
4. Wait until every import operation is `applied` from its `LegacyRegistered` receipt.
5. `POST /admin/chain/migration/reconcile`. The outcome must be `ok`: all imports applied, the same legacy address count, unchanged treasury balance, no open legacy listing, and no quarantine row. If any of these fails, the outcome is `aborted` and the problems are listed. Do not reopen exports until it is `ok`.

**Policy for claims that no longer apply.**
- A deposited P9 asset sits in a memo-PDA address that no key or program can move. It stays traceable in `weapon_withdrawals` and the ledger as `historical`, never playable, and is never re-minted.
- A legacy listing escrowed nothing. It is cancelled at cutover, and the seller lists again in the new market.
- A legacy deposit signed before the freeze can still land after the import. It is honoured: the item returns to the game and stays playable. Its record names an asset that is now parked, and `retire_item` only burns from program custody, so the record is quarantined and that item can no longer be exported. Re-export is the claim that no longer applies here.
- Nothing is ever transferred out of a player's wallet, and no replacement asset is minted by the migration.

**Rollback.**
1. Pause the program with the admin key (`set_paused true`).
2. Set `LUNA_CHAIN_SOLANA_ASSETS_PROGRAM` empty, which disables custody and indexing, and `LUNA_CHAIN_LEGACYWRITES=true`, which restores the legacy entry points. Then restart.
3. Reads stay available from both old and new tables.

Restoring a database backup does not undo devnet transactions. After a restore, run the indexer (it replays receipts from its cursor) and reconcile. Then resolve each committed operation with its recovery action:

| Committed operation | Recovery action |
|---|---|
| `register_legacy` finalized | The record stays; the asset is still at the holder's wallet. A later import or return uses it. |
| `export_item` / `release_item` signed, unknown | Resend the stored signature; if it expired with no asset change, resend the same operation. |
| `return_item` finalized, not applied | The indexer applies it from the receipt; if the destination cannot take the item, it waits (`finalized_not_applied`). |
| Receipt that matches no operation | `quarantine`; the item stays locked until an audited admin resolution. |
| Legacy deposit, sale or conversion finalized | Its legacy endpoint stays open for the recovery in every mode. |

