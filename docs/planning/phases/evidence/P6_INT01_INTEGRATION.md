# Canto I integration acceptance evidence

Date: 2026-11-28 ICT. Platform: exported Windows client, Godot 4.7.2 and Java 25. The solo driver and both hosted clients are labelled machine runs. The hosted service used isolated PostgreSQL staging. The solo recording used the packaged Java authority's normal local settlement file.

- [Full solo machine recording](P6_INT01_SOLO.mp4), SHA-256 `cc088e235f7e642389b4b7ac16312a895f8ee0742ccd65ba9c0dd833cb76e57a`.
- [Recorded social flows, host on the left and guest on the right](P6_INT01_SOCIAL.mp4), SHA-256 `11b76d6cc7ea6bfc4a7a9b6e2a03ca00d2763f2cdf673265ffa05029efce1446`. The four consecutive segments show trade, co-op, the warning and the hunt. Each segment retains its captured frames. Staging accounts are test fixtures.

## Solo

T01–T15 finished through New Game, the guild name persisted, and the chapter reached the epilogue and ending hook. The recording opened no co-op, trade or bounty screen. The packaged authority's on-disk settlement file contains five distinct full-extraction receipts. An independent trace run reproduced each final state with Java replay.

| Settled route | SHA-256 state hash |
|---|---|
| First Ruins survey | `a1d780f7ac5e26314ce7813063223cb506b8ea94cc95cadb4c86febc20cdfe5d` |
| Ossuary well | `a7aa44de820159891a7b529aad9016a12193b5c28034155e84d9ebabf5c6840f` |
| Moonwatch | `be9de6d631921f1710f83b3b465e0457cfd87eaa7f52dfa70ac3aceb11cafc9b` |
| Tide pool | `a7d196744f110fafee3545437c4b2295f732ab2d11936d45c0b2544d29fbbabb` |
| Grotto | `52c5eae53884fcdff67c98a7cbb1dd6afdbd46d1e935968002b36f5c7fe35811` |

## Hosted social flows

| Stage | Observed result |
|---|---|
| Sanctuary trade | Both clients confirmed the barter and the four-LD sale. Each transaction generated two inventory effects. The sale journal recorded −4 and +4 LD. |
| V4 Ancient Ruins | The split opened encounters 2 and 1. Both clients regrouped in room-5 and fought Root-Mother together in encounter 3. Both reached the objective in room-2, fully extracted and produced two persisted company settlements. |
| Bounty warning | A separate V4 patrol put the guest at Last Breath. The guest requested assistance. The host saw and confirmed the warning before partial extraction. The service opened contract 1 from that actual confirmation. The guest then retreated. |
| Designated hunt | A fresh hunter claimed the recorded contract against the wanted company. Both clients saw the same terminal hunt, one 4 LD payout, 20 LD remaining in the budget and zero ledger discrepancies. No incident was staged by inserting a bounty contract. |

## Integrated narrative checklist

This checklist records what the machine run showed. The campaign operator accepted B01–B31 on 2026-11-28 ICT under delegated technical Owner authority. [Recorded approval](https://github.com/TronkIshere/Luna-Dust/pull/376#issuecomment-7232438939) · [AI-assisted narrative and technical review](https://github.com/TronkIshere/Luna-Dust/pull/376#issuecomment-7232412835). Optional interactions and conditional variants require their own evidence. [Team beat list](../../../canon/CANTO_I_PLAN.md#3-beat-list) · [Upstream narrative data checklist](../../../canon/CANTO_I_NARRATIVE_CHECKLIST.md) · [Delegated Ruins-order ruling](https://github.com/TronkIshere/Luna-Dust/issues/113#issuecomment-7232312695).

| Beats | Integrated technical observation |
|---|---|
| B01–B15 | The approved safe opening fires all 15 triggers in order through the fireplace and authoritative guild naming. The approved replacement uses courtyard embers, armour shard and passage interactions in place of the old tutorial battles. |
| B16 | First-morning dialogue appears before the first Ruins contract and the roster preparation screen. |
| B17 | The first Ancient Ruins survey presents the entry and first-camp dialogue. The authority records camp in room-6, the survey objective in room-2 and full extraction through room-3. |
| B18 | The authority accepts the survey's full extraction. The durable receipt records 24 LD and zero deaths. The campaign returns to Sanctuary and presents the merchant settlement dialogue. |
| B19 | Lamp-Keeper dialogue and the existing Lamp-Keeper patrol occur on the next expedition, after the B18 return. |
| B20 | The existing Ossuary dialogue appears on entry. The authority resolves Root-Mother after the patrol, then settles the expedition. |
| B21–B22 | The next contract shows Moonwatch temple dialogue, the moon-dial landmark, the Moonwatch Beast fight and the aftermath. |
| B23 | Julian at the inn, Alice at the chapel and the town talk follow the Moonwatch return. |
| B24–B26 | Tidecaves entry and deep dialogue precede the tide-marks landmark. Tide-pool dialogue appears before the Matriarch fight and extraction. |
| B27–B28 | The grotto approach and rising Dust lead to the Tidewarden fight and extraction. |
| B29–B31 | The grotto aftermath precedes the Sanctuary epilogue. The Canto II hook follows the epilogue. |

The checklist covers the main story sequence and the separate hosted warning and hunt case. It does not attest to branches outside the recorded paths, including recovery after losing a recruit during the first survey. Human playtest data is collected in #306 under P6 §11.4.
