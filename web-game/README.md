# Luna Dust browser client

The browser port of the Godot client ([ADR-14](../docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-14--p15-browser-architecture)): Vite, TypeScript strict and Phaser 4, with a DOM UI. Java stays authoritative: online play talks to the Java service, and local play runs the same Java rules in the browser, compiled by TeaVM. This is the game, not the static marketing site in [`landing-page/`](../landing-page/), and the two share no code.

Code rules and the folder map: [CONVENTIONS.md](CONVENTIONS.md).

## Structure

```
web-game/
  index.html            entry page: CSP, #screen, #banner, live region
  src/app/              boot (main.ts), router and route table, styles
  src/features/         title, settings, account (sign-in), guild (the Java-backed sample), local (local play)
  src/local/            single-player rules Worker, session, account save (/saves/v1)
  src/render/           Phaser: asset manifest loader, title backdrop
  src/shared/           API transport, screen contract, settings, input, i18n, update check
  tools/                asset converter (+ tests), rules build and golden check, e2e, failure demonstrations
  rules/                Maven project: server/rules + server/runtime → TeaVM → rules/target/js/rules.js
  public/world/         map tiles, cast, weather, movement and combat sheets
  public/sw.js          retires the old offline worker (#503)
  public/generated/     converter output, not committed
  dist/                 build output, not committed
```

Sources it reads from the rest of the repository: Godot art through [`tools/assets.json`](tools/assets.json), the string tables in `game/i18n/ui.{en,vi}.json`, and the pack manifests in `content/` (for the `X-Content-Packs` header).

## Co-op in the Ossuary Well

Each player brings four heroes. A local fight has four ranks. A solo explorer uses their own surviving company. For two, three or four players, the line splits 2 + 2, 2 + 1 + 1 or 1 + 1 + 1 + 1. Groups of five through eight start in two squads of 3 + 2, 3 + 3, 4 + 3 or 4 + 4. Change squads in the Expedition tab.

Approach a foe with squadmates in the same room to preview ranks, controllers and reserves. Pick your own heroes in front-to-back order. With three players, choose who also controls rank four. Everyone must select Ready again after any change. Stand down to keep exploring. A solo ambush starts immediately.

Up to eight regular battles can run in different rooms. Each has its own 60-second turns. If the timer runs out, the hero defends or passes without spending supplies. Call for aid sends a signal to explorers in your expedition. Recall signal cancels it. Easy shows the room, Medium and Hard only show it to players already there, and Hell always hides the location.

To join an ongoing regular fight, enter its room and request support. Once everyone agrees, the new line takes effect at the start of the next round. Combat continues during the decision. Cancel support before that round to keep the current line. For bosses, gather everyone at the door and confirm both lineups before fighting. Changing a hero or assigning the fourth rank resets readiness for everyone.

## Boss raids

Up to four players fight on a single front. Five to eight players field two lines of four heroes, each with its own turn and timer. Both fronts see the same boss HP, phase and final result. A disconnected controller falls back to the same timed defence as in regular combat.

Front B can spend a turn on the secondary objective shown above the battlefield. This never deals direct damage to the boss. The objective resets each phase.

| Boss               | Front B                                                                  |
| ------------------ | ------------------------------------------------------------------------ |
| Root-Mother        | Cut the leech roots, free the bound hero on A, then intercept the brood. |
| Moonwatch Beast    | Strike the double to weaken the beast.                                   |
| Tide-Eye Matriarch | Blind the side eye to expose the shell.                                  |
| Tidewarden         | Break the anchor to soften the tide.                                     |

The boss starts with 100%, 125%, 150%, 180%, 260%, 260%, 350% or 350% of its solo HP for one through eight players respectively. Both fronts draw from that pool. The roster locks at the boss door.

On a crew victory, each account gets one vote on a single weapon. Need requires a surviving hero of the matching class. Greed is for anyone and only wins without a Need vote. Pass or let the 60-second timer run out to decline. The server rolls once and breaks ties using the expedition's saved draw. Extract safely to keep the item. The boss grants no Luna Dust.

Run the online browser suite with `--only well-raid` on the seeded Ossuary fixture to check formation, shared objectives and concurrent turns. Use `--only well-loot` for a two-player victory and reconnect, `--only well-dust-race` for simultaneous final strikes and `--only well-split` for a lost mining reply.

## Exploring Canto I

Use WASD or the arrow keys to walk, hold Shift to run and press E beside a doorway, encounter or deposit. Tab opens the expedition notebook. Switch between Party, Pack and Expedition with Q and E. Selecting a new party leader hands over the lantern. I opens the pack, U uses the selected field item on the chosen recipient and O refuels the lantern. Hold R for one second on the Expedition page to retreat.

M opens the paper map on Easy, Medium and Hard. Easy provides the main route. Press G to record the current room on Medium or Hard. The sketch lasts for the open expedition session. Hell has no map.

