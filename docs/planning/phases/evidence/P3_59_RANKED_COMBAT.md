# Phase 3 ranked combat integration

[Issue #59](https://github.com/TronkIshere/Luna-Dust/issues/59) was verified with the native Windows Godot package and its bundled Java runtime on D. The driver uses the playable setup, skill, target, movement, item, pass, and retreat controls. Every recorded combat was replayed by Java with seed 11. The verifier compares the exact ordered commands, public events, private class signals and final state hash.

| Composition | Outcome | Commands | Events | Final SHA-256 |
| --- | --- | ---: | ---: | --- |
| Knight | Victory | 6 | 39 | `20a89693ff7083816565029f7149c632b07a5594c5dd753376d7c39e724977a1` |
| Rogue | Victory | 6 | 36 | `435769935e67e96fa3c48101a4f498e1c5833788573efe1b1852d32952921a32` |
| Barber-Surgeon | Victory | 4 | 31 | `14abb1cfb196341d784de1f121d8018339cc16720aa9cf0d1b329a328d9932b0` |
| Dustreader | Victory | 4 | 23 | `b3cad2480d6bcb87bd91c277fed5c9ea5a7f7ad4badcfb05a919bc21d32b4f40` |
| Knight and Rogue | Victory | 6 | 27 | `ec9aca312e0d83a8021def2c601298ee563cb53e5780834f76b92a812fb7a838` |
| Knight and Dustreader | Victory after a swap and item use | 7 | 30 | `dd53585e87422912738825bc51db4ba071958b8cf8f11da544ed501b1b48f4d8` |
| All four classes | Victory | 15 | 79 | `e2e2522345940ad36770217b06d55ca4f395d09479e928d3f337cd027d2f3e05` |
| Heavy Knight, Rogue and Dustreader | Victory with two-slot actors on both sides | 23 | 126 | `ae5cf8a14be50af69b26c205103385c0d2cf10977883a82a1bc6b33b99d6b948` |
| Rogue and Barber-Surgeon | Retreat | 2 | 5 | `2f9db08364e64ae3572ef69234f6b62be401c7a587398f586de33f892be2b0a6` |
| Barber-Surgeon and Rogue | Defeat | 78 | 638 | `1f4bd7396def6665bfca09f16bbdb8e7294e7386d458a75fb05d2a2a21ac6680` |

- The [rendered double-width case](P3_59_RANKED_COMBAT.png) shows all four slots per side, two-slot units, intent targets and the sealed-room retreat control. Actual in-place attacks and two-slot movement are checked in `ranked_combat_test.gd`.
- Java rejected a negative control with reordered events. The Java and Godot validators each passed 396 checks across v0/v1/v2. The same Windows package reproduced the frozen v1 victory and defeat hashes in the IP-1 runner.
- Both Windows and Linux exports passed local validation. The ten packaged runtime runs were on Windows.
- Pale Bolt also became available from rank 1 so a lone Dustreader can fight. The same 100,000-recruit balance suite passes with this change.

Reproduce from the repository with `python scripts/ci/validate_local.py`, then `python scripts/ci/package_local.py --output build/packages/p3-59-windows` and `python scripts/ci/validate_ranked_combat.py build/packages/p3-59-windows --output build/p3-59-packaged --render`.
