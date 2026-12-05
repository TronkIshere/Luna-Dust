# P15-DEPLOY-01 (#454): deploy rehearsal and release notes

Status: **local rehearsal**. No hosted URL exists yet: the plan names no hosting target, and the owner chose a local rehearsal on 2026-12-05. Everything below ran against the real host (`web-game/deploy/serve.mjs`) and the Java service (`:18095`) on one machine.

What remains for the issue:
- the public HTTPS URL;
- the same measurements on it;
- WALLET #453, which is blocked by D-64.

Raw observations: `e2e-deploy.json`. Command: `node tools/e2e-deploy.mjs`.

## Measured candidate
- Commit `732bb5ed` plus this branch.
- Builds `deploy-a-…` and `deploy-b-…`, the same code with different build ids.
- Java `luna-dust-service:staging`, wire contract v2.
- Machine: AMD Ryzen 5 5600H, Radeon iGPU, 23.4 GB RAM, Windows 11.
- Browser: Chrome 158.0.8127.88 via Playwright, viewport 1280×720.
- Network: loopback, so there is no network latency. ADR-14 sets no browser network or device budget. The references used are the E-18 spike's "790 KB before the first controllable scene" and E-07's 3 s desktop startup ceiling, a desktop figure used here only for comparison. GATE #455 should state the hosted budget.

| Measure | Result | Reference |
| --- | --- | --- |
| Title ready (fresh session, cold cache) | 0.60 s, 284 KB transferred | — |
| First controllable play (New Game → Canto map + first story panel) | 1.60 s, 4.81 MB transferred | Under the 3 s reference. Bytes are above the spike's 790 KB, because the first zone's art, plates and the rules Worker load before the map; the spike had none of them. |
| Heavy scene frame times: Canto map, 3 s | 181 frames, p50 16.7 ms, p95 16.7 ms, max 16.9 ms | 60 Hz held |
| Heavy scene frame times: expedition, 3 s | 181 frames, p50 16.7, p95 16.8, max 16.8 ms | 60 Hz held |
| JS heap after GC across 5 rounds of hub → expedition → retreat → hub | 6.9 → 7.1 → 7.2 → 7.3 → 7.3 → 7.4 MB | No unbounded growth (+0.1 MB per round, within GC noise) |
| Release size | 132.0 MB in total, of which 95.6 MB is audio | Audio is WAV/FLAC, not transcoded (see constraints) |
| Pinned for offline play | 156 files (everything except audio, `sw.js`, `offline.json`, `version.json`) | — |

