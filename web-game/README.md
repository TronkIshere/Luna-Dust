# Luna Dust browser client

The browser port of the Godot client ([ADR-14](../docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-14--p15-browser-architecture)): Vite, TypeScript strict and Phaser 4, with a DOM UI. Java stays authoritative. This is the game, not the static marketing site in [`landing-page/`](../landing-page/), and the two share no code.

Code rules and the folder map: [CONVENTIONS.md](CONVENTIONS.md).

## Structure

```
web-game/
  index.html            entry page: CSP, #screen, #banner, live region
  src/app/              boot (main.ts), router and route table, styles
  src/features/         title, settings, account (sign-in), guild (the Java-backed sample)
  src/render/           Phaser: asset manifest loader, title backdrop
  src/shared/           API transport, screen contract, settings, input, i18n, update check
  tools/                asset converter (+ tests), e2e, failure demonstrations
  public/generated/     converter output, not committed
  dist/                 build output, not committed
```

Sources it reads from the rest of the repository: Godot art through [`tools/assets.json`](tools/assets.json), the string tables in `game/i18n/ui.{en,vi}.json`, and the pack manifests in `content/` (for the `X-Content-Packs` header).

## Commands

Node 22.12 or later (tested on 26.13.1). Every dependency is pinned exactly in `package-lock.json`.

| Command                                   | Does                                                                                                                         |
| ----------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| `npm ci`                                  | Install the locked dependencies                                                                                              |
| `npm run typecheck`                       | `tsc --noEmit`, strict                                                                                                       |
| `npm run lint`                            | ESLint, including the import boundaries                                                                                      |
| `npm run format:check` / `npm run format` | Prettier                                                                                                                     |
| `npm test`                                | Vitest: transport, settings, converter                                                                                       |
| `npm run build`                           | `assets` (convert the Godot sources) then `vite build` into `dist/`, with `dist/.vite/manifest.json` and `dist/version.json` |
| `npm run check`                           | All of the above in order; `validate_local.py --web-only` runs it after `npm ci`                                             |
| `npm run dev`                             | Dev server; `/api` is proxied to `LUNA_API` (default `http://127.0.0.1:18095`)                                               |
| `npm run e2e`                             | Chrome against `dist/` and the real Java service at `LUNA_API` (see below)                                                   |
| `node tools/demonstrate-failures.mjs`     | Plants three known defects one at a time and shows that the e2e catches each one                                             |

The e2e and failure demonstrations need the Java service. Start a local staging stack from `server/` with `docker compose -p luna-dust-p15 --env-file <env> -f compose.staging.yml up -d --build`. The env file sets `LUNA_DB_PASSWORD`, `LUNA_JWT_SECRET` and `LUNA_STAGING_PORT=18095`, and is kept outside the repository. Then run `LUNA_API=http://127.0.0.1:18095 npm run e2e`. Chrome is found at its Windows install path; set `CHROME` otherwise.

## Example API flow: guild naming

The sample screen is `src/features/guild/`. It reads and writes `/sanctuary/guild` (`GuildNameController`), the T15 guild profile.

1. **Title → Online.** The guild screen needs a session; without one it routes to sign-in and comes back.
2. **Sign in.** `features/account/api.ts` posts `/auth/login`; the `ApiClient` keeps the tokens in memory.
3. **Read.** `getGuild` and `getAccount` run together (`GET /sanctuary/guild`, `GET /auth/me`). Each reply goes through `parseGuild` before it is drawn.
4. **Domain write.** `claimGuild` sends `PUT /sanctuary/guild {name, emblem}`, marked `idempotent`. Java stores the reply under the `Idempotency-Key` and the payload hash.
5. **Recovery**, proven by `npm run e2e` against Java ([evidence](../docs/planning/phases/evidence/p15-base/README.md)):
   - **Lost reply.** Java commits and the reply never arrives. After the 5 s timeout the transport resends the same key and payload, and Java returns the stored reply.
   - **Expired access token.** Both reads get 401. One `/auth/refresh` runs, then both reads are resent.
   - **Unknown outcome.** All four attempts lose their reply. The screen says it is checking and reads `GET /sanctuary/guild` before the button works again.
   - **Account switch.** A slow read from the old account is dropped after sign-out, so the new account's screen never shows it.
   - **Bad reply, 503, 426.** These give a typed message with Try again, or the update banner.

## Startup and bundle baseline (for DEPLOY-01)

2026-12-04, Chrome 158 on a Ryzen 5 5600H, 1280×720, loopback. The e2e static server sends files uncompressed. The `startup` scenario of `npm run e2e`, with raw output in `e2e.json`:

| Measure                                               | Value                                    |
| ----------------------------------------------------- | ---------------------------------------- |
| Title menu usable (navigation → first enabled button) | 205 ms, 70 KB (boot JS, CSS, EN strings) |
| Title backdrop drawn (Phaser and art loaded)          | 718 ms, 1.88 MB in 31 requests           |

| Build output (`vite build`)                | Raw              | gzip            |
| ------------------------------------------ | ---------------- | --------------- |
| Boot: `index` JS + CSS                     | 10.5 KB + 1.4 KB | 4.4 KB + 0.7 KB |
| EN or VI strings (one locale loads)        | 44 KB / 51 KB    | 14 KB / 16 KB   |
| Screens (title, settings, sign-in, guild)  | 1–3.5 KB each    | 0.6–1.6 KB      |
| Phaser + title backdrop (lazy, title only) | 1.37 MB          | 358 KB          |
| Title art (PNG, already compressed)        | 0.5 MB           | —               |

DEPLOY-01 compares a hosted build against the [E-18 targets](../docs/research/experiments/E-18.md#5-performance-baseline-ac6), using the same conditions as `docs/research/experiments/E-18/web/tools/perf.mjs`.

## Limitations

- Local play is not here yet; Continue and New Game are disabled until LOCAL (#444). Credits and the full settings panel come with SYSTEMS (#450). The settings screen covers language and text size. All 21 Godot keys are stored, but only those two apply so far.
- The title port has no audio, and the dust particles are an approximation of Godot's `CPUParticles2D`. Exact rendering parity is PLAY (#445) work.
- Only Chrome on Windows was run. The cross-browser cases belong to P16.
- A reload signs the player out, because tokens are kept in memory only (CONVENTIONS.md §5).
