# P2 slice validation

Issue [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) · 2026-11-24

The test plan uses the actual packaged Godot client and Java authority. Each run walks through all three rooms, engages the fight, completes play and passes its recorded commands to the bundled Java replay verifier. The verifier compares the complete ordered event trace and final state hash.

| Acceptance | Result |
|---|---|
| At least 20 recorded runs replay identically | 20/20 Windows package runs using seeds 1–20. Their final hashes are distinct across seeds and reproduced by the verifier. |
| Effects on/off/skip | The same seed and victory inputs produced identical commands, events and final hashes in normal, off and skip modes. |
| Data-only extension | The packaged fight loaded `data_foe` and resolved its new skill `data_strike`. The replay passed using that content hash. |
| Java authority | Both wire consumers checked every request/result in the packaged flow. Unit checks cover invalid commands, committed turn order, previews, stale revisions and idempotency. Removing an event from a saved trace was rejected by the bundled replay verifier. |
| Live modifier | The same commands ended at light 92 with decay 4 and light 78 with decay 11. The alternate modifier was loaded from data and carried in the replay. The unit check also changes the source after Embark and verifies that the active run retains its value. |

[Machine-readable QA results](P2_QA_RESULTS.json) · [Windows and Linux IP-1 recordings and hashes](P2_IP1_VALIDATION.md)

Repeat with `python scripts/ci/validate_p2_qa.py build/packages/<native-package>`. The runner restores the generated package's content files after each temporary variant.

AM-1 ran Windows and Ubuntu/WSL. The owner authorized separate follow-ups for unavailable external measurements. [#197](https://github.com/TronkIshere/Luna-Dust/issues/197) tracks participant observations and minimum-PC FPS. [#209](https://github.com/TronkIshere/Luna-Dust/issues/209) tracks independent clean Windows and Linux runs. Both remain pending.
