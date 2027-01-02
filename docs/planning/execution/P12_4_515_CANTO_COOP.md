# P12.4.4 Canto and co-op

[#515](https://github.com/TronkIshere/Luna-Dust/issues/515) covers the hosted web game and Java service. Flyway V39 creates the personal journal and dialogue records. The personal opening stays solo. Each account must have named its guild to unlock shared story credit. Free expeditions remain available.

## Choosing a mission

The four current Canto I milestones are Root-Mother, Moonwatch Beast, Tide-Eye Matriarch and Tidewarden, in that order. The default party route is the earliest unfinished milestone among eligible members. The paper shows the shared mission, each member's role and their reward terms. Later objectives and dialogue answers stay private. A leader can choose another dungeon for a free run. Returning to the shared mission restores story credit.

The service rechecks the plan at departure and pins the roles for replay. A player at the shared milestone gets story credit only after defeating the boss, finishing the mandatory objective and fully extracting. Optional objectives do not gate advancement. The first clear adds the existing 50 gold quest amount once. Helpers keep regular loot and their own progress. An early retreat after victory records the kill, leaves the objective open and requires a new fight. Story credit awards no Dust.

## Recovery and verification

The journal and online rewards commit together. Each account has one receipt per expedition and at most one first clear per route. The authenticated journal shows the latest 20 outcomes and derives progress from all first clears. Dialogue accepts known scene and answer pairs only, with the first recorded choice retained per account. Local inventories, currencies and progression flags cannot be sent through the choice endpoint.

- Run CoopApiTest with PostgreSQL for locked parties, separate choices, role changes, eight accounts with two returning helpers and settlement retries. Run CoopOssuaryTest for split outcomes, replay and all four boss routes.
- Against an isolated local service with the co-op test fixtures, build web-game and run `node tools/e2e-online.mjs --only living-board,well-canto`. Two browser sessions name their guilds, choose different answers and fight Root-Mother. One retreats early. The other completes the objective and loses the extraction response. After signing in again, verify one journal entry each, different personal milestones and preserved choices. Regroup under the more advanced leader and inspect the recruitment paper for the earlier milestone, one helper and one story player.
- The observed two-account run paid 174 gold including 50 first-clear gold on full extraction and zero on the early retreat. The total depends on the run. Neither account mined Dust.
