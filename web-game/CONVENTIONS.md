# Browser client conventions

Rules for `web-game/`. The architecture behind them is [ADR-14](../docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-14--p15-browser-architecture). Error handling and the session strategy are decision D-68, and the local save rules D-69, in [OPEN_QUESTIONS_AND_DECISIONS.md](../docs/OPEN_QUESTIONS_AND_DECISIONS.md).

## 1. Code

- TypeScript strict, with `noUncheckedIndexedAccess` and `exactOptionalPropertyTypes`. ESLint uses `typescript-eslint` `strictTypeChecked`, and Prettier formats everything (single quotes, 120 columns). `npm run check` runs all of them.
- Java decides every game outcome. The client sends requests and draws the replies. It never computes a result, a preview or a price, and it never copies a Java rule. Lists that only drive presentation, such as emblem colours, may be ported from Godot.
- Port GDScript by behaviour, not line by line. A comment names the Godot source when a module ports one (`// Port of game/src/...`).
- Share behaviour where its boundary already is: the transport in `shared/api.ts`, settings in `shared/settings.ts`, text in `shared/i18n.ts`. Add a helper only when two callers need it, or when it marks a real boundary. Write no pass-through wrappers, no per-feature HTTP clients and no generic CRUD layer; a write is a domain operation such as `claimGuild`.
- No decorators (D-67). No classes for screens: a screen is a function.
- Player text comes from the Godot string tables (`game/i18n/ui.<locale>.json`) by the same IDs. Only shell text that Godot never had goes in `src/shared/strings/web.<locale>.json`, with keys `web.*`.
- Comments explain why, not what.

## 2. Folders and allowed imports

| Folder                    | Holds                                                                                              | May import              |
| ------------------------- | -------------------------------------------------------------------------------------------------- | ----------------------- |
| `src/app/`                | Boot, the router and route table, global styles and the update banner                              | everything              |
| `src/features/<feature>/` | One player feature: `*-screen.ts` (DOM and lifecycle) and `api.ts` (its typed Java calls)          | `shared`, `render`      |
| `src/render/`             | Phaser scenes and the asset manifest loader                                                        | `shared`                |
| `src/shared/`             | The transport, the screen contract, settings, input, i18n, the update check, the DOM helper        | `shared` only           |
| `src/local/`              | The single-player rules runtime: the Worker, the session, the account save (§6)                    | `shared` only           |
| `src/play/`               | The expedition surface and the Canto I story rules (triggers, zones), drawn from rules views (§7)  | `shared`, `local` types |
| `tools/`                  | Node build tools: the asset converter, e2e and failure demonstrations                              | Node and `tools`        |
| `rules/`                  | Maven project that compiles `server/rules` and `server/runtime` with TeaVM, plus its JDK stand-ins | —                       |
| `public/`                 | Static files served as they are. `public/generated/` is the converter's output (ignored by git).   | —                       |

ESLint enforces the arrows (`eslint.config.js`). `shared`, `local` and `render` never import `app` or a feature, and a feature never imports `app` or another feature. A feature reaches another screen only through `go(route)`. Add a folder only when it has a real consumer.

## 3. Screens and lifecycle

- A screen is `(context: ScreenContext) => void | Promise<void>` (`shared/screen.ts`), loaded lazily by the route table. The boot path holds only the router and the first screen; Phaser loads with the first Phaser screen.
- `context.signal` aborts when the screen is left. Tie everything the screen starts to it: `addEventListener(…, { signal })`, `onAction(…, signal)`, `onSettingChange(…, signal)`, requests (`signal` in each call) and renderers (`mountTitleBackdrop` destroys its Phaser game on abort).
- A request that resolves after the screen was left returns `{ kind: 'aborted' }`. The screen ignores it and draws nothing.

## 4. Assets, anchors and pixel scaling

