# Browser client conventions

Rules for `web-game/`. The architecture behind them is [ADR-14](../docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-14--p15-browser-architecture). Error handling and the session strategy are decision D-68 in [OPEN_QUESTIONS_AND_DECISIONS.md](../docs/OPEN_QUESTIONS_AND_DECISIONS.md).

## 1. Code

- TypeScript strict, with `noUncheckedIndexedAccess` and `exactOptionalPropertyTypes`. ESLint uses `typescript-eslint` `strictTypeChecked`, and Prettier formats everything (single quotes, 120 columns). `npm run check` runs all of them.
- Java decides every game outcome. The client sends requests and draws the replies. It never computes a result, a preview or a price, and it never copies a Java rule. Lists that only drive presentation, such as emblem colours, may be ported from Godot.
- Port GDScript by behaviour, not line by line. A comment names the Godot source when a module ports one (`// Port of game/src/...`).
- Share behaviour where its boundary already is: the transport in `shared/api.ts`, settings in `shared/settings.ts`, text in `shared/i18n.ts`. Add a helper only when two callers need it, or when it marks a real boundary. Write no pass-through wrappers, no per-feature HTTP clients and no generic CRUD layer; a write is a domain operation such as `claimGuild`.
- No decorators (D-67). No classes for screens: a screen is a function.
- Player text comes from the Godot string tables (`game/i18n/ui.<locale>.json`) by the same IDs. Only shell text that Godot never had goes in `src/shared/strings/web.<locale>.json`, with keys `web.*`.
- Comments explain why, not what.

## 2. Folders and allowed imports

| Folder                    | Holds                                                                                            | May import         |
| ------------------------- | ------------------------------------------------------------------------------------------------ | ------------------ |
| `src/app/`                | Boot, the router and route table, global styles and the update banner                            | everything         |
| `src/features/<feature>/` | One player feature: `*-screen.ts` (DOM and lifecycle) and `api.ts` (its typed Java calls)        | `shared`, `render` |
| `src/render/`             | Phaser scenes and the asset manifest loader                                                      | `shared`           |
| `src/shared/`             | The transport, the screen contract, settings, input, i18n, the update check, the DOM helper      | `shared` only      |
| `tools/`                  | Node build tools: the asset converter, e2e and failure demonstrations                            | Node and `tools`   |
| `public/`                 | Static files served as they are. `public/generated/` is the converter's output (ignored by git). | —                  |

ESLint enforces the arrows (`eslint.config.js`). `shared` and `render` never import `app` or a feature, and a feature never imports `app` or another feature. A feature reaches another screen only through `go(route)`. Add a folder only when it has a real consumer.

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
