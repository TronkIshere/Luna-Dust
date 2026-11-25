# P4 playtest sessions (P4-QA-03)

Issue [#75](https://github.com/TronkIshere/Luna-Dust/issues/75). The protocol is [P4_PLAYTEST_PROTOCOL.md](P4_PLAYTEST_PROTOCOL.md), and the builds are described in [P4_74_PLAYTEST_BUILD.md](P4_74_PLAYTEST_BUILD.md).

**Who played.** Every session below is a `machine` session (protocol §5.1). This follows the [owner direction](https://github.com/TronkIshere/Luna-Dust/issues/73#issuecomment-7140713783) for P4. On 2026-11-25 the owner also ruled that #75 closes on this machine data, the recorded hotfixes and the soak. Machine results are a baseline. They never count as G1 human evidence, so M1a, M1b, M2 and M5 stay **pending** for people. Developer sessions can still be played with the [checklist](P4_75_SESSIONS/DEVELOPER_SESSION.md) on `p4-74-playtest-3`, and their sheets go to #76.

## 1. Test plan

| Round | Build | Sessions | Purpose |
|---|---|---|---|
| 1 | `p4-74-playtest` (5a380cc) | 3 × 45 min (testers 0–2) plus the 2-hour soak | Machine baseline: M3, M4 timing and M5m trace coverage (§5.1) |
| 2 | p4-74c (b70f15a), released as `p4-74-playtest-2` | 3 × 45 min plus the 2-hour soak | Re-run after the round-1 hotfixes |

Each session ran `validate_core_loop.py <package> --session-minutes <45 or 120> --tester <n>` on the Windows package. The soak used `--pace-ms 1500`. The metrics come from `scripts/ci/g1_metrics.py --session machine <log.jsonl> ... --markdown`, which applies the owner's §6.5 ruling. Raw logs stay out of the repository (§4.3).

## 2. Results

| Round | Sessions | Logs collected | Expeditions | Deaths | Traced (M5m) | M3 | M4 |
|---|---:|---:|---:|---:|---:|---|---|
| 1 | 4 | 4 of 4 | 242 | 117 | 101 (86.3 %) | pass, 4 of 4 | 0 of 4 (machines do not hesitate) |
| 2 | 4 | 4 of 4 | 177 | 103 | 101 (98.1 %) | pass, 4 of 4 | 0 of 4 |

Notes:
- Every session ended with all replays matching and no errors in `game.log`.
- In round 1, the share is 101 of 117 counted under the later §6.5 ruling. Before the ruling it was 99 of 117. Round-1 logs predate the `obscured` label, so the 8 deaths under stress-hidden intents stay untraced there.
- M4 measures human hesitation, so it is not meaningful for machines. It is reported only as the timing baseline.

Round 2 per session:

| Session | Minutes | Expeditions | Outcomes | Deaths | Last Breaths | Desperate retreats |
|---|---:|---:|---|---:|---:|---:|
| tester 0 | 45.8 | 34 | 19 extractions, 7 retreats, 8 wipes | 22 | 35 | 7 |
| tester 1 | 45.7 | 35 | 20 extractions, 7 retreats, 8 wipes | 16 | 27 | 7 |
| tester 2 | 46.7 | 35 | 19 extractions, 7 retreats, 9 wipes | 19 | 31 | 7 |
| soak | 120.9 | 73 | 40 extractions, 15 retreats, 18 wipes | 46 | 77 | 15 |

The last 2 untraced deaths in round 2 came from an enemy that acted last in one round and first in the next. Only its first intent was shown. Build p4-74d fixes this (hotfix 4 below), so the developer build `p4-74-playtest-3` has no known untraceable death.

## 3. Hotfixes during testing

Times are commit times, UTC+7, on 2026-11-25.

| # | Time | Commit | Fix | Found by |
|---|---|---|---|---|
| 1 | 12:12 | 7ca615c | [#239](https://github.com/TronkIshere/Luna-Dust/issues/239): an enemy's Last Breath no longer stresses the party. [#240](https://github.com/TronkIshere/Luna-Dust/issues/240): the next round's intents are planned and shown at the last party decision | Round 1 traces |
| 2 | 13:24 | 9344d20 | Owner retune: random fights of 1–4 enemies, enemy HP by tier, and new tier values | Bands after hotfix 1 |
| 3 | 13:39 | b70f15a | P3 layout defect: the combat turn cue overlapped the stress header | Rendered capture |
| 4 | 16:05 | 2d08d9e | #240 second gap: an enemy with two intents before the next party decision shows both | Round 2 traces |

Releases: `p4-74-playtest-2` was published at 15:44 (b70f15a), and `p4-74-playtest-3` at 16:39 (2d08d9e). All of it merged in [#248](https://github.com/TronkIshere/Luna-Dust/pull/248).

## 4. Acceptance criteria

| AC | Status | Evidence |
|---|---|---|
| ≥ 30 testers completed sessions per protocol | Superseded by owner direction | P4 uses developer and machine play. This issue closes on 8 machine sessions (§2), and human metrics stay pending for #76 and #77 |
| Logs collected from ≥ 90 % of sessions | ✅ | 8 of 8 (§2) |
| Any hotfix recorded with a timestamp | ✅ | §3 |
| Test plan, executed results and evidence linked | ✅ | §1 and §2, and the `g1_metrics.py` tests in `scripts/ci/test_g1_metrics.py` |