- `tools/assets.json` lists every Godot source the browser uses, each under a stable dotted ID such as `title.plate` or `hero.awakened.map`. Code refers to the ID, never to a path. `npm run assets` writes `public/generated/<id>.<hash>.<ext>` plus `manifest.json`. A file name changes only when its content changes.
- The converter fails, naming the source file, on: a missing file, a non-PNG, a duplicate or unstable ID, a strip whose width is not a multiple of its frame width, an `AtlasTexture` region outside its texture, an animation frame that is not an `AtlasTexture`, or a non-positive speed or duration.
- **Scale.** The canvas is the Godot detail layer: 1280×720 (= the 640×360 world screen at art density 2), shown with `Scale.FIT` and `pixelArt: true` (nearest-neighbour, no smoothing). World-tier art keeps its Godot scale factors (`CharacterArt.MAP_SCALE` and so on) applied in the scene, not in the files.
- **Anchors.** Godot `centered = false` → Phaser origin `(0, 0)`. Godot `centered = true` → origin `(0.5, 0.5)`. A Godot `offset (ox, oy)` on a centered frame of size `w×h` → origin `(0.5 − ox/w, 0.5 − oy/h)`. The converter writes that origin as the frame `pivot` when `assets.json` gives the `offset` from the Godot placement code. Example: `CharacterArt.place_map` uses `(0, −26)`, so a 64×64 frame gets `(0.5, 0.906)` and the feet sit on the node position.
- **Timing.** A Godot frame lasts `duration / speed` seconds. The converter stores milliseconds per frame (for example 110/90/110/90 ms for `walk_S`). A strip plays at its `fps`.
- **Normal maps.** A `CanvasTexture` atlas exports its normal map beside the diffuse texture (`<id>.normal`) for Phaser lighting.

## 5. Talking to Java

All calls go through one `ApiClient` (`shared/api.ts`) on the same-origin `/api` path. A feature's `api.ts` only names the path, the body and a `parse` function for the documented reply shape.

| Concern                  | Rule                                                                                                                                                                                                                                                                           |
| ------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Timeout and cancellation | 5 s per attempt (as `remote_session.gd`). The screen's signal cancels the call.                                                                                                                                                                                                |
| Retries                  | Up to 4 attempts with 250 ms × 2ⁿ backoff. A read retries on a network error, a timeout or a 5xx. A write retries only when the call is marked `idempotent`, meaning the service deduplicates it by `Idempotency-Key`. A retry reuses the same key and the same payload bytes. |
| Validation               | `parse` returns the typed value or `undefined`. A reply that does not parse becomes `invalid_response` and is never drawn.                                                                                                                                                     |
| Failures                 | `rejected` (problem+json `code`), `unauthorized`, `update_required` (426), `unavailable` (a read that got no usable answer), `unknown_outcome` (a write that got no definitive answer), `invalid_response`, `aborted`.                                                         |
| Recovery                 | The screen renders the typed failure. After `unknown_outcome` it reads Java's state before it allows the action again. After `unauthorized` it goes to sign-in and comes back. `update_required` shows the reload banner.                                                      |

Handle an error where recovery or context exists: the transport normalises it once, and the screen decides what to show. Do not catch and rethrow across screens, and never swallow a failure silently.

### Session and credentials

Java rotates refresh tokens and revokes the whole session when one refresh token is used twice (`refresh_reused`). So:

- Tokens live in the `ApiClient` instance, in memory only: never in `localStorage`, IndexedDB or a cookie. A reload or a new tab starts signed out, the same as restarting the desktop client.
- Each tab is its own session, and tabs never share a token. No cross-tab coordination is needed because no tab can use another tab's refresh token.
- Concurrent 401 replies wait for one refresh at a time. A reply to an older access token does not start a second refresh.
- Signing out clears both tokens, aborts every request in flight and starts a new session epoch. A reply from the old session is dropped even if it arrives after the next sign-in, and the old account's state never reaches the new account's screen.

### Online state: lost replies, concurrent commands and resync

These rules hold for every online write (the Sanctuary street, invitations, parties, co-op, trade, recovery and bounties). The tests are in `tools/e2e-online.mjs`.

| Case                                                         | What the browser does                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| ------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Java committed a write, but its reply never arrived          | The transport resends the same call with the same `Idempotency-Key` and the same bytes. Java answers from the response it stored for that key, so the write applies once. Scenario `coop-lost-reply`: 2 POSTs, one key, revision +1.                                                                                                                                                                                                                                         |
| No definitive answer after every attempt (`unknown_outcome`) | The command is not resent. The page reads Java's state: `GET /coop/v1/expeditions/{id}` for a run, or `GET /sanctuary` for the street. If the revision is newer, the command (or the partner's) applied, and that state is shown as the answer. Otherwise the refusal is shown over the fresh state, and the player may act again.                                                                                                                                           |
| When to keep a key                                           | Only while the same logical write is being retried, until a definitive answer arrives. A new click is a new write with a new key, even if the command is the same.                                                                                                                                                                                                                                                                                                           |
| Two tabs or two clients send at once                         | Each command names the state it was chosen for: `revision` for co-op exploration, `encounter_id` and `decision_id` for a fight decision, `seq` for street moves. Java applies the first. The other is refused (`409`, `coop_stale_revision`, or a decision that no longer matches) and is never resent. That tab reads the fresh run and shows it, with the refusal as a notice. Scenario `two-tabs-one-account`: two sends, revision +1, and both tabs show the same state. |
| Stale snapshots                                              | A polled run is shown only when it is newer than the one on screen and nothing is being sent or presented (`ExpeditionPlay.offer`). A peer's street position is applied only when its `seq` is at least the last one seen.                                                                                                                                                                                                                                                   |
| A decision window times out                                  | Java resolves it at its deadline. The page sends nothing, and the next poll shows the new revision. Scenario `coop-fight-rejoin-timeout`.                                                                                                                                                                                                                                                                                                                                    |
| Rejoin (reload, new tab or reconnect)                        | The tab signs in again, because tokens are kept in memory. On entering the Sanctuary it asks `GET /coop/v1/current` and continues the run Java holds, with that run's legal actions. No command is replayed.                                                                                                                                                                                                                                                                 |

