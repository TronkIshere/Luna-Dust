# P12.4.8 World Director and boss lifecycle

[Issue #519](https://github.com/TronkIshere/Luna-Dust/issues/519) remains open for implementation and verification.

## 519.1 approved

The approved [simulation rules](../../../tools/sim/world519/README.md) use participant departures over seven completed days for pressure scaling. Daily distinct accounts govern opening eligibility. Below 8 active players per day the world stays at or below Rising. From 8 to under 30, opening requires a departure in that region within 90 minutes. At 30 or more, the opening window is 10:00–18:00 in Asia/Ho_Chi_Minh.

Only one outbreak can run at a time. Enter at 80 and suppress at or below 55 after at least three hours and a successful hunt. A qualifying hunt already in flight can count when settled during the outbreak. Preserve the 16-hour global pause, distinct win and loss recovery, and existing Dust limits.

The owner will recheck the simulation later. Keep sparse outcomes and the 8-player sensitivity case visible. Approval does not enable the scheduler or the separate 519.3 bonus.

## Outbreak hunt and region status

- While a region is in outbreak, the Quest Board carries a separate hunt for it beside the rotating six-hour hunt. Without it, the rotation could leave the region with no hunt until after its deadline. The paper expires at the outbreak deadline and closes when the outbreak is cleared.
- It pays the base 50 gold once per account and outbreak. A failed hunt can be retried on the same paper. The 519.3 bonus stays off.
- Servers below 8 active players per day still have no outbreak.
- `GET /sanctuary/world/v1` gives signed-in players each region's stage, deadline, recovery state and activity in the last 24 hours. Pressure stays on the server. The web client shows it on the region map and the Quest Board. While `luna.director.cron` is off, the reply has no regions and nothing is shown.
- During a run in the Ossuary Well, solo or co-op, `GET /sanctuary/world/v1/run` gives the region state and the web client announces a new stage in text and sound. Cycle and revision order the states, so a late reply cannot wind the region back. This is news only. Patrols, light, risk in unvisited rooms and combat do not react yet: those effects need approved values and must be recorded in the run log so a replay gives the same result.
- The approved simulation gives every expedition a hunt paper. With the real papers, the clear rate for 10 players making one trip a day falls from 56% to 23%, mostly because the party whose arrival opens the outbreak left without its paper. Counting every boss win settled during the outbreak brings it back to 51%. That changes the approved rule 4, so it waits for the owner. [Results](../../../tools/sim/world519/README.md).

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