In combat, hover over a skill or select it with its number key. Use the arrow keys to choose a legal target and E to confirm, or click the target directly. I opens combat items, M changes formation, J toggles the journal and Escape cancels before pausing. The skill preview and equipment come from the rules for the current turn.

Press E separately for each strike. The eighth confirmed strike gives the miner two carried Luna Dust. Holding E does not repeat the command. Watch the light and be ready for an ambush. The inventory and action buttons remain available below the room.

The browser reads the approved Canto I map geometry from `src/render/world.json` and the animation sheets through `src/render/roster.json`. Combat uses transparent actor frames so targets, phases and damage follow the live encounter. Dungeon layouts come from the current expedition snapshot or its authored template in `game/assets/maps`. The asset exporter copies the Dungeon FINAL textures from the Godot project. A clean checkout needs no local art archives.

Run `node tools/e2e-play.mjs --only desktop-hud,lantern-mining` after building with the test service available. The HUD scenario checks the three notebook pages, keyboard targeting, cancellation and pause. The mining scenario changes leaders, walks to a seam, checks eight separate strikes, retries a depleted seam and refuels.

## Commands

Node 22.12 or later (tested on 26.13.1), and a JDK 21 or later for the rules build (it runs the server's Maven wrapper). Every dependency is pinned exactly in `package-lock.json` and `rules/pom.xml`.

| Command                                   | Does                                                                                                                                                                               |
| ----------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `npm ci`                                  | Install the locked dependencies                                                                                                                                                    |
| `npm run typecheck`                       | `tsc --noEmit`, strict                                                                                                                                                             |
| `npm run lint`                            | ESLint, including the import boundaries                                                                                                                                            |
| `npm run format:check` / `npm run format` | Prettier                                                                                                                                                                           |
| `npm test`                                | Vitest: transport, settings, converter                                                                                                                                             |
| `npm run rules`                           | TeaVM-compile the Java rules to `rules/target/js/rules.js` (about 25 s)                                                                                                            |
| `npm run rules:check`                     | Replay the 11 P15 golden traces through the compiled rules in Node and round-trip a save                                                                                           |
| `npm run build`                           | `rules`, `assets` (convert the Godot sources, publish the rules bundle and content pack), then `vite build` into `dist/`, with `dist/.vite/manifest.json`, and `dist/version.json` |
| `npm run check`                           | All of the above in order, then `rules:check`; `validate_local.py --web-only` runs it after `npm ci`                                                                               |
| `npm run dev`                             | Dev server; `/api` is proxied to `LUNA_API` (default `http://127.0.0.1:18095`)                                                                                                     |
| `npm run e2e`                             | Chrome against `dist/` and the real Java service at `LUNA_API` (see below)                                                                                                         |
| `npm run e2e:local`                       | Chrome against `dist/`: sign-in, single-player, resume, server save, conflicts, save failures                                                                                      |
| `node tools/demonstrate-failures.mjs`     | Plants three known defects one at a time and shows that the e2e catches each one                                                                                                   |

The online e2e and failure demonstrations need the Java service; the local e2e needs it only for its isolation check. Start a local staging stack from `server/` with `docker compose -p luna-dust-p15 --env-file <env> -f compose.staging.yml up -d --build`. The env file sets `LUNA_DB_PASSWORD`, `LUNA_JWT_SECRET` and `LUNA_STAGING_PORT=18095`, and is kept outside the repository. Then run `LUNA_API=http://127.0.0.1:18095 npm run e2e`. Chrome is found at its Windows install path; set `CHROME` otherwise.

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

## Local play

Continue and New Game need a signed-in account (#503). They open the single-player game: the rules Worker, the save kept on the account, export and import, and recovery when saving fails. The rules, the save format and the compatibility table are in [CONVENTIONS.md §6](CONVENTIONS.md#6-local-play), with evidence in [p15-local](../docs/planning/phases/evidence/p15-local/README.md). The first open of the local game took 1.16 s on loopback (Worker start, rules and pack load, save open). Its downloads:

| Local runtime file                      | Raw            | gzip            |
| --------------------------------------- | -------------- | --------------- |
| Rules bundle (`local.rules.<hash>.js`)  | 834 KB         | 272 KB          |
| Content pack (`local.pack.<hash>.json`) | 404 KB         | 47 KB           |
| Worker and local screen                 | 1.6 KB + 14 KB | 0.8 KB + 4.9 KB |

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

- The browser uses canvas for exploration and Phaser for combat. The inventory, character details and command controls still use the DOM.
- The title port has no audio, and the dust particles are an approximation of Godot's `CPUParticles2D`. Exact rendering parity is PLAY (#445) work.
- Only Chrome on Windows was run. The cross-browser cases belong to P16.
- A reload signs the player out, because tokens are kept in memory only (CONVENTIONS.md §5).
