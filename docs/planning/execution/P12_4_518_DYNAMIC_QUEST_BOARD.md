# P12.4.7 Dynamic Quest Board

[Issue 518](https://github.com/TronkIshere/Luna-Dust/issues/518) covers server-issued hunts and independent recoveries. Open the Quest Board in the online Sanctuary. Activity contains the rescue request and the latest 20 contracts, with active runs first. Players can still recruit. They cannot choose a payout or supply evidence of a death.

## Initial tuning

Each six-hour UTC watch features one of the four Canto I dungeons in rotation. The board refreshes on reads. The first return with mined Dust in the current watch adds 10 gold to the base hunt of 50. An active positive light drain in the ruins adds 15. These are initial values in QuestContracts, pending further world balancing. Only the current world modifier and settled activity feed these offers. The full boss lifecycle belongs to #519.

A changed offer has its own ID. The reader compares the previous terms with the new terms on the same route. The leader selects the current paper and each party member confirms the plan. The server checks the party, current watch, deadline and player eligibility again at departure. A new offer never updates an existing contract. Within one watch, an account that has been paid for a hunt, or still has one under way, cannot take the reissued paper. A failed hunt may be retried on it.

A rescue starts from the requester's latest unreported death on a supported route. A public request reveals the location and a short clue. It omits recruit and account identifiers. A separate team has 24 hours to start. The first departure locks the offer. A deployed survivor's battle victory counts as finding the tag automatically. Full or partial safe extraction then awards 30 gold to a qualifying player. The requester cannot participate. The original run, equipment, memorial and Canto progress are untouched. The tag is narrative evidence and takes no inventory slot.

## Settlement and verification

The contract stores the paper, player, session, objective, route, difficulty and amount. The acceptance deadline is exclusive. The hunt requires a recorded boss victory on that route and full extraction. The personal award and normal expedition gold post together in the gold ledger. Activity shows the contract portion separately. A failed objective pays zero contract gold. Dust continues through the regular mining and extraction rules.

- QuestBoardApiTest checks expiry, changed terms, repeat settlement, failed hunt with mined Dust, an independent rescue and rejection of self-rescue.
- From web-game run `node tools/qa-contracts.mjs` for the two locales, two resolutions and three paper states. With the hosted test service and a current web build, run `node tools/e2e-online.mjs --only living-contract,living-board` for input, reconnect, party review and departure.
- Desktop checks use quest_board_test.gd, quest_board_actions_test.gd and shared_sanctuary_test.gd.
- In a local browser run with two new test accounts, the first account had a seeded death record. The second fought a patrol in room a2 of the Ossuary Well, extracted at Winch Camp and signed in again. Activity showed 30 gold. The gold ledger showed 78 total, including 48 from the expedition.
