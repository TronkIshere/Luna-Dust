# Development Environment

> Issue: [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02` · Phase P0 · Context: [ISSUE-0004.md](planning/issue-context/ISSUE-0004.md)
> Local development only. This guide sets up the tools P1 experiments need and the P5 backend service with its local staging (§4.7). It contains no hosted deployment or production configuration.

## 1. Scope and constraints

- **Tools:** Godot 4.x (client engine, C-5), a Java LTS JDK (backend language, C-13), PostgreSQL in Docker, and the Solana CLI with a local test validator.
- **Not decided here:**
  - **Java framework and build tool:** decided by [ADR-08](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-08-decision-and-evidence): Spring Boot and Maven. The hello-world check and the prototype runtime still use only `javac`/`java`; the backend service builds with the Maven Wrapper (§4.7).
  - **Godot client language:** ADR-02. Only the **standard** Godot edition is installed. The .NET edition is installed only if the ADR-02 evaluation (#31) asks for it.
- **Blockchain boundary:**
  - Solana is used only through a **local** `solana-test-validator`, for P1 spikes.
  - No mainnet or devnet configuration, keypair or funds.
  - Do not run `solana-keygen new`, `solana airdrop`, or `solana config set --url` with any value other than `localhost`.
- **Machines to verify:** set by the team record in [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) (`P0-DEC-01`, OQ-32). Until #1 is accepted, the machine register in §5 is empty. The supported OS families are Windows (with WSL2 for Solana) and Linux.

## 2. Pinned versions

Versions were checked against the official release sources on the date shown. Change a pin only between milestones, and record the new version and date here.

| Tool | Pinned version | Edition / channel | Official source | Verified on |
|---|---|---|---|---|
| Godot | **4.7.2-stable** | Standard (not .NET) | [github.com/godotengine/godot/releases/tag/4.7.2-stable](https://github.com/godotengine/godot/releases/tag/4.7.2-stable) | 2026-11-21 |
| JDK | **Eclipse Temurin 25.0.5.1+2** (Java 25 LTS) | HotSpot, x64 | [api.adoptium.net](https://api.adoptium.net/v3/info/available_releases): `most_recent_lts` = 25 | 2026-11-21 |
| PostgreSQL | **18.7** (Docker image `postgres:18.7`) | Official Docker image | [hub.docker.com/_/postgres](https://hub.docker.com/_/postgres) | 2026-11-21 |
| Docker Engine + Compose | Docker Desktop (Windows) or Docker Engine (Linux) with Compose **v2 or later** | — | [docs.docker.com](https://docs.docker.com/) | Record the installed version per machine (§5) |
| Maven | **3.9.16**, fetched by the Maven Wrapper (`server/mvnw`) and checked against its SHA-256 | — | [repo.maven.apache.org](https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.16/) | 2026-11-25 |
| Spring Boot | **4.1.3** (parent POM in `server/pom.xml`) | — | [repo.maven.apache.org](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/) | 2026-11-25 |
| Solana CLI (Agave) | **4.4.1** | Stable ("recommended for general adoption") | [github.com/anza-xyz/agave/releases/tag/v4.4.1](https://github.com/anza-xyz/agave/releases/tag/v4.4.1) | 2026-11-21 |

Why these pins:
- **PostgreSQL 18.7, not 19.0:** 19.0 was the newest tag on the verification date, but it is a first major release.
- **Java 25, not 21:** 25 is the most recent LTS. Java 21 is still supported, but it is not the pin.

## 3. Install

Install everything once per machine. Verification (§4) is separate and must be run verbatim.

### 3.1 Godot 4.7.2 (standard)

- **Windows:**
  1. Download `Godot_v4.7.2-stable_win64.exe.zip` from the release page in §2.
  2. Extract it to a folder, for example `C:\Tools\Godot`.
  3. Add that folder to the user `PATH`.
  4. The zip contains `Godot_v4.7.2-stable_win64.exe` (editor) and `Godot_v4.7.2-stable_win64_console.exe` (same binary with console output, used for the commands below).
- **Linux:**
  1. Download `Godot_v4.7.2-stable_linux.x86_64.zip` from the release page.
  2. Extract it to a folder on `PATH`, for example `~/.local/bin`.
  3. Run `chmod +x ~/.local/bin/Godot_v4.7.2-stable_linux.x86_64`.

### 3.2 JDK (Eclipse Temurin 25)

- **Windows:** `winget install --id EclipseAdoptium.Temurin.25.JDK -e --version 25.0.5.102`. winget lists 25.0.5.1+2 as `25.0.5.102`. Open a new terminal afterwards.
- **Linux:**
  1. Download the JDK archive from `https://api.adoptium.net/v3/binary/version/jdk-25.0.5.1%2B2/linux/x64/jdk/hotspot/normal/eclipse`.
  2. Extract it, for example to `~/.local/jdk-25.0.5.1+2`.
  3. Put its `bin/` first on `PATH`.
- **If another JDK is already installed:** make sure `java --version` reports 25.0.5.1 before you verify. The guide was checked on a machine with JDK 21 first on `PATH`.

### 3.3 Docker

- **Windows:** install Docker Desktop with the WSL2 backend, then start it.
- **Linux:** install Docker Engine and the Compose plugin from the official Docker repository. Add your user to the `docker` group (sign out and back in).

### 3.4 Solana CLI 4.4.1 and local validator

- **Linux:** run in a bash terminal:

  ```bash
  sh -c "$(curl -sSfL https://release.anza.xyz/v4.4.1/install)"
  ```

  The installer adds `~/.local/share/solana/install/active_release/bin` to `PATH`. Open a new terminal afterwards.
- **Windows:** the Solana steps run inside WSL2 Ubuntu 24.04 (P0 plan §8 mitigation).
  1. Install WSL2 Ubuntu 24.04 once from PowerShell: `wsl --install -d Ubuntu-24.04`.
  2. Open the **Ubuntu 24.04** terminal.
  3. Follow the Linux steps above and the Linux verification in §4.4.
  4. Docker Desktop's built-in `docker-desktop` distribution is not a substitute.

## 4. Verification (run every command verbatim)

Run from the repository root.
- **Windows:** use PowerShell. Solana steps (§4.4) run in the WSL2 Ubuntu terminal.
- **Linux:** use bash.

Record each step's result in the machine's checklist entry (§5). A step passes only when the output matches **Expected**.

### 4.1 Godot opens an empty project

The empty project is `scripts/env-check/godot-empty/`: `project.godot`, a one-node `main.tscn` set as the main scene (an export needs at least one resource), and the Linux export preset used by local validation. Opening it creates a `.godot/` cache folder, which is git-ignored.

| Step | Windows (PowerShell) | Linux (bash) | Expected |
|---|---|---|---|
| G1 | `Godot_v4.7.2-stable_win64_console.exe --version` | `Godot_v4.7.2-stable_linux.x86_64 --version` | Starts with `4.7.2.stable.official` |
| G2 | `Godot_v4.7.2-stable_win64_console.exe --headless --editor --path scripts/env-check/godot-empty --quit` | `Godot_v4.7.2-stable_linux.x86_64 --headless --editor --path scripts/env-check/godot-empty --quit` | Exits with code 0, no `ERROR:` lines. `scripts/env-check/godot-empty/.godot/` now exists |
| G3 | Manual, in the Godot editor GUI: Project Manager → **Import** → select `scripts/env-check/godot-empty/project.godot` → **Open** | Same | The editor opens a project named "Luna Dust environment check" with no error dialog |

### 4.2 Java hello-world builds and runs

| Step | Command (same in PowerShell and bash) | Expected |
|---|---|---|
| J1 | `java --version` | First line starts with `openjdk 25.0.5.1` and mentions `Temurin` |
| J2 | `javac --version` | `javac 25.0.5.1` |
| J3 | `javac -d build/env-check scripts/env-check/HelloWorld.java` | No output, exit code 0 |
| J4 | `java -cp build/env-check HelloWorld` | `Hello, Luna Dust (Java 25.0.5.1)` |

### 4.3 PostgreSQL starts via Docker and accepts a connection

The service is defined in [`docker-compose.dev.yml`](../docker-compose.dev.yml):
- **Image:** `postgres:18.7`.
- **Port:** bound to `127.0.0.1:5432` only.
- **Credentials:** throwaway local values (`luna` / `luna-dev-only`, database `luna_dev`). Never reuse them anywhere else.
- **Port conflict:** if 5432 is already used on the machine, stop the other PostgreSQL first.

| Step | Command (same in PowerShell and bash) | Expected |
|---|---|---|
| D1 | `docker --version` | `Docker version …`. Record it |
| D2 | `docker compose version` | `Docker Compose version v2.x` or later. Record it |
| D3 | `docker compose -f docker-compose.dev.yml config --quiet` | No output, exit code 0 |
| D4 | `docker compose -f docker-compose.dev.yml up -d --wait` | Ends with `Container luna-dust-dev-postgres-1 Healthy` |
| D5 | `docker compose -f docker-compose.dev.yml exec postgres psql -h localhost -U luna -d luna_dev -c "select version();"` | One row starting `PostgreSQL 18.7` |
| D6 | `docker compose -f docker-compose.dev.yml down` | Container and network removed, exit code 0. The data volume is kept. Add `-v` to delete it |

### 4.4 `solana-test-validator` starts locally

Run in bash: on Linux, or in the WSL2 Ubuntu 24.04 terminal on Windows. S4 sets the CLI to the local validator **before** any other command can reach a public cluster. The CLI default is a public cluster URL, so do not skip S4.

| Step | Command | Expected |
|---|---|---|
| S1 | `solana --version` | `solana-cli 4.4.1 …` |
| S2 | `solana-test-validator --version` | `solana-test-validator 4.4.1 …` |
| S3 | `solana config get` | Prints the config. Record the `RPC URL` before the change |
| S4 | `solana config set --url localhost` | `RPC URL: http://localhost:8899` |
| S5 | (terminal A) `solana-test-validator --reset --ledger /tmp/luna-dust-test-ledger` | Status display shows a growing slot number. Leave it running |
| S6 | (terminal B) `solana cluster-version --url http://127.0.0.1:8899` | `4.4.1` |
| S7 | (terminal A) press `Ctrl+C` | Validator stops |

`solana-test-validator` creates a throwaway validator identity inside `/tmp/luna-dust-test-ledger`. That ledger is outside the repository. Never copy it in, and never fund it.

### 4.5 No mainnet or devnet keys or funds (AC 3)

Run in bash (Linux, WSL2, or Git Bash) from the repository root:

```bash
git grep -n -I -E 'api\.(mainnet-beta|devnet|testnet)\.solana\.com|\[([0-9]{1,3}, ?){63}[0-9]{1,3}\]' -- . ':(exclude)docs/archive'
```

- **What it searches:** tracked files for public Solana RPC endpoints and for 64-byte keypair arrays (the `id.json` format).
- **Expected:** no output (exit code 1).
- **Reviewer:** confirm in the PR that no wallet, keypair or `.env` file was added.

### 4.6 Package the P2 local runtime

Run `python scripts/ci/validate_local.py --godot-only` with Godot 4.7.2 and its export templates. This produces both platform exports in `build/godot/`. On Windows, run `python scripts/ci/package_local.py`. On Linux, run the same script with the native JDK, pointing at the same checkout if using WSL. The native `jlink` image is built beside the Godot binary, PCK, contract schemas and data. Distribute the whole folder. The target machine runs the engine executable and needs no separate Java or Godot binary.

`package_local.py --smoke-only --output <existing-package>` launches the native package three times without external Java or Godot on PATH. It verifies readiness, matching content hashes, health and a prompt error when the runtime is absent. The launcher binds to a per-process IPv4 loopback port, reports startup failures and stops its child at shutdown. E-07 timings include a different workload and remain an independent reference.

Independent clean Windows/Linux verification remains open under [#209](https://github.com/TronkIshere/Luna-Dust/issues/209), per the [owner's QA disposition](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037).

### 4.7 Backend service and local staging

The backend service is a Spring Boot application in `server/service/`, built with the framework-free rules module `server/rules/` by the Maven Wrapper. Maven needs no separate install.

```text
cd server
./mvnw -B -ntp verify                         # Windows: mvnw.cmd -B -ntp verify (needs Docker: Testcontainers)
export LUNA_DB_PASSWORD=<any throwaway value>  # PowerShell: $env:LUNA_DB_PASSWORD = '...'
export LUNA_JWT_SECRET=$(openssl rand -base64 32)  # base64, at least 32 bytes
docker compose -f compose.staging.yml up -d --build
curl http://127.0.0.1:18080/actuator/health   # {"status":"UP",...}
docker compose -f compose.staging.yml down -v
```

- `verify` compiles both modules and runs the service tests: health `UP`, unknown path `404` and unsupported method `405` as `application/problem+json`, and no actuator endpoint other than health exposed.
- **Database:** PostgreSQL with Flyway migrations in `server/service/src/main/resources/db/migration/` (ADR-06). Integration tests start a real `postgres:18.7` with Testcontainers, so `verify` needs Docker. The service reads `LUNA_DB_URL`, `LUNA_DB_USER` and `LUNA_DB_PASSWORD`; the password has no default.
- **Protected tables:** `audit_log`, `command_log`, `ledger_transactions` and `ledger_entries` are append-only; `accounts`, `ledger_accounts` and `sequenced_resources` allow updates but no deletes. A violation fails with SQLSTATE `LD001`.
- **Identity (ADR-11):** `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `GET /auth/me`. The service refuses to start without `LUNA_JWT_SECRET`. Access tokens last 15 minutes and refresh tokens 30 days; 10 failed logins from one address lock that account there for 5 minutes.
- **Audit and admin (#87):** `audit_log` records identity events (`account.registered`, `auth.login`, `auth.login_failed`, `auth.locked_out`, `auth.refresh_reused`), admin grants and every `/admin/**` request (`admin.request`, written before the endpoint runs). Admin endpoints: `GET /admin/audit?limit=`, `GET /admin/ledger/reconciliation`, both `ROLE_ADMIN` only. Grant the role only from the server: `java -jar luna-dust-service.jar --spring.main.web-application-type=none --luna.admin.grant=<email>`, then log in again.
- **Godot online client (#92):** `game/src/session/remote_session.gd` (`RemoteSession`, same `GameSession.exchange` contract as `LocalSession`) and `game/src/ui/login_screen.gd`. It sends a Bearer token and an `Idempotency-Key` that stays fixed across retries, refreshes once on 401, retries transport failures and 5xx with backoff (4 attempts), and keeps tokens in memory only. Transport errors: `invalid_endpoint`, `session_not_attached`, `not_logged_in`, `session_expired`, `unavailable`, `invalid_response`. `game/tests/remote_session_test.gd` runs against local staging inside the backend validation step.
- **Transport-test endpoints:** `POST /test/commands {seq}` and `GET /test/commands/state` exist only when `LUNA_TEST_ENDPOINTS=true` (set in `compose.staging.yml`, never in production). They exercise `SequencedCommands` until the expedition endpoints arrive (#90).
- **Expeditions (#90):** `POST /expeditions/{id}/commands {seq, command}` carries an unchanged v2 `command_request` envelope (ADR-03 change note on #90), `POST /expeditions/queries` a v2 `query_request`, and `GET /expeditions/active` returns `last_seq`. The service hosts the same authority as the local runtime (`lunadust.runtime.HostedAuthority`), logs every command with its reply, and rebuilds the authority by replaying the log (seeds derive from a per-account secret, never stored or sent). Rule rejections are 200 replies with an `error` envelope; transport errors are problem+json. Content is read from `LUNA_CONTENT_ROOT` (repository root in development, `/app` in the image).
- **Settlement (#91):** when a command ends an expedition, its receipt (GDD §9) is recorded in the same transaction: `settlements` (one row per account and expedition), Luna Dust from `system:luna-dust-emission` to `player:<account>` through the ledger (key `settlement:<account>:<expedition>`), `chronicle_entries` for deaths and `item_burns` for burns, plus an `expedition.settled` audit row. All four tables are append-only.
- **Online play (#93, OQ-40):** start the exported client with `-- --online=<backend URL>` to play through the backend instead of the bundled runtime; it shows the login screen, or signs in directly with `--online-email=` and `--online-password=` (QA). `ExpeditionRemote` sends the same v2 envelopes as `{seq, command}` and resyncs `seq` from `GET /expeditions/active`. The ledger mirrors every Sanctuary balance change (awards from `system:luna-dust-emission`, spending to `system:luna-dust-sink`). `python scripts/ci/validate_online_loop.py build/godot/windows --output build/online-loop` plays three expeditions online and checks the database against the client; local validation runs it as its last step.
- **Content packs (#97, ADR-04 part 2):** `content/manifest.json` declares the deployed pack (`core`) and its version. Earlier versions stay loadable from `LUNA_CONTENT_ARCHIVE` (`<archive>/core/<dir>/` with the same layout as the repository: `content/`, `contracts/`). `POST /admin/packs/core/activate {version}` moves the active version forward; `GET /packs/active` reports it. The client sends `X-Content-Packs: core=<N>` from its bundled manifest and gets `426 update_required` (with `required`) if it is older. Every logged command records its `pack_version`; a running expedition stays on its Embark version, the company moves to the active version between expeditions, and replay switches content at the same points. Canto packs (#104) live in `content/cantos/<dir>/manifest.json` (e.g. `canto1`) and are off until `POST /admin/packs/<pack>/activate {version}` switches one on; `POST /admin/packs/<pack>/deactivate` switches it off (history in `canto_pack_switches`). While a Canto pack is on, `GET /packs/active` lists it and the client must also send `<pack>=<N>` in `X-Content-Packs`.
- **World Director foundation (#111, LIVE_OPERATIONS §7):** `POST /admin/world/regions/{region}/modifier {"modifier": <world-modifier-v1> | null}` puts a modifier in force for a region (only `ruins` today; null returns to the pack's `content/core/modifier.json`), `GET /admin/world` reads every region. Activations are append-only in `world_modifier_activations` and each writes a `world.modifier_activated` audit row with the value. Every logged expedition command records the `modifier` in force; an Embark pins it, replay uses the logged one, and `get_sanctuary` returns it as `modifier` for the risk preview.
- **Dungeon event switch (#521):** `POST /admin/world/events/{route} {"stopped": true | false}`, for example `canto1:root_mother`, turns one dungeon's outbreaks off or on while the service runs. Its runs return to the base rules from their next command, and no new outbreak starts there. An outbreak already open keeps its window, so its hunt and bonus are still paid. `GET /admin/world` lists the routes that are off under `stopped_events`; each change writes a `world.events_stopped` or `world.events_resumed` audit row.
- **Chain outbox (#136, ADR-10):** `luna.chain.enabled` (env `LUNA_CHAIN_ENABLED`) is `false` by default; then nothing chain-related runs or is written. When enabled, a settlement that awards LD writes a `mint` intent to `chain_outbox` in the same transaction, and `ChainOutboxWorker` submits it through the `BlockchainPort` adapter (#137, #138), which must be present or startup fails. An intent is claimed and committed before the chain call, so it is never submitted twice; an ambiguous result becomes `unknown` for reconciliation (#140). Tuning: `luna.chain.poll-ms`, `luna.chain.initial-delay-ms`.
- **Mock chain (#137):** `luna.chain.adapter=mock` selects `MockChainAdapter`, an in-memory chain with the E-12 lifecycle. `luna.chain.mock.outcome` sets the default outcome (`finalized`, `failed`, `expired`, `dropped`, `lost-ack`, `timeout-before-send`, `unknown-status`, `status-error`) and `luna.chain.mock.latency-ms` a delay; tests script outcomes per intent. A new attempt is made only after a definite `failed` or `expired`; the effect lands once.
- **Wallet linking (#139):** only with `luna.chain.enabled=true`. The signed-in client calls `POST /wallet/challenge` and opens `/wallet/link.html?c=<challengeId>` in a browser; the page finds Solana wallets through the Wallet Standard (MetaMask with a Solana account, Phantom, Solflare), asks for `signMessage` and posts the signature to `/wallet/link`. The server verifies Ed25519 over its stored message; a challenge is single use, bound to one account and valid 5 minutes. `GET /wallet` and `DELETE /wallet` read and unlink (audited). Manual check with MetaMask: start the service with `LUNA_CHAIN_ENABLED=true LUNA_CHAIN_ADAPTER=mock`, sign in, create a challenge, open the page, sign with the MetaMask Solana account.
- **Solana adapter (#138):** `luna.chain.adapter=solana` with `luna.chain.solana.rpc` (a local validator, or `https://api.devnet.solana.com` only with `luna.chain.solana.devnet-approved=true`; anything else, including mainnet, stops the service at startup), `luna.chain.solana.authority-keypair` (a keypair file kept outside the repository, for example `%USERPROFILE%\.luna-dust\devnet-authority.json`), `luna.chain.solana.mint` (the tLD mint, Token-2022 by default, decimals 0). Payloads: MINT `{owner, amount}`, TRANSFER `{to, amount}` and BURN `{amount}` from the authority, FREEZE/THAW `{asset, collection}` on a Core asset. Execution errors are read from raw JSON-RPC (E-17). Local validator for the opt-in test: in WSL, `solana-test-validator --reset --clone-upgradeable-program CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d --url https://api.devnet.solana.com`, then `LUNA_SOLANA_TEST_RPC=http://127.0.0.1:8899 ./mvnw verify -Dtest=SolanaLocalValidatorTest`.
- **Chain reconciliation (#140):** with the chain enabled, `ChainReconciler` runs every `luna.chain.reconcile-ms` (10 minutes) and on `POST /admin/chain/reconcile`. For each wallet the outbox touched, the tLD balance expected from finalized intents must equal the chain balance (transactions still in flight are allowed for). An `unknown` intent the balance proves landed becomes `finalized`; one that did not land is reported as `not_landed` for an operator. Each run is stored in `chain_reconciliations`; problems also write a `chain.reconciliation_alert` audit row and an error log. Gameplay is never changed.
- **IP-6 and devnet tLD (#141):** when a send reply is lost after signing, the adapter throws `BlockchainPort.AmbiguousSubmit` with the attempt ID (the Solana signature, computed before sending); the intent is stored `unknown` with that ID and reconciliation resolves it by looking up its status. An `unknown` intent without an attempt ID was never identifiably sent and is reported `not_landed`. `Ip6FlowTest` drives 40 settlements through crashes, duplicate deliveries and mock failures. The official devnet tLD mint is `HVSSbCtMCoC5HGKp3V5ZoprjeSHVEMSAA1kjXVt2FB6i` (Token-2022, decimals 0, no freeze authority, metadata in `docs/chain/tld-devnet-metadata.json`). Opt-in devnet smoke test: `LUNA_SOLANA_DEVNET_KEYPAIR=<authority file outside the repository> LUNA_SOLANA_DEVNET_MINT=<mint> ./mvnw verify -Dtest=SolanaDevnetSmokeTest`.
- **Error codes** (problem+json `code`, with `retryable`): `invalid_request` 400, `unauthenticated` 401, `invalid_credentials` 401, `invalid_refresh` 401, `refresh_reused` 401, `refresh_expired` 401, `forbidden` 403, `account_disabled` 403, `not_found` 404, `method_not_allowed` 405, `email_taken` 409, `seq_gap` 409 (with `last_seq`), `idempotency_key_required` 400, `idempotency_key_reused` 422, `ledger_unbalanced` 422, `insufficient_funds` 409, `ledger_account_not_found` 404, `ledger_transaction_not_found` 404, `account_not_found` 404 (admin grant), `update_required` 426 (with `required`), `version_not_newer` 409, `pack_version_not_found` 404, `pack_not_found` 404, `pack_not_active` 409, `core_pack_required` 409, `pack_requires_newer` 409, `unknown_challenge` 404, `challenge_used` 409, `challenge_expired` 410, `invalid_signature` 400, `wallet_in_use` 409, `no_wallet` 404, `locked_out` 429 (retryable, `retry_after` seconds), `internal_error` 500 (retryable), `region_not_found` 404, `invalid_modifier` 400, `modifier_revision_conflict` 409, `not_in_sanctuary` 409, `player_not_present` 409, `already_in_party` 409, `invitation_not_found` 404, `invitation_closed` 409, `no_party` 404, `not_party_leader` 403.
- **Local staging** runs the packaged image (`server/service/Dockerfile`, Temurin 25 JRE pinned by digest, non-root user) on `127.0.0.1:18080` with its own PostgreSQL. It is the staging environment until a hosted one is decided.
- **Configuration:** `server/service/src/main/resources/application.yaml` holds non-secret defaults only. Override any value with an environment variable (for example `PORT` or `SERVER_PORT`). Secrets come from the environment and are never committed.
- **Logs** are structured JSON (ECS) on the console.
- `python scripts/ci/validate_local.py` runs all of the above as the "Backend service build, tests and staging health" step.

## 5. Verification checklist

AC 1, 2 and 4 are met only when every machine in the register has an entry in which every step passes, or has a documented workaround.

### 5.1 Machine register

Filled from the accepted team record in #1 (OQ-32), by role only, with no personal data.

| Machine ID | Role (from #1) | OS and version | Entry |
|---|---|---|---|
| AM-1 | Project Owner's authoring workstation (Project Owner decision D4, 2026-11-21: "AM-1 only"; recorded in #1) | Windows 11 Home Single Language 10.0.26300, x64 | §5.3, entry AM-1 |

### 5.2 Entry template (copy once per machine)

```markdown
#### <Machine ID> — <role> — <OS + version> — verified <YYYY-MM-DD>

| Step | Result (PASS/FAIL/WORKAROUND) | Version / key output |
|---|---|---|
| G1 | | |
| G2 | | |
| G3 | | |
| J1 | | |
| J2 | | |
| J3 | | |
| J4 | | |
| D1 | | |
| D2 | | |
| D3 | | |
| D4 | | |
| D5 | | |
| D6 | | |
| S1 | | |
| S2 | | |
| S3 | | |
| S4 | | |
| S5 | | |
| S6 | | |
| S7 | | |
| §4.5 search | | |

Deviations and workarounds: <none, or step + what was done instead>
```

### 5.3 Entries

#### AM-1 — Project Owner's authoring workstation — Windows 11 Home Single Language 10.0.26300 x64 — verified 2026-11-21

> **Registered machine. Every step passes** (2026-11-21). J1–J4 were re-run in a new terminal after the Project Owner put Temurin first on the system `PATH`.
> - **Hardware** (read-only inventory): AMD Ryzen 5 5600H (6 cores / 12 threads), 23.4 GB RAM, Radeon RX 5500M.
> - **Installed in this session (2026-11-21), from official sources, hash-checked:**
>   - Godot 4.7.2 zip (SHA-512 `83decd58…2259993`), extracted to `C:\Tools\Godot` and added to the user `PATH`.
>   - Export templates `.tpz` (SHA-512 matches `scripts/ci/godot-4.7.2.sha512`): only `linux_debug.x86_64`, `linux_release.x86_64` and `version.txt` extracted to `%APPDATA%\Godot\export_templates\4.7.2.stable\` (C: has about 5 GB free).
>   - Temurin `OpenJDK25U-jdk_x64_windows_hotspot_25.0.5.1_2.zip` (SHA-256 matches Adoptium), extracted to `D:\Tools\jdk-25.0.5.1+2`. User `JAVA_HOME` points there, and its `bin` is at the front of the user `PATH`.
>   - WSL2 `Ubuntu-24.04` (24.04.5), installed with `--location D:\WSL\Ubuntu-24.04`, plus `bzip2` (needed by the Agave installer), plus Agave 4.4.1 via the §3.4 installer.
> - **Other tools found:** Docker 29.3.1 with Compose v5.1.0. Oracle `java 21.0.2` remains installed.

| Step | Result | Version / key output |
|---|---|---|
| G1 | PASS | `4.7.2.stable.official.ed1daf0bf` |
| G2 | PASS | Exit 0, `.godot/` created, no `ERROR:` lines (two runs, one from a clean cache). The first launch on this machine printed one engine line, `ERROR: Parameter "singleton" is null` (`editor_node.cpp`), with exit 0; it did not recur |
| G3 | PASS | Project Owner, 2026-11-21, in the Godot 4.7.2 editor GUI: Import → `D:\MiniProject\Luna-Dust-pr147\scripts\env-check\godot-empty\project.godot` (PR #147 branch at `e87ac03`) → opened as "Luna Dust environment check", no error dialog |
| J1 | PASS | New terminal: `openjdk 25.0.5.1 2026-11-17 LTS`, `OpenJDK Runtime Environment Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS)`. `where java`: Temurin first, then the four Oracle entries |
| J2 | PASS | `javac 25.0.5.1` |
| J3 | PASS | No output, exit 0 |
| J4 | PASS | `Hello, Luna Dust (Java 25.0.5.1)` |
| D1 | PASS | `Docker version 29.3.1, build c2be9cc` |
| D2 | PASS | `Docker Compose version v5.1.0` |
| D3 | PASS | No output, exit 0 |
| D4 | PASS | `Container luna-dust-dev-postgres-1 Healthy` |
| D5 | PASS | `PostgreSQL 18.7 (Debian 18.7-1.pgdg13+5) on x86_64-pc-linux-gnu …` (1 row) |
| D6 | PASS | Container and network removed, exit 0 |
| S1 | PASS | `solana-cli 4.4.1 (src:5bb30402; feat:9fd5a0b5, client:Agave)` |
| S2 | PASS | `solana-test-validator 4.4.1 (src:5bb30402; feat:9fd5a0b5, client:Agave)` |
| S3 | PASS | RPC URL before the change: `https://api.mainnet-beta.solana.com` (CLI default; no keypair file exists) |
| S4 | PASS | `RPC URL: http://localhost:8899` |
| S5 | PASS | Validator started; slot 0 → 7 within 3 s |
| S6 | PASS | `4.4.1` |
| S7 | PASS | SIGINT (Ctrl+C) stopped it, exit 130 |
| §4.5 search | PASS | No output, exit 1; no wallet, keypair or `.env` file tracked |

Deviations and workarounds:
- **JDK installed from the Adoptium zip, not with winget.** The winget MSI needs administrator rights, and this session is not elevated. Same build, hash-checked.
- **System `PATH`:** the Project Owner (administrator) prepended `D:\Tools\jdk-25.0.5.1+2\bin`. The Oracle entries and installs are kept. The first attempt replaced the whole system `PATH`, because the saved value was empty. It was restored from the recorded original entries, and all 29 were verified present in a new process.
- **WSL steps ran as `root`.** Creating a Linux user needs an interactive password. S5–S7 were run by script: the validator ran in the background with job control and was stopped with SIGINT, instead of two terminals.
