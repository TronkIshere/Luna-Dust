# P12.4.6 Character Legacy and Memorial

[Issue 517](https://github.com/TronkIshere/Luna-Dust/issues/517) follows each online recruit through solo and cooperative expeditions. In Party, select a recruit and open Character memories. In the shared Sanctuary, open Memories & Memorial to revisit a fallen recruit. A stranger can read selected pages from the street. Julian and Alice remain NPCs.

## Evidence and privacy

A settled expedition writes one row per embarked recruit in the same transaction as its receipt. Account and recruit ID distinguish two Knights. Retrying an extraction or replaying the same commands cannot insert another row for that trip. The roster remains under settlement authority. The memorial reads the original death record and cannot recruit or revive anyone.

The owner sees totals, companions, up to 20 recent summaries and the earliest recorded boss victory, rescue, return from Last Breath and death. Earlier receipts only contribute verifiable recruit IDs and recorded deaths. Accompanying a party and surviving a victory together are counted separately. A reserve gets a trip, while boss credit goes to surviving deployed combatants. Self-healing out of Last Breath records an escape only.

The signed-in owner's GET /coop/v1/legacy includes private records. POST /coop/v1/legacy/share accepts member, kind and visible. Each page starts private. GET /coop/v1/legacy/{owner} exposes only selected milestones with the recruit's class. No companion names, internal identifiers, private trip history or other achievements appear there.

## Optional relationship trial

The service setting `luna.legacy.bond-relief` defaults to false. With it enabled, two recruits who previously survived a victory together on at least two separate expeditions can each shed up to 2 Stress once per new cooperative expedition after a shared victory. No damage modifier applies. The host freezes qualifying pairs at departure so a server restart or settings change cannot alter ongoing commands. Disabling the trial affects new departures and preserves records and narrative.

In CoopOssuaryTest the same two-player Easy route and decisions were replayed with no prior bonds and with all pairs familiar. Both groups fully extracted with zero deaths and four surviving boss combatants. Total direct relief across eight recruits was 0 versus 12. This is a deterministic check of the rule, not a population balance study.

## Verification

- Run CoopOssuaryTest with the repository root to exercise deployments, replay and the stress comparison.
- CoopApiTest covers two Knights, a wipe while another player stays in the dungeon, opt-in publication and revocation. ExpeditionApiTest and SettlementTest cover solo retries and settlement rollback.
- The web well-canto scenario opens the Party page, plays through Root-Mother in two browsers, drops the extraction reply, signs in again and toggles sharing.
- Godot shared_sanctuary_test uses a test session for the memorial, two Knights and public pages. The offline campaign has no access to hosted accounts.
