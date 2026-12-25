# P12.4.8 World Director and boss lifecycle

[Issue #519](https://github.com/TronkIshere/Luna-Dust/issues/519) remains open for implementation and verification.

## 519.1 approved

The approved [simulation rules](../../../tools/sim/world519/README.md) use participant departures over seven completed days for pressure scaling. Daily distinct accounts govern opening eligibility. Below 8 active players per day the world stays at or below Rising. From 8 to under 30, opening requires a departure in that region within 90 minutes. At 30 or more, the opening window is 10:00–18:00 in Asia/Ho_Chi_Minh.

Only one outbreak can run at a time. Enter at 80 and suppress at or below 55 after at least three hours and a successful hunt. A qualifying hunt already in flight can count when settled during the outbreak. Preserve the 16-hour global pause, distinct win and loss recovery, and existing Dust limits.

The owner will recheck the simulation later. Keep sparse outcomes and the 8-player sensitivity case visible. Approval does not enable the scheduler or the separate 519.3 bonus.

## Outbreak hunt and region status

- While a region is in outbreak, the Quest Board carries a separate hunt for it beside the rotating six-hour hunt. Without it, the rotation could leave the region with no hunt until after its deadline. The paper expires at the outbreak deadline and closes when the outbreak is cleared.
- It pays the base 50 gold once per account and outbreak. A failed hunt can be retried on the same paper. The 519.3 bonus is separate, see below.
- Servers below 8 active players per day still have no outbreak.
- `GET /sanctuary/world/v1` gives signed-in players each region's stage, deadline, recovery state and activity in the last 24 hours. Pressure stays on the server. The web client shows it on the region map and the Quest Board. While `luna.director.cron` is off, the reply has no regions and nothing is shown.
- During a run in the Ossuary Well, solo or co-op, `GET /sanctuary/world/v1/run` gives the region state and the web client announces a new stage in text and sound. Cycle and revision order the states, so a late reply cannot wind the region back. The news itself changes no rule.
- The approved simulation gives every expedition a hunt paper. With the real papers, the clear rate for 10 players making one trip a day falls from 56% to 23%, mostly because the party whose arrival opens the outbreak left without its paper. So every boss win with a full extraction settled during the outbreak now counts, with or without a paper, once per run. This replaces the paper requirement in rule 4 of 519.1. It brings the simulated rate back to 51%. Pay does not change. [Results](../../../tools/sim/world519/README.md).

## Trial effects during a run

`luna.director.effects` is off by default. When it is on, an outbreak in the Ossuary Well has these effects on solo and co-op runs there:

- Each move costs 1 more light.
- On Medium, Hard and Hell, a room that nobody in the party has entered has a 15% chance of a patrol. Easy has no extra patrol. Rooms with an encounter, the camps, the objective and the exit are excluded. The opening is normal, not a surprise.
- On Medium, Hard and Hell, ordinary foes get 1 more speed. The current round keeps its shown order and intents, so it counts from the next plan, and it lasts until that fight ends. The boss is never faster.

The boss, contract gold, Dust, the objective and the layout do not change. The region state is recorded with each command, so a replay after the outbreak gives the same run.

Solo study with the competent simulator, 500 runs per cell, layout 0, crew levels 3, 5, 8 and 10. The cells show the share of runs with at least one death, without and with the outbreak.

| Tier | Target | Direct route | Both wings | Wipes, both wings |
| --- | ---: | --- | --- | --- |
| Easy | 15% | 14.2% → 14.2% | 28.4% → 28.8% | 0.4% → 0.8% |
| Medium | 40% | 8.4% → 17.4% | 17.4% → 26.6% | 0.4% → 2.4% |
| Hard | 65% | 6.0% → 13.4% | 22.0% → 31.4% | 0.0% → 2.4% |
| Hell | 80% | 6.2% → 16.4% | 19.4% → 42.0% | 0.0% → 7.0% |

Easy is above its target on the longer route even without the outbreak, which is a separate balance question for #521. With patrols it rose to 18.6% and 38.8%, so they were removed there. Co-op risk was not measured. To repeat: `OssuaryDungeonTest <root> outbreak 500`.

## Outbreak bonus and presentation

- 519.3: a boss that falls inside the outbreak window, followed by a full extraction, pays 25 gold once per account and outbreak. The kill time decides, not the turn-in. It works in all four regions and needs no paper. V45 stores the claims.
- During an Ossuary Well run the web client warms the dungeon colours by stage and adds a quiet whisper bed. This needs no setting and changes no rule.

## Still open

- The other three dungeons: `WorldCycles.PILOT` limits run news and effects to the Well. Each needs its own risk study.
- Boss returns: the lead-in depends on each player's own ending. The Canto journal stores that the Tidewarden fell, not how, so the ending must be recorded first. The team writes the lines.

## Approved offline animation references

| Boss | Approved movie | SHA-256 of movie |
| --- | --- | --- |
| Root-Mother | `Luna-Dust-519-Root-Mother.mp4` | `4f83242779a1b155e616283477434086009f0f2c93fcd510cd57c73c8a965388` |
| Moonwatch Beast | `Moonwatch-Beast-Temple.mp4` | `d322bba26a2b9ad425444b91fb5480e4128f63ccceb8a8151bd481bf35e5ddf5` |

Use the Temple cut with the original mane and a single tether from collar to floor. Both animations remain outside the game pending an explicit integration request.

## Approved source packages

| Archive | SHA-256 |
| --- | --- |
| `Luna-Dust-519-World-Director.zip` | `58dd394dfc724ede09b59bbae9fa3d4bf93f8c5152d1e329450754dedb17e0c9` |
| `Luna-Dust-519-Root-Mother.zip` | `621b30fb578fc856bffde77ae057174b76836cd03b821d00f47bd0f8397431eb` |
| `Moonwatch-Beast-Temple.zip` | `e6d3fed97293cc3b4b83463c068e8fea9e594491cc67701c1cb5796c4a823e60` |
