# P15 GATE-01: full web parity in one pass

Date 2026-12-05. One integrated candidate was run once through every existing suite. The raw results are in [`p15-gate/`](p15-gate/), with the summary in `run.log`.

**Result: PASS on every wallet-free route. One exception is pending: the wallet routes R32–R34 (D-64).** The owner's ruling on 2026-12-05 is to run on local hosting, so the candidate is served by the local host, not a public URL.

## Evidence manifest (AC5)
| Piece | Identity |
| --- | --- |
| Browser build | `p15-9c548291`: master [`9c548291`](https://github.com/TronkIshere/Luna-Dust/tree/9c548291/web-game), served by `web-game/deploy/serve.mjs` at `http://127.0.0.1:18096` from `web-game/deploy/releases/p15-9c548291/`. 23 JS chunks, 14 MB in `assets/`, 132 MB in total including 95.6 MB of audio. |
| Code links | [web-game](https://github.com/TronkIshere/Luna-Dust/tree/9c548291/web-game), [rules Worker source](https://github.com/TronkIshere/Luna-Dust/tree/9c548291/web-game/rules), [host](https://github.com/TronkIshere/Luna-Dust/tree/9c548291/web-game/deploy) |
| Java build | Image `luna-dust-service:staging` `sha256:750363ae1323…`, built 2026-12-04 from `server/` at `b1bb6da4`, the last server change. Compose project `luna-dust-p15` on `:18095`. |
| Wire schema | `contracts/wire/schema.json`, "client/server contract v2", checked with Ajv on every reply |
| Content packs | `core=1,canto1=1` (`generated/manifest.json`, sent as `X-Content-Packs`) |
| Local save | `luna-local-save` v1; `settlements-v1.json` byte-for-byte as on desktop |
| Rules in the browser | TeaVM bundle from `server/rules` at `9c548291`. `npm run rules:check` replays the P15 baseline traces through the JVM replay code and passes. |
| Solana configuration | None. Under D-64 the qualification stack has no chain adapter: `/readyz` reports `chain: not_configured`. |
| Rollback target | Each release stays in `deploy/releases/`. Rollback is `node deploy/release.mjs rollback`, which repoints `current` with no restart. A rollback that keeps play working is rehearsed in `e2e-deploy.json`. The Godot desktop package stays buildable from `game/` until the P16 gate (ADR-14). |
| Browser | Chrome 158.0.8127.88, a fresh profile per suite, 1280×720 |

## AC1: every inventoried route
The route table is in [p15-systems README, PR 3](p15-systems/README.md#ac1-every-inventoried-route).

| Routes | Disposition | Evidence |
| --- | --- | --- |
| R01–R31 | Ported (R02 and R06 have recorded dispositions) | #442, #444, #445, #449, #450 evidence; this run |
| R32 wallet link, R33 item custody, R34 LD counter | **Exception, pending the owner:** restricted under D-64. The qualification stack runs no wallet services, and #453 is open. | [#453 comment](https://github.com/TronkIshere/Luna-Dust/issues/453) |

Gates that are applied and stay visible:
- online routes need sign-in;
- the market and orders are closed by the service default (`luna.market.enabled=false`);
- the offline Quest Board is a preview;
- an unsupported browser or layout gets a notice.

## AC2: recorded flows on a fresh browser
| Flow | Suite and result |
| --- | --- |
| Solo full Canto and ending | `e2e-campaign` PASS. The prologue ran T01–T15 with all 11 flags, including `FLAG_GUILD_NAMED` on the service. All 5 contracts ended in `full_extraction`, and the ending, epilogue and hook dialogues played. |
| Two-client co-op | `e2e-online` PASS: `coop-rejoin-retreat`, `coop-fight-rejoin-timeout`, `coop-lost-reply`, `two-tabs-one-account`. |
| Sanctuary and commerce | `e2e-online` `trade-stale-rejoin-abandon` and `town-services` (Quest Board party write, provisions refusal, forge, the closed market). `e2e-local` `hub`. |
| Wallet-free flow | Every suite above. No suite touches a chain. |
| Approved Solana behaviour | None approved for P15: D-64 HOLD (exception above). |
| Offline and local parity | `e2e-local` 15/15: journey, offline, export-import, the storage-failure modes, newer save, second tab, isolation. `e2e-play` 10/10: seeded runs 11/29/47/65/83, retreat, defeat, reload mid-turn, hidden tab. |
| Shell and recovery | `e2e` 11/11: lost response, expired token, unknown outcome, account switch, invalid response, server unavailable, update required, locale. |
| Deploy | `e2e-deploy` PASS: headers, fresh session, hard reload, old tab across a deploy, Reload to a new build, rollback, unsupported browser, monitoring. |

## AC3: Godot against the browser
- **Event streams:**
  - `e2e-campaign` compares every contract's event stream with the desktop baseline traces: `events_match_baseline: true` for all 5 contracts (`quest_ruins`, `quest_ruins_well`, `moonwatch_beast`, `tide_eye_matriarch`, `tidewarden`).
  - `e2e-play` checks the seeded runs against the #434 desktop expedition baseline (`p15-baseline/expedition`).
- **Read model:** `rules:check` replays the #434 baseline traces to the JVM state hashes and round-trips the save snapshot.
- **Known limitations:**
  - The street is a plain plane, not the sanctuary.tscn art, and the guild hall interior is not instanced there.
  - The Quest Board is a DOM dialog.
  - Audio is untranscoded WAV/FLAC.
  - The notebook opens from a button.
  - Some motion and visual-effect settings are saved but have no effect yet (#450 §M).
  - Only Chrome was run. The cross-browser catalogue belongs to P16.
  - Hosting is local (owner ruling).

## AC4: blockers
| Blocker | Checked by | Result |
| --- | --- | --- |
| Loss of a supported save | `e2e-local`: interrupted-writes, storage-full, storage-cleared, storage-open-failure, unreadable, newer-save, export-import | None |
| Duplicate command effects or credits | `e2e` lost-response and unknown-outcome (same Idempotency-Key and payload); `coop-lost-reply`; `e2e-play` reload-mid-turn | None |
| Mismatched inventory | `trade-stale-rejoin-abandon`; `e2e-local` journey and export receipts | None |
| Divergent co-op settlement | `coop-rejoin-retreat`, `coop-fight-rejoin-timeout`, `two-tabs-one-account` | None |
| A rollback that cannot play | `e2e-deploy` rollback: fresh visitor on A; the old tab played and opened a lazy screen after the switch | None |

## Exceptions
| Exception | Owner | Effect on parity | State |
| --- | --- | --- | --- |
| R32–R34 wallet routes not in the browser (#453) | Owner (D-64) | Wallet link, custody and the LD counter stay desktop-pilot only. Wallet-free play is complete. | **Awaiting the owner:** approve as a P15 exception, or reopen devnet for qualification |
| Local hosting instead of a public URL (#454) | Owner (ruling 2026-12-05) | No public URL. Headers, update, rollback and monitoring are rehearsed on the local host. | Approved by the owner |
