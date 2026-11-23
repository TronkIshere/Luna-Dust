# IP-1 packaged integration

Issue [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) · 2026-11-24

The packaged Godot program started its bundled Java process, verified health and matching content, began an expedition over contract v1, walked through Gate, Hall and Crypt, and loaded a separate turn-based combat scene. The winning run selected a skill, received an authoritative target preview and clicked that target. The losing run passed turns. Both used the same starting seed supplied by the local validation harness. Combat feedback changes sprites at fixed origins.

| Platform on AM-1 | Result | Accepted commands | Ordered events | Replayed state hash |
|---|---|---:|---:|---|
| Windows and Ubuntu 24.04 via WSL2 | Victory | 12 | 61 | `2bb77ec8fe81ed982a4c2f578100efcc1a725ee7e1462e9f33423726c3e6c334` |
| Windows and Ubuntu 24.04 via WSL2 | Defeat | 15 | 77 | `353f3a2c39ff2afdca2a391d08ded2f736693d0bf109f2b22796086d660db4ea` |

[Windows recordings](P2_IP1_WINDOWS.txt) · [Linux recordings](P2_IP1_LINUX.txt) · [Victory replay](P2_IP1_VICTORY.json) · [Defeat replay](P2_IP1_DEFEAT.json)

[Rendered exploration](P2_IP1_EXPLORATION.png) · [Rendered turn-based combat](P2_IP1_COMBAT.png)

The Java endpoint and Godot adapter validate each actual message against v1. Local suites also verify both directions of version drift, request retries, conflicting idempotency keys, stale revisions, invalid exits and pinning of light after a source change. The bundled Java verifier checks the ordered commands, ordered events, pinned modifier and final state hash. Separate clean machines are tracked by [#209](https://github.com/TronkIshere/Luna-Dust/issues/209).

Reproduce with `python scripts/ci/validate_local.py`, `python scripts/ci/package_local.py --output build/packages/<name>` on each native OS, then `python scripts/ci/validate_slice.py build/packages/<name>`. Add `--render` on Windows to capture the playable frames.
