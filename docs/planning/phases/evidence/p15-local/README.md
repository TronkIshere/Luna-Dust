# P15 LOCAL-01 evidence: local play in the browser

Evidence for [#444](https://github.com/TronkIshere/Luna-Dust/issues/444) from [`web-game/`](../../../../../web-game/README.md). The run was on 2026-12-05 on Windows 11 with Chrome 158.0.8127.88 and Node 26.13.1, with TeaVM 0.17.0 on JDK 25. The isolation check used the current `server/` code in a local staging stack on port 18095. The rules, the save format and the compatibility table are in [CONVENTIONS.md §6](../../../../../web-game/CONVENTIONS.md#6-local-play); the policy is D-69.

## Commands

```sh
python scripts/ci/validate_local.py --web-only     # npm ci, typecheck, lint, format, 22 unit tests, TeaVM rules build, asset export, build, golden replays: PASS
python scripts/ci/validate_local.py --java-only    # the server suites after the ContentText change: PASS
cd web-game
node tools/rules-check.mjs --out results           # rules-check.json
node tools/e2e-local.mjs --out results             # e2e-local.json, local-*.png
node tools/e2e.mjs --out results                   # the #442 online suite on the same build: 11/11 PASS
```

## Files

| File | Content |
|---|---|
| [`rules-check.json`](rules-check.json) | 11 golden traces replayed by the TeaVM bundle (6 expedition, 5 Canto campaign), all `match`, with state hashes. Save snapshot round trip, player-mode seed cursor, and a refused path-escape entry. |
| [`e2e-local.json`](e2e-local.json) | 12 browser scenarios, all `pass: true`, with measured values. `origin_api_requests` lists every `/api` request of the whole run: only the isolation check's own register, login and balance calls. |
| [`unit-tests.txt`](unit-tests.txt) | Vitest: 22 tests, including the save-record parser and the exporter's local entries |
| `local-*.png` | The run, the Sanctuary, offline play, a full disk, storage unavailable and a newer save |

## Results by acceptance criterion

| AC | Result |
|---|---|
| 1 | No native process: the Java rules are compiled by TeaVM. `server/` source changed only by the `ContentText` helpers, and `--java-only` passes. They run in a Worker on the same wire v2 envelopes as the Godot `LocalSession` (CONVENTIONS §6, *Runtime*, *Session*). The rules bundle and content pack are content-hashed, and `public/sw.js` pins them with every other file of the build in `luna-static-<build>`. `offline`: 31 files pinned, the rules and pack among them. Storage failures are shown on a status line (`storage-full`, `storage-unavailable`). |
| 2 | `journey`: a new save, a run of 3 rooms, then a reload, after which the run was restored at room-6, revision 4, the same as before. The run was then walked on, retreated and settled; after another reload the Sanctuary shows 1 settled expedition. `offline`: with the network off, a reload, a run and a settlement all worked and were kept after a further reload. `export-import`: export, start a new save (0 settled), then import (1 settled again). `isolation`: a forged save with the maximum Dust (110) shows 110 locally. Local play made 0 `/api` requests, a new online account in the same browser reads `luna_dust: 0, gold: 0`, and no token is in browser storage or the save. |
| 3 | `rules-check.json`: the TeaVM bundle reproduces all 11 golden traces of the P15 parity baseline (`docs/planning/phases/evidence/p15-baseline/{expedition,campaign}`), with endings and state hashes equal to the JVM. No scope change was requested. Combat, camp and room interactions are presented in PLAY #445; the rules for them already run here and are covered by the replays. |
| 4 | Compatibility table in CONVENTIONS §6. `export-import`: a current desktop save and a pre-#70 receipts-only desktop save both open, with their 1 receipt. A newer-version file, a non-save and a save Java refuses are rejected, and the save stays as it was (settled 1 → 1). `newer-save`: a stored save version 2 is not opened. It is exported as a backup and left unchanged until the player chooses; a new save then keeps it as previous. `unreadable`: a corrupt current save is kept, and Restore previous brings back the last readable one (here a run in progress, which was resumed). **Measurement:** `interrupted-writes` killed the tab 0–35 ms after a command, 20 times. 20 of 20 reopened a readable save: 2 at the previous revision (write not committed) and 18 at the new one, with 0 unreadable. `storage-full`: while writes failed, the stored slots stayed byte-identical. |
| 5 | `storage-unavailable` (no IndexedDB): the status line says progress is not being saved, play continues, and the export holds the settled expedition. `storage-full`: the "storage is full" line appears, export keeps the run in progress, and "Saving works again" follows once space is back. `storage-cleared`: after site data is cleared mid-session, the next change is written to a new database and a reload shows both expeditions. `storage-open-failure`: when IndexedDB fails only while the game opens, the session plays without saving, and after 2 more runs the stored slots are byte-identical: a save it could not read is never overwritten. Export and import are on the local screen and on the recovery screen. Isolation is as in AC2. `offline`: no `/api` URL is in any cache, because `/api`, `version.json` and `sw.js` bypass the service worker. |

The full-disk case is simulated: in this harness Chrome ignores `Storage.overrideQuotaForOrigin`, and writes still succeeded at a 1-byte quota. The page's `IDBObjectStore.put` therefore throws the `QuotaExceededError` that a full store reports. Everything after that error, including the transaction abort and the stored slots, is the real code path.
