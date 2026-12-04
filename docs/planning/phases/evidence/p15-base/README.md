# P15 BASE-01 evidence: browser shell and Java-backed sample

Evidence for [#442](https://github.com/TronkIshere/Luna-Dust/issues/442) from the [`web-game/`](../../../../../web-game/README.md) client. Run on 2026-12-04 on Windows 11 with Chrome 158.0.8127.88. The Java service was the current `server/` code in a local staging stack (`compose.staging.yml`, PostgreSQL 18.7) on port 18095.

## Commands

```sh
python scripts/ci/validate_local.py --web-only      # npm ci, typecheck, lint, format, unit tests, asset export, build: PASS
cd web-game
node tools/demonstrate-failures.mjs results           # 3 planted defects, each caught (failure-demos.json)
npm run build && node tools/e2e.mjs --out results     # the passing run after the revert (e2e.json)
```

## Files

| File | Content |
|---|---|
| [`unit-tests.txt`](unit-tests.txt) | Vitest: 19 tests in 3 files (transport, settings, converter) |
| [`e2e.json`](e2e.json) | 11 scenarios against Java, all `pass: true`, with measured values |
| [`e2e-requests.json`](e2e-requests.json) | Every `/api` request the front server saw: route, status, injected fault, `Idempotency-Key`, payload hash, token hash. Accounts are throwaway `@example.test` addresses; no token or password is stored. |
| [`failure-demos.json`](failure-demos.json) and `mutant-*/` | The three planted defects with the failing scenario and its reason |
| `title.png`, `title-vi.png`, `guild-unnamed.png`, `guild-claimed.png`, `guild-invalid-response.png`, `update-banner.png` | Screens captured during the run |

## Results by acceptance criterion

| AC | Result |
|---|---|
| 1 | `npm ci` → `npm run typecheck` → `npm run build` from the lockfile produces `dist/` with hashed assets, `dist/.vite/manifest.json`, `dist/version.json`, and `public/generated/manifest.json` from the converter. Source is in `web-game/src`; output in `web-game/dist`. |
| 2 | `web-game/` added to [REPOSITORY_LAYOUT.md](../../../../REPOSITORY_LAYOUT.md) and to `TOP_LEVEL` in `scripts/ci/check_layout.py` (0 errors). It is separate from `landing-page/`. |
| 3 | Converter rules: [CONVENTIONS.md §4](../../../../../web-game/CONVENTIONS.md#4-assets-anchors-and-pixel-scaling). Tests show a bad region or a missing frame stops with the `.tres` path, and that missing sources and duplicate or unstable IDs are rejected. |
| 4 | Boot applies the saved language and text size. The title, settings, sign-in and guild screens share the router, i18n, settings, input and `ApiClient`. Scenario `locale`: VI from the same Godot IDs. `server-unavailable`: Try again recovers. `update-required`: the banner appears on a 426 and on a newer live build. |
| 5 | Folder map and allowed imports: [CONVENTIONS.md §2](../../../../../web-game/CONVENTIONS.md#2-folders-and-allowed-imports), enforced by ESLint. A sibling-feature import and a `shared → features` import were both rejected during the run. |
| 6 | [CONVENTIONS.md §1](../../../../../web-game/CONVENTIONS.md#1-code); `npm run check` |
| 7 | One `ApiClient`; typed calls in `features/*/api.ts`. The guild screen reads and claims a guild in Java. Planted defect `skip-response-validation` → `invalid-response` fails ("the forged reply was drawn as Forged\|undefined"). After the revert it passes: the reply is rejected and Try again recovers. |
| 8 | D-68; [CONVENTIONS.md §5](../../../../../web-game/CONVENTIONS.md#5-talking-to-java) |
| 9 | Planted defect `listener-outlives-screen` → `lifecycle` fails ("one Escape caused 2 navigations"). After the revert: 1 navigation, and leaving during a 1.5 s read leaves the title untouched. |
| 10 | [`web-game/README.md`](../../../../../web-game/README.md): structure, commands, API flow, limitations, startup and bundle baseline. Title usable at 205 ms with 70 KB; backdrop at 718 ms with 1.88 MB uncompressed. |
| 11 | `expired-token`: both reads met the expired token and exactly 1 `/auth/refresh` ran. `account-switch`: account B's read, delayed 2.5 s, was delivered after A signed in, and A's screen still showed A's guild. Strategy in D-68. |
| 12 | `lost-response`: Java committed, the reply was held past the 5 s timeout, and the resend used the same key and payload hash, so Java returned the stored reply. `unknown-outcome`: 4 held attempts with one key, then the "Checking the saved state…" notice, a `GET` with 200, and the committed name shown. Planted defect `new-idempotency-key-per-attempt` → `lost-response` fails ("the resend used a different Idempotency-Key"). |

The lost-reply fault holds Java's reply instead of resetting the socket. Chrome resends an idempotent `PUT` by itself after a connection reset on a reused socket, and that would hide whether the client retried.
