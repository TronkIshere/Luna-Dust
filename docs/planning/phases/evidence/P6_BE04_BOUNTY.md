# Two-client bounty hunt verification (#310)

[Continuous two-client recording](P6_BE04_BOUNTY.mp4), 23.4 seconds at five frames per second. The hunter is on the left and the wanted player on the right. SHA-256 `c911b0bc83133ee992e2d1316cc571b1e274c3b2a1aab49a4d160d9cdc201c45`.

The disposable staging database seeds only the prior abandonment incident. Two rendered Windows exports open the ordinary Sanctuary board, opt in separately, claim hunt 1 and take their actual server-owned turns. Both reach hunter victory at revision 31. The wanted client passes its turns for this reproducible machine run. The hunter receives 4 LD and the wanted player receives 0 LD. PostgreSQL shows one payout, 20 LD left in the budget and zero ledger discrepancies.

`CoopApiTest.hostedAbandonmentRequiresAnIssuedWarningAndHonorsAgreedExtraction` runs a real hosted expedition with a joint battle, legitimate split, separate danger at Last Breath and a partner legally positioned for early extraction. It checks accepted warnings, rejects unissued agreement, then verifies confirmed extraction, agreed extraction and extraction during reconnect grace.

`CoopApiTest.bountyNeedsScopedAssistanceAndPaysAValidTwoAccountHuntOnlyOnce` exercises the exact reconnect boundary, warning revision and withdrawal, Sanctuary re-entry, self-claim, ineligible and wrong-owner actions, concurrent claim and decision retries, repeat-pair exhaustion, company restoration, and the balanced ledger in PostgreSQL. `HostedBountyDuelTest` verifies both owned sides, exact temporary replay and bounded decisions without permanent company changes.

```sh
python scripts/ci/validate_bounty_pair.py build/godot/windows --output build/bounty-evidence --record
```
