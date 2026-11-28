# P7 private release candidate evidence — #125

The candidate was built on 2026-11-28 ICT from master `b7030632752119e5ee20b2ef9cf41d0d488705b9`, including the final environment, UI and FX from P6.5. The scoped change in #125 is the validation retry for the existing Godot cold-import theme error. The retry runs once and still rejects errors or a nonzero exit on the second attempt. [P6.5 acceptance](https://github.com/TronkIshere/Luna-Dust/pull/387).

## AC1 — Release validation and monitoring

- The RC import and exports cover 487 assets, zero placeholder flags and zero asset errors. The existing suite exported Windows and Linux. The Windows local package is 252,542,011 bytes and passed packaged-runtime readiness and the missing-runtime smoke check using `python scripts/ci/package_local.py --output build/p7-125/private-rc`.
- The first full suite exposed a clean-cache theme import failure in the backend RemoteSession leg. Its later Godot leg and exported-client online loop passed. The one-retry correction has a focused unit test that checks both recovery and a failing second attempt. The final exact-head and post-merge `python -u scripts/ci/validate_local.py` receipts are recorded on the #125 PR under A02.
- The pinned release-pipeline `promtool test rules alerts.test.yml` passed. The existing Dockerfile and release Compose configuration started image `sha256:cb68388fa9ce4365ba1923ab6590e3756e5d58d5a40b708a5de173110b3c0867` with database-backed readiness `UP`. API and management ports were verified on loopback. Prometheus returned HTTP request counts and the settlement pending gauge. The local pipeline checks use the accepted #121 operations evidence for the prior restore and notification drills. [Operations handoff](../../issue-context/ISSUE-0121.md#m-execution-and-handoff-state).

## AC2 — Pre-RC save migration

Restored the retained #120 developer staging database into an isolated PostgreSQL 18.7 copy via `pg_dump --format=custom` and `pg_restore --single-transaction`. The labelled dump SHA-256 is `0eb9a16d6e5bd9e9a32b263c1f05fc5b5fdd1facbb7974b6e19867cec8614751`. All 49 tables and 6,628 rows matched the source before RC boot. The release image started with Flyway 1–17 applied. The existing recovery scheduler processed seven already expired fallen items. Their identifiers and payloads matched the source, with one expiry event and one item-burn row each. Original rows in both histories were retained and a subsequent scheduler cycle created no duplicates. All other pre-RC data matched by content, with the expected append-only audit and refresh records from verification login. Four retained developer accounts authenticated and read inventory. The original staging save was preserved.

## AC3 — Full Canto I playthrough

The existing `validate_canto_campaign.py` ran from the exported client with seed 11, the bundled rules runtime and the release-stage service for guild naming. It completed 15 story triggers, the safe overworld, the Ruins survey and all four V4 boss contracts. All five expedition traces ended in full extraction, followed by the ending, Sanctuary epilogue and hook in order. This was a labelled automated developer run.

The continuous H.264/AAC recording is 108.067 seconds with 3,242 frames. SHA-256 `fa73b4db7c0223112b49c9b89471390694fb0373ac6224ee6746f7a55d1e0d77`. The recording, campaign trace and package are available in the operator's workspace under `build/p7-125`. The recording path is `build/p7-125/campaign/canto-i.mp4`. Campaign trace SHA-256 `08c0af4204c0ca30ffadf48bd8107a4e6622381f21b083f7dac7157edf1579c2`.

## AC4 — Combined end-to-end

`python scripts/ci/validate_canto_integration.py build/p7-125/private-rc --output build/p7-125/combined` passed with two exported clients and isolated Docker staging backed by PostgreSQL. Barter and the 4 LD sale reconciled against both clients' inventory and the ledger. The V4 run exercised independent encounters and regrouping, joint Root-Mother combat, objective completion and full extraction for both companies. A separate V4 warning case linked the assistance request and confirmed partial extraction to its actual bounty contract. The hunt settled against that contract with one 4 LD payout, 20 LD reserve remaining and zero ledger discrepancies. The test clients reported pre-existing resource cleanup messages on exit and the validator completed successfully.

## AC5 — Upstream contracts

| Upstream | Evidence on the integrated candidate |
|---|---|
| [#118](P7_SECURITY_REVIEW.md) | Existing authentication, admin and World Director interfaces apply. Maven verified the backend on the RC and the release image passed database-backed readiness. Retained accounts and the packaged client authenticated against staging. |
| [#119](P7_LOAD_TESTS.md) | Existing service and PostgreSQL contracts interoperated in the exported online loop and two-client staging checks. The inherited load result remains the evidence for representative capacity. |
| [#120](P7_LEDGER_SANITY.md) | Migrated rows, settlement persistence, inventory, player transfers, bounty reserve and balanced ledger agreed on the integrated candidate. The accepted 1,000-session evidence is reused. |
| [#332](../P6_5_REFACTOR_ASSETS.md#101-closure-record--2026-11-28) | The integrated asset set passed export, rendered campaign and combined online play. Java and Godot each passed 750 fixture/version checks across the existing wire schemas. |

Build SHA-256: Windows executable `2d5b101b077a80c10a8322c5a102f8fee22cab061a85b84f4fa63c27271a0dae`, PCK `3fcc3e26af4a3928b3b9ed2c309c98e1480b1c6641f38c68800a38eb49431fe9`, rules JAR `a9c0782564330a4d48530679345f3baa8a1e8b64805a3cc82991de75682ab591`.

Private QA evidence only. #123 and #306 remain deferred. #126, G2 and public release remain on hold.