**Cleared at a resync:** the pending skill, item or rank-move selection and its targets, the chosen pack slot, and the Ossuary station countdown. They all belong to the state that was replaced. The selected member is kept only if they are still in the party. The co-op roster choice is kept while the party is forming. A notice reports the refusal.

**Identifying a command that already applied:** for a co-op run, the run's `revision` (each applied command or decision adds one) together with the open window's `decision_id`. For a solo online run, the journal `seq` (`/expeditions/{id}/commands`, resynced from `/expeditions/active` `last_seq`). For a street move, the move `seq`. For every other write, the `Idempotency-Key`: Java returns the stored response for it.

## 6. Local play

Continue and New Game run the rules in the browser, as the desktop client does with its bundled Java process (#444, D-69). Since #503 (D-71) they need a signed-in account with a complete profile, and the save lives on the service.

- **Runtime.** `npm run rules` compiles `server/rules` and `server/runtime`, unchanged, to `rules/target/js/rules.js` with TeaVM (ADR-14). `rules/` adds only the entry point `BrowserRules` and stand-ins for the JDK classes TeaVM lacks: `MessageDigest` (SHA-256) and `FileChannel`. Java code that must also run in the browser uses `ContentText.read` and `ContentText.hex` instead of `Files.readString` and `HexFormat`. The exporter publishes the bundle and the content package as `generated/local.rules.<hash>.js` and `generated/local.pack.<hash>.json`.
- **Session.** `src/local/rules.worker.ts` runs the bundle in a Worker and answers the same wire v2 envelopes the Godot `LocalSession` posts, in player mode (seeds from the cursor files in the save). The rules never call `/api`; only the save does. A Web Lock (`luna-local-save`) gives one tab the save; a second tab is told it is busy.
- **Save.** `GET`/`PUT /saves/v1` on the account (#503): slots `current` and `previous`, as text. A record is `{format: "luna-local-save", save: 1, packs, build, savedAt, files, run}`. `files` is the desktop save directory (`settlements-v1.json` in Java's `p3-local-settlement-v1` format, plus the seed cursors). `run` is the run in progress: the files before `start_run`, every envelope since, and the last reply. Each change writes `current` and moves the old one to `previous` in one `PUT` that names the revision it was read at (Idempotency-Key, resent on a lost reply). The stored pair is never half written, and a save changed in another tab or on another device is refused with 409 `save_conflict`, never overwritten. A profile is required (403 `profile_required`); a slot holds at most 4 MiB.
- **Resume.** On open, a run in progress is replayed from its base files in the Worker. It is restored only if the replay ends on the same last reply and the same files. Otherwise the last settled save opens with a notice. An unrestored run never settled, so nothing is granted twice.
- **Compatibility.** The table lists what this build does with each kind of stored or imported save.

  | Save                                                              | Result                                                                                                |
  | ----------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------- |
  | Browser save version 1, any build or packs                        | Opens. Java reads the files with the current pack; the settlement format does not depend on the pack. |
  | Run in progress whose replay matches                              | The run is restored at the same room and revision                                                     |
  | Run in progress whose replay differs (for example a changed pack) | The last settled save opens, with a notice                                                            |
  | Desktop `settlements-v1.json` (import)                            | Opens                                                                                                 |
  | Desktop save from before #70, receipts only (import)              | Opens with the founding company: Java's own migration                                                 |
  | Save version above 1 (a newer build, or a rollback)               | Not opened and kept unchanged. Export it, or start a new save, which keeps it as previous.            |
  | Not a save, or files Java refuses                                 | Kept unchanged: export, restore previous or start a new save. A refused import changes nothing.       |

- **Storage failures.** An unreachable service, a refused or too large write never stops play. A status line says progress is not being saved and points to Export; a conflict asks for a reload. Saving resumes on the next change once the service answers. A save that cannot be read when the game opens is not played over: the screen offers Try again. Export and import are always on the local screen: the file is the same record, and import also accepts a desktop `settlements-v1.json`.
- **Isolation.** The single-player save holds no credentials and no online state. Tokens stay in memory (§5). The service stores the save as the client wrote it and never reads it into the economy, so single-player progress can never become online Dust, gold or items.
- **No offline mode (#503, D-71).** Nothing is pinned for offline play. `public/sw.js` only retires the worker an earlier build installed: it deletes the `luna-static-*` caches and unregisters. A tab running an older build still loads its lazy chunks after a deploy, because the host keeps earlier releases (deploy/README.md).

## 7. Play presentation

The expedition surface in `src/play/` (#445) draws a run from the rules' replies. It ports the Godot exploration HUD, combat HUD, combat journal, stress tiers and result message.

- **Commands.** Each button sends one typed wire v2 command (`move`, `interact`, `approach`, `avoid`, `camp`, `mine`, `discard`, `use_oil`, `use_field_item`, `patch_in_camp`, `recover_gear`, `extract`, `desperate_retreat`; in combat `use_skill`, `use_item`, `move_rank`, `pass_turn`, `retreat`). Only actions and targets that the view lists are offered. A selection such as the acting member, a pack slot or a pending skill only shapes the next command. Buttons are disabled while a command is in flight, so one click is one command and one revision.
- **Order.** `Timeline` shows a reply's events one at a time, then draws the reply's view. The view is always the reply's, whatever was shown. Skip (button, Space, Enter or Escape) shortens the wait. A hidden tab shows the rest at once, and the next reply fast-forwards the previous one first. None of these sends a command. A resumed run draws its last view without replaying events.
- **Cues.** Light uses the band names with the value (`Exploration.LightBand.at` thresholds), stress uses the Godot tiers (25 points a tier, 100 breaking), and enemy intents name the target. Each cue is text as well as colour.
- **Test options.** `?seed=N` opens local play with a fixed seed, as `LUNADUST_TEST_SEED` does on desktop. With it, `?layout=N` selects a review Canto layout, as `-Dlunadust.review.cantoLayout` does, and `?test` exposes `window.lunaCampaign` on the story route. `tools/e2e-play.mjs` and `tools/e2e-campaign.mjs` use them. Local play is isolated from online state (§6), so none of them grants anything.
- **Ossuary clock.** The timed Ossuary stations read a clock that the worker sets for each command and records beside the run journal, so a reload replays every command at the time it was first answered.
- **Ossuary stations.** `stationCue(station, room, elapsed)` (src/play/station.ts) decides the station prompt and whether the interact button (`[data-station]`) is enabled, by counting down the view's `remaining_ms`/`window_ms` from when the view was drawn. The rules still decide; `tools/station-check.mjs` checks the two agree.
- **Battle stage.** `src/render/battle.ts` draws a fight above the combat HUD from the view, and plays each event as the timeline shows it. It never sends a command, and targets stay on the DOM buttons. Sheets come from `fighterArt` and `foeArt` (`src/render/fighter-art.ts`) and load when the fight starts. Content without art uses the Godot placeholder figure.
- **Audio.** `audio()` (`src/render/audio.ts`) is the page's one mixer, ported from `audio_mix.gd`. Screens call `place(scene)`, the expedition surface calls `exploration`, `combat` or `result` with each view and `event` with each event shown. It only plays: no state depends on it. Files are listed in `tools/assets.json` `audio`, stream from `generated/audio/`, and are never cached by the page.
- **Loading.** `showLoading(parent, region, steps)` (`src/render/loading.ts`) covers a route while its work loads. Call `step()` as each part finishes and `done()` at the end. The bar shows only finished work.
- **Story.** New Game opens the `campaign` route (`features/local/campaign-screen.ts`), a port of `canto_campaign.gd`. It covers the zones and prologue triggers T01–T15 (`src/play/story.ts`), the map scene (`src/render/canto-map.ts`), dialogue, and the five contracts played on the same expedition surface. Story flags live in the page only, as on desktop. Naming the guild (T15) leaves for `sign-in` and `guild`, keeping the story state in `sessionStorage` and returning with the name.
