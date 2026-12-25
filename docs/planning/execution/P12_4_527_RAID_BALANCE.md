# P12.4.2f raid balance and settlement checks

Handoff from [#527](https://github.com/TronkIshere/Luna-Dust/issues/527) to [#521](https://github.com/TronkIshere/Luna-Dust/issues/521). These are automated functional checks with one expedition at a time. The two 100-player scenarios, network impairment tests and broader release matrix remain in #521.

## Boss measurements

HP is relative to the same solo encounter at the selected difficulty, rounded to the nearest whole point, with halves rounded up. Only the boss body scales. A single pool covers both fronts. Count active accounts at the boss door, excluding earlier departures. Older expeditions retain the rules pinned at embark.

The runs below use Easy and a deterministic squad. Each completion fraction counts full extractions by the party per expedition started in this sample. All accounts reached extraction. Deaths count individual heroes, including those who died before the boss. The clock advances five seconds per decision on each front, with the two fronts acting in parallel. Times exclude the approach, loot vote and extraction.

| Boss | Accounts | Fronts | HP | Actions | Simulated seconds | Completed / started | Hero deaths |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Root-Mother | 1 | 1 | 150 | 35 | 175 | 1/1 | 0 |
| Root-Mother | 2 | 1 | 188 | 41 | 205 | 1/1 | 0 |
| Root-Mother | 3 | 1 | 225 | 57 | 285 | 1/1 | 1 |
| Root-Mother | 4 | 1 | 270 | 57 | 285 | 1/1 | 0 |
| Root-Mother | 5 | 2 | 390 | 82 | 205 | 1/1 | 1 |
| Root-Mother | 6 | 2 | 390 | 62 | 155 | 1/1 | 0 |
| Root-Mother | 7 | 2 | 525 | 105 | 265 | 1/1 | 2 |
| Root-Mother | 8 | 2 | 525 | 108 | 270 | 1/1 | 3 |
| Moonwatch Beast | 8 | 2 | 560 | 71 | 180 | 1/1 | 0 |
| Tide-Eye Matriarch | 8 | 2 | 490 | 59 | 150 | 1/1 | 0 |
| Tidewarden | 8 | 2 | 525 | 69 | 175 | 1/1 | 0 |

The solo fixture uses the competent simulator and a level-three roster. Co-op uses the four founders on each account and the test attack policy. Separate failure, regroup, timeout and withdrawal fixtures are excluded from these victory samples. One sample per row cannot estimate player completion rates. Prioritize six versus four accounts and the eight-player Matriarch in repeated playtests with comparable parties. Keep the agreed starting ratios until then.

## Evidence and reproduction

- `OssuaryDungeonTest` verifies 4 bosses × 4 tiers × 8 sizes against their solo setup. Its depletion check consumes every vein across reachable rooms for 16 layouts, distributing the final hits across eight simulated carriers. Each contested last hit pays once, even if two hits were prepared at strike seven. Easy, Medium, Hard and Hell yield 5, 15, 30 and 55 veins, or 10, 30, 60 and 110 LD per expedition.
- `CoopOssuaryTest.verifyRaids` checks the results table, role eligibility, priority, ties, withdrawal, all-pass, timeout, rejoining and replay after extraction. `ExpeditionConsequencesTest` verifies a wipe carrying 110 LD returns zero. A separate co-op retreat with two carried LD leaves the vein depleted. Mineral recovery is checked against the actual returned pack and recorded sources.
- `CoopApiTest.twoRaidFrontsRaceThroughBothThresholdsAndOneFinish` drives eight test accounts through the HTTP service backed by PostgreSQL. It checks both fronts close, retries of votes and extraction, a single settlement per account, gold and zero boss Dust, one matching weapon with durability in the winning inventory, and zero copies in the seven other inventories.
- For the browser checks, build the web game and run `node tools/e2e-online.mjs --only well-loot` from `web-game` against the local test service with fixture seed 1. In one two-browser run the fight took 82.363 wall-clock seconds. Both saw the same winner after the first voter reconnected. `well-split` retries a lost strike reply. `well-dust-race` sent both final strikes simultaneously and received HTTP 200 and 409 with 2 LD total. `well-race` repeated this using 20 fixture gold to purchase and transfer one oil bottle.
- `well-raid` used eight independent browser accounts, four per front. Both fronts displayed 525 HP for Root-Mother. Two cuts on front B left HP unchanged and advanced the shared objective to 2/2. After simultaneous attacks all eight clients agreed on one remaining HP value. This browser check stops there. The HTTP test above covers the kill and settlement.
- The initial prize pool is the five wave-one Uncommon weapons (V09, V10, V13, V14, V15). One server draw per expedition fixes the item, rolls and tie order. Need checks the surviving roster at victory. Missing votes become Pass at 60 seconds. Unclaimed items are discarded. Banking requires safe extraction. This does not change quest payouts or mint LD.