## AC evidence
| AC | Evidence | State |
| --- | --- | --- |
| 1. Immutable versioned assets, content types, same-origin API, caching; fresh session, hard reload, update | `headers` (12 paths); `fresh`; `hard_reload` (a CDP reload that bypasses cache and the worker); `update` | Met locally. A hosted URL is still needed. |
| 2. Release notes: browser/viewport support, size and startup, rollback/cutover, hosting constraints; unsupported cases get a clear message | This file. The unsupported notice is `unsupported` (WebGL 2 removed → "This browser cannot run Luna Dust (missing: WebGL 2)…"), plus the existing portrait/touch notice (#450). | Met |
| 3. Monitoring tells frontend, API and chain apart; rollback keeps the last playable build | `/healthz`, `/readyz`, `/client-log` (`monitoring`); `rollback` | Met locally |
| 4. Measurements on the deployed candidate, raw observations, commit | Table above; `e2e-deploy.json` | Local candidate. Repeat on the hosted URL. |
| 5. Compatibility matrix; old tab across deploy and rollback with warm caches; packs namespaced; no private response cached; no mid-session mixing | Matrix below; `update`; `rollback` | Met locally |
| 6. Deploy and runtime context: version and safe correlation ids, no tokens or player ids | Host log (`log_sample`): build plus request id, also sent as `X-Request-Id`. The rehearsal asserts that the log holds no secret. | Met |

### Monitoring states (`/readyz`)
| Situation | Result |
| --- | --- |
| Normal (`:18095`, no chain adapter) | `{frontend: up, api: up, chain: not_configured}` |
| The chain-enabled pilot stack (`:18090`, health read only, no transaction) | `{frontend: up, api: up, chain: up}` |
| Java down (dead port) | `{api: unreachable}`, HTTP 503 |
| No release live (bad `current`) | Page 503 "No release is live."; `/healthz` `{frontend: down}` |
| A page error in the browser | Logged as `client_error`, with the client's build (`deploy-b-…`) and route `title` |

## Update, old tab and rollback (as run)
1. Release A is live. Tab 1 plays: New Game, then the local hub and expeditions.
2. Release B is published. On its next visibility check, tab 1 shows the update banner and keeps playing A: it ran a whole expedition after the deploy.
3. Tab 2 opens while tab 1 is alive. It still gets A from A's worker, so it never mixes builds. B's worker installs its own cache and waits.
4. Tab 2 chooses Reload. B's worker takes over and tab 2 runs B. A's cache is removed.
5. Tab 1, still running A's code, then opens Credits, a screen whose chunk it had never loaded. The host now serves B but returns A's hashed chunk from release A, so the screen opens. Without that fallback, the old tab would get a 404 here.
6. Rollback repoints to A. A fresh visitor gets A. A warm tab on B is told a different build is live and offered Reload.

## Compatibility matrix
| Piece | Identity | Compatible when | Mismatch shows |
| --- | --- | --- | --- |
| Web build | `version.json` `build`, the `luna-static-<build>` cache | Its own files only (pinned per build) | Update banner (`web.update_available`) |
| Java API | Wire contract v2 (`contracts/wire/schema.json`), validated with Ajv on every reply | The web build was compiled against the same contract | An invalid reply becomes `invalid_response` and is shown, not applied |
| Content packs | `X-Content-Packs: core=1,canto1=1` from `generated/manifest.json` | Java holds the same active pack versions | `update_required` → update banner (#442) |
| Local save | `luna-local-save` v1, `settlements-v1.json` byte-for-byte as on desktop | v1 | A newer save is refused read-only (`newer-save`, #444) |
| Rules Worker | TeaVM bundle from `server/rules` at this commit | Pinned with the build | — |
| Solana | None under D-64: no chain adapter on the qualification stack, wallet routes restricted | — | `/readyz` `chain: not_configured` |

Private responses: `/api/*` is never cached by the host (`no-store` unless Java says otherwise) and never by the service worker (`public/sw.js` lets `/api` go to the network).

## Cutover and rollback steps
1. `LUNA_BUILD=<id> npm run build` (the id becomes the cache name and the release directory).
2. `node deploy/release.mjs publish dist`. The switch is atomic and needs no restart.
3. Check `/readyz` (`frontend.build` equals the new id), then open `/` once.
4. Rollback: `node deploy/release.mjs rollback`. Earlier releases stay on disk, and hashed files fall back across releases.
5. Retire a release only once no tab can still run it. Deleting its directory removes the fallback for old tabs.

## Hosting constraints and support
- **Browsers:**
  - Supported: desktop Chrome, Edge and Firefox (current and previous major), and Safari 17+ (ADR-14).
  - Required: WebGL 2, module Workers and Web Locks. A browser without them gets the unsupported notice.
  - Without IndexedDB, local play continues unsaved, with export (#444).
  - Only Chrome 158 ran here. GATE #455 runs the list.
- **Viewport:** landscape desktop. Portrait or touch-only screens show the layout notice (#450). The rehearsal used 1280×720.
- **Origin:** one HTTPS origin for the page and `/api`; no CORS. TLS sits in front of `serve.mjs`.
- **Audio:** 95.6 MB of WAV/FLAC is shipped untranscoded and streamed with range requests. Transcoding to Opus needs an encoder that is not in the toolchain: `export-assets.mjs` has a shortcut note, and pulling an encoder image was not approved in this run. Startup is unaffected because no audio is pinned or preloaded.
- **Retention:** keep at least the previous release on disk for rollback and old tabs.
