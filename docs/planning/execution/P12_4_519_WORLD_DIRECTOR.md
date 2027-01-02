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
- During a run in any of the four dungeons, solo or co-op, `GET /sanctuary/world/v1/run` gives the region state and the web client announces a new stage in text and sound. Cycle and revision order the states, so a late reply cannot wind the region back. The news itself changes no rule.
- The approved simulation gives every expedition a hunt paper. With the real papers, the clear rate for 10 players making one trip a day falls from 56% to 23%, mostly because the party whose arrival opens the outbreak left without its paper. So every boss win with a full extraction settled during the outbreak now counts, with or without a paper, once per run. This replaces the paper requirement in rule 4 of 519.1. It brings the simulated rate back to 51%. Pay does not change. [Results](../../../tools/sim/world519/README.md).

## Trial effects during a run

`luna.director.effects` lists the dungeons that react, by route and separated by commas, for example `canto1:root_mother,canto1:tidewarden`. The default is none. While the service runs, `POST /admin/world/events/{route}` switches one dungeon off or on without a restart ([#521](https://github.com/TronkIshere/Luna-Dust/issues/521)). An unknown route stops the service at startup. In a listed dungeon, an outbreak has these effects on solo and co-op runs:

- Each move costs 1 more light.
- On Medium, Hard and Hell, a room that nobody in the party has entered has a 15% chance of a patrol. Easy has no extra patrol. Rooms with an encounter, the camps, the objective and the exit are excluded. The opening is normal, not a surprise.
- On Medium, Hard and Hell, ordinary foes get 1 more speed. The current round keeps its shown order and intents, so it counts from the next plan, and it lasts until that fight ends. The boss is never faster.

The boss, contract gold, Dust, the objective and the layout do not change. The region state is recorded with each command, so a replay after the outbreak gives the same run.

Solo study with the competent simulator, 500 runs per cell, layout 0, crew levels 3, 5, 8 and 10. The cells show the share of runs with at least one death, without and with the outbreak. Direct goes to the objective and the exit. Explore first enters the nearest rooms until 14 are known. In Moonwatch Temple both take the same path.

| Dungeon | Tier | Target | Direct | Explore | Wipes, explore |
| --- | --- | ---: | --- | --- | --- |
| Ossuary Well | Easy | 15% | 14.2% → 14.2% | 21.4% → 17.4% | 0.2% → 0.0% |
| Ossuary Well | Medium | 40% | 8.4% → 17.4% | 17.8% → 22.4% | 0.4% → 0.4% |
| Ossuary Well | Hard | 65% | 6.0% → 13.4% | 14.2% → 17.6% | 0.0% → 0.4% |
| Ossuary Well | Hell | 80% | 6.2% → 16.4% | 10.8% → 31.6% | 0.0% → 1.4% |
| Moonwatch Temple | Easy | 15% | 0.0% → 0.4% | 0.4% → 0.4% | 0.0% → 0.0% |
| Moonwatch Temple | Medium | 40% | 0.2% → 4.6% | 0.2% → 4.6% | 0.0% → 0.0% |
| Moonwatch Temple | Hard | 65% | 0.0% → 2.8% | 0.0% → 2.8% | 0.0% → 0.0% |
| Moonwatch Temple | Hell | 80% | 0.4% → 10.6% | 0.4% → 10.6% | 0.0% → 0.4% |
| Riptide Caverns | Easy | 15% | 18.2% → 17.4% | 22.0% → 21.4% | 0.0% → 0.2% |
| Riptide Caverns | Medium | 40% | 13.4% → 24.4% | 16.4% → 22.0% | 0.0% → 0.4% |
| Riptide Caverns | Hard | 65% | 11.2% → 26.2% | 13.0% → 24.6% | 0.0% → 0.4% |
| Riptide Caverns | Hell | 80% | 13.4% → 24.8% | 13.4% → 24.8% | 0.2% → 0.8% |
| Tidewarden’s Grotto | Easy | 15% | 0.0% → 0.0% | 1.2% → 1.0% | 0.0% → 0.0% |
| Tidewarden’s Grotto | Medium | 40% | 0.0% → 2.2% | 1.6% → 7.8% | 0.0% → 0.4% |
| Tidewarden’s Grotto | Hard | 65% | 0.0% → 1.8% | 4.0% → 10.8% | 0.0% → 0.0% |
| Tidewarden’s Grotto | Hell | 80% | 0.0% → 5.8% | 4.8% → 18.4% | 0.0% → 0.8% |

The outbreak takes no cell over its target that was under it. Easy was already over 15% without an outbreak in the Riptide Caverns and when exploring the Well. That is a balance question for #521. An early version with patrols on Easy raised the direct Well route from 14.2% to 18.6%, so Easy has none. To repeat: `OssuaryDungeonTest <root> outbreak 500`.

Co-op study, 300 runs per cell, direct route, the same crew levels. The party moves together and a different player enters first each time. The test policy takes the first legal attack, so it plays worse than the solo simulator. The cells show the share of expeditions with at least one hero death. Every account reached a full extraction, with and without the outbreak.

| Dungeon | Players | Easy | Medium | Hard | Hell |
| --- | ---: | --- | --- | --- | --- |
| Ossuary Well | 2 | 4.7% → 4.7% | 2.0% → 3.3% | 1.3% → 2.7% | 1.0% → 5.3% |
| Ossuary Well | 4 | 3.3% → 3.3% | 3.3% → 5.7% | 3.0% → 3.7% | 2.0% → 7.0% |
| Moonwatch Temple | 2 | 0.0% → 0.0% | 0.3% → 0.0% | 0.3% → 0.3% | 0.3% → 3.0% |
| Moonwatch Temple | 4 | 0.3% → 0.3% | 0.7% → 1.3% | 0.7% → 0.3% | 0.0% → 3.0% |
| Riptide Caverns | 2 | 6.3% → 6.3% | 3.7% → 4.3% | 2.7% → 3.7% | 3.0% → 5.0% |
| Riptide Caverns | 4 | 18.0% → 15.7% | 11.0% → 15.0% | 11.3% → 11.7% | 10.7% → 17.3% |
| Tidewarden’s Grotto | 2 | 0.0% → 0.3% | 0.0% → 0.0% | 0.0% → 0.0% | 0.0% → 0.0% |
| Tidewarden’s Grotto | 4 | 1.0% → 1.0% | 0.0% → 1.0% | 0.7% → 0.7% | 0.3% → 1.3% |

Easy has no patrols, so its differences are noise or the extra light cost. To repeat: `CoopOssuaryTest <root> outbreak 300`. The risk of parties of five to eight and of players who split up was not measured.

## Outbreak bonus and presentation

- 519.3: a boss that falls inside the outbreak window, followed by a full extraction, pays 25 gold once per account and outbreak. The kill time decides, not the turn-in. It works in all four regions and needs no paper. V45 stores the claims.
- During a run the web client warms the dungeon colours by stage and adds a quiet whisper bed. This needs no setting and changes no rule.

## Boss returns

An online player who cleared a boss in the story gets its return line instead of the intro, once per device. The IDs are `canto1:boss.<boss>.return` in both Canto I string tables. A missing line falls back to the intro. The four lines were drafted by Claude and approved for the game by @mingbugsman on 2026-12-25. The narrative team may replace them. Each one answers the line shown at the earlier defeat. The Tidewarden has two: one for a player who destroyed it, one (`return_stilled`) for a player who stilled it. The second was drafted by Claude and approved by @mingbugsman on 2027-01-02. The first story clear decides which, and a later run does not change it. A party with both endings fights the same battle.

## The stilled Tidewarden

[CANTO_I_PLAN](../../canon/CANTO_I_PLAN.md) §6, from layout 15 on. Older runs keep the ending they had: 768 runs on layouts 13 and 14 gave identical results before and after the change.

- In its last phase, below 30% HP, the heart opens when every hero is Calm (Stress under 25). It uses Quiet Heart, does not attack, and the next hit deals 30% more. If every hero is still Calm on its next turn, the fight ends. Two Calm rounds must follow each other. An attack it had already announced still lands in the first one.
- In a raid with two fronts, both fronts must have been Calm for two rounds.
- The reward, the story credit and the outbreak bonus are those of a kill. The event is the existing `unit_died` with the source `stilled`, so the wire schema did not change.
- The Canto I journal and the character memories say which ending it was (Flyway V47). Solo runs appear in the memories only, because only shared runs advance the online story.
- Both clients show `canto1:boss.tidewarden.stilled` and play the delivered sound S14. The web client also announces the open heart in the combat log. Godot already shows the Calm count.

The simulator does not aim for it. Of 200 solo runs per tier it stilled 22 on Easy, 54 on Medium, 40 on Hard and 25 on Hell. The share of runs with a death changed by at most 0.5 points, so nothing was tuned again.

Not done: the story flag `FLAG_TIDEWARDEN_STILLED` is still not set by any client. No scene reads it.

## Acceptance checks

These run with the runtime tests (`CoopOssuaryTest`). They also cover the last criterion of [#513](https://github.com/TronkIshere/Luna-Dust/issues/513).

- **A change during play.** One player fights, one mines and one walks when the region breaks out. The turn already shown, the vein and the light stay as they were. Ordinary foes get their speed once, also when the outbreak ends and returns in the same fight. The vein still pays 2 Dust after eight strikes. Each reconnect shows the same state.
- **A change during a boss fight.** The region changes throughout every raid test. Shared HP, phases, the single prize, story progress and gold stay correct.
- **Players who part.** Two players take different ways through all four dungeons on all four tiers while outbreaks start and end. Easy, Medium and Hard never change their doors. Hell does, and every group always had a door or an extraction. The Dust budget does not change. Each player leaves alone, and a replay gives the same receipts.

Limit: the simulated players in the last check buy no supplies and open no chests. On Hell most of them died, some of hunger. This shows that nobody gets stuck, not that splitting up on Hell is fair.

## Still open

- The two approved animations below are not in the game.
- The clock and the run effects stay off in release until [#531](https://github.com/TronkIshere/Luna-Dust/issues/531) is done.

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
